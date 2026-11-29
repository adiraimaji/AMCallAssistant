package com.adiraimaji.amcallassistant.tasker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.adiraimaji.amcallassistant.contacts.ContactDatabase
import com.adiraimaji.amcallassistant.ui.CompactField
import com.adiraimaji.amcallassistant.ui.theme.AmCallAssistantTheme

/** Edit screen for the "AM Call Assistant Query" plugin action. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
class QueryEditActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val existing = intent.getBundleExtra(PluginContract.EXTRA_BUNDLE)
            ?.let { PluginContract.Config.parse(it.getString(PluginContract.FIELD_CONFIG)) }
        val initial = existing?.takeIf { it.kind == PluginContract.KIND_QUERY }
            ?: PluginContract.Config(kind = PluginContract.KIND_QUERY)

        setContent {
            AmCallAssistantTheme {
                var number = rememberSaveable { mutableStateOf(initial.callNumber) }
                Scaffold(
                    topBar = { TopAppBar(title = { Text("AM Call Assistant Query") }) },
                ) { pad ->
                    Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
                        Text(
                            "Give a mobile number or a contact name. When this action runs, " +
                                "AM Call Assistant looks it up in its own contact database and " +
                                "sets the values as local Tasker variables for the next actions.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 12.dp))
                        CompactField(
                            value = number.value,
                            onValueChange = { number.value = it.take(80) },
                            label = "Mobile number or name",
                            placeholder = "%NUMBER or a contact name",
                        )
                        Text(
                            "Variables: " + ContactDatabase.VARIABLES.joinToString(", ") +
                                ". They are set for the task that follows this action.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                        Button(
                            onClick = {
                                EditResult.send(
                                    this@QueryEditActivity,
                                    initial.copy(callNumber = number.value),
                                )
                            },
                            modifier = Modifier.padding(top = 16.dp),
                        ) { Text("OK") }
                    }
                }
            }
        }
    }
}
