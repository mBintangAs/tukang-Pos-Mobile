package com.bintang.tukangposmobile.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "request_history")
data class RequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val method: String,
    val headers: String, // Stored as JSON string
    val body: String,
    val responseStatusCode: Int? = null,
    val responseBody: String? = null,
    val executedAt: Long = System.currentTimeMillis(),
    val isScheduled: Boolean = false,
    val scheduleTime: Long? = null,
    val scheduledHour: Int? = null,
    val scheduledMinute: Int? = null,
    val scheduledDaysOfWeek: String? = null,
    val status: String = "PENDING" // PENDING, SUCCESS, ERROR
)
