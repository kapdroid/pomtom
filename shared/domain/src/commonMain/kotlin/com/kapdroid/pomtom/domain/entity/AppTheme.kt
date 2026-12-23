package com.kapdroid.pomtom.domain.entity

enum class AppTheme(val displayName: String) {
    /** Ripe by day, Sundown when the phone is in dark mode. */
    AUTO("Auto"),
    RIPE("Ripe"),
    SUNDOWN("Sundown"),
    TOMATO("Tomato"),
    NIGHT("Night"),
    DUSK("Dusk"),
    PAPER("Paper"),
    FOREST("Forest"),
    ROSE("Rose"),
    MOCHA("Mocha"),
    CARBON("Carbon"),
    SAKURA("Sakura");

    companion object {
        val Default = AUTO
        fun fromIdOrDefault(id: String?): AppTheme = entries.firstOrNull { it.name == id } ?: Default
    }
}

enum class MotionIntensity { CALM, STANDARD, EXPRESSIVE }
