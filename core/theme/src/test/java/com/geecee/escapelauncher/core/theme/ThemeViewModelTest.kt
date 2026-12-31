package com.geecee.escapelauncher.core.theme

import com.geecee.escapelauncher.core.domain.repository.settings.AppearanceRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThemeViewModelTest {
    private val appearanceRepository: AppearanceRepository = mockk(relaxed = true)
    private lateinit var viewModel: ThemeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = ThemeViewModel(appearanceRepository, setWallpaperUseCase = mockk(relaxed = true))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `turning app icons on saves it`() {
        viewModel.setShowAppIcons(true)

        coVerify { appearanceRepository.setShowAppIcons(true) }
    }

    @Test
    fun `turning tinted app icons on saves it`() {
        viewModel.setTintAppIcons(true)

        coVerify { appearanceRepository.setTintAppIcons(true) }
    }

    @Test
    fun `choosing an icon pack saves it`() {
        viewModel.setIconPack("com.example.pack")

        coVerify { appearanceRepository.setIconPack("com.example.pack") }
    }
}
