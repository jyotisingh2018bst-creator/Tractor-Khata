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
import com.example.data.*
import com.example.ui.main.MainViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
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
    var workType by remember { mutableStateOf("Ploughing") }
    var hoursStr by remember { mutableStateOf("1") }
    var minutesStr by remember { mutableStateOf("0") }
    var bighaStr by remember { mutableStateOf("0") }
    var rateStr by remember { mutableStateOf(settings?.defaultHourlyRate?.toString() ?: "500") }
    var notes by remember { mutableStateOf("") }

    val isBighaBased = workType == "Rotavator" || workType == "Ploughing (Bigha)"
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Farmer selector dropdown simplified as text or choices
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

                Text("Work Type:")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Ploughing", "Rotavator", "Trolley", "Other").forEach { type ->
                        FilterChip(
                            selected = workType == type,
                            onClick = { workType = type },
                            label = { Text(type) }
                        )
                    }
                }

                if (isBighaBased) {
                    OutlinedTextField(value = bighaStr, onValueChange = { bighaStr = it }, label = { Text("Land in Bigha") }, singleLine = true)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = hoursStr, onValueChange = { hoursStr = it }, label = { Text("Hours") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = minutesStr, onValueChange = { minutesStr = it }, label = { Text("Minutes") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                }

                OutlinedTextField(value = rateStr, onValueChange = { rateStr = it }, label = { Text("Rate (₹)") }, singleLine = true)
                Text("Calculated Bill: ₹$billAmount", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
                                tractorName = selectedTractor?.modelName ?: "",
                                driverId = selectedDriver?.id ?: "",
                                driverName = selectedDriver?.name ?: "",
                                workType = workType,
                                hours = hours,
                                minutes = minutes,
                                bigha = bigha,
                                rate = rate,
                                billAmount = billAmount,
                                notes = notes
                            )
                        )
                    }
                },
                enabled = selectedFarmer != null
            ) {
                Text("Save Work")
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
    var workType by remember { mutableStateOf("Ploughing") }
    var secondsElapsed by remember { mutableStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning) {
            delay(1000L)
            secondsElapsed++
        }
    }

    val hours = secondsElapsed / 3600
    val minutes = (secondsElapsed % 3600) / 60
    val seconds = secondsElapsed % 60
    val rate = settings?.defaultHourlyRate ?: 500.0
    val billAmount = (hours + minutes / 60.0 + seconds / 3600.0) * rate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Live Work Timer") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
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

                Text("Estimated Bill: ₹${String.format(Locale.getDefault(), "%.2f", billAmount)}")

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!isRunning) {
                        Button(onClick = { isRunning = true }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Text("Start")
                        }
                    } else {
                        Button(onClick = { isRunning = false }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                            Icon(Icons.Default.Pause, contentDescription = null)
                            Text("Pause")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedFarmer != null && secondsElapsed > 0) {
                        onSave(
                            WorkRecord(
                                farmerId = selectedFarmer!!.id,
                                farmerName = selectedFarmer!!.name,
                                tractorId = selectedTractor?.id ?: "",
                                tractorName = selectedTractor?.modelName ?: "",
                                workType = workType,
                                hours = hours,
                                minutes = minutes + if (seconds > 30) 1 else 0,
                                rate = rate,
                                billAmount = billAmount,
                                notes = "Recorded via Live Timer"
                            )
                        )
                    }
                },
                enabled = selectedFarmer != null && secondsElapsed > 0 && !isRunning
            ) {
                Text("Save Timer Work")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
