package com.exory550.exorypad.utils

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
    val audio: String? = null
)

data class DeserializedNote(
    val text: String,
    val title: String,
    val date: Date,
    val images: List<String>,
    val audio: String?
)

fun serializeNotes(notes: List<Note>, readAttachment: (String) -> String?) : String {
    val serializableNotes = notes.map { note ->
        val date = SimpleDateFormat("yyyy-MM-dd-HH-mm", Locale.getDefault()).format(note.date) ?: ""
        SerializableNote(
            text = note.text,
            title = note.title,
            date = date,
            images = note.imagePaths.mapNotNull(readAttachment),
            audio = note.audioPath.takeIf { it.isNotEmpty() }?.let(readAttachment)
        )
    }
    return Json.encodeToString(serializableNotes)
}

fun deserializeNoteJson(text: String): List<DeserializedNote> {
    val deserializedNotes =Json.decodeFromString<List<SerializableNote>>(text)
    return deserializedNotes.map { note ->
        DeserializedNote(note.text, note.title,
        SimpleDateFormat("yyyy-MM-dd-HH-mm", Locale.getDefault()).parse(note.date) ?: Date(),
        note.images, note.audio) }
}
