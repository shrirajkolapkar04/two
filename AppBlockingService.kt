package com.focusapp.timer

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent

class AppBlockingService : AccessibilityService() {

    // A list of package names that are currently blocked by the user
    private var blockedApps: Set<String> = emptySet()

    // A flag to check if a focus session is currently active
    private var isFocusSessionActive: Boolean = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d("AppBlockingService", "Service connected")
        
        // Configure the service to listen for window state changes (i.e. app switching)
        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            // You can specify specific packages to monitor here, 
            // but for a general app blocker, we listen to all.
            flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
        }
        this.serviceInfo = info
        
        // In a real implementation we would observe a Repository or SharedPreferences
        // to get real-time updates of the blocked Apps and FocusSession state.
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isFocusSessionActive || event == null) return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val packageName = event.packageName?.toString() ?: return
            val className = event.className?.toString() ?: return

            Log.d("AppBlockingService", "Foreground App changed to: $packageName, Class: $className")

            if (blockedApps.contains(packageName)) {
                Log.d("AppBlockingService", "Blocked app detected: $packageName. Intercepting...")
                showBlockingOverlay(packageName)
            }
        }
    }

    override fun onInterrupt() {
        Log.w("AppBlockingService", "Accessibility Service interrupted")
    }

    private fun showBlockingOverlay(packageName: String) {
        // Logic to show a blocking overlay.
        // Option 1: Launch an Activity with Intent.FLAG_ACTIVITY_NEW_TASK that says "Get back to work!"
        // Option 2: Use WindowManager (needs SYSTEM_ALERT_WINDOW permission) to draw an overlay over the app.
        
        val intent = Intent(this, BlockedAppActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("BLOCKED_PACKAGE", packageName)
        }
        startActivity(intent)
        
        // Optionally go back to the home screen if an activity overlay isn't used
        // performGlobalAction(GLOBAL_ACTION_HOME)
    }

    // Example methods to update state from the ViewModel/Repository
    fun updateBlockedApps(apps: Set<String>) {
        this.blockedApps = apps
    }

    fun setFocusSessionActive(isActive: Boolean) {
        this.isFocusSessionActive = isActive
    }
}
