package com.exory550.exorypad.viewmodel

import com.exory550.exorypad.utils.Checklist
import android.net.Uri
import android.util.Base64
import com.exory550.exorypad.utils.Attachments
import com.exory550.exorypad.model.Folder
import com.exory550.exorypad.utils.cancelReminder
import com.exory550.exorypad.utils.setReminder
import android.app.Application
import android.content.Intent
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.exory550.exorypad.R
import com.exory550.exorypad.data.ExorypadRepository
import com.exory550.exorypad.data.PreferenceManager.Companion.prefs
import com.exory550.exorypad.model.FilenameFormat
import com.exory550.exorypad.model.Note
import com.exory550.exorypad.model.NoteMetadata
import com.exory550.exorypad.model.PrefKeys
import com.exory550.exorypad.usecase.ArtVandelay
import com.exory550.exorypad.usecase.DataMigrator
import com.exory550.exorypad.usecase.KeyboardShortcuts
import com.exory550.exorypad.usecase.SystemTheme
import com.exory550.exorypad.usecase.Toaster
import com.exory550.exorypad.utils.checkForUpdates
import com.exory550.exorypad.utils.deserializeNoteJson
import com.exory550.exorypad.utils.serializeNotes
import com.exory550.exorypad.utils.showShareSheet
import de.schnettler.datastore.manager.DataStoreManager
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.buffer
import okio.sink
import okio.source
import org.koin.core.module.dsl.new
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

