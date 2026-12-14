package com.krishna.vault

import com.krishna.vault.core.settings.AutoLockTimeout
import com.krishna.vault.core.settings.VaultSettings
import com.krishna.vault.core.settings.VaultSettingsCodec
import com.krishna.vault.core.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests for the persisted-settings model (VaultSettings). Pure JVM:
 * the DataStore read/write itself needs Android, but the defaults
 * and the fall-back parsing of stored values do not.
 *
 * What these tests prove: a fresh install gets System theme + the
 * 5-minute auto-lock, every offered timeout round-trips through its
 * stored minutes value, and corrupted/unknown stored values fall
 * back to the safe defaults instead of crashing or unlocking forever.
 * What they cannot prove: that DataStore actually persists across a
 * restart on a device — that needs a manual check (change theme and
 * timeout in Settings, force-stop, reopen, expect both kept).
 */
class VaultSettingsTest {

    @Test fun `defaults are system theme and five minute auto-lock`() {
        val settings = VaultSettings()
        assertEquals(AppTheme.SYSTEM, settings.theme)
        assertEquals(AutoLockTimeout.FIVE_MINUTES, settings.autoLockTimeout)
        assertEquals(5 * 60 * 1_000L, settings.autoLockTimeout.timeoutMs)
    }

    @Test fun `every offered timeout round-trips through stored minutes`() {
        for (timeout in AutoLockTimeout.entries) {
            assertEquals(timeout, VaultSettingsCodec.parseAutoLockTimeout(timeout.minutes))
            assertEquals(timeout.minutes * 60 * 1_000L, timeout.timeoutMs)
        }
    }

    @Test fun `there is no never-lock option`() {
        // The longest window offered is 30 minutes, by design.
        assertEquals(30, AutoLockTimeout.entries.maxOf { it.minutes })
    }

    @Test fun `unknown stored timeout falls back to five minutes`() {
        assertEquals(AutoLockTimeout.FIVE_MINUTES, VaultSettingsCodec.parseAutoLockTimeout(null))
        assertEquals(AutoLockTimeout.FIVE_MINUTES, VaultSettingsCodec.parseAutoLockTimeout(0))
        assertEquals(AutoLockTimeout.FIVE_MINUTES, VaultSettingsCodec.parseAutoLockTimeout(-1))
        assertEquals(AutoLockTimeout.FIVE_MINUTES, VaultSettingsCodec.parseAutoLockTimeout(999))
    }

    @Test fun `stored theme names parse back`() {
        for (theme in AppTheme.entries) {
            assertEquals(theme, VaultSettingsCodec.parseTheme(theme.name))
        }
    }

    @Test fun `unknown stored theme falls back to system`() {
        assertEquals(AppTheme.SYSTEM, VaultSettingsCodec.parseTheme(null))
        assertEquals(AppTheme.SYSTEM, VaultSettingsCodec.parseTheme(""))
        assertEquals(AppTheme.SYSTEM, VaultSettingsCodec.parseTheme("sepia"))
    }
}
