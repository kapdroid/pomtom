package com.kapdroid.pomtom.designsystem.components

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

/**
 * Android actual — wraps the AndroidX `BackHandler`. A strict session
 * passes no [onBack], which swallows the press: the way out is the 3-second hold.
 */
@Composable
actual fun BackInterceptor(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}
