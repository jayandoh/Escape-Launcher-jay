package com.geecee.escapelauncher.feature.settings.mainpage

import com.geecee.escapelauncher.core.domain.repository.settings.AppearanceRepository
import com.geecee.escapelauncher.core.domain.repository.settings.SearchSettingsRepository
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainSettingsPageViewModelTest {

    /** Keeps search settings in memory, so tests can check what was saved */
    private class FakeSearchSettingsRepository : SearchSettingsRepository {
        override val showSearchBox = MutableStateFlow(true)
        override suspend fun setShowSearchBox(enabled: Boolean) { showSearchBox.value = enabled }
        override val searchAutoOpen = MutableStateFlow(true)
        override suspend fun setSearchAutoOpen(enabled: Boolean) { searchAutoOpen.value = enabled }
        override val automaticallyOpenAppsInSearch = MutableStateFlow(true)
        override suspend fun setAutomaticallyOpenAppsInSearch(enabled: Boolean) { automaticallyOpenAppsInSearch.value = enabled }
        override val showHiddenAppsInSearch = MutableStateFlow(false)
        override suspend fun setShowHiddenAppsInSearch(enabled: Boolean) { showHiddenAppsInSearch.value = enabled }
        override val swipeUpToSearch = MutableStateFlow(false)
        override suspend fun setSwipeUpToSearch(enabled: Boolean) { swipeUpToSearch.value = enabled }
        override val swipeUpAreaHeightDp = MutableStateFlow<Float?>(null)
        override suspend fun setSwipeUpAreaHeightDp(heightDp: Float?) { swipeUpAreaHeightDp.value = heightDp }
    }

    private val appearanceRepository: AppearanceRepository = mockk(relaxed = true)
    private val searchSettings = FakeSearchSettingsRepository()
    private lateinit var viewModel: MainSettingsPageViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = MainSettingsPageViewModel(
            appsRepository = mockk(relaxed = true),
            appearanceRepository = appearanceRepository,
            clockRepository = mockk(relaxed = true),
            launcherBehaviorRepository = mockk(relaxed = true),
            searchSettingsRepository = searchSettings,
            screenTimeSettingsRepository = mockk(relaxed = true),
            weatherSettingsRepository = mockk(relaxed = true),
            getIsDefaultLauncherUseCase = mockk(relaxed = true),
            setDefaultLauncherUseCase = mockk(relaxed = true),
            systemActionsRepository = mockk(relaxed = true),
            appConfiguration = mockk(relaxed = true)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `turning swipe up to search on turns off the search box and Automatically Open Search but not Quick search`() {
        viewModel.setSwipeUpToSearch(true)

        assertEquals(true, searchSettings.swipeUpToSearch.value)
        assertEquals(false, searchSettings.showSearchBox.value)
        assertEquals(false, searchSettings.searchAutoOpen.value)
        assertEquals(true, searchSettings.automaticallyOpenAppsInSearch.value)
    }

    @Test
    fun `turning swipe up to search off leaves the other search options alone`() {
        viewModel.setSwipeUpToSearch(false)

        assertEquals(false, searchSettings.swipeUpToSearch.value)
        assertEquals(true, searchSettings.showSearchBox.value)
        assertEquals(true, searchSettings.searchAutoOpen.value)
        assertEquals(true, searchSettings.automaticallyOpenAppsInSearch.value)
    }

    @Test
    fun `turning app icons on saves it`() {
        viewModel.setShowAppIcons(true)

        coVerify { appearanceRepository.setShowAppIcons(true) }
    }
}
