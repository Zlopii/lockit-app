package app.lockit.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RelockPolicy(val key: String, val delayMs: Long) {
    IMMEDIATELY("immediately", 0L),
    ONE_MINUTE("1m", 60_000L),
    FIVE_MINUTES("5m", 300_000L),
    SCREEN_OFF("screen_off", Long.MAX_VALUE);

    companion object {
        fun from(key: String?): RelockPolicy = entries.firstOrNull { it.key == key } ?: IMMEDIATELY
    }
}

/** Settings shared by the service and the UI (same process, so the flows stay in sync). */
class Prefs private constructor(context: Context) {
    private val sp = context.getSharedPreferences("lockit", Context.MODE_PRIVATE)

    private val _locked = MutableStateFlow(sp.getStringSet(KEY_LOCKED, null)?.toSet() ?: emptySet())
    val lockedPackages: StateFlow<Set<String>> = _locked.asStateFlow()

    private val _relock = MutableStateFlow(RelockPolicy.from(sp.getString(KEY_RELOCK, null)))
    val relockPolicy: StateFlow<RelockPolicy> = _relock.asStateFlow()

    private val _lockSelf = MutableStateFlow(sp.getBoolean(KEY_LOCK_SELF, true))
    val lockSelf: StateFlow<Boolean> = _lockSelf.asStateFlow()

    fun setLocked(pkg: String, locked: Boolean) {
        val next = if (locked) _locked.value + pkg else _locked.value - pkg
        _locked.value = next
        sp.edit().putStringSet(KEY_LOCKED, HashSet(next)).apply()
    }

    fun setRelockPolicy(policy: RelockPolicy) {
        _relock.value = policy
        sp.edit().putString(KEY_RELOCK, policy.key).apply()
    }

    fun setLockSelf(value: Boolean) {
        _lockSelf.value = value
        sp.edit().putBoolean(KEY_LOCK_SELF, value).apply()
    }

    companion object {
        private const val KEY_LOCKED = "locked_packages"
        private const val KEY_RELOCK = "relock_policy"
        private const val KEY_LOCK_SELF = "lock_self"

        @Volatile private var instance: Prefs? = null

        fun get(context: Context): Prefs =
            instance ?: synchronized(this) {
                instance ?: Prefs(context.applicationContext).also { instance = it }
            }
    }
}
