package com.dailydua.tracker.reminders

import com.dailydua.tracker.data.Reminder
import com.dailydua.tracker.data.SampleDuas
import com.dailydua.tracker.platform.AppContext
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

private const val DUA = "duaId"

/** iOS keeps repeating notifications itself, so a reminder needs setting once, not after every ring. */
object ReminderScheduler {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()
    private fun ids(r: Reminder) = (0..7).map { "${r.id}#$it" }

    /** For one reminder: a daily trigger (#0), or one a week for each chosen day (#1 to #7). */
    fun schedule(context: AppContext, r: Reminder) {
        cancel(context, r)
        if (!r.enabled || r.days and 127 == 0) return
        Notifications.ask() // iOS shows the question only the first time
        val content = UNMutableNotificationContent().apply {
            setTitle(r.label.ifBlank { "Time for your dua" })
            val dua = SampleDuas.all.firstOrNull { it.id == r.duaId }?.title
            setBody(dua?.let { "Tap to open: $it" } ?: "Tap to open your duas")
            setSound(UNNotificationSound.defaultSound)
            r.duaId?.let { setUserInfo(mapOf<Any?, Any?>(DUA to it)) }
        }
        fun add(n: Int, weekday: Int?) {
            val at = NSDateComponents().apply {
                hour = r.hour.toLong()
                minute = r.minute.toLong()
                weekday?.let { this.weekday = it.toLong() }
            }
            val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(at, repeats = true)
            center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier("${r.id}#$n", content, trigger), null)
        }
        if (r.days and 127 == 127) add(0, null)
        // The app counts Monday as day 0; iOS counts Sunday as 1 and Monday as 2.
        else for (i in 0..6) if (r.days and (1 shl i) != 0) add(i + 1, (i + 1) % 7 + 1)
    }

    fun cancel(context: AppContext, r: Reminder) = center.removePendingNotificationRequestsWithIdentifiers(ids(r))
}

object Notifications {
    private var delegate: Delegate? = null // iOS holds this weakly, so keep it here

    fun ask() = UNUserNotificationCenter.currentNotificationCenter()
        .requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { _, _ -> }

    /** Calls [onOpen] with the dua's id when a reminder is tapped. */
    fun listen(onOpen: (String) -> Unit) {
        delegate = Delegate(onOpen)
        UNUserNotificationCenter.currentNotificationCenter().delegate = delegate
    }

    private class Delegate(val onOpen: (String) -> Unit) : NSObject(), UNUserNotificationCenterDelegateProtocol {
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            didReceiveNotificationResponse: UNNotificationResponse,
            withCompletionHandler: () -> Unit,
        ) {
            val id = didReceiveNotificationResponse.notification.request.content.userInfo[DUA] as? String
            if (id != null) dispatch_async(dispatch_get_main_queue()) { onOpen(id) }
            withCompletionHandler()
        }

        /** Show reminders while the app is open too. */
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            willPresentNotification: UNNotification,
            withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
        ) = withCompletionHandler(UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionSound)
    }
}
