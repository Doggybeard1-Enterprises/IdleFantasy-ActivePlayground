package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.QueuedSessionEntity
import com.example.data.local.SessionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SessionCompletionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val activityName = intent.getStringExtra(EXTRA_ACTIVITY_NAME) ?: "Guild Session"
        val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, 0L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            sessionId.toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, SessionAlarmScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("$activityName Complete")
            .setContentText("Loot is ready to collect in IdleFantasy!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(sessionId.toInt().coerceAtLeast(100), notification)
    }

    companion object {
        const val EXTRA_ACTIVITY_NAME = "extra_activity_name"
        const val EXTRA_SESSION_ID = "extra_session_id"
    }
}

class SessionAlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var debounceJob: Job? = null

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Debounces AlarmManager rescheduling during rapid Active Assist taps so notifications
     * reflect the shortened projectedEndTimeMs without excessive system binder churn.
     */
    fun rescheduleDebounced(session: QueuedSessionEntity) {
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(4_000L)
            scheduleImmediate(session)
        }
    }

    fun scheduleImmediate(session: QueuedSessionEntity) {
        if (session.status != SessionStatus.RUNNING) {
            cancel(session.id)
            return
        }
        val now = System.currentTimeMillis()
        val triggerAtMs = session.projectedEndTimeMs(now)
        if (triggerAtMs <= now + 500L) {
            cancel(session.id)
            return
        }

        val pendingIntent = buildPendingIntent(session)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMs,
            pendingIntent
        )
    }

    fun cancel(sessionId: Long) {
        val intent = Intent(context, SessionCompletionReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            sessionId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildPendingIntent(session: QueuedSessionEntity): PendingIntent {
        val intent = Intent(context, SessionCompletionReceiver::class.java).apply {
            putExtra(SessionCompletionReceiver.EXTRA_SESSION_ID, session.id)
            putExtra(SessionCompletionReceiver.EXTRA_ACTIVITY_NAME, session.activityName)
        }
        return PendingIntent.getBroadcast(
            context,
            session.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_ID = "idle_fantasy_sessions"
    }
}
