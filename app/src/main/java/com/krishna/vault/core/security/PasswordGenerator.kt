package com.krishna.vault.core.security

import java.security.SecureRandom
import kotlin.random.asKotlinRandom

data class GeneratorOptions(
    val length: Int = 16,
    val includeUppercase: Boolean = true,
    val includeLowercase: Boolean = true,
    val includeDigits: Boolean = true,
    val includeSymbols: Boolean = true,
    val excludeAmbiguous: Boolean = true,
) {
    /** Character sets currently enabled (excludeAmbiguous is not a set). */
    val enabledSetCount: Int
        get() = listOf(includeUppercase, includeLowercase, includeDigits, includeSymbols)
            .count { it }

    val hasCharacterSet: Boolean get() = enabledSetCount > 0
}

/**
 * Cryptographically secure password generation.
 * Uses [SecureRandom] — never `kotlin.random.Random` for secrets.
 * Pure Kotlin: fully unit-testable without Android (see PasswordGeneratorTest).
 */
object PasswordGenerator {
    private const val UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ" // no I, O when ambiguous excluded
    private const val LOWER = "abcdefghjkmnpqrstuvwxyz"
    private const val DIGITS = "23456789"
    private const val SYMBOLS = "!@#\$%^&*()-_=+[]{};:,.<>?"
    private const val AMBIGUOUS = "Il1O0"

    private val random = SecureRandom().asKotlinRandom()

    fun generate(options: GeneratorOptions = GeneratorOptions()): String {
        require(options.length in 8..128) { "Password length must be 8..128" }
        val pools = buildList {
            if (options.includeUppercase) add(UPPER)
            if (options.includeLowercase) add(LOWER)
            if (options.includeDigits) add(DIGITS)
            if (options.includeSymbols) add(SYMBOLS)
        }
        require(pools.isNotEmpty()) { "At least one character set must be enabled" }
        val all = pools.joinToString("")
            .let { if (options.excludeAmbiguous) it.filterNot { c -> c in AMBIGUOUS } else it }
        // Guarantee at least one char from each selected pool, then shuffle.
        val chars = pools.map { pool ->
            pool.filterNot { options.excludeAmbiguous && it in AMBIGUOUS }.random(random)
        }.toMutableList()
        repeat(options.length - chars.size) { chars += all.random(random) }
        chars.shuffle(random)
        return chars.joinToString("")
    }
}
