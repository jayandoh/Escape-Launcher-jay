package com.geecee.escapelauncher.core.ui.composables

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.geecee.escapelauncher.core.model.InstalledApp

/**
 * An app's icon as the app lists show it, so from the chosen icon pack, or its own icon when app icons are turned off
 */
@Composable
internal fun CachedAppIcon(
    app: InstalledApp,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val cache = LocalAppIconCache.current
    if (cache == null) {
        AppIcon(app = app, modifier = modifier.size(size))
        return
    }

    val icon = rememberCachedIcon(app, cache, with(LocalDensity.current) { size.roundToPx() })
    Box(modifier.size(size)) {
        icon?.let {
            Image(bitmap = it, contentDescription = app.displayName, modifier = Modifier.fillMaxSize())
        }
    }
}
