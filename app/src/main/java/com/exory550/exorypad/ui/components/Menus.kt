package com.exory550.exorypad.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.exory550.exorypad.R

@Composable
fun NoteListMenu(
    showMenu: Boolean,
    onDismiss: () -> Unit,
    onMoreClick: () -> Unit,
    onImportClick: () -> Unit,
    onImportAllClick: () -> Unit,
    onExportAllClick: () -> Unit
) {
    Box {
        MoreButton(onMoreClick)
        DropdownMenu(expanded = showMenu, onDismissRequest = onDismiss) {
            MenuItem(R.string.import_notes, onImportClick)
            MenuItem(R.string.export_all_notes, onExportAllClick)
            MenuItem(R.string.import_all_notes, onImportAllClick)
        }
    }
}

@Composable
fun NoteViewEditMenu(
    showMenu: Boolean = false,
    onDismiss: () -> Unit = {},
    onMoreClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    onPrintClick: () -> Unit = {},
    onLabelClick: () -> Unit = {},
    onAddImageClick: () -> Unit = {},
    onRecordAudioClick: () -> Unit = {},
    onSetReminderClick: () -> Unit = {},
    archiveTextRes: Int? = null,
    onArchiveClick: () -> Unit = {},
    canRecordAudio: Boolean = true,
    pinTextRes: Int? = null,
    onPinClick: () -> Unit = {},
    onColorClick: () -> Unit = {},
    checklistTextRes: Int? = null,
    onChecklistClick: () -> Unit = {}
) {
    Box {
        MoreButton(onMoreClick)
        DropdownMenu(expanded = showMenu, onDismissRequest = onDismiss) {
            if (pinTextRes != null) MenuItem(pinTextRes, onPinClick)
            if (archiveTextRes != null) MenuItem(archiveTextRes, onArchiveClick)
            if (checklistTextRes != null) MenuItem(checklistTextRes, onChecklistClick)
            MenuItem(R.string.action_color, onColorClick)
            MenuItem(R.string.action_add_image, onAddImageClick)
            if (canRecordAudio) MenuItem(R.string.action_record_audio, onRecordAudioClick)
            MenuItem(R.string.action_label, onLabelClick)
            MenuItem(R.string.action_set_reminder, onSetReminderClick)
            MenuItem(R.string.action_share, onShareClick)
            MenuItem(R.string.action_export, onExportClick)
            MenuItem(R.string.action_print, onPrintClick)
        }
    }
}

@Composable
fun StandaloneEditorMenu(
    showMenu: Boolean = false,
    onDismiss: () -> Unit,
    onMoreClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onLabelClick: () -> Unit = {},
    onAddImageClick: () -> Unit = {},
    onRecordAudioClick: () -> Unit = {},
    onSetReminderClick: () -> Unit = {}
) {
    Box {
        MoreButton(onMoreClick)
        DropdownMenu(expanded = showMenu, onDismissRequest = onDismiss) {
            MenuItem(R.string.action_label, onLabelClick)
            MenuItem(R.string.action_set_reminder, onSetReminderClick)
            MenuItem(R.string.action_share, onShareClick)
        }
    }
}

@Composable
fun MenuItem(
    @StringRes stringRes: Int,
    onClick: () -> Unit
) {
    DropdownMenuItem(onClick = onClick) {
        Text(text = stringResource(id = stringRes))
    }
}
