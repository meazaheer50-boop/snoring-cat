package com.dailydua.tracker.platform

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dailydua.tracker.reminders.ReminderScheduler
import com.dailydua.tracker.ui.Pill
import com.dailydua.tracker.ui.theme.DuaType
import com.dailydua.tracker.ui.theme.Tokens
import kotlinx.coroutines.launch

/* The few pieces of screen that only make sense on Android. The iPhone app has its own version of this file. */

const val COUNTER_HINT = "Tap the circle or press volume down. Works with the screen off too."
const val SAVED_NOTE = "Your reminders, favourites, playlist and settings are saved automatically and come back if you reinstall the app."

/** Sheets stop above the navigation buttons. */
const val SHEET_TO_EDGE = false

fun backupNeedsAccess(): Boolean = AutoBackup.needsAccess

/** Asked once after a reinstall, when a backup file is on the phone but Android hides it from the app. */
@Composable
fun BackupAccessPrompt() {
    if (!AutoBackup.needsAccess) return
        val accessContext = androidx.compose.ui.platform.LocalContext.current
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {},
            containerColor = Tokens.colors.surface200,
            title = { Text("Bring your setup back", style = DuaType.title, color = Tokens.colors.ink) },
            text = {
                Text(
                    "Daily Dua keeps a backup of your reminders, favourites and settings on this phone. To read it, allow Daily Dua to access files, then come back. This is asked once.",
                    style = DuaType.body, color = Tokens.colors.inkMuted,
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    runCatching { accessContext.startActivity(AutoBackup.accessIntent()) }
                }) { Text("Allow", color = Tokens.colors.brand) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { AutoBackup.declineAccess() }) {
                    Text("Not now", color = Tokens.colors.inkMuted)
                }
            },
        )
}

/** Shown under the reminders when Android does not let the app set alarms to the minute. */
@Composable
fun ExactAlarmHint() {
    val context = LocalContext.current
    val c = Tokens.colors
    if (!ReminderScheduler.canScheduleExact(context)) {
        Text(
            "Tap here to allow exact alarms, so reminders arrive on the minute.",
            style = DuaType.caption.copy(fontWeight = FontWeight.SemiBold),
            color = c.brand,
            modifier = Modifier
                .padding(top = 6.dp, start = 4.dp)
                .clickable {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        context.startActivity(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).setData(Uri.parse("package:${context.packageName}")))
                    }
                },
        )
    }
}

/** Picks a backup file and restores from it. */
@Composable
fun RestoreBackup() {
    val restoreScope = androidx.compose.runtime.rememberCoroutineScope()
    val restoreContext = LocalContext.current
    val restorePicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val uri = result.data?.data
        if (uri != null) restoreScope.launch {
            val ok = AutoBackup.restoreFrom(uri)
            android.widget.Toast.makeText(
                restoreContext,
                if (ok) "Your setup is back" else "That file is not a Daily Dua backup",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }
    Pill(
        text = "Restore from a backup file",
        filled = false,
        modifier = Modifier.padding(top = 12.dp),
    ) { restorePicker.launch(AutoBackup.pickerIntent()) }
}

/** The dimmed screen shows behind the status bar while a sheet is open, so its icons are light. */
@Composable
fun LightIconsOverSheet() {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.LaunchedEffect(view) {
        (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let {
            androidx.core.view.WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = false
        }
    }
}

/** Keeps the screen-off counter ready while this zikr is open; leaving the app for another ends it. */
@Composable
fun ScreenOffCounting(id: String, title: String, total: Int) {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(id, total, lifecycle) {
        val counter = com.dailydua.tracker.playback.ZikrCounter
        if (counter.count(id) >= total) counter.reset(id)
        val power = context.getSystemService(android.os.PowerManager::class.java)
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_START ->
                    ZikrCounterService.start(context, id, title, total)
                // Stopped with the screen still on means another app is in front.
                androidx.lifecycle.Lifecycle.Event.ON_STOP ->
                    if (power.isInteractive) ZikrCounterService.stop(context)
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            ZikrCounterService.stop(context)
        }
    }
}

/**
 * While shown, volume down calls [onPress] instead of changing the volume, and the screen stays on.
 * The sheet lives in its own window, so the key is caught there; volume up keeps its normal job.
 */
@Composable
fun VolumeDownCounts(onPress: () -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val press by androidx.compose.runtime.rememberUpdatedState(onPress)
    androidx.compose.runtime.DisposableEffect(view) {
        val window = generateSequence(view.parent) { it.parent }
            .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>().firstOrNull()?.window
        val original = window?.callback
        if (window != null && original != null) {
            window.callback = object : android.view.Window.Callback by original {
                override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
                    if (event.keyCode != android.view.KeyEvent.KEYCODE_VOLUME_DOWN) return original.dispatchKeyEvent(event)
                    // Holding the key counts once.
                    if (event.action == android.view.KeyEvent.ACTION_DOWN && event.repeatCount == 0) press()
                    return true
                }
            }
        }
        val keptOn = view.keepScreenOn
        view.keepScreenOn = true
        onDispose {
            if (original != null) window.callback = original
            view.keepScreenOn = keptOn
        }
    }
}
