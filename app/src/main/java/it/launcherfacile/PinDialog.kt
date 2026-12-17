package it.launcherfacile

import android.app.Activity
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog

/** Chiede il codice prima di lasciar entrare nelle impostazioni. */
object PinDialog {

    fun ask(activity: Activity, prefs: Prefs, onSuccess: () -> Unit) {
        val view = LayoutInflater.from(activity).inflate(R.layout.dialog_pin, null)
        val field = view.findViewById<EditText>(R.id.pin)

        AlertDialog.Builder(activity)
            .setTitle(R.string.pin_prompt)
            .setView(view)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.ok) { _, _ ->
                if (field.text.toString() == prefs.pin) {
                    onSuccess()
                } else {
                    Toast.makeText(activity, R.string.pin_wrong, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    /** Imposta un nuovo codice. */
    fun change(activity: Activity, prefs: Prefs, onChanged: () -> Unit) {
        val view = LayoutInflater.from(activity).inflate(R.layout.dialog_pin, null)
        val field = view.findViewById<EditText>(R.id.pin)
        field.hint = activity.getString(R.string.new_pin_hint)

        AlertDialog.Builder(activity)
            .setTitle(R.string.settings_pin)
            .setView(view)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save) { _, _ ->
                val value = field.text.toString().trim()
                if (value.length < 4) {
                    Toast.makeText(activity, R.string.pin_too_short, Toast.LENGTH_LONG).show()
                } else {
                    prefs.pin = value
                    Toast.makeText(activity, R.string.pin_changed, Toast.LENGTH_SHORT).show()
                    onChanged()
                }
            }
            .show()
    }
}
