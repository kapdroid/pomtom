package com.kapdroid.pomtom.platform

/**
 * The system-level face of a session: a live countdown while it runs, and an alert when the
 * time is up. The alert is handed to the OS up front, so it fires even if the app is killed.
 */
expect class SessionNotifier {
    fun showRunning(title: String, endsAtMs: Long, doneTitle: String, doneText: String)
    fun showPaused(title: String, text: String)

    /** The session is over: remove the countdown, and the alert too if time was not up yet. */
    fun clear()
}
