package com.adiraimaji.amcallassistant.contacts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/** The app's own contact copy: phone names come in, user fields stay put. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@ConscryptMode(ConscryptMode.Mode.OFF)
class ContactDatabaseTest {

    private val app = RuntimeEnvironment.getApplication()

    private val alina = PhoneContact("Alina Vogel", "+491511234567", "lookup-alina", 1)
    private val ben = PhoneContact("Ben Fuller", "+491620000001", "lookup-ben", 2)
    private val alinaStored = PhoneNumbers.absolute(alina.number)
    private val benStored = PhoneNumbers.absolute(ben.number)

    @Before fun fresh() {
        ContactDatabase.reset(app)
    }

    @Test fun oneContactKeepsAllItsNumbersAsDigitsOnly() {
        val first = alina.copy(number = "+(91) 98765 43210")
        val second = alina.copy(number = "+91-98765-43211")
        assertEquals(SyncResult(2, 0, 0), ContactDatabase.sync(app, listOf(first, second, ben)))

        val row = ContactDatabase.all(app).single { it.name == alina.name }
        assertEquals(listOf("+919876543210", "+919876543211"), row.numbers)
        assertFalse(row.numbers.any { number -> number.drop(1).any { !it.isDigit() } })
        assertEquals(row.numbers, ContactDatabase.lookup(app, "9876543211")?.numbers)
        assertEquals(
            "+919876543210,+919876543211",
            ContactDatabase.variables(row)["%amca_numbers"],
        )
        assertEquals(2, ContactDatabase.all(app).size)
    }

    @Test fun everyContactGetsOneRowAndOurFieldsSurviveAnUpdate() {
        assertEquals(SyncResult(2, 0, 0), ContactDatabase.sync(app, listOf(alina, ben)))
        val saved = ContactDatabase.all(app).first { it.number == alinaStored }
        ContactDatabase.save(app, saved.copy(nickname = "Ally", notes = "Call after 6"))

        val again = ContactDatabase.sync(app, listOf(alina.copy(name = "Alina V."), ben))
        assertEquals(SyncResult(0, 1, 0), again)
        val after = ContactDatabase.all(app).first { it.number == alinaStored }
        assertEquals("Alina V.", after.name)
        assertEquals("Ally", after.nickname)
        assertEquals("Call after 6", after.notes)
    }

    @Test fun aRemovedContactIsRemovedFromTheCopy() {
        ContactDatabase.sync(app, listOf(alina, ben))
        assertEquals(SyncResult(0, 0, 1), ContactDatabase.sync(app, listOf(alina)))
        assertEquals(1, ContactDatabase.all(app).size)
        assertNull(ContactDatabase.all(app).firstOrNull { it.number == benStored })
    }

    @Test fun aChangedNumberKeepsItsOwnFields() {
        ContactDatabase.sync(app, listOf(alina))
        val row = ContactDatabase.all(app).first()
        ContactDatabase.save(app, row.copy(nickname = "Ally"))

        val newNumber = alina.copy(number = "+491599999999")
        ContactDatabase.sync(app, listOf(newNumber))
        val after = ContactDatabase.all(app).single()
        assertEquals(PhoneNumbers.absolute(newNumber.number), after.number)
        assertEquals("Ally", after.nickname)
    }

    @Test fun lookupFindsANumberANameAndANameInASentence() {
        ContactDatabase.sync(app, listOf(alina, ben))
        assertEquals(alinaStored, ContactDatabase.lookup(app, "+49 151 1234567")?.number)
        assertEquals(alinaStored, ContactDatabase.lookup(app, "1511234567")?.number)
        assertEquals(benStored, ContactDatabase.lookup(app, "+491620000001")?.number)
        assertEquals(alinaStored, ContactDatabase.lookup(app, "alina vogel")?.number)
        assertEquals(benStored, ContactDatabase.lookup(app, "Hi Ben, call me back")?.number)
        assertNull(ContactDatabase.lookup(app, "nobody here"))
    }

    @Test fun taskerVariablesCarryTheUsersFields() {
        ContactDatabase.sync(app, listOf(alina))
        val row = ContactDatabase.all(app).first().copy(
            nickname = "Ally", notes = "Call after 6", email = "a@example.com",
            birthday = "12 June", relationship = "sister",
        )
        ContactDatabase.save(app, row)
        val values = ContactDatabase.variables(ContactDatabase.lookup(app, alina.number))
        assertEquals("1", values["%amca_found"])
        assertEquals("Alina Vogel", values["%amca_name"])
        assertEquals("Ally", values["%amca_nickname"])
        assertEquals("Call after 6", values["%amca_notes"])
        assertEquals("a@example.com", values["%amca_email"])
        assertEquals("12 June", values["%amca_birthday"])
        assertEquals("sister", values["%amca_relationship"])
        assertTrue(ContactDatabase.VARIABLES.containsAll(values.keys))
    }
}
