package org.team9410.phoneds.settings

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import org.team9410.phoneds.protocol.AllianceStation
import org.team9410.phoneds.protocol.RobotAddress
import org.team9410.phoneds.ui.theme.PowerhouseGold

const val POWERHOUSE_TEAM = 9410
const val DEFAULT_TEAM = POWERHOUSE_TEAM
val DEFAULT_ACCENT = PowerhouseGold.toArgb()

// Where the driver station sends packets. The first two need no typing.
enum class Connection(val label: String, val needsAddress: Boolean, val hint: String) {
    RobotRadio("Robot radio", false, "Uses 10.TE.AM.2 from the team number"),
    Systemcore("Systemcore Wi-Fi", false, "Systemcore's own Wi-Fi network, ${RobotAddress.SYSTEMCORE}"),
    Simulator("Simulator on a laptop", true, "The laptop running the WPILib simulation, on the same Wi-Fi"),
    Custom("Custom address", true, "Any robot or computer on the network"),
}

data class TeamSettings(
    val teamNumber: Int = DEFAULT_TEAM,
    val connection: Connection = Connection.RobotRadio,
    // Only used when the connection needs a typed address
    val customAddress: String? = null,
    // Accent color as ARGB, e.g. 0xFFEFCC3C (Powerhouse gold)
    val accent: Int = DEFAULT_ACCENT,
    // Which side the robot is on. Sent in every packet; robot code reads it as the alliance.
    val alliance: AllianceStation = AllianceStation.Red1,
    // Text size on the driving screens, which ignore the phone's own font size. 1 = normal.
    val drivingTextScale: Float = 1f,
) {
    val robotAddress: String get() = when (connection) {
        Connection.RobotRadio -> RobotAddress.forTeam(teamNumber)
        Connection.Systemcore -> RobotAddress.SYSTEMCORE
        Connection.Simulator, Connection.Custom -> customAddress ?: RobotAddress.forTeam(teamNumber)
    }

    // Short text for the menu, e.g. "10.94.10.2" or "Simulator 192.168.1.50"
    val connectionSummary: String get() = when (connection) {
        Connection.RobotRadio -> robotAddress
        Connection.Systemcore -> "Systemcore $robotAddress"
        Connection.Simulator -> "Simulator $robotAddress"
        Connection.Custom -> "Custom $robotAddress"
    }

    // The Powerhouse logo is only shown for team 9410
    val isPowerhouse: Boolean get() = teamNumber == POWERHOUSE_TEAM
}

val DRIVING_TEXT_SCALES = 0.8f..1.25f

// Lets any screen show the team number without passing it through every function
val LocalTeamSettings = staticCompositionLocalOf { TeamSettings() }

// Saved on the phone, so settings survive restarts
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("team_settings", Context.MODE_PRIVATE)

    // Anything missing or invalid falls back to the defaults
    fun load(): TeamSettings {
        val address = prefs.getString(KEY_ADDRESS, null)?.takeIf(RobotAddress::isValidIpv4)
        val savedConnection = Connection.entries.firstOrNull { it.name == prefs.getString(KEY_CONNECTION, null) }
        // Older versions saved only a custom address
        var connection = savedConnection ?: if (address != null) Connection.Custom else Connection.RobotRadio
        if (connection.needsAddress && address == null) connection = Connection.RobotRadio
        return TeamSettings(
            teamNumber = prefs.getInt(KEY_TEAM, DEFAULT_TEAM).takeIf(RobotAddress::isValidTeam) ?: DEFAULT_TEAM,
            connection = connection,
            customAddress = address,
            accent = prefs.getInt(KEY_ACCENT_ARGB, DEFAULT_ACCENT),
            alliance = AllianceStation.entries.firstOrNull { it.name == prefs.getString(KEY_ALLIANCE, null) }
                ?: AllianceStation.Red1,
            drivingTextScale = prefs.getFloat(KEY_TEXT_SCALE, 1f).coerceIn(DRIVING_TEXT_SCALES),
        )
    }

    fun save(settings: TeamSettings) {
        prefs.edit {
            putInt(KEY_TEAM, settings.teamNumber)
            putString(KEY_CONNECTION, settings.connection.name)
            if (settings.customAddress == null) remove(KEY_ADDRESS) else putString(KEY_ADDRESS, settings.customAddress)
            putInt(KEY_ACCENT_ARGB, settings.accent)
            putString(KEY_ALLIANCE, settings.alliance.name)
            putFloat(KEY_TEXT_SCALE, settings.drivingTextScale)
            remove(KEY_OLD_ACCENT_PRESET)
        }
    }

    private companion object {
        const val KEY_TEAM = "team_number"
        const val KEY_CONNECTION = "connection"
        const val KEY_ADDRESS = "custom_address"
        const val KEY_ACCENT_ARGB = "accent_argb"
        const val KEY_ALLIANCE = "alliance"
        const val KEY_TEXT_SCALE = "driving_text_scale"
        const val KEY_OLD_ACCENT_PRESET = "accent_color"
    }
}
