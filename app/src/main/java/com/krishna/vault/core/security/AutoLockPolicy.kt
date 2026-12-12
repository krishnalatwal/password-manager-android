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
 * The timeout is fixed at 5 minutes for now; making it a
 * DataStore-persisted setting is still open (README > Next steps).
 * Brief trips out of the app — the file picker for a backup export,
 * the QR scanner's permission dialog — return well inside the window
 * and do not lock the vault.
 */
object AutoLockPolicy {

    /** How long the app may stay backgrounded before the vault locks. */
    const val TIMEOUT_MS: Long = 5 * 60 * 1_000L

    /**
     * True when the vault must lock on returning to the foreground.
     *
     * @param backgroundedAtMs monotonic timestamp of when the app went
     *   to the background, or null if it never did (fresh start — the
     *   unlock screen is already showing, nothing to lock).
     * @param nowMs monotonic timestamp of the return to foreground.
     *
     * A negative elapsed time should be impossible with a monotonic
     * clock; if it ever happens the policy fails closed and locks.
     */
    fun shouldLock(backgroundedAtMs: Long?, nowMs: Long): Boolean {
        if (backgroundedAtMs == null) return false
        val elapsedMs = nowMs - backgroundedAtMs
        return elapsedMs < 0 || elapsedMs >= TIMEOUT_MS
    }
}
