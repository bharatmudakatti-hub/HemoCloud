package com.hemocloud.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hemocloud.app.data.model.BloodInventory
import com.hemocloud.app.viewmodel.AdminViewModel

private val DarkPrimary = Color(0xFF1C2A4D)
private val DarkSecondary = Color(0xFF2A3A6A)
private val AccentColor = Color(0xFFE91E63)
private val TextColor = Color.White
private val TextColorSecondary = Color.White.copy(alpha = 0.7f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminInventoryScreen(
    onBack: () -> Unit,
    viewModel: AdminViewModel = viewModel()
) {
    val inventory by viewModel.bloodInventory.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var showUpdateDialog by remember { mutableStateOf(false) }
    var selectedInventory by remember { mutableStateOf<BloodInventory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.fetchBloodInventory()
    }

    Scaffold(
        containerColor = DarkPrimary,
        topBar = {
            TopAppBar(
                title = { Text("Blood Inventory", color = TextColor, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = AccentColor,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Blood Type")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = AccentColor)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(inventory) { inventoryItem ->
                        InventoryCard(
                            inventory = inventoryItem,
                            onUpdate = {
                                selectedInventory = inventoryItem
                                showUpdateDialog = true
                            }
                        )
                    }
                }
            }
        }
    }

    if (showUpdateDialog) {
        InventoryEditDialog(
            inventory = selectedInventory,
            onDismiss = { showUpdateDialog = false },
            onConfirm = { updated ->
                viewModel.updateBloodInventory(updated)
                showUpdateDialog = false
            }
        )
    }

    if (showAddDialog) {
        InventoryEditDialog(
            inventory = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { newInv ->
                viewModel.updateBloodInventory(newInv)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryEditDialog(
    inventory: BloodInventory?,
    onDismiss: () -> Unit,
    onConfirm: (BloodInventory) -> Unit
) {
    var units by remember { mutableStateOf(inventory?.units?.toString() ?: "0") }
    val bloodGroups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
    var selectedGroup by remember { mutableStateOf(inventory?.bloodType ?: bloodGroups[0]) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSecondary,
        title = { Text(if (inventory == null) "Add New Stock" else "Modify Stock: ${inventory.bloodType}", color = TextColor) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (inventory == null) {
                    Text("Select Blood Group:", color = TextColorSecondary)
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = selectedGroup,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentColor,
                                unfocusedBorderColor = TextColorSecondary,
                                focusedTextColor = TextColor,
                                unfocusedTextColor = TextColor
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier.background(DarkSecondary)
                        ) {
                            bloodGroups.forEach { group ->
                                DropdownMenuItem(
                                    text = { Text(group, color = TextColor) },
                                    onClick = {
                                        selectedGroup = group
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                
                Text("Enter current units:", color = TextColorSecondary)
                OutlinedTextField(
                    value = units,
                    onValueChange = { if (it.all { char -> char.isDigit() }) units = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentColor,
                        unfocusedBorderColor = TextColorSecondary,
                        focusedTextColor = TextColor,
                        unfocusedTextColor = TextColor,
                        cursorColor = AccentColor
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalInv = inventory?.copy(units = units.toIntOrNull() ?: 0)
                        ?: BloodInventory(bloodType = selectedGroup, units = units.toIntOrNull() ?: 0)
                    onConfirm(finalInv)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentColor)
            ) {
                Text("Save Changes", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextColorSecondary)
            }
        }
    )
}

@Composable
fun InventoryCard(
    inventory: BloodInventory,
    onUpdate: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onUpdate),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSecondary),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = inventory.bloodType,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AccentColor,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Blood Group",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextColorSecondary
                )
            }
            
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${inventory.units} Units",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextColor,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = null,
                        tint = AccentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Edit Stock",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentColor
                    )
                }
            }
        }
    }
}
