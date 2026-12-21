package com.krishna.vault.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.krishna.vault.presentation.components.SectionTitle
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
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Enter the details from the service, or scan its QR code.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)

            FormCard {
                SectionTitle("Service details")
                OutlinedTextField(issuer, { issuer = it }, label = { Text("Service (e.g. GitHub)") },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(account, { account = it }, label = { Text("Account (e.g. you@example.com)") },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
            }

            FormCard {
                SectionTitle("Secret key")
                OutlinedTextField(secret, { secret = it }, label = { Text("Secret key") },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }

            Button(onClick = {
                if (viewModel.addManual(issuer, account, secret)) onBack()
                else error = "That secret key is not valid Base32 — check it and try again."
            }, enabled = secret.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Save") }

            Text("The secret is stored only in the encrypted database on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Tonal grouped form card. */
@Composable
private fun FormCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
    }
}
