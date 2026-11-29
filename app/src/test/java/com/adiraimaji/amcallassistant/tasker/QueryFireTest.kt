package com.adiraimaji.amcallassistant.tasker

import android.content.Intent
import android.os.Bundle
import com.adiraimaji.amcallassistant.contacts.ContactDatabase
import com.adiraimaji.amcallassistant.contacts.PhoneContact
import com.adiraimaji.amcallassistant.contacts.PhoneNumbers
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/** The Query action's lookup and variable bundle, independent of the host. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@ConscryptMode(ConscryptMode.Mode.OFF)
class QueryFireTest {

    private val app = RuntimeEnvironment.getApplication()

    @Test fun queryDeliversTheContactsVariables() {
        ContactDatabase.reset(app)
        val number = "+491511234567"
        ContactDatabase.sync(app, listOf(PhoneContact("Alina Vogel", number, "lookup-alina", 1)))
        ContactDatabase.save(app, ContactDatabase.all(app).single().copy(nickname = "Ally"))

        val config = PluginContract.Config(kind = PluginContract.KIND_QUERY, callNumber = number)
        val variables = FireReceiver().queryVariables(app, config, Intent())

        assertEquals("Ally", variables.getString("%amca_nickname"))
        assertEquals("Alina Vogel", variables.getString("%amca_name"))
        assertEquals(PhoneNumbers.absolute(number), variables.getString("%amca_number"))
        assertEquals("1", variables.getString("%amca_found"))
    }

    @Test fun anUnknownNumberStillReportsNotFound() {
        ContactDatabase.reset(app)
        val config = PluginContract.Config(kind = PluginContract.KIND_QUERY, callNumber = "+490000000000")
        val variables: Bundle = FireReceiver().queryVariables(app, config, Intent())
        assertEquals("0", variables.getString("%amca_found"))
    }
}
