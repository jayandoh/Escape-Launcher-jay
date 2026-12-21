package com.geecee.escapelauncher.core.model

import android.content.ComponentName
import android.os.Process
import android.os.UserHandle

/**
 * Data class representing an app
 *
 * @property isArchived whether the app is archived: still listed by the system, but its code is removed until
 * it's restored by opening it
 */
data class InstalledApp(
    val displayName: String,
    val packageName: String,
    val componentName: ComponentName,
    val user: UserHandle = Process.myUserHandle(),
    val isArchived: Boolean = false
)