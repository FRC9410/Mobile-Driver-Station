package org.team9410.phoneds.settings

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.edit
import org.team9410.phoneds.protocol.RobotAddress
import org.team9410.phoneds.ui.theme.AccentColor

const val POWERHOUSE_TEAM = 9410
const val DEFAULT_TEAM = POWERHOUSE_TEAM

// Which team's robot to talk to. customAddress overrides 10.TE.AM.2, e.g. for testing against a simulator.
data class TeamSettings(
    val teamNumber: Int = DEFAULT_TEAM,
    val customAddress: String? = null,
    val accent: AccentColor = AccentColor.PowerhouseGold,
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
        accent = AccentColor.entries.firstOrNull { it.name == prefs.getString(KEY_ACCENT, null) }
            ?: AccentColor.PowerhouseGold,
    )

    fun save(settings: TeamSettings) {
        prefs.edit {
            putInt(KEY_TEAM, settings.teamNumber)
            if (settings.customAddress == null) remove(KEY_ADDRESS) else putString(KEY_ADDRESS, settings.customAddress)
            putString(KEY_ACCENT, settings.accent.name)
        }
    }

    private companion object {
        const val KEY_TEAM = "team_number"
        const val KEY_ADDRESS = "custom_address"
        const val KEY_ACCENT = "accent_color"
    }
}
