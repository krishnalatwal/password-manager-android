package com.krishna.vault.data.autofill

import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest

/**
 * AUTOFILL STUB — DO NOT claim this works end-to-end.
 *
 * A real implementation must:
 *  1. Parse the FillRequest structure to find username/password fields.
 *  2. Require the vault to be unlocked (biometric / master password)
 *     BEFORE returning any credential — never fill from a locked vault.
 *  3. Return a Dataset with the matching credential, or an auth Intent
 *     that unlocks the vault first (FillResponse authentication).
 *  4. Handle SaveRequest to offer saving new logins.
 *
 * This class is intentionally NOT registered in AndroidManifest.xml
 * in this starter (see the commented-out <service> there). Uncomment
 * and implement it only after testing on a real device with a real
 * browser / app that requests autofill.
 */
class VaultAutofillService : AutofillService() {
    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback,
    ) {
        // TODO: implement after the vault unlock flow is device-tested.
        callback.onFailure("Autofill is not implemented in this starter")
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        // TODO: implement save-new-login flow.
        callback.onFailure("Autofill save is not implemented in this starter")
    }
}
