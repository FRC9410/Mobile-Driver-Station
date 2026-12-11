package org.team9410.phoneds.ui.theme

import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccentColorsTest {
    private val gold = 0xFFEFCC3C.toInt()

    @Test
    fun parsesHex() {
        assertEquals(gold, ColorHex.parse("#EFCC3C"))
        assertEquals(gold, ColorHex.parse("efcc3c"))
        assertEquals(gold, ColorHex.parse("  #efCC3c "))
        assertNull(ColorHex.parse(""))
        assertNull(ColorHex.parse("#EFCC3"))
        assertNull(ColorHex.parse("#EFCC3C00"))
        assertNull(ColorHex.parse("#GGCC3C"))
    }

    @Test
    fun formatsHex() {
        assertEquals("#EFCC3C", ColorHex.format(gold))
        assertEquals("#000000", ColorHex.format(0xFF000000.toInt()))
        assertEquals(gold, ColorHex.parse(ColorHex.format(gold)))
    }

    @Test
    fun hsv() {
        val red = toHsv(0xFFFF0000.toInt())
        assertEquals(0f, red.hue, 0.01f)
        assertEquals(1f, red.saturation, 0.01f)
        assertEquals(1f, red.value, 0.01f)
        assertEquals(120f, toHsv(0xFF00FF00.toInt()).hue, 0.01f)
        assertEquals(240f, toHsv(0xFF0000FF.toInt()).hue, 0.01f)
        assertEquals(0f, toHsv(0xFF808080.toInt()).saturation, 0.01f)
        assertEquals(48.3f, toHsv(gold).hue, 0.1f)
    }

    @Test
    fun presetsDontClash() {
        AccentColor.entries.forEach { preset ->
            val argb = preset.color.toArgb()
            assertNull(preset.name, accentClash(argb))
        }
    }

    @Test
    fun clashes() {
        assertEquals(AccentClash.LooksLikeEStop, accentClash(0xFFE53935.toInt()))
        assertEquals(AccentClash.LooksLikeEnabled, accentClash(0xFF2ECC71.toInt()))
        assertEquals(AccentClash.LooksLikeWarning, accentClash(0xFFFF8A00.toInt()))
        assertEquals(AccentClash.TooDark, accentClash(0xFF101030.toInt()))
        assertNull(accentClash(0xFF4F8DF7.toInt()))
    }
}
