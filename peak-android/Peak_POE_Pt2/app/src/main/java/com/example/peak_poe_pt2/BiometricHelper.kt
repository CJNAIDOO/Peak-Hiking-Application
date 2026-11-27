package com.example.peak_poe_pt2

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

// What the device can do right now, so the UI can explain itself
// instead of showing a prompt that will immediately fail.
enum class BiometricStatus { AVAILABLE, NONE_ENROLLED, UNAVAILABLE }

// Code Attribution
// This class was taken from the official Android Developer documentation
// Link: https://developer.android.com/identity/sign-in/biometric-auth
// Google / Android Open Source Project
object BiometricHelper {

    // True once the user has unlocked during THIS app process.
    // Kept in memory on purpose (not SharedPreferences): a theme change or rotation
    // keeps the process alive, so no re-prompt; but a cold start or Android killing
    // the app in the background resets it to false, so the lock comes back.
    var sessionUnlocked = false

    // BIOMETRIC_WEAK accepts fingerprint AND face unlock. Many Android phones
    // (e.g. most Samsungs) register face unlock as "weak" (Class 2), so STRONG
    // alone would hide face unlock on those devices. We are gating a stored
    // session, not decrypting a key with a CryptoObject, so WEAK is the right level.
    private const val AUTHENTICATORS = BIOMETRIC_WEAK

    fun getStatus(context: Context): BiometricStatus =
        when (BiometricManager.from(context).canAuthenticate(AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NONE_ENROLLED
            else -> BiometricStatus.UNAVAILABLE
        }

    /*
        Shows the system biometric prompt.

        onSuccess   - fingerprint/face matched
        onNegative  - user tapped the negative button (e.g. "Use password instead")
        onFailed    - prompt closed without success. message is null when the user
                      simply dismissed it (back / tap outside), and holds the system's
                      text for real errors such as too many attempts (lockout).

        A single wrong scan does NOT land in any of these: the system prompt shows
        "Not recognised" itself and stays open for another try.
     */
    fun authenticate(
        fragment: Fragment,
        title: String,
        subtitle: String,
        negativeText: String,
        onSuccess: () -> Unit,
        onNegative: () -> Unit,
        onFailed: (message: String?) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(fragment.requireContext())

        val callback = object : BiometricPrompt.AuthenticationCallback() {

            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                when (errorCode) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON -> onNegative()
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED -> onFailed(null)
                    else -> onFailed(errString.toString())
                }
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            // Required whenever device PIN/pattern is NOT an allowed authenticator.
            // This is our hook for the "password fallback".
            .setNegativeButtonText(negativeText)
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build()

        BiometricPrompt(fragment, executor, callback).authenticate(promptInfo)
    }
}