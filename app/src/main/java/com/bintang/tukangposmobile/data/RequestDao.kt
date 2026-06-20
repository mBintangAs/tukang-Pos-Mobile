package com.bintang.tukangposmobile.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestDao {
    @Insert
    suspend fun insertRequest(request: RequestEntity): Long

    @Update
    suspend fun updateRequest(request: RequestEntity): Int

    @Query("SELECT * FROM request_history WHERE isScheduled = 0 ORDER BY executedAt DESC")
    fun getAllHistory(): Flow<List<RequestEntity>>

    @Query("SELECT * FROM request_history WHERE isScheduled = 1 AND status = 'SCHEDULED' ORDER BY scheduleTime DESC")
    fun getScheduledRequests(): Flow<List<RequestEntity>>

    @Query("SELECT * FROM request_history WHERE id = :id")
    suspend fun getRequestById(id: Long): RequestEntity?

    @Query("DELETE FROM request_history")
    suspend fun clearHistory(): Int

    @Query("DELETE FROM request_history WHERE id IN (:ids)")
    suspend fun deleteRequests(ids: List<Long>): Int
}
