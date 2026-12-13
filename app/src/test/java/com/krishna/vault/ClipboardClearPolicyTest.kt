package com.krishna.vault

import com.krishna.vault.core.util.ClipboardClearPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the clipboard auto-clear rule (ClipboardClearPolicy).
 * Pure JVM — the policy takes plain facts, so no Android framework
 * is needed; these run with `./gradlew :app:testDebugUnitTest`.
 *
 * What these tests prove: only the latest copy's timer may clear,
 * and only while the clipboard still holds that copy. What they
 * cannot prove: that ClipboardHelper's Handler/clipboard wiring
 * fires on a real device — that needs a manual check (copy a
 * password, paste after 30s, expect it gone; copy twice in a row,
 * expect the second copy to survive the first timer).
 */
class ClipboardClearPolicyTest {

    @Test
    fun `latest copy still on clipboard is cleared`() {
        assertTrue(
            ClipboardClearPolicy.shouldClear(
                generationAtCopy = 3L,
                currentGeneration = 3L,
                clipboardStillHoldsCopy = true,
            ),
        )
    }

    @Test
    fun `timer from an older copy does not clear a newer copy`() {
        // Same secret copied twice: text matches, generation does not.
        assertFalse(
            ClipboardClearPolicy.shouldClear(
                generationAtCopy = 3L,
                currentGeneration = 4L,
                clipboardStillHoldsCopy = true,
            ),
        )
    }

    @Test
    fun `user copied something else since - leave it alone`() {
        assertFalse(
            ClipboardClearPolicy.shouldClear(
                generationAtCopy = 3L,
                currentGeneration = 3L,
                clipboardStillHoldsCopy = false,
            ),
        )
    }

    @Test
    fun `older timer and foreign clip - never clear`() {
        assertFalse(
            ClipboardClearPolicy.shouldClear(
                generationAtCopy = 1L,
                currentGeneration = 2L,
                clipboardStillHoldsCopy = false,
            ),
        )
    }
}
