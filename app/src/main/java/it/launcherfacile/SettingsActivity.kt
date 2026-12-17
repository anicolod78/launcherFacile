package it.launcherfacile

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

/**
 * Pannello per chi assiste: righe grandi, una impostazione per riga.
 * Ci si arriva solo dall'intestazione della schermata principale, con il codice.
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var container: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        prefs = Prefs(this)

        val header = findViewById<View>(R.id.header)
        header.findViewById<TextView>(R.id.title).setText(R.string.settings_title)
        header.findViewById<Button>(R.id.done).setOnClickListener { finish() }

        container = findViewById(R.id.container)
    }

    override fun onResume() {
        super.onResume()
        build()
    }

    private fun build() {
        container.removeAllViews()

        row(R.string.settings_apps, R.string.settings_apps_sub) {
            startActivity(Intent(this, AppPickerActivity::class.java))
        }

        row(R.string.settings_order, R.string.settings_order_sub) {
            startActivity(Intent(this, ReorderActivity::class.java))
        }

        row(R.string.settings_add_contact, R.string.settings_add_contact_sub) {
            addContactTile()
        }

        textRow(
            getString(R.string.settings_contacts),
            getString(R.string.settings_contacts_sub, Tile.MAX_CONTACTS)
        ) {
            startActivity(Intent(this, ContactPickerActivity::class.java))
        }

        switchRow(R.string.settings_weather, R.string.settings_weather_sub, hasWeatherTile()) {
            setWeatherTile(it)
        }

        valueRow(
            R.string.settings_city,
            prefs.cityName ?: getString(R.string.settings_city_none)
        ) {
            chooseCity()
        }

        valueRow(R.string.weather_app, nomeAppMeteo()) {
            startActivity(
                Intent(this, AppPickerActivity::class.java)
                    .putExtra(AppPickerActivity.EXTRA_SINGOLA, true)
            )
        }

        valueRow(R.string.settings_columns, prefs.columns.toString()) {
            choose(
                getString(R.string.settings_columns),
                arrayOf("1", "2", "3"),
                prefs.columns - 1
            ) { index ->
                prefs.columns = index + 1
                build()
            }
        }

        valueRow(R.string.settings_text_size, textSizeLabel()) {
            choose(
                getString(R.string.settings_text_size),
                arrayOf(
                    getString(R.string.text_normal),
                    getString(R.string.text_big),
                    getString(R.string.text_huge)
                ),
                prefs.textSize
            ) { index ->
                prefs.textSize = index
                build()
            }
        }

        switchRow(R.string.settings_show_clock, 0, prefs.showClock) {
            prefs.showClock = it
        }

        switchRow(R.string.settings_show_battery, 0, prefs.showBattery) {
            prefs.showBattery = it
        }

        switchRow(
            R.string.settings_white_icons,
            R.string.settings_white_icons_sub,
            prefs.whiteIcons
        ) {
            prefs.whiteIcons = it
            Icons.clearCache()
        }

        switchRow(R.string.settings_badges, R.string.settings_badges_sub, prefs.showBadges) {
            prefs.showBadges = it
        }

        valueRow(
            R.string.settings_notification_access,
            getString(
                if (notificationAccessGranted()) {
                    R.string.notification_access_on
                } else {
                    R.string.notification_access_off
                }
            )
        ) {
            openNotificationAccess()
        }

        row(R.string.settings_pin, R.string.settings_pin_sub) {
            PinDialog.change(this, prefs) { build() }
        }

        row(R.string.settings_default_home, R.string.settings_default_home_sub) {
            openHomeSettings()
        }

        row(R.string.settings_exit, 0) { finish() }
    }

    private fun textSizeLabel(): String = when (prefs.textSize) {
        0 -> getString(R.string.text_normal)
        1 -> getString(R.string.text_big)
        else -> getString(R.string.text_huge)
    }

    private fun inflateRow(): View {
        val view = LayoutInflater.from(this)
            .inflate(R.layout.item_settings_row, container, false)
        val params = view.layoutParams as ViewGroup.MarginLayoutParams
        params.bottomMargin = (8 * resources.displayMetrics.density).toInt()
        view.layoutParams = params
        container.addView(view)
        return view
    }

    private fun row(title: Int, subtitle: Int, onClick: () -> Unit) {
        val view = inflateRow()
        view.findViewById<TextView>(R.id.title).setText(title)
        val sub = view.findViewById<TextView>(R.id.subtitle)
        if (subtitle != 0) {
            sub.visibility = View.VISIBLE
            sub.setText(subtitle)
        }
        view.setOnClickListener { onClick() }
    }

    private fun valueRow(title: Int, value: String, onClick: () -> Unit) {
        val view = inflateRow()
        view.findViewById<TextView>(R.id.title).setText(title)
        val valueView = view.findViewById<TextView>(R.id.value)
        valueView.visibility = View.VISIBLE
        valueView.text = value
        view.setOnClickListener { onClick() }
    }

    private fun switchRow(title: Int, subtitle: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
        val view = inflateRow()
        view.findViewById<TextView>(R.id.title).setText(title)
        val sub = view.findViewById<TextView>(R.id.subtitle)
        if (subtitle != 0) {
            sub.visibility = View.VISIBLE
            sub.setText(subtitle)
        }
        val toggle = view.findViewById<Switch>(R.id.toggle)
        toggle.visibility = View.VISIBLE
        toggle.isChecked = checked
        view.setOnClickListener {
            toggle.isChecked = !toggle.isChecked
            onChange(toggle.isChecked)
        }
    }

    private fun choose(title: String, options: Array<String>, selected: Int, onPick: (Int) -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setSingleChoiceItems(options, selected) { dialog, which ->
                dialog.dismiss()
                onPick(which)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** Crea un riquadro che chiama direttamente una persona. */
    private fun addContactTile() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_contact, null)
        val name = view.findViewById<EditText>(R.id.name)
        val number = view.findViewById<EditText>(R.id.number)

        AlertDialog.Builder(this)
            .setTitle(R.string.add_contact_title)
            .setView(view)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.add) { _, _ ->
                val label = name.text.toString().trim()
                val phone = number.text.toString().trim()
                if (label.isEmpty() || phone.isEmpty()) {
                    Toast.makeText(this, R.string.contact_incomplete, Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val tiles = prefs.tiles
                tiles.add(
                    Tile(
                        kind = Tile.KIND_CALL,
                        key = phone,
                        label = label,
                        color = tiles.size % Prefs.PALETTE.size,
                        wide = true,
                        glyph = "phone"
                    )
                )
                prefs.tiles = tiles
                Toast.makeText(this, R.string.contact_added, Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun hasWeatherTile(): Boolean =
        prefs.tiles.any { it.kind == Tile.KIND_WEATHER }

    /** Aggiunge o toglie il riquadro meteo, in cima alla schermata. */
    private fun setWeatherTile(enabled: Boolean) {
        val tiles = prefs.tiles
        if (enabled) {
            if (tiles.none { it.kind == Tile.KIND_WEATHER }) {
                tiles.add(
                    0,
                    Tile(
                        kind = Tile.KIND_WEATHER,
                        key = "meteo",
                        label = getString(R.string.tile_weather),
                        color = 0,
                        wide = true
                    )
                )
                prefs.tiles = tiles
            }
            if (!prefs.hasCity) chooseCity() else build()
        } else {
            prefs.tiles = tiles.filter { it.kind != Tile.KIND_WEATHER }.toMutableList()
            prefs.forgetWeather()
            build()
        }
    }

    /**
     * Cerca la citta' per nome con il servizio di Open-Meteo e lascia scegliere
     * fra i risultati. Si spedisce solo il nome digitato qui.
     */
    /**
     * Nome dell'app che si apre toccando il riquadro meteo. Se l'app e' stata
     * disinstallata si torna a dire "nessuna": meglio che mostrare il nome di
     * qualcosa che non c'e' piu'.
     */
    private fun nomeAppMeteo(): String {
        val chiave = prefs.weatherApp ?: return getString(R.string.settings_city_none)
        val app = Apps.installed(this).firstOrNull { it.key == chiave }
            ?: return getString(R.string.settings_city_none)
        return app.label
    }

    private fun chooseCity() {
        val field = EditText(this).apply {
            hint = getString(R.string.city_search_hint)
            setSingleLine()
            val pad = (20 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.city_search_title)
            .setView(field)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.city_search_button) { _, _ ->
                val query = field.text.toString().trim()
                if (query.isEmpty()) return@setPositiveButton
                Toast.makeText(this, R.string.city_searching, Toast.LENGTH_SHORT).show()
                Weather.search(query) { places ->
                    if (isFinishing || isDestroyed) return@search
                    if (places.isEmpty()) {
                        Toast.makeText(this, R.string.city_none_found, Toast.LENGTH_LONG).show()
                    } else {
                        showPlaces(places)
                    }
                }
            }
            .show()
    }

    private fun showPlaces(places: List<Weather.Place>) {
        val labels = places.map { place ->
            if (place.detail.isBlank()) place.name else "${place.name} — ${place.detail}"
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.city_search_title)
            .setItems(labels.toTypedArray()) { _, which ->
                val place = places[which]
                prefs.cityName = place.name
                prefs.cityLatitude = place.latitude
                prefs.cityLongitude = place.longitude
                prefs.forgetWeather()
                Toast.makeText(
                    this,
                    getString(R.string.city_chosen, place.name),
                    Toast.LENGTH_SHORT
                ).show()
                build()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** Come row(), ma con testi gia' composti (per i messaggi con un numero dentro). */
    private fun textRow(title: String, subtitle: String, onClick: () -> Unit) {
        val view = inflateRow()
        view.findViewById<TextView>(R.id.title).text = title
        val sub = view.findViewById<TextView>(R.id.subtitle)
        sub.visibility = View.VISIBLE
        sub.text = subtitle
        view.setOnClickListener { onClick() }
    }

    /** L'utente ha concesso al launcher di leggere le notifiche? */
    private fun notificationAccessGranted(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return enabled.split(':').any { it.contains(packageName) }
    }

    private fun openNotificationAccess() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    private fun openHomeSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }
}
