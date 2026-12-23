package com.kapdroid.pomtom.platform.di

import com.kapdroid.pomtom.platform.ActivityHolder
import com.kapdroid.pomtom.platform.FocusModeController
import com.kapdroid.pomtom.platform.Haptics
import com.kapdroid.pomtom.platform.SessionNotifier
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformControllerModule: Module = module {
    single { ActivityHolder() }
    single { FocusModeController(activityHolder = get()) }
    single { Haptics(activityHolder = get()) }
    single { SessionNotifier(context = androidContext(), activityHolder = get()) }
}
