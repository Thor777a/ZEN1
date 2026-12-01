package com.example.zen

import android.Manifest
import android.app.*
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.View
import android.widget.*
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : Activity() {
    override fun onResume() { super.onResume(); render() }

    private fun render() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 80, 40, 40) }
        fun txt(s: String, size: Float = 16f) = box.addView(TextView(this).apply { text = s; textSize = size; setPadding(0, 16, 0, 8) })
        fun btn(s: String, f: () -> Unit) = box.addView(Button(this).apply { text = s; setOnClickListener { f() } })

        txt("Temps d'écran aujourd'hui", 22f)
        if (!hasUsageAccess()) btn("Autoriser l'accès aux stats d'usage") {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        } else {
            val total = usage()
            txt("Total (apps suivies) : ${total.sumOf { it.second } / 60000} min")
            total.forEach { txt("• ${it.first} : ${it.second / 60000} min") }
        }

        txt("Blocage Reels / Shorts", 22f)
        btn("Activer dans Accessibilité → Zen") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        if (Pause.isPaused(this)) {
            val fin = java.text.SimpleDateFormat("HH:mm").format(java.util.Date(Pause.until(this)))
            txt("⏸ Blocage en pause jusqu'à $fin")
            btn("▶ Reprendre le blocage maintenant") { Pause.resume(this); render() }
        } else {
            txt("✅ Blocage actif")
            btn("Mettre en pause 15 min") { Pause.pauseFor(this, 15); render() }
            btn("Mettre en pause 30 min") { Pause.pauseFor(this, 30); render() }
            btn("Mettre en pause 1 h") { Pause.pauseFor(this, 60); render() }
        }

        txt("Routines", 22f)
        if (Build.VERSION.SDK_INT >= 33) btn("Autoriser les notifications") {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        Routines.all(this).forEach { (m, l) ->
            btn("%02d:%02d  %s   ✕".format(m / 60, m % 60, l)) { Routines.remove(this, m); render() }
        }
        btn("+ Ajouter une routine") { addRoutine() }

        setContentView(ScrollView(this).apply { addView(box) })
    }

    private fun addRoutine() {
        val input = EditText(this).apply { hint = "Ex : Marcher 20 min" }
        AlertDialog.Builder(this).setTitle("Nom de la routine").setView(input)
            .setPositiveButton("Choisir l'heure") { _, _ ->
                TimePickerDialog(this, { _, h, m -> Routines.add(this, h * 60 + m, input.text.toString()); render() }, 8, 0, true).show()
            }.show()
    }

    private fun hasUsageAccess(): Boolean {
        val ops = getSystemService(APP_OPS_SERVICE) as AppOpsManager
        return ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }

    private fun usage(): List<Pair<String, Long>> {
        val usm = getSystemService(UsageStatsManager::class.java)
        val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return usm.queryAndAggregateUsageStats(start, System.currentTimeMillis()).values
            .filter { it.totalTimeInForeground > 60_000 && it.packageName != packageName }
            .sortedByDescending { it.totalTimeInForeground }.take(8)
            .map { u ->
                val name = try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(u.packageName, 0)).toString() }
                           catch (e: Exception) { u.packageName }
                name to u.totalTimeInForeground
            }
    }
}
