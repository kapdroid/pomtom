package com.kapdroid.pomtom.designsystem.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat

/** The screen that set the icons last. The one it replaced leaves later, and must not undo it. */
private var owner: Any? = null

@Composable
actual fun SystemBarIcons(darkStatus: Boolean, darkAfter: Boolean) {
    val window = LocalContext.current.findActivity()?.window ?: return
    DisposableEffect(window, darkStatus, darkAfter) {
        val me = Any()
        owner = me
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.isAppearanceLightStatusBars = darkStatus
        bars.isAppearanceLightNavigationBars = darkAfter
        onDispose { if (owner === me) bars.isAppearanceLightStatusBars = darkAfter }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
