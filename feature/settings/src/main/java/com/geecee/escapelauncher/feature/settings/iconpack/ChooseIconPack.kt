package com.geecee.escapelauncher.feature.settings.iconpack

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.geecee.escapelauncher.core.common.DefaultSettings
import com.geecee.escapelauncher.core.model.IconPack
import com.geecee.escapelauncher.core.theme.ThemeViewModel
import com.geecee.escapelauncher.core.ui.R
import com.geecee.escapelauncher.core.ui.composables.EscapeHeader
import com.geecee.escapelauncher.core.ui.composables.settings.SettingsButton
import com.geecee.escapelauncher.core.ui.composables.settings.SettingsNavigationItem
import com.geecee.escapelauncher.core.ui.composables.settings.SettingsSpacer

/**
 * Lets you choose one of the installed icon packs, or the apps' own icons
 *
 * @param goBack When back button is pressed
 */
@Composable
fun ChooseIconPack(
    goBack: () -> Unit,
    themeViewModel: ThemeViewModel = hiltViewModel(),
    iconPackViewModel: IconPackViewModel = hiltViewModel()
) {
    val installedPacks by iconPackViewModel.iconPacks.collectAsState()
    val savedPack by themeViewModel.iconPack.collectAsState(initial = null)

    // Packs may have been installed or uninstalled while the launcher was in the background
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { iconPackViewModel.refresh() }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            item { EscapeHeader(goBack = goBack, title = stringResource(R.string.icon_pack)) }

            installedPacks?.let { packs ->
                // A chosen pack that was uninstalled isn't used any more
                val selected = packs.find { it.packageName == savedPack }?.packageName ?: DefaultSettings.ICON_PACK

                item {
                    IconPackItem(
                        name = stringResource(R.string.default_icon_pack),
                        isSelected = selected == DefaultSettings.ICON_PACK,
                        onClick = { themeViewModel.setIconPack(DefaultSettings.ICON_PACK) },
                        isTopOfGroup = true,
                        isBottomOfGroup = packs.isEmpty()
                    )
                }
                itemsIndexed(packs, key = { _, pack: IconPack -> pack.packageName }) { index, pack ->
                    IconPackItem(
                        name = pack.name,
                        isSelected = selected == pack.packageName,
                        onClick = { themeViewModel.setIconPack(pack.packageName) },
                        isBottomOfGroup = index == packs.lastIndex
                    )
                }
                if (packs.isEmpty()) item {
                    Text(
                        text = stringResource(R.string.no_icon_packs),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item { SettingsSpacer() }
        }
    }
}

@Composable
private fun IconPackItem(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    isTopOfGroup: Boolean = false,
    isBottomOfGroup: Boolean = false
) {
    if (isSelected) {
        SettingsNavigationItem(
            label = name,
            diagonalArrow = false,
            replaceIconWhichCheck = true,
            onClick = onClick,
            isTopOfGroup = isTopOfGroup,
            isBottomOfGroup = isBottomOfGroup
        )
    } else {
        SettingsButton(
            label = name,
            onClick = onClick,
            isTopOfGroup = isTopOfGroup,
            isBottomOfGroup = isBottomOfGroup
        )
    }
}
