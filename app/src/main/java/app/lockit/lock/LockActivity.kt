package app.lockit.lock

import android.content.Intent
import android.hardware.biometrics.BiometricPrompt
import android.os.Bundle
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.lockit.data.Apps
import app.lockit.ui.theme.LockitTheme

class LockActivity : ComponentActivity() {

    private var pkg: String = ""
    private var label by mutableStateOf("")
    private var icon by mutableStateOf<ImageBitmap?>(null)
    private var message by mutableStateOf("Unlock to continue")
    private var canUnlock by mutableStateOf(true)

    private var signal: CancellationSignal? = null
    private var autoPrompted = false
    private var succeeded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        load(intent)
        onBackPressedDispatcher.addCallback(this) { goHome() }
        setContent {
            LockitTheme {
                LockScreen(
                    appLabel = label,
                    appIcon = icon,
                    message = message,
                    canUnlock = canUnlock,
                    onUnlock = ::authenticate,
                    onCancel = ::goHome,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        load(intent)
    }

    private fun load(intent: Intent) {
        val next = intent.getStringExtra(EXTRA_PACKAGE) ?: run { finish(); return }
        if (next != pkg) {
            signal?.cancel()
            signal = null
            autoPrompted = false
        }
        pkg = next
        label = Apps.label(this, pkg)
        icon = Apps.icon(this, pkg, (64 * resources.displayMetrics.density).toInt())?.asImageBitmap()
        if (Auth.hasScreenLock(this)) {
            canUnlock = true
            message = "Unlock to continue"
        } else {
            canUnlock = false
            message = "Set a screen lock in Settings so Lockit can protect this app."
        }
    }

    override fun onResume() {
        super.onResume()
        LockSession.showingLockFor = pkg
        if (!autoPrompted && canUnlock) {
            autoPrompted = true
            authenticate()
        }
    }

    private fun authenticate() {
        if (!canUnlock || signal != null) return
        signal = Auth.prompt(
            activity = this,
            title = "Unlock $label",
            subtitle = null,
            onSuccess = {
                signal = null
                succeeded = true
                LockSession.markUnlocked(pkg)
                LockSession.log("unlocked $pkg")
                LockSession.showingLockFor = null
                finish()
            },
            onFail = { code, msg ->
                signal = null
                if (code == BiometricPrompt.BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL) {
                    canUnlock = false
                    message = "Set a screen lock in Settings so Lockit can protect this app."
                } else if (code != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED && code != BiometricPrompt.BIOMETRIC_ERROR_CANCELED) {
                    message = msg
                }
            },
        )
    }

    private fun goHome() {
        signal?.cancel()
        signal = null
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finish()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            signal?.cancel()
            signal = null
            if (LockSession.showingLockFor == pkg) LockSession.showingLockFor = null
            // Left without unlocking (Home, Recents, another app): forget where we were so the
            // next time this app shows up in any way, it gets covered again.
            if (!succeeded && LockSession.foreground == pkg) LockSession.foreground = null
            if (!succeeded) LockSession.log("lock left without unlocking ($pkg)")
            // Never leave a stale cover in the background; the service shows a fresh one.
            if (!succeeded) finish()
        }
    }

    companion object {
        const val EXTRA_PACKAGE = "pkg"
    }
}
