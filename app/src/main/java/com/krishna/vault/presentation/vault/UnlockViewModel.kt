package com.krishna.vault.presentation.vault

import androidx.lifecycle.ViewModel
import com.krishna.vault.core.security.CryptoManager
import com.krishna.vault.core.security.SensitiveData.useCleared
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

    /**
     * First run: set the master password. Later: verify it. Returns true on success.
     *
     * The typed password arrives as a `String` (Compose text fields
     * hold `String` by design) — it is converted to a `CharArray`
     * immediately and zeroed in `finally`, so the KDF working copy
     * never outlives this call. The UI field's own `String` is the one
     * copy this cannot erase; see `core/security/SensitiveData.kt`
     * for the honest scope.
     */
    fun submitMasterPassword(password: String): Boolean {
        if (password.length < 8) {
            _error.value = "Master password must be at least 8 characters"
            return false
        }
        return password.toCharArray().useCleared { chars ->
            val salt = crypto.getOrCreateSalt()
            if (!isMasterPasswordSet) {
                crypto.masterPasswordHash = crypto.hashMasterPassword(chars, salt)
                return@useCleared true
            }
            if (crypto.verifyMasterPassword(chars)) true
            else { _error.value = "Wrong master password"; false }
        }
    }
}
