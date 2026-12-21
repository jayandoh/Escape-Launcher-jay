package com.geecee.escapelauncher.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.SoftwareKeyboardController
import com.geecee.escapelauncher.core.model.InstalledApp
import com.geecee.escapelauncher.core.ui.composables.TabDisplay
import com.geecee.escapelauncher.core.ui.composables.TabbedScreen
import com.geecee.escapelauncher.core.ui.utils.doHapticFeedBack
import com.geecee.escapelauncher.feature.appslist.AppListItem
import com.geecee.escapelauncher.feature.appslist.AppsList

/**
 * The apps list page with its tabs. It stays composed while other pages are shown.
 *
 * @param isOpen whether any of the page can be seen
 */
@Composable
fun AppsListTabScreen(
    isOpen: Boolean,
    scrollState: LazyListState,
    appListItems: List<AppListItem>,
    apps: List<InstalledApp>,
    searchText: String,
    searchExpanded: Boolean,
    showSearchBox: Boolean,
    appsAlignment: Alignment.Horizontal,
    showScreenTimeApp: Boolean,
    showWallpaper: Boolean,
    onSearchExpandedChanged: (Boolean) -> Unit,
    onSearchTextChanged: (String) -> Unit,
    appsListTabs: List<TabbedScreen?>,
    handleAppClick: (InstalledApp) -> Unit,
    handleAppLongClick: (InstalledApp) -> Unit,
    hapticFeedbackEnabled: Boolean
) {
    val selectedTabIndex = remember { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current

    // The selected tab can go away, e.g. "Archive" once its last app is restored
    val lastTabIndex = appsListTabs.count { it != null }
    LaunchedEffect(lastTabIndex) {
        if (selectedTabIndex.intValue > lastTabIndex) selectedTabIndex.intValue = 0
    }

    // Always opens on "All Apps"
    LaunchedEffect(isOpen) {
        if (!isOpen) selectedTabIndex.intValue = 0
    }

    // This bit is responsible for closing the keyboard and the search box when you press back
    val isImeVisible = WindowInsets.isImeVisible
    var keyboardWasVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isImeVisible, searchExpanded) {
        if (searchExpanded && isImeVisible) {
            keyboardWasVisible = true
        } else if (searchExpanded && keyboardWasVisible) {
            onSearchExpandedChanged(false)
            keyboardWasVisible = false
        } else if (!searchExpanded) {
            keyboardWasVisible = false
        }
    }

    BackHandler(enabled = searchExpanded) {
        onSearchExpandedChanged(false)
    }

    TabDisplay(
        // Off screen, resizing and redrawing along with the keyboard would only slow down the swipe up search
        modifier = if (isOpen) Modifier else Modifier.consumeWindowInsets(WindowInsets.ime).drawWithContent {},
        screens = listOf(
            TabbedScreen(
                title = "All Apps", icon = Icons.AutoMirrored.Rounded.List, content = { padding ->
                    AppsList(
                        scrollState = scrollState, padding = padding,
                        onAppOpened = { app ->
                            handleAppClick(app)
                        },
                        onAppLongClick = { app ->
                            handleAppLongClick(app)
                        },
                        appListItems = appListItems,
                        showScreenTimeApp = showScreenTimeApp,
                        appsListAlignment = appsAlignment,
                        showWallpaper = showWallpaper
                    )
                })
        ) + appsListTabs.filterNotNull(),
        selectedTabIndex = selectedTabIndex,
        alignment = appsAlignment,
        showSearch = showSearchBox,
        searchText = searchText,
        searchExpanded = searchExpanded,
        onSearchExpandedChange = {
            onSearchExpandedChanged(it)
            doHapticFeedBack(haptics, hapticFeedbackEnabled)
        },
        onSearchTextChanged = onSearchTextChanged,
        onSearchDone = { _: String, keyboardController: SoftwareKeyboardController? ->
            if (apps.isNotEmpty()) {
                keyboardController?.hide()
                handleAppClick(apps.first())
            } else {
                doHapticFeedBack(haptics, hapticFeedbackEnabled)
            }
        })
}
