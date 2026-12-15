package org.team9410.phoneds.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.team9410.phoneds.protocol.RestartKind
import org.team9410.phoneds.protocol.RobotAddress
import org.team9410.phoneds.settings.Connection
import org.team9410.phoneds.settings.DRIVING_TEXT_SCALES
import org.team9410.phoneds.settings.TeamSettings
import org.team9410.phoneds.ui.controls.ColorPicker
import org.team9410.phoneds.ui.controls.HoldButton
import org.team9410.phoneds.ui.controls.REBOOT_HOLD_NANOS
import org.team9410.phoneds.ui.theme.DriverStationTheme
import org.team9410.phoneds.ui.theme.DsColors
import org.team9410.phoneds.ui.theme.luminance
import kotlin.math.roundToInt

// Team number and robot address. Only reachable from the menu, where the robot is always disabled.
@Composable
fun SettingsScreen(
    current: TeamSettings,
    onSave: (TeamSettings) -> Unit,
    onBack: () -> Unit,
    robotConnected: Boolean = false,
    restarting: RestartKind? = null,
    onReboot: () -> Unit = {},
    onRestartCode: () -> Unit = {},
) {
    var teamText by remember { mutableStateOf(current.teamNumber.toString()) }
    var connection by remember { mutableStateOf(current.connection) }
    var addressText by remember { mutableStateOf(current.customAddress ?: "") }
    var accent by remember { mutableIntStateOf(current.accent) }
    var textScale by remember { mutableFloatStateOf(current.drivingTextScale) }

    val team = teamText.toIntOrNull()?.takeIf(RobotAddress::isValidTeam)
    val addressOk = !connection.needsAddress || RobotAddress.isValidIpv4(addressText)
    val canSave = team != null && addressOk

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(accent),
        focusedLabelColor = Color(accent),
        cursorColor = Color(accent),
        unfocusedTextColor = DsColors.Text,
        focusedTextColor = DsColors.Text,
    )

    var tab by remember { mutableStateOf(SettingsTab.Team) }

    // Header with tabs, the tab's content, and Save / Reset pinned at the bottom
    Column(
        Modifier
            .fillMaxSize()
            .background(DsColors.Background)
            .imePadding()
            .padding(horizontal = 32.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 760.dp).fillMaxWidth().weight(1f)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "‹ Back",
                    color = Color(accent),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onBack)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text("Settings", color = DsColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                TabChip("Team", tab == SettingsTab.Team, Color(accent), hasError = !canSave) { tab = SettingsTab.Team }
                Spacer(Modifier.width(8.dp))
                TabChip("Theme", tab == SettingsTab.Theme, Color(accent)) { tab = SettingsTab.Theme }
                Spacer(Modifier.width(8.dp))
                TabChip("Robot", tab == SettingsTab.Robot, Color(accent)) { tab = SettingsTab.Robot }
            }

            Spacer(Modifier.height(14.dp))

            // Scrolls only if the keyboard takes up the room
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                when (tab) {
                    SettingsTab.Team -> Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        OutlinedTextField(
                            value = teamText,
                            onValueChange = { teamText = it.filter(Char::isDigit).take(5) },
                            label = { Text("Team number") },
                            singleLine = true,
                            isError = team == null,
                            supportingText = {
                                Text(
                                    if (team != null) RobotAddress.forTeam(team) else "Enter 1 to ${RobotAddress.MAX_TEAM}",
                                    color = if (team != null) DsColors.TextDim else DsColors.EStop,
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f),
                        )

                        Column(Modifier.weight(1f)) {
                            ConnectionDropdown(connection, onSelect = { connection = it }, colors = fieldColors)
                            if (connection.needsAddress) {
                                OutlinedTextField(
                                    value = addressText,
                                    onValueChange = { addressText = it.filter { c -> c.isDigit() || c == '.' }.take(15) },
                                    label = { Text(if (connection == Connection.Simulator) "Laptop address" else "Robot address") },
                                    placeholder = { Text("192.168.1.50") },
                                    singleLine = true,
                                    isError = !addressOk,
                                    supportingText = {
                                        if (!addressOk) Text("Enter an address like 192.168.1.50", color = DsColors.EStop)
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    SettingsTab.Theme -> Column {
                        ColorPicker(accent, onChange = { accent = it }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(16.dp))
                        TextSizeSlider(textScale, Color(accent), onChange = { textScale = it })
                    }
                    SettingsTab.Robot -> RobotTab(robotConnected, restarting, Color(accent), onReboot, onRestartCode)
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Puts the defaults back in the form. Nothing changes until Save.
                OutlinedButton(
                    onClick = {
                        val defaults = TeamSettings()
                        teamText = defaults.teamNumber.toString()
                        connection = defaults.connection
                        addressText = ""
                        accent = defaults.accent
                        textScale = defaults.drivingTextScale
                    },
                    border = BorderStroke(1.5.dp, DsColors.ControlOutline),
                    modifier = Modifier.weight(1f).height(44.dp),
                ) {
                    Text("Reset to defaults", color = DsColors.Text, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        if (team != null && addressOk) {
                            onSave(
                                TeamSettings(
                                    team, connection, if (connection.needsAddress) addressText.trim() else null, accent, current.alliance,
                                    drivingTextScale = textScale,
                                ),
                            )
                        }
                    },
                    enabled = canSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(accent),
                        contentColor = if (luminance(accent) > 0.4f) Color.Black else Color.White,
                    ),
                    modifier = Modifier.weight(1f).height(44.dp),
                ) {
                    Text("Save", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

// Text size for the touch and controller screens, in 5% steps. The sample shows the size before saving.
@Composable
private fun TextSizeSlider(scale: Float, accent: Color, onChange: (Float) -> Unit) {
    val steps = ((DRIVING_TEXT_SCALES.endInclusive - DRIVING_TEXT_SCALES.start) / 0.05f).roundToInt() - 1
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Driving screen text", color = DsColors.Text, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text("${(scale * 100).roundToInt()}%", color = DsColors.TextDim)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Slider(
            value = scale,
            onValueChange = onChange,
            valueRange = DRIVING_TEXT_SCALES,
            steps = steps,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.weight(1f),
        )
        // Fixed size so it matches the driving screens, whatever the phone's font setting is
        Text("ENABLE", color = DsColors.Text, fontWeight = FontWeight.Black, fontSize = (16 * scale).sp / LocalDensity.current.fontScale)
    }
    Text("The touch and controller screens ignore the phone's font size. Big text can get cut off on small phones.", color = DsColors.TextDim, fontSize = 12.sp)
}

private enum class SettingsTab { Team, Theme, Robot }

// The robot is always disabled here (Settings is only opened from the menu)
@Composable
private fun RobotTab(
    connected: Boolean,
    restarting: RestartKind?,
    accent: Color,
    onReboot: () -> Unit,
    onRestartCode: () -> Unit,
) {
    val available = connected && restarting == null
    Column(Modifier.fillMaxWidth()) {
        Text(
            when {
                restarting == RestartKind.RebootRoboRio -> "Rebooting roboRIO. Robot code is back in about a minute."
                restarting == RestartKind.RestartCode -> "Restarting robot code. Back in a few seconds."
                connected -> "Restarting code reloads the robot program. Rebooting also clears a roboRIO e-stop."
                else -> "Not connected to a robot."
            },
            color = DsColors.TextDim,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HoldButton(
                available = available,
                label = if (restarting == RestartKind.RestartCode) "RESTARTING…" else "RESTART CODE",
                hint = if (available) "Hold 2 s" else null,
                holdNanos = REBOOT_HOLD_NANOS,
                accent = accent,
                onHoldComplete = onRestartCode,
                modifier = Modifier.weight(1f).widthIn(max = 300.dp).height(56.dp),
            )
            HoldButton(
                available = available,
                label = if (restarting == RestartKind.RebootRoboRio) "REBOOTING…" else "REBOOT ROBORIO",
                hint = if (available) "Hold 2 s" else null,
                holdNanos = REBOOT_HOLD_NANOS,
                accent = accent,
                onHoldComplete = onReboot,
                modifier = Modifier.weight(1f).widthIn(max = 300.dp).height(56.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConnectionDropdown(selected: Connection, onSelect: (Connection) -> Unit, colors: TextFieldColors) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Connect to") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            supportingText = { Text(selected.hint, color = DsColors.TextDim) },
            colors = colors,
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Connection.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

// Pill-shaped tab. A red dot marks a tab with something to fix before saving.
@Composable
private fun TabChip(label: String, selected: Boolean, accent: Color, hasError: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.18f) else DsColors.ControlFill)
            .border(1.5.dp, if (selected) accent else DsColors.ControlOutline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = if (selected) DsColors.Text else DsColors.TextDim, fontWeight = FontWeight.Bold)
        if (hasError) {
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(7.dp).background(DsColors.EStop, CircleShape))
        }
    }
}

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun SettingsScreenPreview() {
    DriverStationTheme { SettingsScreen(TeamSettings(), {}, {}) }
}
