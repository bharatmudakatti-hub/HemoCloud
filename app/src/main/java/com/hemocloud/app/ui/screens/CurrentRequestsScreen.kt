package com.hemocloud.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrentRequestsScreen(
    onBack: () -> Unit = {},
    onNavigateToDetails: (requestId: String, type: String) -> Unit
) {
    val ctx = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    val scope = rememberCoroutineScope()

    var donorBloodGroup by remember { mutableStateOf<String?>(null) }
    var lastDonationDate by remember { mutableStateOf<Timestamp?>(null) }
    var requests by remember { mutableStateOf<List<DocumentSnapshot>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var acceptingId by remember { mutableStateOf<String?>(null) }
    var isEligible by remember { mutableStateOf(true) }
    var eligibilityMessage by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        try {
            if (uid == null) {
                Toast.makeText(ctx, "Not signed in.", Toast.LENGTH_SHORT).show()
                loading = false
                return@LaunchedEffect
            }

            val userDoc = db.collection("users").document(uid).get().await()
            donorBloodGroup = userDoc.getString("bloodGroup")
            lastDonationDate = userDoc.getTimestamp("lastDonationDate")

            if (donorBloodGroup.isNullOrBlank()) {
                Toast.makeText(ctx, "Please set your blood group in profile.", Toast.LENGTH_LONG).show()
                loading = false
                return@LaunchedEffect
            }

            lastDonationDate?.let { lastDate ->
                val calendar = Calendar.getInstance()
                calendar.time = lastDate.toDate()
                calendar.add(Calendar.MONTH, 3)
                val nextEligibleDate = calendar.time
                val now = Date()

                if (now.before(nextEligibleDate)) {
                    isEligible = false
                    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                    eligibilityMessage = "You can donate again after ${sdf.format(nextEligibleDate)}"
                }
            }

            if (isEligible) {
                val snap = db.collection("requests")
                    .whereEqualTo("status", "open")
                    .whereEqualTo("bloodGroup", donorBloodGroup)
                    .get()
                    .await()

                requests = snap.documents.sortedByDescending { doc ->
                    (doc.get("createdAt") as? Timestamp)?.toDate()?.time ?: 0L
                }
            }
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                Toast.makeText(ctx, "Index required.", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(ctx, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        } finally {
            loading = false
        }
    }

    suspend fun acceptRequest(requestId: String): Boolean {
        if (uid == null || !isEligible) return false
        acceptingId = requestId
        return try {
            db.runTransaction { tr ->
                val ref = db.collection("requests").document(requestId)
                val snap = tr.get(ref)
                val status = snap.getString("status")
                if (status != "open") throw Exception("Request no longer open.")
                tr.update(ref, mapOf(
                    "assignedDonorId" to uid,
                    "status" to "assigned",
                    "assignedAt" to Timestamp.now()
                ))
            }.await()
            requests = requests.filterNot { it.id == requestId }
            true
        } catch (e: Exception) {
            Toast.makeText(ctx, e.message ?: "Could not accept request.", Toast.LENGTH_LONG).show()
            false
        } finally {
            acceptingId = null
        }
    }

    val gradient = Brush.verticalGradient(listOf(Color(0xFF4A0D3A), Color(0xFF102A43), Color(0xFF071A2D)))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Current Blood Requests") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        },
        containerColor = Color.Transparent
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().background(gradient)) {
            when {
                loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color.White)
                }
                !isEligible -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Not Eligible to Donate", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(eligibilityMessage, color = Color.LightGray, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                requests.isEmpty() -> {
                    Text("No open requests for $donorBloodGroup.", modifier = Modifier.align(Alignment.Center), color = Color.White)
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        items(requests, key = { it.id }) { doc ->
                            RequestCard(
                                doc = doc,
                                isAccepting = acceptingId == doc.id,
                                onAccept = {
                                    scope.launch {
                                        if (acceptRequest(doc.id)) {
                                            Toast.makeText(ctx, "Request accepted!", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onClick = { onNavigateToDetails(doc.id, doc.getString("requesterType") ?: "patient") }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestCard(doc: DocumentSnapshot, isAccepting: Boolean, onAccept: () -> Unit, onClick: () -> Unit) {
    val data = doc.data ?: return
    val bg = data["bloodGroup"] ?: "-"
    val units = (data["unitsRequested"] as? Number)?.toInt() ?: 1
    val type = data["requesterType"] ?: "patient"
    val createdAt = (data["createdAt"] as? Timestamp)?.toDate()
    val sdf = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A3A5A))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Blood Group: $bg", fontWeight = FontWeight.Bold, color = Color.White)
            Text("$units unit(s) needed by $type", color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(createdAt?.let { sdf.format(it) } ?: "", style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onAccept,
                enabled = !isAccepting,
                modifier = Modifier.align(Alignment.End),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE91E63), contentColor = Color.White)
            ) {
                if (isAccepting) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                else Text("Accept Request")
            }
        }
    }
}
