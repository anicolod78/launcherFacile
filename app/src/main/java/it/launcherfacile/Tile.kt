package it.launcherfacile

import org.json.JSONArray
import org.json.JSONObject

/**
 * Un riquadro della schermata principale.
 *
 * - [KIND_APP]     : apre un'applicazione installata. [key] = "package/classe".
 * - [KIND_CALL]    : chiama un numero scritto a mano. [key] = numero.
 * - [KIND_CONTACT] : chiama una persona presa dalla rubrica, con la sua foto.
 *                    [key] = numero, [photo] = file della foto copiata.
 * - [KIND_WEATHER] : mostra il meteo della citta' scelta. [key] = "meteo".
 *
 * [width] e [height] sono misurati in caselle della griglia: 1x1 e' il quadrato
 * piccolo, 3x1 una fascia che occupa tutta la riga, 2x2 un quadrato grande.
 * La larghezza viene ridotta se la griglia ha meno colonne di cosi'.
 *
 * [glyph] e' il simbolo bianco da usare al posto dell'icona dell'app
 * (vedi [Glyphs]); se e' nullo si usa l'icona originale dell'app.
 */
data class Tile(
    val kind: String,
    val key: String,
    var label: String,
    var color: Int,
    var width: Int = 1,
    var height: Int = 1,
    var glyph: String? = null,
    var photo: String? = null
) {
    /**
     * Fascia orizzontale: piu' larga che alta. Decide come viene disegnato il
     * contenuto — icona a sinistra e nome grande accanto, invece che icona al
     * centro e nome sotto.
     */
    val wide: Boolean get() = width > height

    fun toJson(): JSONObject = JSONObject().apply {
        put("kind", kind)
        put("key", key)
        put("label", label)
        put("color", color)
        put("w", width)
        put("h", height)
        put("glyph", glyph ?: JSONObject.NULL)
        put("photo", photo ?: JSONObject.NULL)
    }

    companion object {
        const val KIND_APP = "app"
        const val KIND_CALL = "call"
        const val KIND_CONTACT = "contact"
        const val KIND_WEATHER = "weather"

        /** Quanti riquadri di persone della rubrica si possono tenere. */
        const val MAX_CONTACTS = 5

        /** Oltre queste misure un riquadro non entrerebbe piu' nello schermo. */
        const val MAX_WIDTH = 3
        const val MAX_HEIGHT = 3

        fun fromJson(o: JSONObject): Tile {
            // Fino alla 1.2 c'era solo "wide": o quadrato piccolo, o fascia
            // intera. Le configurazioni gia' salvate vanno lette ancora.
            val vecchioLargo = o.optBoolean("wide", false)
            val larghezza = o.optInt("w", if (vecchioLargo) MAX_WIDTH else 1)
            val altezza = o.optInt("h", 1)

            return Tile(
                kind = o.optString("kind", KIND_APP),
                key = o.optString("key", ""),
                label = o.optString("label", ""),
                color = o.optInt("color", 0),
                width = larghezza.coerceIn(1, MAX_WIDTH),
                height = altezza.coerceIn(1, MAX_HEIGHT),
                glyph = if (o.isNull("glyph")) null else o.optString("glyph", "").ifBlank { null },
                photo = if (o.isNull("photo")) null else o.optString("photo", "").ifBlank { null }
            )
        }

        fun listToJson(tiles: List<Tile>): String {
            val a = JSONArray()
            tiles.forEach { a.put(it.toJson()) }
            return a.toString()
        }

        fun listFromJson(s: String?): MutableList<Tile> {
            val out = mutableListOf<Tile>()
            if (s.isNullOrBlank()) return out
            try {
                val a = JSONArray(s)
                for (i in 0 until a.length()) {
                    val t = fromJson(a.getJSONObject(i))
                    if (t.key.isNotBlank()) out.add(t)
                }
            } catch (_: Exception) {
                // Dati rovinati: si riparte da una lista vuota invece di crashare.
            }
            return out
        }
    }
}
