package com.krishna.vault.presentation.screens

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
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.core.security.PasswordStrength
import com.krishna.vault.data.model.Category
import com.krishna.vault.data.model.VaultItem
import com.krishna.vault.presentation.components.SectionTitle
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
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } })
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header strip, same language as the Passwords summary strip.
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (id == 0L) "New login" else "Edit login",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold)
                        Text("Stored encrypted on this device",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Login details.
            FormCard(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                SectionTitle("Login details")
                OutlinedTextField(title, { title = it }, label = { Text("Title *") },
                    shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(username, { username = it }, label = { Text("Username / email") },
                    shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(password, { password = it }, label = { Text("Password *") },
                    shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth())
                if (password.isNotEmpty()) StrengthMeter(PasswordStrength.evaluate(password))
            }

            // Website, notes and category.
            FormCard(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ) {
                SectionTitle("Website & notes")
                OutlinedTextField(url, { url = it }, label = { Text("Website / URL") },
                    shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") },
                    shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded, { expanded = it }) {
                    OutlinedTextField(category.name, {}, readOnly = true, label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.menuAnchor().fillMaxWidth())
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        Category.entries.forEach {
                            DropdownMenuItem(text = { Text(it.name) }, onClick = { category = it; expanded = false })
                        }
                    }
                }
            }

            // Optional verification code.
            FormCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                SectionTitle("Verification code (optional)")
                OutlinedTextField(totpIssuer, { totpIssuer = it }, label = { Text("Service (e.g. GitHub)") },
                    shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(totpSecret, { totpSecret = it }, label = { Text("TOTP secret key (optional)") },
                    shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth())
                Text("If you paste the 2FA secret here, this login also shows a live code on its detail screen and in Codes.",
                    style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    viewModel.saveItem(VaultItem(id = id, title = title, username = username,
                        password = password, url = url, notes = notes, category = category,
                        totpSecret = totpSecret.trim(), totpIssuer = totpIssuer.trim()))
                    onSaved()
                },
                enabled = title.isNotBlank() && password.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Save") }
        }
    }
}

/** Tinted grouped form card, Settings-style container rotation. */
@Composable
private fun FormCard(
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
    }
}
