package com.geecee.escapelauncher.core.ui.utils

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import com.geecee.escapelauncher.core.model.InstalledApp
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class AppIconCacheTest {
    private val personal: UserHandle = mockk()
    private val work: UserHandle = mockk()
    private val calendar = app("calendar")
    private val messages = app("messages")
    private val phone = app("phone")

    private var loads = 0

    private fun app(name: String) =
        InstalledApp(displayName = name, packageName = name, componentName = mockk<ComponentName>(), user = personal)

    private fun TestScope.createCache(
        maxIcons: Int = 300,
        loadIcon: (InstalledApp, Int) -> ImageBitmap? = { _, _ -> mockk() }
    ) = AppIconCache(maxIcons = maxIcons, dispatcher = StandardTestDispatcher(testScheduler)) { app, sizePx ->
        loads++
        loadIcon(app, sizePx)
    }

    @Test
    fun `an icon is loaded once and then reused`() = runTest {
        val cache = createCache()

        val first = cache.load(calendar, 63)
        val second = cache.load(calendar, 63)

        assertNotNull(first)
        assertSame(first, second)
        assertSame(first, cache.cached(calendar, 63))
        assertEquals(1, loads)
    }

    @Test
    fun `personal and work copies of an app keep their own icons`() = runTest {
        val cache = createCache()
        val workCalendar = calendar.copy(user = work)

        val personalIcon = cache.load(calendar, 63)
        val workIcon = cache.load(workCalendar, 63)

        assertNotSame(personalIcon, workIcon)
        assertSame(personalIcon, cache.cached(calendar, 63))
        assertSame(workIcon, cache.cached(workCalendar, 63))
    }

    @Test
    fun `each size is loaded separately`() = runTest {
        val cache = createCache()

        val small = cache.load(calendar, 63)
        val large = cache.load(calendar, 84)

        assertNotSame(small, large)
        assertSame(small, cache.cached(calendar, 63))
        assertSame(large, cache.cached(calendar, 84))
    }

    @Test
    fun `a failed load is tried again`() = runTest {
        val icon: ImageBitmap = mockk()
        val cache = createCache { _, _ -> if (loads == 1) null else icon }

        assertNull(cache.load(calendar, 63))
        assertSame(icon, cache.load(calendar, 63))
    }

    @Test
    fun `removing an app drops only its icons`() = runTest {
        val cache = createCache()
        val workCalendar = calendar.copy(user = work)
        cache.load(calendar, 63)
        cache.load(calendar, 84)
        cache.load(workCalendar, 63)
        cache.load(messages, 63)

        cache.remove(calendar.packageName, personal)

        assertNull(cache.cached(calendar, 63))
        assertNull(cache.cached(calendar, 84))
        assertNotNull(cache.cached(workCalendar, 63))
        assertNotNull(cache.cached(messages, 63))
        assertEquals(1, cache.version.value)
    }

    @Test
    fun `an icon that was loading when its app changed isn't kept`() = runTest {
        lateinit var cache: AppIconCache
        cache = createCache { app, _ ->
            cache.remove(app.packageName, app.user)
            mockk()
        }

        cache.load(calendar, 63)

        assertNull(cache.cached(calendar, 63))
    }

    @Test
    fun `the least recently used icon goes first when full`() = runTest {
        val cache = createCache(maxIcons = 2)

        cache.load(calendar, 63)
        cache.load(messages, 63)
        cache.cached(calendar, 63)
        cache.load(phone, 63)

        assertNull(cache.cached(messages, 63))
        assertNotNull(cache.cached(calendar, 63))
        assertNotNull(cache.cached(phone, 63))
    }

    @Test
    fun `clearing drops every icon`() = runTest {
        val cache = createCache()
        cache.load(calendar, 63)
        cache.load(messages, 63)

        cache.clear()

        assertNull(cache.cached(calendar, 63))
        assertNull(cache.cached(messages, 63))
        assertEquals(1, cache.version.value)
    }
}
