package com.geecee.escapelauncher.core.ui.composables

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.core.graphics.drawable.toBitmap
import com.geecee.escapelauncher.core.model.InstalledApp
import com.geecee.escapelauncher.core.ui.utils.AppIconCache
import com.geecee.escapelauncher.core.ui.utils.rememberTintedIconFilter

const val APP_LIST_ICON_TEST_TAG = "app_list_icon"

/** Where app rows get their icons, or null when app icons are turned off */
val LocalAppIconCache = staticCompositionLocalOf<AppIconCache?> { null }

/** Whether app rows draw their icons in the theme's colours */
val LocalTintAppIcons = staticCompositionLocalOf { false }

/**
 * An app's icon at the height of the text in an app row. Its space is there from the start, so the name next to it
 * doesn't move when the icon has loaded.
 *
 * @param nameColor the colour of that name. The icon is as transparent as it, and matches it when icons are tinted.
 */
@Composable
internal fun AppListIcon(
    app: InstalledApp,
    cache: AppIconCache,
    modifier: Modifier = Modifier,
    nameColor: Color = MaterialTheme.colorScheme.primary
) {
    val size = with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() }
    val sizePx = with(LocalDensity.current) { size.roundToPx() }

    val icon = rememberCachedIcon(app, cache, sizePx)

    Box(
        modifier
            .size(size)
            .testTag(APP_LIST_ICON_TEST_TAG)
    ) {
        icon?.let {
            Image(
                bitmap = it,
                contentDescription = null, // The app's name follows it
                modifier = Modifier.fillMaxSize(),
                alpha = nameColor.alpha,
                colorFilter = if (LocalTintAppIcons.current) rememberTintedIconFilter(it, nameColor) else null
            )
        }
    }
}

/** An app's icon from the cache, or null while it's loading */
@Composable
internal fun rememberCachedIcon(app: InstalledApp, cache: AppIconCache, sizePx: Int): ImageBitmap? {
    val packageManager = LocalContext.current.packageManager
    val version by cache.version.collectAsState()
    var icon by remember(app, cache, sizePx) { mutableStateOf(cache.cached(app, sizePx)) }
    LaunchedEffect(app, cache, sizePx, version) {
        icon = cache.load(app, sizePx)
            ?: icon // Uninstalled apps are still listed for a moment, so keep what is shown
            ?: packageManager.defaultActivityIcon.toBitmap(sizePx, sizePx).asImageBitmap()
    }
    return icon
}
