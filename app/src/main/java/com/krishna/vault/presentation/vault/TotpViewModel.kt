package com.krishna.vault.presentation.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krishna.vault.core.security.OtpAuthParser
import com.krishna.vault.core.security.Totp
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
