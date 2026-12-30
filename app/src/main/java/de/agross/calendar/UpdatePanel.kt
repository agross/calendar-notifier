package de.agross.calendar

import android.content.Intent
import androidx.core.net.toUri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*

@Composable
internal fun MainActivity.rememberChecks(app: Notifier): Checks? {
    val updates = app.updates
    LaunchedEffect(updates) {
        withContext(Dispatchers.IO) { UpdateJob.schedule(app) }
    }
    LaunchedEffect(updates) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            updates.install.collect { state ->
                if (state is Install.Prompt) {
                    updates.install.value = Install.Waiting
                    try {
                        startActivity(state.intent)
                    } catch (e: RuntimeException) {
                        Log.w(UPDATE_LOG, "Opening install confirmation failed", e)
                        updates.promptFailed(state.session)
                    }
                }
            }
        }
    }
    return produceState<Checks?>(null, updates) {
        value = withContext(Dispatchers.IO) { updates.checks }
    }.value
}

@Composable
internal fun UpdatePanel(updates: AppUpdates, checks: Checks, showCheck: Boolean) {
    val checked by checks.state.collectAsState()
    val install by updates.install.collectAsState()
    val offer = checked.offer
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var manual by rememberSaveable { mutableStateOf(false) }
    if (!showCheck && !manual && !checking && offer == null && install == Install.Idle) return
    var problem by remember { mutableStateOf<String?>(null) }
    var limited by remember(checked.retryAt) { mutableStateOf(checked.retryAt > System.currentTimeMillis()) }
    LaunchedEffect(checked.retryAt) {
        while (limited) {
            delay((checked.retryAt - System.currentTimeMillis()).coerceIn(1, 60000))
            limited = checked.retryAt > System.currentTimeMillis()
        }
    }
    var requested by rememberSaveable { mutableStateOf<String?>(null) }
    val access = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (offer != null && requested == offer.version && install == Install.Access) {
            updates.download(offer) // Rechecks permission; denial never reopens settings.
        }
        requested = null
    }
    fun open(intent: Intent, message: String, setting: Boolean = false) {
        problem = null
        try {
            if (setting) access.launch(intent) else context.startActivity(intent)
        } catch (e: RuntimeException) {
            Log.w(UPDATE_LOG, "Opening ${intent.action} for ${intent.data} failed", e)
            problem = message
        }
    }

    Caption(if (offer == null) "App updates" else
        "Update ${offer.version}" + if (checked.failed) " · Last known" else "")
    when (val state = install) {
        is Install.Download -> {
            LinearProgressIndicator()
            Hint("Downloading ${state.version} · ${state.bytes / 1024} KiB")
            TextButton(updates::cancel) { Text("Cancel download") }
            return
        }
        Install.Waiting, is Install.Prompt -> {
            Hint("Waiting for Android installation confirmation")
            return
        }
        is Install.Message -> Hint(state.text)
        Install.Access, Install.Idle -> Unit
    }
    problem?.let { Hint(it) }
    if (offer != null && (install as? Install.Message)?.verificationFailed != true) {
        offer.notes?.takeIf { it.isNotBlank() }?.let { notes ->
            var expanded by remember(offer.version) { mutableStateOf(false) }
            Text(notes, maxLines = if (expanded) Int.MAX_VALUE else 3)
            TextButton({ expanded = !expanded }) { Text(if (expanded) "Show less" else "Show release notes") }
        }
        Action("Download and install", !checking) {
            problem = null
            updates.download(offer)
        }
        var allowed by remember(offer.version, install) { mutableStateOf(context.packageManager.canRequestPackageInstalls()) }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            allowed = context.packageManager.canRequestPackageInstalls()
        }
        if (!allowed) {
            Hint("Allow Calendar Notifier to install apps from this source. Android will ask you to confirm each update.")
            TextButton({
                requested = offer.version.takeIf { install == Install.Access }
                open(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri()),
                    "Cannot open installation settings on this device.", true)
            }) { Text("Open installation settings") }
        }
        TextButton({
            open(Intent(Intent.ACTION_VIEW, offer.url.toUri()), "No app could open this download. Try again.")
        }) { Text("Download APK in browser") }
    }
    if (checking) LinearProgressIndicator()
    else if (manual && checked.failed) Hint("Could not check for updates. Try again.")
    else if (manual && offer == null) Hint("No newer release available")
    if (limited) Hint("GitHub limit · Try again ${checked.retryAt.fmt("dd MMM HH:mm:ss")}")
    TextButton(enabled = !limited && !checking, onClick = {
        checking = true
        problem = null
        scope.launch {
            try {
                val result = checks.start().await()
                if (!result.failed) updates.install.value = Install.Idle
                manual = true
            } finally {
                checking = false
            }
        }
    }) { Text(if (checking) "Checking…" else if (manual && checked.failed) "Retry" else "Check for updates") }
}
