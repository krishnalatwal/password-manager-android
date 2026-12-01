package com.krishna.vault

import com.krishna.vault.core.security.PasswordStrength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordStrengthTest {
    @Test fun `empty password is very weak`() {
        assertEquals(PasswordStrength.VERY_WEAK, PasswordStrength.evaluate(""))
    }
    @Test fun `common password is very weak`() {
        assertEquals(PasswordStrength.VERY_WEAK, PasswordStrength.evaluate("password"))
    }
    @Test fun `long mixed password is strong`() {
        val strength = PasswordStrength.evaluate("Correct-Horse-Battery-Staple-9!")
        assertTrue(strength == PasswordStrength.STRONG || strength == PasswordStrength.GOOD)
    }
    @Test fun `short numeric password is weak`() {
        assertTrue(PasswordStrength.evaluate("12345") <= PasswordStrength.WEAK)
    }
    @Test fun `entropy grows with length and variety`() {
        val short = PasswordStrength.entropyBits("abc")
        val long = PasswordStrength.entropyBits("Abc123!@#XYZ987")
        assertTrue(long > short)
    }
}
