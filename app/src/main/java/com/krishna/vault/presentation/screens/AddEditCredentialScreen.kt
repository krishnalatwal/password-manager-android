package com.krishna.vault.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.core.security.PasswordStrength
import com.krishna.vault.data.model.Category
import com.krishna.vault.data.model.VaultItem
import com.krishna.vault.presentation.components.StrengthMeter
import com.krishna.vault.presentation.vault.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCredentialScreen(
    id: Long, onSaved: () -> Unit, onBack: () -> Unit,
    viewModel: VaultViewModel = hiltViewModel(),
) {
    var title by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(Category.LOGIN) }
    var totpSecret by remember { mutableStateOf("") }
    var totpIssuer by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }

    // Pre-fill when editing an existing entry (fixes the old blank-form bug).
    LaunchedEffect(id) {
        if (id != 0L && !loaded) {
            viewModel.getById(id)?.let {
                title = it.title; username = it.username; password = it.password
                url = it.url; notes = it.notes; category = it.category
                totpSecret = it.totpSecret; totpIssuer = it.totpIssuer
            }
            loaded = true
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(if (id == 0L) "Add credential" else "Edit credential") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(title, { title = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(username, { username = it }, label = { Text("Username / email") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text("Password *") }, modifier = Modifier.fillMaxWidth())
            if (password.isNotEmpty()) StrengthMeter(PasswordStrength.evaluate(password))
            OutlinedTextField(url, { url = it }, label = { Text("Website / URL") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            ExposedDropdownMenuBox(expanded, { expanded = it }) {
                OutlinedTextField(category.name, {}, readOnly = true, label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth())
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    Category.entries.forEach {
                        DropdownMenuItem(text = { Text(it.name) }, onClick = { category = it; expanded = false })
                    }
                }
            }
            Text("Verification code (optional)", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(totpIssuer, { totpIssuer = it }, label = { Text("Service (e.g. GitHub)") },
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(totpSecret, { totpSecret = it }, label = { Text("TOTP secret key (optional)") },
                modifier = Modifier.fillMaxWidth())
            Text("If you paste the 2FA secret here, this login also shows a live code on its detail screen and in Codes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = {
                    viewModel.saveItem(VaultItem(id = id, title = title, username = username,
                        password = password, url = url, notes = notes, category = category,
                        totpSecret = totpSecret.trim(), totpIssuer = totpIssuer.trim()))
                    onSaved()
                },
                enabled = title.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save") }
        }
    }
}
