package it.launcherfacile

import android.content.Context
import org.json.JSONObject

/**
 * Quante notifiche ha in questo momento ogni app: e' il numero che finisce nel
 * pallino sopra il riquadro. Il conteggio lo riempie [NotificationWatcher].
 *
 * Il dato vive in memoria, ma viene anche salvato: cosi' se il sistema chiude e
 * riapre il launcher, i pallini sono gia' giusti al primo disegno, senza
 * aspettare che il servizio si ricolleghi.
 */
object Badges {

    const val ACTION_CHANGED = "it.launcherfacile.BADGES_CHANGED"

    @Volatile
    private var counts: Map<String, Int> = emptyMap()

    private var loaded = false

    /** Notifiche attive dell'app indicata, 0 se non ce ne sono. */
    fun countFor(context: Context, packageName: String): Int {
        ensureLoaded(context)
        return counts[packageName] ?: 0
    }

    fun update(context: Context, fresh: Map<String, Int>) {
        counts = fresh
        loaded = true
        save(context, fresh)
    }

    fun clear(context: Context) = update(context, emptyMap())

    private fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        counts = read(context)
    }

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences("launcher_facile_badges", Context.MODE_PRIVATE)

    private fun save(context: Context, values: Map<String, Int>) {
        val json = JSONObject()
        values.forEach { (key, value) -> json.put(key, value) }
        prefs(context).edit().putString(KEY, json.toString()).apply()
    }

    private fun read(context: Context): Map<String, Int> {
        val raw = prefs(context).getString(KEY, null) ?: return emptyMap()
        return try {
            val json = JSONObject(raw)
            val out = HashMap<String, Int>()
            json.keys().forEach { key -> out[key] = json.optInt(key, 0) }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private const val KEY = "counts"
}
