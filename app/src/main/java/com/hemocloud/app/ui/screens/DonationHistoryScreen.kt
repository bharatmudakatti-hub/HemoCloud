package com.hemocloud.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun DonationHistoryScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    val uid = FirebaseAuth.getInstance().currentUser?.uid

    var items by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun normalizeDonationDoc(doc: DocumentSnapshot): Map<String, Any>? {
        val data = doc.data ?: return null
        val date = (data["date"] as? Timestamp)?.toDate()
        val bg = (data["bloodGroup"] as? String) ?: (data["bloodGroup"] ?: "-")
        val units = (data["units"] as? Number)?.toInt() ?: (data["unitsRequested"] as? Number)?.toInt() ?: 1
        val status = (data["status"] as? String) ?: "completed"
        return mapOf(
            "id" to doc.id,
            "date" to (date ?: Date(0)),
            "bloodGroup" to bg,
            "units" to units,
            "status" to status,
            "source" to "donation"
        )
    }

    fun normalizeAssignedRequestDoc(doc: DocumentSnapshot): Map<String, Any>? {
        val data = doc.data ?: return null
        val date = (data["assignedAt"] as? Timestamp)?.toDate() ?: (data["createdAt"] as? Timestamp)?.toDate()
        val bg = (data["bloodGroup"] as? String) ?: "-"
        val units = (data["unitsRequested"] as? Number)?.toInt() ?: 1
        val status = (data["status"] as? String) ?: "assigned"
        return mapOf(
            "id" to doc.id,
            "date" to (date ?: Date(0)),
            "bloodGroup" to bg,
            "units" to units,
            "status" to status,
            "source" to "request"
        )
    }

    DisposableEffect(uid) {
        if (uid == null) {
            loading = false
            onDispose { }
        } else {
            loading = true
            errorMsg = null

            var donationsState by mutableStateOf<List<Map<String, Any>>>(emptyList())
            var requestsState by mutableStateOf<List<Map<String, Any>>>(emptyList())

            val dListener = db.collection("donations")
                .whereEqualTo("donorId", uid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        errorMsg = err.message
                        loading = false
                        return@addSnapshotListener
                    }
                    donationsState = snap?.documents?.mapNotNull { normalizeDonationDoc(it) } ?: emptyList()
                    val merged = (donationsState + requestsState).sortedByDescending { (it["date"] as? Date)?.time ?: 0L }
                    items = merged
                    loading = false
                }

            val rListener = db.collection("requests")
                .whereEqualTo("assignedDonorId", uid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        errorMsg = err.message
                        loading = false
                        return@addSnapshotListener
                    }
                    requestsState = snap?.documents
                        ?.filter { (it.getString("status") ?: "open") in listOf("assigned", "confirmed") }
                        ?.mapNotNull { normalizeAssignedRequestDoc(it) } ?: emptyList()

                    val merged = (donationsState + requestsState).sortedByDescending { (it["date"] as? Date)?.time ?: 0L }
                    items = merged
                    loading = false
                }

            onDispose {
                try {
                    dListener.remove()
                } catch (_: Exception) {
                }
                try {
                    rListener.remove()
                } catch (_: Exception) {
                }
            }
        }
    }

    val bg = Brush.linearGradient(
        listOf(Color(0xFF4A0D3A), Color(0xFF102A43), Color(0xFF071A2D))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = "Donation History",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }

            when {
                loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                errorMsg != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Error: $errorMsg",
                            color = Color.White
                        )
                    }
                }

                items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "No donation history found.",
                            color = Color.Gray
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items, key = { it["id"] as? String ?: UUID.randomUUID().toString() }) { entry ->
                            DonationHistoryItem(
                                donation = entry,
                                onShare = { shareText ->
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    ctx.startActivity(Intent.createChooser(intent, "Share Donation Summary"))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DonationHistoryItem(donation: Map<String, Any>, onShare: (String) -> Unit) {
    val date = donation["date"] as? Date
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    val formattedDate = date?.let { sdf.format(it) } ?: "Unknown date"
    val bloodGroup = donation["bloodGroup"] as? String ?: "N/A"
    val units = (donation["units"] as? Number)?.toInt() ?: 1
    val status = donation["status"] as? String ?: "Completed"
    val source = donation["source"] as? String ?: "donation"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                val shareText = if (source == "donation") {
                    "I donated blood on $formattedDate — $units unit(s), Group $bloodGroup."
                } else {
                    "I was assigned to a blood request on $formattedDate — $units unit(s), Group $bloodGroup."
                }
                onShare(shareText)
            },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2540))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (source == "donation") "Donation • Group $bloodGroup" else "Assigned Request • Group $bloodGroup",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.LightGray
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$units Unit(s)",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = status.replaceFirstChar { it.titlecase(Locale.getDefault()) },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray
                )
            }
        }
    }
}
