package com.exory550.exorypad.ui.routes

import com.exory550.exorypad.ui.components.SystemBarsBox
import android.os.Build
import com.exory550.exorypad.utils.AppLock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import com.exory550.exorypad.utils.Checklist
import com.exory550.exorypad.ui.components.LockScreen
import com.exory550.exorypad.ui.components.ColorDialog
import com.exory550.exorypad.ui.components.noteColor
import com.exory550.exorypad.ui.components.LabelChip
import com.exory550.exorypad.ui.components.ChecklistView
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.runtime.produceState
import android.content.Context
import androidx.compose.runtime.SideEffect
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.exory550.exorypad.ui.components.AttachmentBar
import com.exory550.exorypad.ui.components.RecordAudioDialog
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.AlertDialog
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.rememberScaffoldState
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.runtime.rememberCoroutineScope
import com.exory550.exorypad.model.Folder
import com.exory550.exorypad.ui.components.DialogButton
import com.exory550.exorypad.ui.components.NavigationDrawer
import com.exory550.exorypad.ui.components.Section
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.Divider
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.Scaffold
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.exory550.exorypad.R
import com.exory550.exorypad.model.NavState
import com.exory550.exorypad.model.NavState.Edit
import com.exory550.exorypad.model.NavState.Empty
import com.exory550.exorypad.model.NavState.View
import com.exory550.exorypad.model.NoteMetadata
import com.exory550.exorypad.model.navStateSaver
import com.exory550.exorypad.ui.components.LabelDialog
import com.exory550.exorypad.ui.components.ReminderDialog
import com.exory550.exorypad.utils.setReminder
import com.exory550.exorypad.utils.cancelReminder
import com.exory550.exorypad.ui.components.AppBarText
import com.exory550.exorypad.ui.components.BackButton
import com.exory550.exorypad.ui.components.DeleteButton
import com.exory550.exorypad.ui.components.DeleteDialog
import com.exory550.exorypad.ui.components.EditButton
import com.exory550.exorypad.ui.components.ExportButton
import com.exory550.exorypad.ui.components.FirstRunDialog
import com.exory550.exorypad.ui.components.FirstViewDialog
import com.exory550.exorypad.ui.components.MultiSelectButton
import com.exory550.exorypad.ui.components.NoteListMenu
import com.exory550.exorypad.ui.components.NoteViewEditMenu
import com.exory550.exorypad.ui.components.ExorypadTheme
import com.exory550.exorypad.ui.components.SaveButton
import com.exory550.exorypad.ui.components.SaveDialog
import com.exory550.exorypad.ui.components.SearchNotesButton
import com.exory550.exorypad.ui.components.SearchTextField
import com.exory550.exorypad.ui.components.SelectAllButton
import com.exory550.exorypad.ui.content.EditNoteContent
import com.exory550.exorypad.ui.content.NoteListContent
import com.exory550.exorypad.ui.content.ViewNoteContent
import com.exory550.exorypad.viewmodel.ExorypadViewModel
import com.zachklipp.richtext.ui.printing.Printable
import com.zachklipp.richtext.ui.printing.rememberPrintableController
import org.koin.androidx.compose.koinViewModel

@Composable
fun ExorypadComposeAppRoute(
    restoredFromState: Boolean,
) {
    val vm: ExorypadViewModel = koinViewModel()
    val configuration = LocalConfiguration.current
    val isLightTheme by vm.prefs.isLightTheme.collectAsState()
    val backgroundColorRes by vm.prefs.backgroundColorRes.collectAsState()
    val rtlLayout by vm.prefs.rtlLayout.collectAsState()
    val draftId by vm.savedDraftId.collectAsState()

    LaunchedEffect(Unit) {
        vm.getSavedDraftId()
    }

    if (draftId == null) return

    ExorypadTheme(isLightTheme, backgroundColorRes, rtlLayout) {
        SystemBarsBox(backgroundColorRes) {
            ExorypadComposeApp(
                vm = vm,
                restoredFromState = restoredFromState,
                isMultiPane = configuration.screenWidthDp >= 600,
                initState = when (draftId) {
                    -1L -> Empty
                    else -> Edit(draftId)
                }
            )
            val context = LocalContext.current
            if (AppLock.locked && AppLock.isEnabled(context)) LockScreen()
        }
    }
}

