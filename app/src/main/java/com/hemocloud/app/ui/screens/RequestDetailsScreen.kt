package com.hemocloud.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.hemocloud.app.viewmodel.NotificationViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestDetailsScreen(
    requestId: String,
    type: String,
    onBack: () -> Unit
) {
    var requestData by remember { mutableStateOf<Map<String, Any>?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val notificationViewModel = NotificationViewModel()

    LaunchedEffect(requestId) {
        if (requestId.isNotEmpty()) {
            val db = Firebase.firestore
            try {
                val document = db.collection("requests").document(requestId).get().await()
                requestData = document.data
            } catch (e: Exception) {
            } finally {
                isLoading = false
            }
        } else {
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Request Details") },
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
        Box(modifier = Modifier
            .fillMaxSize()
            .background(gradient)
            .padding(padding)) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (requestData != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text("Blood Group: ${requestData?.get("bloodGroup")}", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Units Requested: ${requestData?.get("unitsRequested")}", color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Status: ${requestData?.get("status")}", color = Color.White)

                    Spacer(modifier = Modifier.height(16.dp))

                    if (type == "donor" && requestData?.get("status") == "open") {
                        Button(onClick = {
                            scope.launch {
                                val db = Firebase.firestore
                                val requesterId = requestData?.get("requesterId")?.toString() ?: ""
                                
                                db.collection("requests").document(requestId).update("status", "accepted").await()
                                
                                if (requesterId.isNotEmpty()) {
                                    notificationViewModel.sendNotification(
                                        userId = requesterId,
                                        message = "Someone is ready to donate for your blood request.",
                                        requestId = requestId,
                                        type = "request_accepted"
                                    )
                                }
                                
                                val admins = db.collection("users").whereEqualTo("role", "admin").get().await()
                                admins.documents.forEach { admin ->
                                    notificationViewModel.sendNotification(
                                        userId = admin.id,
                                        message = "Someone is ready to donate for a blood request.",
                                        requestId = requestId,
                                        type = "admin_notification"
                                    )
                                }
                                onBack()
                            }
                        }) {
                            Text("Accept Request")
                        }
                    }
                }
            } else {
                Text("Request not found.", color = Color.White, modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}
