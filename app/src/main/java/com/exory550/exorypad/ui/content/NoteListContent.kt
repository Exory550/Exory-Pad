package com.exory550.exorypad.ui.content

import com.exory550.exorypad.ui.components.LabelChip
import com.exory550.exorypad.ui.components.noteColor
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.ui.layout.ContentScale
import com.exory550.exorypad.ui.components.AttachmentImage
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exory550.exorypad.R
import com.exory550.exorypad.model.NoteMetadata
import com.exory550.exorypad.ui.components.RtlTextWrapper
import com.exory550.exorypad.ui.previews.NoteListPreview
import java.text.DateFormat
import java.util.Date

private val Date.noteListFormat: String get() = DateFormat
    .getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
    .format(this)

private data class ListParams(
    val index: Int,
    val scrollOffset: Int
)

private var listParams = ListParams(0, 0)

@Composable
fun RememberNoteListScrollState(
): LazyListState {
    val scrollState = rememberSaveable(saver = LazyListState.Saver) {
        LazyListState(
            listParams.index,
            listParams.scrollOffset
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            val lastIndex = scrollState.firstVisibleItemIndex
            val lastOffset = scrollState.firstVisibleItemScrollOffset
            listParams = ListParams(lastIndex, lastOffset)
        }
    }
    return scrollState
}

@Composable
fun NoteListContent(
    notes: List<NoteMetadata>,
    selectedNotes: Map<Long, Boolean> = emptyMap(),
    foundNotes: Map<Long, Boolean> = emptyMap(),
    textStyle: TextStyle = TextStyle(),
    dateStyle: TextStyle = TextStyle(),
    showDate: Boolean = false,
    rtlLayout: Boolean = false,
    gridView: Boolean = false,
    previews: Map<Long, String> = emptyMap(),
    isLightTheme: Boolean = true,
    onNoteLongClick: (Long) -> Unit = {},
    onNoteClick: (Long) -> Unit = {}
) {
    val filteredNotes = notes.filter {
        foundNotes.getOrDefault(it.metadataId, false)
    }

    when (filteredNotes.size) {
        0 -> Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(id = R.string.no_notes_found),
                color = colorResource(id = R.color.primary),
                fontWeight = FontWeight.Thin,
                fontSize = 30.sp
            )
        }

        else -> {
            val card: @Composable (NoteMetadata) -> Unit = { note ->
                NoteCard(
                    note = note,
                    isSelected = selectedNotes.getOrDefault(note.metadataId, false),
                    textStyle = textStyle,
                    dateStyle = dateStyle,
                    showDate = showDate,
                    rtlLayout = rtlLayout,
                    gridView = gridView,
                    previews = previews,
                    isLightTheme = isLightTheme,
                    onNoteLongClick = onNoteLongClick,
                    onNoteClick = onNoteClick
                )
            }
            val padding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 88.dp)

            if (gridView) {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    contentPadding = padding,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalItemSpacing = 8.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredNotes.size) { card(filteredNotes[it]) }
                }
            } else {
                LazyColumn(state = RememberNoteListScrollState(), contentPadding = padding) {
                    itemsIndexed(filteredNotes) { _, note -> card(note) }
                }
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: NoteMetadata,
    isSelected: Boolean,
    textStyle: TextStyle,
    dateStyle: TextStyle,
    showDate: Boolean,
    rtlLayout: Boolean,
    gridView: Boolean,
    previews: Map<Long, String>,
    isLightTheme: Boolean,
    onNoteLongClick: (Long) -> Unit,
    onNoteClick: (Long) -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = if (gridView) 0.dp else 4.dp)
        .clip(shape)
        .background(noteColor(note.color, isLightTheme))
        .border(1.dp, textStyle.color.copy(alpha = 0.2f), shape)
        .then(
            if (isSelected) {
                Modifier.background(color = colorResource(id = R.color.praise_duarte))
            } else Modifier
        )
        .combinedClickable(
            onClick = { onNoteClick(note.metadataId) },
            onLongClick = { onNoteLongClick(note.metadataId) }
        )
    ) {
        val title = note.title.ifBlank {
            stringResource(
                when {
                    note.imagePaths.isNotEmpty() -> R.string.attachment_image
                    note.audioPath.isNotEmpty() -> R.string.attachment_audio
                    else -> R.string.untitled
                }
            )
        }
        if (note.pinned != 0L) {
            Icon(
                imageVector = Icons.Filled.PushPin,
                contentDescription = stringResource(R.string.action_pin),
                tint = colorResource(id = R.color.primary),
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 8.dp, end = 12.dp)
                    .size(16.dp)
            )
        }

        if (gridView) {
            note.imagePaths.split("|").firstOrNull { it.isNotEmpty() }?.let { image ->
                AttachmentImage(
                    name = image,
                    maxSize = 512,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(120.dp)
                )
            }
        }

        RtlTextWrapper(title, rtlLayout) {
            BasicText(
                text = title,
                style = textStyle,
                maxLines = if (gridView) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = if (showDate) 8.dp else 12.dp,
                        bottom = if (showDate) 0.dp else 12.dp
                    )
            )
        }

        val preview = previews[note.metadataId].orEmpty()
        if (gridView && preview.isNotEmpty()) {
            RtlTextWrapper(preview, rtlLayout) {
                BasicText(
                    text = preview,
                    style = textStyle.copy(
                        fontWeight = FontWeight.Normal,
                        color = textStyle.color.copy(alpha = 0.7f)
                    ),
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                )
            }
        }

        if (showDate) {
            BasicText(
                text = note.date.noteListFormat,
                style = dateStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 8.dp
                    )
            )
        }

        if (note.label.isNotEmpty()) {
            LabelChip(
                label = note.label,
                textStyle = textStyle,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            )
        }
    }
}

@Preview
@Composable
fun NoteListContentPreview() = NoteListPreview()
