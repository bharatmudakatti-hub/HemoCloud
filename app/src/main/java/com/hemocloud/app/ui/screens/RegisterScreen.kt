package com.hemocloud.app.ui.screens

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.hemocloud.app.R
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit,
    onRegisteredAndNavigate: (String, String) -> Unit
) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("donor") }
    var bloodGroup by remember { mutableStateOf("A+") }
    var isLoading by remember { mutableStateOf(false) }

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }

    val googleAuth = remember { GoogleAuthHelper(context) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(Exception::class.java)
                val idToken = account.idToken ?: return@rememberLauncherForActivityResult

                isLoading = true
                scope.launch {
                    try {
                        val authResult = googleAuth.signInWithGoogle(idToken)
                        val user = authResult.user ?: return@launch
                        val uid = user.uid

                        val userProfile = mapOf(
                            "uid" to uid,
                            "name" to (user.displayName ?: "Anonymous"),
                            "email" to user.email,
                            "role" to role,
                            "bloodGroup" to bloodGroup
                        )
                        db.collection("users").document(uid)
                            .set(userProfile)
                            .await()

                        onRegisteredAndNavigate(role, user.email!!)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Google sign-up failed: ${e.message}", Toast.LENGTH_LONG).show()
                    } finally {
                        isLoading = false
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }


    val infiniteTransition = rememberInfiniteTransition(label = "logoAnim")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val bgGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0B1D2A),
            Color(0xFF2A0845)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgGradient)
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {

            Spacer(Modifier.height(32.dp))

            Image(
                painter = painterResource(R.drawable.hemocloud_logo),
                contentDescription = "HemoCloud Logo",
                modifier = Modifier
                    .size(170.dp)
                    .scale(scale)
                    .alpha(0.95f)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "HemoCloud",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Live Donors. Real-Time. Cloud-Connected",
                color = Color(0xFFB0BEC5)
            )

            Spacer(Modifier.height(28.dp))

            GlowTextField("Full Name", name) { name = it }
            Spacer(Modifier.height(12.dp))
            GlowTextField("Email Address", email) { email = it.trim() }
            Spacer(Modifier.height(12.dp))

            PasswordField(
                label = "Password",
                value = password,
                visible = passwordVisible,
                onToggle = { passwordVisible = !passwordVisible },
                onChange = { password = it }
            )

            Spacer(Modifier.height(12.dp))

            PasswordField(
                label = "Confirm Password",
                value = confirmPassword,
                visible = confirmVisible,
                onToggle = { confirmVisible = !confirmVisible },
                onChange = { confirmPassword = it }
            )

            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                RoleDropdown(current = role, onSelect = { role = it })
                Spacer(Modifier.width(16.dp))
                BloodGroupDropdown(current = bloodGroup, onSelect = { bloodGroup = it })
            }

            Spacer(Modifier.height(24.dp))

            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE91E63)),
                enabled = !isLoading,
                onClick = {
                    if (name.isBlank() || email.isBlank() ||
                        password.length < 6 || password != confirmPassword
                    ) {
                        Toast.makeText(
                            context,
                            "Check all fields (password ≥ 6 & must match)",
                            Toast.LENGTH_LONG
                        ).show()
                        return@Button
                    }

                    isLoading = true
                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnSuccessListener { result ->
                            val uid = result.user!!.uid
                            val user = mapOf(
                                "uid" to uid,
                                "name" to name,
                                "email" to email,
                                "role" to role,
                                "bloodGroup" to bloodGroup
                            )
                            db.collection("users").document(uid)
                                .set(user)
                                .addOnSuccessListener {
                                    isLoading = false
                                    onRegisteredAndNavigate(role, email)
                                }
                        }
                        .addOnFailureListener {
                            isLoading = false
                            Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
                        }
                }
            ) {
                if (isLoading)
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
                else
                    Text("REGISTER", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = { launcher.launch(googleAuth.client.signInIntent) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp)
            ) {
                Icon(painterResource(R.drawable.ic_google), contentDescription = null, tint = Color.Unspecified)
                Spacer(Modifier.width(12.dp))
                Text("Continue with Google", color = Color.White)
            }


            Spacer(Modifier.height(12.dp))

            TextButton(onClick = onNavigateToLogin) {
                Text("Already have an account? Login", color = Color.Cyan)
            }
        }
    }
}

@Composable
fun PasswordField(
    label: String,
    value: String,
    visible: Boolean,
    onToggle: () -> Unit,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            Icon(
                imageVector = if (visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                contentDescription = "Toggle Password",
                tint = Color.Cyan,
                modifier = Modifier.clickable { onToggle() }
            )
        },
        colors = glowColors()
    )
}

@Composable
fun GlowTextField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        colors = glowColors()
    )
}

@Composable
fun glowColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF2EC4B6),
    unfocusedBorderColor = Color.White,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedLabelColor = Color(0xFF2EC4B6),
    unfocusedLabelColor = Color.White
)

@Composable
fun RoleDropdown(current: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val roles = listOf("donor", "patient", "hospital")

    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text("Role: ${current.uppercase()}", color = Color.White)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            roles.forEach {
                DropdownMenuItem(
                    text = { Text(it.uppercase()) },
                    onClick = {
                        onSelect(it)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun BloodGroupDropdown(current: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val bloodGroups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text("Blood: ${current.uppercase()}", color = Color.White)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            bloodGroups.forEach {
                DropdownMenuItem(
                    text = { Text(it.uppercase()) },
                    onClick = {
                        onSelect(it)
                        expanded = false
                    }
                )
            }
        }
    }
}

private class GoogleAuthHelper(context: Context) {

    private val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestIdToken(context.getString(R.string.default_web_client_id))
        .requestEmail()
        .build()

    val client: GoogleSignInClient = GoogleSignIn.getClient(context, gso)

    suspend fun signInWithGoogle(idToken: String) =
        FirebaseAuth.getInstance()
            .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
            .await()
