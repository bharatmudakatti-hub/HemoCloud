package com.hemocloud.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportScreen(onBack: () -> Unit = {}) {
    val ctx = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    val scope = rememberCoroutineScope()

    var issueText by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Support & FAQ") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFB71C1C),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FAQSection()

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Report an Issue",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = issueText,
                        onValueChange = { issueText = it },
                        label = { Text("Please describe your issue in detail") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@hemocloud.app")).apply {
                                        putExtra(Intent.EXTRA_SUBJECT, "HemoCloud App Support Request")
                                        putExtra(Intent.EXTRA_TEXT, issueText)
                                    }
                                    ctx.startActivity(Intent.createChooser(intent, "Send Email"))
                                } catch (e: Exception) {
                                    Toast.makeText(ctx, "No email app found.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("Email Support")
                        }
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (issueText.isBlank()) {
                                    Toast.makeText(ctx, "Please describe the issue before submitting.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (uid == null) {
                                    Toast.makeText(ctx, "You must be logged in to submit a ticket.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                scope.launch {
                                    isSubmitting = true
                                    try {
                                        val ticket = mapOf(
                                            "userId" to uid,
                                            "text" to issueText.trim(),
                                            "status" to "open",
                                            "createdAt" to Timestamp.now()
                                        )
                                        db.collection("supportTickets").add(ticket).await()
                                        Toast.makeText(ctx, "Support ticket submitted successfully!", Toast.LENGTH_SHORT).show()
                                        issueText = ""
                                    } catch (e: Exception) {
                                        Toast.makeText(ctx, "Submission failed: ${e.message}", Toast.LENGTH_LONG).show()
                                    } finally {
                                        isSubmitting = false
                                    }
                                }
                            },
                            enabled = !isSubmitting
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Text("Submit Ticket")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FAQSection() {
    Column {
        Text(
            "Frequently Asked Questions",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        FAQItem(
            question = "How do I update my profile information?",
            answer = "From the dashboard, tap 'Manage Profile'. You can edit your details there and tap 'Save'."
        )
        Spacer(Modifier.height(8.dp))
        FAQItem(
            question = "How often am I eligible to donate blood?",
            answer = "Typically, you are eligible to donate whole blood every 90 days (approximately 3 months)."
        )
    }
}

@Composable
private fun FAQItem(question: String, answer: String) {
    Column {
        Text(text = question, style = MaterialTheme.typography.titleMedium)
        Text(text = answer, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
    }
}
