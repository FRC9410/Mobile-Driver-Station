package org.team9410.phoneds.ui.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.team9410.phoneds.ui.theme.AccentColor
import org.team9410.phoneds.ui.theme.ColorHex
import org.team9410.phoneds.ui.theme.DsColors
import org.team9410.phoneds.ui.theme.accentClash
import org.team9410.phoneds.ui.theme.toHsv

// Pick any accent color: quick presets, a saturation/brightness square, a hue bar, or a typed hex code.
// Calls onChange with an ARGB int whenever the color changes.
@Composable
fun ColorPicker(argb: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val currentOnChange by rememberUpdatedState(onChange)
    // Hue is kept separately so it isn't lost when the color is dragged to white, black or grey
    val start = remember { toHsv(argb) }
    var hue by remember { mutableFloatStateOf(start.hue) }
    var saturation by remember { mutableFloatStateOf(start.saturation) }
    var value by remember { mutableFloatStateOf(start.value) }
    var hexText by remember { mutableStateOf(ColorHex.format(argb)) }

    // Presets and Reset change the color from outside; follow them
    LaunchedEffect(argb) {
        val current = Color.hsv(hue, saturation, value).toArgb()
        if (current != argb) {
            val hsv = toHsv(argb)
            if (hsv.saturation > 0f) hue = hsv.hue
            saturation = hsv.saturation
            value = hsv.value
        }
        if (ColorHex.parse(hexText) != argb) hexText = ColorHex.format(argb)
    }

    fun pick(h: Float = hue, s: Float = saturation, v: Float = value) {
        hue = h
        saturation = s
        value = v
        val next = Color.hsv(h, s, v).toArgb()
        hexText = ColorHex.format(next)
        currentOnChange(next)
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AccentColor.entries.forEach { preset ->
                val presetArgb = preset.color.toArgb()
                Swatch(preset.color, selected = presetArgb == argb, onClick = { onChange(presetArgb) })
            }
        }

        // Left to right: grey to full color. Top to bottom: bright to dark.
        val pureHue = Color.hsv(hue, 1f, 1f)
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(10.dp))
                .pointerInput(Unit) {
                    fun at(p: Offset) = pick(
                        s = (p.x / size.width).coerceIn(0f, 1f),
                        v = 1f - (p.y / size.height).coerceIn(0f, 1f),
                    )
                    detectTapGestures { at(it) }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        pick(
                            s = (change.position.x / size.width).coerceIn(0f, 1f),
                            v = 1f - (change.position.y / size.height).coerceIn(0f, 1f),
                        )
                    }
                },
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawRect(Brush.horizontalGradient(listOf(Color.White, pureHue)))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val marker = Offset(saturation * size.width, (1f - value) * size.height)
                drawCircle(Color.Black, 9.dp.toPx(), marker, style = Stroke(3.dp.toPx()))
                drawCircle(Color.White, 9.dp.toPx(), marker, style = Stroke(1.5.dp.toPx()))
            }
        }

        val hues = remember { (0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) } }
        Box(
            Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .pointerInput(Unit) {
                    detectTapGestures { pick(h = (it.x / size.width).coerceIn(0f, 1f) * 359.9f) }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        pick(h = (change.position.x / size.width).coerceIn(0f, 1f) * 359.9f)
                    }
                },
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawRect(Brush.horizontalGradient(hues))
                val x = hue / 360f * size.width
                drawCircle(Color.White, size.height / 2 - 2.dp.toPx(), Offset(x, size.height / 2), style = Stroke(3.dp.toPx()))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Color(argb)).border(2.dp, DsColors.ControlOutline, CircleShape))
            Box(Modifier.width(12.dp))
            OutlinedTextField(
                value = hexText,
                onValueChange = { text ->
                    hexText = text.uppercase().filter { it == '#' || it.isLetterOrDigit() }.take(7)
                    ColorHex.parse(hexText)?.let(onChange)
                },
                label = { Text("Hex") },
                singleLine = true,
                isError = ColorHex.parse(hexText) == null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(argb),
                    focusedLabelColor = Color(argb),
                    cursorColor = Color(argb),
                    focusedTextColor = DsColors.Text,
                    unfocusedTextColor = DsColors.Text,
                ),
                modifier = Modifier.width(150.dp),
            )
        }

        accentClash(argb)?.let { clash ->
            Text("Heads up: ${clash.message}", color = DsColors.Warning, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Swatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .border(3.dp, if (selected) DsColors.Text else Color.Transparent, CircleShape)
            .padding(5.dp)
            .background(color, CircleShape)
            .clickable(onClick = onClick),
    )
}
