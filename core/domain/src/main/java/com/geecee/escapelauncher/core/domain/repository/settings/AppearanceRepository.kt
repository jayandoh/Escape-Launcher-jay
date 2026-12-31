package com.geecee.escapelauncher.core.domain.repository.settings

import kotlinx.coroutines.flow.Flow

interface AppearanceRepository {
    val theme: Flow<Int>
    suspend fun setTheme(theme: Int)
    val font: Flow<String>
    suspend fun setFont(value: String)
    val homeVAlignment: Flow<String>
    suspend fun setHomeVAlignment(alignment: String)
    val homeAlignment: Flow<String>
    suspend fun setHomeAlignment(alignment: String)
    val appsAlignment: Flow<String>
    suspend fun setAppsAlignment(alignment: String)
    val showStatusBar: Flow<Boolean>
    suspend fun setShowStatusBar(enabled: Boolean)
    val showWallpaper: Flow<Boolean>
    suspend fun setShowWallpaper(enabled: Boolean)
    val showAppIcons: Flow<Boolean>
    suspend fun setShowAppIcons(enabled: Boolean)
    val tintAppIcons: Flow<Boolean>
    suspend fun setTintAppIcons(enabled: Boolean)

    /** The package name of the chosen icon pack, or empty for the apps' own icons */
    val iconPack: Flow<String>
    suspend fun setIconPack(packageName: String)
    val blackBackground: Flow<Boolean>
    suspend fun setBlackBackground(enabled: Boolean)
    suspend fun setBackgroundMode(showWallpaper: Boolean, blackBackground: Boolean)
    val nightMode: Flow<Int>
    suspend fun setNightMode(nightMode: Int)
}
