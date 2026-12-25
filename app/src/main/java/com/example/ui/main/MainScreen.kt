package com.example.ui.main

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.farmers.FarmersScreen
import com.example.ui.home.HomeScreen
import com.example.ui.reports.ReportsScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.work.WorkScreen
import com.example.utils.UpdateChecker
import com.example.utils.UpdateInfo
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Farmers : Screen("farmers", "Farmers", Icons.Default.People)
    object Work : Screen("work", "Work", Icons.Default.Agriculture)
    object Reports : Screen("reports", "Reports", Icons.Default.Assessment)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        scope.launch {
            val info = UpdateChecker.checkForUpdate("v1.0.0")
            if (info != null) {
                updateInfo = info
                showUpdateDialog = true
            }
        }
    }

    if (showUpdateDialog && updateInfo != null) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = { Text("Update Available (${updateInfo?.tagName})") },
            text = { Text(updateInfo?.releaseNotes ?: "A new version of Tractor Book is available for download.") },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo?.downloadUrl))
                        context.startActivity(intent)
                        showUpdateDialog = false
                    }
                ) {
                    Text("Download & Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) {
                    Text("Later")
                }
            }
        )
    }

    val items = listOf(
        Screen.Home,
        Screen.Farmers,
        Screen.Work,
        Screen.Reports,
        Screen.Settings
    )

    var currentRoute by remember { mutableStateOf(Screen.Home.route) }

    val farmers by viewModel.farmers.collectAsStateWithLifecycle()
    val tractors by viewModel.tractors.collectAsStateWithLifecycle()
    val drivers by viewModel.drivers.collectAsStateWithLifecycle()
    val workRecords by viewModel.workRecords.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentRoute == screen.route,
                        onClick = { currentRoute = screen.route }
                    )
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (currentRoute) {
                Screen.Home.route -> HomeScreen(farmers, tractors, workRecords, payments)
                Screen.Farmers.route -> FarmersScreen(viewModel, farmers, workRecords, payments)
                Screen.Work.route -> WorkScreen(viewModel, workRecords, farmers, tractors, drivers, settings)
                Screen.Reports.route -> ReportsScreen(farmers, expenses)
                Screen.Settings.route -> SettingsScreen(viewModel, currentUser, settings, onLogout)
            }
        }
    }
}
