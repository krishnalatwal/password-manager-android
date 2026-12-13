package com.krishna.vault.core.util

/**
 * Pure-Kotlin rule for when a scheduled clipboard auto-clear may run,
 * kept free of Android types so it is unit-testable on the JVM (see
 * ClipboardClearPolicyTest). [ClipboardHelper] supplies the facts.
 *
 * Every copy bumps a generation counter. A timer scheduled by an
 * older copy must not clear a newer copy — even when the user copied
 * the exact same secret again, which a text comparison alone cannot
 * tell apart (the first timer would wipe the second copy early).
 * The timer may only clear when it is still the latest copy AND the
 * clipboard still holds that copy's value (the user may have copied
 * something else since; that is theirs, not ours to wipe).
 */
object ClipboardClearPolicy {

    fun shouldClear(
        generationAtCopy: Long,
        currentGeneration: Long,
        clipboardStillHoldsCopy: Boolean,
    ): Boolean =
        generationAtCopy == currentGeneration && clipboardStillHoldsCopy
}
