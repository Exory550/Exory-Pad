package com.exory550.exorypad.ui.components

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.exory550.exorypad.R
import com.exory550.exorypad.utils.AppLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun showBiometricPrompt(context: Context, title: String, usePassword: String, onSuccess: () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return

    BiometricPrompt.Builder(context)
        .setTitle(title)
        .setNegativeButton(usePassword, context.mainExecutor) { _, _ -> }
        .build()
        .authenticate(
            CancellationSignal(),
            context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            }
        )
}

@Composable
private fun PasswordField(value: String, label: Int, onValueChange: (String) -> Unit, onDone: () -> Unit = {}) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

/** A full screen dialog above everything else, so the app underneath keeps its state. */
@Composable
fun LockScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    var checking by remember { mutableStateOf(false) }
    val title = stringResource(R.string.lock_prompt)
    val usePassword = stringResource(R.string.lock_use_password)
    val biometric = remember { AppLock.isBiometricEnabled(context) }
    val askBiometric = { showBiometricPrompt(context, title, usePassword) { AppLock.locked = false } }

    val unlock: () -> Unit = {
        if (!checking && password.isNotEmpty()) {
            checking = true
            scope.launch {
                val result = withContext(Dispatchers.Default) { AppLock.check(context, password) }
                checking = false
                password = ""
                when (result) {
                    AppLock.Result.Ok -> AppLock.locked = false
                    AppLock.Result.Wrong -> error = R.string.lock_wrong_password
                    AppLock.Result.Wait -> error = R.string.lock_wait
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (biometric) askBiometric()
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false)
    ) {
        BackHandler { (context as? Activity)?.moveTaskToBack(true) }
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colors.surface) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null)
                Text(stringResource(R.string.app_name), modifier = Modifier.padding(16.dp))
                PasswordField(password, R.string.lock_password, { password = it; error = null }, unlock)
                error?.let { Text(stringResource(it), color = MaterialTheme.colors.error) }
                Button(onClick = unlock, enabled = !checking, modifier = Modifier.padding(top = 8.dp)) {
                    Text(stringResource(R.string.action_unlock))
                }
                if (biometric) {
                    TextButton(onClick = askBiometric) { Text(stringResource(R.string.lock_use_biometric)) }
                }
            }
        }
    }
}

/** Asks for a new password twice. */
@Composable
fun NewPasswordDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lock_new_password)) },
        text = {
            Column {
                Text(stringResource(R.string.lock_no_recovery))
                PasswordField(password, R.string.lock_password, { password = it; error = null })
                PasswordField(repeated, R.string.lock_repeat_password, { repeated = it; error = null })
                error?.let { Text(stringResource(it), color = MaterialTheme.colors.error) }
            }
        },
        confirmButton = {
            DialogButton(
                onClick = {
                    when {
                        password.length < AppLock.MIN_LENGTH -> error = R.string.lock_too_short
                        password != repeated -> error = R.string.lock_mismatch
                        else -> onConfirm(password)
                    }
                },
                id = R.string.action_save
            )
        },
        dismissButton = { DialogButton(onClick = onDismiss, id = R.string.action_cancel) }
    )
}

/** Confirms the current password before the lock is changed or turned off. */
@Composable
fun ConfirmPasswordDialog(onConfirmed: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }

    val confirm: () -> Unit = {
        scope.launch {
            when (withContext(Dispatchers.Default) { AppLock.check(context, password) }) {
                AppLock.Result.Ok -> onConfirmed()
                AppLock.Result.Wrong -> error = R.string.lock_wrong_password
                AppLock.Result.Wait -> error = R.string.lock_wait
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lock_current_password)) },
        text = {
            Column {
                PasswordField(password, R.string.lock_password, { password = it; error = null }, confirm)
                error?.let { Text(stringResource(it), color = MaterialTheme.colors.error) }
            }
        },
        confirmButton = { DialogButton(onClick = confirm, id = R.string.action_unlock) },
        dismissButton = { DialogButton(onClick = onDismiss, id = R.string.action_cancel) }
    )
}
