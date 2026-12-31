package com.geecee.escapelauncher.feature.settings.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.geecee.escapelauncher.core.common.DefaultSettings
import com.geecee.escapelauncher.core.theme.ThemeViewModel
import com.geecee.escapelauncher.core.ui.R
import com.geecee.escapelauncher.core.ui.composables.settings.SettingsNavigationItem
import com.geecee.escapelauncher.core.ui.composables.settings.SettingsSwitch

/**
 * Options for the icons shown before app names. Their icon pack and tint are only offered while they are shown.
 */
@Composable
internal fun AppIconOptions(themeViewModel: ThemeViewModel, onChooseIconPack: () -> Unit) {
    val showAppIcons by themeViewModel.showAppIcons.collectAsState(initial = null)
    val tintAppIcons by themeViewModel.tintAppIcons.collectAsState(initial = DefaultSettings.TINT_APP_ICONS)

    Column {
        SettingsSwitch(
            label = stringResource(R.string.show_app_icons),
            checked = showAppIcons ?: DefaultSettings.SHOW_APP_ICONS,
            onCheckedChange = { themeViewModel.setShowAppIcons(it) },
            isTopOfGroup = true,
            isBottomOfGroup = showAppIcons != true
        )

        // Waits for the setting to be read, so the switch doesn't slide in each time the page opens
        showAppIcons?.let { visible ->
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(300)) + expandVertically(tween(300)),
                exit = fadeOut(tween(300)) + shrinkVertically(tween(300))
            ) {
                Column {
                    SettingsNavigationItem(
                        label = stringResource(R.string.icon_pack),
                        diagonalArrow = false,
                        onClick = onChooseIconPack
                    )
                    SettingsSwitch(
                        label = stringResource(R.string.tinted_app_icons),
                        checked = tintAppIcons,
                        onCheckedChange = { themeViewModel.setTintAppIcons(it) },
                        isBottomOfGroup = true
                    )
                }
            }
        }
    }
}
