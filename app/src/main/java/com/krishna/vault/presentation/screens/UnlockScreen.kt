package com.krishna.vault.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.vault.core.security.BiometricHelper
import com.krishna.vault.presentation.vault.UnlockViewModel

/** Expressive unlock hero: subtle primary-to-secondary vertical
 *  gradient, shield in a tonal rounded tile, pill tonal password
 *  field and pill full-width actions. Logic unchanged. */
@Composable
fun UnlockScreen(onUnlocked: () -> Unit, viewModel: UnlockViewModel = hiltViewModel()) {
    var password by remember { mutableStateOf("") }
    val error by viewModel.error.collectAsState()
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    MaterialTheme.colorScheme.background,
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                )
            )
        )
    ) {
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        // surfaceContainerLowest (not primaryContainer) so the tile
        // stays readable against the primary-tinted gradient top;
        // primary icon tint contrasts on it in both themes.
        Box(
            Modifier.size(96.dp)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(24.dp))
        Text("Vault", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            if (viewModel.isMasterPasswordSet) "Unlock your vault" else "Set a master password — this is the only key to your vault. Don't forget it.",
            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(32.dp))
        TextField(
            value = password, onValueChange = { password = it },
            label = { Text("Master password") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            isError = error != null,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                errorContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp))
        }
        Spacer(Modifier.height(20.dp))
        Button(onClick = { if (viewModel.submitMasterPassword(password)) onUnlocked() },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(if (viewModel.isMasterPasswordSet) "Unlock" else "Create vault",
                style = MaterialTheme.typography.titleMedium)
        }
        if (viewModel.isMasterPasswordSet && activity != null && BiometricHelper.canAuthenticate(activity)) {
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(onClick = {
                BiometricHelper.authenticate(activity, onUnlocked) { /* error shown via fallback */ }
            }, shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Icon(Icons.Default.Fingerprint, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Unlock with biometrics", style = MaterialTheme.typography.titleMedium)
            }
        }
        Text("Biometrics only unlock — your master password is still required after a restart.",
            style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 28.dp))
    }
    }
}
