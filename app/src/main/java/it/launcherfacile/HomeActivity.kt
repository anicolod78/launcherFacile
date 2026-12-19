package it.launcherfacile

import android.Manifest
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.View
import android.view.ViewTreeObserver
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.TextViewCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * La schermata principale: orologio, data e una sola griglia di riquadri.
 * Nessuna pagina, nessun cassetto delle app, nessun trascinamento.
 */
class HomeActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var grid: TileGrid
    private lateinit var scroll: ScrollView
    private lateinit var views: TileViews
    private lateinit var header: LinearLayout
    private lateinit var clock: TextView
    private lateinit var date: TextView
    private lateinit var battery: TextView
    private lateinit var alarm: TextView
    private lateinit var empty: TextView

    private var pendingCall: String? = null

    /** I riquadri attualmente disegnati, gia' ripuliti da quelli non validi. */
    private var shown: List<Tile> = emptyList()

    private val clockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateClock()
            updateAlarm()
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val level = intent?.getIntExtra("level", -1) ?: -1
            val scale = intent?.getIntExtra("scale", 100) ?: 100
            if (level >= 0 && scale > 0) {
                battery.text = getString(R.string.battery_value, level * 100 / scale)
            }
        }
    }

    /** I conteggi delle notifiche sono cambiati: pallini e timer si ridisegnano. */
    private val badgeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            views.render(grid, shown)
            updateAlarm()
        }
    }

    /** Una sveglia e' stata messa o tolta, anche da un'altra app. */
    private val alarmReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = updateAlarm()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        prefs = Prefs(this)
        header = findViewById(R.id.header)
        clock = findViewById(R.id.clock)
        date = findViewById(R.id.date)
        battery = findViewById(R.id.battery)
        alarm = findViewById(R.id.alarm)
        empty = findViewById(R.id.empty)
        scroll = findViewById(R.id.scroll)
        grid = findViewById(R.id.tiles)

        if (prefs.firstRun) {
            prefs.tiles = Apps.defaultTiles(this)
            prefs.firstRun = false
        }

        setUpGrid()

        // Le impostazioni si aprono solo tenendo premuta l'intestazione e
        // digitando il numero: l'anziano non ci finisce dentro per sbaglio.
        header.setOnLongClickListener { askSettings() }
        header.setOnClickListener { /* un tocco sull'intestazione non fa nulla */ }

        // Un tocco sull'orologio apre le sveglie, come su qualunque orologio di
        // Android; la pressione prolungata resta quella delle impostazioni,
        // altrimenti proprio sull'orologio smetterebbe di funzionare.
        clock.setOnClickListener { openAlarms() }
        clock.setOnLongClickListener { askSettings() }
        alarm.setOnClickListener { openClockApp() }
        alarm.setOnLongClickListener { askSettings() }

        // Il tasto Indietro non deve portare da nessuna parte: questa e' la
        // schermata principale e ci si resta.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })
    }

    private fun askSettings(): Boolean {
        PinDialog.ask(this) {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        return true
    }

    private fun setUpGrid() {
        views = TileViews(this, prefs) { tile -> openTile(tile) }
        applyGridPrefs()

        grid.viewTreeObserver.addOnGlobalLayoutListener(object :
            ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                if (grid.width > 0) {
                    grid.viewTreeObserver.removeOnGlobalLayoutListener(this)
                    reload()
                }
            }
        })
    }

    private fun applyGridPrefs() {
        grid.columns = prefs.columns
        grid.gap = resources.getDimensionPixelSize(R.dimen.tile_gap)
    }

    override fun onResume() {
        super.onResume()
        registerReceiver(clockReceiver, IntentFilter(Intent.ACTION_TIME_TICK))
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        registerReceiver(
            alarmReceiver,
            IntentFilter(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        )
        ContextCompat.registerReceiver(
            this,
            badgeReceiver,
            IntentFilter(Badges.ACTION_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        updateClock()
        applyHeaderPrefs()
        applyGridPrefs()
        reload()
        updateAlarm()
    }

    override fun onPause() {
        super.onPause()
        runCatching { unregisterReceiver(clockReceiver) }
        runCatching { unregisterReceiver(batteryReceiver) }
        runCatching { unregisterReceiver(alarmReceiver) }
        runCatching { unregisterReceiver(badgeReceiver) }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // Premendo il tasto Home si torna sempre in cima alla schermata.
        scroll.scrollTo(0, 0)
    }

    /** Ricarica i riquadri, togliendo quelli di app disinstallate. */
    private fun reload() {
        val saved = prefs.tiles
        val valid = saved.filter { it.kind != Tile.KIND_APP || Apps.isInstalled(this, it.key) }
        if (valid.size != saved.size) prefs.tiles = valid.toMutableList()

        shown = valid
        views.render(grid, valid)
        refreshWeather(force = false)
        empty.visibility = if (valid.isEmpty()) View.VISIBLE else View.GONE
        scroll.visibility = if (valid.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun applyHeaderPrefs() {
        header.visibility = if (prefs.showClock) View.VISIBLE else View.GONE
        battery.visibility = if (prefs.showBattery) View.VISIBLE else View.GONE
        val scale = prefs.textScale
        clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 56f * scale)
        date.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f * scale)
        battery.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f * scale)
        alarm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f * scale)
    }

    private fun updateClock() {
        val now = Date()
        val italian = Locale.getDefault()
        val pattern = if (DateFormat.is24HourFormat(this)) "HH:mm" else "h:mm a"
        clock.text = SimpleDateFormat(pattern, italian).format(now)
        val formatted = SimpleDateFormat("EEEE d MMMM", italian).format(now)
        date.text = formatted.replaceFirstChar { it.uppercase(italian) }
    }

    /**
     * La riga sotto la data: la prossima sveglia e il timer in corso. Se non
     * c'e' niente da dire la riga sparisce, invece di restare li' vuota.
     */
    private fun updateAlarm() {
        val testo = Clock.summary(this)
        if (testo.isNullOrBlank()) {
            alarm.visibility = View.GONE
            return
        }
        alarm.visibility = View.VISIBLE
        alarm.text = testo
        alarm.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_g_alarm, 0, 0, 0)
        TextViewCompat.setCompoundDrawableTintList(
            alarm,
            ContextCompat.getColorStateList(this, R.color.on_background_dim)
        )
    }

    /** Apre le sveglie dell'orologio di sistema. */
    private fun openAlarms() {
        if (!Clock.openAlarms(this)) {
            Toast.makeText(this, R.string.clock_no_app, Toast.LENGTH_SHORT).show()
        }
    }

    /** Con un timer in corso si va sui timer, altrimenti sulle sveglie. */
    private fun openClockApp() {
        if (Badges.timerRunning(this) && Clock.openTimers(this)) return
        openAlarms()
    }

    private fun openTile(tile: Tile) {
        when (tile.kind) {
            Tile.KIND_WEATHER -> openWeather()
            Tile.KIND_CALL, Tile.KIND_CONTACT -> call(tile.key)
            else -> if (!Apps.launch(this, tile.key)) {
                Toast.makeText(this, R.string.app_not_found, Toast.LENGTH_SHORT).show()
                reload()
            }
        }
    }

    /**
     * Tocco sul riquadro meteo. Se nelle impostazioni e' stata scelta un'app
     * meteo si apre quella, altrimenti il tocco serve ad aggiornare il dato.
     */
    private fun openWeather() {
        val app = prefs.weatherApp
        if (app != null) {
            if (Apps.launch(this, app)) return
            // App sparita: si toglie la scelta e si torna al comportamento base.
            prefs.weatherApp = null
            Toast.makeText(this, R.string.app_not_found, Toast.LENGTH_SHORT).show()
        }
        if (prefs.hasCity) {
            refreshWeather(force = true)
        } else {
            Toast.makeText(this, R.string.weather_needs_city, Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Chiede il meteo a Open-Meteo. Senza "force" lo fa solo quando il dato in
     * memoria e' vecchio, cosi' tornare alla schermata non scatena una
     * richiesta ogni volta.
     */
    private fun refreshWeather(force: Boolean) {
        if (!prefs.hasCity) return
        if (shown.none { it.kind == Tile.KIND_WEATHER }) return
        if (!force && prefs.weatherIsFresh(WEATHER_MAX_AGE)) return

        Weather.load(prefs.cityLatitude, prefs.cityLongitude) { report ->
            if (isFinishing || isDestroyed) return@load
            if (report == null) {
                if (force) {
                    Toast.makeText(this, R.string.weather_failed, Toast.LENGTH_SHORT).show()
                }
                return@load
            }
            prefs.weatherTemperature = report.current.temperature
            prefs.weatherCode = report.current.code
            prefs.weatherDay = report.current.day
            prefs.weatherDays = report.days
            prefs.weatherUpdatedAt = System.currentTimeMillis()

            views.render(grid, shown)
        }
    }

    private fun call(number: String) {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) ==
            PackageManager.PERMISSION_GRANTED
        val uri = Uri.parse("tel:" + Uri.encode(number))
        if (granted) {
            runCatching {
                startActivity(Intent(Intent.ACTION_CALL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure { dial(uri) }
        } else {
            pendingCall = number
            requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), REQ_CALL)
            dial(uri)
        }
    }

    private fun dial(uri: Uri) {
        runCatching {
            startActivity(Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_CALL) pendingCall = null
    }

    companion object {
        private const val REQ_CALL = 101

        /** Oltre un quarto d'ora il meteo viene richiesto di nuovo. */
        private const val WEATHER_MAX_AGE = 15L * 60L * 1000L
    }
}
