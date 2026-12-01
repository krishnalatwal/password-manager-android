package com.krishna.vault

import com.krishna.vault.core.security.GeneratorOptions
import com.krishna.vault.core.security.PasswordGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordGeneratorTest {
    @Test fun `default password has requested length`() {
        assertEquals(16, PasswordGenerator.generate().length)
    }
    @Test fun `custom length is honoured`() {
        assertEquals(24, PasswordGenerator.generate(GeneratorOptions(length = 24)).length)
    }
    @Test fun `two generated passwords differ`() {
        assertNotEquals(PasswordGenerator.generate(), PasswordGenerator.generate())
    }
    @Test fun `digits-only password contains only digits`() {
        val pw = PasswordGenerator.generate(
            GeneratorOptions(includeUppercase = false, includeLowercase = false, includeSymbols = false)
        )
        assertTrue(pw.all { it.isDigit() })
    }
    @Test fun `too short length is rejected`() {
        try {
            PasswordGenerator.generate(GeneratorOptions(length = 4))
            throw AssertionError("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) { /* expected */ }
    }
    @Test fun `no character set is rejected`() {
        try {
            PasswordGenerator.generate(GeneratorOptions(
                includeUppercase = false, includeLowercase = false,
                includeDigits = false, includeSymbols = false))
            throw AssertionError("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) { /* expected */ }
    }
}
