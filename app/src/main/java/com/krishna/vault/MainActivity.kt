package com.krishna.vault

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.krishna.vault.core.theme.VaultTheme
import com.krishna.vault.presentation.navigation.VaultNavGraph
import dagger.hilt.android.AndroidEntryPoint

/**
 * FragmentActivity (not ComponentActivity) so BiometricPrompt can use
 * the FragmentManager-based prompt. See core/security/BiometricHelper.kt.
 */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VaultTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    VaultNavGraph()
                }
            }
        }
    }
}
