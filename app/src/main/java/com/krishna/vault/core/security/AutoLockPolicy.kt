package com.krishna.vault.core.security

/**
 * When the vault locks itself after the app has been in the background.
 *
 * Pure Kotlin with no Android dependency so the rule is unit-testable
 * on the JVM (see AutoLockPolicyTest). The caller supplies timestamps
 * from a monotonic clock — on Android that is
 * `SystemClock.elapsedRealtime()`, which keeps counting while the
 * device sleeps and cannot be moved by changing the wall clock, so a
 * user (or another app) cannot extend the unlocked window by setting
 * the time backwards.
 *
 * The timeout defaults to 5 minutes and is user-changeable in
 * Settings (1 / 5 / 15 / 30 minutes, persisted via DataStore — see
 * core/settings/VaultSettings.kt; there is no "Never" option).
 * Brief trips out of the app — the file picker for a backup export,
 * the QR scanner's permission dialog — return well inside the window
 * and do not lock the vault.
 */
object AutoLockPolicy {

    /** Default background window before the vault locks (5 minutes). */
    const val TIMEOUT_MS: Long = 5 * 60 * 1_000L

    /**
     * True when the vault must lock on returning to the foreground.
     *
     * @param backgroundedAtMs monotonic timestamp of when the app went
     *   to the background, or null if it never did (fresh start — the
     *   unlock screen is already showing, nothing to lock).
     * @param nowMs monotonic timestamp of the return to foreground.
     *
     * @param timeoutMs the user's chosen window (Settings); defaults
     *   to [TIMEOUT_MS]. A non-positive value fails closed: any
     *   return from the background locks.
     *
     * A negative elapsed time should be impossible with a monotonic
     * clock; if it ever happens the policy fails closed and locks.
     */
    fun shouldLock(
        backgroundedAtMs: Long?,
        nowMs: Long,
        timeoutMs: Long = TIMEOUT_MS,
    ): Boolean {
        if (backgroundedAtMs == null) return false
        val elapsedMs = nowMs - backgroundedAtMs
        return elapsedMs < 0 || elapsedMs >= timeoutMs
    }
}
