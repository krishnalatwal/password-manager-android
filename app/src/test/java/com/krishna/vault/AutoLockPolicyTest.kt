package com.krishna.vault

import com.krishna.vault.core.security.AutoLockPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the auto-lock rule (AutoLockPolicy). Pure JVM — the
 * policy takes monotonic timestamps as plain Longs, so no Android
 * framework is needed; these run with `./gradlew :app:testDebugUnitTest`.
 *
 * What these tests prove: the 5-minute boundary behaves as documented.
 * What they cannot prove: that the lifecycle wiring in NavGraph
 * actually fires on a real device — that needs a manual check
 * (unlock, background the app for 5+ minutes, return, expect the
 * unlock screen; return inside 5 minutes, expect no lock).
 */
class AutoLockPolicyTest {

    @Test fun `timeout is five minutes`() {
        assertEquals(5 * 60 * 1_000L, AutoLockPolicy.TIMEOUT_MS)
    }

    @Test fun `never backgrounded does not lock`() {
        assertFalse(AutoLockPolicy.shouldLock(backgroundedAtMs = null, nowMs = 1_000_000L))
    }

    @Test fun `returning immediately does not lock`() {
        assertFalse(AutoLockPolicy.shouldLock(backgroundedAtMs = 10_000L, nowMs = 10_000L))
    }

    @Test fun `returning just inside the timeout does not lock`() {
        val backgroundedAt = 10_000L
        assertFalse(
            AutoLockPolicy.shouldLock(
                backgroundedAtMs = backgroundedAt,
                nowMs = backgroundedAt + AutoLockPolicy.TIMEOUT_MS - 1,
            )
        )
    }

    @Test fun `returning exactly at the timeout locks`() {
        val backgroundedAt = 10_000L
        assertTrue(
            AutoLockPolicy.shouldLock(
                backgroundedAtMs = backgroundedAt,
                nowMs = backgroundedAt + AutoLockPolicy.TIMEOUT_MS,
            )
        )
    }

    @Test fun `returning long after the timeout locks`() {
        assertTrue(AutoLockPolicy.shouldLock(backgroundedAtMs = 0L, nowMs = 60 * 60 * 1_000L))
    }

    @Test fun `a shorter chosen timeout locks sooner`() {
        val oneMinute = 60 * 1_000L
        assertFalse(AutoLockPolicy.shouldLock(0L, oneMinute - 1, timeoutMs = oneMinute))
        assertTrue(AutoLockPolicy.shouldLock(0L, oneMinute, timeoutMs = oneMinute))
    }

    @Test fun `a longer chosen timeout locks later`() {
        val thirtyMinutes = 30 * 60 * 1_000L
        // Past the 5-minute default, inside the chosen 30 minutes.
        assertFalse(AutoLockPolicy.shouldLock(0L, 10 * 60 * 1_000L, timeoutMs = thirtyMinutes))
        assertTrue(AutoLockPolicy.shouldLock(0L, thirtyMinutes, timeoutMs = thirtyMinutes))
    }

    @Test fun `a non-positive timeout fails closed and locks on any return`() {
        assertTrue(AutoLockPolicy.shouldLock(10_000L, 10_000L, timeoutMs = 0L))
        assertTrue(AutoLockPolicy.shouldLock(10_000L, 10_001L, timeoutMs = -1L))
    }

    @Test fun `a backwards clock reading fails closed and locks`() {
        // Impossible with SystemClock.elapsedRealtime(); if it ever
        // happens, locking is the safe answer.
        assertTrue(AutoLockPolicy.shouldLock(backgroundedAtMs = 10_000L, nowMs = 5_000L))
    }
}
