package com.hemocloud.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hemocloud.app.data.model.Request
import com.hemocloud.app.viewmodel.AdminViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminRequestsScreen(
    onBack: () -> Unit,
    viewModel: AdminViewModel = viewModel()
) {
    val requests by viewModel.requests.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var filterStatus by remember { mutableStateOf("All") }
    val hasError by viewModel.hasError.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.fetchRequests()
    }

    val filteredRequests = if (filterStatus == "All") {
        requests
    } else {
        requests.filter { it.status == filterStatus }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Requests") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(onClick = { filterStatus = "All" }) { Text("All") }
                Button(onClick = { filterStatus = "Pending" }) { Text("Pending") }
                Button(onClick = { filterStatus = "Assigned" }) { Text("Assigned") }
                Button(onClick = { filterStatus = "Fulfilled" }) { Text("Fulfilled") }
            }
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            } else if (hasError) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Failed to load requests.")
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { viewModel.fetchRequests() }) {
                            Text("Retry")
                        }
                    }
                }
            }else {
                LazyColumn(
                    modifier = Modifier.padding(16.dp)
                ) {
                    items(filteredRequests) { request ->
                        RequestCard(request = request, viewModel = viewModel)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}
@Composable
fun RequestCard(request: Request, viewModel: AdminViewModel) {
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded },
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = request.patientName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = request.status,
                    color = getStatusColor(request.status)
                )
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Hospital: ${request.hospitalName}")
                Text("Blood Type: ${request.bloodGroup}")
                Text("Requested Units: ${request.unitsRequested}")
                if (request.assignedDonorId != null) {
                    Text("Assigned Donor ID: ${request.assignedDonorId}")
                }


                if (request.status == "Assigned") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            viewModel.updateRequestStatus(request, "Fulfilled")
                        }
                    ) {
                        Text("Mark as Donated")
                    }
                }
            }
        }
    }
}

fun formatDate(timeInMillis: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(timeInMillis))
}

@Composable
fun getStatusColor(status: String) = when (status) {
    "Pending" -> MaterialTheme.colorScheme.primary
    "Assigned" -> MaterialTheme.colorScheme.secondary
    "Fulfilled" -> MaterialTheme.colorScheme.tertiary
    "Cancelled" -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurface
}
