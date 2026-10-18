package com.thesis.fursight.feature.auth.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.feature.auth.domain.model.RememberedAccount
import com.thesis.fursight.feature.auth.presentation.components.AuthBackground
import com.thesis.fursight.feature.auth.presentation.components.AuthBrand
import com.thesis.fursight.feature.auth.presentation.components.AuthErrorBanner
import com.thesis.fursight.feature.auth.presentation.components.AuthTextField
import com.thesis.fursight.feature.auth.presentation.components.GoogleButton
import com.thesis.fursight.feature.auth.presentation.components.RememberMeCheckbox
import com.thesis.fursight.feature.auth.presentation.components.authButtonColors

/**
 * "Welcome back" picker shown to a signed-out user who previously chose Remember me.
 * Each tile is a remembered profile. Tapping one opens a sheet that asks for that
 * account's password (or offers Google for Google accounts); no token is kept
 * between sessions. "Use another account" continues to the regular login screen.
 */
@Composable
fun AccountPickerScreen(
    accounts: List<RememberedAccount>,
    onPasswordSignIn: (account: RememberedAccount, password: String, rememberMe: Boolean) -> Unit,
    onGoogleSignIn: () -> Unit,
    onForgotPassword: () -> Unit,
    onUseAnotherAccount: () -> Unit,
    onRemoveAccount: (RememberedAccount) -> Unit,
    authError: String? = null,
    isLoading: Boolean = false,
    onClearAuthError: () -> Unit = {}
) {
    var selected by remember { mutableStateOf<RememberedAccount?>(null) }
    var pendingRemoval by remember { mutableStateOf<RememberedAccount?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minHeight = maxHeight
        AuthBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .heightIn(min = minHeight)
                    .padding(horizontal = 22.dp, vertical = 24.dp)
                    .widthIn(max = 480.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AuthBrand(logoSize = 64.dp, showWordmark = false)
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Welcome back",
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Choose an account to continue to FurSight",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(28.dp))

                val tiles: List<RememberedAccount?> = accounts + listOf(null)
                tiles.chunked(2).forEach { rowTiles ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        rowTiles.forEach { account ->
                            Box(modifier = Modifier.weight(1f)) {
                                if (account == null) {
                                    AddAccountTile(onClick = onUseAnotherAccount)
                                } else {
                                    AccountTile(
                                        account = account,
                                        onClick = {
                                            onClearAuthError()
                                            selected = account
                                        },
                                        onRemove = { pendingRemoval = account }
                                    )
                                }
                            }
                        }
                        if (rowTiles.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tap a profile to sign in. Use the X to remove it from this device.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    selected?.let { account ->
        SignInSheet(
            account = account,
            isLoading = isLoading,
            authError = authError,
            onDismiss = {
                onClearAuthError()
                selected = null
            },
            onPasswordSignIn = { password, rememberMe ->
                onPasswordSignIn(account, password, rememberMe)
            },
            onGoogleSignIn = onGoogleSignIn,
            onForgotPassword = onForgotPassword,
            onUseAnotherAccount = {
                selected = null
                onUseAnotherAccount()
            }
        )
    }

    pendingRemoval?.let { account ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text("Remove ${account.label}?") },
            text = {
                Text(
                    "This only removes the profile from this device. " +
                        "Your FurSight account and data are not affected."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveAccount(account)
                    pendingRemoval = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AccountTile(
    account: RememberedAccount,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Box {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ProfileSquare(account = account, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Text(
                    text = account.label,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = account.email,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            RemoveBadge(
                label = "Remove ${account.label} from this device",
                onClick = onRemove,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(18.dp)
            )
        }
    }
}

@Composable
private fun RemoveBadge(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(Color(0xB3000000))
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun AddAccountTile(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Use another account",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/** Rounded-square profile picture, falling back to the account's initial. */
@Composable
private fun ProfileSquare(
    account: RememberedAccount,
    modifier: Modifier = Modifier,
    corner: Dp = 18.dp
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(Color(0xFF1FC2AD), Color(0xFF0B7F73)))
            ),
        contentAlignment = Alignment.Center
    ) {
        if (account.avatarUrl.isNullOrBlank()) {
            Text(
                text = account.label.take(1).uppercase(),
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.displaySmall
            )
        } else {
            AsyncImage(
                model = account.avatarUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignInSheet(
    account: RememberedAccount,
    isLoading: Boolean,
    authError: String?,
    onDismiss: () -> Unit,
    onPasswordSignIn: (password: String, rememberMe: Boolean) -> Unit,
    onGoogleSignIn: () -> Unit,
    onForgotPassword: () -> Unit,
    onUseAnotherAccount: () -> Unit
) {
    // Plain `remember`: the password is an authentication secret and must never
    // reach the saved-instance-state bundle.
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    // Persisting the session stays an explicit choice on every sign-in path.
    var rememberMe by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ProfileSquare(
                    account = account,
                    modifier = Modifier.size(56.dp),
                    corner = 16.dp
                )
                Column {
                    Text(
                        text = account.label,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = account.email,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (account.usesGoogle) {
                GoogleButton(onClick = onGoogleSignIn)
            } else {
                AuthTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    showPassword = showPassword,
                    onTogglePassword = { showPassword = !showPassword }
                )

                RememberMeCheckbox(
                    checked = rememberMe,
                    onCheckedChange = { rememberMe = it }
                )
            }

            if (authError != null) {
                AuthErrorBanner(message = authError)
            }

            if (!account.usesGoogle) {
                Button(
                    onClick = { onPasswordSignIn(password, rememberMe) },
                    enabled = password.isNotBlank() && !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = authButtonColors()
                ) {
                    Text(if (isLoading) "Logging in…" else "Login", fontWeight = FontWeight.ExtraBold)
                }

                TextButton(
                    onClick = onForgotPassword,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        "Forgot Password?",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            TextButton(
                onClick = onUseAnotherAccount,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    "Use another account",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
