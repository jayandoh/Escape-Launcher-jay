package com.geecee.escapelauncher.core.domain.repository.android

import android.content.ComponentName
import android.graphics.drawable.Drawable

/** The icons in an icon pack */
interface IconPackIcons {
    /** Null when the pack has no icon for the app */
    fun getIcon(componentName: ComponentName, densityDpi: Int): Drawable?
}
