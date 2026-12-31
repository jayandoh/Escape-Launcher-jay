package com.geecee.escapelauncher.core.ui.utils

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import com.geecee.escapelauncher.core.model.InstalledApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Keeps app icons in memory, so lists can show them without loading them again as they scroll
 *
 * @param maxIcons how many icons to keep. The least recently used go first.
 * @param dispatcher where [loadIcon] runs
 * @param loadIcon loads an app's icon at a size in pixels, or returns null if it can't
 */
class AppIconCache(
    private val maxIcons: Int = 300,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(4),
    private val loadIcon: suspend (app: InstalledApp, sizePx: Int) -> ImageBitmap?
) {
    private data class Key(
        val packageName: String,
        val componentName: ComponentName,
        val user: UserHandle,
        val sizePx: Int
    )

    // Ordered by last use. Also the lock for itself and for changes to the version.
    private val icons = LinkedHashMap<Key, ImageBitmap>(16, 0.75f, true)

    private val _version = MutableStateFlow(0)

    /** Goes up each time icons are dropped, so visible rows know to load again */
    val version: StateFlow<Int> = _version.asStateFlow()

    fun cached(app: InstalledApp, sizePx: Int): ImageBitmap? = synchronized(icons) { icons[app.key(sizePx)] }

    /** Null when the icon can't be loaded. That isn't remembered, so a later call tries again. */
    suspend fun load(app: InstalledApp, sizePx: Int): ImageBitmap? {
        cached(app, sizePx)?.let { return it }

        return withContext(dispatcher) {
            val versionBefore = version.value
            loadIcon(app, sizePx)?.also { icon ->
                synchronized(icons) {
                    // An app changed in the meantime, so this could be its old icon
                    if (version.value == versionBefore) {
                        icons[app.key(sizePx)] = icon
                        if (icons.size > maxIcons) icons.remove(icons.keys.first())
                    }
                }
            }
        }
    }

    fun remove(packageName: String, user: UserHandle) {
        synchronized(icons) {
            icons.keys.removeAll { it.packageName == packageName && it.user == user }
            _version.value++
        }
    }

    /** Drops every icon, for when they all come from somewhere else */
    fun clear() {
        synchronized(icons) {
            icons.clear()
            _version.value++
        }
    }

    private fun InstalledApp.key(sizePx: Int) = Key(packageName, componentName, user, sizePx)
}
