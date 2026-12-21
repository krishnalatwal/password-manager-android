package com.krishna.vault.presentation.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * Main shell after unlock. Bottom navigation — simple, like Google
 * Authenticator: Passwords | Codes | Generator | Settings.
 * "Passwords" is the iOS Passwords-style vault; "Codes" is the
 * Authenticator tab; Generator and Settings are the other two tabs.
 */
@Composable
fun MainScreen(
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onAddTotp: () -> Unit,
    onScanQr: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(
        bottomBar = {
            // M3 default pill indicator; tonal container to match the
            // expressive dynamic-colour theme.
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 },
                    icon = { Icon(Icons.Default.Key, null) }, label = { Text("Passwords") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 },
                    icon = { Icon(Icons.Default.Timer, null) }, label = { Text("Codes") })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 },
                    icon = { Icon(Icons.Default.VpnKey, null) }, label = { Text("Generator") })
                NavigationBarItem(selected = tab == 3, onClick = { tab = 3 },
                    icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Settings") })
            }
        },
    ) { padding ->
        when (tab) {
            0 -> VaultHomeScreen(onOpen = onOpen, onAdd = onAdd,
                modifier = Modifier.padding(padding))
            1 -> AuthenticatorScreen(onScanQr = onScanQr, onAddManual = onAddTotp,
                modifier = Modifier.padding(padding))
            2 -> GeneratorScreen(onBack = null, modifier = Modifier.padding(padding))
            else -> SettingsScreen(onBack = null, modifier = Modifier.padding(padding))
        }
    }
}
