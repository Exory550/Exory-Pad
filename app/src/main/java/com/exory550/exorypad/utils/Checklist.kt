package com.exory550.exorypad.utils

/** A checklist is plain text with one "☐ item" or "☑ item" per line, so it survives export and backup. */
object Checklist {
    private const val OPEN = "☐ "
    private const val DONE = "☑ "

    data class Item(val checked: Boolean, val text: String)

    fun isItem(line: String) = line.startsWith("☐") || line.startsWith("☑")

    fun isChecklist(text: String): Boolean {
        val lines = text.lines().filter { it.isNotBlank() }
        return lines.isNotEmpty() && lines.all(::isItem)
    }

    fun parse(text: String): List<Item> = text.lines().filter(::isItem).map {
        Item(it.startsWith("☑"), it.drop(1).removePrefix(" "))
    }

    fun serialize(items: List<Item>) =
        items.joinToString("\n") { (if (it.checked) DONE else OPEN) + it.text }

    /** Turns plain lines into a checklist, and a checklist back into plain lines. */
    fun toggle(text: String): String =
        if (isChecklist(text)) {
            parse(text).joinToString("\n") { it.text }
        } else {
            val lines = text.lines().filter { it.isNotBlank() }.ifEmpty { listOf("") }
            serialize(lines.map { Item(false, it) })
        }
}
