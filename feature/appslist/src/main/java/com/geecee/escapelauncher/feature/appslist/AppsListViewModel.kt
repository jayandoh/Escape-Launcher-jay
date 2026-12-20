package com.geecee.escapelauncher.feature.appslist

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.compose.ui.Alignment
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geecee.escapelauncher.core.common.formatScreenTime
import com.geecee.escapelauncher.core.domain.repository.db.ScreenTimeRepository
import com.geecee.escapelauncher.core.domain.repository.settings.AppearanceRepository
import com.geecee.escapelauncher.core.domain.repository.settings.ScreenTimeSettingsRepository
import com.geecee.escapelauncher.core.domain.repository.settings.SearchSettingsRepository
import com.geecee.escapelauncher.core.domain.search.AppSearchResult
import com.geecee.escapelauncher.core.domain.search.SearchAppsUseCase
import com.geecee.escapelauncher.core.domain.search.quickSearchMatch
import com.geecee.escapelauncher.core.domain.securefolder.CanUseSamsungSecureFolderUseCase
import com.geecee.escapelauncher.core.domain.securefolder.LaunchSecureFolderUseCase
import com.geecee.escapelauncher.core.model.InstalledApp
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppListItem(
    val app: InstalledApp,
    val formattedTime: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AppsListViewModel @Inject constructor(
    appearanceRepository: AppearanceRepository,
    private val searchSettingsRepository: SearchSettingsRepository,
    screenTimeSettingsRepository: ScreenTimeSettingsRepository,
    searchAppsUseCase: SearchAppsUseCase,
    screenTimeRepository: ScreenTimeRepository,
    @ApplicationContext private val context: Context,
    private val canUseSamsungSecureFolderUseCase: CanUseSamsungSecureFolderUseCase,
    val launchSecureFolderUseCase: LaunchSecureFolderUseCase
) : ViewModel() {
    // Settings
    val showScreenTimeApp = screenTimeSettingsRepository.showScreenTimeApp
    val appsAlignment = appearanceRepository.appsAlignment.map { alignment ->
        when (alignment) {
            "Left" -> Alignment.Start
            "Center" -> Alignment.CenterHorizontally
            else -> Alignment.End
        }
    }
    val showSearchBox = searchSettingsRepository.showSearchBox
    val searchAutoOpen = searchSettingsRepository.searchAutoOpen
    val automaticallyOpenAppsInSearch = searchSettingsRepository.automaticallyOpenAppsInSearch
    val hiddenAppsInSearch = searchSettingsRepository.showHiddenAppsInSearch
    val swipeUpToSearch = searchSettingsRepository.swipeUpToSearch
    // Kept current so it's already known when the home screen is drawn again, e.g. coming back from settings
    val swipeUpAreaHeightDp: StateFlow<Float?> = searchSettingsRepository.swipeUpAreaHeightDp
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    /** Every saved value as it loads, for screens that must wait for the real one */
    val swipeUpAreaHeightDpUpdates: Flow<Float?> = searchSettingsRepository.swipeUpAreaHeightDp
    fun setSwipeUpAreaHeightDp(heightDp: Float?) {
        viewModelScope.launch { searchSettingsRepository.setSwipeUpAreaHeightDp(heightDp) }
    }
    val showWallpaper = appearanceRepository.showWallpaper

    // Search
    private val _searchText = MutableStateFlow("")
    val searchText: StateFlow<String> = _searchText.asStateFlow()
    private val _searchExpanded = MutableStateFlow(false)
    val searchExpanded: StateFlow<Boolean> = _searchExpanded.asStateFlow()

    fun onSearchTextChanged(query: String) {
        if (_searchExpanded.value) {
            _searchText.value = query
        }
    }
    fun onSearchExpandedChanged(expanded: Boolean) {
        _searchExpanded.value = expanded
        if (!_searchExpanded.value) {
            _searchText.value = ""
        }
    }

    // Apps
    private val searchResults: StateFlow<AppSearchResult> = searchAppsUseCase.withQuery(_searchText, hiddenAppsInSearch)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSearchResult("", emptyList())
        )
    val apps: StateFlow<List<InstalledApp>> = searchResults.map { it.apps }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Swipe up search overlay, with its own query so the apps list underneath stays as it was
    private val _searchOverlayOpen = MutableStateFlow(false)
    val searchOverlayOpen: StateFlow<Boolean> = _searchOverlayOpen.asStateFlow()
    private val _searchOverlayText = MutableStateFlow("")
    val searchOverlayText: StateFlow<String> = _searchOverlayText.asStateFlow()
    val searchOverlayResults: StateFlow<AppSearchResult> = searchAppsUseCase.withQuery(_searchOverlayText, hiddenAppsInSearch)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSearchResult("", emptyList())
        )
    fun openSearchOverlay() {
        _searchOverlayText.value = ""
        _searchOverlayOpen.value = true
    }
    fun closeSearchOverlay() {
        _searchOverlayOpen.value = false
        _searchOverlayText.value = ""
    }
    fun onSearchOverlayTextChanged(query: String) {
        if (_searchOverlayOpen.value) {
            _searchOverlayText.value = query
        }
    }

    // Quick search: the app to open automatically once a search narrows down to it.
    // Each result carries its own query, so a list from an earlier keystroke can never trigger it.
    private fun quickSearchMatches(results: Flow<AppSearchResult>): Flow<InstalledApp> =
        combine(results, automaticallyOpenAppsInSearch) { result, enabled ->
            if (enabled) result.quickSearchMatch() else null
        }.distinctUntilChanged().filterNotNull()
    val quickSearchMatches: Flow<InstalledApp> = merge(
        quickSearchMatches(searchResults),
        quickSearchMatches(searchOverlayResults)
    )

    private fun getToday(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private val todayFlow: Flow<String> = callbackFlow {
        trySend(getToday())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                trySend(getToday())
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }

        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        awaitClose {
            context.unregisterReceiver(receiver)
        }
    }.distinctUntilChanged()

    private val todayUsageMap: Flow<Map<String, Long>> = todayFlow.flatMapLatest { today ->
        screenTimeRepository.getScreenTimeListSortedFlow(today).map { list ->
            list.associate { it.packageName to it.totalTime }
        }
    }

    // Combined UI Model list to avoid LazyColumn recomposition explosion
    val appListItems: StateFlow<List<AppListItem>> = combine(
        apps,
        showScreenTimeApp,
        todayUsageMap
    ) { appsList, showScreenTime, usageMap ->
        appsList.map { app ->
            val formattedTime = if (showScreenTime) {
                val time = usageMap[app.packageName] ?: 0L
                formatScreenTime(time)
            } else {
                null
            }
            AppListItem(
                app = app,
                formattedTime = formattedTime
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Secure folder
    private val _canUseSecureFolder = MutableStateFlow(false)
    val canUseSecureFolder: StateFlow<Boolean> = _canUseSecureFolder.asStateFlow()

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            viewModelScope.launch {
                _canUseSecureFolder.value = canUseSamsungSecureFolderUseCase()
            }
        }
    }
}
