package com.krishna.vault.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.core.security.BiometricHelper
import com.krishna.vault.presentation.vault.UnlockViewModel

/** Plain unlock screen: grey lock icon, title, password field, one button. */
@Composable
fun UnlockScreen(onUnlocked: () -> Unit, viewModel: UnlockViewModel = hiltViewModel()) {
    var password by remember { mutableStateOf("") }
    val error by viewModel.error.collectAsState()
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Text("Vault", style = MaterialTheme.typography.headlineLarge)
        Text(
            if (viewModel.isMasterPasswordSet) "Unlock your vault" else "Set a master password — this is the only key to your vault. Don't forget it.",
            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Master password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(16.dp))
        Button(onClick = { if (viewModel.submitMasterPassword(password)) onUnlocked() },
            modifier = Modifier.fillMaxWidth()) {
            Text(if (viewModel.isMasterPasswordSet) "Unlock" else "Create vault")
        }
        if (viewModel.isMasterPasswordSet && activity != null && BiometricHelper.canAuthenticate(activity)) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = {
                BiometricHelper.authenticate(activity, onUnlocked) { /* error shown via fallback */ }
            }) {
                Icon(Icons.Default.Fingerprint, contentDescription = null)
                Text("  Unlock with biometrics")
            }
        }
        Text("Biometrics only unlock — your master password is still required after a restart.",
            style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 24.dp))
    }
}
