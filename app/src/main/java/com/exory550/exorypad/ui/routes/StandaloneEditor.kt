package com.exory550.exorypad.ui.routes

import com.exory550.exorypad.ui.components.SystemBarsBox
import androidx.activity.compose.BackHandler
import androidx.compose.material.Scaffold
import androidx.compose.material.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import com.exory550.exorypad.R
import com.exory550.exorypad.ui.components.AppBarText
import com.exory550.exorypad.ui.components.BackButton
import com.exory550.exorypad.ui.components.DeleteButton
import com.exory550.exorypad.ui.components.DeleteDialog
import com.exory550.exorypad.ui.components.ExorypadTheme
import com.exory550.exorypad.ui.components.SaveButton
import com.exory550.exorypad.ui.components.SaveDialog
import com.exory550.exorypad.ui.components.StandaloneEditorMenu
import com.exory550.exorypad.ui.components.LabelDialog
import com.exory550.exorypad.ui.components.ReminderDialog
import com.exory550.exorypad.utils.setReminder
import com.exory550.exorypad.utils.cancelReminder
import androidx.compose.ui.platform.LocalContext
import com.exory550.exorypad.ui.content.EditNoteContent
import com.exory550.exorypad.viewmodel.ExorypadViewModel
import org.koin.androidx.compose.koinViewModel
import java.util.Date

@Composable
fun StandaloneEditorRoute(
    initialText: String,
    onExit: () -> Unit
) {
    val vm: ExorypadViewModel = koinViewModel()
    val isLightTheme by vm.prefs.isLightTheme.collectAsState()
    val backgroundColorRes by vm.prefs.backgroundColorRes.collectAsState()
    val rtlLayout by vm.prefs.rtlLayout.collectAsState()

    ExorypadTheme(isLightTheme, backgroundColorRes, rtlLayout) {
        SystemBarsBox(backgroundColorRes) {
            StandaloneEditor(
                vm = vm,
                initialText = initialText,
                onExit = onExit
            )
        }
    }
}

@Composable
private fun StandaloneEditor(
    vm: ExorypadViewModel = koinViewModel(),
    initialText: String,
    onExit: () -> Unit
) {
    val isLightTheme by vm.prefs.isLightTheme.collectAsState()
    val backgroundColorRes by vm.prefs.backgroundColorRes.collectAsState()
    val primaryColorRes by vm.prefs.primaryColorRes.collectAsState()
    val textFontSize by vm.prefs.textFontSize.collectAsState()
    val fontFamily by vm.prefs.fontFamily.collectAsState()
    val showDialogs by vm.prefs.showDialogs.collectAsState()
    val rtlLayout by vm.prefs.rtlLayout.collectAsState()

    val initialTitle = if (initialText.contains("\n")) initialText.substringBefore("\n") else initialText
    val initialBody = if (initialText.contains("\n")) initialText.substringAfter("\n").trimStart() else ""

    var title: String by rememberSaveable { mutableStateOf(initialTitle) }
    var text: String by rememberSaveable { mutableStateOf(initialBody) }
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showMenu by rememberSaveable { mutableStateOf(false) }
    var showLabelDialog by rememberSaveable { mutableStateOf(false) }
    var showReminderDialog by rememberSaveable { mutableStateOf(false) }
    var noteLabel by rememberSaveable { mutableStateOf("") }

    val textStyle = TextStyle(
        color = colorResource(id = primaryColorRes),
        fontSize = textFontSize,
        fontFamily = fontFamily
    )

    val onSave = {
        val noteContent = if (title.isNotBlank() && text.isNotBlank()) "$title\n$text"
                         else if (title.isNotBlank()) title
                         else text
        vm.saveNote(-1L, noteContent) { onExit() }
    }

    val context = LocalContext.current
    val onDismiss = { showMenu = false }
    val onLabelClick: () -> Unit = { onDismiss(); showLabelDialog = true }
    val onSetReminderClick: () -> Unit = { onDismiss(); showReminderDialog = true }
    val onMoreClick = { showMenu = true }
    val onSaveClick: () -> Unit = {
        if (showDialogs) showSaveDialog = true else onSave()
    }
    val onDeleteClick: () -> Unit = {
        showDeleteDialog = true
    }
    val onShareClick: () -> Unit = {
        onDismiss()
        vm.shareNote(if (title.isNotBlank()) "$title\n$text" else text)
    }
    val onBack: () -> Unit = {
        if (text.isNotEmpty() || title.isNotEmpty()) onSaveClick() else onExit()
    }

    if (showDeleteDialog) {
        DeleteDialog(
            onConfirm = {
                showDeleteDialog = false
                onExit()
            },
            onDismiss = {
                showDeleteDialog = false
            }
        )
    }

    if (showSaveDialog) {
        SaveDialog(
            onConfirm = {
                showSaveDialog = false
                onSave()
            },
            onDiscard = {
                showSaveDialog = false
                onExit()
            },
            onDismiss = {
                showSaveDialog = false
            }
        )
    }

    if (showLabelDialog) {
        LabelDialog(
            currentLabel = noteLabel,
            onConfirm = { newLabel ->
                noteLabel = newLabel
                showLabelDialog = false
            },
            onDismiss = { showLabelDialog = false }
        )
    }

    if (showReminderDialog) {
        ReminderDialog(
            onConfirm = { time ->
                showReminderDialog = false
                context.setReminder(-1L, title, time)
                vm.showToast(R.string.reminder_set)
            },
            onCancel = {
                showReminderDialog = false
                vm.showToast(R.string.reminder_cancelled)
            },
            onDismiss = { showReminderDialog = false }
        )
    }

    BackHandler(onBack = onBack)

    Scaffold(
        backgroundColor = colorResource(id = backgroundColorRes),
        topBar = {
            TopAppBar(
                navigationIcon = { BackButton(onBack) },
                title = { AppBarText(stringResource(id = R.string.action_new)) },
                backgroundColor = colorResource(id = R.color.primary),
                actions = {
                    SaveButton(onSaveClick)
                    DeleteButton(onDeleteClick)
                    StandaloneEditorMenu(
                        showMenu = showMenu,
                        onDismiss = onDismiss,
                        onMoreClick = onMoreClick,
                        onLabelClick = onLabelClick,
                        onSetReminderClick = onSetReminderClick,
                        onShareClick = onShareClick
                    )
                }
            )
        },
        content = {
            EditNoteContent(
                text = text,
                title = title,
                baseTextStyle = textStyle,
                isLightTheme = isLightTheme,
                rtlLayout = rtlLayout,
                offset = null,
                date = Date(),
                onTextChanged = { text = it },
                onTitleChanged = { title = it }
            )
        }
    )
}
