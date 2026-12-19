package it.launcherfacile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Scelta delle persone della rubrica da mettere in schermata, al massimo
 * [Tile.MAX_CONTACTS]. Ogni persona scelta diventa un riquadro con la sua foto
 * che, toccato, la chiama.
 */
class ContactPickerActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var adapter: Adapter
    private lateinit var list: RecyclerView

    private var all: List<ContactEntry> = emptyList()

    /** Numeri scelti, nell'ordine in cui sono stati toccati. */
    private val selected = linkedSetOf<String>()
    private val byNumber = HashMap<String, ContactEntry>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_list)
        prefs = Prefs(this)

        val header = findViewById<View>(R.id.header)
        header.findViewById<TextView>(R.id.title).setText(R.string.contacts_title)
        header.findViewById<Button>(R.id.done).setOnClickListener { finish() }

        list = findViewById(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        adapter = Adapter()
        list.adapter = adapter

        prefs.tiles.filter { it.kind == Tile.KIND_CONTACT }.forEach { selected.add(it.key) }

        if (hasPermission()) {
            load()
        } else {
            requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), REQ_CONTACTS)
        }
    }

    private fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_CONTACTS) return
        if (hasPermission()) {
            load()
        } else {
            Toast.makeText(this, R.string.contacts_no_permission, Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun load() {
        all = ContactsRepo.all(this)
        all.forEach { byNumber[it.number] = it }

        if (all.isEmpty()) {
            Toast.makeText(this, R.string.contacts_empty, Toast.LENGTH_LONG).show()
        }
        adapter.submit(all)

        val search = findViewById<EditText>(R.id.search)
        search.visibility = View.VISIBLE
        search.setHint(R.string.contacts_search)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim()?.lowercase().orEmpty()
                adapter.submit(
                    if (q.isEmpty()) all else all.filter { it.name.lowercase().contains(q) }
                )
            }
        })
    }

    /**
     * Salva uscendo: i riquadri delle persone seguono le spunte, tutto il resto
     * della schermata resta com'e'.
     */
    override fun onPause() {
        super.onPause()
        if (!hasPermission()) return

        val existing = prefs.tiles

        // Le persone tolte dalla lista perdono anche la copia della foto.
        existing.filter { it.kind == Tile.KIND_CONTACT && !selected.contains(it.key) }
            .forEach { ContactsRepo.deletePhoto(this, it.photo) }

        val kept = existing.filter {
            it.kind != Tile.KIND_CONTACT || selected.contains(it.key)
        }.toMutableList()

        val alreadyThere = kept.filter { it.kind == Tile.KIND_CONTACT }.map { it.key }.toSet()
        var color = kept.size
        for (number in selected) {
            if (alreadyThere.contains(number)) continue
            val contact = byNumber[number] ?: continue
            kept.add(
                Tile(
                    kind = Tile.KIND_CONTACT,
                    key = contact.number,
                    label = contact.name,
                    color = color % Prefs.PALETTE.size,
                    width = 1,
                    height = 1,
                    photo = ContactsRepo.copyPhoto(this, contact)
                )
            )
            color++
        }
        prefs.tiles = kept
    }

    private fun toggle(contact: ContactEntry) {
        if (selected.contains(contact.number)) {
            selected.remove(contact.number)
            return
        }
        if (selected.size >= Tile.MAX_CONTACTS) {
            Toast.makeText(
                this,
                getString(R.string.contacts_max, Tile.MAX_CONTACTS),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        selected.add(contact.number)
    }

    private inner class Adapter : RecyclerView.Adapter<Holder>() {

        private val items = mutableListOf<ContactEntry>()

        fun submit(list: List<ContactEntry>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_contact, parent, false)
            )

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val contact = items[position]
            holder.title.text = contact.name
            holder.number.text = contact.number
            holder.check.isChecked = selected.contains(contact.number)

            holder.photo.setImageURI(null)
            holder.photo.setImageURI(ContactsRepo.photoUri(contact.id))
            val hasPhoto = holder.photo.drawable != null
            holder.initials.visibility = if (hasPhoto) View.GONE else View.VISIBLE
            if (!hasPhoto) {
                holder.initials.text = ContactsRepo.initialsOf(contact.name)
                holder.initials.setBackgroundColor(
                    ContextCompat.getColor(
                        this@ContactPickerActivity,
                        Prefs.PALETTE[position % Prefs.PALETTE.size]
                    )
                )
            }

            holder.itemView.setOnClickListener {
                toggle(contact)
                holder.check.isChecked = selected.contains(contact.number)
            }
        }
    }

    private class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val photo: ImageView = view.findViewById(R.id.photo)
        val initials: TextView = view.findViewById(R.id.initials)
        val title: TextView = view.findViewById(R.id.title)
        val number: TextView = view.findViewById(R.id.number)
        val check: CheckBox = view.findViewById(R.id.check)
    }

    companion object {
        private const val REQ_CONTACTS = 201
    }
}
