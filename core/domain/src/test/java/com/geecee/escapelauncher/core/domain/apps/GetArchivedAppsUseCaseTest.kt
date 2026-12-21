package com.geecee.escapelauncher.core.domain.apps

import com.geecee.escapelauncher.core.domain.repository.android.AppsRepository
import com.geecee.escapelauncher.core.domain.repository.db.ModifiedAppsRepository
import com.geecee.escapelauncher.core.model.InstalledApp
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetArchivedAppsUseCaseTest {

    private fun app(id: String, archived: Boolean): InstalledApp = mockk {
        every { packageName } returns id
        every { isArchived } returns archived
    }

    private val installed = app("installed", archived = false)
    private val archived = app("archived", archived = true)
    private val apps = MutableStateFlow(listOf(installed, archived))

    private fun useCase(hidden: List<String> = emptyList()) = GetArchivedAppsUseCase(
        mockk<AppsRepository> { every { mainUserApps } returns apps },
        mockk<ModifiedAppsRepository> { every { getHiddenPackageIdsFlow() } returns flowOf(hidden) }
    )

    @Test
    fun `returns only archived apps`() = runTest {
        assertEquals(listOf(archived), useCase()().first())
    }

    @Test
    fun `leaves out hidden apps`() = runTest {
        assertEquals(emptyList<InstalledApp>(), useCase(hidden = listOf("archived"))().first())
    }

    @Test
    fun `drops an app once it is restored`() = runTest {
        val getArchivedApps = useCase()
        apps.value = listOf(installed, app("archived", archived = false))

        assertEquals(emptyList<InstalledApp>(), getArchivedApps().first())
    }
}
