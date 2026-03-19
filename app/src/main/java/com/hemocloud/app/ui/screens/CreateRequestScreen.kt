
package com.hemocloud.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.hemocloud.app.data.RequestNotifier
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRequestScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val uid = Firebase.auth.currentUser?.uid ?: return
    val db = Firebase.firestore
    val scope = rememberCoroutineScope()

    var bloodGroup by remember { mutableStateOf<String?>(null) }
    var units by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { snap ->
                bloodGroup = snap.getString("bloodGroup")
            }
    }

    suspend fun createRequest() {
        if (bloodGroup == null) {
            Toast.makeText(ctx, "Your blood group is not set.", Toast.LENGTH_SHORT).show()
            return
        }
        if (units.isBlank() || units.toIntOrNull() == null || units.toInt() <= 0) {
            Toast.makeText(ctx, "Please enter a valid number of units.", Toast.LENGTH_SHORT).show()
            return
        }

        isSubmitting = true
        try {
            val request = hashMapOf(
                "requesterId" to uid,
                "bloodGroup" to bloodGroup,
                "unitsRequested" to units.toInt(),
                "status" to "open",
                "createdAt" to Timestamp.now(),
                "requesterType" to "patient"
            )

            val docRef = db.collection("requests").add(request).await()
            RequestNotifier.notifyNewRequest(
                db = db,
                requestId = docRef.id,
                bloodGroup = bloodGroup!!
            )
            Toast.makeText(ctx, "Request created successfully!", Toast.LENGTH_SHORT).show()
            onBack()
        } catch (e: Exception) {
            Toast.makeText(ctx, "Failed to create request: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            isSubmitting = false
        }
    }

    val gradient = Brush.verticalGradient(
        listOf(
            Color(0xFF4A0D3A),
            Color(0xFF102A43),
            Color(0xFF071A2D)
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Blood Request") },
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
        Box(modifier = Modifier.fillMaxSize().background(gradient)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OutlinedTextField(
                    value = units,
                    onValueChange = { units = it },
                    label = { Text("Units of Blood Needed") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.LightGray,
                        focusedLabelColor = Color.White,
                        unfocusedLabelColor = Color.LightGray
                    )
                )

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        scope.launch {
                            createRequest()
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    } else {
                        Text("Submit Request")
                    }
                }
            }
        }
    }
}
