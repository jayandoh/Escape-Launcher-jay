package com.geecee.escapelauncher.feature.homescreen

import android.content.Intent
import android.provider.AlarmClock
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.geecee.escapelauncher.core.common.DefaultSettings
import com.geecee.escapelauncher.core.common.formatScreenTime
import com.geecee.escapelauncher.core.model.InstalledApp
import com.geecee.escapelauncher.core.ui.DefaultSettingsUi
import com.geecee.escapelauncher.core.ui.R
import com.geecee.escapelauncher.core.ui.composables.Clock
import com.geecee.escapelauncher.core.ui.composables.FirstTimeHelp
import com.geecee.escapelauncher.core.ui.composables.GlanceWidget
import com.geecee.escapelauncher.core.ui.composables.HomeScreenItem
import com.geecee.escapelauncher.core.ui.utils.doHapticFeedBack

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    glanceWidgets: @Composable (FlowRowScope.() -> Unit) = {},
    widget: @Composable () -> Unit = {},
    onAppClick: (app: InstalledApp) -> Unit = {},
    onAppLongClick: (app: InstalledApp) -> Unit = {},
    homeViewModel: HomeScreenViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    val twelveHourClock by homeViewModel.twelveHourClock.collectAsState(initial = DefaultSettings.TWELVE_HOUR_CLOCK)
    val showClock by homeViewModel.showClock.collectAsState(initial = DefaultSettings.SHOW_CLOCK)
    val bigClock by homeViewModel.bigClock.collectAsState(initial = DefaultSettings.BIG_CLOCK)
    val timeParts by homeViewModel.timeParts.collectAsState()
    val showDate by homeViewModel.showDate.collectAsState(initial = DefaultSettings.SHOW_DATE)
    val showScreenTimeHome by homeViewModel.showScreenTimeHome.collectAsState(initial = DefaultSettings.SHOW_SCREEN_TIME_HOME)
    val showScreenTimeApp by homeViewModel.showScreenTimeApp.collectAsState(initial = DefaultSettings.SHOW_SCREEN_TIME_APP)
    val firstTimeHelp by homeViewModel.firstTimeHelp.collectAsState(initial = false)
    val homeAlignment by homeViewModel.homeAlignment.collectAsState(initial = DefaultSettingsUi.HOME_ALIGNMENT)
    val homeVAlignment by homeViewModel.homeVAlignment.collectAsState(initial = DefaultSettingsUi.HOME_V_ALIGNMENT)
    val hapticFeedbackEnabled by homeViewModel.hapticFeedBackEnabled.collectAsState(initial = DefaultSettings.HAPTIC_FEEDBACK)
    val appUsageList by homeViewModel.appUsageUiList.collectAsState()
    val favoriteApps by homeViewModel.favoriteApps.collectAsState()
    val showWallpaper by homeViewModel.showWallpaper.collectAsState(initial = false)
    val totalUsage by homeViewModel.totalUsage.collectAsState()

    val (hour, minute, _) = timeParts

    LaunchedEffect(twelveHourClock) {
        homeViewModel.startClockTicker(twelveHourClock)
    }

    val scrollState = rememberLazyListState()

    // This is for the swipe down to get to quick settings thing
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            var totalDrag = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0) {
                    totalDrag += available.y

                    if (totalDrag > 150f) {
                        try {
                            val service = context.getSystemService("statusbar")
                            val statusBarManager = Class.forName("android.app.StatusBarManager")
                            val expand = statusBarManager.getMethod("expandNotificationsPanel")
                            expand.invoke(service)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                        totalDrag = 0f
                        return available
                    }
                } else {
                    totalDrag = 0f
                }
                return Offset.Zero
            }
        }
    }

    // Content stays clear of the status and navigation bars, and also keeps this far from the screen's top and
    // bottom edges while there's room. That margin isn't scrollable content, so it shrinks before the page scrolls.
    val systemBars = WindowInsets.systemBars.asPaddingValues()
    val statusBarHeight = systemBars.calculateTopPadding()
    val navigationBarHeight = systemBars.calculateBottomPadding()
    val edgeMargin = 90.dp

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = scrollState,
            contentPadding = PaddingValues(top = statusBarHeight, bottom = navigationBarHeight),
            verticalArrangement = remember(homeVAlignment, statusBarHeight, navigationBarHeight) {
                ShrinkingMarginsArrangement(
                    arrangement = homeVAlignment,
                    topMargin = edgeMargin - statusBarHeight,
                    bottomMargin = edgeMargin - navigationBarHeight
                )
            },
            horizontalAlignment = homeAlignment,
            modifier = Modifier
                .fillMaxSize()
                .padding(30.dp, 0.dp)
                .nestedScroll(nestedScrollConnection)
                .fadeUnderSystemBarsWhileScrollable(scrollState, statusBarHeight, navigationBarHeight)
        ) {
            //Clock
            item {
                if (showClock) {
                    Clock(
                        hour = hour,
                        minute = minute,
                        bigClock = bigClock,
                        homeAlignment = homeAlignment,
                        onClockClick = {
                            try {
                                val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Log.e("Error", e.message.orEmpty())
                            }
                        },
                        color = if (showWallpaper) MaterialTheme.colorScheme.primaryFixed else MaterialTheme.colorScheme.primary,
                        shadow = showWallpaper
                    )
                }
            }

            //Glance widgets
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (showDate) {
                        val dateText by homeViewModel.dateText.collectAsState()

                        GlanceWidget(
                            text = dateText,
                            icon = null,
                            iconContentDescription = "",
                            homeAlignment = homeAlignment,
                            small = true,
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_MAIN).apply {
                                        addCategory(Intent.CATEGORY_APP_CALENDAR)
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    homeViewModel.logException(e)
                                }
                            },
                            shadow = showWallpaper,
                            color = if (showWallpaper) MaterialTheme.colorScheme.primaryFixed else MaterialTheme.colorScheme.primary
                        )
                    }

                    if (showScreenTimeHome) {
                        GlanceWidget(
                            text = formatScreenTime(totalUsage),
                            icon = Icons.Rounded.Timer,
                            iconContentDescription = "Screen Time",
                            homeAlignment = homeAlignment,
                            small = true,
                            onClick = {},
                            shadow = showWallpaper,
                            color = if (showWallpaper) MaterialTheme.colorScheme.primaryFixed else MaterialTheme.colorScheme.primary
                        )
                    }

                    glanceWidgets()
                }
            }

            //Widgets
            item {
                widget()
            }

            //Apps
            items(favoriteApps, key = { app -> app.packageName }) { app ->
                val screenTime = remember(appUsageList) {
                    homeViewModel.getScreenTime(app.packageName)
                }

                HomeScreenItem(
                    appName = app.displayName,
                    screenTime = formatScreenTime(screenTime),
                    onAppClick = {
                        onAppClick(app)
                        doHapticFeedBack(haptics, hapticFeedbackEnabled)
                    },
                    onAppLongClick = {
                        onAppLongClick(app)
                        doHapticFeedBack(hapticFeedback = haptics, enabled = hapticFeedbackEnabled)
                    },
                    showScreenTime = showScreenTimeApp,
                    modifier = Modifier,
                    alignment = homeAlignment,
                    shadow = showWallpaper,
                    color = if (showWallpaper) MaterialTheme.colorScheme.primaryFixed else MaterialTheme.colorScheme.primary,
                    screenTimeColor = if (showWallpaper) MaterialTheme.colorScheme.secondaryFixed else MaterialTheme.colorScheme.primary,
                    screenTimeAlpha = if (showWallpaper) 1f else 0.5f,
                    app = app
                )
            }

            item {
                AnimatedVisibility(
                    visible = firstTimeHelp,
                    enter = slideInVertically() + fadeIn(),
                    exit = slideOutVertically() + fadeOut()
                ) {
                    Column {
                        Spacer(Modifier.height(15.dp))

                        FirstTimeHelp(
                            swipeForAllAppsText = stringResource(R.string.swipe_for_all_apps),
                            holdForSettingsText = stringResource(R.string.hold_for_settings)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Places content like [arrangement], but first leaves [topMargin] and [bottomMargin] of empty space when there is
 * room for them. When there isn't, both margins shrink in proportion, so they never make the list scroll.
 */
internal class ShrinkingMarginsArrangement(
    private val arrangement: Arrangement.Vertical,
    private val topMargin: Dp,
    private val bottomMargin: Dp
) : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        val wantedTop = topMargin.roundToPx().coerceAtLeast(0)
        val wantedBottom = bottomMargin.roundToPx().coerceAtLeast(0)
        val room = (totalSize - sizes.sum()).coerceAtLeast(0)
        val scale = if (wantedTop + wantedBottom > room) room.toFloat() / (wantedTop + wantedBottom) else 1f
        val top = (wantedTop * scale).toInt()
        val bottom = (wantedBottom * scale).toInt()

        with(arrangement) { arrange(totalSize - top - bottom, sizes, outPositions) }
        for (i in outPositions.indices) outPositions[i] += top
    }
}

/**
 * Fades the list out under the status bar and navigation bar while it can scroll further that way, so
 * scrolled content doesn't run into the status bar icons
 */
private fun Modifier.fadeUnderSystemBarsWhileScrollable(
    state: LazyListState,
    statusBarHeight: Dp,
    navigationBarHeight: Dp
) = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()

        val fadePx = 40.dp.toPx()
        if (state.canScrollBackward) {
            val barPx = statusBarHeight.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                    startY = barPx,
                    endY = barPx + fadePx
                ),
                blendMode = BlendMode.DstIn
            )
        }
        if (state.canScrollForward) {
            val barPx = navigationBarHeight.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startY = size.height - barPx - fadePx,
                    endY = size.height - barPx
                ),
                blendMode = BlendMode.DstIn
            )
        }
    }
