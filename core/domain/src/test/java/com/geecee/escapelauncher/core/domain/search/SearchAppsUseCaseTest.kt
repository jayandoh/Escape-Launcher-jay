package com.geecee.escapelauncher.core.domain.search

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

class SearchAppsUseCaseTest {

    private fun app(name: String, archived: Boolean = false): InstalledApp = mockk {
        every { displayName } returns name
        every { packageName } returns "pkg.${name.lowercase()}"
        every { isArchived } returns archived
    }

    private val spotify = app("Spotify")
    private val speedtest = app("Speedtest", archived = true)

    private suspend fun search(query: String, showHidden: Boolean = false, hidden: List<String> = emptyList()) =
        SearchAppsUseCase(
            mockk<AppsRepository> {
                every { mainUserApps } returns MutableStateFlow(listOf(spotify, speedtest))
            },
            mockk<ModifiedAppsRepository> {
                every { getHiddenPackageIdsFlow() } returns flowOf(hidden)
            }
        )(flowOf(query), flowOf(showHidden)).first()

    @Test
    fun `the full list leaves out archived apps`() = runTest {
        assertEquals(listOf(spotify), search(""))
    }

    @Test
    fun `search results leave out archived apps`() = runTest {
        assertEquals(listOf(spotify), search("sp"))
    }

    @Test
    fun `showing hidden apps in search does not bring back archived ones`() = runTest {
        assertEquals(listOf(spotify), search("sp", showHidden = true, hidden = listOf("pkg.speedtest")))
    }
}
