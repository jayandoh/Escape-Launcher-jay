package com.geecee.escapelauncher.feature.appslist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * For a frame after a drag hands the keyboard back to Android, the keyboard height Compose reports can still
 * be the other end: 0 when it settled up, full when it settled down. Where it came to rest decides instead.
 */
class SearchOverlayDragEndTest {

    private val full = 883

    @Test
    fun `settling up stays open even while the height still reads 0`() {
        assertEquals(DragEnd.Wait, dragEnd(restedOpen = true, imeBottom = 0, fullHeight = full))
    }

    @Test
    fun `settling up stays open once the height catches up`() {
        assertEquals(DragEnd.StayOpen, dragEnd(restedOpen = true, imeBottom = full, fullHeight = full))
    }

    @Test
    fun `settling down closes even while the height still reads full`() {
        assertEquals(DragEnd.Close, dragEnd(restedOpen = false, imeBottom = full, fullHeight = full))
    }

    @Test
    fun `without a known resting place the height decides`() {
        assertEquals(DragEnd.Close, dragEnd(restedOpen = null, imeBottom = 0, fullHeight = full))
        assertEquals(DragEnd.StayOpen, dragEnd(restedOpen = null, imeBottom = full, fullHeight = full))
        assertEquals(DragEnd.Wait, dragEnd(restedOpen = null, imeBottom = 400, fullHeight = full))
    }

    @Test
    fun `settling down doesn't flash the search while the height still reads full`() {
        val alpha = searchAlpha(
            fadedOut = false, showingResults = false, keyboardMoving = false, dragSession = true,
            restedOpen = false, imeBottom = full, fullHeight = full
        )
        assertEquals(0f, alpha)
    }

    @Test
    fun `settling up doesn't blink the search out while the height still reads 0`() {
        val alpha = searchAlpha(
            fadedOut = false, showingResults = false, keyboardMoving = false, dragSession = true,
            restedOpen = true, imeBottom = 0, fullHeight = full
        )
        assertEquals(1f, alpha)
    }

    @Test
    fun `the search fades with the keyboard while it moves`() {
        val alpha = searchAlpha(
            fadedOut = false, showingResults = false, keyboardMoving = true, dragSession = true,
            restedOpen = null, imeBottom = 441, fullHeight = 882
        )
        assertEquals(0.5f, alpha)
    }

    @Test
    fun `results stay fully visible whatever the keyboard does`() {
        val alpha = searchAlpha(
            fadedOut = false, showingResults = true, keyboardMoving = true, dragSession = true,
            restedOpen = null, imeBottom = 100, fullHeight = full
        )
        assertEquals(1f, alpha)
    }

    @Test
    fun `a stale 0 height right after settling up doesn't close the search`() {
        assertFalse(
            closesAtRest(
                imeWasVisible = true, showingResults = false, imeBottom = 0, imeHeadingVisible = false,
                keyboardMoving = false, dragSession = true
            )
        )
    }
}
