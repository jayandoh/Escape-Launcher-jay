package com.geecee.escapelauncher.feature.appslist

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.geecee.escapelauncher.core.model.InstalledApp

/**
 * The "Archive" tab: the archived apps, listed like the main apps list. Opening one asks the system to restore it.
 */
@Composable
fun ArchivedApps(
    apps: List<InstalledApp>,
    modifier: Modifier = Modifier,
    appsListAlignment: Alignment.Horizontal,
    showWallpaper: Boolean,
    padding: PaddingValues = PaddingValues(),
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit
) {
    AppsList(
        modifier = modifier,
        appListItems = remember(apps) { apps.map { AppListItem(it) } },
        showScreenTimeApp = false,
        appsListAlignment = appsListAlignment,
        showWallpaper = showWallpaper,
        scrollState = rememberLazyListState(),
        padding = padding,
        onAppOpened = onAppClick,
        onAppLongClick = onAppLongClick
    )
}
