package com.bintang.tukangposmobile.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.bintang.tukangposmobile.receiver.RequestAlarmReceiver

object AlarmScheduler {
    fun scheduleRequest(context: Context, requestId: Long, scheduledTimeMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, RequestAlarmReceiver::class.java).apply {
            putExtra(RequestAlarmReceiver.EXTRA_REQUEST_ID, requestId)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                scheduledTimeMillis,
                pendingIntent
            )
        } catch (e: SecurityException) {
            // Exact alarm permission not granted. Fallback to normal exact or inexact alarm.
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                scheduledTimeMillis,
                pendingIntent
            )
        }
    }

    fun cancelScheduledRequest(context: Context, requestId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, RequestAlarmReceiver::class.java).apply {
            putExtra(RequestAlarmReceiver.EXTRA_REQUEST_ID, requestId)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
