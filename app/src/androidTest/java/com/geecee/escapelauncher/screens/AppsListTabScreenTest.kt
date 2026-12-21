package com.geecee.escapelauncher.screens

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.geecee.escapelauncher.core.theme.EscapeThemePreview
import com.geecee.escapelauncher.core.ui.composables.TabbedScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppsListTabScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private var isOpen by mutableStateOf(true)

    private fun archiveContent() = composeTestRule.onNodeWithText("Archived app")

    private fun openArchiveTab() {
        composeTestRule.setContent {
            EscapeThemePreview {
                AppsListTabScreen(
                    isOpen = isOpen,
                    scrollState = rememberLazyListState(),
                    appListItems = emptyList(),
                    apps = emptyList(),
                    searchText = "",
                    searchExpanded = false,
                    showSearchBox = false,
                    appsAlignment = Alignment.Start,
                    showScreenTimeApp = false,
                    showWallpaper = false,
                    onSearchExpandedChanged = {},
                    onSearchTextChanged = {},
                    appsListTabs = listOf(
                        TabbedScreen(title = "Archive", icon = Icons.Rounded.Archive, content = { Text("Archived app") })
                    ),
                    handleAppClick = {},
                    handleAppLongClick = {},
                    hapticFeedbackEnabled = false
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Archive").performClick()
        archiveContent().assertIsDisplayed()
    }

    @Test
    fun opensOnAllApps_afterItWasClosedOnAnotherTab() {
        openArchiveTab()

        isOpen = false
        composeTestRule.waitForIdle()
        isOpen = true
        composeTestRule.waitForIdle()

        archiveContent().assertIsNotDisplayed()
    }

    @Test
    fun staysOnItsTab_whileOpen() {
        openArchiveTab()

        composeTestRule.waitForIdle()

        archiveContent().assertIsDisplayed()
    }
}
