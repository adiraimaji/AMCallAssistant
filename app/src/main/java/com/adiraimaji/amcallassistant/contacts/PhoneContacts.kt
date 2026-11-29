package com.adiraimaji.amcallassistant.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract

/** One phone number from the phone's own contacts, with the stable lookup key
 *  that survives a rename of the contact. */
data class PhoneContact(
    val name: String,
    val number: String,
    val lookupKey: String,
    val contactId: Long,
) {
    /** Stable identity for one row: the contact and its number. A renamed
     *  contact keeps it; a new number on that contact gets a new row. */
    val key: String get() = "$lookupKey|$number"
}

/** Read the phone's contacts. This is the only place that touches the system
 *  provider: AM Call Assistant's own database is a separate copy. */
internal fun readPhoneContacts(context: Context): List<PhoneContact> {
    if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        return emptyList()
    }
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.NUMBER,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
        ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
    )
    return runCatching {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE NOCASE ASC",
        )?.use { rows ->
            val out = mutableListOf<PhoneContact>()
            val numberCol = rows.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val nameCol = rows.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val idCol = rows.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val lookupCol = rows.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
            while (rows.moveToNext()) {
                val number = if (numberCol >= 0) rows.getString(numberCol).orEmpty() else ""
                if (number.isBlank()) continue
                val name = if (nameCol >= 0) rows.getString(nameCol).orEmpty() else ""
                val id = if (idCol >= 0) rows.getString(idCol)?.toLongOrNull() ?: 0L else 0L
                val lookup = if (lookupCol >= 0) rows.getString(lookupCol).orEmpty() else ""
                out += PhoneContact(name.ifBlank { "Unnamed contact" }, number, lookup, id)
            }
            out
        } ?: emptyList()
    }.getOrDefault(emptyList())
}
