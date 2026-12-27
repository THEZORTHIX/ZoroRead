package com.zororead.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import com.zororead.app.data.audio.AmbientTrack
import com.zororead.app.data.audio.AudioPlayerState
import com.zororead.app.ui.theme.InkSurface
import com.zororead.app.ui.theme.ZoroReadColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingAudioSheet(
    audioState: AudioPlayerState,
    onSelectAmbient: (AmbientTrack) -> Unit,
    onPickLocalMp3: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = ZoroReadColors.Card) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (audioState.isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                        null,
                        tint = ZoroReadColors.Accent
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Reading Music", style = MaterialTheme.typography.headlineSmall, color = ZoroReadColors.TextPrimary)
                        Text(
                            when {
                                audioState.activeAmbient != null -> "Playing: ${audioState.activeAmbient.label}"
                                audioState.localTrackName != null -> "Playing: ${audioState.localTrackName}"
                                else -> "8 soothing soundscapes + local MP3"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ZoroReadColors.Accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (audioState.isPlaying) {
                    TextButton(onClick = onStop) {
                        Icon(Icons.Rounded.Stop, null, tint = ZoroReadColors.Danger, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop", color = ZoroReadColors.Danger)
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(236.dp)
            ) {
                items(AmbientTrack.entries) { track ->
                    val active = audioState.activeAmbient == track && audioState.isPlaying
                    InkSurface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) ZoroReadColors.AccentSoft else ZoroReadColors.CardAlt,
                        borderColor = if (active) ZoroReadColors.Accent else ZoroReadColors.Border,
                        onClick = { onSelectAmbient(track) }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                track.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (active) ZoroReadColors.Accent else ZoroReadColors.TextPrimary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                            Text(
                                track.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = ZoroReadColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Volume", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                Spacer(Modifier.width(10.dp))
                Slider(
                    value = audioState.volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = ZoroReadColors.Accent, activeTrackColor = ZoroReadColors.Accent),
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = onPickLocalMp3,
                colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF161310)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AudioFile, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Play Local MP3 / Audio File", fontWeight = FontWeight.Bold)
            }
        }
    }
}
