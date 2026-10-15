package com.thesis.fursight.feature.users.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private const val CONFIRMATION_PHRASE = "DELETE"

@Composable
internal fun DeleteAccountDialog(
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var confirmation by remember { mutableStateOf("") }

    val canConfirm = confirmation.trim().equals(
        CONFIRMATION_PHRASE,
        ignoreCase = true
    )

    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = {
            Text("Delete Account")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "This permanently deletes your account along with every " +
                        "pet, health log, medical record, and chat history " +
                        "saved under it. This cannot be undone."
                )

                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Type $CONFIRMATION_PHRASE to confirm") },
                    singleLine = true,
                    enabled = !isDeleting,
                    isError = confirmation.isNotEmpty() && !canConfirm,
                    supportingText = {
                        if (confirmation.isNotEmpty() && !canConfirm) {
                            Text(
                                text = "Enter $CONFIRMATION_PHRASE exactly",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = canConfirm && !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    disabledContainerColor =
                        MaterialTheme.colorScheme.error.copy(alpha = 0.22f),
                    disabledContentColor =
                        MaterialTheme.colorScheme.onError.copy(alpha = 0.70f)
                )
            ) {
                Text(if (isDeleting) "Deleting…" else "Delete Permanently")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting
            ) {
                Text("Cancel")
            }
        }
    )
}