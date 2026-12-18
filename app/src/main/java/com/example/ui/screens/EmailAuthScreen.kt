package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VentaOrange
import com.google.firebase.auth.FirebaseAuth

@Composable
fun EmailAuthScreen(
    onAuthSuccess: () -> Unit,
    auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    var tab by remember { mutableIntStateOf(0) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun showError(error: Exception?) {
        busy = false
        message = error?.localizedMessage ?: "Request failed. Please try again."
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("VENTA ESPORTS", color = TextPrimary, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            Text("Sign in with your email address", color = TextSecondary)
            Spacer(Modifier.height(24.dp))

            Surface(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                color = SlateSurface,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(20.dp)) {
                    TabRow(selectedTabIndex = tab, containerColor = SlateSurface) {
                        Tab(selected = tab == 0, onClick = { tab = 0; message = null }, text = { Text("Login") })
                        Tab(selected = tab == 1, onClick = { tab = 1; message = null }, text = { Text("Create account") })
                        Tab(selected = tab == 2, onClick = { tab = 2; message = null }, text = { Text("Reset password") })
                    }
                    Spacer(Modifier.height(20.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.trim(); message = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Gmail / Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    if (tab != 2) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; message = null },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Password (minimum 6 characters)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                    if (message != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(message!!, color = VentaOrange)
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = {
                            val cleanEmail = email.trim()
                            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                message = "Please enter a valid email address."
                            } else if (tab != 2 && password.length < 6) {
                                message = "Password must be at least 6 characters."
                            } else {
                                busy = true
                                message = null
                                val task = when (tab) {
                                    0 -> auth.signInWithEmailAndPassword(cleanEmail, password)
                                    1 -> auth.createUserWithEmailAndPassword(cleanEmail, password)
                                    else -> auth.sendPasswordResetEmail(cleanEmail)
                                }
                                task.addOnCompleteListener { result ->
                                    busy = false
                                    if (result.isSuccessful) {
                                        if (tab == 2) {
                                            message = "Password reset email sent. Check your inbox."
                                        } else {
                                            onAuthSuccess()
                                        }
                                    } else {
                                        message = result.exception?.localizedMessage ?: "Authentication failed."
                                    }
                                }
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VentaOrange)
                    ) {
                        Text(
                            when (tab) {
                                0 -> if (busy) "Signing in..." else "Login"
                                1 -> if (busy) "Creating account..." else "Create account"
                                else -> if (busy) "Sending..." else "Send reset email"
                            },
                            color = ObsidianBg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { email = ""; password = ""; message = null; tab = 0 },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear fields")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Email authentication requires Email/Password to be enabled in the VENTA ESPORTS Firebase project.",
                color = TextSecondary
            )
        }
    }
}
