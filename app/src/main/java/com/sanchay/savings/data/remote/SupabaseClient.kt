package com.sanchay.savings.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.net.SocketTimeoutException

@Serializable
data class SupabaseAuthSession(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("refresh_token") val refreshToken: String = "",
    @SerialName("expires_in") val expiresIn: Long = 3600L,
    @SerialName("user") val user: SupabaseUser? = null
)

@Serializable
data class SupabaseUser(
    @SerialName("id") val id: String,
    @SerialName("email") val email: String? = null,
    @SerialName("email_confirmed_at") val emailConfirmedAt: String? = null
)

@Serializable
data class AuthCredentials(
    val email: String,
    val password: String
)

@Serializable
data class RefreshTokenRequest(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class EmailOnlyRequest(
    val email: String
)

@Serializable
data class ResendConfirmationRequest(
    val type: String = "signup",
    val email: String
)

sealed interface SignUpOutcome {
    data class SignedIn(val session: SupabaseAuthSession) : SignUpOutcome
    data class ConfirmationSent(val email: String) : SignUpOutcome
}

@Serializable
data class RemotePlanDto(
    @SerialName("id") val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("name") val name: String,
    @SerialName("formula_type") val formulaType: String,
    @SerialName("parameter") val parameter: Long,
    @SerialName("start_date_epoch_day") val startDateEpochDay: Long,
    @SerialName("total_periods") val totalPeriods: Int,
    @SerialName("target_amount") val targetAmount: Long,
    @SerialName("created_at_millis") val createdAtMillis: Long,
    @SerialName("is_archived") val isArchived: Boolean = false
)

@Serializable
data class RemoteEntryDto(
    @SerialName("plan_id") val planId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("period_number") val periodNumber: Int,
    @SerialName("amount") val amount: Long,
    @SerialName("scheduled_epoch_day") val scheduledEpochDay: Long,
    @SerialName("is_paid") val isPaid: Boolean,
    @SerialName("paid_at_millis") val paidAtMillis: Long? = null,
    @SerialName("note") val note: String = ""
)

@Serializable
data class SupabaseErrorResponse(
    val msg: String? = null,
    val message: String? = null,
    @SerialName("error_description") val errorDescription: String? = null,
    @SerialName("error_code") val errorCode: String? = null,
    val error: String? = null
)

data class StoredSupabaseSession(
    val accessToken: String = "",
    val refreshToken: String = "",
    val expiresAtEpochSec: Long = 0L,
    val userId: String = "",
    val userEmail: String = "",
    val lastSyncMillis: Long = 0L
) {
    val isSignedIn: Boolean get() = accessToken.isNotBlank() && userId.isNotBlank()
    val isExpiringSoon: Boolean
        get() = (System.currentTimeMillis() / 1000L) >= (expiresAtEpochSec - 60L)
}

/**
 * Lightweight, dependency-free HTTPS client for Supabase Email Auth (GoTrue)
 * and PostgREST. Uses only the modern publishable key (`sb_publishable_...`).
 */
class SupabaseClient(
    private val baseUrl: String,
    private val publishableKey: String
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    companion object {
        const val EMAIL_CONFIRM_REDIRECT_URL = "sanchay://auth-confirmed"
    }

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") && publishableKey.isNotBlank()

    suspend fun signUp(email: String, password: String): Result<SignUpOutcome> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanEmail = email.trim().lowercase()
                val body = json.encodeToString(AuthCredentials(cleanEmail, password))
                val encodedRedirect = URLEncoder.encode(EMAIL_CONFIRM_REDIRECT_URL, "UTF-8")
                val response = execute(
                    method = "POST",
                    path = "/auth/v1/signup?redirect_to=$encodedRedirect",
                    jsonBody = body
                )
                // Supabase may return either a full session (when email confirm is off)
                // or a user object without access_token (when email confirm is on).
                val root = runCatching { json.parseToJsonElement(response).jsonObject }.getOrNull()
                val hasToken = root?.get("access_token")?.jsonPrimitive?.content?.isNotBlank() == true
                if (hasToken) {
                    val parsed = json.decodeFromString<SupabaseAuthSession>(response)
                    SignUpOutcome.SignedIn(parsed)
                } else {
                    SignUpOutcome.ConfirmationSent(cleanEmail)
                }
            }
        }

    suspend fun signIn(email: String, password: String): Result<SupabaseAuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanEmail = email.trim().lowercase()
                val body = json.encodeToString(AuthCredentials(cleanEmail, password))
                val response = execute(
                    method = "POST",
                    path = "/auth/v1/token?grant_type=password",
                    jsonBody = body
                )
                val parsed = json.decodeFromString<SupabaseAuthSession>(response)
                if (parsed.accessToken.isBlank()) {
                    error("Sign in did not return a session. Please try again.")
                }
                parsed
            }
        }

    suspend fun sendPasswordReset(email: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = json.encodeToString(EmailOnlyRequest(email.trim().lowercase()))
                execute(
                    method = "POST",
                    path = "/auth/v1/recover",
                    jsonBody = body
                )
                Unit
            }
        }

    suspend fun resendConfirmationEmail(email: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = json.encodeToString(
                    ResendConfirmationRequest(type = "signup", email = email.trim().lowercase())
                )
                val encodedRedirect = URLEncoder.encode(EMAIL_CONFIRM_REDIRECT_URL, "UTF-8")
                execute(
                    method = "POST",
                    path = "/auth/v1/resend?redirect_to=$encodedRedirect",
                    jsonBody = body
                )
                Unit
            }
        }

    suspend fun fetchUser(accessToken: String): Result<SupabaseUser> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = execute(
                    method = "GET",
                    path = "/auth/v1/user",
                    accessToken = accessToken
                )
                json.decodeFromString<SupabaseUser>(response)
            }
        }

    suspend fun refreshSession(refreshToken: String): Result<SupabaseAuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = json.encodeToString(RefreshTokenRequest(refreshToken))
                val response = execute(
                    method = "POST",
                    path = "/auth/v1/token?grant_type=refresh_token",
                    jsonBody = body
                )
                json.decodeFromString<SupabaseAuthSession>(response)
            }
        }

    suspend fun signOut(accessToken: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                execute(
                    method = "POST",
                    path = "/auth/v1/logout",
                    accessToken = accessToken
                )
                Unit
            }
        }

    suspend fun fetchPlans(accessToken: String): Result<List<RemotePlanDto>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = execute(
                    method = "GET",
                    path = "/rest/v1/savings_plans?select=*&is_archived=eq.false&order=created_at_millis.asc",
                    accessToken = accessToken
                )
                json.decodeFromString<List<RemotePlanDto>>(response)
            }
        }

    suspend fun upsertPlans(accessToken: String, plans: List<RemotePlanDto>): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (plans.isEmpty()) return@withContext Result.success(Unit)
            runCatching {
                val body = json.encodeToString(plans)
                execute(
                    method = "POST",
                    path = "/rest/v1/savings_plans?on_conflict=id",
                    accessToken = accessToken,
                    jsonBody = body,
                    preferHeader = "resolution=merge-duplicates,return=minimal"
                )
                Unit
            }
        }

    suspend fun deletePlan(accessToken: String, planRemoteId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                execute(
                    method = "DELETE",
                    path = "/rest/v1/savings_plans?id=eq.$planRemoteId",
                    accessToken = accessToken
                )
                Unit
            }
        }

    suspend fun fetchEntriesForPlan(accessToken: String, planRemoteId: String): Result<List<RemoteEntryDto>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = execute(
                    method = "GET",
                    path = "/rest/v1/deposit_entries?select=*&plan_id=eq.$planRemoteId&order=period_number.asc",
                    accessToken = accessToken
                )
                json.decodeFromString<List<RemoteEntryDto>>(response)
            }
        }

    suspend fun upsertEntries(accessToken: String, entries: List<RemoteEntryDto>): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (entries.isEmpty()) return@withContext Result.success(Unit)
            runCatching {
                entries.chunked(200).forEach { chunk ->
                    val body = json.encodeToString(chunk)
                    execute(
                        method = "POST",
                        path = "/rest/v1/deposit_entries?on_conflict=plan_id,period_number",
                        accessToken = accessToken,
                        jsonBody = body,
                        preferHeader = "resolution=merge-duplicates,return=minimal"
                    )
                }
            }
        }

    private fun execute(
        method: String,
        path: String,
        accessToken: String? = null,
        jsonBody: String? = null,
        preferHeader: String? = null
    ): String {
        val cleanBase = baseUrl.trimEnd('/')
        val url = URL("$cleanBase$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("apikey", publishableKey)
            setRequestProperty("Accept", "application/json")
            if (!accessToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            if (!preferHeader.isNullOrBlank()) {
                setRequestProperty("Prefer", preferHeader)
            }
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        try {
            if (jsonBody != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(jsonBody)
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val parsed = runCatching {
                    json.decodeFromString<SupabaseErrorResponse>(text)
                }.getOrNull()
                val rawMessage = parsed?.msg
                    ?: parsed?.errorDescription
                    ?: parsed?.message
                    ?: parsed?.error
                    ?: "Request failed (HTTP $code)"
                val errorCode = parsed?.errorCode.orEmpty()
                error(mapFriendlyError(rawMessage, errorCode))
            }
            return text
        } catch (_: UnknownHostException) {
            error("No internet connection. Please check your network and try again.")
        } catch (_: SocketTimeoutException) {
            error("Connection timed out. Please try again.")
        } finally {
            conn.disconnect()
        }
    }

    private fun mapFriendlyError(raw: String, code: String): String {
        val lower = "$raw $code".lowercase()
        return when {
            "invalid login credentials" in lower || "invalid_credentials" in lower ->
                "Wrong email or password. Double-check them or switch to Create Account."
            "email not confirmed" in lower || "email_not_confirmed" in lower ->
                "Email not confirmed yet. Check your inbox (and spam) or tap Resend Confirmation."
            "user already registered" in lower || "already exists" in lower || "user_already_exists" in lower ->
                "An account with this email already exists. Switch to Sign In."
            "rate limit" in lower || "over_email_send_rate_limit" in lower ->
                "Too many email attempts. Please wait a minute and try again."
            "password should be at least" in lower || "weak_password" in lower ->
                "Password must be at least 6 characters long."
            "unable to validate email" in lower || "invalid email" in lower ->
                "Please enter a valid email address."
            else -> raw
        }
    }
}
