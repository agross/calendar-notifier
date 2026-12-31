package de.agross.calendar

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.Serializable

@Serializable
internal data class Checked(val offer: Offer? = null, val failed: Boolean = false, val retryAt: Long = 0)

internal data class Reply(val status: Int, val body: String, val retry: String? = null,
                          val reset: String? = null, val remaining: String? = null)

internal class Checks(
    private val scope: CoroutineScope,
    private val installed: String,
    saved: Checked,
    private val persist: (Checked) -> Unit,
    private val clock: () -> Long,
    private val report: (Exception) -> Unit = {},
    private val fetch: suspend () -> Reply
) {
    private val results = MutableStateFlow(saved.copy(offer = saved.offer?.takeIf { newer(it.version, installed) }))
    val state = results.asStateFlow()
    val current get() = state.value
    private var request: Deferred<Checked>? = null

    @Synchronized fun start(): Deferred<Checked> = startIfAllowed() ?: CompletableDeferred(current)

    suspend fun daily(onSuccess: (Offer?) -> Unit) {
        val checked = startIfAllowed()?.await() ?: return
        if (!checked.failed) onSuccess(checked.offer)
    }

    @Synchronized private fun startIfAllowed(): Deferred<Checked>? {
        request?.takeUnless { it.isCompleted }?.let { return it }
        if (clock() < current.retryAt) return null
        return scope.async {
            var deadline = 0L
            val checked = try {
                val reply = fetch()
                deadline = reply.deadline(clock())
                check(reply.status == 200) { "GitHub HTTP ${reply.status}" }
                Checked(selectRelease(reply.body, installed), retryAt = deadline)
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                report(e)
                current.copy(failed = true, retryAt = deadline)
            }
            results.value = checked
            persist(checked)
            checked
        }.also { request = it }
    }
}

private fun Reply.deadline(now: Long): Long {
    val delay = retry?.toLongOrNull()?.takeIf { it >= 0 }?.let {
        now + it.coerceAtMost((Long.MAX_VALUE - now) / 1000) * 1000
    } ?: retry?.let {
        runCatching { ZonedDateTime.parse(it, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }.getOrNull()
    } ?: 0L
    // GitHub also returns the reset timestamp on successful requests with quota left.
    val quota = if (remaining == "0" || status == 429 || status == 403) reset?.toLongOrNull() else null
    return maxOf(delay, (quota ?: 0) * 1000).takeIf { it > now } ?: 0
}
