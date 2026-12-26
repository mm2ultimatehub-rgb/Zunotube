/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package net.newpipe.app.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ZunoBrandPaletteTest {

    @Test
    fun darkPaletteMatchesZunoTubeGraphiteAndTurquoiseIdentity() {
        assertEquals(Color(0xFF0B1214), logoBackground)
        assertEquals(Color(0xFF0B1214), backgroundDark)
        assertEquals(Color(0xFF111F22), surfaceDark)
        assertEquals(Color(0xFFA3F0F0), primaryDark)
        assertEquals(Color(0xFFE6F2F2), onBackgroundDark)
    }

    @Test
    fun primaryAndTextColorsKeepReadableContrast() {
        assertTrue(
            contrastRatio(onBackgroundDark, backgroundDark) >= 7.0,
            "Dark theme text must keep a strong contrast against the graphite background"
        )
        assertTrue(
            contrastRatio(primaryDark, surfaceDark) >= 4.5,
            "Turquoise actions must remain readable on dark surfaces"
        )
        assertTrue(
            contrastRatio(onPrimaryLight, primaryLight) >= 4.5,
            "Light theme primary buttons must keep readable labels"
        )
    }

    private fun contrastRatio(first: Color, second: Color): Double {
        val firstLuminance = relativeLuminance(first)
        val secondLuminance = relativeLuminance(second)
        val lighter = maxOf(firstLuminance, secondLuminance)
        val darker = minOf(firstLuminance, secondLuminance)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linear(channel: Float): Double {
            val value = channel.toDouble()
            return if (value <= 0.04045) {
                value / 12.92
            } else {
                ((value + 0.055) / 1.055).pow(2.4)
            }
        }

        return 0.2126 * linear(color.red) +
            0.7152 * linear(color.green) +
            0.0722 * linear(color.blue)
    }
}
