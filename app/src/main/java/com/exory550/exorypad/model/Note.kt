package com.exory550.exorypad.model

import java.util.Date

data class Note(
    val metadata: NoteMetadata = Defaults.metadata,
    private val contents: NoteContents = Defaults.contents
) {
    val id: Long get() = metadata.metadataId
    val text: String get() = contents.text ?: ""
    val draftText: String get() = contents.draftText ?: ""
    val title: String get() = metadata.title
    val date: Date get() = metadata.date
    val label: String get() = metadata.label
    val imagePaths: List<String> get() = metadata.imagePaths.split("|").filter { it.isNotEmpty() }
    val audioPath: String get() = metadata.audioPath
    val attachments: List<String> get() = imagePaths + listOf(audioPath).filter { it.isNotEmpty() }
    val hasAttachments: Boolean get() = attachments.isNotEmpty()
    val reminderTime: Date? get() = metadata.reminderTime
}
