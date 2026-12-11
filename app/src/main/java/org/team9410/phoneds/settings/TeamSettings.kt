package org.team9410.phoneds.settings

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import org.team9410.phoneds.protocol.RobotAddress
import org.team9410.phoneds.ui.theme.AccentColor

const val POWERHOUSE_TEAM = 9410
const val DEFAULT_TEAM = POWERHOUSE_TEAM
val DEFAULT_ACCENT = AccentColor.PowerhouseGold.color.toArgb()

// Which team's robot to talk to. customAddress overrides 10.TE.AM.2, e.g. for testing against a simulator.
data class TeamSettings(
    val teamNumber: Int = DEFAULT_TEAM,
    val customAddress: String? = null,
    // Accent color as ARGB, e.g. 0xFFEFCC3C (Powerhouse gold)
    val accent: Int = DEFAULT_ACCENT,
) {
    val robotAddress: String get() = customAddress ?: RobotAddress.forTeam(teamNumber)

    // The Powerhouse logo is only shown for team 9410
    val isPowerhouse: Boolean get() = teamNumber == POWERHOUSE_TEAM
}

// Lets any screen show the team number without passing it through every function
val LocalTeamSettings = staticCompositionLocalOf { TeamSettings() }

// Saved on the phone, so settings survive restarts
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("team_settings", Context.MODE_PRIVATE)

    // Anything missing or invalid falls back to the defaults
    fun load(): TeamSettings = TeamSettings(
        teamNumber = prefs.getInt(KEY_TEAM, DEFAULT_TEAM).takeIf(RobotAddress::isValidTeam) ?: DEFAULT_TEAM,
        customAddress = prefs.getString(KEY_ADDRESS, null)?.takeIf(RobotAddress::isValidIpv4),
        accent = loadAccent(),
    )

    private fun loadAccent(): Int {
        if (prefs.contains(KEY_ACCENT_ARGB)) return prefs.getInt(KEY_ACCENT_ARGB, DEFAULT_ACCENT)
        // Older versions saved a preset name
        val preset = AccentColor.entries.firstOrNull { it.name == prefs.getString(KEY_ACCENT_PRESET, null) }
        return preset?.color?.toArgb() ?: DEFAULT_ACCENT
    }

    fun save(settings: TeamSettings) {
        prefs.edit {
            putInt(KEY_TEAM, settings.teamNumber)
            if (settings.customAddress == null) remove(KEY_ADDRESS) else putString(KEY_ADDRESS, settings.customAddress)
            putInt(KEY_ACCENT_ARGB, settings.accent)
            remove(KEY_ACCENT_PRESET)
        }
    }

    private companion object {
        const val KEY_TEAM = "team_number"
        const val KEY_ADDRESS = "custom_address"
        const val KEY_ACCENT_ARGB = "accent_argb"
        const val KEY_ACCENT_PRESET = "accent_color"
    }
}
