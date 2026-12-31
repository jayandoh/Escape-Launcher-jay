package com.geecee.escapelauncher.core.ui.composables

import android.content.ComponentName
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
import kotlin.math.abs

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
    private var tinted by mutableStateOf(false)
    private var colorScheme by mutableStateOf(darkColorScheme())
    private var onWallpaper by mutableStateOf(false)

    private fun createCache() = AppIconCache { _, _ -> ImageBitmap(1, 1) }

    private fun setRow() {
        composeTestRule.setContent {
            EscapeThemePreview {
                CompositionLocalProvider(
                    LocalAppIconCache provides cache,
                    LocalTintAppIcons provides tinted,
                    LocalDensity provides Density(LocalDensity.current.density, fontScale)
                ) {
                    MaterialTheme(colorScheme = colorScheme, typography = MaterialTheme.typography) {
                        Column {
                            HomeScreenItem(
                                modifier = Modifier.testTag("row"),
                                appName = calendar.displayName,
                                onAppClick = {},
                                onAppLongClick = {},
                                alignment = alignment,
                                color = if (onWallpaper) colorScheme.primaryFixed else colorScheme.primary,
                                app = calendar
                            )
                        }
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
        val loads = AtomicInteger()
        val uninstalledCache = AppIconCache { _, _ -> if (loads.incrementAndGet() == 1) plainIcon(Color.Red) else null }
        cache = uninstalledCache
        setRow()
        composeTestRule.waitUntil { iconCentre() == Color.Red }

        uninstalledCache.remove(calendar.packageName, calendar.user)
        composeTestRule.waitUntil { loads.get() == 2 }
        composeTestRule.waitForIdle()

        assertEquals(Color.Red, iconCentre())
    }

    @Test
    fun iconKeepsItsColour_whenTintIsOff() {
        cache = AppIconCache { _, _ -> plainIcon(Color.Red) }
        setRow()

        composeTestRule.waitUntil { iconCentre() == Color.Red }
    }

    @Test
    fun tintedIcon_goesFromTheDarkerToTheLighterThemeColour() {
        tinted = true
        val dark = darkColorScheme(primary = Color.Yellow, onPrimary = Color.Blue)
        val light = lightColorScheme(primary = Color.Blue, onPrimary = Color.Yellow)
        setRow()

        listOf(dark, light).forEach { scheme ->
            colorScheme = scheme
            cache = AppIconCache { _, _ -> plainIcon(Color.White) }
            composeTestRule.waitUntil { iconCentre().isCloseTo(Color.Yellow) }
            cache = AppIconCache { _, _ -> plainIcon(Color.Black) }
            composeTestRule.waitUntil { iconCentre().isCloseTo(Color.Blue) }
        }
    }

    @Test
    fun tintedIcon_matchesTheNamesOnAWallpaper() {
        tinted = true
        onWallpaper = true
        colorScheme = lightColorScheme(
            primary = Color.Red,
            onPrimary = Color.White,
            primaryFixed = Color.Yellow,
            onPrimaryFixed = Color.Blue
        )
        setRow()

        cache = AppIconCache { _, _ -> plainIcon(Color.White) }
        composeTestRule.waitUntil { iconCentre().isCloseTo(Color.Yellow) }
        cache = AppIconCache { _, _ -> plainIcon(Color.Black) }
        composeTestRule.waitUntil { iconCentre().isCloseTo(Color.Blue) }
    }

    @Test
    fun tintedIcon_hasNoneOfItsOwnColour() {
        tinted = true
        colorScheme = darkColorScheme(primary = Color.White, onPrimary = Color.Black)
        cache = AppIconCache { _, _ -> plainIcon(Color.Red) }
        setRow()

        composeTestRule.waitUntil { iconCentre().let { it.red > 0.1f && it.isCloseTo(Color(it.red, it.red, it.red)) } }
    }

    @Test
    fun tintedLineIcon_hasTheColourOfTheName() {
        tinted = true
        setRow()

        // The lighter and darker theme colours are the wrong way round in one of these, whichever the icon's colour is
        listOf(
            darkColorScheme(primary = Color.Yellow, onPrimary = Color.Blue),
            lightColorScheme(primary = Color.Blue, onPrimary = Color.Yellow)
        ).forEach { scheme ->
            colorScheme = scheme
            listOf(Color.White, Color.Black).forEach { iconColour ->
                cache = AppIconCache { _, _ -> dotIcon(iconColour) }
                composeTestRule.waitUntil { cache?.cached(calendar, iconSizePx()) != null }
                composeTestRule.waitUntil { iconCentre().isCloseTo(scheme.primary) }
            }
        }
    }

    @Test
    fun tintedIcon_staysTransparentWhereItWas() {
        tinted = true
        colorScheme = darkColorScheme(primary = Color.Yellow, onPrimary = Color.Blue)
        cache = AppIconCache { _, _ -> plainIcon(Color.Transparent) }
        setRow()
        val background = iconCentre()
        composeTestRule.waitUntil { cache?.cached(calendar, iconSizePx()) != null }
        composeTestRule.waitForIdle()

        assertEquals(background, iconCentre())
    }

    private fun plainIcon(color: Color) = ImageBitmap(1, 1).also {
        Canvas(it).drawRect(0f, 0f, 1f, 1f, Paint().apply { this.color = color })
    }

    /** A square in the middle, with nothing around it */
    private fun dotIcon(color: Color) = ImageBitmap(30, 30).also {
        Canvas(it).drawRect(5f, 5f, 25f, 25f, Paint().apply { this.color = color })
    }

    private fun Color.isCloseTo(other: Color) =
        abs(red - other.red) < 0.02f && abs(green - other.green) < 0.02f && abs(blue - other.blue) < 0.02f

    private fun iconCentre(): Color {
        val pixels = icon().captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 2]
    }

    private fun iconSizePx() = with(composeTestRule.density) { EXPECTED_TEXT_SIZE.roundToPx() }
}
