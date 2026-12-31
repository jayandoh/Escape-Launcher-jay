package com.geecee.escapelauncher.feature.settings.iconpack

import com.geecee.escapelauncher.core.domain.repository.android.IconPackRepository
import com.geecee.escapelauncher.core.model.IconPack
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class IconPackViewModelTest {
    private val iconPackRepository: IconPackRepository = mockk()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `refreshing finds packs installed since the last time`() {
        val lines = IconPack("com.example.lines", "Lines")
        coEvery { iconPackRepository.getIconPacks() } returnsMany listOf(emptyList(), listOf(lines))
        val viewModel = IconPackViewModel(iconPackRepository)
        assertNull(viewModel.iconPacks.value)

        viewModel.refresh()
        assertEquals(emptyList<IconPack>(), viewModel.iconPacks.value)

        viewModel.refresh()
        assertEquals(listOf(lines), viewModel.iconPacks.value)
    }
}
