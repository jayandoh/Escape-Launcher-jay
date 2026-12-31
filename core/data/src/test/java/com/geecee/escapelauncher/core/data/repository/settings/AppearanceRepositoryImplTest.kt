package com.geecee.escapelauncher.core.data.repository.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AppearanceRepositoryImplTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun TestScope.createDataStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(temporaryFolder.root, "test.preferences_pb")
        }

    @Test
    fun `app icons are off until they're turned on`() = runTest {
        val repository = AppearanceRepositoryImpl(createDataStore())

        assertEquals(false, repository.showAppIcons.first())
    }

    @Test
    fun `turning app icons on is saved as show_app_icons`() = runTest {
        val dataStore = createDataStore()
        val repository = AppearanceRepositoryImpl(dataStore)

        repository.setShowAppIcons(true)

        assertEquals(true, repository.showAppIcons.first())
        assertEquals(true, dataStore.data.first()[booleanPreferencesKey("show_app_icons")])
    }

    @Test
    fun `app icons aren't tinted until that's turned on`() = runTest {
        val repository = AppearanceRepositoryImpl(createDataStore())

        assertEquals(false, repository.tintAppIcons.first())
    }

    @Test
    fun `turning tinted app icons on is saved as tint_app_icons`() = runTest {
        val dataStore = createDataStore()
        val repository = AppearanceRepositoryImpl(dataStore)

        repository.setTintAppIcons(true)

        assertEquals(true, repository.tintAppIcons.first())
        assertEquals(true, dataStore.data.first()[booleanPreferencesKey("tint_app_icons")])
    }

    @Test
    fun `no icon pack is used until one is chosen`() = runTest {
        val repository = AppearanceRepositoryImpl(createDataStore())

        assertEquals("", repository.iconPack.first())
    }

    @Test
    fun `the chosen icon pack is saved as icon_pack`() = runTest {
        val dataStore = createDataStore()
        val repository = AppearanceRepositoryImpl(dataStore)

        repository.setIconPack("com.example.pack")

        assertEquals("com.example.pack", repository.iconPack.first())
        assertEquals("com.example.pack", dataStore.data.first()[stringPreferencesKey("icon_pack")])
    }
}
