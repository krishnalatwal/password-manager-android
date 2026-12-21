package com.krishna.vault.presentation.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.core.settings.AutoLockTimeout
import com.krishna.vault.core.theme.AppTheme
import com.krishna.vault.presentation.vault.SettingsViewModel
import com.krishna.vault.presentation.vault.TotpViewModel
import com.krishna.vault.presentation.vault.VaultViewModel

private enum class BackupDialogMode { EXPORT, IMPORT }

/**
 * Settings as a tab: no back button when onBack is null.
 * Compact Material 3 Expressive layout — each section is a rounded
 * card; theme is a segmented control and auto-lock a dropdown, so
 * the whole screen fits without scrolling on most phones.
 */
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
        LargeTopAppBar(
            title = { Text("Settings") },
            navigationIcon = {
                if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
            },
            colors = TopAppBarDefaults.largeTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Summary header strip (same shapes.large card language as
            // the Passwords/Codes strips); surfaceContainer so it does
            // not repeat Appearance's primaryContainer tint below.
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Shield, contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Vault protected",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Auto-lock ${settings.autoLockTimeout.label} · " +
                                "${when (settings.theme) {
                                    AppTheme.SYSTEM -> "System"
                                    AppTheme.LIGHT -> "Light"
                                    AppTheme.DARK -> "Dark"
                                }} theme",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            SettingsCard(title = "Appearance", containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    AppTheme.entries.forEachIndexed { index, theme ->
                        SegmentedButton(
                            selected = settings.theme == theme,
                            onClick = { settingsViewModel.setTheme(theme) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AppTheme.entries.size,
                            ),
                            label = {
                                Text(
                                    when (theme) {
                                        AppTheme.SYSTEM -> "System"
                                        AppTheme.LIGHT -> "Light"
                                        AppTheme.DARK -> "Dark"
                                    }
                                )
                            },
                        )
                    }
                }
            }
            SettingsCard(title = "Security", containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
                Text(
                    "Auto-lock after this long in the background:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                var autoLockExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = autoLockExpanded,
                    onExpandedChange = { autoLockExpanded = it },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = settings.autoLockTimeout.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Auto-lock") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = autoLockExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = autoLockExpanded,
                        onDismissRequest = { autoLockExpanded = false },
                    ) {
                        for (timeout in AutoLockTimeout.entries) {
                            DropdownMenuItem(
                                text = { Text(timeout.label) },
                                onClick = {
                                    settingsViewModel.setAutoLockTimeout(timeout)
                                    autoLockExpanded = false
                                },
                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                            )
                        }
                    }
                }
                Text(
                    "Clipboard auto-clears 30 seconds after copying. " +
                        "Biometric unlock is on if your device supports it.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            SettingsCard(title = "Authenticator backup", containerColor = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer) {
                Text(
                    "Export saves all your verification codes to one encrypted file, protected by a passphrase you choose. Import restores them — accounts already in the vault are skipped, never duplicated.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            totpViewModel.clearBackupMessage(); localMessage = null
                            backupMode = BackupDialogMode.EXPORT
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text("Export") }
                    OutlinedButton(
                        onClick = {
                            totpViewModel.clearBackupMessage(); localMessage = null
                            backupMode = BackupDialogMode.IMPORT
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text("Import") }
                }
                val message = backupMessage ?: localMessage
                if (message != null) {
                    Text(message, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = {
                        totpViewModel.clearBackupMessage(); localMessage = null
                    }) { Text("Dismiss") }
                }
            }
            TextButton(
                onClick = { confirmClear = true },
                shape = CircleShape,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("Clear all vault data", color = MaterialTheme.colorScheme.error)
            }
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

/** One compact settings section: rounded card, title, then content. */
@Composable
private fun SettingsCard(
    title: String,
    containerColor: Color,
    contentColor: Color,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
            content()
        }
    }
}
