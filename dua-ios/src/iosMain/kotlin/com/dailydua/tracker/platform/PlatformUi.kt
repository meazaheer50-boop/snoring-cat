package com.dailydua.tracker.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.dailydua.tracker.playback.ZikrCounter

const val COUNTER_HINT = "Tap the circle for each one. The screen stays on while you count."

// iPhone backups include the app's saved settings, so there is no backup file to manage.
const val SAVED_NOTE = "Your reminders, favourites, playlist and settings are saved on this phone. If you use iCloud Backup, they are part of it."

/** Sheets reach the bottom edge, behind the home bar, as iPhone sheets do. */
const val SHEET_TO_EDGE = true

fun backupNeedsAccess(): Boolean = false

@Composable
fun BackupAccessPrompt() = Unit

@Composable
fun ExactAlarmHint() = Unit

@Composable
fun RestoreBackup() = Unit

@Composable
fun LightIconsOverSheet() = DisposableEffect(Unit) {
    StatusBar.sheet(true)
    onDispose { StatusBar.sheet(false) }
}

/** iPhones do not give apps the volume button, or let them count with the screen off, so only the reset is kept. */
@Composable
fun ScreenOffCounting(id: String, title: String, total: Int) = DisposableEffect(id, total) {
    if (ZikrCounter.count(id) >= total) ZikrCounter.reset(id)
    onDispose { }
}

/** The screen stays on while counting; taps do the counting. */
@Composable
fun VolumeDownCounts(onPress: () -> Unit) = KeepScreenOn(true)
