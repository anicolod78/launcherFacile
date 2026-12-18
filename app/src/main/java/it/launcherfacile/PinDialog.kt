package it.launcherfacile

import android.app.Activity
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableString
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import kotlin.random.Random

/**
 * Sbarramento davanti alle impostazioni.
 *
 * Non e' una password: lo scopo non e' tenere fuori l'anziano, ma evitare che
 * ci entri senza accorgersene e cambi qualcosa per sbaglio. Per questo il
 * numero da digitare e' scritto nel messaggio stesso e cambia ogni volta:
 * chiunque puo' entrare, ma deve leggere e copiare, cioe' volerlo.
 *
 * Un codice fisso avrebbe l'effetto opposto: o lo si dimentica, o lo si impara
 * a memoria e si torna a entrarci distrattamente.
 */
object PinDialog {

    fun ask(activity: Activity, onSuccess: () -> Unit) {
        val codice = generaCodice()

        val view = LayoutInflater.from(activity).inflate(R.layout.dialog_pin, null)
        val field = view.findViewById<EditText>(R.id.pin)

        AlertDialog.Builder(activity)
            .setTitle(R.string.pin_prompt)
            .setMessage(messaggio(activity, codice))
            .setView(view)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.ok) { _, _ ->
                if (field.text.toString().trim() == codice) {
                    onSuccess()
                } else {
                    Toast.makeText(activity, R.string.pin_wrong, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }


    /**
     * Il testo della finestra, con il numero scritto grande: deve saltare
     * all'occhio di chi non ci vede benissimo, non nascondersi nella frase.
     */
    private fun messaggio(activity: Activity, codice: String): CharSequence {
        val testo = activity.getString(R.string.pin_message, codice)
        val inizio = testo.lastIndexOf(codice)
        if (inizio < 0) return testo

        val fine = inizio + codice.length
        return SpannableString(testo).apply {
            setSpan(RelativeSizeSpan(2f), inizio, fine, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(
                StyleSpan(Typeface.BOLD),
                inizio,
                fine,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }
    /**
     * Un numero di quattro cifre, mai con lo zero davanti: deve essere copiato
     * cifra per cifra, e uno zero iniziale si perde facilmente.
     */
    private fun generaCodice(): String {
        val minimo = 1000
        val massimo = 10000
        return Random.nextInt(minimo, massimo).toString()
    }
}
