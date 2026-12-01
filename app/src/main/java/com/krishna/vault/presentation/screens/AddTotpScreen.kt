package com.krishna.vault.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.presentation.vault.TotpViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTotpScreen(
    onBack: () -> Unit,
    onScanQr: () -> Unit,
    viewModel: TotpViewModel = hiltViewModel(),
) {
    var issuer by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Add verification code") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
            actions = { IconButton(onClick = onScanQr) { Icon(Icons.Default.QrCodeScanner, null) } })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Enter the details from the service, or scan its QR code.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(issuer, { issuer = it }, label = { Text("Service (e.g. GitHub)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(account, { account = it }, label = { Text("Account (e.g. you@example.com)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(secret, { secret = it }, label = { Text("Secret key") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = {
                if (viewModel.addManual(issuer, account, secret)) onBack()
                else error = "That secret key is not valid Base32 — check it and try again."
            }, enabled = secret.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Save") }
            Text("The secret is stored only in the encrypted database on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
