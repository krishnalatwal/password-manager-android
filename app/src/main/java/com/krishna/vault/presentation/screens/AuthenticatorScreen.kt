package com.krishna.vault.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.core.security.Totp
import com.krishna.vault.core.util.ClipboardHelper
import com.krishna.vault.data.model.TotpAccount
import com.krishna.vault.presentation.components.AvatarCircle
import com.krishna.vault.presentation.components.EmptyState
import com.krishna.vault.presentation.vault.TotpViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Expressive codes list: rounded tonal cards, large monospace codes
 * grouped as "123 456", per-card circular countdown. Tap a card (or its
 * copy button) to copy; auto-clears in 30s. Logic unchanged.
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<TotpAccount?>(null) }

    fun copyCode(code: String) {
        ClipboardHelper.copyAndAutoClear(context, "Verification code", code.replace(" ", ""))
        scope.launch {
            snackbarHostState.showSnackbar("Code copied — clears in 30 seconds")
        }
    }

    // Refresh the codes once a second so they roll over on time.
    LaunchedEffect(Unit) { while (true) { viewModel.tick(); delay(1000) } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                title = { Text("Authenticator") },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onScanQr,
                icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR code") },
                text = { Text("Scan") },
            )
        },
    ) { padding ->
        Column(modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            val remaining = Totp.secondsRemaining(now)
            // Summary strip, mirroring the Passwords health strip in
            // the secondary tonal family: countdown ring + code count
            // + next-refresh line.
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { remaining / 30f },
                            modifier = Modifier.size(48.dp),
                            color = if (remaining <= 5) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeWidth = 5.dp,
                        )
                        Text("${remaining}s",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${accounts.size} code${if (accounts.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold)
                        Text("Next refresh in ${remaining}s",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    Icon(Icons.Default.Timer, contentDescription = null,
                        modifier = Modifier.size(22.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onAddManual) { Text("Add manually") }
            }
            if (accounts.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.QrCodeScanner,
                    title = "No verification codes yet",
                    hint = "Tap the QR button to scan a setup code, or add one manually.",
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp),
                ) {
                    items(accounts, key = { it.id }) { account ->
                        val code = viewModel.codeFor(account, now)
                        Card(
                            onClick = { copyCode(code) },
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                            modifier = Modifier.fillMaxWidth().animateItem(),
                        ) {
                            Column(Modifier.padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AvatarCircle(account.issuer)
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(account.issuer, style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(account.accountName, style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { toDelete = account }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete account",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Row(Modifier.fillMaxWidth().padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Text(Totp.format(code),
                                        fontFamily = FontFamily.Monospace, fontSize = 32.sp,
                                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                                        modifier = Modifier.weight(1f))
                                    IconButton(onClick = { copyCode(code) }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy code",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            progress = { remaining / 30f },
                                            modifier = Modifier.size(36.dp),
                                            color = if (remaining <= 5) MaterialTheme.colorScheme.error
                                                else MaterialTheme.colorScheme.primary,
                                            strokeWidth = 4.dp,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        )
                                        Text("$remaining", style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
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
