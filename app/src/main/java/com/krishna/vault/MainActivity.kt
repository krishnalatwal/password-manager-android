package com.krishna.vault

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.fragment.app.FragmentActivity
import com.krishna.vault.core.theme.VaultTheme
import com.krishna.vault.presentation.navigation.VaultNavGraph
import com.krishna.vault.presentation.vault.SettingsViewModel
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
            // Persisted settings drive both the theme and the
            // auto-lock window; defaults apply until DataStore emits.
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val settings by settingsViewModel.settings.collectAsState()
            val onboardingSeen by settingsViewModel.onboardingSeen.collectAsState()
            VaultTheme(theme = settings.theme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    VaultNavGraph(
                        autoLockTimeoutMs = settings.autoLockTimeout.timeoutMs,
                        onboardingSeen = onboardingSeen,
                        onOnboardingFinished = settingsViewModel::setOnboardingSeen,
                    )
                }
            }
        }
    }
}
