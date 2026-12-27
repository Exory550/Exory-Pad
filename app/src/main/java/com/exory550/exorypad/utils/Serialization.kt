package com.exory550.exorypad.utils

import com.exory550.exorypad.model.Folder
import com.exory550.exorypad.model.Note

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import java.text.SimpleDateFormat
import java.util.*


@Serializable
data class SerializableNote(
    val text: String,
    val title: String,
    val date: String,
    val images: List<String> = emptyList(),
    val audio: String? = null,
    // Defaults keep backups made by older versions readable.
    val label: String = "",
    val color: Long = 0,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val reminder: Long? = null
)

data class DeserializedNote(
    val text: String,
    val title: String,
    val date: Date,
    val images: List<String>,
    val audio: String?,
    val label: String,
    val color: Long,
    val pinned: Boolean,
    val archived: Boolean,
    val reminder: Date?
)

fun serializeNotes(notes: List<Note>, readAttachment: (String) -> String?) : String {
    val serializableNotes = notes.map { note ->
        val date = SimpleDateFormat("yyyy-MM-dd-HH-mm", Locale.getDefault()).format(note.date) ?: ""
        SerializableNote(
            text = note.text,
            title = note.title,
            date = date,
            images = note.imagePaths.mapNotNull(readAttachment),
            audio = note.audioPath.takeIf { it.isNotEmpty() }?.let(readAttachment),
            label = note.label,
            color = note.metadata.color,
            pinned = note.metadata.pinned != 0L,
            archived = note.metadata.folder == Folder.ARCHIVE,
            reminder = note.reminderTime?.time
        )
    }
    return Json.encodeToString(serializableNotes)
}

fun deserializeNoteJson(text: String): List<DeserializedNote> {
    val deserializedNotes =Json.decodeFromString<List<SerializableNote>>(text)
    return deserializedNotes.map { note ->
        DeserializedNote(note.text, note.title,
        SimpleDateFormat("yyyy-MM-dd-HH-mm", Locale.getDefault()).parse(note.date) ?: Date(),
        note.images, note.audio, note.label, note.color, note.pinned, note.archived,
        note.reminder?.let(::Date)) }
}
