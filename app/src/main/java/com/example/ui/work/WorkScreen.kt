package com.example.ui.work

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.main.MainViewModel
import kotlinx.coroutines.delay
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkScreen(
    viewModel: MainViewModel,
    workRecords: List<WorkRecord>,
    farmers: List<Farmer>,
    tractors: List<Tractor>,
    drivers: List<Driver>,
    settings: UserSettings?
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Work Management & Hisab", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FloatingActionButton(
                    onClick = { showTimerDialog = true },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ) {
                    Icon(Icons.Default.Timer, contentDescription = "Work Timer")
                }
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Manual Work")
                }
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
            if (workRecords.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "No work records recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(workRecords) { work ->
                        WorkRecordCard(
                            work = work,
                            onDelete = {
                                viewModel.deleteWorkRecord(work.id, work.farmerId) {}
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddWorkRecordDialog(
            farmers = farmers,
            tractors = tractors,
            drivers = drivers,
            settings = settings,
            onDismiss = { showAddDialog = false },
            onSave = { record ->
                viewModel.saveWorkRecord(record) { showAddDialog = false }
            }
        )
    }

    if (showTimerDialog) {
        WorkTimerDialog(
            farmers = farmers,
            tractors = tractors,
            drivers = drivers,
            settings = settings,
            onDismiss = { showTimerDialog = false },
            onSave = { record ->
                viewModel.saveWorkRecord(record) { showTimerDialog = false }
            }
        )
    }
}

@Composable
fun WorkRecordCard(
    work: WorkRecord,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
                    Text(text = work.farmerName.ifBlank { "Farmer" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(text = "Type: ${work.workType} • Tractor: ${work.tractorName.ifBlank { "N/A" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val detail = if (work.bigha > 0) "${work.bigha} Bigha @ ₹${work.rate}" else "${work.hours}h ${work.minutes}m @ ₹${work.rate}/hr"
                Text(text = detail, style = MaterialTheme.typography.bodyMedium)
                Text(text = "₹${work.billAmount}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun AddWorkRecordDialog(
    farmers: List<Farmer>,
    tractors: List<Tractor>,
    drivers: List<Driver>,
    settings: UserSettings?,
    onDismiss: () -> Unit,
    onSave: (WorkRecord) -> Unit
) {
    var selectedFarmer by remember { mutableStateOf(farmers.firstOrNull()) }
    var selectedTractor by remember { mutableStateOf(tractors.firstOrNull()) }
    var selectedDriver by remember { mutableStateOf(drivers.firstOrNull()) }
    var workType by remember { mutableStateOf("Rotavator") }
    
    var rateStr by remember { mutableStateOf(WORK_TYPE_RATES[workType]?.toString() ?: "1200") }
    var hoursStr by remember { mutableStateOf("1") }
    var minutesStr by remember { mutableStateOf("0") }
    var bighaStr by remember { mutableStateOf("1") }

    // When workType changes, update rate automatically unless user customized it
    LaunchedEffect(workType) {
        rateStr = WORK_TYPE_RATES[workType]?.toString() ?: "500"
    }

    val isBighaBased = workType in listOf("Rotavator", "Cultivator", "Harrow", "Plough")
    val rate = rateStr.toDoubleOrNull() ?: 0.0
    val hours = hoursStr.toIntOrNull() ?: 0
    val minutes = minutesStr.toIntOrNull() ?: 0
    val bigha = bighaStr.toDoubleOrNull() ?: 0.0

    val billAmount = if (isBighaBased && bigha > 0) {
        bigha * rate
    } else {
        (hours + minutes / 60.0) * rate
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Manual Work Record") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("Select Farmer:", fontWeight = FontWeight.Bold)
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        farmers.take(4).forEach { farmer ->
                            FilterChip(
                                selected = selectedFarmer?.id == farmer.id,
                                onClick = { selectedFarmer = farmer },
                                label = { Text(farmer.name) }
                            )
                        }
                    }
                }
                item {
                    Text("Work Type & Default Rates:")
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WORK_TYPE_RATES.keys.chunked(2).forEach { rowTypes ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowTypes.forEach { type ->
                                    FilterChip(
                                        selected = workType == type,
                                        onClick = { workType = type },
                                        label = { Text("$type (₹${WORK_TYPE_RATES[type]})") }
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = bighaStr,
                        onValueChange = { bighaStr = it },
                        label = { Text("Land Area (Bigha)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hoursStr,
                            onValueChange = { hoursStr = it },
                            label = { Text("Hours") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = minutesStr,
                            onValueChange = { minutesStr = it },
                            label = { Text("Minutes") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = { Text("Rate (₹) - Customizable") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    val bighaVal = bighaStr.toDoubleOrNull() ?: 0.0
                    val rateVal = rateStr.toDoubleOrNull() ?: 0.0
                    val hoursVal = hoursStr.toIntOrNull() ?: 0
                    val minsVal = minutesStr.toIntOrNull() ?: 0
                    val totalCalcBill = if (bighaVal > 0) bighaVal * rateVal else (hoursVal + minsVal / 60.0) * rateVal
                    Text(
                        "Total Calculated Bill: ₹${String.format(Locale.getDefault(), "%.2f", totalCalcBill)}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 16.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedFarmer != null) {
                        onSave(
                            WorkRecord(
                                farmerId = selectedFarmer!!.id,
                                farmerName = selectedFarmer!!.name,
                                tractorId = selectedTractor?.id ?: "",
                                tractorName = selectedTractor?.modelName ?: "Tractor 1",
                                driverId = selectedDriver?.id ?: "",
                                driverName = selectedDriver?.name ?: "Driver",
                                workType = workType,
                                hours = hours,
                                minutes = minutes,
                                bigha = bigha,
                                rate = rate,
                                billAmount = billAmount,
                                notes = "Added via Work Menu"
                            )
                        )
                    }
                },
                enabled = selectedFarmer != null
            ) {
                Text("Save Work & Update Hisab")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun WorkTimerDialog(
    farmers: List<Farmer>,
    tractors: List<Tractor>,
    drivers: List<Driver>,
    settings: UserSettings?,
    onDismiss: () -> Unit,
    onSave: (WorkRecord) -> Unit
) {
    var selectedFarmer by remember { mutableStateOf(farmers.firstOrNull()) }
    var selectedTractor by remember { mutableStateOf(tractors.firstOrNull()) }
    var workType by remember { mutableStateOf("Plough") }
    var rateStr by remember { mutableStateOf(WORK_TYPE_RATES["Plough"]?.toString() ?: "1100") }
    var secondsElapsed by remember { mutableStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }
    var showQrPayment by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning) {
            delay(1000L)
            secondsElapsed++
        }
    }

    val hours = secondsElapsed / 3600
    val minutes = (secondsElapsed % 3600) / 60
    val seconds = secondsElapsed % 60
    val rate = rateStr.toDoubleOrNull() ?: 1100.0
    val billAmount = (hours + minutes / 60.0 + seconds / 3600.0) * rate

    val upiId = settings?.upiId ?: "tractorbook@upi"
    val qrUrl = "https://api.qrserver.com/v1/create-qr-code/?size=220x220&data=upi://pay?pa=$upiId&pn=TractorBook&am=$billAmount&cu=INR"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (showQrPayment) "Scan QR to Pay" else "Live Work Timer") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!showQrPayment) {
                    Text("Farmer: ${selectedFarmer?.name ?: "Select Farmer"}", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        farmers.take(3).forEach { farmer ->
                            FilterChip(
                                selected = selectedFarmer?.id == farmer.id,
                                onClick = { selectedFarmer = farmer },
                                label = { Text(farmer.name) }
                            )
                        }
                    }

                    Text(
                        text = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds),
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text("Calculated Bill: ₹${String.format(Locale.getDefault(), "%.2f", billAmount)}", fontWeight = FontWeight.Bold)

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (!isRunning) {
                            Button(onClick = { isRunning = true }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Text("Start")
                            }
                        } else {
                            Button(onClick = { isRunning = false }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                                Icon(Icons.Default.Pause, contentDescription = null)
                                Text("Stop / Pause")
                            }
                        }
                    }
                } else {
                    // QR Payment view
                    Text("Amount to Pay: ₹${String.format(Locale.getDefault(), "%.2f", billAmount)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    AsyncImage(
                        model = qrUrl,
                        contentDescription = "UPI QR Code",
                        modifier = Modifier.size(200.dp)
                    )
                    Text("Scan with Google Pay, PhonePe or Paytm", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!showQrPayment && secondsElapsed > 0 && !isRunning) {
                    Button(onClick = { showQrPayment = true }) {
                        Icon(Icons.Default.QrCode, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Show QR")
                    }
                }
                Button(
                    onClick = {
                        if (selectedFarmer != null && secondsElapsed > 0) {
                            onSave(
                                WorkRecord(
                                    farmerId = selectedFarmer!!.id,
                                    farmerName = selectedFarmer!!.name,
                                    tractorId = selectedTractor?.id ?: "",
                                    tractorName = selectedTractor?.modelName ?: "Tractor",
                                    workType = workType,
                                    hours = hours,
                                    minutes = minutes + if (seconds > 30) 1 else 0,
                                    rate = rate,
                                    billAmount = billAmount,
                                    notes = "Timer Work Saved to Hisab"
                                )
                            )
                        }
                    },
                    enabled = selectedFarmer != null && secondsElapsed > 0 && !isRunning
                ) {
                    Text("Save to Hisab")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
