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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.data.model.HealthStatus
import com.krishna.vault.data.model.VaultItem
import com.krishna.vault.presentation.vault.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultHomeScreen(
    onOpen: (Long) -> Unit, onAdd: () -> Unit,
    onGenerator: () -> Unit, onSettings: () -> Unit,
    viewModel: VaultViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Vault") }, actions = {
                IconButton(onClick = onGenerator) { Icon(Icons.Default.VpnKey, contentDescription = "Generator") }
                IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "Settings") }
            })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, contentDescription = "Add") }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = state.query, onValueChange = viewModel::setQuery,
                label = { Text("Search vault") }, leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            val weak = state.health.count { it.value != HealthStatus.OK }
            if (weak > 0) Text("$weak item(s) need attention — weak or reused password",
                modifier = Modifier.padding(vertical = 8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.items, key = { it.id }) { item ->
                    VaultRow(item, state.health[item.id], onOpen, { viewModel.toggleFavourite(item) })
                }
            }
            if (state.items.isEmpty()) Text("No credentials yet — tap + to add your first login.")
        }
    }
}

@Composable
private fun VaultRow(item: VaultItem, health: HealthStatus?, onOpen: (Long) -> Unit, onFavourite: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable { onOpen(item.id) }) {
        ListItem(
            headlineContent = { Text(item.title) },
            supportingContent = {
                Text(buildString {
                    append(item.username.ifBlank { item.category.name })
                    if (health == HealthStatus.WEAK) append("  •  Weak password")
                    if (health == HealthStatus.REUSED) append("  •  Reused password")
                })
            },
            trailingContent = {
                Row {
                    IconButton(onClick = onFavourite) {
                        Icon(if (item.isFavourite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Favourite")
                    }
                }
            },
        )
    }
}
