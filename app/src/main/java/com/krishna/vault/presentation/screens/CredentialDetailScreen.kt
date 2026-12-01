package com.krishna.vault.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.core.security.Totp
import com.krishna.vault.core.security.TotpAlgorithm
import com.krishna.vault.core.util.ClipboardHelper
import com.krishna.vault.presentation.vault.DetailViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CredentialDetailScreen(
    id: Long, onBack: () -> Unit, onEdit: (Long) -> Unit,
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val item by viewModel.item.collectAsState()
    var showPassword by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }

    Scaffold(topBar = {
        TopAppBar(title = { Text(item?.title ?: "Credential") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
            actions = {
                IconButton(onClick = { onEdit(id) }) { Icon(Icons.Default.Edit, null) }
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, null) }
            })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val current = item
            if (current == null) {
                Text("Loading entry…")
            } else {
                Text("Username", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    Text(current.username.ifBlank { "—" })
                    IconButton(onClick = {
                        ClipboardHelper.copyAndAutoClear(context, "Username", current.username)
                    }) { Icon(Icons.Default.ContentCopy, null) }
                }
                HorizontalDivider()
                Text("Password", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    Text(if (showPassword) current.password else "••••••••")
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                    }
                    IconButton(onClick = {
                        ClipboardHelper.copyAndAutoClear(context, "Password", current.password)
                    }) { Icon(Icons.Default.ContentCopy, null) }
                }
                HorizontalDivider()
                Text("Website: ${current.url.ifBlank { "—" }}")
                Text("Category: ${current.category}")
                if (current.notes.isNotBlank()) Text("Notes: ${current.notes}")
                // Live verification code, if this login has a TOTP secret attached.
                if (current.hasTotp) {
                    HorizontalDivider()
                    Text("Verification code", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val code = runCatching {
                        Totp.generate(current.totpSecret, now,
                            runCatching { TotpAlgorithm.valueOf(current.totpAlgorithm) }
                                .getOrDefault(TotpAlgorithm.SHA1),
                            current.totpDigits, current.totpPeriod)
                    }.getOrDefault("------")
                    Row {
                        Text(Totp.format(code), fontFamily = FontFamily.Monospace, fontSize = 24.sp)
                        IconButton(onClick = {
                            ClipboardHelper.copyAndAutoClear(context, "Verification code", code)
                        }) { Icon(Icons.Default.ContentCopy, null) }
                    }
                    Text("Refreshes in ${Totp.secondsRemaining(now, current.totpPeriod)}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(onDismissRequest = { confirmDelete = false },
            confirmButton = { TextButton(onClick = { item?.let { viewModel.delete(it) }; onBack() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            title = { Text("Delete this credential?") },
            text = { Text("This cannot be undone.") })
    }
}
