package com.exory550.exorypad.ui.routes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import com.exory550.exorypad.R
import com.exory550.exorypad.ui.components.AppBarText
import com.exory550.exorypad.ui.components.BackButton

/** A page that covers the whole screen, with a back arrow and scrolling content. */
@Composable
fun FullScreenPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onBack)

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colors.background) {
        Column {
            TopAppBar(
                navigationIcon = { BackButton(onBack) },
                title = { AppBarText(title) },
                backgroundColor = colorResource(id = R.color.primary)
            )
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                content = content
            )
        }
    }
}
