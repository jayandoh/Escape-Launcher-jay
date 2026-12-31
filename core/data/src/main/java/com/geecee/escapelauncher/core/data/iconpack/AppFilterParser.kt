package com.geecee.escapelauncher.core.data.iconpack

import android.content.ComponentName
import android.util.Log
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.IOException

private const val COMPONENT_START = "ComponentInfo{"
private const val COMPONENT_END = "}"

/**
 * Reads an icon pack's appfilter file, which says which image belongs to which app
 *
 * @return the names of the images. If the file has a mistake in it, those before the mistake.
 */
internal fun parseAppFilter(parser: XmlPullParser): Map<ComponentName, String> {
    val images = mutableMapOf<ComponentName, String>()
    try {
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG || parser.name != "item") continue
            val component = parser.getAttributeValue(null, "component")?.toComponentName() ?: continue
            val image = parser.getAttributeValue(null, "drawable") ?: continue
            images.putIfAbsent(component, image)
        }
    } catch (e: XmlPullParserException) {
        Log.w("IconPack", "Mistake in an icon pack's appfilter", e)
    } catch (e: IOException) {
        Log.w("IconPack", "Couldn't read an icon pack's appfilter", e)
    }
    return images
}

private fun String.toComponentName() =
    ComponentName.unflattenFromString(removePrefix(COMPONENT_START).removeSuffix(COMPONENT_END))
