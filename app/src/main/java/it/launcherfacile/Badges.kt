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

    /** Vero quando l'app dell'orologio ha un timer che sta scorrendo. */
    @Volatile
    private var timer: Boolean = false

    private var loaded = false

    /** Notifiche attive dell'app indicata, 0 se non ce ne sono. */
    fun countFor(context: Context, packageName: String): Int {
        ensureLoaded(context)
        return counts[packageName] ?: 0
    }

    /** Vero se c'e' un timer in corso, per la riga sotto l'orologio. */
    fun timerRunning(context: Context): Boolean {
        ensureLoaded(context)
        return timer
    }

    fun update(context: Context, fresh: Map<String, Int>, timerAttivo: Boolean = false) {
        counts = fresh
        timer = timerAttivo
        loaded = true
        save(context, fresh, timerAttivo)
    }

    fun clear(context: Context) = update(context, emptyMap(), false)

    private fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        counts = read(context)
        timer = prefs(context).getBoolean(KEY_TIMER, false)
    }

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences("launcher_facile_badges", Context.MODE_PRIVATE)

    private fun save(context: Context, values: Map<String, Int>, timerAttivo: Boolean) {
        val json = JSONObject()
        values.forEach { (key, value) -> json.put(key, value) }
        prefs(context).edit()
            .putString(KEY, json.toString())
            .putBoolean(KEY_TIMER, timerAttivo)
            .apply()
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
    private const val KEY_TIMER = "timer"
}
