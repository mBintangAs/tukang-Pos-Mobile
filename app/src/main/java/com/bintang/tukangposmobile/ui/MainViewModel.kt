package com.bintang.tukangposmobile.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bintang.tukangposmobile.data.AppDatabase
import com.bintang.tukangposmobile.data.RequestEntity
import com.bintang.tukangposmobile.network.NetworkClient
import com.bintang.tukangposmobile.util.AlarmScheduler
import com.bintang.tukangposmobile.util.ScheduleUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val requestDao = AppDatabase.getDatabase(application).requestDao()

    private val _url = MutableStateFlow("https://jsonplaceholder.typicode.com/posts/1")
    val url: StateFlow<String> = _url.asStateFlow()

    private val _method = MutableStateFlow("GET")
    val method: StateFlow<String> = _method.asStateFlow()

    private val _headers = MutableStateFlow("Content-Type: application/json")
    val headers: StateFlow<String> = _headers.asStateFlow()

    private val _body = MutableStateFlow("")
    val body: StateFlow<String> = _body.asStateFlow()

    private val _responseStatusCode = MutableStateFlow<Int?>(null)
    val responseStatusCode: StateFlow<Int?> = _responseStatusCode.asStateFlow()

    private val _responseBody = MutableStateFlow<String?>(null)
    val responseBody: StateFlow<String?> = _responseBody.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val history = requestDao.getAllHistory()
    val scheduledRequests = requestDao.getScheduledRequests()

    fun updateUrl(newUrl: String) { _url.value = newUrl }
    fun updateMethod(newMethod: String) { _method.value = newMethod }
    fun updateHeaders(newHeaders: String) { _headers.value = newHeaders }
    fun updateBody(newBody: String) { _body.value = newBody }

    fun sendRequest() {
        viewModelScope.launch {
            _isLoading.value = true
            _responseStatusCode.value = null
            _responseBody.value = null

            // Parse headers
            val headersMap = mutableMapOf<String, String>()
            if (_headers.value.isNotBlank()) {
                val lines = _headers.value.split("\n")
                for (line in lines) {
                    if (line.contains(":")) {
                        val parts = line.split(":", limit = 2)
                        if (parts.size == 2) {
                            headersMap[parts[0].trim()] = parts[1].trim()
                        }
                    }
                }
            }

            // Execute network request
            val response = NetworkClient.executeRequest(
                url = _url.value,
                method = _method.value,
                headersMap = headersMap,
                bodyStr = _body.value
            )

            _responseStatusCode.value = response.statusCode
            _responseBody.value = response.body ?: response.errorMessage
            _isLoading.value = false

            // Save to history
            val entity = RequestEntity(
                url = _url.value,
                method = _method.value,
                headers = _headers.value,
                body = _body.value,
                responseStatusCode = response.statusCode,
                responseBody = response.body ?: response.errorMessage,
                status = if (response.isSuccessful) "SUCCESS" else "ERROR"
            )
            withContext(Dispatchers.IO) {
                requestDao.insertRequest(entity)
            }
        }
    }

    fun scheduleRequest(hour: Int, minute: Int, daysOfWeek: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val delayMillis = ScheduleUtils.calculateDelayToNextSchedule(hour, minute, daysOfWeek)
            val scheduledTime = System.currentTimeMillis() + delayMillis
            
            // Save initial request state as pending
            val entity = RequestEntity(
                url = _url.value,
                method = _method.value,
                headers = _headers.value,
                body = _body.value,
                isScheduled = true,
                scheduleTime = scheduledTime,
                scheduledHour = hour,
                scheduledMinute = minute,
                scheduledDaysOfWeek = daysOfWeek,
                status = "SCHEDULED"
            )
            
            val requestId = requestDao.insertRequest(entity)

            // Schedule AlarmManager
            AlarmScheduler.scheduleRequest(getApplication(), requestId, scheduledTime)
        }
    }

    fun editScheduledRequest(
        request: RequestEntity,
        url: String,
        method: String,
        headers: String,
        body: String,
        hour: Int,
        minute: Int,
        daysOfWeek: String?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            AlarmScheduler.cancelScheduledRequest(getApplication(), request.id)
            
            val delayMillis = ScheduleUtils.calculateDelayToNextSchedule(hour, minute, daysOfWeek)
            val scheduledTime = System.currentTimeMillis() + delayMillis

            val updatedEntity = request.copy(
                url = url,
                method = method,
                headers = headers,
                body = body,
                scheduleTime = scheduledTime,
                scheduledHour = hour,
                scheduledMinute = minute,
                scheduledDaysOfWeek = daysOfWeek,
                status = "SCHEDULED"
            )
            requestDao.updateRequest(updatedEntity)
            AlarmScheduler.scheduleRequest(getApplication(), request.id, scheduledTime)
        }
    }

    fun cancelScheduledRequest(request: RequestEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            AlarmScheduler.cancelScheduledRequest(getApplication(), request.id)
            requestDao.updateRequest(request.copy(status = "CANCELLED"))
        }
    }

    fun deleteHistory(ids: Set<Long>) {
        viewModelScope.launch(Dispatchers.IO) {
            requestDao.deleteRequests(ids.toList())
        }
    }

    fun deleteScheduled(ids: Set<Long>) {
        viewModelScope.launch(Dispatchers.IO) {
            for (id in ids) {
                AlarmScheduler.cancelScheduledRequest(getApplication(), id)
            }
            requestDao.deleteRequests(ids.toList())
        }
    }

    fun loadRequestFromHistory(request: RequestEntity) {
        _url.value = request.url
        _method.value = request.method
        _headers.value = request.headers
        _body.value = request.body
        _responseStatusCode.value = request.responseStatusCode
        _responseBody.value = request.responseBody
    }
}
