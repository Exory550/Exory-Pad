package com.exory550.exorypad.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import com.exory550.exorypad.R

/**
 * Keeps the content clear of the system bars and the keyboard. Following the keyboard
 * insets here lets the screen move together with the keyboard instead of jumping.
 */
@Composable
fun SystemBarsBox(backgroundColorRes: Int, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(colorResource(id = backgroundColorRes))) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(colorResource(id = R.color.primary_dark))
        )
        Box(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            content = content
        )
    }
}
