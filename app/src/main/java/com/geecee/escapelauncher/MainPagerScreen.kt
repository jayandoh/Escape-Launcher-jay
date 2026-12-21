package com.geecee.escapelauncher

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Work
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.geecee.escapelauncher.core.common.DefaultSettings
import com.geecee.escapelauncher.core.common.SwipeUpArea
import com.geecee.escapelauncher.core.domain.managedprofiles.ManagedProfileType
import com.geecee.escapelauncher.core.model.InstalledApp
import com.geecee.escapelauncher.core.ui.DefaultSettingsUi
import com.geecee.escapelauncher.core.ui.R
import com.geecee.escapelauncher.core.ui.composables.TabbedScreen
import com.geecee.escapelauncher.core.ui.utils.doHapticFeedBack
import com.geecee.escapelauncher.core.ui.utils.swipeUpFromBottom
import com.geecee.escapelauncher.feature.appslist.AppsListViewModel
import com.geecee.escapelauncher.feature.appslist.ArchivedApps
import com.geecee.escapelauncher.feature.appslist.ArchivedAppsViewModel
import com.geecee.escapelauncher.feature.appslist.SearchKeyboardDrag
import com.geecee.escapelauncher.feature.appslist.SearchOverlay
import com.geecee.escapelauncher.feature.homescreen.HomeScreen
import com.geecee.escapelauncher.feature.screentime.ScreenTimeDashboard
import com.geecee.escapelauncher.feature.screentime.ScreenTimeViewModel
import com.geecee.escapelauncher.feature.securefolder.SecureFolderButton
import com.geecee.escapelauncher.feature.workapps.WorkApps
import com.geecee.escapelauncher.privatespace.PrivateSpace
import com.geecee.escapelauncher.screens.AppLaunchViewModel
import com.geecee.escapelauncher.screens.AppOptionsBottomSheetViewModel
import com.geecee.escapelauncher.screens.AppsListTabScreen
import com.geecee.escapelauncher.screens.HomeWeatherImpl
import com.geecee.escapelauncher.screens.HomeWidgetSlot
import com.geecee.escapelauncher.screens.OpenChallengeOverlay
import com.geecee.escapelauncher.screens.ParentBottomSheetOverlay
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Main composable for home screen:
 * contains a pager with all the pages inside of it, contains bottom sheet, contains open challenge UI
 */
