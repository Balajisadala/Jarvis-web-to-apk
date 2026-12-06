package com.example.util

import android.app.KeyguardManager
import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

data class LockSecurityStatus(
    val isKeyguardLocked: Boolean,
    val isDeviceSecure: Boolean,
    val canAuthenticateBiometricOrCredential: Boolean
)

object BiometricAuthHelper {

    fun inspectSecurityStatus(context: Context): LockSecurityStatus {
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLocked = keyguard?.isKeyguardLocked ?: false
        val isSecure = keyguard?.isDeviceSecure ?: false
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val canAuth = BiometricManager.from(context).canAuthenticate(authenticators) ==
            BiometricManager.BIOMETRIC_SUCCESS
        return LockSecurityStatus(
            isKeyguardLocked = isLocked,
            isDeviceSecure = isSecure,
            canAuthenticateBiometricOrCredential = canAuth
        )
    }

    fun authenticateForSensitiveAction(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onAuthenticated: () -> Unit,
        onError: (String) -> Unit
    ) {
        val status = inspectSecurityStatus(activity)
        if (!status.canAuthenticateBiometricOrCredential) {
            onError(
                "Android PIN, Pattern, Fingerprint, or Face lock is not configured on this device. Set a screen lock in Android Settings to unlock biometric protection."
            )
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onAuthenticated()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError(errString.toString())
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Authentication not recognized. Please try again.")
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()

        prompt.authenticate(promptInfo)
    }
}
