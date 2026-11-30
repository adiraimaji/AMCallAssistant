package com.adiraimaji.amcallassistant.adb

import org.junit.Assert.assertEquals
import org.junit.Test

/** The order in which the app looks for adbd on this phone. */
class AdbPortTest {

    @Test fun candidatesAreTriedInPriorityOrderWithoutDuplicates() {
        assertEquals(
            listOf(43210, 5555, 37000),
            AdbPort.candidates(discovered = 37000, configured = 5555, custom = 43210),
        )
    }

    @Test fun invalidAndMissingPortsAreIgnored() {
        assertEquals(
            listOf(5555),
            AdbPort.candidates(discovered = null, configured = 0, custom = -1),
        )
        assertEquals(
            listOf(8080, 5555),
            AdbPort.candidates(discovered = 8080, configured = 8080, custom = 0),
        )
    }

    @Test fun validRangeIsOneTo65535() {
        assertEquals(false, AdbPort.valid(0))
        assertEquals(true, AdbPort.valid(1))
        assertEquals(true, AdbPort.valid(65535))
        assertEquals(false, AdbPort.valid(65536))
    }
}
