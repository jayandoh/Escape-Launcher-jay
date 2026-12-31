package com.geecee.escapelauncher

import com.geecee.escapelauncher.core.domain.repository.android.IconPackIcons
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SelectedIconPackTest {
    private val setting = MutableSharedFlow<String>(replay = 1)
    private val installed = mutableMapOf<String, IconPackIcons>("lines" to mockk(), "dots" to mockk())
    private var changes = 0

    private fun TestScope.createPack() = SelectedIconPack(
        setting = setting,
        scope = backgroundScope,
        openIconPack = { installed[it] },
        onChanged = { changes++ }
    )

    @Test
    fun `icons wait until the setting is read`() = runTest(UnconfinedTestDispatcher()) {
        val pack = createPack()
        val icons = async { pack.icons() }
        assertFalse(icons.isCompleted)

        setting.emit("lines")

        assertSame(installed["lines"], icons.await())
        assertEquals("nothing was loaded before that needs dropping", 0, changes)
    }

    @Test
    fun `without a chosen pack there are no pack icons`() = runTest(UnconfinedTestDispatcher()) {
        setting.emit("")

        assertNull(createPack().icons())
    }

    @Test
    fun `choosing another pack switches to its icons`() = runTest(UnconfinedTestDispatcher()) {
        setting.emit("lines")
        val pack = createPack()

        setting.emit("dots")

        assertSame(installed["dots"], pack.icons())
        assertEquals(1, changes)
    }

    @Test
    fun `an updated pack is opened again`() = runTest(UnconfinedTestDispatcher()) {
        setting.emit("lines")
        val pack = createPack()
        val updated: IconPackIcons = mockk()
        installed["lines"] = updated

        pack.onPackageChanged("lines")

        assertSame(updated, pack.icons())
        assertEquals(1, changes)
    }

    @Test
    fun `an uninstalled pack is no longer used`() = runTest(UnconfinedTestDispatcher()) {
        setting.emit("lines")
        val pack = createPack()
        installed.remove("lines")

        pack.onPackageChanged("lines")

        assertNull(pack.icons())
    }

    @Test
    fun `changes to other apps don't matter`() = runTest(UnconfinedTestDispatcher()) {
        setting.emit("lines")
        val pack = createPack()

        pack.onPackageChanged("calendar")

        assertEquals(0, changes)
    }
}
