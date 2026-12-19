package it.launcherfacile

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.LruCache
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.TextViewCompat

/**
 * Disegna i riquadri dentro la [TileGrid]. Niente trascinamento, niente menu a
 * pressione prolungata: un riquadro si puo' solo toccare.
 *
 * Le viste si ricreano solo quando cambia la lista dei riquadri o la loro
 * misura; un aggiornamento del meteo o dei pallini riscrive il contenuto di
 * quelle che ci sono gia'.
 */
class TileViews(
    private val context: Context,
    private val prefs: Prefs,
    private val onTap: (Tile) -> Unit
) {

    private val inflater = LayoutInflater.from(context)
    private val photos = LruCache<String, Bitmap>(12)

    /** Com'era fatta la griglia l'ultima volta, per capire se va rifatta. */
    private var ultimeFirme: List<String> = emptyList()
    private var ultimeColonne = 0

    fun render(grid: TileGrid, tiles: List<Tile>) {
        val firme = tiles.map { firmaDi(it) }
        val stessaGriglia = firme == ultimeFirme &&
            grid.columns == ultimeColonne &&
            grid.childCount == tiles.size

        if (!stessaGriglia) {
            grid.removeAllViews()
            tiles.forEach { tile ->
                val larga = tile.width.coerceIn(1, grid.columns)
                val view = inflater.inflate(layoutDi(tile, larga), grid, false)
                view.layoutParams = TileGrid.LayoutParams(larga, tile.height)
                view.tag = Holder(view)
                grid.addView(view)
            }
            ultimeFirme = firme
            ultimeColonne = grid.columns
        }

        tiles.forEachIndexed { index, tile ->
            val view = grid.getChildAt(index) ?: return@forEachIndexed
            val holder = view.tag as? Holder ?: Holder(view).also { view.tag = it }
            bind(holder, tile, grid)
        }
    }

    /**
     * Due riquadri con la stessa firma si disegnano con la stessa vista: se la
     * firma non cambia basta riscrivere il contenuto.
     */
    private fun firmaDi(tile: Tile): String =
        "${tile.kind}|${tile.key}|${tile.width}x${tile.height}"

    private fun layoutDi(tile: Tile, larghezzaReale: Int): Int = when {
        tile.kind == Tile.KIND_CONTACT -> R.layout.item_tile_contact
        // Il meteo ha bisogno di sviluppo in orizzontale: icona, temperatura e
        // previsioni una accanto all'altra. Su una casella sola non ci stanno.
        tile.kind == Tile.KIND_WEATHER && larghezzaReale >= 2 -> R.layout.item_tile_weather
        larghezzaReale > tile.height -> R.layout.item_tile_wide
        else -> R.layout.item_tile
    }

    private fun bind(holder: Holder, tile: Tile, grid: TileGrid) {
        val scale = prefs.textScale
        val larghezza = tile.width.coerceIn(1, grid.columns)
        val larga = larghezza > tile.height

        val lato = grid.cellSize()
        val gap = grid.gap
        val tileW = larghezza * lato + (larghezza - 1) * gap
        val tileH = tile.height * lato + (tile.height - 1) * gap

        // Un riquadro grande merita scritte e icone piu' grandi: altrimenti
        // diventa solo una macchia di colore con un francobollo in mezzo.
        val ingrandimento = 1f + 0.5f * (minOf(larghezza, tile.height) - 1)

        paintBackground(holder.itemView, tile.color)

        when (tile.kind) {
            Tile.KIND_WEATHER -> bindWeather(holder, tile, scale, larga, larghezza, ingrandimento)
            Tile.KIND_CONTACT -> bindContact(holder, tile, scale, larga, ingrandimento)
            else -> bindNormal(holder, tile, scale, larga, ingrandimento)
        }

        holder.icon?.let { icon ->
            val iconSide = if (larga) {
                (tileH * 0.52f).toInt()
            } else {
                (minOf(tileW, tileH) * 0.40f).toInt()
            }
            icon.layoutParams = icon.layoutParams.apply {
                width = iconSide
                height = iconSide
            }
        }

        bindBadge(holder, tile)

        holder.itemView.setOnClickListener { onTap(tile) }
        // Pressione prolungata disattivata: evita menu e trascinamenti.
        holder.itemView.isLongClickable = false
        holder.itemView.setOnLongClickListener { true }
    }

    /**
     * Scrive il nome alla dimensione scelta, ma lo lascia rimpicciolire fino al
     * minimo se non ci sta: su schermi stretti "Fotocamera" o "Impostazioni"
     * venivano tagliati a meta', e un nome troncato non aiuta nessuno.
     */
    private fun fitLabel(label: TextView, sizeSp: Float) {
        val max = sizeSp.coerceAtLeast(10f)
        val min = (max * 0.68f).coerceAtLeast(9f).coerceAtMost(max)

        // L'autodimensionamento non va d'accordo con un'altezza "wrap_content":
        // Android misura la riga alla dimensione piu' piccola, e su un riquadro
        // grande le lettere con la coda finiscono tagliate. L'altezza quindi
        // gliela diamo noi, ricavata dalla dimensione massima del testo.
        val rigaPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            max * 1.3f,
            context.resources.displayMetrics
        ).toInt()
        label.layoutParams = label.layoutParams.apply {
            height = rigaPx + label.paddingTop + label.paddingBottom
        }

        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
            label,
            min.toInt().coerceAtLeast(1),
            max.toInt().coerceAtLeast(2),
            1,
            TypedValue.COMPLEX_UNIT_SP
        )
    }

    private fun bindNormal(
        holder: Holder,
        tile: Tile,
        scale: Float,
        larga: Boolean,
        ingrandimento: Float
    ) {
        holder.label.text = tile.label
        val baseLabel = if (larga) 28f else 15f * ingrandimento
        fitLabel(holder.label, baseLabel * scale)

        holder.condition?.visibility = View.GONE
        holder.sublabel?.let { sub ->
            val extra = if (tile.kind == Tile.KIND_CALL) tile.key else null
            if (extra.isNullOrBlank()) {
                sub.visibility = View.GONE
            } else {
                sub.visibility = View.VISIBLE
                sub.text = extra
                sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f * scale)
            }
        }

        holder.itemView.contentDescription = tile.label
        holder.icon?.let { bindIcon(it, tile) }
    }

    /** Riquadro di una persona: la foto riempie il quadrato, il nome sta sotto. */
    private fun bindContact(
        holder: Holder,
        tile: Tile,
        scale: Float,
        larga: Boolean,
        ingrandimento: Float
    ) {
        holder.label.text = tile.label
        fitLabel(holder.label, (if (larga) 24f else 17f * ingrandimento) * scale)
        holder.itemView.contentDescription =
            context.getString(R.string.contact_tile_description, tile.label)

        val photo = loadPhoto(tile.photo)
        if (photo != null) {
            holder.photo?.setImageBitmap(photo)
            holder.photo?.visibility = View.VISIBLE
            holder.initials?.visibility = View.GONE
            holder.scrim?.visibility = View.VISIBLE
        } else {
            holder.photo?.setImageDrawable(null)
            holder.photo?.visibility = View.GONE
            holder.scrim?.visibility = View.GONE
            holder.initials?.let { view ->
                view.visibility = View.VISIBLE
                view.text = ContactsRepo.initialsOf(tile.label)
                view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 46f * ingrandimento * scale)
            }
        }
    }

    /** Il riquadro meteo mostra temperatura, condizione e citta'. */
    private fun bindWeather(
        holder: Holder,
        tile: Tile,
        scale: Float,
        larga: Boolean,
        larghezza: Int,
        ingrandimento: Float
    ) {
        val city = prefs.cityName
        val temperature = prefs.weatherTemperature
        val code = prefs.weatherCode

        val headline = when {
            city.isNullOrBlank() -> context.getString(R.string.weather_no_city)
            temperature == null -> context.getString(R.string.weather_loading)
            else -> context.getString(R.string.weather_degrees, temperature)
        }
        val description = when {
            city.isNullOrBlank() -> ""
            temperature == null -> ""
            else -> Weather.describe(code)
        }

        holder.label.text = headline
        holder.label.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            (if (larga) 38f else 22f * ingrandimento) * scale
        )

        holder.condition?.let { view ->
            if (description.isBlank()) {
                view.visibility = View.GONE
            } else {
                view.visibility = View.VISIBLE
                view.text = description
                view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f * scale)
            }
        }

        holder.sublabel?.let { view ->
            if (city.isNullOrBlank()) {
                view.visibility = View.GONE
            } else {
                view.visibility = View.VISIBLE
                view.text = city
                view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f * scale)
            }
        }

        holder.itemView.contentDescription = listOf(headline, description, city.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(", ")

        val iconRes = if (temperature == null) {
            R.drawable.ic_w_cloud
        } else {
            Weather.iconOf(code, prefs.weatherDay)
        }
        val drawable = ContextCompat.getDrawable(context, iconRes)
        holder.icon?.setImageDrawable(drawable?.let { Icons.paintWhite(it) })

        bindForecast(holder, scale, larghezza >= 2)
    }

    /**
     * Le previsioni dei prossimi giorni, in piccolo sul lato destro. Solo se il
     * riquadro e' largo almeno due caselle: su una sola non ci starebbero senza
     * diventare illeggibili, ed e' il contrario di quello che serve qui.
     */
    private fun bindForecast(holder: Holder, scale: Float, cheCiStia: Boolean) {
        val box = holder.forecast ?: return
        val days = if (cheCiStia) prefs.weatherDays else emptyList()

        if (days.isEmpty()) {
            box.visibility = View.GONE
            return
        }
        box.visibility = View.VISIBLE

        // Le righe si creano una volta sola e poi si riusano: il riquadro viene
        // ridisegnato a ogni aggiornamento del meteo.
        while (box.childCount < days.size) {
            inflater.inflate(R.layout.item_forecast_day, box, true)
        }
        for (i in 0 until box.childCount) {
            box.getChildAt(i).visibility = if (i < days.size) View.VISIBLE else View.GONE
        }

        days.forEachIndexed { index, day ->
            val row = box.getChildAt(index) ?: return@forEachIndexed
            val name = row.findViewById<TextView>(R.id.day)
            val icon = row.findViewById<ImageView>(R.id.icon)
            val temperature = row.findViewById<TextView>(R.id.temperature)

            name.text = day.label
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f * scale)

            temperature.text = context.getString(R.string.weather_min_max, day.max, day.min)
            temperature.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f * scale)

            // Di giorno, sempre: la previsione racconta la giornata, non la notte.
            val res = Weather.iconOf(day.code, true)
            icon.setImageDrawable(
                ContextCompat.getDrawable(context, res)?.let { Icons.paintWhite(it) }
            )
        }
    }

    /**
     * Il pallino con il numero di notifiche. Vale per i riquadri delle app:
     * chiamate perse sul telefono, messaggi non letti sull'app dei messaggi.
     */
    private fun bindBadge(holder: Holder, tile: Tile) {
        val badge = holder.badge ?: return
        val count = if (prefs.showBadges && tile.kind == Tile.KIND_APP) {
            val packageName = Apps.componentOf(tile.key)?.packageName
            if (packageName == null) 0 else Badges.countFor(context, packageName)
        } else {
            0
        }

        if (count <= 0) {
            badge.visibility = View.GONE
            return
        }
        badge.visibility = View.VISIBLE
        badge.text = if (count > 99) "99+" else count.toString()
        holder.itemView.contentDescription =
            context.getString(R.string.badge_description, tile.label, count)
    }

    private fun loadPhoto(fileName: String?): Bitmap? {
        if (fileName.isNullOrBlank()) return null
        photos.get(fileName)?.let { return it }
        val file = ContactsRepo.photoFile(context, fileName)
        if (!file.exists()) return null
        val bitmap = try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        } ?: return null
        photos.put(fileName, bitmap)
        return bitmap
    }

    private fun bindIcon(view: ImageView, tile: Tile) {
        view.clearColorFilter()

        // Simbolo bianco scelto a mano: ha sempre la precedenza.
        val glyphRes = Glyphs.resOf(tile.glyph)
        if (glyphRes != null) {
            val d = ContextCompat.getDrawable(context, glyphRes)
            view.setImageDrawable(d?.let { Icons.paintWhite(it) })
            return
        }

        if (tile.kind == Tile.KIND_CALL) {
            val d = ContextCompat.getDrawable(context, R.drawable.ic_phone)
            view.setImageDrawable(d?.let { Icons.paintWhite(it) })
            return
        }
        val original = Apps.iconOf(context, tile.key)
        if (original == null) {
            view.setImageDrawable(null)
            return
        }
        val white = if (prefs.whiteIcons) Icons.whiteGlyph(tile.key, original) else null
        if (white != null) view.setImageBitmap(white) else view.setImageDrawable(original)
    }

    /** Riquadro a tinta unita, con un leggero effetto al tocco. */
    private fun paintBackground(view: View, colorIndex: Int) {
        val colorRes = Prefs.PALETTE[colorIndex.coerceIn(0, Prefs.PALETTE.size - 1)]
        val color = ContextCompat.getColor(context, colorRes)
        val radius = 4f * context.resources.displayMetrics.density

        val shape = GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
        }
        val mask = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = radius
        }
        view.background = RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), shape, mask)
    }

    private class Holder(val itemView: View) {
        val icon: ImageView? = itemView.findViewById(R.id.icon)
        val photo: ImageView? = itemView.findViewById(R.id.photo)
        val initials: TextView? = itemView.findViewById(R.id.initials)
        val scrim: View? = itemView.findViewById(R.id.scrim)
        val label: TextView = itemView.findViewById(R.id.label)
        val condition: TextView? = itemView.findViewById(R.id.condition)
        val sublabel: TextView? = itemView.findViewById(R.id.sublabel)
        val badge: TextView? = itemView.findViewById(R.id.badge)
        val forecast: LinearLayout? = itemView.findViewById(R.id.forecast)
    }
}
