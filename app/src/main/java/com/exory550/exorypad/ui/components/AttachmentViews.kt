package com.exory550.exorypad.ui.components

import android.graphics.Bitmap
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.exory550.exorypad.R
import com.exory550.exorypad.utils.Attachments
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun AttachmentBar(
    imagePaths: List<String>,
    audioPath: String,
    onRemove: (String) -> Unit
) {
    if (imagePaths.isEmpty() && audioPath.isEmpty()) return

    var fullImage by remember { mutableStateOf<String?>(null) }

    fullImage?.let { name ->
        Dialog(onDismissRequest = { fullImage = null }) {
            AttachmentImage(
                name = name,
                maxSize = 2048,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().clickable { fullImage = null }
            )
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (imagePaths.isNotEmpty()) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                imagePaths.forEach { name ->
                    Box(modifier = Modifier.padding(4.dp)) {
                        AttachmentImage(
                            name = name,
                            maxSize = 384,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { fullImage = name }
                        )
                        IconButton(
                            onClick = { onRemove(name) },
                            modifier = Modifier.align(Alignment.TopEnd).size(32.dp)
                        ) {
                            Icon(Icons.Filled.Close, stringResource(R.string.action_remove_attachment))
                        }
                    }
                }
            }
        }

        if (audioPath.isNotEmpty()) {
            AudioPlayer(audioPath, onRemove = { onRemove(audioPath) })
        }
    }
}

@Composable
internal fun AttachmentImage(
    name: String,
    maxSize: Int,
    contentScale: ContentScale,
    modifier: Modifier
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, name) {
        value = withContext(Dispatchers.IO) {
            Attachments.decodeImage(Attachments.file(context, name), maxSize)
        }
    }

    bitmap?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = stringResource(R.string.attachment_image),
            contentScale = contentScale,
            modifier = modifier
        )
    } ?: Box(modifier = modifier)
}

@Composable
private fun AudioPlayer(name: String, onRemove: () -> Unit) {
    val context = LocalContext.current
    var player by remember(name) { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(name) {
        onDispose {
            player?.release()
            player = null
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
    ) {
        IconButton(onClick = {
            val current = player
            if (current != null) {
                current.release()
                player = null
            } else {
                val newPlayer = MediaPlayer()
                try {
                    newPlayer.setDataSource(Attachments.file(context, name).path)
                    newPlayer.prepare()
                    newPlayer.setOnCompletionListener {
                        it.release()
                        player = null
                    }
                    newPlayer.start()
                    player = newPlayer
                } catch (e: Exception) {
                    newPlayer.release()
                }
            }
        }) {
            Icon(
                imageVector = if (player == null) Icons.Filled.PlayArrow else Icons.Filled.Stop,
                contentDescription = stringResource(R.string.action_play_audio)
            )
        }
        Text(text = stringResource(R.string.attachment_audio), modifier = Modifier.weight(1f))
        IconButton(onClick = onRemove) {
            Icon(Icons.Filled.Close, stringResource(R.string.action_remove_attachment))
        }
    }
}

private class Recording(val name: String, val file: File, private var recorder: MediaRecorder?) {
    /** Returns false if nothing usable was recorded. */
    fun stop(): Boolean {
        val current = recorder ?: return file.length() > 0
        recorder = null
        return try {
            current.stop()
            true
        } catch (e: RuntimeException) {
            file.delete()
            false
        } finally {
            current.release()
        }
    }
}

/** Starts recording as soon as it is shown. Stops by itself when the app goes to the background. */
@Composable
fun RecordAudioDialog(
    onSave: (String) -> Unit,
    onError: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var recording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var seconds by remember { mutableStateOf(0L) }
    var saved by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val name = Attachments.newName("m4a")
        val file = Attachments.file(context, name)

        @Suppress("DEPRECATION")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
        try {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioSamplingRate(44100)
            recorder.setAudioEncodingBitRate(96000)
            recorder.setOutputFile(file.path)
            recorder.prepare()
            recorder.start()
            recording = Recording(name, file, recorder)
            isRecording = true
        } catch (e: Exception) {
            recorder.release()
            file.delete()
            onError()
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                recording?.stop()
                isRecording = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            recording?.let {
                it.stop()
                if (!saved) it.file.delete()
            }
        }
    }

    LaunchedEffect(isRecording) {
        val start = SystemClock.elapsedRealtime()
        while (isRecording) {
            seconds = (SystemClock.elapsedRealtime() - start) / 1000
            delay(500)
        }
    }

    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.action_record_audio)) },
        text = { Text(DateUtils.formatElapsedTime(seconds)) },
        confirmButton = {
            TextButton(onClick = {
                recording?.let {
                    if (it.stop()) {
                        saved = true
                        onSave(it.name)
                    } else onError()
                }
            }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
