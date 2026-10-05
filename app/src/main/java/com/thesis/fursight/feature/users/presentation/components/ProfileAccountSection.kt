package com.thesis.fursight.feature.users.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp

@Composable
internal fun ProfileAccountSection(
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    onDisplayNameFocusChange: (Boolean) -> Unit = {},
    onDisplayNameDone: () -> Unit = {},
    email: String,
    hasPassword: Boolean,
    hasGoogleIdentity: Boolean,
    onOpenPasswordDialog: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    ProfileSectionCard(
        title = "Account"
    ) {
        OutlinedTextField(
            value = displayName,
            onValueChange = onDisplayNameChange,
            label = { Text("Display Name") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDisplayNameDone() }),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focus ->
                    onDisplayNameFocusChange(focus.isFocused)
                }
        )

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = email,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Signed-in Account") },
            enabled = false,
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )

        if (hasPassword) {
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onOpenPasswordDialog,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = colors.primary.copy(alpha = 0.5f)
                )
            ) {
                Text("Change Password")
            }
        }

        if (hasGoogleIdentity && !hasPassword) {
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onOpenPasswordDialog,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = colors.primary.copy(alpha = 0.5f)
                )
            ) {
                Text("Add Password for Email Login")
            }
        }
    }
}
