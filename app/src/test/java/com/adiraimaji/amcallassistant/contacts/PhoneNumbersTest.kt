package com.adiraimaji.amcallassistant.contacts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A number matches with or without any country or trunk prefix. */
class PhoneNumbersTest {

    @Test fun absoluteKeepsTheLeadingPlusOnly() {
        assertEquals("+919876543210", PhoneNumbers.absolute("+91 (987) 654-3210"))
        assertEquals("919876543210", PhoneNumbers.absolute("91 (987) 654-3210"))
        assertEquals("+447700900123", PhoneNumbers.absolute(" +44 7700 900123 "))
        // A stored + and a typed bare number are still the same contact.
        assertTrue(PhoneNumbers.matches("+919876543210", "9876543210"))
        assertTrue(PhoneNumbers.matches("919876543210", "+919876543210"))
    }

    @Test fun theSameNumberMatchesInBothDirections() {
        assertTrue(PhoneNumbers.matches("+919876543210", "9876543210"))
        assertTrue(PhoneNumbers.matches("9876543210", "+919876543210"))
        assertTrue(PhoneNumbers.matches("+1 415 555 0123", "4155550123"))
        assertTrue(PhoneNumbers.matches("+44 7700 900123", "07700900123"))
        assertTrue(PhoneNumbers.matches("+491511234567", "01511234567"))
    }

    @Test fun differentSubscribersDoNotMatch() {
        assertFalse(PhoneNumbers.matches("+919876543210", "9876543211"))
        assertFalse(PhoneNumbers.matches("+919876543210", "12345"))
        assertFalse(PhoneNumbers.matches("", "9876543210"))
    }

    @Test fun shortSearchTermsStillFilterBySubstring() {
        assertTrue(PhoneNumbers.containsDigits("+919876543210", "5432"))
        assertFalse(PhoneNumbers.containsDigits("+919876543210", "9999"))
        assertTrue(PhoneNumbers.containsDigits("+919876543210", "9876543210"))
        assertTrue(PhoneNumbers.containsDigits("9876543210", "+919876543210"))
    }
}
