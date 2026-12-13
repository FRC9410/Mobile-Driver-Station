package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ControllerNameTest {
    @Test
    fun dropsTheMaker() {
        assertEquals("Backbone One", ControllerName.short("Backbone Labs, Inc. Backbone One"))
        assertEquals("Wireless Controller", ControllerName.short("Sony Interactive Entertainment Wireless Controller"))
        assertEquals("Kishi V2", ControllerName.short("Razer Kishi V2"))
        assertEquals("X-Box One S pad", ControllerName.short("Microsoft X-Box One S pad"))
    }

    @Test
    fun leavesOtherNamesAlone() {
        assertEquals("Xbox Wireless Controller", ControllerName.short("Xbox Wireless Controller"))
        assertEquals("Controller", ControllerName.short("Controller"))
        // A maker name alone stays as it is
        assertEquals("Razer", ControllerName.short("Razer"))
    }
}
