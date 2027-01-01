package com.exory550.exorypad.ui.components

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The title stays visibly larger than the body, whatever text size is chosen. */
fun noteTitleStyle(body: TextStyle): TextStyle {
    val size = if (body.fontSize.isSp) maxOf(body.fontSize.value * 1.35f, 22f) else 22f
    return body.copy(fontSize = size.sp, fontWeight = FontWeight.ExtraBold)
}