class ExorypadViewModel(
    private val context: Application,
    private val repo: ExorypadRepository,
    val dataStoreManager: DataStoreManager,
    private val dataMigrator: DataMigrator,
    private val toaster: Toaster,
    private val artVandelay: ArtVandelay,
    private val keyboardShortcuts: KeyboardShortcuts,
    systemTheme: SystemTheme
): ViewModel() {

    private val _noteState = MutableStateFlow(Note())
    val noteState: StateFlow<Note> = _noteState

    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text

    private val selectedNotes = mutableMapOf<Long, Boolean>()
    private val _selectedNotesFlow = MutableSharedFlow<Map<Long, Boolean>>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val selectedNotesFlow: SharedFlow<Map<Long, Boolean>> = _selectedNotesFlow

    private val foundNotes = mutableMapOf<Long, Boolean>()
    private val _foundNotesFlow = MutableSharedFlow<Map<Long, Boolean>>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val foundNotesFlow: SharedFlow<Map<Long, Boolean>> = _foundNotesFlow

    val noteMetadata get() = prefs.sortOrder.flatMapConcat(repo::noteMetadataFlow)
    val prefs = dataStoreManager.prefs(viewModelScope, systemTheme)

    private val _savedDraftId = MutableStateFlow<Long?>(null)
    val savedDraftId: StateFlow<Long?> = _savedDraftId
    private var savedDraftIdJob: Job? = null

    private var isEditing = false

    /** Title shown in the editor; the body lives in [text]. */
    var editorTitle = ""

    /** Id of the note whose content is on screen in the editor, so it is loaded only once. */
    var editorNoteId: Long? = null

    var currentMimeType: String = ""

    fun setText(text: String) {
        _text.value = text
    }

    fun clearNote() {
        _noteState.value = Note()
        _text.value = ""
        editorTitle = ""
        editorNoteId = null
    }

    fun toggleSelectedNote(id: Long) {
        selectedNotes[id] = !selectedNotes.getOrDefault(id, false)
        _selectedNotesFlow.tryEmit(selectedNotes.filterValues { it })
    }

    fun clearSelectedNotes() {
        selectedNotes.clear()
        _selectedNotesFlow.tryEmit(emptyMap())
    }

    fun selectAllNotes(notes: List<NoteMetadata>) {
        notes.forEach {
            selectedNotes[it.metadataId] = true
        }

        _selectedNotesFlow.tryEmit(selectedNotes.filterValues { it })
    }

    fun setAllNotesAsFound(notes: List<NoteMetadata>) {
        notes.forEach {
            foundNotes[it.metadataId] = true
        }

        _foundNotesFlow.tryEmit(foundNotes.filterValues { it })
    }

    fun setSomeNotesAsNotFound(
        notes: List<NoteMetadata>,
        searchTerm: String,
    ) {
        setAllNotesAsFound(notes)
        repo.getNotes(notes).forEach {
            if(!it.text.contains(searchTerm, ignoreCase = true)) {
                foundNotes[it.id] = false
            }
        }

        _foundNotesFlow.tryEmit(foundNotes.filterValues { it })
    }

    fun showToast(@StringRes text: Int) = viewModelScope.launch {
        toaster.toast(text)
    }

    fun showToastIf(
        condition: Boolean,
        @StringRes text: Int,
        block: () -> Unit
    ) = viewModelScope.launch {
        toaster.toastIf(condition, text, block)
    }

    fun shareNote(text: String) = viewModelScope.launch {
        text.checkLength {
            context.showShareSheet(text)
        }
    }

    fun checkForUpdates() = context.checkForUpdates()

    fun setIsEditing(value: Boolean) {
        isEditing = value
    }

    fun getSavedDraftId() {
        savedDraftIdJob = viewModelScope.launch(Dispatchers.IO) {
            repo.savedDraftId.collect { id ->
                _savedDraftId.value = id

                if (id != -1L) {
                    toaster.toast(R.string.draft_restored)
                }

                savedDraftIdJob?.cancel()
            }
        }
    }

    // A null id is a new note: nothing to load, and clearNote() has already reset the state.
    fun getNote(id: Long?) = viewModelScope.launch(Dispatchers.IO) {
        id?.let { _noteState.value = repo.getNote(it) }
    }

    fun deleteSelectedNotes(
        onSuccess: () -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        selectedNotes.filterValues { it }.keys.let { ids ->
            val attachments = ids.flatMap { repo.getNote(it).attachments }
            repo.deleteNotes(ids.toList()) {
                Attachments.delete(context, attachments)
                clearSelectedNotes()

                val toastId = when (ids.size) {
                    1 -> R.string.note_deleted
                    else -> R.string.notes_deleted
                }

                toaster.toast(toastId)
                onSuccess()
            }
        }
    }

    fun deleteNote(
        id: Long,
        onSuccess: () -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        val attachments = repo.getNote(id).attachments
        repo.deleteNote(id) {
            Attachments.delete(context, attachments)
            toaster.toast(R.string.note_deleted)
            onSuccess()
        }
    }

    fun moveToFolder(
        notes: List<NoteMetadata>,
        folder: Long,
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch(Dispatchers.IO) {
        repo.setFolder(notes.map { it.metadataId }, folder)

        notes.forEach { note ->
            val time = note.reminderTime ?: return@forEach
            when {
                folder == Folder.TRASH -> context.cancelReminder(note.metadataId)
                time.after(Date()) -> context.setReminder(note.metadataId, note.title, time)
            }
        }

        clearSelectedNotes()
        toaster.toast(
            when (folder) {
                Folder.TRASH -> R.string.moved_to_trash
                Folder.ARCHIVE -> R.string.moved_to_archive
                else -> R.string.moved_to_notes
            }
        )
        onSuccess()
    }

    /** Saves the text currently on screen first, so nothing typed is lost in the trash. */
    fun trashNote(
        id: Long,
        text: String,
        date: Date,
        onSuccess: () -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        val moveToTrash: suspend (Long) -> Unit = { savedId ->
            context.cancelReminder(savedId)
            repo.setFolder(listOf(savedId), Folder.TRASH)
            toaster.toast(R.string.moved_to_trash)
            onSuccess()
        }
        when {
            text.isNotBlank() || repo.hasAttachments(id) -> repo.saveNote(id, text, date, onSuccess = moveToTrash)
            id != -1L -> repo.deleteNote(id) { onSuccess() }
            else -> onSuccess()
        }
    }

    fun setPinned(ids: List<Long>, pinned: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        repo.setPinned(ids, pinned)
        ids.find { it == noteState.value.id }?.let { _noteState.value = repo.getNote(it) }
        clearSelectedNotes()
        toaster.toast(if (pinned) R.string.note_pinned else R.string.note_unpinned)
    }

    /** Body text (without the title line) shown on grid cards. */
    suspend fun getPreviews(notes: List<NoteMetadata>): Map<Long, String> = withContext(Dispatchers.IO) {
        notes.chunked(500).flatMap(repo::getNotes).associate {
            val untitledChecklist = Checklist.isItem(it.text)
            it.id to (if (untitledChecklist) it.text else it.text.substringAfter("\n", "")).trim().take(300)
        }
    }

    fun setColor(
        id: Long,
        text: String,
        color: Long,
        onSuccess: (Long) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (id == -1L && text.isBlank()) {
            toaster.toast(R.string.empty_note)
            return@launch
        }

        // A new note is stored first; an existing one keeps its saved text.
        val targetId = if (id == -1L) {
            var newId = -1L
            repo.saveNote(id, text) { newId = it }
            editorNoteId = newId
            newId
        } else id

        repo.setColor(targetId, color)
        _noteState.value = repo.getNote(targetId)
        onSuccess(targetId)
    }

    /** Ticking an item in read mode stores it right away. */
    fun updateText(id: Long, text: String) = viewModelScope.launch(Dispatchers.IO) {
        repo.saveNote(id, text, repo.getNote(id).date) {
            _noteState.value = repo.getNote(it)
        }
    }

    fun cancelNoteReminder(id: Long) = viewModelScope.launch(Dispatchers.IO) {
        context.cancelReminder(id)
        repo.clearReminder(id)
        toaster.toast(R.string.reminder_cancelled)
    }

    fun saveNote(
        id: Long,
        text: String,
        label: String = "",
        reminderTime: java.util.Date? = null,
        onSuccess: (Long) -> Unit = {}
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (text.isEmpty() && !repo.hasAttachments(id)) {
            toaster.toast(R.string.empty_note)
        } else {
            repo.saveNote(id, text, label = label, reminderTime = reminderTime) {
                if (id == -1L && editorNoteId == -1L) editorNoteId = it
                toaster.toast(R.string.note_saved)
                onSuccess(it)
            }
        }
    }

    fun addImage(
        id: Long,
        text: String,
        uri: Uri,
        onSuccess: (Long) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        Attachments.importImage(context, uri)?.let { name ->
            attach(id, text, onSuccess) { note -> note.imagePaths + name to note.audioPath }
        } ?: toaster.toast(R.string.error_attachment)
    }

    fun addAudio(
        id: Long,
        text: String,
        name: String,
        onSuccess: (Long) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        attach(id, text, onSuccess) { note -> note.imagePaths to name }
    }

    /** Saves the note first, so that a new note exists before something is attached to it. */
    private suspend fun attach(
        id: Long,
        text: String,
        onSuccess: (Long) -> Unit,
        change: (Note) -> Pair<List<String>, String>
    ) {
        val existing = repo.getNote(id)
        repo.saveNote(id, text.ifEmpty { existing.text }) { savedId ->
            val (images, audio) = change(repo.getNote(savedId))
            repo.setAttachments(savedId, images, audio)
            editorNoteId = savedId
            _noteState.value = repo.getNote(savedId)
            onSuccess(savedId)
        }
    }

    fun removeAttachment(id: Long, name: String) = viewModelScope.launch(Dispatchers.IO) {
        val note = repo.getNote(id)
        repo.setAttachments(
            id,
            note.imagePaths - name,
            if (note.audioPath == name) "" else note.audioPath
        )
        Attachments.delete(context, listOf(name))
        _noteState.value = repo.getNote(id)
    }

    /**
     * Called when the app goes to the background (app switch, file or image picker).
     * A new note is stored right away; an existing note keeps its saved text and gets a draft.
     */
    fun saveDraft(
        onSuccess: suspend () -> Unit = { toaster.toast(R.string.draft_saved) }
    ) {
        if (!isEditing) return

        val body = text.value
        val current = if (editorTitle.isNotBlank()) "$editorTitle\n$body" else body
        if (current.isBlank()) return

        val note = noteState.value
        if (note.text == current) {
            viewModelScope.launch { onSuccess() }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val date = if (note.id == -1L) Date() else note.date
            repo.saveNote(note.id, note.text.ifEmpty { current }, date, current) { newId ->
                editorNoteId = newId
                _noteState.value = repo.getNote(newId)
                onSuccess()
            }
        }
    }

    /** Forgets an unsaved draft when the user leaves the editor without keeping the changes. */
    fun discardDraft() = viewModelScope.launch(Dispatchers.IO) {
        with(noteState.value) {
            if (draftText.isNotEmpty() && text.isNotEmpty()) {
                repo.saveNote(id, text, date)
                _noteState.value = repo.getNote(id)
            }
        }
    }

    fun deleteDraft() = viewModelScope.launch(Dispatchers.IO) {
        with(noteState.value) {
            when {
                text.isEmpty() && draftText.isEmpty() && !hasAttachments -> repo.deleteNote(id)
                !isEditing -> repo.saveNote(id, text, date)
            }
        }
    }

    fun firstRunComplete() = viewModelScope.launch(Dispatchers.IO) {
        dataStoreManager.editPreference(
            key = PrefKeys.FirstRun,
            newValue = 1
        )
    }

    fun firstViewComplete() = viewModelScope.launch(Dispatchers.IO) {
        dataStoreManager.editPreference(
            key = PrefKeys.FirstLoad,
            newValue = 1
        )
    }

    fun doubleTapMessageShown() = viewModelScope.launch(Dispatchers.IO) {
        toaster.toast(R.string.double_tap)

        dataStoreManager.editPreference(
            key = PrefKeys.ShowDoubleTapMessage,
            newValue = false
        )
    }

    fun importNotes() = withArtVandelay(PLAIN_TEXT) {
        var notesToImport = -1

        importNotes(
            onNotesSelected = { size -> notesToImport = size }
        ) { input, filePath ->
            saveImportedNote(
                input = input,
                filePath = filePath,
                onError = { showToast(R.string.error_importing_notes) },
                onComplete = {
                    notesToImport--
                    if (notesToImport == 0) {
                        showToast(R.string.notes_imported_successfully)
                    }
                },
            )
        }
    }

    fun importAllNotes() = withArtVandelay(JSON) {
        importAllNotes { input ->
            saveImportedNotes(
                input = input,
                onError = { showToast(R.string.error_importing_notes) },
                onComplete = { showToast(R.string.notes_imported_successfully) },
            )
        }
    }

    fun exportAllNotes() = viewModelScope.launch(Dispatchers.IO) {
        val allNoteMetadata = noteMetadata.first().filter { it.folder != Folder.TRASH }
        val hydratedNotes = repo.getNotes(
            allNoteMetadata
        )

        withArtVandelay(JSON) {
            exportAllNotes { output ->
                saveExportedNotes(
                    output = output,
                    notes = hydratedNotes,
                    onError = { showToast(R.string.error_exporting_notes) },
                    onComplete = { showToast(R.string.notes_exported_to) },
                )
            }
        }
    }

    fun exportNotes(
        metadata: List<NoteMetadata>,
        filenameFormat: FilenameFormat
    ) = viewModelScope.launch(Dispatchers.IO) {
        val hydratedNotes = repo.getNotes(
            metadata.filter {
                selectedNotes.getOrDefault(it.metadataId, false)
            }
        ).also {
            clearSelectedNotes()
        }

        if (hydratedNotes.size == 1) {
            val note = hydratedNotes.first()
            exportSingleNote(note.metadata, note.text, filenameFormat)
            return@launch
        }

        var notesToImport = hydratedNotes.size

        withArtVandelay(PLAIN_TEXT) {
            exportNotes(hydratedNotes, filenameFormat, ::clearSelectedNotes) { output, text ->
                saveExportedNote(
                    output = output,
                    text = text,
                    onError = { showToast(R.string.error_exporting_notes) },
                    onComplete = {
                        notesToImport--
                        if (notesToImport == 0) {
                            showToast(R.string.notes_exported_to)
                        }
                    },
                )
            }
        }
    }

    fun exportSingleNote(
        metadata: NoteMetadata,
        text: String,
        filenameFormat: FilenameFormat
    ) = viewModelScope.launch {
        text.checkLength {
            withArtVandelay(PLAIN_TEXT) {
                exportSingleNote(metadata, filenameFormat) { output->
                    saveExportedNote(
                        output = output,
                        text = text,
                        onError = { showToast(R.string.error_exporting_notes) },
                        onComplete = { showToast(R.string.note_exported_to) },
                    )
                }
            }
        }
    }

    private fun parseDateFromFileName(filePath: String): Date? {
        val fileName = filePath.substring(filePath.lastIndexOf('/') + 1)

        val datePattern = Regex("\\d{4}-\\d{2}-\\d{2}-\\d{2}-\\d{2}")

        val matchResult = datePattern.find(fileName)
        return matchResult?.value?.let { dateString ->
            try {
                SimpleDateFormat("yyyy-MM-dd-HH-mm", Locale.getDefault()).parse(dateString)
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun saveImportedNote(
        input: InputStream,
        filePath: String,
        onError: () -> Unit,
        onComplete: () -> Unit,
    ) = viewModelScope.launch(Dispatchers.IO) {
        input.source().buffer().use {
            try {
                val text = it.readUtf8()
                if (text.isNotEmpty()) {
                    val modifiedDate = parseDateFromFileName(filePath)
                    val nonNullModifiedDate: Date = modifiedDate ?: Date()
                    repo.saveNote(text = text, date = nonNullModifiedDate)
                }

                onComplete()
            } catch (_: Throwable) {
                onError()
            }
        }
    }

    private fun saveImportedNotes(
        input: InputStream,
        onError: () -> Unit,
        onComplete: () -> Unit,
    ) = viewModelScope.launch(Dispatchers.IO) {
        input.source().buffer().use {
            try {
                val text = it.readUtf8()
                if (text.isNotEmpty()) {
                    val deserializedNotes = deserializeNoteJson(text)
                    deserializedNotes.forEach { note ->
                        repo.saveNote(
                            text = note.text,
                            date = note.date,
                            imagePaths = note.images.joinToString("|") { restoreAttachment(it, "jpg") },
                            audioPath = note.audio?.let { restoreAttachment(it, "m4a") } ?: "",
                            label = note.label,
                            reminderTime = note.reminder
                        ) { id ->
                            if (note.archived) repo.setFolder(listOf(id), Folder.ARCHIVE)
                            if (note.pinned) repo.setPinned(listOf(id), true)
                            if (note.color != 0L) repo.setColor(id, note.color)
                            note.reminder?.takeIf { it.after(Date()) }?.let {
                                context.setReminder(id, note.title, it)
                            }
                        }
                    }
                }

                onComplete()
            } catch (_: Throwable) {
                onError()
            }
        }
    }

    private fun restoreAttachment(data: String, extension: String): String {
        val name = Attachments.newName(extension)
        Attachments.file(context, name).writeBytes(Base64.decode(data, Base64.DEFAULT))
        return name
    }

    private fun saveExportedNotes(
        output: OutputStream,
        notes: List<Note>,
        onError: () -> Unit,
        onComplete: () -> Unit,
    ) = viewModelScope.launch(Dispatchers.IO) {
        output.sink().buffer().use {
            try {
                it.writeUtf8(serializeNotes(notes) { name ->
                    val file = Attachments.file(context, name)
                    if (file.exists()) Base64.encodeToString(file.readBytes(), Base64.NO_WRAP) else null
                })
                onComplete()
            } catch (_: Throwable) {
                onError()
            }
        }
    }

    private fun saveExportedNote(
        output: OutputStream,
        text: String,
        onError: () -> Unit,
        onComplete: () -> Unit,
    ) = viewModelScope.launch(Dispatchers.IO) {
        output.sink().buffer().use {
            try {
                it.writeUtf8(text)
                onComplete()
            } catch (_: Throwable) {
                onError()
            }
        }
    }

    fun loadFileFromIntent(
        intent: Intent,
        onLoad: (String?) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        intent.data?.let { uri ->
            val input = context.contentResolver.openInputStream(uri) ?: run {
                onLoad(null)
                return@launch
            }

            input.source().buffer().use {
                try {
                    val text = it.readUtf8()
                    withContext(Dispatchers.Main) {
                        onLoad(text)
                    }
                } catch (_: Throwable) {
                    onLoad(null)
                }
            }
        } ?: onLoad(null)
    }

    private fun withArtVandelay(
        mimeType: String,
        callback: ArtVandelay.() -> Unit,
    ) {
        currentMimeType = mimeType
        with(artVandelay, callback)
    }

    private suspend fun String.checkLength(
        onSuccess: suspend () -> Unit
    ) = when(length) {
        0 -> toaster.toast(R.string.empty_note)
        else -> onSuccess()
    }

    fun migrateData(onComplete: () -> Unit) = viewModelScope.launch {
        dataMigrator.migrate()
        onComplete()
    }

    fun keyboardShortcutPressed(keyCode: Int) = keyboardShortcuts.pressed(keyCode)
    fun registerKeyboardShortcuts(vararg mappings: Pair<Int, () -> Unit>) =
        keyboardShortcuts.register(*mappings)

    private companion object {
        const val PLAIN_TEXT = "text/plain"
        const val JSON = "application/json"
    }
}

val viewModelModule = module {
    viewModel { new(::ExorypadViewModel) }
}
