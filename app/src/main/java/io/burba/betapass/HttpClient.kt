package io.burba.betapass

import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.observer.ResponseObserver
import io.ktor.client.statement.bodyAsText
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

val httpClient = HttpClient(OkHttp) {
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
        })
    }
    install(Logging) {
        logger = Logger.ANDROID
        level = LogLevel.INFO
    }
    install(ResponseObserver) {
        onResponse { response ->
            val request = response.call.request
            if (!response.status.isSuccess()) {
                val requestBody = (request.content as? TextContent)?.text
                val responseBody = response.bodyAsText()
                Log.e("HttpClient", "Request failed: ${request.method.value} ${request.url}")
                requestBody?.let { Log.e("HttpClient", "Request body: $it") }
                Log.e("HttpClient", "Status: ${response.status}")
                Log.e("HttpClient", "Response body: $responseBody")
            }
        }
    }
    HttpResponseValidator {
        handleResponseExceptionWithRequest { cause, request ->
            val requestBody = (request.content as? TextContent)?.text
            Log.e("HttpClient", "Request exception: ${request.method.value} ${request.url}", cause)
            requestBody?.let { Log.e("HttpClient", "Request body: $it") }
        }
    }
}
