package com.exory550.exorypad.ui.routes

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.ContentAlpha
import androidx.compose.material.RadioButton
import androidx.compose.material.TopAppBar
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.colorResource
import com.exory550.exorypad.ui.components.AppBarText
import com.exory550.exorypad.ui.components.BackButton
import de.schnettler.datastore.manager.PreferenceRequest
import kotlinx.coroutines.launch
import android.app.Activity
import java.util.Locale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.exory550.exorypad.R
import com.exory550.exorypad.model.Prefs
import com.exory550.exorypad.viewmodel.ExorypadViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsScreen(onBack: () -> Unit, onAboutClick: () -> Unit) {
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

    BackHandler(onBack = onBack)

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colors.background) {
        Column {
            TopAppBar(
                navigationIcon = { BackButton(onBack) },
                title = { AppBarText(stringResource(R.string.action_settings)) },
                backgroundColor = colorResource(id = R.color.primary)
            )
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                PreferenceRows()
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
private fun SettingsSwitch(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Text(title, modifier = Modifier.weight(1f).alpha(if (enabled) 1f else ContentAlpha.disabled))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun PreferenceRows(vm: ExorypadViewModel = koinViewModel()) {
    val markdown by vm.prefs.markdown.collectAsState()
    val directEdit by vm.prefs.directEdit.collectAsState()

    ListRow(vm, Prefs.ColorScheme, R.string.action_theme, listPrefEntries(R.array.theme_list_values, R.array.theme_list))
    ListRow(vm, Prefs.FontType, R.string.pref_title_font_type, listPrefEntries(R.array.font_type_list_values, R.array.font_type_list))
    ListRow(vm, Prefs.FontSize, R.string.action_font_size, listPrefEntries(R.array.font_size_list_values, R.array.font_size_list))
    ListRow(vm, Prefs.SortBy, R.string.action_sort_by, listPrefEntries(R.array.sort_by_list_values, R.array.sort_by_list))
    ListRow(vm, Prefs.ExportFilename, R.string.action_export_filename, listPrefEntries(R.array.exported_filename_list_values, R.array.exported_filename_list))
    SwitchRow(vm, Prefs.ShowDialogs, R.string.pref_title_show_dialogs)
    SwitchRow(vm, Prefs.ShowDate, R.string.pref_title_show_date)
    SwitchRow(vm, Prefs.DirectEdit, R.string.pref_title_direct_edit, enabled = !markdown)
    SwitchRow(vm, Prefs.Markdown, R.string.pref_title_markdown, enabled = !directEdit)
    SwitchRow(vm, Prefs.RtlSupport, R.string.rtl_layout)
}

@Composable
private fun ListRow(
    vm: ExorypadViewModel,
    request: PreferenceRequest<String>,
    @StringRes titleRes: Int,
    entries: Map<String, String>
) {
    val value by remember(request) { vm.dataStoreManager.getPreferenceFlow(request) }
        .collectAsState(request.defaultValue)
    val scope = rememberCoroutineScope()
    var showChoices by remember { mutableStateOf(false) }
    val title = stringResource(titleRes)

    SettingsRow(title, entries[value]) { showChoices = true }

    if (showChoices) {
        AlertDialog(
            onDismissRequest = { showChoices = false },
            title = { Text(title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    entries.forEach { (key, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showChoices = false
                                    scope.launch { vm.dataStoreManager.editPreference(request.key, key) }
                                }
                                .padding(vertical = 12.dp)
                        ) {
                            RadioButton(selected = key == value, onClick = null)
                            Text(label, modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                }
            },
            confirmButton = { DialogButton(onClick = { showChoices = false }, id = R.string.action_cancel) }
        )
    }
}

@Composable
private fun SwitchRow(
    vm: ExorypadViewModel,
    request: PreferenceRequest<Boolean>,
    @StringRes titleRes: Int,
    enabled: Boolean = true
) {
    val checked by remember(request) { vm.dataStoreManager.getPreferenceFlow(request) }
        .collectAsState(request.defaultValue)
    val scope = rememberCoroutineScope()

    SettingsSwitch(stringResource(titleRes), checked, enabled) {
        scope.launch { vm.dataStoreManager.editPreference(request.key, it) }
    }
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
