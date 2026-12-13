package com.jetbrains.rider.plugins.ulearnintegration.infrastructure

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

enum class SendResult {
    OK,
    REJECTED,
    RETRY
}

object TelemetryTransport {
    private const val BASE_URL = "https://nhiupckhwhbwkrgqzivo.supabase.co"
    private const val PUBLISHABLE_KEY = "sb_publishable_FXLnN7co_jrzydWavYIIlQ_YguILDv7"
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()


    fun send(json: String, timeoutSeconds: Long = 10): SendResult {
        return try {
            val request = HttpRequest.newBuilder(URI.create("$BASE_URL/rest/v1/events"))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("apikey", PUBLISHABLE_KEY)
                .header("Content-Type", "application/json")
                .header("Prefer", "return=minimal")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build()
            val code = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode()
            when {
                code in 200..299 -> SendResult.OK
                code == 408 || code == 429 || code >= 500 -> SendResult.RETRY
                else -> SendResult.REJECTED
            }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            SendResult.RETRY
        } catch (e: Exception) {
            SendResult.RETRY
        }
    }
}