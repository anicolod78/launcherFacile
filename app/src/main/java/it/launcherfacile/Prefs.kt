package it.launcherfacile

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Tutte le impostazioni del launcher, in un unico posto. */
class Prefs(context: Context) {

    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("launcher_facile", Context.MODE_PRIVATE)

    var tiles: MutableList<Tile>
        get() = Tile.listFromJson(sp.getString(KEY_TILES, null))
        set(value) = sp.edit().putString(KEY_TILES, Tile.listToJson(value)).apply()

    /** true finche' non e' mai stata creata la configurazione iniziale. */
    var firstRun: Boolean
        get() = sp.getBoolean(KEY_FIRST_RUN, true)
        set(value) = sp.edit().putBoolean(KEY_FIRST_RUN, value).apply()

    var pin: String
        get() = sp.getString(KEY_PIN, DEFAULT_PIN) ?: DEFAULT_PIN
        set(value) = sp.edit().putString(KEY_PIN, value).apply()

    /** Riquadri per riga: 1, 2 o 3. */
    var columns: Int
        get() = sp.getInt(KEY_COLUMNS, 3).coerceIn(1, 3)
        set(value) = sp.edit().putInt(KEY_COLUMNS, value.coerceIn(1, 3)).apply()

    /** 0 = normale, 1 = grande, 2 = molto grande. */
    var textSize: Int
        get() = sp.getInt(KEY_TEXT_SIZE, 1).coerceIn(0, 2)
        set(value) = sp.edit().putInt(KEY_TEXT_SIZE, value.coerceIn(0, 2)).apply()

    val textScale: Float
        get() = when (textSize) {
            0 -> 1.0f
            1 -> 1.2f
            else -> 1.45f
        }

    var showClock: Boolean
        get() = sp.getBoolean(KEY_SHOW_CLOCK, true)
        set(value) = sp.edit().putBoolean(KEY_SHOW_CLOCK, value).apply()

    var showBattery: Boolean
        get() = sp.getBoolean(KEY_SHOW_BATTERY, true)
        set(value) = sp.edit().putBoolean(KEY_SHOW_BATTERY, value).apply()

    /** Icone bianche in stile Windows Phone, invece delle icone originali. */
    var whiteIcons: Boolean
        get() = sp.getBoolean(KEY_WHITE_ICONS, true)
        set(value) = sp.edit().putBoolean(KEY_WHITE_ICONS, value).apply()

    /** Pallini con il numero di notifiche sui riquadri delle app. */
    var showBadges: Boolean
        get() = sp.getBoolean(KEY_SHOW_BADGES, true)
        set(value) = sp.edit().putBoolean(KEY_SHOW_BADGES, value).apply()

    // ----- Meteo -----

    /** Nome della citta' scelta, oppure null se non ne e' stata scelta nessuna. */
    var cityName: String?
        get() = sp.getString(KEY_CITY_NAME, null)
        set(value) = sp.edit().putString(KEY_CITY_NAME, value).apply()

    var cityLatitude: Double
        get() = sp.getFloat(KEY_CITY_LAT, 0f).toDouble()
        set(value) = sp.edit().putFloat(KEY_CITY_LAT, value.toFloat()).apply()

    var cityLongitude: Double
        get() = sp.getFloat(KEY_CITY_LON, 0f).toDouble()
        set(value) = sp.edit().putFloat(KEY_CITY_LON, value.toFloat()).apply()

    val hasCity: Boolean get() = !cityName.isNullOrBlank()

    /** Ultima temperatura letta, oppure null se non c'e' ancora un dato. */
    var weatherTemperature: Int?
        get() = sp.getInt(KEY_W_TEMP, NO_VALUE).let { if (it == NO_VALUE) null else it }
        set(value) = sp.edit().putInt(KEY_W_TEMP, value ?: NO_VALUE).apply()

