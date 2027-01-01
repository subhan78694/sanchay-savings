package com.sanchay.savings.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class BackupEnvelope(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val activePlanName: String? = null,
    val plans: List<BackupPlan>
)

@Serializable
data class BackupPlan(
    val name: String,
    val formulaType: String,
    val parameter: Long,
    val startDateEpochDay: Long,
    val totalPeriods: Int,
    val targetAmount: Long,
    val createdAtMillis: Long,
    val entries: List<BackupEntry>
)

@Serializable
data class BackupEntry(
    val periodNumber: Int,
    val amount: Long,
    val scheduledEpochDay: Long,
    val isPaid: Boolean,
    val paidAtMillis: Long? = null,
    val note: String = ""
)

object BackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeJson(envelope: BackupEnvelope): String = json.encodeToString(envelope)

    fun decodeJson(raw: String): BackupEnvelope = json.decodeFromString(raw)

    fun encodeCsv(planName: String, formulaType: FormulaType, parameter: Long, entries: List<BackupEntry>): String {
        val sb = StringBuilder()
        sb.appendLine("plan_name,formula,period,label,amount_inr,scheduled_date,status,paid_at_epoch_ms,formula_breakdown,note")
        for (e in entries.sortedBy { it.periodNumber }) {
            val dateStr = LocalDate.ofEpochDay(e.scheduledEpochDay).toString()
            val label = SavingsFormulas.periodDisplayLabel(formulaType, e.periodNumber)
            val status = if (e.isPaid) "PAID" else "PENDING"
            val breakdown = SavingsFormulas.formatFormulaBreakdown(formulaType, parameter, e.periodNumber)
            sb.appendLine(
                listOf(
                    csvEscape(planName),
                    csvEscape(formulaType.name),
                    e.periodNumber.toString(),
                    csvEscape(label),
                    e.amount.toString(),
                    dateStr,
                    status,
                    e.paidAtMillis?.toString() ?: "",
                    csvEscape(breakdown),
                    csvEscape(e.note)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
