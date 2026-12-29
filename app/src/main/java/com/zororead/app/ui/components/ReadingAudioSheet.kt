package com.zororead.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onTogglePauseResume: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSleepTimerChange: (Int?) -> Unit = {},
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
                        "8 warm musical soundscapes + local MP3 player",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZoroReadColors.TextSecondary
                    )
                }
            }

            // Prominent Now Playing card with big Play/Pause + Stop controls for BOTH local MP3 & presets
            if (audioState.hasActiveTrack) {
                InkSurface(
                    shape = RoundedCornerShape(18.dp),
                    color = ZoroReadColors.AccentSoft,
                    borderColor = ZoroReadColors.Accent.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (audioState.localTrackName != null) "LOCAL AUDIO" else "AMBIENT TRACK",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZoroReadColors.Accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                audioState.localTrackName ?: audioState.activeAmbient?.label.orEmpty(),
                                style = MaterialTheme.typography.titleMedium,
                                color = ZoroReadColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val timerSuffix = audioState.sleepSecondsLeft?.let { sec ->
                                " • stops in %d:%02d".format(sec / 60, sec % 60)
                            }.orEmpty()
                            Text(
                                (if (audioState.isPlaying) "Playing (looping)" else "Paused") + timerSuffix,
                                style = MaterialTheme.typography.labelSmall,
                                color = ZoroReadColors.TextSecondary
                            )
                        }
                        IconButton(
                            onClick = onTogglePauseResume,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ZoroReadColors.Accent)
                        ) {
                            Icon(
                                if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                if (audioState.isPlaying) "Pause" else "Resume",
                                tint = Color(0xFF161310)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = onStop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ZoroReadColors.Danger.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                Icons.Rounded.Stop,
                                "Stop music",
                                tint = ZoroReadColors.Danger
                            )
                        }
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
                    val active = audioState.activeAmbient == track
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Bedtime, null, tint = ZoroReadColors.Accent, modifier = Modifier.size(16.dp))
                Text("Timer", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val options = listOf<Int?>(null, 15, 30, 45, 60)
                    items(options) { mins ->
                        val active = if (mins == null) {
                            audioState.sleepSecondsLeft == null
                        } else {
                            val sec = audioState.sleepSecondsLeft
                            sec != null && ((sec + 59) / 60) in (mins - 14)..mins
                        }
                        InkSurface(
                            shape = RoundedCornerShape(50),
                            color = if (active) ZoroReadColors.AccentSoft else ZoroReadColors.CardAlt,
                            borderColor = if (active) ZoroReadColors.Accent else ZoroReadColors.Border,
                            onClick = { onSleepTimerChange(mins) }
                        ) {
                            Text(
                                mins?.let { "${it}m" } ?: "Off",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) ZoroReadColors.Accent else ZoroReadColors.TextSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onPickLocalMp3,
                colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF161310)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AudioFile, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (audioState.localTrackName != null) "Switch Local MP3 / Audio" else "Play Local MP3 / Audio File",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
