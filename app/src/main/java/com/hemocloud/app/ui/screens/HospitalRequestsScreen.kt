package com.hemocloud.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HospitalRequestsScreen(onBack: () -> Unit) {
    val uid = Firebase.auth.currentUser?.uid ?: return
    val db = Firebase.firestore

    var requests by remember { mutableStateOf<Map<String, List<Map<String, Any>>>>(emptyMap()) }

    LaunchedEffect(uid) {
        val result = mutableMapOf<String, MutableList<Map<String, Any>>>()
        db.collection("requests")
            .whereEqualTo("requesterId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .await()
            .map { doc -> doc.data.plus("id" to doc.id) }
            .groupByTo(result) { it["status"]?.toString() ?: "Unknown" }

        requests = result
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
                title = { Text("My Requests") },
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
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(it)
                .padding(16.dp)
        ) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                requests.forEach { (status, list) ->
                    item {
                        Text(
                            status.uppercase(),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = Color.White
                        )
                    }
                    items(list) { request ->
                        RequestCard(request)
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestCard(
    request: Map<String, Any>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A3A5A))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Blood Group: ${request["bloodGroup"]}", fontWeight = FontWeight.Bold, color = Color.White)
            Text("Units: ${request["unitsRequested"]}", color = Color.LightGray)
            Text("Priority: ${request["priority"]}", color = Color.LightGray)
            request["assignedDonorId"]?.let {
                Text("Donor Assigned", color = Color.Green)
            }
        }
    }
}