@Composable
private fun ExorypadComposeApp(
    vm: ExorypadViewModel = koinViewModel(),
    restoredFromState: Boolean,
    isMultiPane: Boolean = false,
    initState: NavState = Empty
) {
    val notes by vm.noteMetadata.collectAsState(emptyList())
    val note by vm.noteState.collectAsState()
    val text by vm.text.collectAsState()
    val selectedNotes by vm.selectedNotesFlow.collectAsState(emptyMap())
    val foundNotes by vm.foundNotesFlow.collectAsState(emptyMap())

    val isLightTheme by vm.prefs.isLightTheme.collectAsState()
    val backgroundColorRes by vm.prefs.backgroundColorRes.collectAsState()
    val primaryColorRes by vm.prefs.primaryColorRes.collectAsState()
    val secondaryColorRes by vm.prefs.secondaryColorRes.collectAsState()
    val textFontSize by vm.prefs.textFontSize.collectAsState()
    val dateFontSize by vm.prefs.dateFontSize.collectAsState()
    val fontFamily by vm.prefs.fontFamily.collectAsState()
    val showDate by vm.prefs.showDate.collectAsState()
    val markdown by vm.prefs.markdown.collectAsState()
    val directEdit by vm.prefs.directEdit.collectAsState()
    val filenameFormat by vm.prefs.filenameFormat.collectAsState()
    val showDialogs by vm.prefs.showDialogs.collectAsState()
    val rtlLayout by vm.prefs.rtlLayout.collectAsState()
    val firstRunComplete by vm.prefs.firstRunComplete.collectAsState()
    val firstViewComplete by vm.prefs.firstViewComplete.collectAsState()
    val showDoubleTapMessage by vm.prefs.showDoubleTapMessage.collectAsState()

    var navState by rememberSaveable(saver = navStateSaver) { mutableStateOf(initState) }
    var shouldRestoreDraftId by remember { mutableStateOf(restoredFromState) }
    var isPrinting by remember { mutableStateOf(false) }
    var isSaveButton by rememberSaveable { mutableStateOf(false) }
    var onSaveComplete by remember { mutableStateOf({ _: Long -> }) }
    var multiSelectEnabled by rememberSaveable { mutableStateOf(false) }
    var searchNotesEnabled by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showMultiDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showFirstRunDialog by rememberSaveable { mutableStateOf(false) }
    var showFirstViewDialog by rememberSaveable { mutableStateOf(false) }
    var showMenu by rememberSaveable { mutableStateOf(false) }
    var showLabelDialog by rememberSaveable { mutableStateOf(false) }
    var showReminderDialog by rememberSaveable { mutableStateOf(false) }
    var editTitle by rememberSaveable { mutableStateOf("") }
    var section by rememberSaveable { mutableStateOf(Section.Notes) }
    var selectedLabel by rememberSaveable { mutableStateOf("") }
    var trashNoteId by rememberSaveable { mutableStateOf(-1L) }
    var showEmptyTrashDialog by rememberSaveable { mutableStateOf(false) }

    var showRecorder by remember { mutableStateOf(false) }
    var attachmentToRemove by rememberSaveable { mutableStateOf("") }

    val scaffoldState = rememberScaffoldState()
    val scope = rememberCoroutineScope()

    val visibleNotes = notes.filter {
        when {
            selectedLabel.isNotEmpty() -> it.folder == Folder.NOTES && it.label == selectedLabel
            section == Section.Notes -> it.folder == Folder.NOTES
            section == Section.Reminders -> it.folder == Folder.NOTES && it.reminderTime != null
            section == Section.Archive -> it.folder == Folder.ARCHIVE
            else -> it.folder == Folder.TRASH
        }
    }.sortedByDescending { it.pinned } // stable: keeps the chosen sort order within each group
    val usedLabels = notes.filter { it.folder != Folder.TRASH && it.label.isNotEmpty() }
        .map { it.label }.toSet()
    val isHome = section == Section.Notes && selectedLabel.isEmpty()

    val context = LocalContext.current
    val labelStore = remember { context.getSharedPreferences("labels", Context.MODE_PRIVATE) }
    var createdLabels by remember {
        mutableStateOf(labelStore.getStringSet("names", emptySet()).orEmpty().toSet())
    }
    val updateLabels: (Set<String>) -> Unit = {
        createdLabels = it
        labelStore.edit().putStringSet("names", it).apply()
    }
    val labels = (usedLabels + createdLabels).sortedBy { it.lowercase() }
    val viewStore = remember { context.getSharedPreferences("view", Context.MODE_PRIVATE) }
    var gridView by remember { mutableStateOf(viewStore.getBoolean("grid", false)) }
    var showColorDialog by rememberSaveable { mutableStateOf(false) }
    var showNewLabelDialog by rememberSaveable { mutableStateOf(false) }
    val printController = rememberPrintableController()
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val textStyle = TextStyle(
        color = colorResource(id = primaryColorRes),
        fontSize = textFontSize,
        fontFamily = fontFamily
    )
    val dateStyle = TextStyle(
        color = colorResource(id = secondaryColorRes),
        fontSize = dateFontSize,
        fontFamily = fontFamily
    )
    val printJobTitle = stringResource(
        id = R.string.document,
        stringResource(id = R.string.app_name)
    )

    var titleBar = ""
    var backButton: @Composable (() -> Unit)? = null
    var actions: @Composable RowScope.() -> Unit = {}
    val content: @Composable BoxScope.() -> Unit
    val (searchTerm, onSearchTermChanged) = rememberSaveable { mutableStateOf("") }

    val fullText: () -> String = {
        if (editTitle.isNotBlank()) "$editTitle\n$text" else text
    }

    val updateNavState: (id: Long) -> Unit = { id ->
        navState = if (directEdit || !isSaveButton) Empty else View(id)
    }
    val onSave: () -> Unit = {
        vm.saveNote(note.id, fullText(), onSuccess = onSaveComplete)
    }
    val onPrint: () -> Unit = {
        isPrinting = true
        printController.print(printJobTitle)
    }
    val onMultiDeleteClick = { showMultiDeleteDialog = true }
    val onDismiss = { showMenu = false }
    val onLabelClick: () -> Unit = { onDismiss(); showLabelDialog = true }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) showReminderDialog = true else vm.showToast(R.string.notification_permission_needed)
    }
    val onSetReminderClick: () -> Unit = {
        onDismiss()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            showReminderDialog = true
        }
    }
    val onMoreClick = { showMenu = true }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    // In the editor the keyboard closes first: the menu would otherwise shift as it comes and goes.
    val onEditorMoreClick = {
        keyboard?.hide()
        focusManager.clearFocus()
        showMenu = true
    }
    val onSaveClick: (
        fromSaveButton: Boolean,
        onComplete: (Long) -> Unit
    ) -> Unit = { fromSaveButton, onComplete ->
        isSaveButton = fromSaveButton
        onSaveComplete = onComplete
        when {
            (fullText().isNotEmpty() || note.hasAttachments) && fullText() == note.text -> {
                vm.discardDraft()
                onComplete(note.id)
            }
            showDialogs -> showSaveDialog = true
            else -> onSave()
        }
    }
    val onDeleteClick: () -> Unit = {
        showDeleteDialog = true
    }
    val currentText: () -> String = { if (navState is Edit) fullText() else note.text }
    val onAttached: (Long) -> Unit = { id ->
        val state = navState
        if (state is Edit && state.id != id) navState = Edit(id)
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.addImage(note.id, currentText(), uri, onAttached)
    }
    val audioPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) showRecorder = true else vm.showToast(R.string.audio_permission_needed)
    }
    val onAddImageClick: () -> Unit = {
        showMenu = false
        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val onRecordAudioClick: () -> Unit = {
        showMenu = false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            showRecorder = true
        } else {
            audioPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val onShareClick: (String) -> Unit = {
        onDismiss()
        vm.shareNote(it)
    }
    val onExportClick: (NoteMetadata, String) -> Unit = { metadata, exportedText ->
        onDismiss()
        vm.exportSingleNote(metadata, exportedText, filenameFormat)
    }
    val onPrintClick: () -> Unit = {
        onDismiss()
        vm.showToastIf(text.isEmpty(), R.string.empty_note) {
            when (navState) {
                is Edit -> vm.saveDraft { onPrint() }
                else -> onPrint()
            }
        }
    }
    val onBack = {
        when {
            multiSelectEnabled -> {
                multiSelectEnabled = false
                vm.clearSelectedNotes()
            }
            searchNotesEnabled -> {
                searchNotesEnabled = false
                vm.setAllNotesAsFound(notes)
                onSearchTermChanged("")
            }
            navState == Empty -> {
                section = Section.Notes
                selectedLabel = ""
            }
            navState is Edit && fullText().isNotEmpty() -> {
                onSaveClick(false, updateNavState)
            }
            else -> navState = Empty
        }
    }

    if (showDeleteDialog) {
        DeleteDialog(
            onConfirm = {
                showDeleteDialog = false
                val currentText = if (navState is Edit) fullText() else note.text
                vm.trashNote(note.id, currentText, note.date) { navState = Empty }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showMultiDeleteDialog) {
        DeleteDialog(
            isMultiple = selectedNotes.size > 1,
            onConfirm = {
                showMultiDeleteDialog = false
                val currentNoteDeleted = selectedNotes.getOrDefault(note.id, false)
                vm.deleteSelectedNotes {
                    if (currentNoteDeleted) navState = Empty
                }
            },
            onDismiss = { showMultiDeleteDialog = false }
        )
    }

    visibleNotes.find { section == Section.Trash && it.metadataId == trashNoteId }?.let { trashed ->
        AlertDialog(
            onDismissRequest = { trashNoteId = -1L },
            title = { Text(trashed.title) },
            text = { Text(stringResource(R.string.trash_note_message)) },
            confirmButton = {
                DialogButton(
                    onClick = {
                        trashNoteId = -1L
                        vm.moveToFolder(listOf(trashed), Folder.NOTES)
                    },
                    id = R.string.action_restore
                )
            },
            dismissButton = {
                DialogButton(
                    onClick = {
                        trashNoteId = -1L
                        vm.deleteNote(trashed.metadataId) {}
                    },
                    id = R.string.action_delete_forever
                )
            }
        )
    }

    if (showEmptyTrashDialog) {
        DeleteDialog(
            isMultiple = true,
            onConfirm = {
                showEmptyTrashDialog = false
                vm.selectAllNotes(visibleNotes)
                vm.deleteSelectedNotes {}
            },
            onDismiss = { showEmptyTrashDialog = false }
        )
    }

    if (showRecorder) {
        RecordAudioDialog(
            onSave = { name ->
                showRecorder = false
                vm.addAudio(note.id, currentText(), name, onAttached)
            },
            onError = {
                showRecorder = false
                vm.showToast(R.string.error_attachment)
            },
            onDismiss = { showRecorder = false }
        )
    }

    if (attachmentToRemove.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { attachmentToRemove = "" },
            title = { Text(stringResource(R.string.action_remove_attachment)) },
            text = { Text(stringResource(R.string.dialog_are_you_sure)) },
            confirmButton = {
                DialogButton(
                    onClick = {
                        vm.removeAttachment(note.id, attachmentToRemove)
                        attachmentToRemove = ""
                    },
                    id = R.string.action_delete
                )
            },
            dismissButton = {
                DialogButton(onClick = { attachmentToRemove = "" }, id = R.string.action_cancel)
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
                vm.showToast(R.string.changes_discarded)
                vm.discardDraft()
                onSaveComplete(note.id)
            },
            onDismiss = { showSaveDialog = false }
        )
    }

    if (showFirstRunDialog) {
        FirstRunDialog {
            showFirstRunDialog = false
            vm.firstRunComplete()
        }
    }

    if (showLabelDialog) {
        LabelDialog(
            currentLabel = note.label,
            labels = labels,
            onConfirm = { newLabel ->
                showLabelDialog = false
                if (newLabel.isNotBlank()) updateLabels(createdLabels + newLabel.trim())
                vm.saveNote(note.id, fullText(), label = newLabel.trim()) { vm.getNote(it) }
            },
            onDismiss = { showLabelDialog = false }
        )
    }

    if (showColorDialog) {
        ColorDialog(
            selected = note.metadata.color,
            isLightTheme = isLightTheme,
            onSelect = { color ->
                showColorDialog = false
                vm.setColor(note.id, currentText(), color, onAttached)
            },
            onDismiss = { showColorDialog = false }
        )
    }

    if (showNewLabelDialog) {
        LabelDialog(
            currentLabel = "",
            onConfirm = { newLabel ->
                showNewLabelDialog = false
                if (newLabel.isNotBlank()) updateLabels(createdLabels + newLabel.trim())
            },
            onDismiss = { showNewLabelDialog = false }
        )
    }

    if (showReminderDialog) {
        ReminderDialog(
            onConfirm = { time ->
                showReminderDialog = false
                val title = fullText().substringBefore("\n")
                vm.saveNote(note.id, fullText(), reminderTime = time) {
                    context.setReminder(it, title, time)
                    vm.getNote(it)
                    vm.showToast(R.string.reminder_set)
                }
            },
            onCancel = {
                showReminderDialog = false
                vm.cancelNoteReminder(note.id)
            },
            onDismiss = { showReminderDialog = false }
        )
    }

    if (showFirstViewDialog) {
        FirstViewDialog {
            showFirstViewDialog = false
            vm.firstViewComplete()
        }
    }

    LaunchedEffect(Unit) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            isPrinting = false
            vm.deleteDraft()
        }
    }

    LaunchedEffect(navState) {
        vm.setIsEditing(navState is Edit)
        if (navState !is Edit) vm.editorNoteId = null
    }

    LaunchedEffect(selectedNotes) {
        if (selectedNotes.filterValues { it }.isEmpty()) {
            multiSelectEnabled = false
        }
    }

    LaunchedEffect(shouldRestoreDraftId, navState, initState) {
        if (shouldRestoreDraftId
            && navState is Edit
            && initState is Edit
            && (navState as Edit).id == null) {
            navState = initState
            shouldRestoreDraftId = false
        }
    }

    BackHandler(
        enabled = multiSelectEnabled || navState != Empty || searchNotesEnabled || !isHome,
        onBack = onBack
    )

    BackHandler(enabled = scaffoldState.drawerState.isOpen) {
        scope.launch { scaffoldState.drawerState.close() }
    }

    val useGrid = gridView && !isMultiPane
    val previews by produceState(emptyMap<Long, String>(), useGrid, visibleNotes) {
        if (useGrid) value = vm.getPreviews(visibleNotes)
    }

    @Composable
    fun NoteListContentShared() = NoteListContent(
        notes = visibleNotes,
        gridView = useGrid,
        previews = previews,
        isLightTheme = isLightTheme,
        selectedNotes = selectedNotes,
        foundNotes = foundNotes,
        textStyle = textStyle,
        dateStyle = dateStyle,
        showDate = showDate,
        rtlLayout = rtlLayout,
        onNoteLongClick = { id ->
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            multiSelectEnabled = true
            vm.toggleSelectedNote(id)
        }
    ) { id ->
        if (section == Section.Trash && !multiSelectEnabled) {
            trashNoteId = id
            return@NoteListContent
        }
        val updateNavStateNoteList = {
            navState = if (directEdit) Edit(id) else View(id)
        }
        val handleMultiPaneNav = {
            when {
                id != note.id -> vm.clearNote()
                directEdit -> vm.getNote(id)
            }
            updateNavStateNoteList()
        }
        when {
            multiSelectEnabled -> vm.toggleSelectedNote(id)
            isMultiPane -> {
                if (navState is Edit && fullText().isNotEmpty()) {
                    onSaveClick(false) { handleMultiPaneNav() }
                } else {
                    handleMultiPaneNav()
                }
            }
            else -> updateNavStateNoteList()
        }
    }

    when (val state = navState) {

        Empty -> {
            LaunchedEffect(Unit) {
                vm.clearNote()
                editTitle = ""
                if (!firstRunComplete) showFirstRunDialog = true
            }

            vm.registerKeyboardShortcuts(
                KeyEvent.KEYCODE_N to {
                    vm.clearSelectedNotes()
                    navState = Edit()
                }
            )

            if (!multiSelectEnabled) {
                titleBar = when {
                    selectedLabel.isNotEmpty() -> selectedLabel
                    section == Section.Reminders -> stringResource(R.string.drawer_reminders)
                    section == Section.Archive -> stringResource(R.string.drawer_archive)
                    section == Section.Trash -> stringResource(R.string.drawer_trash)
                    else -> stringResource(R.string.app_name)
                }
                backButton = {
                    IconButton(onClick = { scope.launch { scaffoldState.drawerState.open() } }) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = stringResource(R.string.drawer_open),
                            tint = Color.White
                        )
                    }
                }
                actions = {
                    SearchNotesButton {
                        vm.showToastIf(visibleNotes.isEmpty(), R.string.no_notes_to_search) {
                            searchNotesEnabled = true
                            onSearchTermChanged("")
                        }
                    }
                    MultiSelectButton {
                        vm.showToastIf(visibleNotes.isEmpty(), R.string.no_notes_to_select) {
                            multiSelectEnabled = true
                        }
                    }
                    if (section == Section.Trash && visibleNotes.isNotEmpty()) {
                        IconButton(onClick = { showEmptyTrashDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteForever,
                                contentDescription = stringResource(R.string.action_empty_trash),
                                tint = Color.White
                            )
                        }
                    }
                    if (!isMultiPane) {
                        IconButton(onClick = {
                            gridView = !gridView
                            viewStore.edit().putBoolean("grid", gridView).apply()
                        }) {
                            Icon(
                                imageVector = if (gridView) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
                                contentDescription = stringResource(
                                    if (gridView) R.string.action_list_view else R.string.action_grid_view
                                ),
                                tint = Color.White
                            )
                        }
                    }
                    NoteListMenu(
                        showMenu = showMenu,
                        onDismiss = onDismiss,
                        onMoreClick = onMoreClick,
                        onImportClick = {
                            onDismiss()
                            vm.importNotes()
                        },
                        onImportAllClick = {
                            onDismiss()
                            vm.importAllNotes()
                        },
                        onExportAllClick = {
                            onDismiss()
                            vm.exportAllNotes()
                        }
                    )
                }
            }

            if (!searchNotesEnabled) {
                vm.setAllNotesAsFound(notes)
            }

            content = {
                if (isMultiPane) EmptyDetails() else NoteListContentShared()
            }
        }

        is View -> {
            LaunchedEffect(state.id) {
                vm.getNote(state.id)
                if (!firstViewComplete) showFirstViewDialog = true
            }

            vm.registerKeyboardShortcuts(
                KeyEvent.KEYCODE_E to { navState = Edit(state.id) },
                KeyEvent.KEYCODE_D to onDeleteClick,
                KeyEvent.KEYCODE_H to { onShareClick(note.text) }
            )

            if (!multiSelectEnabled) {
                titleBar = note.title
                backButton = { BackButton(onBack) }
                actions = {
                    EditButton { navState = Edit(state.id) }
                    DeleteButton(onDeleteClick)
                    NoteViewEditMenu(
                        showMenu = showMenu,
                        onDismiss = onDismiss,
                        onMoreClick = onMoreClick,
                        archiveTextRes = when {
                            note.id == -1L -> null
                            note.metadata.folder == Folder.ARCHIVE -> R.string.action_unarchive
                            else -> R.string.action_archive
                        },
                        onArchiveClick = {
                            onDismiss()
                            val target = if (note.metadata.folder == Folder.ARCHIVE) Folder.NOTES else Folder.ARCHIVE
                            val metadata = note.metadata
                            if (navState is Edit && fullText().isNotBlank()) {
                                vm.saveNote(note.id, fullText()) {
                                    vm.moveToFolder(listOf(metadata), target) { navState = Empty }
                                }
                            } else {
                                vm.moveToFolder(listOf(metadata), target) { navState = Empty }
                            }
                        },
                        onLabelClick = onLabelClick,
                        onAddImageClick = onAddImageClick,
                        onRecordAudioClick = onRecordAudioClick,
                        canRecordAudio = note.audioPath.isEmpty(),
                        onColorClick = { onDismiss(); showColorDialog = true },
                        pinTextRes = when {
                            note.id == -1L -> null
                            note.metadata.pinned != 0L -> R.string.action_unpin
                            else -> R.string.action_pin
                        },
                        onPinClick = {
                            onDismiss()
                            vm.setPinned(listOf(note.id), note.metadata.pinned == 0L)
                        },
                        onSetReminderClick = onSetReminderClick,
                        onShareClick = { onShareClick(note.text) },
                        onExportClick = { onExportClick(note.metadata, note.text) },
                        onPrintClick = onPrintClick
                    )
                }
            }

            if (searchNotesEnabled) searchNotesEnabled = false

            content = {
                val untitled = Checklist.isItem(note.text)
                val viewTitle = if (untitled) "" else note.text.substringBefore("\n")
                val viewBody = if (untitled) note.text else note.text.substringAfter("\n", "").trimStart()

                Printable(printController) {
                    if (Checklist.isChecklist(viewBody)) {
                        ChecklistView(
                            title = viewTitle,
                            body = viewBody,
                            textStyle = textStyle,
                            onBodyChanged = {
                                vm.updateText(note.id, if (viewTitle.isBlank()) it else "$viewTitle\n$it")
                            },
                            onEdit = { navState = Edit(note.id) }
                        )
                    } else ViewNoteContent(
                        text = viewBody,
                        title = viewTitle,
                        baseTextStyle = textStyle,
                        markdown = markdown,
                        rtlLayout = rtlLayout,
                        isPrinting = isPrinting,
                        showDoubleTapMessage = showDoubleTapMessage,
                        doubleTapMessageShown = vm::doubleTapMessageShown
                    ) { offset -> navState = Edit(note.id, offset) }
                }
            }
        }

        is Edit -> {
            LaunchedEffect(state.id) {
                vm.getNote(state.id)
            }

            LaunchedEffect(note.id) {
                // Autosave gives a new note its id while it is being typed: don't reload then.
                if (note.id != vm.editorNoteId) {
                    val content = note.draftText.ifEmpty { note.text }
                    if (Checklist.isItem(content)) {
                        editTitle = ""
                        vm.setText(content)
                    } else {
                        editTitle = content.substringBefore("\n")
                        vm.setText(if (content.contains("\n")) content.substringAfter("\n").trimStart() else "")
                    }
                    vm.editorNoteId = note.id
                }
            }

            SideEffect { vm.editorTitle = editTitle }

            vm.registerKeyboardShortcuts(
                KeyEvent.KEYCODE_S to { vm.saveNote(note.id, fullText()) { vm.getNote(it) } },
                KeyEvent.KEYCODE_D to onDeleteClick,
                KeyEvent.KEYCODE_H to { onShareClick(fullText()) }
            )

            if (!multiSelectEnabled) {
                titleBar = editTitle.ifEmpty { stringResource(id = R.string.action_new) }
                backButton = { BackButton(onBack) }
                actions = {
                    SaveButton { onSaveClick(true, updateNavState) }
                    DeleteButton(onDeleteClick)
                    NoteViewEditMenu(
                        showMenu = showMenu,
                        onDismiss = onDismiss,
                        onMoreClick = onEditorMoreClick,
                        archiveTextRes = when {
                            note.id == -1L -> null
                            note.metadata.folder == Folder.ARCHIVE -> R.string.action_unarchive
                            else -> R.string.action_archive
                        },
                        onArchiveClick = {
                            onDismiss()
                            val target = if (note.metadata.folder == Folder.ARCHIVE) Folder.NOTES else Folder.ARCHIVE
                            val metadata = note.metadata
                            if (navState is Edit && fullText().isNotBlank()) {
                                vm.saveNote(note.id, fullText()) {
                                    vm.moveToFolder(listOf(metadata), target) { navState = Empty }
                                }
                            } else {
                                vm.moveToFolder(listOf(metadata), target) { navState = Empty }
                            }
                        },
                        onLabelClick = onLabelClick,
                        onAddImageClick = onAddImageClick,
                        onRecordAudioClick = onRecordAudioClick,
                        canRecordAudio = note.audioPath.isEmpty(),
                        onColorClick = { onDismiss(); showColorDialog = true },
                        checklistTextRes = if (Checklist.isChecklist(text)) R.string.action_plain_text else R.string.action_checklist,
                        onChecklistClick = {
                            onDismiss()
                            vm.setText(Checklist.toggle(text))
                        },
                        pinTextRes = when {
                            note.id == -1L -> null
                            note.metadata.pinned != 0L -> R.string.action_unpin
                            else -> R.string.action_pin
                        },
                        onPinClick = {
                            onDismiss()
                            vm.setPinned(listOf(note.id), note.metadata.pinned == 0L)
                        },
                        onSetReminderClick = onSetReminderClick,
                        onShareClick = { onShareClick(fullText()) },
                        onExportClick = { onExportClick(note.metadata.copy(title = editTitle), fullText()) },
                        onPrintClick = onPrintClick
                    )
                }
            }

            if (searchNotesEnabled) searchNotesEnabled = false

            content = {
                Printable(printController) {
                    EditNoteContent(
                        text = text,
                        title = editTitle,
                        baseTextStyle = textStyle,
                        isLightTheme = isLightTheme,
                        isPrinting = isPrinting,
                        waitForAnimation = note.id == -1L || directEdit,
                        rtlLayout = rtlLayout,
                        date = note.date,
                        onTextChanged = vm::setText,
                        onTitleChanged = { editTitle = it },
                        offset = state.offset
                    )
                }
            }
        }
    }

    if (multiSelectEnabled) {
        titleBar = selectedNotes.size.toString()
        backButton = { BackButton(onBack) }
        actions = {
            val selected = visibleNotes.filter { selectedNotes.getOrDefault(it.metadataId, false) }
            SelectAllButton { vm.selectAllNotes(visibleNotes) }
            if (section == Section.Trash) {
                IconButton(onClick = { vm.moveToFolder(selected, Folder.NOTES) }) {
                    Icon(
                        imageVector = Icons.Filled.RestoreFromTrash,
                        contentDescription = stringResource(R.string.action_restore),
                        tint = Color.White
                    )
                }
                DeleteButton {
                    vm.showToastIf(selectedNotes.isEmpty(), R.string.no_notes_to_delete, onMultiDeleteClick)
                }
            } else {
                val inArchive = section == Section.Archive
                val allPinned = selected.isNotEmpty() && selected.all { it.pinned != 0L }
                IconButton(onClick = { vm.setPinned(selected.map { it.metadataId }, !allPinned) }) {
                    Icon(
                        imageVector = if (allPinned) Icons.Outlined.PushPin else Icons.Filled.PushPin,
                        contentDescription = stringResource(
                            if (allPinned) R.string.action_unpin else R.string.action_pin
                        ),
                        tint = Color.White
                    )
                }
                IconButton(onClick = {
                    vm.moveToFolder(selected, if (inArchive) Folder.NOTES else Folder.ARCHIVE)
                }) {
                    Icon(
                        imageVector = if (inArchive) Icons.Filled.Unarchive else Icons.Filled.Archive,
                        contentDescription = stringResource(
                            if (inArchive) R.string.action_unarchive else R.string.action_archive
                        ),
                        tint = Color.White
                    )
                }
                ExportButton {
                    vm.showToastIf(selectedNotes.isEmpty(), R.string.no_notes_to_export) {
                        vm.exportNotes(visibleNotes, filenameFormat)
                    }
                }
                DeleteButton {
                    val currentNoteSelected = selected.any { it.metadataId == note.id }
                    vm.moveToFolder(selected, Folder.TRASH) {
                        if (currentNoteSelected) navState = Empty
                    }
                }
            }
        }
    }

    if (searchNotesEnabled) {
        titleBar = ""
        backButton = { BackButton(onBack) }
        actions = { SearchTextField(searchTerm, onSearchTermChanged) }
        vm.setSomeNotesAsNotFound(visibleNotes, searchTerm)
    }

    val drawerAvailable = navState == Empty && !multiSelectEnabled && !searchNotesEnabled
    val closeDrawer: () -> Unit = { scope.launch { scaffoldState.drawerState.close() } }
    val drawer: @Composable ColumnScope.() -> Unit = {
        NavigationDrawer(
            section = section,
            labels = labels,
            usedLabels = usedLabels,
            selectedLabel = selectedLabel,
            onNewLabelClick = { showNewLabelDialog = true },
            onDeleteLabelClick = {
                updateLabels(createdLabels - it)
                if (selectedLabel == it) selectedLabel = ""
            },
            onSectionClick = {
                section = it
                selectedLabel = ""
                closeDrawer()
            },
            onLabelClick = {
                section = Section.Notes
                selectedLabel = it
                closeDrawer()
            },
            onSettingsClick = {
                closeDrawer()
                showSettingsDialog = true
            }
        )
    }

    @Composable
    fun AttachmentsForCurrentNote() {
        if (navState != Empty) {
            AttachmentBar(note.imagePaths, note.audioPath) { attachmentToRemove = it }
            if (note.label.isNotEmpty()) {
                LabelChip(note.label, textStyle, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }
    }

    val openNoteColor = if (navState == Empty) Color.Transparent else noteColor(note.metadata.color, isLightTheme)

    Scaffold(
        scaffoldState = scaffoldState,
        drawerContent = drawer,
        drawerGesturesEnabled = drawerAvailable || scaffoldState.drawerState.isOpen,
        backgroundColor = colorResource(id = backgroundColorRes),
        topBar = {
            TopAppBar(
                navigationIcon = backButton,
                title = { AppBarText(titleBar) },
                backgroundColor = colorResource(id = R.color.primary),
                actions = actions
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = drawerAvailable && isHome,
                enter = scaleIn(),
                exit = scaleOut()
            ) {
                FloatingActionButton(
                    onClick = { navState = Edit() },
                    backgroundColor = colorResource(id = R.color.primary_dark),
                    content = {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                )
            }
        },
        content = {
            if (isMultiPane) {
                Row {
                    Box(modifier = Modifier.weight(1f)) { NoteListContentShared() }
                    Divider(modifier = Modifier.fillMaxHeight().width(1.dp))
                    Column(modifier = Modifier.weight(2f).background(openNoteColor)) {
                        Box(modifier = Modifier.weight(1f), content = content)
                        AttachmentsForCurrentNote()
                    }
                }
            } else {
                Column(modifier = Modifier.background(openNoteColor)) {
                    Box(modifier = Modifier.weight(1f), content = content)
                    AttachmentsForCurrentNote()
                }
            }
        }
    )

    // Drawn after the Scaffold so that it covers it and handles Back first.
    if (showSettingsDialog) {
        SettingsScreen(
            onBack = { showSettingsDialog = false },
            onAboutClick = { showAbout = true }
        )
    }

    if (showAbout) {
        AboutScreen(
            onBack = { showAbout = false },
            checkForUpdates = { vm.checkForUpdates() }
        )
    }
}

@Composable
private fun EmptyDetails() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.exorypad_logo),
            contentDescription = null,
            modifier = Modifier
                .height(512.dp)
                .width(512.dp)
                .alpha(0.5f)
        )
    }
}
