package com.adiraimaji.amcallassistant.tasker

import android.content.Intent
import android.os.Bundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/** Tasker only sets variables that arrive in the completion broadcast. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@ConscryptMode(ConscryptMode.Mode.OFF)
class TaskerResultTest {

    private val app = RuntimeEnvironment.getApplication()

    @Test fun completionCarriesTheVariablesIntoTheTask() {
        val completion = Intent("amca.test.COMPLETION")
        val fire = Intent().putExtra(
            "net.dinglisch.android.tasker.extras.COMPLETION_INTENT",
            completion.toUri(Intent.URI_INTENT_SCHEME),
        )
        assertTrue(TaskerResult.hasCompletion(fire))

        val vars = Bundle().apply { putString("%amca_nickname", "Ally") }
        TaskerResult.finish(app, fire, TaskerResult.OK, vars)

        val sent = shadowOf(app).broadcastIntents.filter { it.action == "amca.test.COMPLETION" }
        assertEquals(1, sent.size)
        assertEquals(TaskerResult.OK, sent.single().getIntExtra("net.dinglisch.android.tasker.extras.RESULT_CODE", Int.MIN_VALUE))
        assertEquals(
            "Ally",
            sent.single().getBundleExtra("net.dinglisch.android.tasker.extras.VARIABLES")
                ?.getString("%amca_nickname"),
        )
    }
}
