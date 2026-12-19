package it.launcherfacile

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings

/** Una applicazione lanciabile presente sul telefono. */
data class AppEntry(
    val packageName: String,
    val className: String,
    val label: String
) {
    val key: String get() = "$packageName/$className"
}

object Apps {

    /** Tutte le app con un'icona nel menu, in ordine alfabetico. */
    fun installed(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .mapNotNull {
                val info = it.activityInfo ?: return@mapNotNull null
                if (info.packageName == context.packageName) return@mapNotNull null
                AppEntry(
                    packageName = info.packageName,
                    className = info.name,
                    label = info.loadLabel(pm).toString()
                )
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
    }

    /** Da "pacchetto/classe" al componente, oppure null se la chiave e' rotta. */
    fun componentOf(key: String): ComponentName? {
        val parts = key.split("/")
        if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return null
        return ComponentName(parts[0], parts[1])
    }

    /** Vero se l'app c'e' ancora: serve a togliere i riquadri rimasti orfani. */
    fun isInstalled(context: Context, key: String): Boolean {
        val cn = componentOf(key) ?: return false
        val intent = Intent(Intent.ACTION_MAIN).setComponent(cn)
        return try {
            context.packageManager.resolveActivity(intent, 0) != null
        } catch (_: Exception) {
            false
        }
    }

    /** L'icona originale dell'app, a colori. */
    fun iconOf(context: Context, key: String): Drawable? {
        val cn = componentOf(key) ?: return null
        return try {
            context.packageManager.getActivityIcon(cn)
        } catch (_: Exception) {
            try {
                context.packageManager.getApplicationIcon(cn.packageName)
            } catch (_: Exception) {
                null
            }
        }
    }

    /** Apre l'app. Torna false se non si e' riusciti: il chiamante avvisa. */
    fun launch(context: Context, key: String): Boolean {
        val cn = componentOf(key) ?: return false
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(cn)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            // Alcune app cambiano la classe di avvio: si riprova dal pacchetto.
            val fallback = context.packageManager.getLaunchIntentForPackage(cn.packageName)
                ?: return false
            try {
                context.startActivity(fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private data class Candidate(
        val label: String,
        val intent: Intent,
        val color: Int,
        val glyph: String
    )

    /**
     * Configurazione iniziale: i riquadri piu' utili, se le app corrispondenti
     * esistono su questo telefono.
     */
    fun defaultTiles(context: Context): MutableList<Tile> {
        val candidates = listOf(
            Candidate("Telefono", Intent(Intent.ACTION_DIAL), 0, "phone"),
            Candidate("Messaggi", appIntent(Intent.CATEGORY_APP_MESSAGING), 5, "message"),
            Candidate("Contatti", appIntent(Intent.CATEGORY_APP_CONTACTS), 1, "contacts"),
            Candidate(
                "Fotocamera",
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                4,
                "camera"
            ),
            Candidate("Foto", appIntent(Intent.CATEGORY_APP_GALLERY), 3, "photo"),
            Candidate("Internet", appIntent(Intent.CATEGORY_APP_BROWSER), 1, "internet"),
            Candidate("Email", appIntent(Intent.CATEGORY_APP_EMAIL), 2, "email"),
            Candidate("Sveglia", Intent(AlarmClock.ACTION_SHOW_ALARMS), 9, "alarm"),
            Candidate("Calendario", appIntent(Intent.CATEGORY_APP_CALENDAR), 2, "calendar"),
            Candidate("Impostazioni", Intent(Settings.ACTION_SETTINGS), 6, "settings")
        )

        val pm = context.packageManager
        val tiles = mutableListOf<Tile>()
        val seen = mutableSetOf<String>()

        // Elenco delle activity che un launcher puo' aprire: serve a capire se
        // quella trovata e' gia' una schermata di avvio o una pagina interna.
        val launchable = try {
            pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                0
            ).map { "${it.activityInfo.packageName}/${it.activityInfo.name}" }.toSet()
        } catch (_: Exception) {
            emptySet<String>()
        }

        for (candidate in candidates) {
            val cn = resolve(pm, candidate.intent, launchable) ?: continue
            if (cn.packageName == context.packageName) continue

            val key = "${cn.packageName}/${cn.className}"
            if (!seen.add(key)) continue

            tiles.add(
                Tile(
                    kind = Tile.KIND_APP,
                    key = key,
                    label = candidate.label,
                    color = candidate.color,
                    width = 1,
                    height = 1,
                    glyph = candidate.glyph
                )
            )
        }

        // Il primo riquadro (di solito il telefono) parte largo: e' il piu' usato.
        tiles.firstOrNull()?.width = Tile.MAX_WIDTH
        return tiles
    }

    /**
     * Trova l'activity da aprire per un intento "di ruolo" (telefono, rubrica,
     * galleria...).
     *
     * Due casi che capitano sui telefoni veri, per esempio sugli Oppo:
     * - il sistema risponde con la finestra "apri con" perche' le app candidate
     *   sono piu' di una: allora si prende la prima vera;
     * - rubrica e telefono stanno nello stesso pacchetto, con due scorciatoie
     *   diverse: allora si tiene quella trovata, altrimenti i due riquadri
     *   diventerebbero lo stesso e uno dei due sparirebbe.
     */
    private fun resolve(
        pm: PackageManager,
        intent: Intent,
        launchable: Set<String>
    ): ComponentName? {
        val info = try {
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        } catch (_: Exception) {
            null
        }

        var pkg = info?.activityInfo?.packageName
        var name = info?.activityInfo?.name

        // "android" vuol dire che ha risposto la finestra di scelta del sistema.
        if (pkg == null || pkg == "android") {
            val first = try {
                pm.queryIntentActivities(intent, 0)
                    .firstOrNull { it.activityInfo.packageName != "android" }
            } catch (_: Exception) {
                null
            } ?: return null
            pkg = first.activityInfo.packageName
            name = first.activityInfo.name
        }

        val found = ComponentName(pkg, name ?: return null)
        if (launchable.contains("${found.packageName}/${found.className}")) return found

        // Non e' una schermata di avvio: si apre l'app dal suo ingresso normale.
        return pm.getLaunchIntentForPackage(found.packageName)?.component ?: found
    }

    private fun appIntent(category: String): Intent =
        Intent(Intent.ACTION_MAIN).addCategory(category)
}
