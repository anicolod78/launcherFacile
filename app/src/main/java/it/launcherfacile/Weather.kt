package it.launcherfacile

import android.net.Uri
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Meteo da Open-Meteo (open-meteo.com): servizio gratuito, senza chiave e
 * senza registrazione. Si spediscono solo le coordinate della citta' scelta
 * nelle impostazioni, niente altro.
 */
object Weather {

    /** Condizione attuale in una localita'. */
    data class Current(val temperature: Int, val code: Int, val day: Boolean)

    /** Una localita' trovata cercando per nome. */
    data class Place(
        val name: String,
        val detail: String,
        val latitude: Double,
        val longitude: Double
    )

    private const val FORECAST = "https://api.open-meteo.com/v1/forecast"
    private const val GEOCODING = "https://geocoding-api.open-meteo.com/v1/search"
    private const val AGENT = "LauncherFacile/1.0"

    private val workers = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    /** Scarica la condizione attuale. Il risultato torna sul thread principale. */
    fun load(latitude: Double, longitude: Double, onDone: (Current?) -> Unit) {
        workers.execute {
            val result = runCatching { fetchCurrent(latitude, longitude) }.getOrNull()
            main.post { onDone(result) }
        }
    }

    /** Cerca una localita' per nome. Il risultato torna sul thread principale. */
    fun search(query: String, onDone: (List<Place>) -> Unit) {
        workers.execute {
            val result = runCatching { fetchPlaces(query) }.getOrDefault(emptyList())
            main.post { onDone(result) }
        }
    }

    private fun fetchCurrent(latitude: Double, longitude: Double): Current? {
        val url = Uri.parse(FORECAST).buildUpon()
            .appendQueryParameter("latitude", format(latitude))
            .appendQueryParameter("longitude", format(longitude))
            .appendQueryParameter("current", "temperature_2m,weather_code,is_day")
            .appendQueryParameter("timezone", "auto")
            .build()
            .toString()

        val body = get(url) ?: return null
        val current = JSONObject(body).optJSONObject("current") ?: return null
        if (!current.has("temperature_2m")) return null

        return Current(
            temperature = Math.round(current.optDouble("temperature_2m", 0.0)).toInt(),
            code = current.optInt("weather_code", -1),
            day = current.optInt("is_day", 1) == 1
        )
    }

    private fun fetchPlaces(query: String): List<Place> {
        val url = Uri.parse(GEOCODING).buildUpon()
            .appendQueryParameter("name", query)
            .appendQueryParameter("count", "15")
            .appendQueryParameter("language", "it")
            .appendQueryParameter("format", "json")
            .build()
            .toString()

        val body = get(url) ?: return emptyList()
        val results = JSONObject(body).optJSONArray("results") ?: return emptyList()

        val places = mutableListOf<Place>()
        for (i in 0 until results.length()) {
            val o = results.optJSONObject(i) ?: continue
            val name = o.optString("name").ifBlank { continue }
            val region = o.optString("admin1")
            val country = o.optString("country")
            val detail = listOf(region, country).filter { it.isNotBlank() }.joinToString(", ")
            places.add(
                Place(
                    name = name,
                    detail = detail,
                    latitude = o.optDouble("latitude", Double.NaN),
                    longitude = o.optDouble("longitude", Double.NaN)
                )
            )
        }
        return places.filter { !it.latitude.isNaN() && !it.longitude.isNaN() }
    }

    private fun get(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            connection.inputStream.bufferedReader().use(BufferedReader::readText)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun format(value: Double): String = String.format(java.util.Locale.US, "%.4f", value)

    /**
     * Descrizione in italiano dei codici meteo WMO usati da Open-Meteo.
     */
    fun describe(code: Int): String = when (code) {
        0 -> "Sereno"
        1 -> "Quasi sereno"
        2 -> "Poco nuvoloso"
        3 -> "Nuvoloso"
        45, 48 -> "Nebbia"
        51, 53, 55 -> "Pioviggine"
        56, 57 -> "Pioviggine gelata"
        61, 63 -> "Pioggia"
        65 -> "Pioggia forte"
        66, 67 -> "Pioggia gelata"
        71, 73 -> "Neve"
        75 -> "Neve abbondante"
        77 -> "Nevischio"
        80, 81 -> "Rovesci"
        82 -> "Rovesci forti"
        85, 86 -> "Rovesci di neve"
        95 -> "Temporale"
        96, 99 -> "Temporale con grandine"
        else -> "Meteo"
    }

    /** Il disegno bianco che accompagna la condizione. */
    fun iconOf(code: Int, day: Boolean): Int = when (code) {
        0, 1 -> if (day) R.drawable.ic_w_sun else R.drawable.ic_w_moon
        2 -> R.drawable.ic_w_suncloud
        3 -> R.drawable.ic_w_cloud
        45, 48 -> R.drawable.ic_w_fog
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> R.drawable.ic_w_rain
        71, 73, 75, 77, 85, 86 -> R.drawable.ic_w_snow
        95, 96, 99 -> R.drawable.ic_w_storm
        else -> R.drawable.ic_w_cloud
    }
}
