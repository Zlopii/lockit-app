package app.lockit.lock

import android.os.SystemClock
import app.lockit.data.RelockPolicy

/** In-memory unlock state. Cleared when the screen turns off or the process dies (fail closed). */
object LockSession {
    private val unlockedAt = HashMap<String, Long>()
    private val leftAt = HashMap<String, Long>()

    /** Last real app seen in the foreground (overlays like the shade and keyboard are ignored). */
    @Volatile var foreground: String? = null

    /** Package the lock screen is showing for right now, if any. */
    @Volatile var showingLockFor: String? = null

    private fun now() = SystemClock.elapsedRealtime()

    @Synchronized fun markUnlocked(pkg: String) {
        unlockedAt[pkg] = now()
        leftAt.remove(pkg)
    }

    @Synchronized fun onLeft(pkg: String) {
        if (pkg in unlockedAt) leftAt[pkg] = now()
    }

    @Synchronized fun isUnlocked(pkg: String, policy: RelockPolicy): Boolean {
        if (pkg !in unlockedAt) return false
        val left = leftAt[pkg] ?: return true // still inside the app since unlocking
        val stillOk = policy == RelockPolicy.SCREEN_OFF || now() - left < policy.delayMs
        if (!stillOk) {
            unlockedAt.remove(pkg)
            leftAt.remove(pkg)
        }
        return stillOk
    }

    private val events = ArrayDeque<String>()
    private val timeFmt = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US)

    /** Small in-memory log of what the lock saw, for bug reports. Never written to disk. */
    @Synchronized fun log(line: String) {
        events.addLast(timeFmt.format(java.util.Date()) + "  " + line)
        while (events.size > 60) events.removeFirst()
    }

    @Synchronized fun recentEvents(): String = events.joinToString("\n").ifEmpty { "Nothing yet." }

    @Synchronized fun lockAll() {
        unlockedAt.clear()
        leftAt.clear()
    }
}
