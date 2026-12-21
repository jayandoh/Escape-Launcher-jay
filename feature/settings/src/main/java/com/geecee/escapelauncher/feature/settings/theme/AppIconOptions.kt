package com.geecee.escapelauncher.feature.settings.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.geecee.escapelauncher.core.theme.ThemeViewModel
import com.geecee.escapelauncher.core.ui.R
import com.geecee.escapelauncher.core.ui.composables.settings.SettingsSwitch

/**
 * Options for the icons shown before app names
 */
@Composable
internal fun AppIconOptions(themeViewModel: ThemeViewModel) {
    val showAppIcons by themeViewModel.showAppIcons.collectAsState(initial = false)

    SettingsSwitch(
        label = stringResource(R.string.show_app_icons),
        checked = showAppIcons,
        onCheckedChange = { themeViewModel.setShowAppIcons(it) },
        isTopOfGroup = true,
        isBottomOfGroup = true
    )
}
