package com.krishna.vault.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.core.security.GeneratorOptions
import com.krishna.vault.core.util.ClipboardHelper
import com.krishna.vault.presentation.components.StrengthMeter
import com.krishna.vault.presentation.vault.GeneratorViewModel

/** Generator as a tab: no back button when onBack is null. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneratorScreen(
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: GeneratorViewModel = hiltViewModel(),
) {
    val password by viewModel.password.collectAsState()
    val options by viewModel.options.collectAsState()
    val context = LocalContext.current
    Scaffold(modifier = modifier, topBar = {
        TopAppBar(title = { Text("Generator") },
            navigationIcon = {
                if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
            },
            actions = { IconButton(onClick = viewModel::regenerate) { Icon(Icons.Default.Refresh, null) } })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(password, style = MaterialTheme.typography.headlineSmall)
            StrengthMeter(viewModel.strength)
            Button(onClick = { ClipboardHelper.copyAndAutoClear(context, "Generated password", password) },
                modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.ContentCopy, null); Text("  Copy (auto-clears in 30s)")
            }
            Text("Length: ${options.length}")
            Slider(value = options.length.toFloat(), onValueChange = {
                viewModel.updateOptions(options.copy(length = it.toInt()))
            }, valueRange = 8f..64f, steps = 55)
            listOf("Uppercase" to options.includeUppercase, "Lowercase" to options.includeLowercase,
                "Digits" to options.includeDigits, "Symbols" to options.includeSymbols).forEach { (label, checked) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked, onCheckedChange = {
                        viewModel.updateOptions(when (label) {
                            "Uppercase" -> options.copy(includeUppercase = it)
                            "Lowercase" -> options.copy(includeLowercase = it)
                            "Digits" -> options.copy(includeDigits = it)
                            else -> options.copy(includeSymbols = it)
                        })
                    })
                    Text(label)
                }
            }
            Text("Generated with SecureRandom on-device. Nothing is sent to a server.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
