package com.krishna.vault.core.security

enum class PasswordStrength(val label: String, val score: Int) {
    VERY_WEAK("Very weak", 0),
    WEAK("Weak", 1),
    FAIR("Fair", 2),
    GOOD("Good", 3),
    STRONG("Strong", 4),
}

/**
 * Local, heuristic strength meter (zxcvbn-style, simplified).
 * Pure Kotlin — see PasswordStrengthTest. This is a UX aid, NOT a
 * security proof: a long passphrase can still be breached if reused.
 */
object PasswordStrength {
    private val COMMON = setOf(
        "password", "123456", "12345678", "qwerty", "letmein",
        "admin", "welcome", "monkey", "dragon", "football",
    )

    fun evaluate(password: String): PasswordStrength {
        if (password.isEmpty()) return PasswordStrength.VERY_WEAK
        if (password.lowercase() in COMMON) return PasswordStrength.VERY_WEAK
        var score = 0
        if (password.length >= 8) score++
        if (password.length >= 12) score++
        if (password.any { it.isDigit() } && password.any { it.isLetter() }) score++
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++
        if (password.length >= 16) score++
        return when {
            score <= 1 -> PasswordStrength.VERY_WEAK
            score == 2 -> PasswordStrength.WEAK
            score == 3 -> PasswordStrength.FAIR
            score == 4 -> PasswordStrength.GOOD
            else -> PasswordStrength.STRONG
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
        return password.length * (Math.log(pool.toDouble()) / Math.log(2.0))
    }
}
