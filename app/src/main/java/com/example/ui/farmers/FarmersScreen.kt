package com.example.ui.farmers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.main.MainViewModel
import com.example.utils.PdfGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmersScreen(
    viewModel: MainViewModel,
    farmers: List<Farmer>,
    workRecords: List<WorkRecord>,
    payments: List<Payment>
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedFarmerForDetail by remember { mutableStateOf<Farmer?>(null) }
    var selectedFarmerForPayment by remember { mutableStateOf<Farmer?>(null) }

    val filteredFarmers = farmers.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
                it.village.contains(searchQuery, ignoreCase = true) ||
                it.phone.contains(searchQuery)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Farmer Management", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Farmer")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search by name, village or phone...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            if (filteredFarmers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "No farmers found. Tap + to add one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredFarmers) { farmer ->
                        FarmerCard(
                            farmer = farmer,
                            onClick = { selectedFarmerForDetail = farmer },
                            onPaymentClick = { selectedFarmerForPayment = farmer }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditFarmerDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, village ->
                viewModel.saveFarmer(
                    Farmer(name = name, phone = phone, village = village),
                    onSuccess = { showAddDialog = false }
                )
            }
        )
    }

    selectedFarmerForDetail?.let { farmer ->
        FarmerDetailDialog(
            farmer = farmer,
            workRecords = workRecords.filter { it.farmerId == farmer.id },
            payments = payments.filter { it.farmerId == farmer.id },
            onDismiss = { selectedFarmerForDetail = null },
            onDelete = {
                viewModel.deleteFarmer(farmer.id) { selectedFarmerForDetail = null }
            },
            viewModel = viewModel
        )
    }

    selectedFarmerForPayment?.let { farmer ->
        AddPaymentDialog(
            farmer = farmer,
            onDismiss = { selectedFarmerForPayment = null },
            onSave = { amount, mode, txnId, notes ->
                viewModel.savePayment(
                    Payment(
                        farmerId = farmer.id,
                        farmerName = farmer.name,
                        amount = amount,
                        paymentMode = mode,
                        transactionId = txnId,
                        notes = notes
                    ),
                    onSuccess = { selectedFarmerForPayment = null }
                )
            }
        )
    }
}

@Composable
fun FarmerCard(
    farmer: Farmer,
    onClick: () -> Unit,
    onPaymentClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = farmer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(text = "Village: ${farmer.village.ifBlank { "N/A" }} • Ph: ${farmer.phone.ifBlank { "N/A" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onPaymentClick) {
                    Icon(Icons.Default.Payment, contentDescription = "Receive Payment", tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "Bill: ₹${farmer.totalBill}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(text = "Hours: ${farmer.totalHours}h ${farmer.totalMinutes}m", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "Balance: ₹${farmer.remainingBalance}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = if (farmer.remainingBalance > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    Text(text = "Bigha: ${farmer.totalBigha}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun AddEditFarmerDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Farmer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Farmer Name *") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true)
                OutlinedTextField(value = village, onValueChange = { village = it }, label = { Text("Village / Location") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, phone, village) },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddPaymentDialog(
    farmer: Farmer,
    onDismiss: () -> Unit,
    onSave: (Double, String, String, String) -> Unit
) {
    var amountStr by remember { mutableStateOf("") }
    var paymentMode by remember { mutableStateOf("Cash") }
    var transactionId by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Receive Payment from ${farmer.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Amount (₹) *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = paymentMode == "Cash", onClick = { paymentMode = "Cash" }, label = { Text("Cash") })
                    FilterChip(selected = paymentMode == "UPI", onClick = { paymentMode = "UPI" }, label = { Text("UPI") })
                }
                if (paymentMode == "UPI") {
                    OutlinedTextField(value = transactionId, onValueChange = { transactionId = it }, label = { Text("UPI Transaction ID") }, singleLine = true)
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (Optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountStr.toDoubleOrNull() ?: 0.0
                    if (amount > 0) onSave(amount, paymentMode, transactionId, notes)
                },
                enabled = (amountStr.toDoubleOrNull() ?: 0.0) > 0
            ) {
                Text("Receive")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun FarmerDetailDialog(
    farmer: Farmer,
    workRecords: List<WorkRecord>,
    payments: List<Payment>,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    viewModel: MainViewModel
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(farmer.name, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Phone: ${farmer.phone.ifBlank { "N/A" }}")
                            Text("Village: ${farmer.village.ifBlank { "N/A" }}")
                            Text("Total Bill: ₹${farmer.totalBill}")
                            Text("Total Received: ₹${farmer.totalReceived}")
                            Text("Balance Due: ₹${farmer.remainingBalance}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Work History (${workRecords.size}):", fontWeight = FontWeight.Bold)
                }

                items(workRecords) { work ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("${work.workType} - ₹${work.billAmount}", fontWeight = FontWeight.Bold)
                            val detail = if (work.bigha > 0) "${work.bigha} Bigha" else "${work.hours}h ${work.minutes}m"
                            Text("Detail: $detail • Tractor: ${work.tractorName}")
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Payments (${payments.size}):", fontWeight = FontWeight.Bold)
                }

                items(payments) { payment ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("₹${payment.amount} via ${payment.paymentMode}", fontWeight = FontWeight.Bold)
                            if (payment.transactionId.isNotBlank()) Text("Txn ID: ${payment.transactionId}")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val pdfFile = PdfGenerator.generateFarmerStatementPdf(context, farmer, workRecords, payments)
                    if (pdfFile != null) {
                        PdfGenerator.sharePdf(context, pdfFile, farmer.name)
                    }
                }) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF Statement")
                }
                TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text("Delete")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
