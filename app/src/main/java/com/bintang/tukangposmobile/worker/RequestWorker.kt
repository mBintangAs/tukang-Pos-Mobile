package com.bintang.tukangposmobile.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.bintang.tukangposmobile.data.AppDatabase
import com.bintang.tukangposmobile.network.NetworkClient

class RequestWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val requestId = inputData.getLong(KEY_REQUEST_ID, -1L)
        if (requestId == -1L) {
            return Result.failure()
        }

        val database = AppDatabase.getDatabase(applicationContext)
        val requestDao = database.requestDao()

        val requestEntity = requestDao.getRequestById(requestId) ?: return Result.failure()

        // Parse headers from JSON (assuming simple format or comma separated, for MVP let's do a simple parsing)
        // For MVP, we'll assume headers are stored as "key1:value1,key2:value2" or similar.
        // Actually, let's implement a simple parser: line by line "Key: Value"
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

        // Update the entity with the result
        val updatedEntity = requestEntity.copy(
            responseStatusCode = response.statusCode,
            responseBody = response.body ?: response.errorMessage,
            status = if (response.isSuccessful) "SUCCESS" else "ERROR",
            executedAt = System.currentTimeMillis() // Update execution time
        )

        requestDao.updateRequest(updatedEntity)

        // Reschedule if it's a recurring request
        if (!requestEntity.scheduledDaysOfWeek.isNullOrBlank() && requestEntity.scheduledHour != null && requestEntity.scheduledMinute != null) {
            val delayMillis = com.bintang.tukangposmobile.util.ScheduleUtils.calculateDelayToNextSchedule(
                requestEntity.scheduledHour,
                requestEntity.scheduledMinute,
                requestEntity.scheduledDaysOfWeek
            )
            
            val nextScheduledTime = System.currentTimeMillis() + delayMillis
            val nextEntity = requestEntity.copy(
                id = 0, // Create a new row for the next pending schedule
                isScheduled = true,
                scheduleTime = nextScheduledTime,
                status = "SCHEDULED",
                responseStatusCode = null,
                responseBody = null,
                executedAt = System.currentTimeMillis()
            )
            val nextId = requestDao.insertRequest(nextEntity)
            
            val inputData = androidx.work.Data.Builder()
                .putLong(KEY_REQUEST_ID, nextId)
                .build()

            val workRequest = androidx.work.OneTimeWorkRequestBuilder<RequestWorker>()
                .setInitialDelay(delayMillis, java.util.concurrent.TimeUnit.MILLISECONDS)
                .setInputData(inputData)
                .addTag("req_$nextId")
                .build()

            androidx.work.WorkManager.getInstance(applicationContext).enqueue(workRequest)
        }

        return if (response.isSuccessful) Result.success() else Result.retry()
    }

    companion object {
        const val KEY_REQUEST_ID = "REQUEST_ID"
    }
}
