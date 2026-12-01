package com.krishna.vault.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.core.security.Totp
import com.krishna.vault.core.util.ClipboardHelper
import com.krishna.vault.data.model.TotpAccount
import com.krishna.vault.presentation.vault.TotpViewModel
import kotlinx.coroutines.delay

/**
 * Google Authenticator-style codes list: plain background, simple rows,
 * large monospace codes grouped as "123 456", one thin countdown bar.
 * Tap a code to copy it (auto-clears in 30s). No coloured cards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatorScreen(
    onScanQr: () -> Unit,
    onAddManual: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TotpViewModel = hiltViewModel(),
) {
    val accounts by viewModel.accounts.collectAsState()
    val now by viewModel.nowMillis.collectAsState()
    val context = LocalContext.current
    var toDelete by remember { mutableStateOf<TotpAccount?>(null) }

    // Refresh the codes once a second so they roll over on time.
    LaunchedEffect(Unit) { while (true) { viewModel.tick(); delay(1000) } }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Authenticator") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onScanQr) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR code")
            }
        },
    ) { padding ->
        Column(modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            val remaining = Totp.secondsRemaining(now)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Codes refresh in ${remaining}s",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onAddManual) { Text("Add manually") }
            }
            LinearProgressIndicator(
                progress = { remaining / 30f },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
            )
            if (accounts.isEmpty()) {
                Text("No verification codes yet — tap the QR button to scan a setup code, or add one manually.",
                    modifier = Modifier.padding(top = 24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn {
                items(accounts, key = { it.id }) { account ->
                    val code = viewModel.codeFor(account, now)
                    Column(Modifier.fillMaxWidth().clickable {
                        ClipboardHelper.copyAndAutoClear(context, "Verification code", code.replace(" ", ""))
                    }.padding(vertical = 12.dp)) {
                        Text(account.issuer, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(account.accountName, style = MaterialTheme.typography.bodyMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(Totp.format(code),
                                fontFamily = FontFamily.Monospace, fontSize = 28.sp)
                            IconButton(onClick = { toDelete = account }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete account")
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
    toDelete?.let { account ->
        AlertDialog(onDismissRequest = { toDelete = null },
            confirmButton = { TextButton(onClick = { viewModel.delete(account); toDelete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
            title = { Text("Delete this code?") },
            text = { Text("Remove ${account.issuer} (${account.accountName})? You will need the setup key again to re-add it.") })
    }
}
