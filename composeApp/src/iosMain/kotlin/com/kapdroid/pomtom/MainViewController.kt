package com.kapdroid.pomtom

import com.kapdroid.pomtom.di.startKoinOnce
import androidx.compose.ui.window.ComposeUIViewController

@Suppress("FunctionName", "unused")
fun MainViewController() = startKoinOnce().let { ComposeUIViewController { App() } }
