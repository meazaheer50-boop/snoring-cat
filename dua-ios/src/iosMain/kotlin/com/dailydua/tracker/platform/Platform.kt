package com.dailydua.tracker.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.platform.Font
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.dailydua.tracker.data.Day
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import okio.Path.Companion.toPath
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSCalendarIdentifierIslamicUmmAlQura
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSTimeZone
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.timeZoneForSecondsFromGMT
import platform.UIKit.NSTextAlignmentCenter
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityAnnouncementNotification
import platform.UIKit.UIAccessibilityPostNotification
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UIFont
import platform.UIKit.UILabel
import platform.UIKit.UIStatusBarStyle
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.UIView
import platform.UIKit.UIViewController
import platform.posix.memcpy

/*
 * iPhone versions of what the shared code needs from the phone. The names match
 * dua-tracker/app/src/main/java/com/dailydua/tracker/platform; when one changes, change the other.
 */

/** Android passes a Context around; an iPhone app needs nothing like it. */
object AppContext

@Composable
fun appContext(): AppContext = AppContext

private val duaPrefs: DataStore<Preferences> by lazy {
    PreferenceDataStoreFactory.createWithPath {
        val dir: NSURL = NSFileManager.defaultManager.URLForDirectory(
            NSApplicationSupportDirectory, NSUserDomainMask, null, true, null,
        )!!
        "${dir.path}/dua_prefs.preferences_pb".toPath()
    }
}
val AppContext.store: DataStore<Preferences> get() = duaPrefs

val ioDispatcher: CoroutineDispatcher = Dispatchers.IO

fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

fun todayEpochDay(): Long {
    val c = NSCalendar(NSCalendarIdentifierGregorian)
        .components(NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay, NSDate())
    return Day.of(c.year.toInt(), c.month.toInt(), c.day.toInt()).epoch
}

/** Year, month and day in the Umm al-Qura calendar. */
fun hijri(epochDay: Long): Triple<Int, Int, Int>? {
    val calendar = NSCalendar(NSCalendarIdentifierIslamicUmmAlQura)
    calendar.timeZone = NSTimeZone.timeZoneForSecondsFromGMT(0)
    val c = calendar.components(
        NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
        NSDate.dateWithTimeIntervalSince1970(epochDay * 86400.0 + 43200),
    )
    return Triple(c.year.toInt(), c.month.toInt(), c.day.toInt()).takeIf { it.second in 1..12 }
}

/** A file from the app's assets folder, such as audio/mulk.mp3. */
internal fun assetUrl(path: String): NSURL? =
    NSBundle.mainBundle.resourceURL?.URLByAppendingPathComponent("assets/$path")
        ?.takeIf { NSFileManager.defaultManager.fileExistsAtPath(it.path!!) }

internal fun NSData.toBytes(): ByteArray = ByteArray(length.toInt()).also { out ->
    if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), bytes, length) }
}

internal fun assetBytes(path: String): ByteArray? = assetUrl(path)?.let { NSData.dataWithContentsOfURL(it) }?.toBytes()

internal val quranFontBytes: ByteArray by lazy {
    val url = NSBundle.mainBundle.URLForResource("amiri_quran", "ttf")
    checkNotNull(url?.let { NSData.dataWithContentsOfURL(it) }) { "The Quran font is missing from the app" }.toBytes()
}

fun quranFont() = Font("amiri_quran", getData = { quranFontBytes })

fun loadAssetImage(context: AppContext, path: String): ImageBitmap? = runCatching {
    assetBytes(path)?.let { org.jetbrains.skia.Image.makeFromEncoded(it).toComposeImageBitmap() }
}.getOrNull()

private const val TASBIH_KEY = "zikr_tasbih"
fun savedTasbih(context: AppContext): Int = NSUserDefaults.standardUserDefaults.integerForKey(TASBIH_KEY).toInt()
fun saveTasbih(context: AppContext, count: Int) = NSUserDefaults.standardUserDefaults.setInteger(count.toLong(), TASBIH_KEY)

fun reduceMotion(context: AppContext): Boolean = UIAccessibilityIsReduceMotionEnabled()

/** A short note near the bottom of the screen that fades by itself. */
fun showMessage(context: AppContext, text: String) {
    val root = StatusBar.controller?.view?.window ?: return
    val label = UILabel()
    label.text = text
    label.textAlignment = NSTextAlignmentCenter
    label.textColor = UIColor.whiteColor
    label.backgroundColor = UIColor.blackColor.colorWithAlphaComponent(0.8)
    label.font = UIFont.systemFontOfSize(15.0)
    label.sizeToFit()
    val (w, h) = root.bounds.useContents { size.width to size.height }
    val own = label.bounds.useContents { size.width } + 36
    label.setFrame(CGRectMake((w - own) / 2, h - 150, own, 40.0))
    label.layer.cornerRadius = 20.0
    label.clipsToBounds = true
    root.addSubview(label)
    UIAccessibilityPostNotification(UIAccessibilityAnnouncementNotification, text)
    UIView.animateWithDuration(0.4, delay = 1.6, options = 0u, animations = { label.alpha = 0.0 }) { label.removeFromSuperview() }
}

/** Swiping from the left edge goes back, as in other iPhone apps. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) =
    androidx.compose.ui.backhandler.BackHandler(enabled, onBack)

/** What the status bar should look like now; the app's one view controller asks here. */
internal object StatusBar {
    var controller: UIViewController? = null
    private var dark = false
    private var sheets = 0
    var hidden = false
        private set
    val style: UIStatusBarStyle get() = if (dark || sheets > 0) UIStatusBarStyleLightContent else UIStatusBarStyleDarkContent

    fun setDark(on: Boolean) { if (dark != on) { dark = on; refresh() } }
    fun setHidden(on: Boolean) { if (hidden != on) { hidden = on; refresh() } }
    fun sheet(open: Boolean) { sheets += if (open) 1 else -1; refresh() }
    private fun refresh() { controller?.setNeedsStatusBarAppearanceUpdate() }
}

@Composable
fun SystemBarIcons(dark: Boolean) = SideEffect { StatusBar.setDark(dark) }

@Composable
fun KeepScreenOn(on: Boolean) = DisposableEffect(on) {
    UIApplication.sharedApplication.idleTimerDisabled = on
    onDispose { UIApplication.sharedApplication.idleTimerDisabled = false }
}

@Composable
fun SystemBarsHidden(hidden: Boolean) = DisposableEffect(hidden) {
    StatusBar.setHidden(hidden)
    onDispose { StatusBar.setHidden(false) }
}
