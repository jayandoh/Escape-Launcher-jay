package com.geecee.escapelauncher

import com.geecee.escapelauncher.core.domain.repository.settings.AppearanceRepository
import com.geecee.escapelauncher.core.domain.startup.GetAppInitializationStateUseCase
import com.geecee.escapelauncher.core.model.AppInitializationState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class GlobalViewModelTest {
    private val appearanceRepository: AppearanceRepository = mockk(relaxed = true)
    private val getAppInitializationStateUseCase: GetAppInitializationStateUseCase = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { getAppInitializationStateUseCase() } returns flowOf(AppInitializationState())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = GlobalViewModel(
        launcherBehaviorRepository = mockk(relaxed = true),
        onboardingRepository = mockk(relaxed = true),
        appearanceRepository = appearanceRepository,
        getAppInitializationStateUseCase = getAppInitializationStateUseCase
    )

    @Test
    fun `app icon settings are read before anything shows them`() {
        every { appearanceRepository.showAppIcons } returns flowOf(true)
        every { appearanceRepository.tintAppIcons } returns flowOf(true)

        val viewModel = createViewModel() // Nothing collects them

        assertEquals(true, viewModel.showAppIcons.value)
        assertEquals(true, viewModel.tintAppIcons.value)
    }
}
