package com.exory550.exorypad.ui.components

import androidx.compose.material.icons.outlined.Lock
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exory550.exorypad.R

enum class Section { Notes, Reminders, Archive, Trash }

@Composable
fun NavigationDrawer(
    section: Section,
    labels: List<String>,
    usedLabels: Set<String>,
    selectedLabel: String,
    onNewLabelClick: () -> Unit,
    onDeleteLabelClick: (String) -> Unit,
    onSectionClick: (Section) -> Unit,
    onLabelClick: (String) -> Unit,
    lockEnabled: Boolean,
    onLockClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit
) {
    val isSelected: (Section) -> Boolean = { selectedLabel.isEmpty() && section == it }

    Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
        Text(
            text = stringResource(R.string.app_name),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = colorResource(R.color.primary),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
        )

        DrawerItem(Icons.Outlined.Lightbulb, stringResource(R.string.drawer_notes), isSelected(Section.Notes)) {
            onSectionClick(Section.Notes)
        }
        DrawerItem(Icons.Outlined.Notifications, stringResource(R.string.drawer_reminders), isSelected(Section.Reminders)) {
            onSectionClick(Section.Reminders)
        }

        Divider(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        Text(
            text = stringResource(R.string.action_label),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )
        labels.forEach { label ->
            DrawerItem(
                icon = Icons.Outlined.Label,
                text = label,
                selected = label == selectedLabel,
                onDelete = if (label in usedLabels) null else ({ onDeleteLabelClick(label) })
            ) { onLabelClick(label) }
        }
        DrawerItem(Icons.Filled.Add, stringResource(R.string.action_new_label), false) { onNewLabelClick() }

        Divider(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))

        DrawerItem(Icons.Outlined.Archive, stringResource(R.string.drawer_archive), isSelected(Section.Archive)) {
            onSectionClick(Section.Archive)
        }
        DrawerItem(Icons.Outlined.Delete, stringResource(R.string.drawer_trash), isSelected(Section.Trash)) {
            onSectionClick(Section.Trash)
        }
        DrawerItem(
            icon = Icons.Outlined.Lock,
            text = stringResource(if (lockEnabled) R.string.drawer_lock_on else R.string.drawer_lock_off),
            selected = false,
            onClick = onLockClick
        )
        DrawerItem(Icons.Outlined.Settings, stringResource(R.string.action_settings), false, onClick = onSettingsClick)
        DrawerItem(Icons.Outlined.Info, stringResource(R.string.dialog_about_title), false, onClick = onAboutClick)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    text: String,
    selected: Boolean,
    onDelete: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) colorResource(R.color.primary).copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null)
        Spacer(modifier = Modifier.width(24.dp))
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (onDelete != null) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.action_delete),
                modifier = Modifier.size(20.dp).clickable(onClick = onDelete)
            )
        }
    }
}
