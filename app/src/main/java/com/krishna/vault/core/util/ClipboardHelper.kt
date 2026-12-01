package com.krishna.vault.core.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper

/**
 * Copies a secret to the clipboard and clears it after [delayMs].
 * Auto-clear matters: a password left on the clipboard can be read
 * by any app with clipboard access. Default 30s; configurable in
 * Settings via [com.krishna.vault.presentation.settings.SettingsState].
 * On Android 13+ the OS also shows a clipboard-access toast.
 */
object ClipboardHelper {
    fun copyAndAutoClear(context: Context, label: String, text: String, delayMs: Long = 30_000L) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText(label, text))
        Handler(Looper.getMainLooper()).postDelayed({
            // Only clear if our value is still the current clip.
            if (manager.primaryClip?.getItemAt(0)?.text?.toString() == text) {
                manager.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }, delayMs)
    }
}
