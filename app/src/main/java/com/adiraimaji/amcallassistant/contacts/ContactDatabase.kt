package com.adiraimaji.amcallassistant.contacts

import android.content.Context
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle

/**
 * One contact is one row. Every number on that contact is stored as digits
 * only, in [numbers], so "+91 (987) 654-3210" becomes "919876543210". The copy
 * is completely separate from the phone's contacts; only the five user fields
 * are editable here.
 */
data class ContactRecord(
    val key: String,
    val name: String,
    val numbers: List<String>,
    val nickname: String = "",
    val notes: String = "",
    val email: String = "",
    val birthday: String = "",
    val relationship: String = "",
) {
    /** The first number, for places that want one number only. */
    val number: String get() = numbers.firstOrNull().orEmpty()
}

data class SyncResult(val added: Int, val updated: Int, val removed: Int) {
    override fun toString(): String =
        "$added added, $updated updated, $removed removed"
}

/** One editable field, and the local Tasker variable its value becomes. */
data class ContactField(val variable: String, val label: String, val column: String)

object ContactDatabase {
    const val NAME = "amca_contacts.db"
    private const val VERSION = 2
    private const val TABLE = "contacts"
    private const val SEPARATOR = ","

    val USER_FIELDS = listOf(
        ContactField("%amca_nickname", "Nickname", "nickname"),
        ContactField("%amca_notes", "Notes", "notes"),
        ContactField("%amca_email", "Email", "email"),
        ContactField("%amca_birthday", "Birthday", "birthday"),
        ContactField("%amca_relationship", "Relationship", "relationship"),
    )

    val VARIABLES: List<String> = listOf(
        "%amca_name", "%amca_number", "%amca_numbers", "%amca_found",
    ) + USER_FIELDS.map { it.variable }

    /** Three-part strings Tasker shows in its variable picker. */
    val RELEVANT: Array<String> = arrayOf(
        "%amca_name\nContact name\nThe name from AM Call Assistant's contact database.",
        "%amca_number\nContact number\nThe first number for the matching contact, with a leading + when the phone had one.",
        "%amca_numbers\nContact numbers\nEvery number for the matching contact, comma-separated, with a leading + where the phone had one.",
        "%amca_found\nContact found\n1 when a contact matched, otherwise 0.",
    ) + USER_FIELDS.map { "${it.variable}\n${it.label}\nYour ${it.label.lowercase()} for the matching contact." }

    private var helper: SQLiteOpenHelper? = null

    private fun createTable(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE (" +
                "key TEXT PRIMARY KEY, name TEXT NOT NULL, numbers TEXT NOT NULL, " +
                "nickname TEXT NOT NULL DEFAULT '', notes TEXT NOT NULL DEFAULT '', " +
                "email TEXT NOT NULL DEFAULT '', birthday TEXT NOT NULL DEFAULT '', " +
                "relationship TEXT NOT NULL DEFAULT '')",
        )
    }

    private fun open(context: Context): SQLiteOpenHelper {
        val app = context.applicationContext
        return synchronized(this) {
            helper ?: object : SQLiteOpenHelper(app, NAME, null, VERSION) {
                override fun onCreate(db: SQLiteDatabase) = createTable(db)

                override fun onUpgrade(db: SQLiteDatabase, old: Int, newer: Int) {
                    if (old < 2) {
                        // Version 1 had one row per number. Keep the user's own
                        // fields from one row per contact and gather all of its
                        // numbers; the phone itself is re-read by the next sync.
                        val previous = mutableMapOf<String, MutableList<String>>()
                        val own = mutableMapOf<String, List<String>>()
                        runCatching {
                            db.query(
                                "contacts",
                                arrayOf("key", "lookup_key", "name", "number") +
                                    USER_FIELDS.map { it.column }.toTypedArray(),
                                null, null, null, null, null,
                            ).use { rows ->
                                while (rows.moveToNext()) {
                                    val lookup = rows.getString(rows.getColumnIndexOrThrow("lookup_key"))
                                    val contactKey = lookup.ifBlank {
                                        rows.getString(rows.getColumnIndexOrThrow("key"))
                                    }
                                    val digits = PhoneNumbers.digits(
                                        rows.getString(rows.getColumnIndexOrThrow("number")),
                                    )
                                    previous.getOrPut(contactKey) { mutableListOf() }.add(digits)
                                    if (!own.containsKey(contactKey)) {
                                        own[contactKey] = USER_FIELDS.map {
                                            rows.getString(rows.getColumnIndexOrThrow(it.column)).orEmpty()
                                        }
                                    }
                                }
                            }
                        }
                        db.execSQL("DROP TABLE IF EXISTS $TABLE")
                        createTable(db)
                        for ((key, numbers) in previous) {
                            val values = ContentValues().apply {
                                put("key", key)
                                put("name", "")
                                put("numbers", numbers.distinct().joinToString(SEPARATOR))
                                USER_FIELDS.forEachIndexed { i, field ->
                                    put(field.column, own[key]?.get(i).orEmpty())
                                }
                            }
                            db.insert(TABLE, null, values)
                        }
                    }
                }
            }.also { helper = it }
        }
    }

    fun all(context: Context): List<ContactRecord> = open(context).readableDatabase.use { db ->
        db.query(TABLE, null, null, null, null, null, "name COLLATE NOCASE ASC").use { rows ->
            val out = mutableListOf<ContactRecord>()
            while (rows.moveToNext()) {
                out += ContactRecord(
                    key = rows.getString(rows.getColumnIndexOrThrow("key")),
                    name = rows.getString(rows.getColumnIndexOrThrow("name")),
                    numbers = rows.getString(rows.getColumnIndexOrThrow("numbers"))
                        .split(SEPARATOR).filter { it.isNotBlank() }.distinct(),
                    nickname = rows.getString(rows.getColumnIndexOrThrow("nickname")),
                    notes = rows.getString(rows.getColumnIndexOrThrow("notes")),
                    email = rows.getString(rows.getColumnIndexOrThrow("email")),
                    birthday = rows.getString(rows.getColumnIndexOrThrow("birthday")),
                    relationship = rows.getString(rows.getColumnIndexOrThrow("relationship")),
                )
            }
            out
        }
    }

