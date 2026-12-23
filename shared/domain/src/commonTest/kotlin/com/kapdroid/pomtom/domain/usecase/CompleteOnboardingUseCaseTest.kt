package com.kapdroid.pomtom.domain.usecase

import com.kapdroid.pomtom.domain.entity.AppTheme
import com.kapdroid.pomtom.domain.fakes.FakeSettingsRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CompleteOnboardingUseCaseTest {
    private val settings = FakeSettingsRepository()

    @Test fun `the chosen sound is saved with the first run`() = runTest {
        CompleteOnboardingUseCase(settings)("bundled_ocean")
        assertEquals("bundled_ocean", settings.current().focusAudioTrackId)
        assertTrue(settings.current().firstRunComplete)
    }

    @Test fun `silence stays silent`() = runTest {
        CompleteOnboardingUseCase(settings)(null)
        assertNull(settings.current().focusAudioTrackId)
    }

    @Test fun `themes picked before this version are kept`() {
        listOf("DUSK", "PAPER", "FOREST", "ROSE", "MOCHA", "CARBON", "SAKURA").forEach {
            assertEquals(it, AppTheme.fromIdOrDefault(it).name)
        }
        assertEquals(AppTheme.AUTO, AppTheme.fromIdOrDefault(null))
    }
}
