package com.adiraimaji.amcallassistant.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The port field is shared by Settings and setup, so its rules are tested
 *  once here, without drawing either screen. */
class AdbPortInputTest {

    @Test fun emptyMeansAuto() {
        assertEquals(AdbPortInput.AUTO, AdbPortInput.parse(""))
        assertEquals(AdbPortInput.AUTO, AdbPortInput.parse("   "))
    }

    @Test fun onlyDigitsAndAtMostFive() {
        assertEquals("12345", AdbPortInput.clean("a1b2c3d4e5f6"))
        assertEquals("", AdbPortInput.clean("abc"))
    }

    @Test fun validPortsAreAccepted() {
        assertEquals(1, AdbPortInput.parse("1"))
        assertEquals(43210, AdbPortInput.parse("43210"))
        assertEquals(65535, AdbPortInput.parse("65535"))
    }

    @Test fun impossiblePortsAreRejected() {
        assertNull(AdbPortInput.parse("0"))
        assertNull(AdbPortInput.parse("65536"))
        assertNull(AdbPortInput.parse("-1"))
        assertNull(AdbPortInput.parse("12a"))
    }
}
