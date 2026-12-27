package com.exory550.exorypad.ui.routes

import android.app.Activity
import java.util.Locale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Divider
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.exory550.exorypad.ui.components.ConfirmPasswordDialog
import com.exory550.exorypad.ui.components.DialogButton
import com.exory550.exorypad.ui.components.NewPasswordDialog
import com.exory550.exorypad.utils.AppLock
import com.exory550.exorypad.utils.Language
import androidx.annotation.ArrayRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.exory550.exorypad.R
import com.exory550.exorypad.model.Prefs
import com.exory550.exorypad.viewmodel.ExorypadViewModel
import de.schnettler.datastore.compose.material.PreferenceScreen
import de.schnettler.datastore.compose.material.model.Preference.PreferenceItem.ListPreference
import de.schnettler.datastore.compose.material.model.Preference.PreferenceItem.SwitchPreference
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterialApi::class, ExperimentalComposeUiApi::class)
@Composable
fun SettingsDialog(onDismiss: () -> Unit, onAboutClick: () -> Unit) {
    // Read outside the Dialog, where the context is still the activity.
    val activity = LocalContext.current as Activity
    var lockEnabled by remember { mutableStateOf(AppLock.isEnabled(activity)) }
    var biometric by remember { mutableStateOf(AppLock.isBiometricEnabled(activity)) }
    var blockScreenshots by remember { mutableStateOf(AppLock.isScreenshotBlocked(activity)) }
    var showNewPassword by remember { mutableStateOf(false) }
    var onPasswordConfirmed by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showLanguages by remember { mutableStateOf(false) }

    val languageName: @Composable (String) -> String = { tag ->
        if (tag.isEmpty()) {
            stringResource(R.string.language_system)
        } else {
            val locale = Locale.forLanguageTag(tag)
            locale.getDisplayName(locale).replaceFirstChar { it.uppercase(locale) }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.medium) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // Bounded height: the preference list scrolls by itself inside this column.
                Box(modifier = Modifier.heightIn(max = 360.dp)) { ExorypadPreferenceScreen() }
                Divider()

                val current = Language.current(activity).substringBefore(",")
                SettingsRow(stringResource(R.string.settings_language), languageName(current)) {
                    showLanguages = true
                }
                SettingsSwitch(stringResource(R.string.settings_app_lock), lockEnabled) { enable ->
                    if (enable) {
                        showNewPassword = true
                    } else {
                        onPasswordConfirmed = {
                            AppLock.disable(activity)
                            AppLock.applyWindowPrivacy(activity)
                            lockEnabled = false
                        }
                    }
                }
                if (lockEnabled) {
                    if (AppLock.isBiometricAvailable(activity)) {
                        SettingsSwitch(stringResource(R.string.lock_use_biometric), biometric) {
                            AppLock.setBiometricEnabled(activity, it)
                            biometric = it
                        }
                    }
                    SettingsRow(stringResource(R.string.lock_change_password)) {
                        onPasswordConfirmed = { showNewPassword = true }
                    }
                }
                SettingsSwitch(stringResource(R.string.settings_block_screenshots), blockScreenshots) {
                    AppLock.setScreenshotBlocked(activity, it)
                    blockScreenshots = it
                }
                SettingsRow(stringResource(R.string.dialog_about_title), onClick = onAboutClick)
            }
        }
    }

    if (showNewPassword) {
        NewPasswordDialog(
            onConfirm = {
                showNewPassword = false
                AppLock.enable(activity, it)
                AppLock.applyWindowPrivacy(activity)
                lockEnabled = true
                biometric = AppLock.isBiometricEnabled(activity)
            },
            onDismiss = { showNewPassword = false }
        )
    }

    onPasswordConfirmed?.let { action ->
        ConfirmPasswordDialog(
            onConfirmed = {
                onPasswordConfirmed = null
                action()
            },
            onDismiss = { onPasswordConfirmed = null }
        )
    }

    if (showLanguages) {
        AlertDialog(
            onDismissRequest = { showLanguages = false },
            title = { Text(stringResource(R.string.settings_language)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    (listOf("") + Language.tags).forEach { tag ->
                        SettingsRow(languageName(tag)) {
                            showLanguages = false
                            Language.set(activity, tag)
                        }
                    }
                }
            },
            confirmButton = { DialogButton(onClick = { showLanguages = false }, id = R.string.action_cancel) }
        )
    }
}

