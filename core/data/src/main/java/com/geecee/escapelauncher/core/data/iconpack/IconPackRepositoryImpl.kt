package com.geecee.escapelauncher.core.data.iconpack

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Log
import android.util.Xml
import com.geecee.escapelauncher.core.domain.repository.android.IconPackIcons
import com.geecee.escapelauncher.core.domain.repository.android.IconPackRepository
import com.geecee.escapelauncher.core.model.IconPack
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

// Android has no icon packs of its own. Packs say they are one by answering to the intents of well-known launchers.
private val iconPackIntents = listOf(
    Intent("com.novalauncher.THEME"),
    Intent("org.adw.launcher.THEMES"),
    Intent("org.adw.launcher.icons.ACTION_PICK_ICON"),
    Intent("com.gau.go.launcherex.theme"),
    Intent("com.dlto.atom.launcher.THEME"),
    Intent(Intent.ACTION_MAIN).addCategory("com.anddoes.launcher.THEME")
)

class IconPackRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : IconPackRepository {
    private val packageManager = context.packageManager

    override suspend fun getIconPacks(): List<IconPack> = withContext(Dispatchers.IO) {
        iconPackIntents
            .flatMap { packageManager.queryIntentActivities(it, 0) }
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { hasAppFilter(it.packageName) }
            .map { IconPack(packageName = it.packageName, name = it.loadLabel(packageManager).toString()) }
            .sortedBy { it.name.lowercase() }
    }

    override suspend fun openIconPack(packageName: String): IconPackIcons? = withContext(Dispatchers.IO) {
        runCatching {
            val resources = packageManager.getResourcesForApplication(packageName)
            ResourceIconPackIcons(packageName, resources, readAppFilter(packageName, resources))
        }.onFailure { Log.w("IconPack", "Couldn't open icon pack $packageName", it) }.getOrNull()
    }

    private fun hasAppFilter(packageName: String) = runCatching {
        val resources = packageManager.getResourcesForApplication(packageName)
        resources.findAppFilter(packageName) != 0 || "appfilter.xml" in resources.assets.list("").orEmpty()
    }.getOrDefault(false)

    private fun readAppFilter(packageName: String, resources: Resources): Map<ComponentName, String> {
        val id = resources.findAppFilter(packageName)
        if (id != 0) return resources.getXml(id).use(::parseAppFilter)

        return resources.assets.open("appfilter.xml").use { file ->
            parseAppFilter(Xml.newPullParser().apply { setInput(file, null) })
        }
    }

    @SuppressLint("DiscouragedApi") // The IDs of another app's resources can only be found by name
    private fun Resources.findAppFilter(packageName: String) = getIdentifier("appfilter", "xml", packageName)
}

private class ResourceIconPackIcons(
    private val packageName: String,
    private val resources: Resources,
    private val images: Map<ComponentName, String>
) : IconPackIcons {
    @SuppressLint("DiscouragedApi") // The IDs of another app's resources can only be found by name
    override fun getIcon(componentName: ComponentName, densityDpi: Int): Drawable? {
        val image = images[componentName] ?: return null
        return runCatching { // Packs can list images they don't have
            resources.getDrawableForDensity(
                resources.getIdentifier(image, "drawable", packageName),
                densityDpi,
                null
            )
        }.getOrNull()
    }
}
