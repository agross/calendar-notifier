package de.agross.calendar

import android.app.PendingIntent
import android.content.*
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.util.Log
import java.io.File
import kotlinx.coroutines.*

private val signingFlags = PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())

private fun PackageInfo.identity() = Identity(packageName, versionName, longVersionCode,
    signingInfo?.apkContentsSigners.orEmpty().map { it.toCharsString() }.toSet())

internal fun Context.installedIdentity() = packageManager.getPackageInfo(packageName, signingFlags).identity()

internal fun Context.archiveIdentity(file: File): Identity? = try {
    // GET_SIGNING_CERTIFICATES makes Android verify the archive, not just parse the manifest.
    packageManager.getPackageArchiveInfo(file.path, signingFlags)?.identity()
} catch (e: RuntimeException) {
    Log.w(UPDATE_LOG, "Reading APK signing identity failed", e)
    null
}

internal suspend fun Context.requestInstall(file: File, committing: () -> Unit) {
    val installer = packageManager.packageInstaller
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
        setAppPackageName(packageName)
        setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
    }
    val id = installer.createSession(params)
    var committed = false
    try {
        installer.openSession(id).use { session ->
            session.openWrite("base.apk", 0, file.length()).use { output ->
                file.inputStream().use { it.copyTo(output) }
                session.fsync(output)
            }
            // Android fills in status and the confirmation intent, so the callback must be mutable.
            val result = PendingIntent.getBroadcast(this, id, Intent(this, InstallResult::class.java),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            withContext(Dispatchers.Main) { committing() }
            Log.i(UPDATE_LOG, "Requesting Android confirmation for session $id")
            session.commit(result.intentSender)
            committed = true
        }
    } finally {
        if (!committed) installer.abandonSession(id)
    }
}

class InstallResult : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val updates = (context.applicationContext as Notifier).updates
        val id = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val prompt = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                if (prompt != null) updates.install.value = Install.Prompt(id, prompt)
                else updates.promptFailed(id)
            }
            PackageInstaller.STATUS_SUCCESS -> updates.install.value = Install.Idle
            PackageInstaller.STATUS_FAILURE_ABORTED -> updates.install.value = Install.Message("Installation cancelled")
            else -> {
                Log.w(UPDATE_LOG, "Install session $id failed ($status): ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
                val reason = when (status) {
                    PackageInstaller.STATUS_FAILURE_STORAGE -> "Not enough storage"
                    PackageInstaller.STATUS_FAILURE_BLOCKED -> "Installation blocked by Android"
                    PackageInstaller.STATUS_FAILURE_INVALID -> "Invalid package"
                    PackageInstaller.STATUS_FAILURE_CONFLICT -> "Package conflict"
                    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "Incompatible package"
                    else -> "Android could not install this update"
                }
                updates.install.value = Install.Message("$reason. Try again.")
            }
        }
    }
}
