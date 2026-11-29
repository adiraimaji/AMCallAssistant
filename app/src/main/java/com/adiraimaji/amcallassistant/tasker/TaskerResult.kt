package com.adiraimaji.amcallassistant.tasker

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log

/**
 * The part of TaskerPlugin.java we need, kept here rather than vendoring the
 * whole helper. These strings and codes are Tasker's published protocol: an
 * action that asks for synchronous execution can finish later and hand local
 * variables back to the task that called it.
 *
 * See https://tasker.joaoapps.com/plugins.html#synch
 */
internal object TaskerResult {
    private const val CAPABILITIES = "net.dinglisch.android.tasker.extras.HOST_CAPABILITIES"
    private const val RETURN_VARIABLES = 2
    private const val SYNCHRONOUS = 32
    private const val RELEVANT = 16
    private const val VARIABLES = "net.dinglisch.android.tasker.extras.VARIABLES"
    private const val TIMEOUT = "net.dinglisch.android.tasker.extras.REQUESTED_TIMEOUT"
    private const val COMPLETION = "net.dinglisch.android.tasker.extras.COMPLETION_INTENT"
    const val RESULT_CODE = "net.dinglisch.android.tasker.extras.RESULT_CODE"

    const val OK = -1 // Activity.RESULT_OK
    const val PENDING = 3 // Activity.RESULT_FIRST_USER + 2
    private const val CALL_SERVICE_PACKAGE = "net.dinglisch.android.tasker.EXTRA_CALL_SERVICE_PACKAGE"
    private const val CALL_SERVICE = "net.dinglisch.android.tasker.EXTRA_CALL_SERVICE"
    private const val CALL_SERVICE_FOREGROUND = "net.dinglisch.android.tasker.EXTRA_CALL_SERVICE_FOREGROUND"
    private const val RELEVANT_SPEC = "net.dinglisch.android.tasker.RELEVANT_VARIABLES"

    private fun supports(extras: Bundle?, flag: Int): Boolean {
        val value = extras?.get(CAPABILITIES) as? Int ?: return false
        return value and flag != 0
    }

    fun hostReturnsVariables(intent: Intent): Boolean = supports(intent.extras, RETURN_VARIABLES)
    fun hostIsSynchronous(intent: Intent): Boolean = supports(intent.extras, SYNCHRONOUS)
    fun hostHasRelevant(intent: Intent): Boolean = supports(intent.extras, RELEVANT)

    /** Tasker adds this to the fire intent when it is waiting for us. Its
     *  presence, not a capability flag in the fire intent, is what decides
     *  whether variables can be returned: hosts omit the flags in practice. */
    fun hasCompletion(intent: Intent): Boolean = intent.hasExtra(COMPLETION)

    /** In the edit activity: ask Tasker to wait for the result and variables.
     *  Always asked, not only when a capability flag happens to be visible:
     *  a host that does not support it simply ignores the extra. */
    fun requestSync(result: Intent, timeoutMs: Int = 5_000) {
        result.putExtra(TIMEOUT, timeoutMs)
    }

    /** In the edit activity: show these variables in Tasker's picker. */
    fun relevant(result: Intent, specs: Array<String>) {
        result.putExtra(RELEVANT_SPEC, specs)
    }

    fun addVariables(resultExtras: Bundle, variables: Bundle) {
        resultExtras.putBundle(VARIABLES, variables)
    }

    /** Finish an action that told Tasker PENDING, with its variables. */
    fun finish(context: Context, fireIntent: Intent, code: Int, variables: Bundle?) {
        val spec = fireIntent.getStringExtra(COMPLETION) ?: run {
            Log.w("AMCallAssistant", "tasker: no completion intent; cannot return variables")
            return
        }
        val completion = runCatching { Intent.parseUri(spec, Intent.URI_INTENT_SCHEME) }.getOrNull() ?: run {
            Log.w("AMCallAssistant", "tasker: bad completion intent; cannot return variables")
            return
        }
        Log.i("AMCallAssistant", "tasker: finishing with ${variables?.size() ?: 0} variables")
        completion.putExtra(RESULT_CODE, code)
        if (variables != null) completion.putExtra(VARIABLES, variables)
        val pkg = completion.getStringExtra(CALL_SERVICE_PACKAGE)
        val service = completion.getStringExtra(CALL_SERVICE)
        val extras = completion.extras
        val foreground = if (extras?.containsKey(CALL_SERVICE_FOREGROUND) == true) {
            extras.getBoolean(CALL_SERVICE_FOREGROUND)
        } else null
        if (pkg != null && service != null && foreground != null) {
            completion.setClassName(pkg, service)
            runCatching {
                if (foreground && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(completion)
                } else {
                    context.startService(completion)
                }
            }.onFailure { Log.w("AMCallAssistant", "tasker: completion service failed", it) }
        } else {
            context.sendBroadcast(completion)
        }
    }
}
