package com.thesis.fursight.feature.users.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.users.presentation.viewmodel.AccountAgreementState

internal enum class AgreementSection(val title: String, val body: String) {
    TERMS(
        "Terms and Conditions",
        "FurSight helps you organize pet profiles, health logs, and care reminders. " +
            "Keep the information you enter accurate and only add pets whose records you are allowed to manage.\n\n" +
            "Furi provides general pet care guidance. Seek veterinary care for a diagnosis or treatment. " +
            "To manage or delete your account, go to Profile settings."
    ),
    RECORDS(
        "Your pet records",
        "FurSight saves your pet profiles, logs, and Care Passport records with your account so you can " +
            "access them when you sign in. Review or update records from your pet’s profile."
    ),
    AI(
        "Furi AI is optional",
        "Automatic assessments are optional. If enabled, Furi sends your pet’s profile, recent checks, " +
            "Care Passport history, and conditions you share with AI to its AI provider. You can turn " +
            "automatic assessments off in Profile settings at any time."
    )
}

@Composable
internal fun AccountAgreementScreen(
    state: AccountAgreementState,
    onRetry: () -> Unit,
    onAcceptTerms: () -> Unit,
    onFuriChoice: (Boolean) -> Unit,
    onDeclineTerms: () -> Unit,
    modifier: Modifier = Modifier
) {
    var details by rememberSaveable { mutableStateOf<AgreementSection?>(null) }
    val askFuri = state.agreement?.acceptedCurrentTerms == true
    BackHandler(enabled = details == null) { }
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (!state.loaded && state.error == null) {
            Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp)
            ) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(top = 40.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        if (askFuri) "Automatic Furi assessments" else "Terms and Privacy",
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    if (state.loaded && askFuri) {
                        Text(
                            "Furi sends your pet’s profile, recent logs, care history, and conditions you share " +
                                "with AI to its AI provider to suggest a next step.",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        AgreementCard {
                            AgreementRow(
                                "You can change this in Profile settings.",
                                Icons.Rounded.Settings,
                                onClick = { details = AgreementSection.AI }
                            )
                        }
                    } else if (state.loaded) {
                        AgreementCard {
                            AgreementRow("Terms and Conditions", Icons.Rounded.Description) { details = AgreementSection.TERMS }
                            HorizontalDivider()
                            AgreementRow("Your pet records", Icons.Rounded.Pets) { details = AgreementSection.RECORDS }
                            HorizontalDivider()
                            AgreementRow("Furi AI is optional", Icons.Rounded.AutoAwesome) { details = AgreementSection.AI }
                        }
                    }
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            when {
                                !state.loaded -> onRetry()
                                askFuri -> onFuriChoice(true)
                                else -> onAcceptTerms()
                            }
                        },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) {
                        Text(
                            when {
                                !state.loaded -> "Try again"
                                askFuri -> "Enable automatic assessments"
                                else -> "Agree and continue"
                            }
                        )
                    }
                    if (askFuri) {
                        OutlinedButton(
                            onClick = { onFuriChoice(false) },
                            enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Not now") }
                    } else {
                        TextButton(onClick = onDeclineTerms, enabled = !state.busy) { Text("Decline and sign out") }
                    }
                }
            }
        }
    }
    details?.let { AgreementDetails(it) { details = null } }
}

@Composable
internal fun TermsPrivacyScreen(
    state: AccountAgreementState,
    onFuriChoice: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var details by rememberSaveable { mutableStateOf<AgreementSection?>(null) }
    var confirmFuri by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = onBack)
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Terms and Privacy", style = MaterialTheme.typography.headlineMedium)
            AgreementCard {
                AgreementRow("Terms and Conditions", Icons.Rounded.Description) { details = AgreementSection.TERMS }
                HorizontalDivider()
                AgreementRow("Your pet records", Icons.Rounded.Pets) { details = AgreementSection.RECORDS }
                HorizontalDivider()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AgreementIcon(Icons.Rounded.AutoAwesome)
                    Column(Modifier.weight(1f)) {
                        Text("Automatic Furi assessments", style = MaterialTheme.typography.titleSmall)
                        Text("Review pet records when they change.", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        modifier = Modifier.semantics { contentDescription = "Automatic Furi assessments" },
                        checked = state.agreement?.allowsAutomaticFuri == true,
                        enabled = !state.busy,
                        onCheckedChange = { enabled ->
                            if (enabled) confirmFuri = true else onFuriChoice(false)
                        }
                    )
                }
            }
            Text("Your choice applies to this account.", style = MaterialTheme.typography.bodyMedium)
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
    details?.let { AgreementDetails(it) { details = null } }
    if (confirmFuri) {
        AlertDialog(
            onDismissRequest = { confirmFuri = false },
            title = { Text("Enable automatic assessments?") },
            text = { Text(AgreementSection.AI.body) },
            confirmButton = {
                TextButton(onClick = { confirmFuri = false; onFuriChoice(true) }) { Text("Enable assessments") }
            },
            dismissButton = {
                TextButton(onClick = { confirmFuri = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AgreementDetails(section: AgreementSection, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(section.title) },
        text = { Text(section.body, modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
private fun AgreementCard(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) { Column { content() } }
}

@Composable
private fun AgreementRow(title: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AgreementIcon(icon)
            Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
private fun AgreementIcon(icon: ImageVector, size: Int = 36) {
    Surface(
        modifier = Modifier.size(size.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, null, modifier = Modifier.size((size / 2).dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
