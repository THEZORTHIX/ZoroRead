package com.zororead.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.zororead.app.data.update.UpdateInfo
import com.zororead.app.ui.theme.InkSurface
import com.zororead.app.ui.theme.ZoroReadColors
import java.io.File

@Composable
fun UpdateAvailableDialog(
    info: UpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Float,
    downloadedApk: File?,
    downloadError: String?,
    onStartDownload: () -> Unit,
    onInstallApk: (File) -> Unit,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = { if (!isDownloading) onDismiss() }) {
        InkSurface(shape = RoundedCornerShape(24.dp), color = ZoroReadColors.Card) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Update Available", style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)
                Text("${info.title} (${info.latestVersion})", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.Accent)
                Text(
                    info.notes.take(400),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZoroReadColors.TextSecondary
                )
                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = ZoroReadColors.Accent
                    )
                    Text("Downloading... ${(downloadProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                }
                if (!downloadError.isNullOrBlank()) {
                    Text(downloadError, style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Danger)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isDownloading) {
                        Text("Not now", color = ZoroReadColors.TextSecondary)
                    }
                    TextButton(onClick = onOpenInBrowser) {
                        Text("Browser", color = ZoroReadColors.TextSecondary)
                    }
                    Spacer(Modifier.width(4.dp))
                    when {
                        downloadedApk != null -> Button(
                            onClick = { onInstallApk(downloadedApk) },
                            colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                        ) { Text("Install") }
                        else -> Button(
                            onClick = onStartDownload,
                            enabled = !isDownloading,
                            colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                        ) { Text(if (isDownloading) "..." else "Download") }
                    }
                }
            }
        }
    }
}
