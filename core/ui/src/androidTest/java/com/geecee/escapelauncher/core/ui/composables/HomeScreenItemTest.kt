package com.geecee.escapelauncher.core.ui.composables

import android.content.ComponentName
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.geecee.escapelauncher.core.model.InstalledApp
import com.geecee.escapelauncher.core.theme.EscapeThemePreview
import com.geecee.escapelauncher.core.ui.utils.AppIconCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger

private val EXPECTED_TEXT_SIZE = 24.sp

@RunWith(AndroidJUnit4::class)
class HomeScreenItemTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val calendar = InstalledApp(
        displayName = "Calendar",
        packageName = "com.example.calendar",
        componentName = ComponentName("com.example.calendar", "com.example.calendar.Main")
    )

    // Changed by the tests to compare different setups of the same row
    private var alignment by mutableStateOf<Alignment.Horizontal>(Alignment.Start)
    private var fontScale by mutableStateOf(1f)
    private var cache by mutableStateOf<AppIconCache?>(null)

    private fun createCache() = AppIconCache { _, _ -> ImageBitmap(1, 1) }

    private fun setRow() {
        composeTestRule.setContent {
            EscapeThemePreview {
                CompositionLocalProvider(
                    LocalAppIconCache provides cache,
                    LocalDensity provides Density(LocalDensity.current.density, fontScale)
                ) {
                    Column {
                        HomeScreenItem(
                            modifier = Modifier.testTag("row"),
                            appName = calendar.displayName,
                            onAppClick = {},
                            onAppLongClick = {},
                            alignment = alignment,
                            app = calendar
                        )
                    }
                }
            }
        }
    }

    private fun icon() = composeTestRule.onNodeWithTag(APP_LIST_ICON_TEST_TAG, useUnmergedTree = true)
    private fun name() = composeTestRule.onNodeWithText("Calendar", useUnmergedTree = true)
    private fun rowHeight() = composeTestRule.onNodeWithTag("row").getUnclippedBoundsInRoot().height

    @Test
    fun noIcon_whenIconsAreOff() {
        setRow()

        icon().assertDoesNotExist()
        name().assertExists()
    }

    @Test
    fun iconBeforeName_whenIconsAreOn() {
        cache = createCache()
        setRow()

        listOf(Alignment.Start, Alignment.CenterHorizontally, Alignment.End).forEach {
            alignment = it
            composeTestRule.waitForIdle()

            assertTrue(icon().getUnclippedBoundsInRoot().right <= name().getUnclippedBoundsInRoot().left)
        }
    }

    @Test
    fun iconIsAsTallAsTheText() {
        cache = createCache()
        setRow()

        listOf(1f, 2f).forEach { scale ->
            fontScale = scale
            composeTestRule.waitForIdle()
            val textHeight = with(Density(composeTestRule.density.density, scale)) {
                EXPECTED_TEXT_SIZE.toDp()
            }

            icon().assertHeightIsEqualTo(textHeight)
        }
    }

    @Test
    fun rowHeightIsTheSameWithIcons() {
        setRow()
        val heightWithout = rowHeight()

        cache = createCache()
        composeTestRule.waitForIdle()

        icon().assertExists()
        assertEquals(heightWithout, rowHeight())
    }

    @Test
    fun nameStaysPut_whileIconLoads() {
        val loadAllowed = CountDownLatch(1)
        val loaded = CountDownLatch(1)
        cache = AppIconCache { _, _ ->
            loadAllowed.await()
            ImageBitmap(1, 1).also { loaded.countDown() }
        }
        setRow()
        val leftWhileLoading = name().getUnclippedBoundsInRoot().left

        loadAllowed.countDown()
        loaded.await()
        composeTestRule.waitForIdle()

        assertTrue(leftWhileLoading > 0.dp)
        assertEquals(leftWhileLoading, name().getUnclippedBoundsInRoot().left)
    }

    @Test
    fun defaultIcon_whenLoadingFails() {
        cache = AppIconCache { _, _ -> null }
        setRow()

        // Something is drawn, rather than the plain background
        composeTestRule.waitUntil {
            val pixels = icon().captureToImage().toPixelMap()
            (0 until pixels.width).any { x -> pixels[x, pixels.height / 2] != pixels[0, 0] }
        }
    }

    @Test
    fun iconReloads_whenItsAppChanges() {
        val loads = AtomicInteger()
        val countingCache = AppIconCache { _, _ -> ImageBitmap(1, 1).also { loads.incrementAndGet() } }
        cache = countingCache
        setRow()
        composeTestRule.waitUntil { countingCache.cached(calendar, iconSizePx()) != null }

        countingCache.remove(calendar.packageName, calendar.user)

        composeTestRule.waitUntil { loads.get() == 2 }
    }

    @Test
    fun iconStays_whenItsAppIsUninstalled() {
        val red = ImageBitmap(1, 1).also { Canvas(it).drawRect(0f, 0f, 1f, 1f, Paint().apply { color = Color.Red }) }
        val loads = AtomicInteger()
        val uninstalledCache = AppIconCache { _, _ -> if (loads.incrementAndGet() == 1) red else null }
        cache = uninstalledCache
        setRow()
        composeTestRule.waitUntil { iconCentre() == Color.Red }

        uninstalledCache.remove(calendar.packageName, calendar.user)
        composeTestRule.waitUntil { loads.get() == 2 }
        composeTestRule.waitForIdle()

        assertEquals(Color.Red, iconCentre())
    }

    private fun iconCentre(): Color {
        val pixels = icon().captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 2]
    }

    private fun iconSizePx() = with(composeTestRule.density) { EXPECTED_TEXT_SIZE.roundToPx() }
}
