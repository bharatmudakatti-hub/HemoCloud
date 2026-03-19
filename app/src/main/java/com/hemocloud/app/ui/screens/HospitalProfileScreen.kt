package com.hemocloud.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HospitalProfileScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val auth = Firebase.auth
    val db = Firebase.firestore
    val scope = rememberCoroutineScope()

    val uid = auth.currentUser?.uid

    var hospitalName by remember { mutableStateOf("") }
    var licenseNumber by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var bloodBankAvailability by remember { mutableStateOf(false) }
    var publiclyVisible by remember { mutableStateOf(true) }

    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(uid) {
        if (uid == null) {
            isLoading = false
            return@LaunchedEffect
        }

        try {
            val snap = db.collection("users").document(uid).get().await()
            if (snap.exists()) {
                hospitalName = snap.getString("name") ?: ""
                licenseNumber = snap.getString("licenseNumber") ?: ""
                contactNumber = snap.getString("phone") ?: ""
                address = snap.getString("address") ?: ""
                bloodBankAvailability = snap.getBoolean("bloodBankAvailability") ?: false
                publiclyVisible = snap.getBoolean("publiclyVisible") ?: true
            }
        } catch (e: Exception) {
            Toast.makeText(ctx, "Error loading profile: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            isLoading = false
        }
    }

    val gradient = Brush.verticalGradient(
        listOf(
            Color(0xFF4A0D3A),
            Color(0xFF102A43),
            Color(0xFF071A2D)
        )
    )

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        cursorColor = Color.White,
        focusedBorderColor = Color.White,
        unfocusedBorderColor = Color.LightGray,
        focusedLabelColor = Color.White,
        unfocusedLabelColor = Color.LightGray
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hospital Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        containerColor = Color.Transparent
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
        ) {
            if (isLoading) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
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

                    OutlinedTextField(
                        value = hospitalName,
                        onValueChange = { hospitalName = it },
                        label = { Text("Hospital Name") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = textFieldColors
                    )

                    OutlinedTextField(
                        value = licenseNumber,
                        onValueChange = { licenseNumber = it },
                        label = { Text("License Number") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = textFieldColors
                    )

                    OutlinedTextField(
                        value = contactNumber,
                        onValueChange = { contactNumber = it },
                        label = { Text("Contact Number") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = textFieldColors
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Address") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = textFieldColors
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Blood Bank Availability", color = Color.White)
                        Spacer(Modifier.weight(1f))
                        Switch(
                            checked = bloodBankAvailability,
                            onCheckedChange = { bloodBankAvailability = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Appear in Public Map", color = Color.White)
                        Spacer(Modifier.weight(1f))
                        Switch(
                            checked = publiclyVisible,
                            onCheckedChange = { publiclyVisible = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White)
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    Button(
                        onClick = {
                            if (uid == null) return@Button

                            scope.launch {
                                isSaving = true
                                try {
                                    db.collection("users")
                                        .document(uid)
                                        .update(
                                            mapOf(
                                                "name" to hospitalName.trim(),
                                                "licenseNumber" to licenseNumber.trim(),
                                                "phone" to contactNumber.trim(),
                                                "address" to address.trim(),
                                                "bloodBankAvailability" to bloodBankAvailability,
                                                "publiclyVisible" to publiclyVisible
                                            )
                                        )
                                        .await()

                                    Toast.makeText(ctx, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                                    onBack()
                                } catch (e: Exception) {
                                    Toast.makeText(ctx, "Failed to save: ${e.message}", Toast.LENGTH_LONG).show()
                                } finally {
                                    isSaving = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE91E63), contentColor = Color.White)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                        } else {
                             Text("Save Changes")
                        }
                    }
                }
            }
        }
    }
}
