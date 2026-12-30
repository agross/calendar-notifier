package de.agross.calendar

import android.content.Context
import android.content.Intent
import android.util.Log
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.Json

internal sealed interface Install {
    object Idle : Install
    object Access : Install
    data class Download(val version: String, val bytes: Long) : Install
    object Waiting : Install
    data class Prompt(val session: Int, val intent: Intent) : Install
    data class Message(val text: String, val verificationFailed: Boolean = false) : Install
}

/** Owned by the application, not the reminder engine or any particular activity. */
internal class AppUpdates(private val app: Notifier) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val directory by lazy { File(app.cacheDir, "updates") }
    private val installed by lazy { app.installedIdentity() }
    val checks by lazy {
        val prefs = app.getSharedPreferences("app-updates", Context.MODE_PRIVATE)
        val saved = try {
            prefs.getString("result", null)?.let { Json.decodeFromString<Checked>(it) }
        } catch (e: IllegalArgumentException) {
            Log.w(UPDATE_LOG, "Reading cached release failed", e)
            null
        }
        directory.listFiles()?.forEach { it.delete() }
        Checks(scope, requireNotNull(installed.version), saved ?: Checked(), {
            if (!prefs.edit().putString("result", Json.encodeToString(it)).commit()) {
                Log.w(UPDATE_LOG, "Saving GitHub check result failed")
            }
        }, System::currentTimeMillis, { Log.w(UPDATE_LOG, "Checking latest GitHub release failed", it) },
            UpdateNetwork::latest)
    }

    val install = MutableStateFlow<Install>(Install.Idle)
    private var transfer: Job? = null

    fun download(offer: Offer) {
        if (transfer?.isCompleted == false) return
        if (!offer.checksum) {
            install.value = Install.Message("Cannot verify update: missing release checksum. Check again.", true)
            return
        }
        if (!app.packageManager.canRequestPackageInstalls()) {
            install.value = Install.Access
            return
        }
        install.value = Install.Download(offer.version, 0)
        transfer = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                // Enter the cancellation handler before the user can press Cancel.
                yield()
                directory.mkdirs()
                stageUpdate(directory, offer, installed, UpdateNetwork::download, app::archiveIdentity, {
                    install.value = Install.Download(offer.version, it)
                }) { file -> app.requestInstall(file) { install.value = Install.Waiting } }
            } catch (e: Exception) {
                if (!isActive) {
                    install.value = Install.Idle
                    return@launch
                }
                Log.w(UPDATE_LOG, "Updating from ${offer.url} failed", e)
                install.value = when (e) {
                    is VerificationFailure -> Install.Message("Cannot verify update: ${e.message}. Check again.", true)
                    is SecurityException -> Install.Access
                    else -> Install.Message("Update failed. Check your connection and free space, then try again.")
                }
            }
        }
    }

    fun cancel() {
        transfer?.cancel()
    }

    fun promptFailed(id: Int) {
        runCatching { app.packageManager.packageInstaller.abandonSession(id) }
            .onFailure { Log.w(UPDATE_LOG, "Abandoning session $id failed", it) }
        install.value = Install.Message("Cannot open the Android installer. Try again.")
    }
}
