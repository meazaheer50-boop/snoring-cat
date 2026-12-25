package com.dailydua.tracker.platform

import android.app.Activity
import android.content.Context
import android.graphics.BitmapFactory
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.dailydua.tracker.R
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/*
 * Everything the shared code needs from Android. The iPhone app (dua-ios) compiles the same screens and
 * data, and has its own version of this package with the same names. Keep Android imports in here.
 */

typealias AppContext = Context

@Composable
fun appContext(): AppContext = LocalContext.current.applicationContext

private val Context.duaPrefs by preferencesDataStore(name = "dua_prefs")
val AppContext.store: DataStore<Preferences> get() = duaPrefs

val ioDispatcher: CoroutineDispatcher = Dispatchers.IO

fun nowMillis(): Long = System.currentTimeMillis()
fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

/** Year, month and day in the Umm al-Qura calendar; null outside the years it covers. */
fun hijri(epochDay: Long): Triple<Int, Int, Int>? = runCatching {
    val h = HijrahDate.from(LocalDate.ofEpochDay(epochDay))
    Triple(h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.DAY_OF_MONTH))
}.getOrNull()

fun quranFont() = Font(R.font.amiri_quran)

fun loadAssetImage(context: AppContext, path: String): ImageBitmap? = runCatching {
    context.assets.open(path).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
}.getOrNull()

private fun zikr(context: AppContext) = context.applicationContext.getSharedPreferences("zikr", Context.MODE_PRIVATE)
fun savedTasbih(context: AppContext): Int = zikr(context).getInt(com.dailydua.tracker.data.Adhkar.TASBIH, 0)
fun saveTasbih(context: AppContext, count: Int) = zikr(context).edit().putInt(com.dailydua.tracker.data.Adhkar.TASBIH, count).apply()

fun reduceMotion(context: AppContext): Boolean = runCatching {
    AndroidSettings.Global.getFloat(context.contentResolver, AndroidSettings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}.getOrDefault(false)

fun showMessage(context: AppContext, text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) = androidx.activity.compose.BackHandler(enabled, onBack)

/** Dark icons in the system bars on a light theme, light ones on a dark theme. */
@Composable
fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}

@Composable
fun KeepScreenOn(on: Boolean) {
    val view = LocalView.current
    DisposableEffect(on) {
        view.keepScreenOn = on
        onDispose { view.keepScreenOn = false }
    }
}

/** Hides the status and navigation bars for full-screen reading. */
@Composable
fun SystemBarsHidden(hidden: Boolean) {
    val view = LocalView.current
    DisposableEffect(hidden) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (hidden) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }
}
