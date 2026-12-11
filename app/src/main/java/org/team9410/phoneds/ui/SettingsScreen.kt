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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.team9410.phoneds.protocol.RobotAddress
import org.team9410.phoneds.settings.TeamSettings
import org.team9410.phoneds.ui.controls.ColorPicker
import org.team9410.phoneds.ui.theme.DriverStationTheme
import org.team9410.phoneds.ui.theme.DsColors
import org.team9410.phoneds.ui.theme.luminance

// Team number and robot address. Only reachable from the menu, where the robot is always disabled.
@Composable
fun SettingsScreen(
    current: TeamSettings,
    onSave: (TeamSettings) -> Unit,
    onBack: () -> Unit,
) {
    var teamText by remember { mutableStateOf(current.teamNumber.toString()) }
    var useCustom by remember { mutableStateOf(current.customAddress != null) }
    var addressText by remember { mutableStateOf(current.customAddress ?: "") }
    var accent by remember { mutableIntStateOf(current.accent) }

    val team = teamText.toIntOrNull()?.takeIf(RobotAddress::isValidTeam)
    val addressOk = !useCustom || RobotAddress.isValidIpv4(addressText)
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
                TabChip("Colors", tab == SettingsTab.Colors, Color(accent)) { tab = SettingsTab.Colors }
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Custom robot address", color = DsColors.Text, fontWeight = FontWeight.Medium)
                                    Text("For testing, e.g. a simulator", color = DsColors.TextDim, fontSize = 13.sp)
                                }
                                Switch(
                                    checked = useCustom,
                                    onCheckedChange = { useCustom = it },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = Color(accent),
                                        checkedThumbColor = DsColors.Background,
                                    ),
                                )
                            }
                            if (useCustom) {
                                OutlinedTextField(
                                    value = addressText,
                                    onValueChange = { addressText = it.filter { c -> c.isDigit() || c == '.' }.take(15) },
                                    label = { Text("Robot address") },
                                    placeholder = { Text("192.168.1.50") },
                                    singleLine = true,
                                    isError = !addressOk,
                                    supportingText = {
                                        if (!addressOk) Text("Enter an address like 10.94.10.2", color = DsColors.EStop)
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    SettingsTab.Colors -> ColorPicker(accent, onChange = { accent = it }, modifier = Modifier.fillMaxWidth())
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Puts the defaults back in the form. Nothing changes until Save.
                OutlinedButton(
                    onClick = {
                        val defaults = TeamSettings()
                        teamText = defaults.teamNumber.toString()
                        useCustom = false
                        addressText = ""
                        accent = defaults.accent
                    },
                    border = BorderStroke(1.5.dp, DsColors.ControlOutline),
                    modifier = Modifier.weight(1f).height(44.dp),
                ) {
                    Text("Reset to defaults", color = DsColors.Text, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        if (team != null && addressOk) {
                            onSave(TeamSettings(team, if (useCustom) addressText.trim() else null, accent))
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

private enum class SettingsTab { Team, Colors }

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
