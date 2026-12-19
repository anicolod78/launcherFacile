package it.launcherfacile

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Ordine, colore, simbolo, larghezza e nome dei riquadri.
 * Si sposta con i pulsanti su e giu': niente trascinamento, che e' proprio
 * il gesto che crea confusione.
 */
class ReorderActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var adapter: Adapter
    private val tiles = mutableListOf<Tile>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_list)
        prefs = Prefs(this)

        val header = findViewById<View>(R.id.header)
        header.findViewById<TextView>(R.id.title).setText(R.string.reorder_title)
        header.findViewById<Button>(R.id.done).setOnClickListener { finish() }

        tiles.addAll(prefs.tiles)

        adapter = Adapter()
        val list = findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
    }

    override fun onPause() {
        super.onPause()
        prefs.tiles = tiles.toMutableList()
    }

    private fun move(from: Int, to: Int) {
        if (to < 0 || to >= tiles.size) return
        val item = tiles.removeAt(from)
        tiles.add(to, item)
        adapter.notifyItemMoved(from, to)
        adapter.notifyItemRangeChanged(0, tiles.size)
    }

    private fun rename(position: Int) {
        val tile = tiles[position]
        val field = EditText(this).apply {
            setText(tile.label)
            hint = getString(R.string.rename_hint)
            setSingleLine()
            val pad = (20 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.rename)
            .setView(field)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save) { _, _ ->
                val value = field.text.toString().trim()
                if (value.isNotEmpty()) {
                    tile.label = value
                    adapter.notifyItemChanged(position)
                }
            }
            .show()
    }

    /** Scelta del simbolo bianco, oppure dell'icona originale dell'app. */
    private fun chooseGlyph(position: Int) {
        val tile = tiles[position]
        val options = mutableListOf(getString(R.string.glyph_original))
        Glyphs.ALL.forEach { options.add(it.label) }
        val current = Glyphs.ALL.indexOfFirst { it.id == tile.glyph } + 1

        AlertDialog.Builder(this)
            .setTitle(R.string.choose_glyph)
            .setSingleChoiceItems(options.toTypedArray(), current) { dialog, which ->
                dialog.dismiss()
                tile.glyph = if (which == 0) null else Glyphs.ALL[which - 1].id
                adapter.notifyItemChanged(position)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /**
     * Scelta della misura del riquadro, in caselle della griglia.
     *
     * Le larghezze si fermano al numero di colonne impostato: offrire un 3x1
     * quando la schermata ha due colonne vorrebbe dire promettere qualcosa che
     * poi viene stretto d'ufficio.
     */
    private fun chooseSize(position: Int) {
        val tile = tiles[position]
        val colonne = prefs.columns.coerceIn(1, Tile.MAX_WIDTH)

        val misure = mutableListOf<Pair<Int, Int>>()
        for (altezza in 1..Tile.MAX_HEIGHT) {
            for (larghezza in 1..colonne) {
                misure.add(larghezza to altezza)
            }
        }

        val voci = misure.map { (larghezza, altezza) ->
            getString(
                R.string.tile_size_option,
                larghezza,
                altezza,
                nomeMisura(larghezza, altezza, colonne)
            )
        }
        val attuale = misure.indexOfFirst {
            it.first == tile.width.coerceAtMost(colonne) && it.second == tile.height
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.tile_size)
            .setSingleChoiceItems(voci.toTypedArray(), attuale) { dialog, which ->
                dialog.dismiss()
                val (larghezza, altezza) = misure[which]
                tile.width = larghezza
                tile.height = altezza
                adapter.notifyItemChanged(position)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** Il nome di una misura, perche' "2 x 1" da solo non dice granche'. */
    private fun nomeMisura(larghezza: Int, altezza: Int, colonne: Int): String = when {
        larghezza == 1 && altezza == 1 -> getString(R.string.tile_size_small)
        altezza == 1 && larghezza >= colonne -> getString(R.string.tile_size_row)
        altezza == 1 -> getString(R.string.tile_size_wide)
        larghezza == 1 -> getString(R.string.tile_size_tall)
        larghezza >= colonne && altezza >= Tile.MAX_HEIGHT ->
            getString(R.string.tile_size_screen)
        larghezza == altezza -> getString(R.string.tile_size_square)
        else -> getString(R.string.tile_size_big)
    }

    private inner class Adapter : RecyclerView.Adapter<Holder>() {

        override fun getItemCount(): Int = tiles.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_reorder, parent, false)
            )

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val tile = tiles[position]
            holder.title.text = tile.label

            // Anteprima: quadratino del colore con dentro il simbolo scelto.
            val colorRes = Prefs.PALETTE[tile.color.coerceIn(0, Prefs.PALETTE.size - 1)]
            holder.swatch.background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(this@ReorderActivity, colorRes))
                cornerRadius = 4f * resources.displayMetrics.density
            }
            val glyphRes = Glyphs.resOf(tile.glyph)
            if (glyphRes != null) {
                val d = ContextCompat.getDrawable(this@ReorderActivity, glyphRes)
                holder.swatch.setImageDrawable(d?.let { Icons.paintWhite(it) })
            } else if (tile.kind == Tile.KIND_CONTACT) {
                val file = tile.photo?.let { ContactsRepo.photoFile(this@ReorderActivity, it) }
                if (file != null && file.exists()) {
                    holder.swatch.setImageURI(android.net.Uri.fromFile(file))
                    holder.swatch.setPadding(0, 0, 0, 0)
                } else {
                    val d = ContextCompat.getDrawable(this@ReorderActivity, R.drawable.ic_g_contacts)
                    holder.swatch.setImageDrawable(d?.let { Icons.paintWhite(it) })
                }
            } else if (tile.kind == Tile.KIND_WEATHER) {
                val res = Weather.iconOf(prefs.weatherCode, prefs.weatherDay)
                val d = ContextCompat.getDrawable(this@ReorderActivity, res)
                holder.swatch.setImageDrawable(d?.let { Icons.paintWhite(it) })
            } else if (tile.kind == Tile.KIND_APP) {
                holder.swatch.setImageDrawable(Apps.iconOf(this@ReorderActivity, tile.key))
            } else {
                val d = ContextCompat.getDrawable(this@ReorderActivity, R.drawable.ic_phone)
                holder.swatch.setImageDrawable(d?.let { Icons.paintWhite(it) })
            }

            holder.size.text = getString(R.string.tile_size_value, tile.width, tile.height)

            holder.up.isEnabled = position > 0
            holder.down.isEnabled = position < tiles.size - 1

            holder.up.setOnClickListener {
                val index = holder.bindingAdapterPosition
                if (index > 0) move(index, index - 1)
            }
            holder.down.setOnClickListener {
                val index = holder.bindingAdapterPosition
                if (index != RecyclerView.NO_POSITION) move(index, index + 1)
            }
            holder.color.setOnClickListener {
                val index = holder.bindingAdapterPosition
                if (index == RecyclerView.NO_POSITION) return@setOnClickListener
                tile.color = (tile.color + 1) % Prefs.PALETTE.size
                notifyItemChanged(index)
            }
            holder.glyph.setOnClickListener {
                val index = holder.bindingAdapterPosition
                if (index != RecyclerView.NO_POSITION) chooseGlyph(index)
            }
            holder.size.setOnClickListener {
                val index = holder.bindingAdapterPosition
                if (index != RecyclerView.NO_POSITION) chooseSize(index)
            }
            holder.rename.setOnClickListener {
                val index = holder.bindingAdapterPosition
                if (index != RecyclerView.NO_POSITION) rename(index)
            }
            holder.remove.setOnClickListener {
                val index = holder.bindingAdapterPosition
                if (index == RecyclerView.NO_POSITION) return@setOnClickListener
                tiles.removeAt(index)
                notifyItemRemoved(index)
                notifyItemRangeChanged(index, tiles.size - index)
            }
        }
    }

    private class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val swatch: ImageView = view.findViewById(R.id.swatch)
        val title: TextView = view.findViewById(R.id.title)
        val up: Button = view.findViewById(R.id.up)
        val down: Button = view.findViewById(R.id.down)
        val color: Button = view.findViewById(R.id.color)
        val glyph: Button = view.findViewById(R.id.glyph)
        val size: Button = view.findViewById(R.id.size)
        val rename: Button = view.findViewById(R.id.rename)
        val remove: Button = view.findViewById(R.id.remove)
    }
}
