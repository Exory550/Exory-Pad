package com.exory550.exorypad.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Checkbox
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.exory550.exorypad.R
import com.exory550.exorypad.utils.Checklist

private class ChecklistRow(val id: Int, checked: Boolean, text: String) {
    var checked by mutableStateOf(checked)
    var field by mutableStateOf(TextFieldValue(text, TextRange(text.length)))
}

private fun TextStyle.done(checked: Boolean) = if (checked) {
    copy(textDecoration = TextDecoration.LineThrough, color = color.copy(alpha = 0.5f))
} else this

@Composable
fun ChecklistEditor(
    text: String,
    textStyle: TextStyle,
    cursorBrush: Brush,
    onTextChanged: (String) -> Unit
) {
    var nextId by remember { mutableStateOf(0) }
    var focusId by remember { mutableStateOf(-1) }
    var lastReported by remember { mutableStateOf("") }
    val rows = remember { mutableStateListOf<ChecklistRow>() }

    fun newRow(checked: Boolean, value: String) = ChecklistRow(nextId++, checked, value)

    fun report() {
        lastReported = Checklist.serialize(rows.map { Checklist.Item(it.checked, it.field.text) })
        onTextChanged(lastReported)
    }

    fun addAfter(index: Int, values: List<String>) {
        values.forEachIndexed { offset, value ->
            val row = newRow(false, value)
            rows.add(index + 1 + offset, row)
            focusId = row.id
        }
    }

    // Rebuild only when the text was changed from outside (another note was loaded).
    // Keyed on text, so a recomposition that still carries the previous value changes nothing.
    LaunchedEffect(text) {
        if (text != lastReported) {
            lastReported = text
            rows.clear()
            Checklist.parse(text).forEach { rows.add(newRow(it.checked, it.text)) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
        rows.forEach { row ->
            key(row.id) {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(focusId) {
                    if (focusId == row.id) focusRequester.requestFocus()
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = row.checked, onCheckedChange = {
                        row.checked = it
                        report()
                    })
                    BasicTextField(
                        value = row.field,
                        onValueChange = { value ->
                            if (value.text.contains("\n")) {
                                // Enter starts the next item; pasted lines become separate items.
                                val parts = value.text.split("\n")
                                row.field = TextFieldValue(parts.first(), TextRange(parts.first().length))
                                addAfter(rows.indexOf(row), parts.drop(1))
                                report()
                            } else {
                                val changed = value.text != row.field.text
                                row.field = value
                                if (changed) report()
                            }
                        },
                        textStyle = textStyle.done(row.checked),
                        cursorBrush = cursorBrush,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.weight(1f).focusRequester(focusRequester)
                    )
                    IconButton(onClick = {
                        rows.remove(row)
                        report()
                    }) {
                        Icon(Icons.Filled.Close, stringResource(R.string.action_delete), Modifier.size(18.dp))
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    addAfter(rows.lastIndex, listOf(""))
                    report()
                }
                .padding(12.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text(stringResource(R.string.checklist_add_item), modifier = Modifier.padding(start = 16.dp))
        }
    }
}

/** Read mode: items can be ticked; tapping the text opens the editor. */
@Composable
fun ChecklistView(
    title: String,
    body: String,
    textStyle: TextStyle,
    onBodyChanged: (String) -> Unit,
    onEdit: () -> Unit
) {
    val items = Checklist.parse(body)

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
        if (title.isNotBlank()) {
            BasicText(text = title, style = textStyle, modifier = Modifier.padding(8.dp).clickable { onEdit() })
        }
        items.forEachIndexed { index, item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = item.checked, onCheckedChange = { checked ->
                    val changed = items.toMutableList().also { it[index] = item.copy(checked = checked) }
                    onBodyChanged(Checklist.serialize(changed))
                })
                BasicText(
                    text = item.text,
                    style = textStyle.done(item.checked),
                    modifier = Modifier.weight(1f).clickable { onEdit() }
                )
            }
        }
    }
}
