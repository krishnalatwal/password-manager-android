package com.krishna.vault.presentation.vault

import androidx.lifecycle.ViewModel
import com.krishna.vault.core.security.GeneratorOptions
import com.krishna.vault.core.security.PasswordGenerator
import com.krishna.vault.core.security.PasswordStrength
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class GeneratorViewModel @Inject constructor() : ViewModel() {
    private val _password = MutableStateFlow(PasswordGenerator.generate())
    val password: StateFlow<String> = _password
    private val _options = MutableStateFlow(GeneratorOptions())
    val options: StateFlow<GeneratorOptions> = _options

    val strength get() = PasswordStrength.evaluate(_password.value)

    fun regenerate() {
        // Defence in depth: PasswordGenerator.require() is a programmer-error
        // guard; it must never reach the UI as a crash. If state somehow has
        // no character set, keep the current password instead.
        if (!_options.value.hasCharacterSet) return
        runCatching { PasswordGenerator.generate(_options.value) }
            .onSuccess { _password.value = it }
    }

    fun updateOptions(options: GeneratorOptions) {
        // Turning off the last character set would leave nothing to generate
        // from — ignore that change and keep the previous options.
        if (!options.hasCharacterSet) return
        _options.value = options
        regenerate()
    }
}
