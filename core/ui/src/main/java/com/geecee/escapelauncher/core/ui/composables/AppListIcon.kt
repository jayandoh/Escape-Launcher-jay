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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.core.graphics.drawable.toBitmap
import com.geecee.escapelauncher.core.model.InstalledApp
import com.geecee.escapelauncher.core.ui.utils.AppIconCache

const val APP_LIST_ICON_TEST_TAG = "app_list_icon"

/** Where app rows get their icons, or null when app icons are turned off */
val LocalAppIconCache = staticCompositionLocalOf<AppIconCache?> { null }

/**
 * An app's icon at the height of the text in an app row. Its space is there from the start, so the name next to it
 * doesn't move when the icon has loaded.
 */
@Composable
internal fun AppListIcon(
    app: InstalledApp,
    cache: AppIconCache,
    modifier: Modifier = Modifier,
    alpha: Float = 1f
) {
    val packageManager = LocalContext.current.packageManager
    val size = with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() }
    val sizePx = with(LocalDensity.current) { size.roundToPx() }

    val version by cache.version.collectAsState()
    var icon by remember(app, cache, sizePx) { mutableStateOf(cache.cached(app, sizePx)) }
    LaunchedEffect(app, cache, sizePx, version) {
        icon = cache.load(app, sizePx)
            ?: icon // Uninstalled apps are still listed for a moment, so keep what is shown
            ?: packageManager.defaultActivityIcon.toBitmap(sizePx, sizePx).asImageBitmap()
    }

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
                alpha = alpha
            )
        }
    }
}
