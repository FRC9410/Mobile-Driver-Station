package org.team9410.phoneds.protocol

object RobotAddress {
    // 10.TE.AM.2 only works while TE fits in one address byte (0-255)
    const val MAX_TEAM = 25599

    // Systemcore's built-in Wi-Fi access point (from WPILib's SystemcoreTesting notes)
    const val SYSTEMCORE = "172.30.0.1"

    fun isValidTeam(team: Int): Boolean = team in 1..MAX_TEAM

    // The roboRIO's address on the team radio network, e.g. 9410 -> 10.94.10.2, 254 -> 10.2.54.2
    fun forTeam(team: Int): String {
        require(isValidTeam(team)) { "Team number must be 1 to $MAX_TEAM" }
        return "10.${team / 100}.${team % 100}.2"
    }

    // Plain dotted IPv4 like 10.94.10.2 or 192.168.1.50
    fun isValidIpv4(text: String): Boolean {
        val parts = text.trim().split(".")
        return parts.size == 4 && parts.all { part ->
            part.isNotEmpty() && part.length <= 3 && part.all(Char::isDigit) && part.toInt() in 0..255
        }
    }
}
