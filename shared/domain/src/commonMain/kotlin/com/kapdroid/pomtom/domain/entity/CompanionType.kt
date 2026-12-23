package com.kapdroid.pomtom.domain.entity

/**
 * Who keeps you company during a focus. Stored by enum [name], so add entries but never rename them;
 * an unknown name falls back to [Default].
 */
enum class CompanionType {
    /** Only the timer. */
    OFF,

    /** Ripens as the focus goes on. The sunset scene plays this part in the Sundown theme. */
    TOMATO,

    // Bundled animations, see CompanionAssets.
    MEDITATING_FOX,
    MOON_CAT,
    PLAYFUL_CAT;

    companion object {
        val Default: CompanionType = TOMATO
    }
}