@Composable
fun MainPagerScreen(
    viewModel: MainPagerScreenViewModel = hiltViewModel(),
    appsListViewModel: AppsListViewModel = hiltViewModel(),
    archivedAppsViewModel: ArchivedAppsViewModel = hiltViewModel(),
    screenTimeViewModel: ScreenTimeViewModel = hiltViewModel(LocalActivity.current as ComponentActivity),
    bottomSheetViewModel: AppOptionsBottomSheetViewModel = hiltViewModel(),
    appLaunchViewModel: AppLaunchViewModel = hiltViewModel()
) {
    val context = LocalContext.current

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.updateLauncherStatus()
            }
            // Leaving the launcher, e.g. for an app shortcut started from the search, closes the search
            if (event == Lifecycle.Event.ON_STOP) {
                appsListViewModel.closeSearchOverlay()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val appsListScrollState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val hideScreenTimePage by viewModel.hideScreenTimePage.collectAsState()
    val doubleTapToLock by viewModel.doubleTapToLock.collectAsState(initial = DefaultSettings.DOUBLE_TAP_TO_LOCK)
    val hapticFeedbackEnabled by viewModel.hapticFeedBackEnabled.collectAsState(initial = DefaultSettings.HAPTIC_FEEDBACK)
    val coroutineScope = rememberCoroutineScope()
    val appsListItems by appsListViewModel.appListItems.collectAsState()
    val apps by appsListViewModel.apps.collectAsState()
    val searchText by appsListViewModel.searchText.collectAsState()
    val searchExpanded by appsListViewModel.searchExpanded.collectAsState()
    val showSearchBox by appsListViewModel.showSearchBox.collectAsState(initial = DefaultSettings.SHOW_SEARCH_BOX)
    val appsAlignment by appsListViewModel.appsAlignment.collectAsState(initial = DefaultSettingsUi.APPS_ALIGNMENT)
    val showScreenTimeApp by appsListViewModel.showScreenTimeApp.collectAsState(initial = DefaultSettings.SHOW_SCREEN_TIME_APP)
    val showWallpaper by appsListViewModel.showWallpaper.collectAsState(initial = DefaultSettings.SHOW_WALLPAPER)
    val showBottomSheet by bottomSheetViewModel.showBottomSheet.collectAsState()
    val bottomSheetApp by bottomSheetViewModel.bottomSheetApp.collectAsState()
    val bottomSheetActions by bottomSheetViewModel.bottomSheetActions.collectAsState()
    val bottomSheetShortcutActions by bottomSheetViewModel.shortcutActions.collectAsState()
    val openChallengeVisible by appLaunchViewModel.showOpenChallenge
    val swipeUpToSearch by appsListViewModel.swipeUpToSearch.collectAsState(initial = DefaultSettings.SWIPE_UP_TO_SEARCH)
    val searchOverlayOpen by appsListViewModel.searchOverlayOpen.collectAsState()
    val searchOverlayText by appsListViewModel.searchOverlayText.collectAsState()
    val searchOverlayResults by appsListViewModel.searchOverlayResults.collectAsState()
    // Where the swipe up area ends
    val swipeUpAreaHeightDp by appsListViewModel.swipeUpAreaHeightDp.collectAsState()
    val density = LocalDensity.current

    // Lets the swipe that opens the search pull the keyboard up with the finger
    val view = LocalView.current
    val searchKeyboardDrag = remember(view) { SearchKeyboardDrag(view, coroutineScope) }

    val interactionSource = remember { MutableInteractionSource() }

    val pagerState = rememberPagerState(
        initialPage = if (hideScreenTimePage) 0 else 1
    ) {
        if (hideScreenTimePage) 2 else 3
    }

    val getMainPageIndex = { if (hideScreenTimePage) 0 else 1 }

    // Global action callbacks
    val handleAppClick: (InstalledApp) -> Unit = { app ->
        appLaunchViewModel.openApp(app)
    }
    val handleAppLongClick: (InstalledApp) -> Unit = { app ->
        bottomSheetViewModel.openForApp(app)
        doHapticFeedBack(haptics, hapticFeedbackEnabled)
    }

    // Handle app launch events from AppLaunchViewModel
    LaunchedEffect(appLaunchViewModel) {
        appLaunchViewModel.appLaunchedEvents.collect { packageName ->
            screenTimeViewModel.onAppOpened(packageName)
            appsListViewModel.onSearchExpandedChanged(false)
            appsListViewModel.closeSearchOverlay()
            doHapticFeedBack(haptics, hapticFeedbackEnabled)
            delay(500.milliseconds)
            viewModel.snapToMainPage()
        }
    }

    // Quick search: open the app a search has narrowed down to
    LaunchedEffect(appsListViewModel) {
        appsListViewModel.quickSearchMatches.collect { app -> appLaunchViewModel.openApp(app) }
    }

    // Make it that if you go back you go back to main page
    BackHandler(enabled = true) {
        coroutineScope.launch {
            val targetPage = getMainPageIndex()
            if (pagerState.currentPage != targetPage || pagerState.currentPageOffsetFraction != 0f) {
                pagerState.animateScrollToPage(
                    targetPage,
                    animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    // While the search overlay is open, back closes it and stays on the same page.
    // The keyboard handles the first back press itself.
    BackHandler(enabled = searchOverlayOpen) {
        appsListViewModel.closeSearchOverlay()
    }

    // Turning the setting off closes the search overlay
    LaunchedEffect(swipeUpToSearch) {
        if (!swipeUpToSearch) appsListViewModel.closeSearchOverlay()
    }

    LaunchedEffect(viewModel) {
        viewModel.scrollToMainPageEvent.collect { animated ->
            // Going home closes the search overlay
            appsListViewModel.closeSearchOverlay()
            val targetPage = getMainPageIndex()
            coroutineScope.launch {
                if (pagerState.currentPage != targetPage || pagerState.currentPageOffsetFraction != 0f) {
                    if (animated) {
                        pagerState.animateScrollToPage(
                            targetPage, animationSpec = tween(
                                durationMillis = 500, easing = FastOutSlowInEasing
                            )
                        )
                    } else {
                        // Requests rather than suspending scrolls: the pager isn't laid out while the
                        // screen is off, so scrollToPage wouldn't run until it turns back on
                        pagerState.requestScrollToPage(targetPage)
                    }
                }
                if (!animated) {
                    appsListScrollState.requestScrollToItem(0)
                }
            }
        }
    }

    var previousHideScreenTimePage by rememberSaveable { mutableStateOf(hideScreenTimePage) }
    LaunchedEffect(hideScreenTimePage) {
        if (previousHideScreenTimePage != hideScreenTimePage) {
            previousHideScreenTimePage = hideScreenTimePage
            pagerState.scrollToPage(if (hideScreenTimePage) 0 else 1)
        }
    }

    // Generate Apps List tabs
    val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsState()
    val canUseSecureFolder by appsListViewModel.canUseSecureFolder.collectAsStateWithLifecycle()
    val archivedApps by archivedAppsViewModel.archivedApps.collectAsState()
    val appsListTabs = listOf(
        if (canUseSecureFolder) {
            TabbedScreen(
                title = "Secure Folder", icon = Icons.Rounded.Lock, content = {
                    SecureFolderButton(
                        modifier = Modifier.fillMaxSize(),
                        onWallpaper = showWallpaper
                    ) {
                        appsListViewModel.launchSecureFolderUseCase(context)
                    }
                })
        } else {
            null
        },
        if (isDefaultLauncher && Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && viewModel.managedProfileExists(
                ManagedProfileType.PrivateSpace
            )
        ) {
            TabbedScreen(
                title = "Private", icon = Icons.Rounded.Lock, content = {
                    PrivateSpace(
                        modifier = Modifier.fillMaxSize(),
                        onAppClick = { app -> handleAppClick(app) },
                        onAppLongClick = { app -> handleAppLongClick(app) },
                        onWallpaper = showWallpaper
                    )
                })
        } else {
            null
        },
        if (viewModel.isManagedProfileSupported(type = ManagedProfileType.WorkApps) && viewModel.managedProfileExists(
                type = ManagedProfileType.WorkApps
            )
        ) {
            TabbedScreen(
                title = "Work", icon = Icons.Rounded.Work, content = {
                    WorkApps(
                        modifier = Modifier.fillMaxSize(),
                        onWallpaper = showWallpaper,
                        onAppClick = { app -> handleAppClick(app) },
                        onAppLongClick = { app -> handleAppLongClick(app) })
                })
        } else {
            null
        },
        // Comes and goes with the apps in it, so it stays last to leave the other tabs where they are
        if (archivedApps.isNotEmpty()) {
            TabbedScreen(
                title = stringResource(R.string.archive), icon = Icons.Rounded.Archive, content = { padding ->
                    ArchivedApps(
                        apps = archivedApps,
                        appsListAlignment = appsAlignment,
                        showWallpaper = showWallpaper,
                        padding = padding,
                        onAppClick = handleAppClick,
                        onAppLongClick = handleAppLongClick
                    )
                })
        } else {
            null
        }
    )

    // Figure out where all the pages are
    val screenTimePageIndex = if (!hideScreenTimePage) 0 else -1
    val homePageIndex = if (hideScreenTimePage) 0 else 1
    val appsListPageIndex = if (hideScreenTimePage) 1 else 2

    // Some apps list stuff
    val isAppsListVisible = pagerState.currentPage == appsListPageIndex
    // Whether any of it can be seen, which starts with the first bit of a swipe towards it
    val isAppsListOpen by remember(appsListPageIndex) {
        derivedStateOf { abs(pagerState.getOffsetDistanceInPages(appsListPageIndex)) < 1f }
    }
    val autoOpenSearch by appsListViewModel.searchAutoOpen.collectAsState(initial = DefaultSettings.SEARCH_AUTO_OPEN)

    // Tidy up apps list when it closes or opens
    LaunchedEffect(isAppsListVisible) {
        if (!isAppsListVisible) {
            appsListViewModel.onSearchExpandedChanged(false)
            appsListScrollState.scrollToItem(0)
            bottomSheetViewModel.dismiss()
        } else if (autoOpenSearch) {
            appsListViewModel.onSearchExpandedChanged(true)
        }
    }

    // Home Screen Pages, with swipe up to search from anywhere along the bottom
    Box(
        Modifier
            .fillMaxSize()
            .swipeUpFromBottom(
                enabled = swipeUpToSearch,
                areaHeightPx = { height, gestureStrip ->
                    SwipeUpArea.heightPx(swipeUpAreaHeightDp, height, gestureStrip, density.density)
                },
                canStartFromZone = { !searchOverlayOpen },
                takesOverAnyDrag = { searchKeyboardDrag.takesOverAnyDrag },
                onSwipeStart = {
                    val opening = !searchOverlayOpen
                    searchKeyboardDrag.begin()
                    if (opening) {
                        // The apps list search pill may be open, e.g. with "Automatically Open Search"
                        appsListViewModel.onSearchExpandedChanged(false)
                        appsListViewModel.openSearchOverlay()
                        doHapticFeedBack(haptics, hapticFeedbackEnabled)
                    }
                },
                onSwipe = { distanceUp -> searchKeyboardDrag.drag(distanceUp) },
                onSwipeEnd = { velocityUp -> searchKeyboardDrag.release(velocityUp) }
            )
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = pagerState.pageCount - 1, // Building a page takes too long to do during a swipe
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(onClick = {}, onLongClickLabel = "", onLongClick = {
                    viewModel.openSettings()
                    viewModel.setFirstTimeHelp(false)
                }, indication = null, interactionSource = interactionSource, onDoubleClick = {
                    // Turn screen off
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        if (doubleTapToLock) {
                            viewModel.lockScreen()
                        }
                    }
                })
        ) { page ->
            when (page) {
                screenTimePageIndex -> ScreenTimeDashboard()

                homePageIndex -> HomeScreen(
                    onAppClick = handleAppClick,
                    onAppLongClick = handleAppLongClick,
                    widget = {
                        HomeWidgetSlot()
                    },
                    glanceWidgets = {
                        HomeWeatherImpl()
                    })

                appsListPageIndex -> AppsListTabScreen(
                    isOpen = isAppsListOpen,
                    scrollState = appsListScrollState,
                    appsListTabs = remember(appsListTabs) { appsListTabs }, // The same list until a tab changes
                    handleAppClick = handleAppClick,
                    handleAppLongClick = handleAppLongClick,
                    hapticFeedbackEnabled = hapticFeedbackEnabled,
                    appListItems = appsListItems,
                    apps = apps,
                    searchText = searchText,
                    searchExpanded = searchExpanded,
                    showSearchBox = showSearchBox,
                    appsAlignment = appsAlignment,
                    showScreenTimeApp = showScreenTimeApp,
                    showWallpaper = showWallpaper,
                    onSearchExpandedChanged = { value -> appsListViewModel.onSearchExpandedChanged(value) },
                    onSearchTextChanged = { value -> appsListViewModel.onSearchTextChanged(value) })
            }
        }

        // Swipe up search
        SearchOverlay(
            visible = searchOverlayOpen,
            searchText = searchOverlayText,
            results = searchOverlayResults.apps,
            alignment = appsAlignment,
            showWallpaper = showWallpaper,
            keyboardDrag = searchKeyboardDrag,
            onSearchTextChanged = { appsListViewModel.onSearchOverlayTextChanged(it) },
            onSearchDone = { keyboardController ->
                val bestMatch = searchOverlayResults.apps.firstOrNull()
                if (searchOverlayText.isNotBlank() && bestMatch != null) {
                    keyboardController?.hide()
                    handleAppClick(bestMatch)
                } else {
                    doHapticFeedBack(haptics, hapticFeedbackEnabled)
                }
            },
            onAppClick = handleAppClick,
            onDismiss = { appsListViewModel.closeSearchOverlay() },
            onAppLongClick = handleAppLongClick
        )
    }

    // Single Parent-level Bottom Sheet
    ParentBottomSheetOverlay(
        visible = showBottomSheet && bottomSheetApp != null,
        app = bottomSheetApp,
        actions = bottomSheetActions,
        shortcutActions = bottomSheetShortcutActions,
        onAppOpen = {
            handleAppClick(bottomSheetApp!!)
            coroutineScope.launch {
                delay(150.milliseconds)
                bottomSheetViewModel.dismiss()
            }
        },
        onDismiss = { bottomSheetViewModel.dismiss() }
    )

    // Open Challenge
    OpenChallengeOverlay(hapticFeedbackEnabled = hapticFeedbackEnabled, onChallengeOpened = {
        appsListViewModel.onSearchExpandedChanged(false)
    }, visible = openChallengeVisible, onOpenApp = {
        appLaunchViewModel.openApp(
            app = appLaunchViewModel.pendingChallengeApp.value, overrideChallenge = true
        )
    }, onDismiss = {
        appLaunchViewModel.dismissChallenge()
    })
}
