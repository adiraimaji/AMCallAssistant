package com.adiraimaji.amcallassistant.contacts

/**
 * Comparing phone numbers without knowing the country.
 *
 * There is no universal list of calling codes: +91, +1, +44 and every other
 * prefix is only a prefix, and the same national number can be stored with or
 * without it. The one thing that is stable is the end of the number, so two
 * numbers are treated as the same when one digit string is a suffix of the
 * other and the shorter one is long enough to be a real subscriber number.
 * A leading trunk 0 is ignored as well.
 */
object PhoneNumbers {
    private const val MIN_SUBSCRIBER_DIGITS = 8

    fun digits(value: String): String = value.filter { it.isDigit() }

    /** What goes into the database: every character but digits is removed,
     *  except a leading +, which the phone uses to mean an international
     *  number. Matching and search still work with or without it. */
    fun absolute(value: String): String {
        val clean = digits(value)
        return if (value.trimStart().startsWith("+")) "+$clean" else clean
    }

    private fun canonical(value: String): String = digits(value).trimStart('0')

    /** Exact, or one number is the other with a country/trunk prefix added. */
    fun matches(left: String, right: String): Boolean {
        val a = canonical(left)
        val b = canonical(right)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        val short = if (a.length <= b.length) a else b
        val long = if (a.length <= b.length) b else a
        if (short.length < MIN_SUBSCRIBER_DIGITS) return false
        return long.endsWith(short)
    }

    /** For a search box: a short query is a substring, a long one a number. */
    fun containsDigits(number: String, query: String): Boolean {
        val q = digits(query)
        if (q.isEmpty()) return false
        if (q.length < MIN_SUBSCRIBER_DIGITS) return digits(number).contains(q)
        return matches(number, q)
    }
}
