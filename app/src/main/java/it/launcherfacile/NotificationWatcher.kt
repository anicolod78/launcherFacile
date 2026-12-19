package it.launcherfacile

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.Locale

/**
 * Ascolta le notifiche del telefono e conta quante ne ha ogni app, per i
 * pallini sui riquadri. Chiamate perse e messaggi non letti arrivano da qui:
 * sono notifiche del telefono e dell'app dei messaggi.
 *
 * Il servizio funziona solo dopo che l'accesso alle notifiche e' stato
 * concesso a mano nelle impostazioni di Android. Non legge il contenuto di
 * nulla: usa solo il nome dell'app e il numero di notifiche.
 */
class NotificationWatcher : NotificationListenerService() {

    /** Il pacchetto dell'orologio di sistema: si cerca una volta sola. */
    private var orologio: String? = null
    private var orologioCercato = false

    override fun onListenerConnected() {
        super.onListenerConnected()
        orologioCercato = false
        recount()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        Badges.clear(this)
        announce()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = recount()

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = recount()

    private fun recount() {
        val active = try {
            activeNotifications
        } catch (_: Exception) {
            // Capita subito dopo la disconnessione: meglio lasciare i vecchi conteggi.
            return
        } ?: return

        val counts = HashMap<String, Int>()
        var timerAttivo = false
        for (notification in active) {
            if (isTimer(notification)) {
                // Il timer si racconta da solo sotto l'orologio: un pallino
                // rosso fisso sul riquadro sarebbe solo rumore.
                timerAttivo = true
                continue
            }
            if (!isRelevant(notification)) continue
            counts[notification.packageName] = (counts[notification.packageName] ?: 0) + 1
        }

        Badges.update(this, counts, timerAttivo)
        announce()
    }

    /** Scarta cio' che non e' una vera novita' per chi guarda la schermata. */
    private fun isRelevant(sbn: StatusBarNotification): Boolean {
        val notification = sbn.notification ?: return false
        val flags = notification.flags
        // Musica in riproduzione, navigazione, sincronizzazioni: restano li' sempre.
        if (flags and Notification.FLAG_ONGOING_EVENT != 0) return false
        // Il riassunto di un gruppo conterebbe due volte le stesse notifiche.
        if (flags and Notification.FLAG_GROUP_SUMMARY != 0) return false
        if (!sbn.isClearable) return false
        return true
    }

    /**
     * Riconosce un timer o un cronometro in corso.
     *
     * Android non offre alcun modo per chiedere "ci sono timer attivi?": i
     * timer vivono dentro l'app dell'orologio e basta. L'unica traccia visibile
     * e' la notifica fissa che l'orologio lascia mentre il timer scorre, ed e'
     * quella che si cerca qui. Serve quindi l'accesso alle notifiche, lo stesso
     * che accende i pallini.
     *
     * Le notifiche delle sveglie vanno escluse: la prossima sveglia e' gia'
     * scritta accanto, con la sua ora.
     */
    private fun isTimer(sbn: StatusBarNotification): Boolean {
        val notification = sbn.notification ?: return false
        // Solo l'orologio di sistema: un timer da cucina di un'altra app non
        // deve far comparire una scritta che parla dell'orologio.
        if (sbn.packageName != clockPackage()) return false

        val categoria = notification.category
        if (categoria == Notification.CATEGORY_ALARM) return false
        if (categoria == Notification.CATEGORY_STOPWATCH) return true

        // L'orologio di Google non aiuta: la notifica del timer non e' marcata
        // "fissa", non dichiara categoria e non espone il cronometro, perche'
        // disegna una vista tutta sua. Resta il nome del canale, "Timers v2".
        val canale = notification.channelId.orEmpty().lowercase(Locale.ROOT)
        if (canale.contains("timer") && !canale.contains("alarm") &&
            !canale.contains("sveglia")
        ) {
            return true
        }

        return notification.extras?.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) == true
    }

    private fun clockPackage(): String? {
        if (!orologioCercato) {
            orologioCercato = true
            orologio = Clock.clockPackage(this)
        }
        return orologio
    }

    private fun announce() {
        sendBroadcast(Intent(Badges.ACTION_CHANGED).setPackage(packageName))
    }
}
