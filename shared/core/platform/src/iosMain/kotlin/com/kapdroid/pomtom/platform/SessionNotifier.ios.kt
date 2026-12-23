package com.kapdroid.pomtom.platform

import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

private const val DONE_ID = "session_done"

/** iOS has no ticking notification without a Live Activity widget, so only the alert is delivered. */
actual class SessionNotifier {
    private var wanted: UNNotificationRequest? = null
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    actual fun showRunning(title: String, endsAtMs: Long, doneTitle: String, doneText: String) {
        val seconds = endsAtMs / 1000.0 - NSDate().timeIntervalSince1970
        if (seconds <= 0) return
        val content = UNMutableNotificationContent().apply {
            setTitle(doneTitle)
            setBody(doneText)
            setSound(UNNotificationSound.defaultSound)
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false)
        val request = UNNotificationRequest.requestWithIdentifier(DONE_ID, content, trigger)
        wanted = request
        // iOS refuses requests made before the user has answered, so add it from the answer. By then
        // the session may have been paused or stopped.
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { granted, _ ->
            if (granted && wanted === request) center.addNotificationRequest(request, null)
        }
    }

    actual fun showPaused(title: String, text: String) = clear()

    actual fun clear() {
        wanted = null
        center.removePendingNotificationRequestsWithIdentifiers(listOf(DONE_ID))
    }
}
