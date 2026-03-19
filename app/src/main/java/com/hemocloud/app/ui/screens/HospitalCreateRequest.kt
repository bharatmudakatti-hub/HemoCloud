package com.hemocloud.app.ui.screens

import android.annotation.SuppressLint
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.gms.location.LocationServices
import com.google.firebase.Timestamp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.hemocloud.app.data.RequestNotifier
import com.hemocloud.app.data.model.Request
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("MissingPermission")
@Composable
fun HospitalCreateRequest(onSuccess: () -> Unit) {
    val ctx = LocalContext.current
    val db = Firebase.firestore
    val uid = Firebase.auth.currentUser?.uid
    val scope = rememberCoroutineScope()
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(ctx)

    var bloodGroup by remember { mutableStateOf("O+") }
    var units by remember { mutableStateOf("1") }
    var priority by remember { mutableStateOf(false) }
    var neededBy by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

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
                title = { Text("Create Request") },
                navigationIcon = {
                    IconButton(onClick = onSuccess) {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Create Blood Request", fontWeight = FontWeight.Bold, color = Color.White, style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = bloodGroup,
                onValueChange = { bloodGroup = it },
                label = { Text("Blood Group") },
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )

            OutlinedTextField(
                value = units,
                onValueChange = { units = it },
                label = { Text("Units Required") },
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )

            OutlinedTextField(
                value = neededBy,
                onValueChange = { neededBy = it },
                label = { Text("Needed By (e.g., 2 hours)") },
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Emergency Priority", color = Color.White)
                Spacer(Modifier.weight(1f))
                Switch(
                    checked = priority,
                    onCheckedChange = { priority = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White)
                )
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    if (uid == null) return@Button
                    isSubmitting = true

                    scope.launch {
                        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                            if (location == null) {
                                scope.launch {
                                    Toast.makeText(ctx, "Could not get location", Toast.LENGTH_SHORT).show()
                                    isSubmitting = false
                                }
                                return@addOnSuccessListener
                            }
                            scope.launch {
                                try {
                                    val ref = db.collection("requests").document()
                                    val newRequest = Request(
                                        id = ref.id,
                                        requesterId = uid,
                                        requesterType = "hospital",
                                        bloodGroup = bloodGroup,
                                        unitsRequested = units.toIntOrNull() ?: 1,
                                        priority = if (priority) "emergency" else "normal",
                                        neededBy = neededBy,
                                        notes = notes,
                                        status = "open",
                                        createdAt = Timestamp.now()
                                    )

                                    ref.set(newRequest).await()

                                    RequestNotifier.notifyNewRequest(
                                        db = db,
                                        requestId = ref.id,
                                        bloodGroup = bloodGroup
                                    )
                                    Toast.makeText(ctx, "Request created successfully!", Toast.LENGTH_SHORT).show()
                                    onSuccess()
                                } catch (e: Exception) {
                                    Toast.makeText(ctx, e.message ?: "Failed to create request", Toast.LENGTH_LONG).show()
                                } finally {
                                    isSubmitting = false
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE91E63), contentColor = Color.White)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                } else {
                    Text("Submit Request")
                }
            }
        }
    }
}
