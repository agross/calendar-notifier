package de.agross.calendar

import android.util.Log
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import okhttp3.*

internal const val UPDATE_LOG = "AppUpdates"
private const val LATEST = "https://api.github.com/repos/agross/calendar-notifier/releases/latest"

internal object UpdateNetwork {
    private val client = OkHttpClient.Builder()
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private suspend fun <T> get(url: String, seconds: Long, consume: (Response) -> T): T {
        Log.i(UPDATE_LOG, "Fetching $url")
        val request = Request.Builder().url(url).header("User-Agent", "Calendar-Notifier").build()
        val call = client.newCall(request)
        call.timeout().timeout(seconds, TimeUnit.SECONDS)
        return withTimeout(seconds * 1000) {
            suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        continuation.resumeWith(Result.failure(e))
                    }
                    override fun onResponse(call: Call, response: Response) {
                        continuation.resumeWith(runCatching { response.use(consume) })
                    }
                })
            }
        }
    }

    suspend fun latest() = get(LATEST, 30) { response ->
        val body = if (response.code == 200) {
            val bytes = response.body.byteStream().readNBytes(1024 * 1024 + 1)
            require(bytes.size <= 1024 * 1024) { "Release metadata too large" }
            bytes.decodeToString(throwOnInvalidSequence = true)
        } else ""
        Reply(response.code, body, response.header("Retry-After"), response.header("X-RateLimit-Reset"),
            response.header("X-RateLimit-Remaining"))
    }

    suspend fun download(url: String, consume: (InputStream) -> Unit) {
        get(url, 300) { response ->
            if (response.code == 404 && url.endsWith(".sha256")) throw VerificationFailure("Missing release checksum")
            if (response.code != 200) throw IOException("HTTP ${response.code} for $url")
            consume(response.body.byteStream())
        }
    }
}
