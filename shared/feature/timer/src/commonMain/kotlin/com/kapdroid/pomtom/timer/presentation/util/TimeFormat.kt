package com.kapdroid.pomtom.timer.presentation.util


object TimeFormat {
    fun mmss(milliseconds: Long): String {
        val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return buildString {
            if (minutes < 10L) append('0')
            append(minutes)
            append(':')
            if (seconds < 10L) append('0')
            append(seconds)
        }
    }
}
