package de.agross.calendar

import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.*

class UpdateTest {
    private val url = "https://github.com/agross/calendar-notifier/releases/download/0.100.0/calendar-notifier-0.100.0.apk"
    private val release = """{
        "tag_name":"0.100.0", "draft":false, "prerelease":false,
        "assets":[{"name":"calendar-notifier-0.100.0.apk","browser_download_url":"$url"},
                  {"name":"calendar-notifier-0.100.0.apk.sha256","browser_download_url":"$url.sha256"}]
    }"""

    @Test fun retryAfterSupportsDatesAndRelativeSeconds() = runBlocking {
        for (retry in listOf("59", "Thu, 01 Jan 1970 00:01:00 GMT")) {
            val checks = Checks(this, "0.99", Checked(), {}, { 1000L }) { Reply(503, "", retry) }
            assertEquals(60000L, checks.start().await().retryAt)
        }
    }

    @Test fun dailyReportsOnlyFreshSuccessfulResults() = runBlocking {
        var now = 1000L
        var reply = Reply(200, release, retry = "10")
        val checks = Checks(this, "0.99", Checked(), {}, { now }) { reply }
        val versions = mutableListOf<String?>()
        suspend fun daily() = checks.daily { versions.add(it?.version) }

        daily()
        daily() // Successful cached offer during backoff.
        now += 10000L
        reply = Reply(503, "")
        daily() // Failed check retains the previous offer.
        assertEquals(listOf("0.100.0"), versions)
        reply = Reply(200, release.replace("0.100.0", "0.99.0"))
        daily()
        assertEquals(listOf("0.100.0", null), versions)
    }

    @Test fun shareChecksAndRespectPersistedLimits() = runBlocking {
        var now = 1000L
        var calls = 0
        var saved = Checked()
        val first = CompletableDeferred<Reply>()
        fun checks(installed: String = "0.99") = Checks(this, installed, saved, { saved = it }, { now }) {
            when (++calls) {
                1 -> first.await()
                2 -> Reply(429, "", "10", "20", "0")
                3 -> throw java.io.IOException("offline")
                else -> Reply(200, release.replace("0.100.0", "0.99.0"), reset = "500", remaining = "1")
            }
        }
        val client = checks()
        val daily = client.start()
        val manual = client.start()
        first.complete(Reply(200, release))
        assertEquals("0.100.0", daily.await().offer?.version)
        assertEquals(saved, manual.await())
        assertEquals(1, calls)
        assertTrue(client.start().await().failed)
        assertEquals(20000L, saved.retryAt)
        assertEquals("0.100.0", checks().start().await().offer?.version)
        assertEquals(2, calls)
        assertNull(checks("0.100").current.offer)
        now = 20000L
        assertTrue(checks().start().await().failed)
        assertNotNull(saved.offer)
        assertEquals(Checked(), checks().start().await())
        assertEquals(4, calls)
    }

    @Test fun onlyPassCompleteVerifiedUpdatesToAndroid() = runBlocking {
        val offer = selectRelease(release, "0.99")!!
        val dir = java.nio.file.Files.createTempDirectory("updates").toFile()
        val installed = Identity("app", "0.99", 10, setOf("signer"))
        val valid = installed.copy(version = "0.100.0", code = 11)
        val hash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        var installs = 0
        var progress = 0L
        suspend fun attempt(apk: Identity? = valid, sum: String = hash, selected: Offer = offer,
                            interrupt: Exception? = null) = runCatching {
            stageUpdate(dir, selected, installed, { url, consume ->
                when (url) {
                    this@UpdateTest.url + ".sha256" -> consume("$sum  calendar-notifier-0.100.0.apk\n".byteInputStream())
                    this@UpdateTest.url -> {
                        consume("abc".byteInputStream())
                        interrupt?.let { throw it }
                    }
                    else -> fail("Unexpected URL")
                }
            }, { apk }, { progress = it }) {
                assertEquals("abc", it.readText())
                installs++
            }
        }.exceptionOrNull().also { assertTrue(dir.list()!!.isEmpty()) }

        try {
            assertNull(attempt())
            assertEquals(3L, progress)
            listOf(null, valid.copy(code = 10), valid.copy(version = "0.101"),
                valid.copy(name = "other"), valid.copy(signers = setOf("other"))).forEach {
                assertTrue(attempt(it) is VerificationFailure)
            }
            assertTrue(attempt(sum = "0".repeat(64)) is VerificationFailure)
            assertTrue(attempt(sum = "bad") is VerificationFailure)
            assertTrue(attempt(selected = offer.copy(checksum = false)) is VerificationFailure)
            assertTrue(attempt(interrupt = CancellationException("cancel")) is CancellationException)
            assertTrue(attempt(interrupt = java.io.IOException()) is java.io.IOException)
            assertEquals(1, installs)
        } finally {
            dir.deleteRecursively()
        }
        Unit
    }

    @Test fun onlyOfferNewerStableProjectApks() {
        assertEquals(Offer("0.100.0", null, true), selectRelease(release, "0.99.0"))
        assertNull(selectRelease(release, "0.100"))
        assertNull(selectRelease(release, "0.101.0"))
        assertEquals(false, selectRelease(release.replace(".sha256", ".txt"), "0.15")?.checksum)
        listOf("{}", release.replace("false", "true"), release.replace("github.com", "github.com.example"),
            release.replace("0.100.0", "0.100-beta"), release.replace(".apk", ".exe")).forEach {
            assertThrows(IllegalArgumentException::class.java) { selectRelease(it, "0.15") }
        }
    }
}
