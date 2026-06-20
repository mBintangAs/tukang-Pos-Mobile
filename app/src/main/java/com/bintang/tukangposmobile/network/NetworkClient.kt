package com.bintang.tukangposmobile.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class NetworkResponse(
    val statusCode: Int,
    val body: String?,
    val isSuccessful: Boolean,
    val errorMessage: String? = null
)

object NetworkClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun executeRequest(
        url: String,
        method: String,
        headersMap: Map<String, String>,
        bodyStr: String
    ): NetworkResponse = withContext(Dispatchers.IO) {
        try {
            val builder = Request.Builder().url(url)
            
            // Add headers
            val headersBuilder = Headers.Builder()
            for ((key, value) in headersMap) {
                headersBuilder.add(key, value)
            }
            builder.headers(headersBuilder.build())

            // Prepare body
            val requiresBody = method == "POST" || method == "PUT" || method == "PATCH"
            val requestBody = if (requiresBody) {
                // If content-type is in headers, use it, else default to application/json
                val contentType = headersMap.entries.firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }?.value
                    ?: "application/json; charset=utf-8"
                bodyStr.toRequestBody(contentType.toMediaTypeOrNull())
            } else {
                null
            }

            builder.method(method, requestBody)

            val request = builder.build()
            val response = client.newCall(request).execute()

            NetworkResponse(
                statusCode = response.code,
                body = response.body?.string(),
                isSuccessful = response.isSuccessful
            )
        } catch (e: Exception) {
            NetworkResponse(
                statusCode = -1,
                body = null,
                isSuccessful = false,
                errorMessage = e.message
            )
        }
    }
}
