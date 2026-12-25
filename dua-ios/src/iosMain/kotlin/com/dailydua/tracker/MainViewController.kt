package com.dailydua.tracker

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.uikit.ComposeUIViewControllerDelegate
import androidx.compose.ui.window.ComposeUIViewController
import com.dailydua.tracker.platform.AppContext
import com.dailydua.tracker.platform.StatusBar
import com.dailydua.tracker.playback.PlayerHub
import com.dailydua.tracker.playback.ZikrCounter
import com.dailydua.tracker.reminders.Notifications
import com.dailydua.tracker.ui.DuaApp
import com.dailydua.tracker.ui.LocalAskNotifications
import platform.UIKit.UIStatusBarStyle
import platform.UIKit.UIViewController

/** The dua to open when the app was started from a reminder. */
internal var launchDuaId by mutableStateOf<String?>(null)

/** The whole app as one screen, for the Swift side to show. */
fun mainViewController(): UIViewController {
    ZikrCounter.restore(AppContext)
    PlayerHub.init(AppContext)
    Notifications.listen { launchDuaId = it }
    val controller = ComposeUIViewController(
        configure = {
            delegate = object : ComposeUIViewControllerDelegate {
                override val preferredStatusBarStyle: UIStatusBarStyle get() = StatusBar.style
                override val prefersStatusBarHidden: Boolean get() = StatusBar.hidden
            }
        },
    ) {
        CompositionLocalProvider(LocalAskNotifications provides { Notifications.ask() }) {
            DuaApp(launchDuaId = launchDuaId, onLaunchHandled = { launchDuaId = null })
        }
    }
    StatusBar.controller = controller
    return controller
}
