package com.geecee.escapelauncher

import com.geecee.escapelauncher.core.domain.repository.android.IconPackIcons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Keeps the chosen icon pack open, and opens it again when it's updated
 *
 * @param setting the package name of the chosen pack, or empty for none
 * @param openIconPack returns null if the pack isn't installed
 * @param onChanged called when icons that were loaded before are out of date
 */
class SelectedIconPack(
    setting: Flow<String>,
    scope: CoroutineScope,
    private val openIconPack: suspend (packageName: String) -> IconPackIcons?,
    private val onChanged: () -> Unit
) {
    private class Opened(val packageName: String, val icons: IconPackIcons?)

    private val opened = MutableStateFlow<Opened?>(null) // Null until the setting is read
    private val updates = MutableStateFlow(0)

    init {
        scope.launch {
            combine(setting.distinctUntilChanged(), updates) { packageName, _ -> packageName }
                .collect { packageName ->
                    val isFirst = opened.value == null
                    val icons = if (packageName.isEmpty()) null else openIconPack(packageName)
                    opened.value = Opened(packageName, icons)
                    if (!isFirst) onChanged()
                }
        }
    }

    /** The chosen pack's icons, or null to use the apps' own. Waits for the setting to be read. */
    suspend fun icons(): IconPackIcons? = opened.filterNotNull().first().icons

    /** To be called when an app is installed, updated or uninstalled */
    fun onPackageChanged(packageName: String) {
        if (packageName == opened.value?.packageName) updates.value++
    }
}
