package com.krishna.vault.core.security

import kotlin.math.log2

/**
 * Local, heuristic strength meter (zxcvbn-style, simplified).
 * Pure Kotlin — see PasswordStrengthTest. This is a UX aid, NOT a
 * security proof: a long passphrase can still be breached if reused.
 *
 * The enum and its [evaluate]/[entropyBits] helpers live in one
 * declaration on purpose: an earlier version had a separate
 * `enum class PasswordStrength` and `object PasswordStrength` in this
 * file, which is a redeclaration — the compiler then could not resolve
 * `COMMON`, `evaluate` or `entropyBits` at all.
 */
@Suppress("SpellCheckingInspection") // "zxcvbn" and the "letmein" common-password entry are intentional.
enum class PasswordStrength(val label: String, val score: Int) {
    VERY_WEAK("Very weak", 0),
    WEAK("Weak", 1),
    FAIR("Fair", 2),
    GOOD("Good", 3),
    STRONG("Strong", 4);

    companion object {
        private val COMMON = setOf(
            "password", "123456", "12345678", "qwerty", "letmein",
            "admin", "welcome", "monkey", "dragon", "football",
        )

        fun evaluate(password: String): PasswordStrength {
            if (password.isEmpty()) return VERY_WEAK
            if (password.lowercase() in COMMON) return VERY_WEAK
            var score = 0
            if (password.length >= 8) score++
            if (password.length >= 12) score++
            if (password.any { it.isDigit() } && password.any { it.isLetter() }) score++
            if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
            if (password.any { !it.isLetterOrDigit() }) score++
            if (password.length >= 16) score++
            return when {
                score <= 1 -> VERY_WEAK
                score == 2 -> WEAK
                score == 3 -> FAIR
                score == 4 -> GOOD
                else -> STRONG
            }
        }

        /** Rough entropy estimate in bits, for display only. */
        fun entropyBits(password: String): Double {
            var pool = 0
            if (password.any { it.isLowerCase() }) pool += 26
            if (password.any { it.isUpperCase() }) pool += 26
            if (password.any { it.isDigit() }) pool += 10
            if (password.any { !it.isLetterOrDigit() }) pool += 32
            if (pool == 0) return 0.0
            return password.length * log2(pool.toDouble())
        }
    }
}
