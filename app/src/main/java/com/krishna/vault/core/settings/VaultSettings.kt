package com.krishna.vault.core.settings

import com.krishna.vault.core.theme.AppTheme

/**
 * How long the app may stay in the background before the vault locks.
 *
 * There is deliberately no "Never" option: a password manager that
 * stays unlocked forever in the background defeats the auto-lock.
 * 30 minutes is the longest window offered.
 */
enum class AutoLockTimeout(val minutes: Int, val label: String) {
    ONE_MINUTE(1, "1 minute"),
    FIVE_MINUTES(5, "5 minutes"),
    FIFTEEN_MINUTES(15, "15 minutes"),
    THIRTY_MINUTES(30, "30 minutes");

    val timeoutMs: Long get() = minutes * 60 * 1_000L

    companion object {
        val DEFAULT = FIVE_MINUTES

        /** Unknown / corrupted stored values fall back to the default. */
        fun fromMinutes(minutes: Int?): AutoLockTimeout =
            entries.firstOrNull { it.minutes == minutes } ?: DEFAULT
    }
}

/** User settings that survive an app restart (persisted via DataStore). */
data class VaultSettings(
    val theme: AppTheme = AppTheme.SYSTEM,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.DEFAULT,
    // First-launch onboarding (splash -> onboarding -> unlock).
    // Existing installs see it once after updating, then never again.
    val onboardingSeen: Boolean = false,
)

/**
 * Parsing of the raw stored values, kept pure so it is unit-testable
 * on the JVM (see VaultSettingsTest). Anything unrecognised — an old
 * app version's value, a corrupted store — falls back to the safe
 * default instead of crashing or, worse, weakening the lock.
 */
object VaultSettingsCodec {

    fun parseTheme(stored: String?): AppTheme =
        AppTheme.entries.firstOrNull { it.name == stored } ?: AppTheme.SYSTEM

    fun parseAutoLockTimeout(storedMinutes: Int?): AutoLockTimeout =
        AutoLockTimeout.fromMinutes(storedMinutes)
}
