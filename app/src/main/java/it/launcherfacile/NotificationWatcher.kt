package it.launcherfacile

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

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

    override fun onListenerConnected() {
        super.onListenerConnected()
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
        for (notification in active) {
            if (!isRelevant(notification)) continue
            counts[notification.packageName] = (counts[notification.packageName] ?: 0) + 1
        }

        Badges.update(this, counts)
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

    private fun announce() {
        sendBroadcast(Intent(Badges.ACTION_CHANGED).setPackage(packageName))
    }
}
