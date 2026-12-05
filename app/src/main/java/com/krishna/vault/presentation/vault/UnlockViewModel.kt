package com.krishna.vault.presentation.vault

import androidx.lifecycle.ViewModel
import com.krishna.vault.core.security.CryptoManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class UnlockViewModel @Inject constructor(
    private val crypto: CryptoManager,
) : ViewModel() {
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    val isMasterPasswordSet: Boolean get() = crypto.isMasterPasswordSet()

    /** First run: set the master password. Later: verify it. Returns true on success. */
    fun submitMasterPassword(password: String): Boolean {
        if (password.length < 8) {
            _error.value = "Master password must be at least 8 characters"
            return false
        }
        val salt = crypto.getOrCreateSalt()
        if (!isMasterPasswordSet) {
            crypto.masterPasswordHash = crypto.hashMasterPassword(password, salt)
            return true
        }
        return if (crypto.verifyMasterPassword(password)) true
        else { _error.value = "Wrong master password"; false }
    }
}
