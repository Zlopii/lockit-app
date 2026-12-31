package app.lockit.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import app.lockit.data.Prefs
import app.lockit.lock.LockActivity
import app.lockit.lock.LockSession

/**
 * Watches which app comes to the foreground (window state changes only, no screen content)
 * and covers locked apps with [LockActivity] until the user authenticates.
 */
class LockAccessibilityService : AccessibilityService() {

    private lateinit var prefs: Prefs
    private var imePackages: Set<String> = emptySet()
    private var imeCheckedAt = 0L
    private var lastLaunch = 0L
    private var lastLaunchPkg: String? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    LockSession.lockAll()
                    LockSession.log("screen off: all apps locked")
                }
                // Phone unlocked: if a locked app was left open, cover it again.
                Intent.ACTION_USER_PRESENT -> LockSession.foreground?.let { maybeLock(it) }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = Prefs.get(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenReceiver, filter, Context.RECEIVER_EXPORTED)
        running = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (prefs.lockedPackages.value.isEmpty()) return // nothing to guard, do no work
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val pkg = event.packageName?.toString() ?: return
                onAppInFront(pkg, "window")
            }
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> {
                // Covers Recents, quick switch and split screen, where the app's own window
                // can come back without a window-state event.
                val relevant = AccessibilityEvent.WINDOWS_CHANGE_ACTIVE or
                    AccessibilityEvent.WINDOWS_CHANGE_FOCUSED or
                    AccessibilityEvent.WINDOWS_CHANGE_ADDED
                if (event.windowChanges and relevant == 0) return
                val pkg = activeAppPackage() ?: return
                onAppInFront(pkg, "focus")
            }
        }
    }

    private fun onAppInFront(pkg: String, source: String) {
        if (isOverlay(pkg)) return
        val previous = LockSession.foreground
        if (pkg != previous) {
            LockSession.foreground = pkg
            previous?.let { LockSession.onLeft(it) }
            LockSession.log("$source: $pkg (was ${previous ?: "-"})")
        }
        maybeLock(pkg)
    }

    /** Package of the app window that has focus right now (top-most app window as fallback). */
    private fun activeAppPackage(): String? {
        val apps = windows.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
        val target = apps.firstOrNull { it.isFocused || it.isActive } ?: apps.firstOrNull() ?: return null
        return target.root?.packageName?.toString()
    }

    private fun maybeLock(pkg: String) {
        if (pkg !in prefs.lockedPackages.value) return
        if (LockSession.isUnlocked(pkg, prefs.relockPolicy.value)) return
        if (LockSession.showingLockFor == pkg) return
        val now = SystemClock.elapsedRealtime()
        if (lastLaunchPkg == pkg && now - lastLaunch < 400) return
        LockSession.log("lock shown for $pkg")
        lastLaunch = now
        lastLaunchPkg = pkg
        startActivity(
            Intent(this, LockActivity::class.java)
                .putExtra(LockActivity.EXTRA_PACKAGE, pkg)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION,
                ),
        )
    }

    /** Windows that float over the current app and shouldn't count as leaving it. */
    private fun isOverlay(pkg: String): Boolean =
        pkg == packageName || pkg in OVERLAY_PACKAGES || pkg in currentImePackages()

    private fun currentImePackages(): Set<String> {
        val now = SystemClock.elapsedRealtime()
        if (now - imeCheckedAt > 30_000) {
            imeCheckedAt = now
            imePackages = getSystemService(InputMethodManager::class.java)
                ?.enabledInputMethodList?.map { it.packageName }?.toSet() ?: emptySet()
        }
        return imePackages
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        running = false
        runCatching { unregisterReceiver(screenReceiver) }
        super.onDestroy()
    }

    companion object {
        @Volatile var running = false
            private set

        private val OVERLAY_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.intentresolver",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
        )

        fun isEnabled(context: Context): Boolean {
            val me = ComponentName(context, LockAccessibilityService::class.java)
            val am = context.getSystemService(AccessibilityManager::class.java) ?: return false
            return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .any {
                    val si = it.resolveInfo.serviceInfo
                    si.packageName == me.packageName && si.name == me.className
                }
        }
    }
}
