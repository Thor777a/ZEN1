package com.example.zen

import android.app.*
import android.content.*
import android.os.Build
import java.util.Calendar

object Routines {
    private const val PREFS = "zen"
    private const val KEY = "routines" // "minutes|label"

    fun all(c: Context): List<Pair<Int, String>> =
        c.getSharedPreferences(PREFS, 0).getStringSet(KEY, emptySet())!!
            .map { it.substringBefore("|").toInt() to it.substringAfter("|") }.sortedBy { it.first }

    fun add(c: Context, minutes: Int, label: String) {
        save(c, all(c).filter { it.first != minutes } + (minutes to label.ifBlank { "Routine" }))
        scheduleAll(c)
    }

    fun remove(c: Context, minutes: Int) {
        cancel(c, minutes)
        save(c, all(c).filter { it.first != minutes })
    }

    private fun save(c: Context, l: List<Pair<Int, String>>) =
        c.getSharedPreferences(PREFS, 0).edit()
            .putStringSet(KEY, l.map { "${it.first}|${it.second}" }.toSet()).apply()

    private fun pi(c: Context, minutes: Int, label: String = ""): PendingIntent =
        PendingIntent.getBroadcast(
            c, minutes,
            Intent(c, AlarmReceiver::class.java).putExtra("m", minutes).putExtra("label", label),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun cancel(c: Context, minutes: Int) =
        (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi(c, minutes))

    fun scheduleAll(c: Context) = all(c).forEach { schedule(c, it.first, it.second) }

    fun schedule(c: Context, minutes: Int, label: String) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minutes / 60); set(Calendar.MINUTE, minutes % 60)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val p = pi(c, minutes, label)
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, p)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, p)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val label = i.getStringExtra("label") ?: "Routine"
        val m = i.getIntExtra("m", 0)
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel("routines", "Routines", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(m, Notification.Builder(c, "routines")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("C'est l'heure 🌿").setContentText(label)
            .setContentIntent(open).setAutoCancel(true).build())
        Routines.schedule(c, m, label) // reprogramme pour demain
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = Routines.scheduleAll(c)
}
