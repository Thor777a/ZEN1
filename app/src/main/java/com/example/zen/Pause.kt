package com.example.zen

import android.content.Context

object Pause {
    private fun p(c: Context) = c.getSharedPreferences("zen", 0)
    fun until(c: Context): Long = p(c).getLong("pauseUntil", 0L)
    fun isPaused(c: Context) = System.currentTimeMillis() < until(c)
    fun pauseFor(c: Context, minutes: Int) =
        p(c).edit().putLong("pauseUntil", System.currentTimeMillis() + minutes * 60_000L).apply()
    fun resume(c: Context) = p(c).edit().putLong("pauseUntil", 0L).apply()
}
