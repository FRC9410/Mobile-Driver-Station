package org.team9410.phoneds.ui.theme

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

// Plain-Kotlin color helpers for the accent picker (no Android calls, so they unit test on a computer).
// Colors are ARGB ints, e.g. 0xFFEFCC3C.

object ColorHex {
    // "#EFCC3C" or "efcc3c" -> 0xFFEFCC3C. Anything else -> null.
    fun parse(text: String): Int? {
        val hex = text.trim().removePrefix("#")
        if (hex.length != 6 || !hex.all { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' }) return null
        return (0xFF000000 or hex.toLong(16)).toInt()
    }

    fun format(argb: Int): String = "#%06X".format(argb and 0xFFFFFF)
}

data class Hsv(val hue: Float, val saturation: Float, val value: Float)

fun toHsv(argb: Int): Hsv {
    val r = (argb shr 16 and 0xFF) / 255f
    val g = (argb shr 8 and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC
    val hue = when {
        delta == 0f -> 0f
        maxC == r -> 60f * (((g - b) / delta).mod(6f))
        maxC == g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }
    val saturation = if (maxC == 0f) 0f else delta / maxC
    return Hsv(hue, saturation, maxC)
}

// How bright a color looks, 0 (black) to 1 (white)
fun luminance(argb: Int): Float {
    fun channel(c: Int): Double {
        val s = c / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }
    val l = 0.2126 * channel(argb shr 16 and 0xFF) + 0.7152 * channel(argb shr 8 and 0xFF) + 0.0722 * channel(argb and 0xFF)
    return l.toFloat()
}

// Accent colors that would be confusing on the driver screen
enum class AccentClash(val message: String) {
    TooDark("Too dark to see on the black background"),
    LooksLikeEStop("Looks like the red used for STOP"),
    LooksLikeEnabled("Looks like the green used for ENABLED"),
    LooksLikeWarning("Looks like the orange used for warnings"),
}

fun accentClash(argb: Int): AccentClash? {
    if (luminance(argb) < 0.06f) return AccentClash.TooDark
    val (h, s, v) = toHsv(argb)
    if (s < 0.5f || v < 0.4f) return null
    return when {
        h < 15f || h >= 345f -> AccentClash.LooksLikeEStop
        h < 45f -> AccentClash.LooksLikeWarning
        h in 90f..160f -> AccentClash.LooksLikeEnabled
        else -> null
    }
}
