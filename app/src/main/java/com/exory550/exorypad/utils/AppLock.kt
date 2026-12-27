package com.exory550.exorypad.utils

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.os.Build
import android.os.SystemClock
import android.util.Base64
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * App lock with its own password, optionally opened with biometrics.
 * Only a salted hash of the password is stored. It hides notes; it does not encrypt them.
 */
object AppLock {
    /** Time away (app switch, file or photo picker) before the lock comes back. */
    private const val GRACE_MILLIS = 30_000L
    private const val ITERATIONS = 100_000
    private const val MAX_ATTEMPTS = 5
    private const val RETRY_MILLIS = 30_000L
    const val MIN_LENGTH = 4

    enum class Result { Ok, Wrong, Wait }

    var locked by mutableStateOf(true)
    private var stoppedAt = 0L

    private fun store(context: Context) = context.getSharedPreferences("lock", Context.MODE_PRIVATE)

    fun isEnabled(context: Context) = store(context).run {
        getBoolean("enabled", false) && getString("hash", null) != null
    }

    fun enable(context: Context, password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        store(context).edit()
            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("hash", Base64.encodeToString(hash(password, salt), Base64.NO_WRAP))
            .putBoolean("enabled", true)
            .putInt("failures", 0)
            .apply()
        locked = false
    }

    fun disable(context: Context) {
        store(context).edit().clear().apply()
        locked = false
    }

    /** Slow on purpose: call it off the main thread. */
    fun check(context: Context, password: String): Result {
        val prefs = store(context)
        val now = System.currentTimeMillis()
        val blockedUntil = prefs.getLong("blockedUntil", 0)
        // A clock moved far back must not extend the wait.
        if (now < blockedUntil && blockedUntil - now <= RETRY_MILLIS) return Result.Wait

        val salt = Base64.decode(prefs.getString("salt", ""), Base64.NO_WRAP)
        val expected = Base64.decode(prefs.getString("hash", ""), Base64.NO_WRAP)
        if (MessageDigest.isEqual(expected, hash(password, salt))) {
            prefs.edit().putInt("failures", 0).apply()
            return Result.Ok
        }

        val failures = prefs.getInt("failures", 0) + 1
        prefs.edit()
            .putInt("failures", failures)
            .putLong("blockedUntil", if (failures >= MAX_ATTEMPTS) now + RETRY_MILLIS else 0)
            .apply()
        return Result.Wrong
    }

    private fun hash(password: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256))
            .encoded

    fun isBiometricAvailable(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
            val manager = context.getSystemService(BiometricManager::class.java)
            @Suppress("DEPRECATION")
            manager?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ->
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        else -> false
    }

    fun isBiometricEnabled(context: Context) =
        store(context).getBoolean("biometric", true) && isBiometricAvailable(context)

    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        store(context).edit().putBoolean("biometric", enabled).apply()
    }

    fun onStart() {
        if (stoppedAt > 0 && SystemClock.elapsedRealtime() - stoppedAt > GRACE_MILLIS) locked = true
    }

    fun onStop() {
        stoppedAt = SystemClock.elapsedRealtime()
    }

    fun onClose() {
        stoppedAt = 0L
        locked = true
    }

    private fun privacy(context: Context) = context.getSharedPreferences("privacy", Context.MODE_PRIVATE)

    fun isScreenshotBlocked(context: Context) = privacy(context).getBoolean("block_screenshots", false)

    fun setScreenshotBlocked(activity: Activity, blocked: Boolean) {
        privacy(activity).edit().putBoolean("block_screenshots", blocked).apply()
        applyWindowPrivacy(activity)
    }

    /** FLAG_SECURE blocks both screenshots and screen recording. */
    fun applyWindowPrivacy(activity: Activity) {
        if (isScreenshotBlocked(activity)) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.setRecentsScreenshotEnabled(!isEnabled(activity))
        }
    }
}
