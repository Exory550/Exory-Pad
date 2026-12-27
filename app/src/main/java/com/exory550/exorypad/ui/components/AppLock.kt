package com.exory550.exorypad.ui.components

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Button
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.exory550.exorypad.R

/**
 * Screen lock for the app using the phone's fingerprint, face, PIN or pattern.
 * It hides notes from someone holding the unlocked phone; it does not encrypt them.
 */
object AppLock {
    /** Time away (app switch, file or photo picker) before the lock comes back. */
    private const val GRACE_MILLIS = 30_000L

    var locked by mutableStateOf(true)
    private var stoppedAt = 0L

    private fun store(context: Context) = context.getSharedPreferences("lock", Context.MODE_PRIVATE)

    fun isEnabled(context: Context) = store(context).getBoolean("enabled", false)

    fun setEnabled(activity: Activity, enabled: Boolean) {
        store(activity).edit().putBoolean("enabled", enabled).apply()
        locked = false
        secureWindow(activity, enabled)
    }

    fun isDeviceSecure(context: Context) =
        (context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isKeyguardSecure

    /** Also keeps note contents out of the recent apps screen and screenshots. */
    fun secureWindow(activity: Activity, secure: Boolean) {
        if (secure) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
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
}

/** Returns a function that asks for the screen lock and calls [onSuccess] when it is confirmed. */
@Composable
fun rememberAuthenticator(onSuccess: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) onSuccess()
    }
    val title = stringResource(R.string.lock_prompt)

    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val builder = BiometricPrompt.Builder(context).setTitle(title)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }
            builder.build().authenticate(
                CancellationSignal(),
                context.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onSuccess()
                    }
                }
            )
        } else {
            val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            @Suppress("DEPRECATION")
            keyguard.createConfirmDeviceCredentialIntent(title, null)?.let { launcher.launch(it) }
        }
    }
}

/** A full screen dialog above everything else, so the app underneath keeps its state. */
@Composable
fun LockScreen() {
    val context = LocalContext.current
    val authenticate = rememberAuthenticator { AppLock.locked = false }

    LaunchedEffect(Unit) {
        // Never lock the owner out if the phone's screen lock has been removed.
        if (AppLock.isDeviceSecure(context)) authenticate() else AppLock.locked = false
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false)
    ) {
        BackHandler { (context as? Activity)?.moveTaskToBack(true) }
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colors.surface) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null)
                Text(stringResource(R.string.app_name), modifier = Modifier.padding(16.dp))
                Button(onClick = authenticate) { Text(stringResource(R.string.action_unlock)) }
            }
        }
    }
}
