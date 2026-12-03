package com.krishna.vault.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.data.model.Category
import com.krishna.vault.data.model.HealthStatus
import com.krishna.vault.data.model.VaultItem
import com.krishna.vault.presentation.vault.VaultCategoryFilter
import com.krishna.vault.presentation.vault.VaultViewModel

/**
 * iOS Passwords-style vault: a search field, simple category chips
 * (All Items / Passkeys / Codes / Logins / Cards / Notes), then plain
 * list rows — icon, title, username — separated by thin dividers.
 * No cards, no coloured backgrounds.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultHomeScreen(
    onOpen: (Long) -> Unit, onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VaultViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("Passwords") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, contentDescription = "Add") }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = state.query, onValueChange = viewModel::setQuery,
                placeholder = { Text("Search") }, leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VaultCategoryFilter.entries.forEach { filter ->
                    // FilterChip, not AssistChip: only FilterChip has a
                    // `selected` parameter — AssistChip with `selected`
                    // does not compile in Material 3.
                    FilterChip(
                        selected = state.category == filter,
                        onClick = { viewModel.setCategory(filter) },
                        label = { Text(filter.label) },
                    )
                }
            }
            val weak = state.health.count { it.value != HealthStatus.OK }
            if (weak > 0) Text("$weak item(s) need attention — weak or reused password",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp))
            LazyColumn {
                items(state.items, key = { it.id }) { item ->
                    ListItem(
                        headlineContent = { Text(item.title) },
                        supportingContent = {
                            Text(buildString {
                                append(item.username.ifBlank { item.category.name.lowercase().replaceFirstChar { it.uppercase() } })
                                if (healthLabel(state.health[item.id]) != null) append("  •  ${healthLabel(state.health[item.id])}")
                                if (item.hasTotp) append("  •  Has code")
                            })
                        },
                        leadingContent = { Icon(Icons.Default.Key, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        trailingContent = {
                            IconButton(onClick = { viewModel.toggleFavourite(item) }) {
                                Icon(if (item.isFavourite) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "Favourite")
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onOpen(item.id) },
                    )
                    HorizontalDivider()
                }
            }
            if (state.items.isEmpty()) Text("No items yet — tap + to add your first login.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp))
        }
    }
}

private fun healthLabel(health: HealthStatus?): String? = when (health) {
    HealthStatus.WEAK -> "Weak password"
    HealthStatus.REUSED -> "Reused password"
    else -> null
}
