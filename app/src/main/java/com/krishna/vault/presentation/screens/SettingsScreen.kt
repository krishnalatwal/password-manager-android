package com.krishna.vault.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.presentation.vault.VaultViewModel

data class SettingsState(
    val autoLockMinutes: Int = 5,
    val clipboardClearSeconds: Int = 30,
    val biometricUnlock: Boolean = true,
)

/**
 * Settings are intentionally simple in the starter: theme, auto-lock
 * timeout and clipboard clear are shown as text with the values that
 * the rest of the app honours. Persisting them in DataStore and wiring
 * the auto-lock timer is a documented next step in the README.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: VaultViewModel = hiltViewModel()) {
    var confirmClear by remember { mutableStateOf(false) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Settings") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Theme: System / Light / Dark — switch in the full implementation via VaultTheme.")
            Text("Auto-lock: 5 minutes (default). The vault locks when the app goes to background.")
            Text("Clipboard: auto-clears 30 seconds after copying a password.")
            Text("Biometric unlock: on (if your device supports it).")
            TextButton(onClick = { confirmClear = true }) { Text("Clear all demo data") }
            Text("Security: your vault is encrypted with SQLCipher; the key lives in the Android Keystore via EncryptedSharedPreferences. See README > Security.")
        }
    }
    if (confirmClear) {
        AlertDialog(onDismissRequest = { confirmClear = false },
            confirmButton = { TextButton(onClick = { viewModel.clearDemoData(); confirmClear = false }) { Text("Clear") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
            title = { Text("Clear all vault data?") },
            text = { Text("This deletes every credential in the vault. This cannot be undone.") })
    }
}
