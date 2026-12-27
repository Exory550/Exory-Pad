package com.exory550.exorypad.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.exory550.exorypad.R

/** Index 0 is "no colour". The database stores the index, so dark and light themes can differ. */
private val lightColors = listOf(
    0xFFFAAFA8, 0xFFF39F76, 0xFFFFF8B8, 0xFFE2F6D3, 0xFFB4DDD3, 0xFFAECCDC, 0xFFD3BFDB, 0xFFF6E2DD
)
private val darkColors = listOf(
    0xFF77172E, 0xFF692B17, 0xFF7C4A03, 0xFF264D3B, 0xFF0C625D, 0xFF256377, 0xFF472E5B, 0xFF6C394F
)

fun noteColor(index: Long, isLightTheme: Boolean): Color {
    val colors = if (isLightTheme) lightColors else darkColors
    return colors.getOrNull(index.toInt() - 1)?.let { Color(it) } ?: Color.Transparent
}

@Composable
fun ColorDialog(
    selected: Long,
    isLightTheme: Boolean,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_color)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                (0L..lightColors.size.toLong()).chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { index ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(noteColor(index, isLightTheme))
                                    .border(1.dp, Color.Gray, CircleShape)
                                    .clickable { onSelect(index) }
                            ) {
                                if (index == selected) Icon(Icons.Filled.Check, contentDescription = null)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { DialogButton(onClick = onDismiss, id = R.string.action_close) }
    )
}
