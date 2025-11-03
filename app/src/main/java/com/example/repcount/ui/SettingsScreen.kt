package com.example.repcount.ui

import android.content.ContentResolver
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val contentResolver: ContentResolver = context.contentResolver

    val showImportDialog by viewModel.showImportConfirmDialog.collectAsState()

    // Launcher für EXPORT (Datei ERSTELLEN)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.onExportData(contentResolver, uri)
            } else {
                Toast.makeText(context, "Export abgebrochen", Toast.LENGTH_SHORT).show()
            }
        }
    )

    // Launcher für IMPORT (Datei ÖFFNEN)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                // Nicht sofort importieren, erst Dialog zeigen
                viewModel.onImportDataClicked(uri)
            } else {
                Toast.makeText(context, "Import abgebrochen", Toast.LENGTH_SHORT).show()
            }
        }
    )

    // Import-Bestätigungsdialog
    if (showImportDialog != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelImport() },
            title = { Text("Daten importieren?") },
            text = { Text("WARNUNG: Alle vorhandenen Daten werden gelöscht und durch die Daten aus der Backup-Datei ersetzt. Dieser Vorgang kann nicht rückgängig gemacht werden.") },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmImport(contentResolver) },
                    colors = ButtonDefaults.buttonColors()
                ) {
                    Text("Bestätigen & Importieren")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelImport() }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Button(
                onClick = {
                    // Heutiges Datum als Standard-Dateiname vorschlagen
                    val fileName = "habicount_backup_${java.time.LocalDate.now()}.json"
                    exportLauncher.launch(fileName)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Daten exportieren")
            }

            Button(
                onClick = {
                    importLauncher.launch(arrayOf("application/json"))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Daten importieren")
            }
        }
    }
}