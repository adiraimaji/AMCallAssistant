package com.adiraimaji.amcallassistant.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/** The input shared by Settings and the setup cards. Kept plain so the
 *  validation can be tested without drawing a screen. */
internal object AdbPortInput {
    const val AUTO = 0

    /** Digits only, and never long enough to overflow an Int. */
    fun clean(text: String): String = text.filter(Char::isDigit).take(5)

    /** null means an unfinished or impossible value; 0 means Auto. */
    fun parse(text: String): Int? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return AUTO
        return trimmed.toIntOrNull()?.takeIf { it in 1..65535 }
    }
}

/** One dialog for both places the port can be set. [intro] is the longer
 *  Settings explanation; setup says only what the first-run user needs. */
@Composable
internal fun AdbPortDialog(
    initialPort: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
    confirmLabel: String = "Save",
    intro: String = "AM Call Assistant connects only to 127.0.0.1 on this phone. " +
        "Leave empty for Auto: an explicit port, then service.adb.tcp.port, " +
        "then Wireless debugging's own port, then 5555.",
) {
    var input by rememberSaveable(initialPort) {
        mutableStateOf(if (initialPort == AdbPortInput.AUTO) "" else initialPort.toString())
    }
    val parsed = AdbPortInput.parse(input)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ADB over Wi-Fi port") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(intro, style = MaterialTheme.typography.bodyMedium)
                CompactField(
                    value = input,
                    onValueChange = { input = AdbPortInput.clean(it) },
                    label = "Port, or empty for Auto",
                    keyboardType = KeyboardType.Number,
                    isError = parsed == null,
                    supportingError = parsed == null,
                    supporting = if (parsed == null) "Enter 1–65535, or leave empty" else null,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let(onSave) },
                enabled = parsed != null,
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
