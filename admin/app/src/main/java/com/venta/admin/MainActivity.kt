package com.venta.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { OwnerLogin() } } }
    }
}

@Composable
private fun OwnerLogin() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Owner account must be provisioned in Firebase first.") }
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("VENTA OWNER", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text("Admin access")
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username / Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                val app = FirebaseApp.getApps(context).firstOrNull()
                if (app == null) {
                    message = "Firebase setup pending: add the Admin app's google-services.json."
                } else if (username.isBlank() || password.isBlank()) {
                    message = "Username and password are required."
                } else {
                    busy = true
                    FirebaseAuth.getInstance().signInWithEmailAndPassword(username.trim(), password)
                        .addOnCompleteListener { task ->
                            busy = false
                            if (!task.isSuccessful) {
                                message = task.exception?.localizedMessage ?: "Login failed."
                            } else {
                                val uid = FirebaseAuth.getInstance().currentUser?.uid
                                if (uid == null) {
                                    message = "Could not verify the account."
                                } else {
                                    FirebaseFirestore.getInstance().collection("admins").document(uid).get()
                                        .addOnSuccessListener { doc ->
                                            message = if (doc.getString("role") == "owner") {
                                                "Owner account verified. Admin dashboard setup is next."
                                            } else {
                                                FirebaseAuth.getInstance().signOut()
                                                "This account is not authorized as an owner."
                                            }
                                        }
                                        .addOnFailureListener { error ->
                                            FirebaseAuth.getInstance().signOut()
                                            message = error.localizedMessage ?: "Owner verification failed."
                                        }
                                }
                            }
                        }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (busy) "Please wait..." else "Login") }
        Spacer(Modifier.height(16.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium)
    }
}
