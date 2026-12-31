package com.geecee.escapelauncher.core.ui.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SingleColourShapeTest {
    private val clear = 0x00000000
    private val white = 0xFFFFFFFF.toInt()
    private val offWhite = 0xFFFAFAFA.toInt()
    private val fadedWhite = 0x40FFFFFF
    private val black = 0xFF000000.toInt()
    private val red = 0xFFFF0000.toInt()

    @Test
    fun `a white line icon is a single colour shape`() {
        assertTrue(isSingleColourShape(intArrayOf(clear, white, fadedWhite, offWhite, clear)))
    }

    @Test
    fun `a black line icon is a single colour shape`() {
        assertTrue(isSingleColourShape(intArrayOf(clear, black, black, clear)))
    }

    @Test
    fun `an icon with a logo on a background isn't`() {
        assertFalse(isSingleColourShape(intArrayOf(clear, white, red, white, clear)))
    }

    @Test
    fun `an icon that fills its whole space isn't`() {
        assertFalse(isSingleColourShape(intArrayOf(white, white, white, white)))
    }

    @Test
    fun `an empty icon isn't`() {
        assertFalse(isSingleColourShape(intArrayOf(clear, clear)))
    }
}