    /** Save only the fields the user owns. Name and numbers come from the phone. */
    fun save(context: Context, record: ContactRecord) {
        open(context).writableDatabase.use { db ->
            db.update(TABLE, ContentValues().apply {
                USER_FIELDS.forEach { put(it.column, valueOf(it, record)) }
            }, "key = ?", arrayOf(record.key))
        }
    }

    private fun valueOf(field: ContactField, record: ContactRecord): String = when (field.column) {
        "nickname" -> record.nickname
        "notes" -> record.notes
        "email" -> record.email
        "birthday" -> record.birthday
        "relationship" -> record.relationship
        else -> ""
    }

    /** Reconcile the copy with the phone: contacts with several numbers are
     *  one row, their numbers are stored as digits only, user fields survive,
     *  and contacts gone from the phone are removed. Never writes to the phone. */
    fun sync(context: Context, phone: List<PhoneContact>): SyncResult {
        val rows = all(context).toMutableList()
        var added = 0
        var updated = 0
        val seen = HashSet<String>()

        val grouped = LinkedHashMap<String, List<PhoneContact>>()
        for (entry in phone) {
            val key = if (entry.lookupKey.isBlank()) {
                "number:${PhoneNumbers.digits(entry.number)}"
            } else {
                entry.lookupKey
            }
            grouped[key] = (grouped[key].orEmpty() + entry)
        }

        for ((key, entries) in grouped) {
            val name = entries.firstOrNull { it.name.isNotBlank() }?.name ?: "Unnamed contact"
            // One row per contact. Keep each number's leading + when the
            // phone had one, and drop the rest of the punctuation. If the same
            // number appears with and without +, keep the + form.
            val byDigits = LinkedHashMap<String, String>()
            for (entry in entries) {
                val absolute = PhoneNumbers.absolute(entry.number)
                val plain = PhoneNumbers.digits(absolute)
                if (plain.isBlank()) continue
                if (!byDigits.containsKey(plain) || absolute.startsWith("+")) {
                    byDigits[plain] = absolute
                }
            }
            val numbers = byDigits.values.toList()
            if (numbers.isEmpty()) continue

            val index = rows.indexOfFirst { it.key == key }
            if (index >= 0) {
                val old = rows[index]
                if (old.name != name || old.numbers != numbers) {
                    val changed = old.copy(name = name, numbers = numbers)
                    rows[index] = changed
                    open(context).writableDatabase.use { db ->
                        db.update(TABLE, ContentValues().apply {
                            put("name", name)
                            put("numbers", numbers.joinToString(SEPARATOR))
                        }, "key = ?", arrayOf(old.key))
                    }
                    updated++
                }
            } else {
                val fresh = ContactRecord(key, name, numbers)
                rows += fresh
                open(context).writableDatabase.use { db -> db.insert(TABLE, null, valuesOf(fresh)) }
                added++
            }
            seen += key
        }

        var removed = 0
        rows.filterNot { it.key in seen }.forEach { gone ->
            open(context).writableDatabase.use { db -> db.delete(TABLE, "key = ?", arrayOf(gone.key)) }
            removed++
        }
        return SyncResult(added, updated, removed)
    }

    fun syncFromPhone(context: Context): SyncResult = sync(context, readPhoneContacts(context))

    /** Tests start from an empty copy each time; the phone is never touched. */
    internal fun reset(context: Context) {
        synchronized(this) {
            helper?.close()
            helper = null
        }
        context.deleteDatabase(NAME)
    }

    private fun valuesOf(record: ContactRecord) = ContentValues().apply {
        put("key", record.key)
        put("name", record.name)
        put("numbers", record.numbers.joinToString(SEPARATOR))
        USER_FIELDS.forEach { put(it.column, valueOf(it, record)) }
    }

    /** Find one contact from any of its numbers, its name, or a name used in
     *  a sentence such as a greeting ("Hi Alina, ..."). */
    fun lookup(context: Context, query: String): ContactRecord? {
        val q = query.trim()
        if (q.isEmpty()) return null
        val rows = all(context)
        rows.firstOrNull { contact -> contact.numbers.any { PhoneNumbers.matches(it, q) } }
            ?.let { return it }
        rows.firstOrNull { it.name.equals(q, ignoreCase = true) }?.let { return it }
        rows.firstOrNull { it.name.contains(q, ignoreCase = true) }?.let { return it }
        return rows.firstOrNull { record ->
            record.name.split(Regex("\\s+")).any { word ->
                word.length >= 3 && Regex("(?i)\\b${Regex.escape(word)}\\b").containsMatchIn(q)
            }
        }
    }

    /** Values Tasker can set in the calling task that fired the action. */
    fun variables(record: ContactRecord?): Map<String, String> {
        if (record == null) return mapOf("%amca_found" to "0")
        return buildMap {
            put("%amca_found", "1")
            put("%amca_name", record.name)
            put("%amca_number", record.number)
            put("%amca_numbers", record.numbers.joinToString(SEPARATOR))
            USER_FIELDS.forEach { put(it.variable, valueOf(it, record)) }
        }
    }

    fun variablesBundle(record: ContactRecord?): Bundle = Bundle().apply {
        variables(record).forEach { (key, value) -> putString(key, value) }
    }
}
