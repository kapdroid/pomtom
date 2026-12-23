package com.kapdroid.pomtom.timer.di

import com.kapdroid.pomtom.timer.SessionFinisher
import com.kapdroid.pomtom.timer.SessionNotificationController
import com.kapdroid.pomtom.timer.presentation.CelebrateViewModel
import com.kapdroid.pomtom.timer.presentation.HomeViewModel
import com.kapdroid.pomtom.timer.presentation.SessionTickerService
import com.kapdroid.pomtom.timer.presentation.SessionViewModel
import com.kapdroid.pomtom.timer.presentation.observeAmbientStatus
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val timerModule = module {
    single { SessionTickerService(clock = get()) }
    single { SessionFinisher(observeActiveSession = get(), completeSession = get(), clock = get()) }
    single { SessionNotificationController(observeActiveSession = get(), notifier = get()) }
    viewModel {
        HomeViewModel(
            observeActiveSession = get(),
            startFocus = get(),
            updateSessionConfig = get(),
            settingsRepository = get(),
            goalsRepository = get(),
            sessionRepository = get(),
            clock = get(),
            ambientStatus = observeAmbientStatus(engine = get(), library = get(), settings = get()),
        )
    }
    viewModel {
        SessionViewModel(
            observeActiveSession = get(),
            pauseSession = get(),
            resumeSession = get(),
            completeSession = get(),
            abortSession = get(),
            startSession = get(),
            settingsRepository = get(),
            goalsRepository = get(),
            ticker = get(),
            clock = get(),
            ambientStatus = observeAmbientStatus(engine = get(), library = get(), settings = get()),
        )
    }
    viewModel {
        CelebrateViewModel(
            goalsRepository = get(),
            sessionRepository = get(),
            settingsRepository = get(),
            startSession = get(),
        )
    }
}
