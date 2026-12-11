package com.ciater.cebongsatlock

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.location.LocationManager
import android.os.*
import android.provider.Settings
import android.view.WindowInsets
import android.widget.*

class MainActivity : Activity() {
    private lateinit var accuracy: TextView
    private lateinit var info: TextView
    private lateinit var toggle: Button
    private lateinit var bars: BarsView
    private val handler = Handler(Looper.getMainLooper())
    private val loop = object : Runnable {
        override fun run() { render(); handler.postDelayed(this, 1000) }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun text(size: Float, color: Long) = TextView(this).apply {
        textSize = size; setTextColor(color.toInt()); setPadding(0, dp(8), 0, dp(8))
    }
    private fun button(color: Long, action: () -> Unit) = Button(this).apply {
        isAllCaps = false; setTextColor(Color.BLACK)
        background = GradientDrawable().apply { setColor(color.toInt()); cornerRadius = dp(14).toFloat() }
        setOnClickListener { action() }
    }
    private fun allowed() = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        accuracy = text(48f, 0xFFA0DAA9)
        info = text(15f, 0xFFFFFFFF)
        bars = BarsView(this)
        toggle = button(0xFFF7CAC9) {
            when {
                LockService.running -> stopService(Intent(this, LockService::class.java))
                !allowed() -> requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.POST_NOTIFICATIONS), 1)
                else -> start()
            }
        }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(24))
            addView(text(22f, 0xFF92A8D1).apply { text = "Cebong GPS Lock" })
            addView(accuracy)
            addView(info)
            addView(toggle)
            addView(button(0xFFFAE199) {
                startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }.apply { text = "Pengaturan Lokasi" },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8); bottomMargin = dp(12) })
            addView(bars)
        }
        val root = ScrollView(this).apply { setBackgroundColor(Color.BLACK); addView(page) }
        root.setOnApplyWindowInsetsListener { v, insets ->
            val s = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            v.setPadding(s.left, s.top, s.right, s.bottom)
            insets
        }
        setContentView(root)
    }

    private fun start() { startForegroundService(Intent(this, LockService::class.java)) }

    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        if (allowed()) start()
        else Toast.makeText(this, "Izinkan Lokasi akurat di pengaturan aplikasi", Toast.LENGTH_LONG).show()
    }

    override fun onResume() { super.onResume(); handler.post(loop) }
    override fun onPause() { handler.removeCallbacks(loop); super.onPause() }

    private fun render() {
        val on = getSystemService(LocationManager::class.java).isLocationEnabled
        val fix = LockService.fresh()
        val sats = LockService.sats
        accuracy.text = fix?.let { "±%.1f m".format(it.accuracy) } ?: "-- m"
        val state = when {
            !on -> "Lokasi mati. Nyalakan dulu."
            !LockService.running -> "Berhenti"
            fix == null -> "Mencari fix..."
            else -> "Terkunci\n%.6f, %.6f".format(fix.latitude, fix.longitude)
        }
        info.text = "$state\nTerbaca: ${sats.distinctBy { it.system to it.id }.size} satelit · " +
            "Dipakai: ${sats.filter { it.used }.distinctBy { it.system to it.id }.size}\n" +
            "Bar penuh = dipakai, garis = hanya terbaca (dB-Hz)"
        toggle.text = if (LockService.running) "Hentikan kunci GPS" else "Mulai kunci GPS"
        bars.show(sats)
    }
}
