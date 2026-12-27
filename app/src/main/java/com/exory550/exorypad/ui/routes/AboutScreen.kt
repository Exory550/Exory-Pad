package com.exory550.exorypad.ui.routes

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.exory550.exorypad.R
import com.exory550.exorypad.ui.components.buildYear

private const val REPOSITORY = "https://github.com/Exory550/exory-pad"

@Composable
fun AboutScreen(onBack: () -> Unit, checkForUpdates: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val version = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    // The launcher icon is adaptive, so it is drawn into a bitmap first.
    val icon = remember {
        val drawable = context.packageManager.getApplicationIcon(context.packageName)
        Bitmap.createBitmap(288, 288, Bitmap.Config.ARGB_8888).also {
            drawable.setBounds(0, 0, it.width, it.height)
            drawable.draw(Canvas(it))
        }.asImageBitmap()
    }
    val open: (String) -> Unit = {
        // No browser installed: nothing to open.
        runCatching { uriHandler.openUri(it) }
    }

    FullScreenPage(stringResource(R.string.dialog_about_title), onBack) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(24.dp)
        ) {
            Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(96.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.h5,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                text = stringResource(R.string.about_version, version),
                style = MaterialTheme.typography.caption
            )
            Text(
                text = stringResource(R.string.dialog_about_message, buildYear),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 20.dp)
            )
        }
        Divider()
        AboutRow(stringResource(R.string.check_for_updates), checkForUpdates)
        AboutRow(stringResource(R.string.about_source_code)) { open(REPOSITORY) }
        AboutRow(stringResource(R.string.about_license)) { open("$REPOSITORY/blob/main/LICENSE") }
        AboutRow(stringResource(R.string.about_privacy)) { open("$REPOSITORY/blob/main/PRIVACY.md") }
    }
}

@Composable
private fun AboutRow(title: String, onClick: () -> Unit) {
    Text(
        text = title,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    )
}