@Composable
private fun SettingsRow(title: String, summary: String? = null, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text(title)
        if (summary != null) Text(summary, style = MaterialTheme.typography.caption)
    }
}

@Composable
private fun SettingsSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Text(title, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
@OptIn(ExperimentalMaterialApi::class, ExperimentalComposeUiApi::class)
fun ExorypadPreferenceScreen(
    vm: ExorypadViewModel = koinViewModel()
) {
    val markdown by vm.prefs.markdown.collectAsState()
    val directEdit by vm.prefs.directEdit.collectAsState()

    PreferenceScreen(
        items = listOf(
            ListPreference(
                request = Prefs.ColorScheme,
                title = stringResource(id = R.string.action_theme),
                singleLineTitle = false,
                entries = listPrefEntries(
                    keyRes = R.array.theme_list_values,
                    valueRes = R.array.theme_list
                ),
            ),
            ListPreference(
                request = Prefs.FontType,
                title = stringResource(id = R.string.pref_title_font_type),
                singleLineTitle = false,
                entries = listPrefEntries(
                    keyRes = R.array.font_type_list_values,
                    valueRes = R.array.font_type_list
                ),
            ),
            ListPreference(
                request = Prefs.FontSize,
                title = stringResource(id = R.string.action_font_size),
                singleLineTitle = false,
                entries = listPrefEntries(
                    keyRes = R.array.font_size_list_values,
                    valueRes = R.array.font_size_list
                ),
            ),
            ListPreference(
                request = Prefs.SortBy,
                title = stringResource(id = R.string.action_sort_by),
                singleLineTitle = false,
                entries = listPrefEntries(
                    keyRes = R.array.sort_by_list_values,
                    valueRes = R.array.sort_by_list
                ),
            ),
            ListPreference(
                request = Prefs.ExportFilename,
                title = stringResource(id = R.string.action_export_filename),
                singleLineTitle = false,
                entries = listPrefEntries(
                    keyRes = R.array.exported_filename_list_values,
                    valueRes = R.array.exported_filename_list
                ),
            ),
            SwitchPreference(
                request = Prefs.ShowDialogs,
                title = stringResource(id = R.string.pref_title_show_dialogs),
                singleLineTitle = false
            ),
            SwitchPreference(
                request = Prefs.ShowDate,
                title = stringResource(id = R.string.pref_title_show_date),
                singleLineTitle = false
            ),
            SwitchPreference(
                request = Prefs.DirectEdit,
                title = stringResource(id = R.string.pref_title_direct_edit),
                singleLineTitle = false,
                enabled = !markdown
            ),
            SwitchPreference(
                request = Prefs.Markdown,
                title = stringResource(id = R.string.pref_title_markdown),
                singleLineTitle = false,
                enabled = !directEdit
            ),
            SwitchPreference(
                request = Prefs.RtlSupport,
                title = stringResource(id = R.string.rtl_layout),
                singleLineTitle = false
            )
        ),
        contentPadding = PaddingValues(8.dp),
        dataStoreManager = vm.dataStoreManager
    )
}

@ReadOnlyComposable
@Composable
private fun listPrefEntries(
    @ArrayRes keyRes: Int,
    @ArrayRes valueRes: Int
): Map<String, String> {
    val keys = stringArrayResource(id = keyRes)
    val values = stringArrayResource(id = valueRes)

    if(keys.size != values.size) {
        throw RuntimeException("Keys and values are not the same size")
    }

    val map = mutableMapOf<String, String>()
    for(i in keys.indices) {
        map[keys[i]] = values[i]
    }

    return map.toMutableMap()
}
