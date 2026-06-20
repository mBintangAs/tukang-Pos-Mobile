package com.bintang.tukangposmobile.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bintang.tukangposmobile.data.AppDatabase
import com.bintang.tukangposmobile.util.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            CoroutineScope(Dispatchers.IO).launch {
                val dao = AppDatabase.getDatabase(context).requestDao()
                val scheduledRequests = dao.getScheduledRequests().firstOrNull() ?: emptyList()
                
                val now = System.currentTimeMillis()
                
                for (request in scheduledRequests) {
                    if (request.scheduleTime != null) {
                        if (request.scheduleTime > now) {
                            // Reschedule for future
                            AlarmScheduler.scheduleRequest(context, request.id, request.scheduleTime)
                        } else {
                            // Missed while turned off. Send it immediately.
                            AlarmScheduler.scheduleRequest(context, request.id, now + 5000L) // +5 seconds to let boot settle
                        }
                    }
                }
            }
        }
    }
}
