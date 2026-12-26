package com.zororead.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.zororead.app.ui.theme.InkSurface
import com.zororead.app.ui.theme.ZoroReadColors

@Composable
fun AuthDialog(
    isBusy: Boolean,
    errorText: String?,
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (email: String, password: String) -> Unit,
    onDismiss: () -> Unit
) {
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        InkSurface(shape = RoundedCornerShape(24.dp), color = ZoroReadColors.Card) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    if (isSignUp) "Create ZoroRead Account" else "Sign In to ZoroRead",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ZoroReadColors.TextPrimary
                )
                Text(
                    "Protects your profile, follow requests, and cloud backups across devices. Reading local & free books never requires an account.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZoroReadColors.TextSecondary
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (6+ chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorText.isNullOrBlank()) {
                    Text(errorText, style = MaterialTheme.typography.labelSmall, color = ZoroReadColors.Danger)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { isSignUp = !isSignUp }, enabled = !isBusy) {
                        Text(
                            if (isSignUp) "Have an account?" else "New? Sign up",
                            color = ZoroReadColors.Accent
                        )
                    }
                    Row {
                        TextButton(onClick = onDismiss, enabled = !isBusy) {
                            Text("Cancel", color = ZoroReadColors.TextSecondary)
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            onClick = {
                                if (isSignUp) onSignUp(email, password) else onSignIn(email, password)
                            },
                            enabled = !isBusy && email.contains("@") && password.length >= 6,
                            colors = ButtonDefaults.buttonColors(containerColor = ZoroReadColors.Accent, contentColor = Color(0xFF1D160B))
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(color = Color(0xFF1D160B), strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Text(if (isSignUp) "Sign Up" else "Sign In")
                            }
                        }
                    }
                }
            }
        }
    }
}
