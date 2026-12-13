package com.krishna.vault.core.util

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import java.security.MessageDigest

/**
 * Copies a secret to the clipboard and clears it after [delayMs].
 * Auto-clear matters: a password left on the clipboard can be read
 * by any app with clipboard access. Default 30s; configurable in
 * Settings via [com.krishna.vault.presentation.settings.SettingsState].
 * On Android 13+ the OS also shows a clipboard-access toast.
 *
 * Hardening (2026-12-13):
 * - On Android 13+ (API 33) the clip is marked
 *   [ClipDescription.EXTRA_IS_SENSITIVE], so the system clipboard
 *   preview/editor masks it instead of showing the secret in plain
 *   text.
 * - Each copy bumps a generation counter; a timer from an older
 *   copy can no longer clear a newer copy of the same secret early
 *   (see [ClipboardClearPolicy]).
 * - [clearIfOurs] wipes our clip immediately (called on auto-lock)
 *   without touching anything the user copied afterwards. Only a
 *   SHA-256 digest of the last copied value is kept for the match,
 *   never the secret itself.
 * - Clearing uses [ClipboardManager.clearPrimaryClip] on API 28+
 *   instead of leaving an empty clip behind.
 */
object ClipboardHelper {

    private val handler = Handler(Looper.getMainLooper())
    private var generation = 0L
    private var lastCopyDigest: ByteArray? = null

    fun copyAndAutoClear(context: Context, label: String, text: String, delayMs: Long = 30_000L) {
        val manager = clipboard(context)
        val clip = ClipData.newPlainText(label, text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        manager.setPrimaryClip(clip)
        generation += 1
        val copyGeneration = generation
        lastCopyDigest = digest(text)
        handler.postDelayed({
            val stillOurs = currentClipText(manager)?.let { digest(it) }
                ?.let { MessageDigest.isEqual(it, lastCopyDigest) } == true
            if (ClipboardClearPolicy.shouldClear(copyGeneration, generation, stillOurs)) {
                clear(manager)
                lastCopyDigest = null
            }
        }, delayMs)
    }

    /**
     * Immediately clear the clipboard, but only if it still holds the
     * value this helper last copied. Used when the vault auto-locks:
     * a copied password should not outlive the lock. Anything the
     * user copied after us is left alone.
     */
    fun clearIfOurs(context: Context) {
        val expected = lastCopyDigest ?: return
        val manager = clipboard(context)
        val current = currentClipText(manager) ?: return
        if (MessageDigest.isEqual(digest(current), expected)) {
            clear(manager)
            lastCopyDigest = null
            // Invalidate any pending auto-clear timer for this copy.
            generation += 1
        }
    }

    private fun clipboard(context: Context): ClipboardManager =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    private fun currentClipText(manager: ClipboardManager): String? =
        manager.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)?.text?.toString()

    private fun clear(manager: ClipboardManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.clearPrimaryClip()
        } else {
            manager.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }

    private fun digest(text: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
}
