package com.example.util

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
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderChannels {
    const val CHANNEL_ID = "cu_routine_reminders"
    const val CHANNEL_NAME = "CU Routine & Campus Reminders"
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: "CU Routine Reminder"
        val message = inputData.getString(KEY_MESSAGE) ?: "Check your upcoming campus schedule."
        val notificationId = inputData.getInt(KEY_NOTIFICATION_ID, System.currentTimeMillis().toInt())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        ReminderManager.ensureChannel(applicationContext)

        val tapIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, ReminderChannels.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
        return Result.success()
    }

    companion object {
        const val KEY_TITLE = "title"
        const val KEY_MESSAGE = "message"
        const val KEY_NOTIFICATION_ID = "notification_id"
    }
}

object ReminderManager {

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                ReminderChannels.CHANNEL_ID,
                ReminderChannels.CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for CU classes, shuttle departures, meals, campus events, and exams."
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun scheduleDailyTimeReminder(
        context: Context,
        uniqueKey: String,
        title: String,
        message: String,
        timeMinutes: Int,
        leadMinutes: Int = 10
    ): Long {
        ensureChannel(context)
        val targetMinuteOfDay = (timeMinutes - leadMinutes).let { if (it < 0) it + 1440 else it }
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, targetMinuteOfDay / 60)
            set(Calendar.MINUTE, targetMinuteOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val delayMillis = (target.timeInMillis - now.timeInMillis).coerceAtLeast(1000L)
        enqueueReminder(context, uniqueKey, title, message, delayMillis)
        return delayMillis
    }

    fun scheduleExamReminder(
        context: Context,
        uniqueKey: String,
        title: String,
        message: String,
        examDateMillis: Long
    ) {
        ensureChannel(context)
        val nowMillis = System.currentTimeMillis()
        val twoHoursBefore = examDateMillis - TimeUnit.HOURS.toMillis(2)
        val delayMillis = when {
            twoHoursBefore > nowMillis -> twoHoursBefore - nowMillis
            examDateMillis > nowMillis -> 5000L
            else -> return
        }
        enqueueReminder(context, uniqueKey, title, message, delayMillis)
    }

    fun triggerImmediatePreviewReminder(context: Context, title: String, message: String) {
        ensureChannel(context)
        enqueueReminder(context, "preview_${System.currentTimeMillis()}", title, message, 1500L)
    }

    private fun enqueueReminder(
        context: Context,
        uniqueKey: String,
        title: String,
        message: String,
        delayMillis: Long
    ) {
        val data = Data.Builder()
            .putString(ReminderWorker.KEY_TITLE, title)
            .putString(ReminderWorker.KEY_MESSAGE, message)
            .putInt(ReminderWorker.KEY_NOTIFICATION_ID, uniqueKey.hashCode())
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "reminder_$uniqueKey",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
