package com.bintang.tukangposmobile.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.bintang.tukangposmobile.data.AppDatabase
import com.bintang.tukangposmobile.network.NetworkClient
import com.bintang.tukangposmobile.util.AlarmScheduler
import com.bintang.tukangposmobile.util.ScheduleUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RequestAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val requestId = intent.getLongExtra(EXTRA_REQUEST_ID, -1L)
        if (requestId == -1L) return

        val pendingResult = goAsync()
        val wakeLock = (context.getSystemService(Context.POWER_SERVICE) as PowerManager).run {
            newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TukangPos::AlarmWakeLock").apply {
                acquire(60000L /*10 minutes*/) // max timeout is usually 10 seconds for goAsync, but let's be safe
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = AppDatabase.getDatabase(context)
                val requestDao = database.requestDao()

                val requestEntity = requestDao.getRequestById(requestId) ?: return@launch

                val headersMap = mutableMapOf<String, String>()
                if (requestEntity.headers.isNotBlank()) {
                    val lines = requestEntity.headers.split("\n")
                    for (line in lines) {
                        if (line.contains(":")) {
                            val parts = line.split(":", limit = 2)
                            if (parts.size == 2) {
                                headersMap[parts[0].trim()] = parts[1].trim()
                            }
                        }
                    }
                }

                val response = NetworkClient.executeRequest(
                    url = requestEntity.url,
                    method = requestEntity.method,
                    headersMap = headersMap,
                    bodyStr = requestEntity.body
                )

                val updatedEntity = requestEntity.copy(
                    responseStatusCode = response.statusCode,
                    responseBody = response.body ?: response.errorMessage,
                    status = if (response.isSuccessful) "SUCCESS" else "ERROR",
                    executedAt = System.currentTimeMillis(),
                    isScheduled = false
                )

                requestDao.updateRequest(updatedEntity)

                // Reschedule if recurring
                if (!requestEntity.scheduledDaysOfWeek.isNullOrBlank() && requestEntity.scheduledHour != null && requestEntity.scheduledMinute != null) {
                    val delayMillis = ScheduleUtils.calculateDelayToNextSchedule(
                        requestEntity.scheduledHour,
                        requestEntity.scheduledMinute,
                        requestEntity.scheduledDaysOfWeek
                    )
                    
                    val nextScheduledTime = System.currentTimeMillis() + delayMillis
                    val nextEntity = requestEntity.copy(
                        id = 0, // new row
                        isScheduled = true,
                        scheduleTime = nextScheduledTime,
                        status = "SCHEDULED",
                        responseStatusCode = null,
                        responseBody = null,
                        executedAt = System.currentTimeMillis()
                    )
                    val nextId = requestDao.insertRequest(nextEntity)
                    
                    AlarmScheduler.scheduleRequest(context, nextId, nextScheduledTime)
                }
            } finally {
                wakeLock.release()
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_REQUEST_ID = "REQUEST_ID"
    }
}
