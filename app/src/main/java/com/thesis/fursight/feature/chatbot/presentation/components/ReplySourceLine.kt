package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * The words under a reply that used the knowledge base, e.g.
 * "Source: Merck/Merial Manual for Pet Health - Digestive Disorders of Dogs, p. 312".
 * Null when the reply has no source, so nothing is shown.
 */
internal fun replySourceLabel(sourceCitation: String?): String? =
    sourceCitation?.trim()?.takeIf { it.isNotEmpty() }?.let { "Source: $it" }

/**
 * One quiet line naming the book, section and page a reply was based on (owner decision,
 * 2026-11-15). It shows only the reference, never the book's text.
 */
@Composable
internal fun ReplySourceLine(sourceCitation: String?, modifier: Modifier = Modifier) {
    val label = replySourceLabel(sourceCitation) ?: return
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 44.dp, top = 6.dp, end = 8.dp)
            .testTag("ai_reply_source")
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.MenuBook,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 1.dp).size(14.dp)
        )
        Text(
            label,
            modifier = Modifier.padding(start = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
    }
}
