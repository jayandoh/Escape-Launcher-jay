package com.geecee.escapelauncher

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.geecee.escapelauncher.core.domain.repository.android.IconPackIcons
import com.geecee.escapelauncher.core.domain.repository.android.IconPackRepository
import com.geecee.escapelauncher.core.domain.repository.settings.AppearanceRepository
import com.geecee.escapelauncher.core.model.InstalledApp
import com.geecee.escapelauncher.core.ui.utils.AppIconCache
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Loads the icons shown in app lists, with a badge on work apps, and drops an app's icons when it changes. They come
 * from the chosen icon pack, or from the app itself if the pack doesn't have it.
 */
@Singleton
class AppIconLoader @Inject constructor(
    @param:ApplicationContext private val context: Context,
    appearanceRepository: AppearanceRepository,
    iconPackRepository: IconPackRepository
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)

    val cache = AppIconCache(loadIcon = ::loadIcon)

    private val iconPack = SelectedIconPack(
        setting = appearanceRepository.iconPack,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        openIconPack = iconPackRepository::openIconPack,
        onChanged = cache::clear
    )

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) = onAppChanged(packageName, user)
        override fun onPackageRemoved(packageName: String, user: UserHandle) = onAppChanged(packageName, user)
        override fun onPackageChanged(packageName: String, user: UserHandle) = onAppChanged(packageName, user)
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            packageNames.forEach { onAppChanged(it, user) }
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            packageNames.forEach { onAppChanged(it, user) }
    }

    init {
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
    }

    private fun onAppChanged(packageName: String, user: UserHandle) {
        cache.remove(packageName, user)
        if (user == Process.myUserHandle()) iconPack.onPackageChanged(packageName)
    }

    private suspend fun loadIcon(app: InstalledApp, sizePx: Int): ImageBitmap? {
        val packIcons = iconPack.icons()
        // Fails for apps that were just removed or whose profile is locked
        return runCatching {
            val icon = packIcons?.let { findPackIcon(app, it) } ?: findOwnIcon(app)
            icon.toBitmap(sizePx, sizePx).asImageBitmap()
        }.getOrNull()
    }

    private fun findPackIcon(app: InstalledApp, packIcons: IconPackIcons): Drawable? =
        packIcons.getIcon(app.componentName, context.resources.displayMetrics.densityDpi)
            ?.let { context.packageManager.getUserBadgedIcon(it, app.user) }

    private fun findOwnIcon(app: InstalledApp): Drawable {
        val activityInfo = launcherApps
            .getActivityList(app.packageName, app.user)
            .firstOrNull { it.componentName == app.componentName }
        if (activityInfo != null) return activityInfo.getBadgedIcon(context.resources.displayMetrics.densityDpi)

        val appInfo = launcherApps.getApplicationInfo(app.packageName, 0, app.user)
        return context.packageManager.getUserBadgedIcon(
            appInfo.loadUnbadgedIcon(context.packageManager),
            app.user
        )
    }
}
