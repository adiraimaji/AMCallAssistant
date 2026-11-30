package com.adiraimaji.amcallassistant.adb

import android.content.Context
import com.adiraimaji.amcallassistant.Prefs

/**
 * Where to look for adbd on this phone. An explicit port set in Settings is
 * tried first, then the port pinned in `service.adb.tcp.port` (Termux,
 * `adb tcpip`, a fork), then the mDNS-discovered Wireless debugging port, and
 * finally the classic 5555. All connections are to 127.0.0.1: the port must be
 * listening on the phone itself.
 */
object AdbPort {
    private const val KEY_CUSTOM_PORT = "adb_custom_port"
    const val NO_PORT = 0

    fun valid(port: Int): Boolean = port in 1..65535

    /** 0 ("Auto") when no explicit port has been set. */
    fun custom(context: Context): Int =
        Prefs.of(context).getInt(KEY_CUSTOM_PORT, NO_PORT).takeIf(::valid) ?: NO_PORT

    fun set(context: Context, port: Int) {
        Prefs.of(context).edit().putInt(KEY_CUSTOM_PORT, if (valid(port)) port else NO_PORT).commit()
    }

    /** Candidate ports in priority order, without duplicates. 5555 is always
     *  last: it costs one short connect attempt and catches a pinned port that
     *  the app could not read. */
    fun candidates(discovered: Int?, configured: Int?, custom: Int): List<Int> =
        listOf(custom, configured ?: NO_PORT, discovered ?: NO_PORT, AdbTransport.LEGACY_TCP_PORT)
            .filter(::valid)
            .distinct()
}
