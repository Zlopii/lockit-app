package app.lockit.ui

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.lockit.CrashActivity
import app.lockit.CrashReporter
import app.lockit.data.Prefs
import app.lockit.lock.Auth
import app.lockit.lock.LockScreen
import app.lockit.service.LockAccessibilityService
import app.lockit.ui.theme.LockitTheme

class MainActivity : ComponentActivity() {

    private lateinit var prefs: Prefs
    private var unlocked by mutableStateOf(false)
    private var gateMessage by mutableStateOf("Unlock to change which apps are locked")
    private var resumeTick by mutableIntStateOf(0)
    private var stoppedAt = 0L
    private var prompting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs.get(this)
        if (CrashReporter.pending(this) != null) {
            startActivity(Intent(this, CrashActivity::class.java))
            finish()
            return
        }
        enableEdgeToEdge()
        setContent {
            LockitTheme {
                val needsGate = prefs.lockSelf.value && Auth.hasScreenLock(this) && !unlocked
                if (needsGate) {
                    LockScreen(
                        appLabel = "Lockit",
                        appIcon = null,
                        message = gateMessage,
                        canUnlock = true,
                        onUnlock = ::promptSelf,
                        onCancel = null,
                    )
                } else {
                    HomeScreen(
                        prefs = prefs,
                        resumeTick = resumeTick,
                        serviceEnabled = { LockAccessibilityService.isEnabled(this) },
                        hasScreenLock = { Auth.hasScreenLock(this) },
                        onTurnOn = ::openAccessibilitySettings,
                        onOpenAppInfo = ::openAppInfo,
                        onOpenSecuritySettings = { safeStart(Intent(Settings.ACTION_SECURITY_SETTINGS)) },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (isFinishing) return
        resumeTick++
        // Short grace period so a trip to Settings and back doesn't ask again.
        if (unlocked && stoppedAt != 0L && SystemClock.elapsedRealtime() - stoppedAt > GRACE_MS) unlocked = false
        if (prefs.lockSelf.value && Auth.hasScreenLock(this) && !unlocked) promptSelf()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) stoppedAt = SystemClock.elapsedRealtime()
    }

    private fun promptSelf() {
        if (prompting) return
        prompting = true
        Auth.prompt(
            activity = this,
            title = "Unlock Lockit",
            subtitle = null,
            onSuccess = {
                prompting = false
                unlocked = true
                stoppedAt = 0L
            },
            onFail = { code, msg ->
                prompting = false
                if (code != android.hardware.biometrics.BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                    code != android.hardware.biometrics.BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                ) {
                    gateMessage = msg
                }
            },
        )
    }

    private fun openAccessibilitySettings() {
        val component = ComponentName(this, LockAccessibilityService::class.java).flattenToString()
        val details = Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS")
            .putExtra(Intent.EXTRA_COMPONENT_NAME, component)
        if (!safeStart(details)) safeStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun openAppInfo() {
        safeStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
    }

    private fun safeStart(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    companion object {
        private const val GRACE_MS = 60_000L
    }
}
