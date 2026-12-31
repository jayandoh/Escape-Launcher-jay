package com.geecee.escapelauncher.core.domain.repository.android

import com.geecee.escapelauncher.core.model.IconPack

interface IconPackRepository {
    /** The installed icon packs, by name */
    suspend fun getIconPacks(): List<IconPack>

    /** Null when the pack isn't installed or can't be read */
    suspend fun openIconPack(packageName: String): IconPackIcons?
}
