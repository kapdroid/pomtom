package com.kapdroid.pomtom.di

import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatformTools

/**
 * One dependency graph per process, not per screen: the process outlives the activity while a sound
 * plays, and a second graph would open the settings file twice, which crashes.
 */
fun startKoinOnce() {
    if (KoinPlatformTools.defaultContext().getOrNull() != null) return
    startKoin {
        platformKoinConfig()
        modules(appModule)
    }
}
