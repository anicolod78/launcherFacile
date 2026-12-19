package it.launcherfacile

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * L'orologio della schermata principale: cosa succede toccandolo e cosa c'e'
 * scritto sotto.
 *
 * Toccandolo si aprono le sveglie, come fa qualunque orologio di Android.
 * Sotto compare la prossima sveglia impostata, se c'e', e l'avviso che c'e' un
 * timer in corso.
 */
object Clock {

    /**
     * Apre l'app dell'orologio sulle sveglie. E' l'intento standard di Android
     * (SHOW_ALARMS): lo gestisce l'orologio di sistema, qualunque sia.
     */
    fun openAlarms(context: Context): Boolean {
        val tentativi = listOf(
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            Intent(AlarmClock.ACTION_SET_ALARM)
        )
        for (intent in tentativi) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) != null) {
                val riuscito = runCatching { context.startActivity(intent) }.isSuccess
                if (riuscito) return true
            }
        }
        // Nessuno raccoglie l'intento: si prova ad aprire l'orologio e basta.
        val pacchetto = clockPackage(context) ?: return false
        val avvio = context.packageManager.getLaunchIntentForPackage(pacchetto) ?: return false
        avvio.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(avvio) }.isSuccess
    }

    /** Apre l'app dell'orologio sui timer, se sa farlo. */
    fun openTimers(context: Context): Boolean {
        val intent = Intent(AlarmClock.ACTION_SHOW_TIMERS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) == null) return false
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    /** Il pacchetto dell'app che gestisce le sveglie, se ce n'e' una. */
    fun clockPackage(context: Context): String? {
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
        val info = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        val pacchetto = info?.activityInfo?.packageName
        // "android" vuol dire che ha risposto la finestra di scelta, non un'app.
        return if (pacchetto == null || pacchetto == "android") null else pacchetto
    }

    /**
     * Quando suonera' la prossima sveglia, o null se non ce ne sono. Lo sa il
     * sistema, quindi vale per qualunque app di sveglie, e non serve alcun
     * permesso.
     */
    fun nextAlarm(context: Context): Long? {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
        val info = runCatching { manager.nextAlarmClock }.getOrNull() ?: return null
        val quando = info.triggerTime
        return if (quando > 0) quando else null
    }

    /**
     * La riga da scrivere sotto l'orologio: la prossima sveglia, l'avviso del
     * timer, o tutti e due. Null quando non c'e' niente da dire, cosi' la riga
     * sparisce invece di restare vuota.
     */
    fun summary(context: Context): String? {
        val pezzi = mutableListOf<String>()

        nextAlarm(context)?.let { quando ->
            pezzi.add(context.getString(R.string.clock_alarm_at, formatAlarm(context, quando)))
        }
        if (Badges.timerRunning(context)) {
            pezzi.add(context.getString(R.string.clock_timer_running))
        }

        return if (pezzi.isEmpty()) null else pezzi.joinToString("   ")
    }

    /**
     * L'ora della sveglia. Se non e' oggi si aggiunge il giorno, altrimenti
     * "7:00" da solo farebbe pensare a stamattina.
     */
    private fun formatAlarm(context: Context, quando: Long): String {
        val lingua = Locale.getDefault()
        val ora = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"

        val oggi = Calendar.getInstance()
        val sveglia = Calendar.getInstance().apply { timeInMillis = quando }
        val stessoGiorno = oggi.get(Calendar.YEAR) == sveglia.get(Calendar.YEAR) &&
            oggi.get(Calendar.DAY_OF_YEAR) == sveglia.get(Calendar.DAY_OF_YEAR)

        val formato = if (stessoGiorno) ora else "EEE $ora"
        return SimpleDateFormat(formato, lingua).format(Date(quando))
    }
}
