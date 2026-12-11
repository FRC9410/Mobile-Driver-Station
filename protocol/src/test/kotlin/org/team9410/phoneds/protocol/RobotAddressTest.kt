package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class RobotAddressTest {
    @Test
    fun teamAddresses() {
        assertEquals("10.94.10.2", RobotAddress.forTeam(9410))
        assertEquals("10.2.54.2", RobotAddress.forTeam(254))
        assertEquals("10.0.1.2", RobotAddress.forTeam(1))
        assertEquals("10.123.45.2", RobotAddress.forTeam(12345))
        assertEquals("10.255.99.2", RobotAddress.forTeam(RobotAddress.MAX_TEAM))
    }

    @Test
    fun teamRange() {
        assertTrue(RobotAddress.isValidTeam(1))
        assertTrue(RobotAddress.isValidTeam(9410))
        assertFalse(RobotAddress.isValidTeam(0))
        assertFalse(RobotAddress.isValidTeam(-5))
        assertFalse(RobotAddress.isValidTeam(25600))
        assertThrows<IllegalArgumentException> { RobotAddress.forTeam(0) }
    }

    @Test
    fun systemcoreAddressIsValid() = assertTrue(RobotAddress.isValidIpv4(RobotAddress.SYSTEMCORE))

    @Test
    fun ipv4() {
        assertTrue(RobotAddress.isValidIpv4("10.94.10.2"))
        assertTrue(RobotAddress.isValidIpv4("192.168.1.50"))
        assertTrue(RobotAddress.isValidIpv4(" 172.30.0.1 "))
        assertFalse(RobotAddress.isValidIpv4(""))
        assertFalse(RobotAddress.isValidIpv4("10.94.10"))
        assertFalse(RobotAddress.isValidIpv4("10.94.10.2.1"))
        assertFalse(RobotAddress.isValidIpv4("10.94.256.2"))
        assertFalse(RobotAddress.isValidIpv4("10..10.2"))
        assertFalse(RobotAddress.isValidIpv4("10.94.a.2"))
        assertFalse(RobotAddress.isValidIpv4("1000.1.1.1"))
        assertFalse(RobotAddress.isValidIpv4("roboRIO-9410-FRC.local"))
    }
}
