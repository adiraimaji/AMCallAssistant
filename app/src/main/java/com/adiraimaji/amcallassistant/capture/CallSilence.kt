package com.adiraimaji.amcallassistant.capture

import android.content.Context
import com.adiraimaji.amcallassistant.Prefs

/**
 * Whether the answering and calling machines silence the phone's voice-call
 * stream while they hold a call. The caller still hears the greeting: it is
 * played on a separate track aimed at the call's uplink. On by default, so a
 * message is captured without the caller speaking out loud in the room.
 */
object CallSilence {
    private const val KEY_SILENCE = "silence_machine_calls"

    fun enabled(context: Context): Boolean =
        Prefs.of(context).getBoolean(KEY_SILENCE, true)

    fun set(context: Context, on: Boolean) {
        Prefs.of(context).edit().putBoolean(KEY_SILENCE, on).commit()
    }
}
