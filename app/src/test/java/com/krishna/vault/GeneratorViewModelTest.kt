package com.krishna.vault

import com.krishna.vault.core.security.GeneratorOptions
import com.krishna.vault.presentation.vault.GeneratorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratorViewModelTest {
    @Test fun `turning off every character set is ignored, not a crash`() {
        val viewModel = GeneratorViewModel()
        val before = viewModel.options.value
        viewModel.updateOptions(
            GeneratorOptions(
                includeUppercase = false, includeLowercase = false,
                includeDigits = false, includeSymbols = false,
            )
        )
        assertEquals(before, viewModel.options.value)
        assertTrue(viewModel.password.value.isNotEmpty())
    }

    @Test fun `last remaining character set stays on`() {
        val viewModel = GeneratorViewModel()
        viewModel.updateOptions(
            GeneratorOptions(
                includeUppercase = false, includeLowercase = false,
                includeSymbols = false,
            )
        )
        assertEquals(1, viewModel.options.value.enabledSetCount)
        viewModel.updateOptions(viewModel.options.value.copy(includeDigits = false))
        assertTrue(viewModel.options.value.includeDigits)
        assertTrue(viewModel.password.value.all { it.isDigit() })
    }
}
