package com.zororead.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zororead.app.data.prefs.ReaderPrefsState
import com.zororead.app.ui.theme.InkSurface
import com.zororead.app.ui.theme.ZoroReadColors
import com.zororead.app.ui.theme.ZoroReadThemePresets

@Composable
fun WelcomeScreen(
    prefs: ReaderPrefsState,
    onSelectAppTheme: (String) -> Unit,
    onComplete: (name: String, handle: String, isPrivate: Boolean, keepShowingNextTime: Boolean) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(prefs.chatDisplayName) }
    var handle by remember { mutableStateOf(prefs.userHandle) }
    var isPrivate by remember { mutableStateOf(prefs.isPrivateAccount) }
    var showAgain by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZoroReadColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(ZoroReadColors.AccentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.MenuBook,
                contentDescription = null,
                tint = ZoroReadColors.Accent,
                modifier = Modifier.size(38.dp)
            )
        }

        Text(
            text = "Welcome to ZoroRead",
            style = MaterialTheme.typography.displaySmall,
            color = ZoroReadColors.TextPrimary,
            textAlign = TextAlign.Center
        )

        InkSurface(
            shape = RoundedCornerShape(18.dp),
            color = ZoroReadColors.AccentSoft,
            borderColor = ZoroReadColors.Accent.copy(alpha = 0.45f),
            onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/I914900HX")))
                }
            }
        ) {
            Text(
                text = "Made with love by Ayush (@I914900HX)\npm me on tg if any problem is there.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = ZoroReadColors.TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        InkSurface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Set up your reader profile", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text("@handle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Private Account", style = MaterialTheme.typography.bodyMedium, color = ZoroReadColors.TextPrimary)
                        Text("Approve follow requests before people follow", style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.TextSecondary)
                    }
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                }
            }
        }

        InkSurface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Pick your vibe", style = MaterialTheme.typography.titleMedium, color = ZoroReadColors.TextPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ZoroReadThemePresets, key = { it.id }) { preset ->
                        val selected = prefs.appThemeId == preset.id
                        InkSurface(
                            shape = RoundedCornerShape(16.dp),
                            color = preset.card,
                            borderColor = if (selected) preset.accent else preset.border,
                            onClick = { onSelectAppTheme(preset.id) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(preset.accent)
                                )
                                Text(
                                    preset.label,
                                    color = if (selected) preset.accent else preset.textPrimary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showAgain = !showAgain }
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Show welcome screen on next launch",
                style = MaterialTheme.typography.labelSmall,
                color = ZoroReadColors.TextSecondary
            )
            Switch(checked = showAgain, onCheckedChange = { showAgain = it })
        }

        Button(
            onClick = { onComplete(name, handle, isPrivate, showAgain) },
            colors = ButtonDefaults.buttonColors(
                containerColor = ZoroReadColors.Accent,
                contentColor = if (ZoroReadColors.Bg == Color(0xFFF6F3EC)) Color.White else Color(0xFF161310)
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Start Reading", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
    }
}
