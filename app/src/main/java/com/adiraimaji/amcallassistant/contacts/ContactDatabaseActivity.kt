package com.adiraimaji.amcallassistant.contacts

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.adiraimaji.amcallassistant.R
import com.adiraimaji.amcallassistant.ui.theme.AmCallAssistantTheme

/**
 * AM Call Assistant's own copy of the phone's contacts, in a recycler view.
 * The top bar is the same Material 3 one the other activities use; the list
 * below it stays a RecyclerView. Tapping a row edits only the fields we add
 * here, never the phone's contacts provider.
 */
@OptIn(ExperimentalMaterial3Api::class)
class ContactDatabaseActivity : ComponentActivity() {

    private var adapter: ContactAdapter? = null
    private var filterView: EditText? = null
    private var statusView: TextView? = null
    private var all = listOf<ContactRecord>()

    private val askContacts = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (ContactDatabase.all(this).isEmpty()) ContactDatabase.syncFromPhone(this)
            reload(filterView?.text?.toString().orEmpty())
        } else {
            statusView?.text = "Allow contacts to copy them into the app's database."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AmCallAssistantTheme {
                Scaffold(
                    topBar = { TopAppBar(title = { Text("Contact database") }) },
                ) { pad ->
                    AndroidView(
                        modifier = Modifier.padding(pad).fillMaxSize(),
                        factory = { context -> buildViews(context) },
                    )
                }
            }
        }
    }

    /** The XML view tree hosts the RecyclerView; Compose only owns the bar. */
    private fun buildViews(context: Context): View {
        val root = LayoutInflater.from(context).inflate(R.layout.activity_contact_database, null)
        adapter = ContactAdapter { edit(it) }
        root.findViewById<RecyclerView>(R.id.contact_list).apply {
            layoutManager = LinearLayoutManager(context)
            this.adapter = this@ContactDatabaseActivity.adapter
        }
        filterView = root.findViewById(R.id.filter)
        statusView = root.findViewById(R.id.status)
        root.findViewById<View>(R.id.update_database).setOnClickListener { update() }
        filterView?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = reload(s?.toString().orEmpty())
        })

        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            askContacts.launch(Manifest.permission.READ_CONTACTS)
        } else {
            if (ContactDatabase.all(this).isEmpty()) ContactDatabase.syncFromPhone(this)
            reload("")
        }
        return root
    }

    private fun update() {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            askContacts.launch(Manifest.permission.READ_CONTACTS)
            return
        }
        val result = ContactDatabase.syncFromPhone(this)
        Toast.makeText(this, "Database updated: $result", Toast.LENGTH_SHORT).show()
        reload(filterView?.text?.toString().orEmpty())
    }

    private fun reload(filter: String) {
        all = ContactDatabase.all(this)
        val q = filter.trim()
        val shown = if (q.isEmpty()) all else all.filter {
            it.name.contains(q, true) || it.nickname.contains(q, true) ||
                it.numbers.any { number -> PhoneNumbers.containsDigits(number, q) }
        }
        adapter?.submit(shown)
        statusView?.text = "${shown.size} of ${all.size} contacts. " +
            "Your own values are kept when the database is updated."
    }

    /** Edit just our fields, through a dialog so the list stays a recycler
     *  view of the contacts. */
    private fun edit(record: ContactRecord) {
        val inputs = HashMap<String, EditText>()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val density = resources.displayMetrics.density
        for (field in ContactDatabase.USER_FIELDS) {
            val input = EditText(this).apply {
                hint = field.label
                setText(when (field.column) {
                    "nickname" -> record.nickname
                    "notes" -> record.notes
                    "email" -> record.email
                    "birthday" -> record.birthday
                    "relationship" -> record.relationship
                    else -> ""
                })
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
            inputs[field.column] = input
            box.addView(input, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = (8 * density).toInt() })
        }
        AlertDialog.Builder(this)
            .setTitle(record.name)
            .setMessage("${record.numbers.joinToString(", ")}\nThese fields are AM Call Assistant's copy only.")
            .setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton("Save") { _, _ ->
                ContactDatabase.save(this, record.copy(
                    nickname = inputs["nickname"]?.text?.toString().orEmpty(),
                    notes = inputs["notes"]?.text?.toString().orEmpty(),
                    email = inputs["email"]?.text?.toString().orEmpty(),
                    birthday = inputs["birthday"]?.text?.toString().orEmpty(),
                    relationship = inputs["relationship"]?.text?.toString().orEmpty(),
                ))
                reload(filterView?.text?.toString().orEmpty())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

/** Rows of the database, with their own values, in a RecyclerView. */
private class ContactAdapter(
    private val onEdit: (ContactRecord) -> Unit,
) : RecyclerView.Adapter<ContactAdapter.Row>() {

    private var items: List<ContactRecord> = emptyList()

    fun submit(list: List<ContactRecord>) {
        items = list
        notifyDataSetChanged()
    }

    class Row(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.contact_name)
        val number: TextView = view.findViewById(R.id.contact_number)
        val details: TextView = view.findViewById(R.id.contact_details)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Row =
        Row(LayoutInflater.from(parent.context).inflate(R.layout.item_contact_data, parent, false))

    override fun onBindViewHolder(holder: Row, position: Int) {
        val record = items[position]
        holder.name.text = record.name
        holder.number.text = record.numbers.joinToString("\n")
        val own = ContactDatabase.USER_FIELDS.mapNotNull { field ->
            val value = when (field.column) {
                "nickname" -> record.nickname
                "notes" -> record.notes
                "email" -> record.email
                "birthday" -> record.birthday
                "relationship" -> record.relationship
                else -> ""
            }
            if (value.isBlank()) null else "${field.label}: $value"
        }
        holder.details.text = if (own.isEmpty()) "No extra details yet" else own.joinToString(" · ")
        holder.itemView.setOnClickListener { onEdit(record) }
    }

    override fun getItemCount(): Int = items.size
}
