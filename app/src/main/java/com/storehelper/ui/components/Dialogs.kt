package com.storehelper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.storehelper.R

/**
 * Delete confirmation dialog (ux.md — Dialog section; tech spec §5):
 * - "Cancel" is the top button, neutral, and gets the default focus.
 * - "🗑 Ya, hapus" is red, bottom.
 * - Tapping outside the dialog = Cancel (onDismissRequest).
 *
 * Buttons are stacked full-width and ≥ 56dp tall for easy tapping.
 */
@Composable
fun DeleteConfirmationDialog(
    productName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancelFocus = FocusRequester()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.delete_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.delete_message, productName),
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Cancel — default focus, neutral, top.
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .focusRequester(cancelFocus),
                ) {
                    Text(
                        text = stringResource(R.string.delete_cancel),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                // Confirm — red, bottom.
                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.delete_confirm),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        },
        dismissButton = { Spacer(Modifier.height(0.dp)) },
    )
}

/**
 * "Leave without saving?" guard dialog shown when backing out of a dirty form
 * (ux.md Screen 3 — unsaved-changes guard).
 */
@Composable
fun UnsavedChangesDialog(
    onKeepEditing: () -> Unit,
    onLeave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onKeepEditing,
        title = {
            Text(
                text = stringResource(R.string.form_discard_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Keep editing — default, top.
                Button(
                    onClick = onKeepEditing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) {
                    Text(
                        text = stringResource(R.string.form_discard_keep),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                // Leave — red, bottom.
                OutlinedButton(
                    onClick = onLeave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.form_discard_leave),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        },
        dismissButton = { Spacer(Modifier.height(0.dp)) },
    )
}

/**
 * Reusable title bar row for secondary screens: back arrow + title.
 * The back control keeps icon AND a visible title next to it (no unlabeled
 * chrome); 56dp minimum height per the design principles.
 */
@Composable
fun ScreenTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.heightIn(min = 56.dp),
        ) {
            Text(
                text = "←",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}
