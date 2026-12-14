package com.krishna.vault.presentation.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.core.settings.AutoLockTimeout
import com.krishna.vault.core.theme.AppTheme
import com.krishna.vault.presentation.vault.SettingsViewModel
import com.krishna.vault.presentation.vault.TotpViewModel
import com.krishna.vault.presentation.vault.VaultViewModel

private enum class BackupDialogMode { EXPORT, IMPORT }

/** Settings as a tab: no back button when onBack is null. Plain text rows. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: VaultViewModel = hiltViewModel(),
    totpViewModel: TotpViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    var confirmClear by remember { mutableStateOf(false) }
    var backupMode by remember { mutableStateOf<BackupDialogMode?>(null) }
    var backupPassphrase by remember { mutableStateOf("") }
    // Text produced by an export, held until the user picks where to save it.
    var pendingExportText by remember { mutableStateOf<String?>(null) }
    var localMessage by remember { mutableStateOf<String?>(null) }
    val backupMessage by totpViewModel.backupMessage.collectAsState()
    val settings by settingsViewModel.settings.collectAsState()
    val context = LocalContext.current

    val saveBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val text = pendingExportText
        pendingExportText = null
        if (uri == null || text == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(text.toByteArray(Charsets.UTF_8))
            } ?: error("Could not open the file for writing.")
        }.onSuccess {
            totpViewModel.clearBackupMessage()
            localMessage = "Backup saved. Keep the file and its passphrase somewhere safe — without the passphrase the backup cannot be opened."
        }.onFailure {
            localMessage = "Could not save the backup file: ${it.message}"
        }
    }
    val pickBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            backupPassphrase = ""
            return@rememberLauncherForActivityResult
        }
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
        }.getOrNull()
        if (text.isNullOrBlank()) {
            localMessage = "Could not read that file."
        } else {
            localMessage = null
            totpViewModel.importBackupText(text, backupPassphrase)
        }
        backupPassphrase = ""
    }

    Scaffold(modifier = modifier, topBar = {
        TopAppBar(title = { Text("Settings") },
            navigationIcon = {
                if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
            })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)
            .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Appearance", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Theme")
            for (theme in AppTheme.entries) {
                SettingRadioRow(
                    label = when (theme) {
                        AppTheme.SYSTEM -> "System"
                        AppTheme.LIGHT -> "Light"
                        AppTheme.DARK -> "Dark"
                    },
                    selected = settings.theme == theme,
                    onSelect = { settingsViewModel.setTheme(theme) },
                )
            }
            Text("Security", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Auto-lock: the vault locks after this long in the background and asks for your master password or biometrics again.")
            for (timeout in AutoLockTimeout.entries) {
                SettingRadioRow(
                    label = timeout.label,
                    selected = settings.autoLockTimeout == timeout,
                    onSelect = { settingsViewModel.setAutoLockTimeout(timeout) },
                )
            }
            Text("Clipboard: auto-clears 30 seconds after copying a password or code.")
            Text("Biometric unlock: on (if your device supports it).")
            Text("Authenticator backup", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Export saves all your verification codes to one encrypted file, protected by a passphrase you choose. Import restores them — accounts already in the vault are skipped, never duplicated.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = {
                totpViewModel.clearBackupMessage(); localMessage = null
                backupMode = BackupDialogMode.EXPORT
            }) { Text("Export authenticator backup") }
            TextButton(onClick = {
                totpViewModel.clearBackupMessage(); localMessage = null
                backupMode = BackupDialogMode.IMPORT
            }) { Text("Import authenticator backup") }
            val message = backupMessage ?: localMessage
            if (message != null) {
                Text(message, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = {
                    totpViewModel.clearBackupMessage(); localMessage = null
                }) { Text("Dismiss") }
            }
            TextButton(onClick = { confirmClear = true }) { Text("Clear all vault data") }
            Text("Your vault is encrypted with SQLCipher; the key lives in the Android Keystore via EncryptedSharedPreferences. See README > Security.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (confirmClear) {
        AlertDialog(onDismissRequest = { confirmClear = false },
            confirmButton = { TextButton(onClick = { viewModel.clearDemoData(); confirmClear = false }) { Text("Clear") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
            title = { Text("Clear all vault data?") },
            text = { Text("This deletes every credential and verification code in the vault. This cannot be undone.") })
    }
    val mode = backupMode
    if (mode != null) {
        val isExport = mode == BackupDialogMode.EXPORT
        AlertDialog(
            onDismissRequest = { backupMode = null; backupPassphrase = "" },
            confirmButton = {
                TextButton(onClick = {
                    backupMode = null
                    if (isExport) {
                        val text = totpViewModel.exportBackupText(backupPassphrase)
                        backupPassphrase = ""
                        if (text != null) {
                            pendingExportText = text
                            saveBackupLauncher.launch("vault-totp-backup.txt")
                        }
                    } else {
                        pickBackupLauncher.launch(arrayOf("text/plain", "*/*"))
                    }
                }) { Text(if (isExport) "Choose where to save" else "Choose backup file") }
            },
            dismissButton = {
                TextButton(onClick = { backupMode = null; backupPassphrase = "" }) { Text("Cancel") }
            },
            title = { Text(if (isExport) "Export authenticator backup" else "Import authenticator backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isExport) "Choose a passphrase for the backup file. You will need it again to import — Vault does not store it."
                        else "Enter the passphrase you chose when the backup was exported.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = backupPassphrase,
                        onValueChange = { backupPassphrase = it },
                        label = { Text("Backup passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
        )
    }
}

/** One selectable setting value: radio + label, whole row tappable. */
@Composable
private fun SettingRadioRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onSelect).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(label, modifier = Modifier.padding(start = 8.dp))
    }
}
