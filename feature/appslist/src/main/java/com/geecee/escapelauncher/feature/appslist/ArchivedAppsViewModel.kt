package com.geecee.escapelauncher.feature.appslist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geecee.escapelauncher.core.domain.apps.GetArchivedAppsUseCase
import com.geecee.escapelauncher.core.model.InstalledApp
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class ArchivedAppsViewModel @Inject constructor(
    getArchivedAppsUseCase: GetArchivedAppsUseCase
) : ViewModel() {
    val archivedApps: StateFlow<List<InstalledApp>> = getArchivedAppsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
}
