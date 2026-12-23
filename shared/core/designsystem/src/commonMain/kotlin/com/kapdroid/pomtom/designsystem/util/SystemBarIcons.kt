package com.kapdroid.pomtom.designsystem.util

import androidx.compose.runtime.Composable

/**
 * Dark or light status bar icons, whatever the phone's own theme is. [darkAfter] is what the theme
 * needs elsewhere: the navigation bar uses it, and the status bar once this leaves the screen.
 */
@Composable
expect fun SystemBarIcons(darkStatus: Boolean, darkAfter: Boolean = darkStatus)
