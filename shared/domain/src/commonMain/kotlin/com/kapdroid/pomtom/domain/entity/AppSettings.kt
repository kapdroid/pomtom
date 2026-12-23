package com.kapdroid.pomtom.domain.entity

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

data class AppSettings(
    val sessionConfig: SessionConfig = SessionConfig(),
    val theme: AppTheme = AppTheme.Default,
    val wallpaperId: String? = null,
    val motion: MotionIntensity = MotionIntensity.STANDARD,
    val firstRunComplete: Boolean = false,
    /** Volume of the focus sound. */
    val masterVolume: Float = 0.6f,
    /**
     * Identifier of the [com.kapdroid.pomtom.domain.entity.AudioTrack] that should auto-play
     * during FOCUS phases. `null` means the user has not chosen one (silent focus).
     */
    val focusAudioTrackId: String? = null,
    /** Shown while focusing. */
    val companion: CompanionType = CompanionType.Default,
) {
    val focus: Duration get() = sessionConfig.focus
    val shortBreak: Duration get() = sessionConfig.shortBreak
    val longBreak: Duration get() = sessionConfig.longBreak

    companion object {
        /** Preselected in onboarding, so the first session is not silent. */
        const val DEFAULT_SOUND_ID = "bundled_storm"

        val Defaults = AppSettings(
            sessionConfig = SessionConfig(
                focus = 25.minutes,
                shortBreak = 5.minutes,
                longBreak = 20.minutes,
                cyclesBeforeLong = 4,
                // Strict mode on out of the box — see SessionConfig.strictMode for the
                // rationale; AppSettings.Defaults is the single source of truth fed to
                // a fresh install before DataStore has anything written, so it must
                // agree with the data-class default.
                strictMode = true,
            ),
        )
    }
}
