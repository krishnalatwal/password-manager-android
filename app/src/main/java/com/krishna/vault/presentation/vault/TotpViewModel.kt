package com.krishna.vault.presentation.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krishna.vault.core.security.OtpAuthParser
import com.krishna.vault.core.security.SensitiveData.useCleared
import com.krishna.vault.core.security.Totp
import com.krishna.vault.core.security.TotpBackup
import com.krishna.vault.data.model.TotpAccount
import com.krishna.vault.domain.repository.TotpRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TotpUiState(
    val accounts: List<TotpAccount> = emptyList(),
    val nowMillis: Long = System.currentTimeMillis(),
)

@HiltViewModel
class TotpViewModel @Inject constructor(
    private val repository: TotpRepository,
) : ViewModel() {
    private val _now = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _now

    val accounts: StateFlow<List<TotpAccount>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Outcome of the last export/import, shown in Settings; null clears it. */
    private val _backupMessage = MutableStateFlow<String?>(null)
    val backupMessage: StateFlow<String?> = _backupMessage

    fun clearBackupMessage() { _backupMessage.value = null }

    /**
     * Builds the encrypted backup text for the accounts currently in the
     * vault. Returns null (and sets [backupMessage]) when there is nothing
     * to export or the passphrase is blank. The screen writes the returned
     * text to the file the user picks — the ViewModel never touches files.
     * The passphrase is converted to a `CharArray` and zeroed after use
     * (see `core/security/SensitiveData.kt`).
     */
    fun exportBackupText(passphrase: String): String? {
        if (passphrase.isBlank()) {
            _backupMessage.value = "Enter a backup passphrase first — it protects the file."
            return null
        }
        val current = accounts.value
        if (current.isEmpty()) {
            _backupMessage.value = "No authenticator accounts to export yet."
            return null
        }
        return runCatching {
            passphrase.toCharArray().useCleared { TotpBackup.export(current, it) }
        }
            .onFailure { _backupMessage.value = "Export failed: ${it.message}" }
            .getOrNull()
    }

    /**
     * Restores accounts from backup text. Accounts whose issuer + account
     * name already exist are skipped (re-importing the same file must not
     * duplicate everything); the rest are saved as new rows.
     */
    fun importBackupText(text: String, passphrase: String) {
        if (passphrase.isBlank()) {
            _backupMessage.value = "Enter the backup passphrase first."
            return
        }
        viewModelScope.launch {
            val imported = runCatching {
                passphrase.toCharArray().useCleared { TotpBackup.import(text, it) }
            }
                .onFailure { _backupMessage.value = it.message ?: "Import failed." }
                .getOrNull() ?: return@launch
            val existing = accounts.value.map { it.issuer to it.accountName }.toSet()
            val fresh = imported.filterNot { (it.issuer to it.accountName) in existing }
            fresh.forEach { repository.save(it.copy(id = 0)) }
            val skipped = imported.size - fresh.size
            _backupMessage.value = "Imported ${fresh.size} account(s)" +
                if (skipped > 0) " ($skipped already in the vault)." else "."
        }
    }

    /** Called once a second from the Authenticator screen to refresh codes. */
    fun tick(now: Long = System.currentTimeMillis()) { _now.value = now }

    fun codeFor(account: TotpAccount, now: Long): String = runCatching {
        Totp.generate(account.secret, now, account.algorithm, account.digits, account.period)
    }.getOrDefault("------")

    fun delete(account: TotpAccount) = viewModelScope.launch { repository.delete(account) }

    /** Add from a scanned / pasted otpauth:// URI. Returns false if it cannot be parsed. */
    fun addFromUri(uri: String): Boolean {
        val parsed = OtpAuthParser.parse(uri) ?: return false
        viewModelScope.launch {
            repository.save(
                TotpAccount(
                    issuer = parsed.issuer.ifBlank { "Unknown" },
                    accountName = parsed.account,
                    secret = parsed.secret,
                    algorithm = parsed.algorithm,
                    digits = parsed.digits,
                    period = parsed.period,
                )
            )
        }
        return true
    }

    fun addManual(issuer: String, accountName: String, secret: String): Boolean {
        if (secret.isBlank()) return false
        // Validate the secret decodes as Base32 before saving.
        runCatching { Totp.generate(secret) }.onFailure { return false }
        viewModelScope.launch {
            repository.save(TotpAccount(issuer = issuer.ifBlank { "Unknown" },
                accountName = accountName, secret = secret.trim()))
        }
        return true
    }
}
