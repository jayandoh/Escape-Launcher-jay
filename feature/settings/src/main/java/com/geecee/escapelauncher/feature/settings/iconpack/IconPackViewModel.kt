package com.geecee.escapelauncher.feature.settings.iconpack

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geecee.escapelauncher.core.domain.repository.android.IconPackRepository
import com.geecee.escapelauncher.core.model.IconPack
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class IconPackViewModel @Inject constructor(
    private val iconPackRepository: IconPackRepository
) : ViewModel() {
    private val _iconPacks = MutableStateFlow<List<IconPack>?>(null)

    /** The installed icon packs, or null until they're found */
    val iconPacks: StateFlow<List<IconPack>?> = _iconPacks.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _iconPacks.value = iconPackRepository.getIconPacks()
        }
    }
}
