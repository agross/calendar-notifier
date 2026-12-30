package de.agross.calendar

import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class Identity(val name: String, val version: String?, val code: Long, val signers: Set<String>)
internal class VerificationFailure(reason: String) : Exception(reason)
internal typealias Fetch = suspend (String, (InputStream) -> Unit) -> Unit

internal suspend fun stageUpdate(
    directory: File,
    offer: Offer,
    installed: Identity,
    fetch: Fetch,
    inspect: (File) -> Identity?,
    progress: (Long) -> Unit,
    install: suspend (File) -> Unit
) {
    if (!offer.checksum) throw VerificationFailure("Missing release checksum")
    var expected: String? = null
    fetch("${offer.url}.sha256") { input ->
        val text = input.readNBytes(1025).toString(Charsets.US_ASCII).trimEnd()
        val format = Regex("([A-Fa-f0-9]{64})  ${Regex.escape(offer.fileName)}")
        expected = format.matchEntire(text)?.groupValues?.get(1)
            ?: throw VerificationFailure("Invalid release checksum")
    }
    val file = File.createTempFile("update-", ".apk", directory)
    try {
        val digest = MessageDigest.getInstance("SHA-256")
        val context = currentCoroutineContext()
        file.outputStream().use { output ->
            fetch(offer.url) { input ->
                val buffer = ByteArray(65536)
                var total = 0L
                while (true) {
                    context.ensureActive()
                    val size = input.read(buffer)
                    if (size < 0) break
                    total += size
                    if (total > 256L * 1024 * 1024) throw java.io.IOException("APK too large")
                    output.write(buffer, 0, size)
                    digest.update(buffer, 0, size)
                    progress(total)
                }
            }
        }
        if (!digest.digest().toHexString().equals(expected, ignoreCase = true)) {
            throw VerificationFailure("APK checksum mismatch")
        }
        val apk = inspect(file) ?: throw VerificationFailure("Invalid or unsigned APK")
        if (apk.signers.isEmpty() || apk.signers != installed.signers) throw VerificationFailure("Unexpected APK signer")
        if (apk.name != installed.name) throw VerificationFailure("Wrong application")
        if (apk.version != offer.version || apk.code <= installed.code) throw VerificationFailure("Wrong update version")
        context.ensureActive()
        install(file)
    } finally {
        file.delete()
    }
}
