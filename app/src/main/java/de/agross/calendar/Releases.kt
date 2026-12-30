package de.agross.calendar

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class Offer(val version: String, val notes: String?, val checksum: Boolean) {
    val fileName get() = "calendar-notifier-$version.apk"
    val url get() = "https://github.com/agross/calendar-notifier/releases/download/$version/$fileName"
}

@Serializable
private data class Release(
    val tag_name: String,
    val draft: Boolean,
    val prerelease: Boolean,
    val assets: List<Asset>,
    val body: String? = null
)

@Serializable
private data class Asset(val name: String, val browser_download_url: String)

private val githubJson = Json { ignoreUnknownKeys = true }

internal fun newer(candidate: String, installed: String): Boolean {
    fun parts(version: String): List<Int> {
        require(version.matches(Regex("[0-9]+(?:\\.[0-9]+)*"))) { "Invalid release version" }
        return version.split('.').map { it.toInt() }
    }
    val left = parts(candidate)
    val right = parts(installed)
    for (index in 0 until maxOf(left.size, right.size)) {
        val a = left.getOrElse(index) { 0 }
        val b = right.getOrElse(index) { 0 }
        if (a != b) return a > b
    }
    return false
}

internal fun selectRelease(response: String, installed: String): Offer? {
    val release = githubJson.decodeFromString<Release>(response)
    require(!release.draft && !release.prerelease) { "Expected stable release" }
    if (!newer(release.tag_name, installed)) return null
    val offer = Offer(release.tag_name, release.body, false)
    require(Asset(offer.fileName, offer.url) in release.assets) { "Missing release APK" }
    return offer.copy(checksum = Asset("${offer.fileName}.sha256", "${offer.url}.sha256") in release.assets)
}
