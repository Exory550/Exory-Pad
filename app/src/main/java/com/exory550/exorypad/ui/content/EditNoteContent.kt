package com.exory550.exorypad.ui.content

import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.exory550.exorypad.ui.components.ChecklistEditor
import com.exory550.exorypad.utils.Checklist
import kotlinx.coroutines.flow.dropWhile
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exory550.exorypad.R
import com.exory550.exorypad.ui.components.RtlTextWrapper
import com.exory550.exorypad.ui.components.noteTitleStyle
import com.exory550.exorypad.ui.previews.EditNotePreview
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

private fun String.toTextFieldState() = TextFieldState(
    initialText = this,
    initialSelection = TextRange(length)
)

@Composable
fun EditNoteContent(
    text: String,
    title: String = "",
    date: Date = Date(),
    baseTextStyle: TextStyle = TextStyle(),
    isLightTheme: Boolean = true,
    isPrinting: Boolean = false,
    waitForAnimation: Boolean = false,
    rtlLayout: Boolean = false,
    offset: Offset? = null,
    onTextChanged: (String) -> Unit = {},
    onTitleChanged: (String) -> Unit = {},
) {
    val textStyle = if (isPrinting) baseTextStyle.copy(color = Color.Black) else baseTextStyle

    val titleStyle = noteTitleStyle(textStyle)

    val dateStyle = textStyle.copy(
        fontSize = 12.sp,
        color = if (isLightTheme) Color.Gray else Color.DarkGray
    )

    val hintColor = if (isLightTheme) Color.Gray else Color.DarkGray
    val dateText = DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT).format(date)

    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val windowInfo = LocalWindowInfo.current
    var noteHasFocus by remember { mutableStateOf(false) }
    var value by remember { mutableStateOf(text.toTextFieldState()) }
    // Keeping the whole TextFieldValue preserves the cursor and the keyboard's Shift state.
    var titleField by remember { mutableStateOf(TextFieldValue(title, TextRange(title.length))) }
    var lastReported by remember { mutableStateOf(text) }
    val isChecklist = Checklist.isChecklist(text)

    // Only replace the field when the text was changed from outside, never for our own typing.
    LaunchedEffect(text) {
        if (text != lastReported && text != value.text.toString()) {
            value = text.toTextFieldState()
        }
        lastReported = text
    }

    LaunchedEffect(value) {
        val initial = value.text.toString()
        snapshotFlow { value.text.toString() }
            .dropWhile { it == initial }
            .collect {
                lastReported = it
                onTextChanged(it)
            }
    }

    LaunchedEffect(title) {
        if (title != titleField.text) titleField = TextFieldValue(title, TextRange(title.length))
    }

    val brush = SolidColor(
        value = when {
            isPrinting -> Color.Transparent
            isLightTheme -> Color.Black
            else -> Color.White
        }
    )

    val layoutResult = remember { mutableStateOf<TextLayoutResult?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        RtlTextWrapper(titleField.text, rtlLayout) {
            BasicTextField(
                value = titleField,
                onValueChange = {
                    val changed = it.text != titleField.text
                    titleField = it
                    if (changed) onTitleChanged(it.text)
                },
                textStyle = titleStyle,
                cursorBrush = brush,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                decorationBox = { innerTextField ->
                    if (titleField.text.isEmpty()) {
                        BasicText(
                            text = stringResource(id = R.string.hint_title),
                            style = titleStyle.copy(color = hintColor)
                        )
                    }
                    innerTextField()
                }
            )
        }

        BasicText(
            text = dateText,
            style = dateStyle,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp)
        )

        if (isChecklist) {
            ChecklistEditor(text = text, textStyle = textStyle, cursorBrush = brush, onTextChanged = onTextChanged)
        } else RtlTextWrapper(text, rtlLayout) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val viewport = maxHeight
                // One line of room below the text, so it can be scrolled up and written under.
                // A note ending in a line break already has that empty line.
                val endsWithEmptyLine = value.text.endsWith("\n")
                val endSpace = if (isPrinting || endsWithEmptyLine) 0.dp else 16.dp
                val scrolling = if (isPrinting) Modifier else Modifier.verticalScroll(rememberScrollState())
                Box(modifier = Modifier.fillMaxSize().then(scrolling)) {
                    BasicTextField(
                        state = value,
                        textStyle = textStyle,
                        cursorBrush = brush,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        onTextLayout = { layoutResult.value = it() },
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .fillMaxWidth()
                            .heightIn(min = viewport)
                            .focusRequester(focusRequester)
                            .onFocusChanged { noteHasFocus = it.isFocused },
                        decorator = { innerTextField ->
                            // Part of the field, so a tap in the empty space puts the cursor at the end.
                            Box(modifier = Modifier.padding(bottom = endSpace)) {
                                if (value.text.isEmpty()) {
                                    BasicText(
                                        text = stringResource(id = R.string.hint_note),
                                        style = textStyle.copy(color = hintColor)
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (waitForAnimation) delay(200)

        offset?.let { offset ->
            layoutResult.value?.let { layoutResult ->
                val position = layoutResult.getOffsetForPosition(offset)
                value.edit { selection = TextRange(position) }
            }
        }

        if (!isChecklist) focusRequester.requestFocus()
    }

    // The keyboard does not come back on its own after leaving the app:
    // move focus away and back so the note field reconnects to it.
    // Menus, dialogs and system overlays also take window focus, so wait for a real app switch.
    val lifecycleOwner = LocalLifecycleOwner.current
    var leftApp by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) leftApp = true
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused && leftApp) {
            leftApp = false
            if (noteHasFocus) {
                focusManager.clearFocus()
                delay(100)
                focusRequester.requestFocus()
            }
        }
    }
}

@Preview
@Composable
fun EditNoteContentPreview() = EditNotePreview()
