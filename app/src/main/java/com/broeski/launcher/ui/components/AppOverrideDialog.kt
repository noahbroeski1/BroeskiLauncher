package com.broeski.launcher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo

@Composable
fun AppOverrideDialog(
    app: AppInfo,
    initialCustomLabel: String?,
    initialHidden: Boolean,
    initialPinnedFavorite: Boolean,
    onDismiss: () -> Unit,
    onSave: (customLabel: String?, isHidden: Boolean, isPinnedFavorite: Boolean) -> Unit,
) {
    var customLabel by remember(app.appKey, initialCustomLabel) {
        mutableStateOf(initialCustomLabel.orEmpty())
    }
    var isHidden by remember(app.appKey, initialHidden) {
        mutableStateOf(initialHidden)
    }
    var isPinnedFavorite by remember(app.appKey, initialPinnedFavorite) {
        mutableStateOf(initialPinnedFavorite)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(text = app.originalLabel)
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text("Custom display label") },
                    placeholder = { Text(app.originalLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Pin as favorite",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Switch(
                        checked = isPinnedFavorite,
                        onCheckedChange = { checked ->
                            isPinnedFavorite = checked
                            if (checked) isHidden = false
                        },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Hide from launcher",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Switch(
                        checked = isHidden,
                        onCheckedChange = { checked ->
                            isHidden = checked
                            if (checked) isPinnedFavorite = false
                        },
                    )
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = {
                        onSave(null, false, false)
                        onDismiss()
                    },
                ) {
                    Text("Reset")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val normalizedLabel = customLabel.trim().takeIf { it.isNotEmpty() }
                    onSave(normalizedLabel, isHidden, isPinnedFavorite)
                    onDismiss()
                },
            ) {
                Text("Save")
            }
        },
    )
}
