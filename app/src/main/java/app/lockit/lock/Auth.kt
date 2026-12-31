package app.lockit.lock

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal

/** Fingerprint, face, or the phone's own PIN / pattern / password, via the system prompt. */
object Auth {
    fun hasScreenLock(context: Context): Boolean =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    fun prompt(
        activity: Activity,
        title: String,
        subtitle: String?,
        onSuccess: () -> Unit,
        onFail: (code: Int, message: String) -> Unit,
    ): CancellationSignal {
        val signal = CancellationSignal()
        val builder = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setAllowedAuthenticators(Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL)
            .setConfirmationRequired(false)
        if (subtitle != null) builder.setSubtitle(subtitle)
        try {
            builder.build().authenticate(
            signal,
            activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onFail(errorCode, errString.toString())
            },
        )
        } catch (e: RuntimeException) {
            android.util.Log.e("Lockit", "Biometric prompt failed", e)
            onFail(BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE, "Couldn't show the unlock prompt: ${e.message ?: e.javaClass.simpleName}")
        }
        return signal
    }
}
