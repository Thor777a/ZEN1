package com.example.zen

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

// Détecte les écrans Reels / Shorts et fait "retour". Les DM, le feed, etc. restent accessibles.
class ReelGuardService : AccessibilityService() {
    private var last = 0L

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val pkg = e.packageName?.toString() ?: return
        if (Pause.isPaused(this)) return
        val ids = REEL_IDS[pkg] ?: return
        val root = rootInActiveWindow ?: return
        val inReel = ids.any { root.findAccessibilityNodeInfosByViewId("$pkg:id/$it").isNotEmpty() }
        val now = System.currentTimeMillis()
        if (inReel && now - last > 1500) {
            last = now
            performGlobalAction(GLOBAL_ACTION_BACK)
            Toast.makeText(this, "Reels/Shorts bloqués 🌿", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onInterrupt() {}

    companion object {
        // Identifiants internes des apps : ils changent parfois lors des mises à jour.
        val REEL_IDS = mapOf(
            "com.instagram.android" to listOf("clips_viewer_view_pager", "clips_viewer_video_layout"),
            "com.google.android.youtube" to listOf("reel_recycler", "reel_player_page_container")
        )
    }
}
