package com.hemocloud.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.hemocloud.app.data.UserProfile
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientProfileScreen(onBack: () -> Unit = {}) {
    val ctx = LocalContext.current
    val auth = Firebase.auth
    val db = Firebase.firestore
    val uid = auth.currentUser?.uid
    val scope = rememberCoroutineScope()

    var profile by remember { mutableStateOf(UserProfile()) }
    var isLoading by remember { mutableStateOf(true) }
    var isEditing by remember { mutableStateOf(false) }

    LaunchedEffect(uid) {
        if (uid == null) {
            isLoading = false
            return@LaunchedEffect
        }
        try {
            val snap = db.collection("users").document(uid).get().await()
            if (snap.exists()) {
                profile = UserProfile(
                    name = snap.getString("name") ?: "",
                    email = snap.getString("email") ?: "",
                    bloodGroup = snap.getString("bloodGroup") ?: "",
                    phone = snap.getString("phone") ?: ""
                )
            }
        } catch (e: Exception) {
            Toast.makeText(ctx, "Failed to load profile: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!isLoading) {
                        TextButton(onClick = { isEditing = !isEditing }) {
                            Text(if (isEditing) "Cancel" else "Edit")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isEditing) {
                    ProfileEditForm(
                        profile = profile,
                        onProfileChange = { profile = it }
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (uid != null) {
                                scope.launch {
                                    try {
                                        isLoading = true
                                        val updatedData = mapOf(
                                            "name" to profile.name,
                                            "phone" to profile.phone,
                                            "bloodGroup" to profile.bloodGroup
                                        )
                                        db.collection("users").document(uid).update(updatedData).await()
                                        Toast.makeText(ctx, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                                        isEditing = false
                                    } catch (e: Exception) {
                                        Toast.makeText(ctx, "Update failed: ${e.message}", Toast.LENGTH_LONG).show()
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Changes")
                    }
                } else {
                    ProfileView(profile = profile)
                }
            }
        }
    }
}

@Composable
private fun ProfileView(profile: UserProfile) {
    Text("Name", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(profile.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    Divider()

    Text("Email", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(profile.email, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    Divider()

    Text("Phone Number", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(profile.phone, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    Divider()

    Text("Blood Group", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(profile.bloodGroup, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    Divider()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileEditForm(profile: UserProfile, onProfileChange: (UserProfile) -> Unit) {
    val bloodGroups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
    var isBloodDropdownExpanded by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = profile.name,
        onValueChange = { onProfileChange(profile.copy(name = it)) },
        label = { Text("Full Name") },
        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )

    OutlinedTextField(
        value = profile.email,
        onValueChange = { },
        label = { Text("Email Address") },
        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
        modifier = Modifier.fillMaxWidth(),
        readOnly = true,
        enabled = false
    )

    OutlinedTextField(
        value = profile.phone,
        onValueChange = { onProfileChange(profile.copy(phone = it)) },
        label = { Text("Phone Number") },
        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )

    ExposedDropdownMenuBox(
        expanded = isBloodDropdownExpanded,
        onExpandedChange = { isBloodDropdownExpanded = !isBloodDropdownExpanded },
    ) {
        OutlinedTextField(
            value = profile.bloodGroup,
            onValueChange = {},
            label = { Text("Blood Group") },
            leadingIcon = { Icon(Icons.Default.Bloodtype, contentDescription = null) },
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isBloodDropdownExpanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = isBloodDropdownExpanded,
            onDismissRequest = { isBloodDropdownExpanded = false }
        ) {
            bloodGroups.forEach { bloodGroup ->
                DropdownMenuItem(
                    text = { Text(bloodGroup) },
                    onClick = {
                        onProfileChange(profile.copy(bloodGroup = bloodGroup))
                        isBloodDropdownExpanded = false
                    }
                )
            }
        }
    }
}