    var weatherCode: Int
        get() = sp.getInt(KEY_W_CODE, -1)
        set(value) = sp.edit().putInt(KEY_W_CODE, value).apply()

    var weatherDay: Boolean
        get() = sp.getBoolean(KEY_W_DAY, true)
        set(value) = sp.edit().putBoolean(KEY_W_DAY, value).apply()

    /**
     * Previsioni dei prossimi giorni, tenute da parte cosi' il riquadro le
     * ridisegna subito anche prima che arrivi la risposta dalla rete.
     */
    var weatherDays: List<Weather.Day>
        get() {
            val raw = sp.getString(KEY_W_DAYS, null) ?: return emptyList()
            val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
            val days = mutableListOf<Weather.Day>()
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                days.add(
                    Weather.Day(
                        label = o.optString("g"),
                        code = o.optInt("c", -1),
                        min = o.optInt("n", 0),
                        max = o.optInt("x", 0)
                    )
                )
            }
            return days
        }
        set(value) {
            val array = JSONArray()
            value.forEach { day ->
                array.put(
                    JSONObject()
                        .put("g", day.label)
                        .put("c", day.code)
                        .put("n", day.min)
                        .put("x", day.max)
                )
            }
            sp.edit().putString(KEY_W_DAYS, array.toString()).apply()
        }

    /**
     * App da aprire toccando il riquadro meteo, come "pacchetto/classe".
     * Null significa: nessuna app, il tocco aggiorna soltanto il dato.
     */
    var weatherApp: String?
        get() = sp.getString(KEY_W_APP, null)?.ifBlank { null }
        set(value) = sp.edit().putString(KEY_W_APP, value ?: "").apply()

    /** Quando e' arrivato l'ultimo dato, per non interrogare il servizio a ogni tocco. */
    var weatherUpdatedAt: Long
        get() = sp.getLong(KEY_W_AT, 0L)
        set(value) = sp.edit().putLong(KEY_W_AT, value).apply()

    fun weatherIsFresh(maxAgeMillis: Long): Boolean =
        weatherTemperature != null && System.currentTimeMillis() - weatherUpdatedAt < maxAgeMillis

    fun forgetWeather() {
        sp.edit()
            .remove(KEY_W_TEMP)
            .remove(KEY_W_CODE)
            .remove(KEY_W_DAY)
            .remove(KEY_W_AT)
            .remove(KEY_W_DAYS)
            .apply()
    }

    companion object {
        private const val NO_VALUE = Int.MIN_VALUE
        const val DEFAULT_PIN = "1234"
        private const val KEY_TILES = "tiles"
        private const val KEY_FIRST_RUN = "first_run"
        private const val KEY_PIN = "pin"
        private const val KEY_COLUMNS = "columns"
        private const val KEY_TEXT_SIZE = "text_size"
        private const val KEY_SHOW_CLOCK = "show_clock"
        private const val KEY_SHOW_BATTERY = "show_battery"
        private const val KEY_WHITE_ICONS = "white_icons"
        private const val KEY_SHOW_BADGES = "show_badges"
        private const val KEY_CITY_NAME = "city_name"
        private const val KEY_CITY_LAT = "city_lat"
        private const val KEY_CITY_LON = "city_lon"
        private const val KEY_W_TEMP = "weather_temp"
        private const val KEY_W_CODE = "weather_code"
        private const val KEY_W_DAY = "weather_day"
        private const val KEY_W_AT = "weather_at"
        private const val KEY_W_DAYS = "weather_days"
        private const val KEY_W_APP = "weather_app"

        /** Tavolozza dei riquadri. L'indice colore di un Tile punta qui. */
        val PALETTE = intArrayOf(
            R.color.tile_0, R.color.tile_1, R.color.tile_2, R.color.tile_3, R.color.tile_4,
            R.color.tile_5, R.color.tile_6, R.color.tile_7, R.color.tile_8, R.color.tile_9
        )
    }
}
