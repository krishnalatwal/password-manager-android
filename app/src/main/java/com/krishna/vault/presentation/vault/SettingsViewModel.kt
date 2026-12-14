package com.krishna.vault.presentation.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krishna.vault.core.settings.AutoLockTimeout
import com.krishna.vault.core.settings.VaultSettings
import com.krishna.vault.core.theme.AppTheme
import com.krishna.vault.data.settings.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Exposes the persisted [VaultSettings] as state for the UI (theme in
 * MainActivity, auto-lock timeout in NavGraph, both pickers in
 * Settings). Starts from the defaults until DataStore emits, so the
 * first frame is never unthemed or unlocked-forever.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val store: SettingsStore,
) : ViewModel() {

    val settings: StateFlow<VaultSettings> = store.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultSettings(),
    )

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { store.setTheme(theme) }
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        viewModelScope.launch { store.setAutoLockTimeout(timeout) }
    }
}
