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

    fun regenerate() { _password.value = PasswordGenerator.generate(_options.value) }
    fun updateOptions(options: GeneratorOptions) {
        _options.value = options
        regenerate()
    }
}
