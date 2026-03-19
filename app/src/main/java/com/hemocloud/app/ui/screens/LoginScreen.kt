package com.hemocloud.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.hemocloud.app.R
import com.hemocloud.app.ui.auth.GoogleAuthHelper
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun LoginScreen(
    onNavigateToRegister: () -> Unit,
    onNavigateToRole: (String, String) -> Unit,
    onNavigateToForgotPassword: () -> Unit
) {
    val ctx = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val scope = rememberCoroutineScope()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "logo")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val background = Brush.verticalGradient(
        listOf(Color(0xFF0B4F6C), Color(0xFF2C1A4D))
    )

    val googleAuth = remember { GoogleAuthHelper(ctx) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                try {
                    val idToken = googleAuth.getSignInCredentialFromIntent(result.data)
                    loading = true
                    val authResult = googleAuth.signInWithGoogle(idToken)
                    val user = authResult.user ?: return@launch
                    val adminDoc = db.collection("admins").document(user.uid).get().await()

                    val role = if (adminDoc.exists()) {
                        "admin"
                    } else {
                        val docRef = db.collection("users").document(user.uid)
                        val doc = docRef.get().await()
                        if (doc.exists()) {
                            doc.getString("role") ?: "donor"
                        } else {
                            val newUser = mapOf(
                                "uid" to user.uid,
                                "name" to (user.displayName ?: "Anonymous"),
                                "email" to user.email,
                                "role" to "donor"
                            )
                            docRef.set(newUser).await()
                            "donor"
                        }
                    }
                    onNavigateToRole(role, user.email ?: "")
                } catch (e: Exception) {
                    Toast.makeText(ctx, "Google login failed: ${e.message}", Toast.LENGTH_LONG).show()
                } finally {
                    loading = false
                }
            }
        }
    }


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {

            Spacer(Modifier.height(32.dp))

            Image(
                painter = painterResource(R.drawable.hemocloud_logo),
                contentDescription = "HemoCloud",
                modifier = Modifier
                    .size(190.dp)
                    .scale(scale)
                    .shadow(25.dp, RoundedCornerShape(120.dp))
            )

            Spacer(Modifier.height(12.dp))

            Text("HemoCloud", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineMedium)
            Text("Live Donors. Real-Time. Cloud-Connected", color = Color(0xFFCFD8DC))

            Spacer(Modifier.height(28.dp))

            EmailGlowTextField(email) { email = it }
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Icon(
                        if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.clickable { passwordVisible = !passwordVisible }
                    )
                },
                colors = loginGlowColors()
            )

            Spacer(Modifier.height(10.dp))

            Text(
                "Forgot Password?",
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.End)
                    .clickable { onNavigateToForgotPassword() }
            )

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    if (email.isBlank() || password.isBlank()) {
                        Toast.makeText(ctx, "Enter email & password", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    loading = true
                    scope.launch {
                        try {
                            val result = auth.signInWithEmailAndPassword(email, password).await()
                            val uid = result.user!!.uid
                            val adminDoc = db.collection("admins").document(uid).get().await()
                            val role = if (adminDoc.exists()) {
                                "admin"
                            } else {
                                val doc = db.collection("users").document(uid).get().await()
                                doc.getString("role") ?: "donor"
                            }
                            onNavigateToRole(role, email)
                        } catch (e: Exception) {
                            Toast.makeText(ctx, e.message, Toast.LENGTH_LONG).show()
                        } finally {
                            loading = false
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2EC4B6))
            ) {
                if (loading) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
                else Text("LOGIN", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    scope.launch {
                        try {
                            val intentSender = googleAuth.oneTapSignInIntentSender()
                            val request = IntentSenderRequest.Builder(intentSender).build()
                            launcher.launch(request)
                        } catch (e: Exception) {
                            Toast.makeText(ctx, "Google sign-in failed: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp)
            ) {
                Icon(painterResource(R.drawable.ic_google), contentDescription = null, tint = Color.Unspecified)
                Spacer(Modifier.width(12.dp))
                Text("Continue with Google", color = Color.White)
            }

            Spacer(Modifier.height(12.dp))

            TextButton(onClick = onNavigateToRegister) {
                Text("Create Account", color = Color(0xFF2EC4B6), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun EmailGlowTextField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text("Email") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        colors = loginGlowColors()
    )
}

@Composable
private fun loginGlowColors(): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFF2EC4B6),
        unfocusedBorderColor = Color.White,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = Color(0xFF2EC4B6),
        unfocusedLabelColor = Color.White
    )
