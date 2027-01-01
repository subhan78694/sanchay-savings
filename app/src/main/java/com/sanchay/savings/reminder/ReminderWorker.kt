package com.sanchay.savings.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sanchay.savings.MainActivity
import com.sanchay.savings.R
import com.sanchay.savings.data.db.SavingsDatabase
import com.sanchay.savings.data.prefs.UserPreferencesRepository
import com.sanchay.savings.domain.CurrencyFormatter
import com.sanchay.savings.domain.FormulaType
import com.sanchay.savings.domain.PlanStatsCalculator
import com.sanchay.savings.domain.SavingsFormulas
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_ID = "sanchay_reminders"
    const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showDepositReminder(
        context: Context,
        title: String,
        body: String
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_rupee)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}

object ReminderScheduler {
    private const val UNIQUE_WORK_NAME = "sanchay_smart_reminder"

    fun schedule(context: Context, hour: Int, minute: Int) {
        val now = LocalDateTime.now()
        var nextRun = now.withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusDays(1)
        }
        val initialDelayMinutes = Duration.between(now, nextRun).toMinutes().coerceAtLeast(1L)

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesRepository(applicationContext).getPreferencesOnce()
        if (!prefs.reminderEnabled) return Result.success()

        val dao = SavingsDatabase.getInstance(applicationContext).savingsDao()
        val allPlans = dao.getAllPlansWithEntriesOnce()
        if (allPlans.isEmpty()) return Result.success()

        val active = allPlans.firstOrNull { it.plan.id == prefs.activePlanId } ?: allPlans.first()
        val today = LocalDate.now()
        val formulaType = active.plan.parsedFormulaType
        val sortedEntries = active.entries.sortedBy { it.periodNumber }

        // Skip notification if today's / current slot is already marked paid
        val todayEntry = when (formulaType) {
            FormulaType.MULTIPLIER, FormulaType.REVERSE -> {
                sortedEntries.firstOrNull { it.scheduledEpochDay == today.toEpochDay() }
            }
            FormulaType.WEEKLY_52 -> {
                sortedEntries.firstOrNull { e ->
                    val d = LocalDate.ofEpochDay(e.scheduledEpochDay)
                    !today.isBefore(d) && today.isBefore(d.plusWeeks(1))
                }
            }
            FormulaType.MONTHLY_SIP -> {
                sortedEntries.firstOrNull { e ->
                    val d = LocalDate.ofEpochDay(e.scheduledEpochDay)
                    d.year == today.year && d.monthValue == today.monthValue
                }
            }
        }

        if (todayEntry != null && todayEntry.isPaid) {
            return Result.success()
        }

        val stats = PlanStatsCalculator.compute(
            formulaType = formulaType,
            entries = active.entries.map { it.toSnapshot() },
            targetAmount = active.plan.targetAmount,
            today = today
        )
        val due = stats.duePeriod ?: return Result.success()

        val label = SavingsFormulas.periodDisplayLabel(formulaType, due.periodNumber)
        val amountText = CurrencyFormatter.formatInr(due.amount)
        val title = "${active.plan.name}: $amountText due"
        val body = "$label is still pending. Keep your ${stats.currentStreak}${formulaType.unitShort} streak alive — tap to mark paid!"

        NotificationHelper.showDepositReminder(applicationContext, title, body)
        return Result.success()
    }
}
