package it.launcherfacile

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
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Elenco di tutte le app con una casella da spuntare: spuntata significa
 * "mostrala nella schermata principale".
 */
class AppPickerActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var adapter: Adapter
    private var all: List<AppEntry> = emptyList()

    /** Chiavi selezionate, nell'ordine in cui sono state scelte. */
    private val selected = linkedSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_list)
        prefs = Prefs(this)

        val header = findViewById<View>(R.id.header)
        header.findViewById<TextView>(R.id.title).setText(R.string.pick_apps_title)
        header.findViewById<Button>(R.id.done).setOnClickListener { finish() }

        all = Apps.installed(this)
        prefs.tiles.filter { it.kind == Tile.KIND_APP }.forEach { selected.add(it.key) }

        adapter = Adapter()
        val list = findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
        adapter.submit(all)

        val search = findViewById<EditText>(R.id.search)
        search.visibility = View.VISIBLE
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim()?.lowercase().orEmpty()
                adapter.submit(
                    if (q.isEmpty()) all else all.filter { it.label.lowercase().contains(q) }
                )
            }
        })
    }

    /**
     * Salva uscendo: i riquadri delle app seguono le spunte, quelli "chiama"
     * restano dove sono. L'ordine gia' scelto non viene stravolto.
     */
    override fun onPause() {
        super.onPause()
        val existing = prefs.tiles
        val kept = existing.filter {
            it.kind != Tile.KIND_APP || selected.contains(it.key)
        }.toMutableList()

        val alreadyThere = kept.filter { it.kind == Tile.KIND_APP }.map { it.key }.toSet()
        var color = kept.size
        for (key in selected) {
            if (alreadyThere.contains(key)) continue
            val label = all.firstOrNull { it.key == key }?.label ?: continue
            kept.add(
                Tile(
                    kind = Tile.KIND_APP,
                    key = key,
                    label = label,
                    color = color % Prefs.PALETTE.size,
                    wide = false
                )
            )
            color++
        }
        prefs.tiles = kept
    }

    private inner class Adapter : RecyclerView.Adapter<Holder>() {

        private val items = mutableListOf<AppEntry>()

        fun submit(list: List<AppEntry>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val app = items[position]
            holder.title.text = app.label
            holder.icon.setImageDrawable(Apps.iconOf(this@AppPickerActivity, app.key))
            holder.check.isChecked = selected.contains(app.key)
            holder.itemView.setOnClickListener {
                if (selected.contains(app.key)) selected.remove(app.key) else selected.add(app.key)
                holder.check.isChecked = selected.contains(app.key)
            }
        }
    }

    private class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.icon)
        val title: TextView = view.findViewById(R.id.title)
        val check: CheckBox = view.findViewById(R.id.check)
    }
}
