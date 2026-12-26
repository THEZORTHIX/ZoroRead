package com.zororead.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zororead.app.data.db.SavedChatArchiveEntity
import com.zororead.app.ui.ArchivedChatLine
import com.zororead.app.ui.theme.InkSurface
import com.zororead.app.ui.theme.ZoroReadColors
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavedTimelineScreen(
    archive: SavedChatArchiveEntity,
    exportText: String,
    onBack: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val json = remember { Json { ignoreUnknownKeys = true } }
    val lines = remember(archive.id, archive.transcriptJson) {
        runCatching { json.decodeFromString<List<ArchivedChatLine>>(archive.transcriptJson) }.getOrDefault(emptyList())
    }
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZoroReadColors.Bg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZoroReadColors.Card)
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = ZoroReadColors.TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(archive.roomTitle, style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                Text(
                    "Saved Timeline • ${archive.messageCount} message(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZoroReadColors.Accent
                )
            }
            IconButton(onClick = {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "${archive.roomTitle} — Chat Timeline")
                    putExtra(Intent.EXTRA_TEXT, exportText)
                }
                context.startActivity(Intent.createChooser(share, "Share chat timeline"))
            }) {
                Icon(Icons.Rounded.Share, "Export / Share", tint = ZoroReadColors.Accent)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = ZoroReadColors.Danger)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(lines) { line ->
                if (line.isSystemEvent) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${dateFmt.format(Date(line.createdAt))} • ${line.text}",
                            style = MaterialTheme.typography.labelSmall,
                            fontStyle = FontStyle.Italic,
                            color = ZoroReadColors.TextMuted
                        )
                    }
                } else {
                    InkSurface(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    line.author,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ZoroReadColors.Accent
                                )
                                Text(
                                    dateFmt.format(Date(line.createdAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZoroReadColors.TextMuted
                                )
                                if (line.isSpoiler) {
                                    Text("SPOILER", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Danger)
                                }
                            }
                            if (!line.replyPreview.isNullOrBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "↪ ${line.replyPreview}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZoroReadColors.TextSecondary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(line.text, style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextPrimary)
                        }
                    }
                }
            }
        }
    }
}
