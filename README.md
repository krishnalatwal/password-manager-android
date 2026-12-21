# Vault — Password Manager + Authenticator (Android Native)

A simple password manager and authenticator in one app, inspired by
iOS Passwords and Google Authenticator. For Krishna's GitHub portfolio.
Project 3 of 3 (2 Flutter apps + 1 Android native).

Built with **Kotlin + Jetpack Compose + MVVM + Hilt + Room**, using
**SQLCipher-encrypted storage** and **BiometricPrompt unlock**.
No real passwords or keys are in this codebase — the demo vault
contains clearly-marked fake entries only.

> Screenshots: add yours here after your first run
> (e.g. `docs/screenshots/passwords.png`, `docs/screenshots/codes.png`,
> `docs/screenshots/generator.png`).
>
> ![Passwords](docs/screenshots/passwords.png)
> ![Authenticator codes](docs/screenshots/codes.png)
> ![Generator](docs/screenshots/generator.png)

## What it is

One app, two jobs:

- **Passwords (iOS Passwords style):** simple categories — All Items,
  Passkeys, Codes, Logins, Cards, Notes — with search, favourites,
  and clean list rows. No clutter.
- **Authenticator (Google Authenticator style):** live 6-digit TOTP
  codes with a countdown, tap to copy. Add accounts by scanning a QR
  code or entering the setup key manually. A vault item can also have
  a TOTP secret attached.

Floating pill bottom navigation: Passwords | Codes | Generator | Settings.

## Design — Material 3 Expressive

The whole app uses one expressive design language (approved
2026-12-21), not just Settings. A curated soothing
blue-teal-lavender palette (deep blue `#2F5DA3`, teal and soft
lavender containers on a blue-tinted off-white; deep navy-slate in
dark mode), expressive rounded shapes (large 24dp, extra-large
32dp), bolder headline type, and pill buttons throughout:

- **Floating pill navigation** — the bottom bar is detached from the
  screen edges, with an animated selected pill; tab switches use a
  direction-aware fade-and-slide.
- **Summary strips** — Passwords opens with a primary-container
  health strip (total, weak or reused count, healthy-ratio ring);
  Codes opens with a refresh strip counting down the current
  30-second window. Detail and form screens carry the same strip
  treatment as a header card.
- **Grouped tinted cards** — content sits in rounded
  `surfaceContainerLow` cards, with primary / secondary / tertiary
  container tints rotating through grouped sections (Settings,
  forms) and matching on-container content colours.
- **Avatar rotation** — list rows lead with a circular initial
  avatar tinted from the blue / teal / lavender container rotation,
  so entries scan by initial and tint.
- **Per-row copy + snackbar** — copy buttons on rows and detail
  fields confirm with a snackbar ("Password copied — clears in
  30 seconds"), matching the clipboard auto-clear.
- **Splash + onboarding** — a native splash (API 31+ theme
  attributes, palette background + shield) hands off to a brief
  branded Compose splash, then three first-launch continuation
  pages (protected passwords, codes in one place, generate &
  back up) with dots, Skip, and Continue. Onboarding shows once
  (DataStore flag) and always before unlock; later launches go
  splash → unlock.
- **Unlock** opens on a gradient hero treatment instead of a bare
  form.
- **Codes** stay large and readable, grouped as `123 456`, with a
  countdown ring showing the time left in each window.
- **Generator** puts the generated password in its own display card
  above the controls, with pill buttons for copy and regenerate.
- **QR scanner** clips the camera preview to the extra-large shape
  with a centred scan frame, a tinted hint card, and a tappable
  pill for manual entry.
- **Settings** uses tinted cards, a segmented theme control, and an
  auto-lock dropdown instead of full-page radio lists.

## Features

- **Unlock** — master password / PIN setup on first run, BiometricPrompt
  (fingerprint / face) unlock afterwards; biometrics only *unlock*,
  the master password is still required after a restart
- **Passwords** — search, favourites, categories (All Items / Passkeys /
  Codes / Logins / Cards / Notes), weak- and reused-password warnings
  (local check only)
- **Authenticator** — TOTP codes (RFC 6238, HMAC-SHA1/SHA-256/SHA-512,
  Base32 secrets, 30-second period, 6 digits), countdown, tap-to-copy
  with auto-clear, add by QR scan (CameraX + ML Kit barcode scanning)
  or manual `otpauth://` entry
- **Credential Detail** — show/hide password, copy-to-clipboard with
  30-second auto-clear, edit, delete (with confirmation)
- **Add / Edit Credential** — title, username, URL, notes, category,
  live password-strength meter, optional TOTP secret
- **Password Generator** — SecureRandom, length 8–64, upper/lower/digits/
  symbols, ambiguous characters excluded, strength meter, copy with auto-clear
- **Settings** — theme (System / Light / Dark) and auto-lock timeout
  (1 / 5 / 15 / 30 minutes in the background; no "Never"), both
  persisted across restarts via DataStore, clipboard auto-clear,
  clear demo data, encrypted authenticator backup export/import
- **Autofill service: STUB ONLY** — see `data/autofill/VaultAutofillService.kt`.
  It is not registered in the manifest and has not been tested. Do not
  claim Autofill works until it is implemented and device-tested.

## Tech stack

| Area | Choice |
|---|---|
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Architecture | MVVM, Repository abstraction, StateFlow |
| DI | Hilt (see `di/AppModule.kt` — the choice is documented there) |
| Local DB | Room 2.6.1, opened through SQLCipher 4.21.0 (sqlcipher-android) |
| Secrets | AndroidX Security Crypto (EncryptedSharedPreferences, Keystore-backed) |
| Biometrics | BiometricPrompt (BIOMETRIC_STRONG + DEVICE_CREDENTIAL) |
| Camera / QR | CameraX 1.3.4, ML Kit Barcode Scanning 18.3.1 (Play services, unbundled) |
| TOTP | RFC 6238 in `core/security/Totp.kt`, no external TOTP library |
| Tests | JUnit 4, kotlinx-coroutines-test, Room in-memory DAO test |

## Security design — read this before trusting the app

**What is encrypted, and how**

1. On first run, a random 32-byte SQLCipher passphrase is generated
   with `SecureRandom` and stored in `EncryptedSharedPreferences`
   (AES256_GCM, key in the Android Keystore).
2. Room opens `vault.db` through SQLCipher's `SupportOpenHelperFactory` using
   that passphrase (`CryptoManager.supportFactory()`), so the database
   file on disk is encrypted at rest. TOTP secrets are stored in the
   same encrypted database — never in plain text.
3. The master password is **never stored**. Only a PBKDF2-HMAC-SHA256
   hash (600,000 iterations, 32-byte key, per-user 16-byte salt) is
   kept, to verify unlock attempts. It is stored as a self-describing
   string `pbkdf2-sha256$<iterations>$<salt-hex>$<hash-hex>` so the
   iteration count can be raised later. Vaults created before
   2026-12-05 stored a single salted SHA-256 instead; those still
   unlock, and a successful unlock transparently re-hashes with
   PBKDF2. Verification is constant-time. Unlock takes ~0.5–1s on a
   modern phone — the price of making brute force ~600,000x slower.
4. **Encrypted authenticator backup** (2026-12-06): Settings >
   Export writes every TOTP account to one encrypted file —
   AES-256-GCM, key from a backup passphrase via PBKDF2-HMAC-SHA256
   (600,000 iterations, fresh random salt + IV per export), format
   `{"format":"vault-totp-backup","version":1,...}`; see
   `core/security/TotpBackup.kt`. The passphrase is chosen at export,
   never stored, and needed again to import — lose it and the backup
   is unrecoverable by design. Import skips issuer + account pairs
   already in the vault instead of duplicating them, and refuses
   backups with a wrong passphrase, a tampered file, an unsupported
   version, or an account whose secret is not valid Base32.
5. **Secrets are zeroed from memory after use** (2026-12-07): the
   master password and the backup passphrase are converted to
   `CharArray` at the ViewModel boundary and overwritten with
   `'\0'` as soon as the KDF returns (`core/security/SensitiveData.kt`,
   `useCleared`); the derived PBKDF2 key bytes are zeroed after the
   constant-time comparison, and the backup plaintext buffers are
   zeroed after encrypt/decrypt. `String` overloads of the KDF and
   backup functions still exist for callers that only have a
   `String` — they convert to `CharArray` internally and clear it.
   Honest limit: Compose text fields and Room hold credential
   passwords as `String`, so a stored password still lives in memory
   as a `String` while the vault is unlocked; converting that whole
   path is a bigger refactor. On auto-lock (item 6) the unlocked
   screens and their ViewModels are popped, so those lists leave
   composition — but the `String` copies are released to the GC, not
   overwritten.

6. **Auto-lock** (2026-12-12): if the app stays in the background for
   5 minutes or more, returning to it lands on the unlock screen —
   the whole unlocked back stack is popped, which also clears the
   ViewModels holding the credential/TOTP lists. The window is
   measured on a monotonic clock (`SystemClock.elapsedRealtime()`),
   so changing the device time cannot extend it, and brief trips out
   (backup file picker, QR permission dialog) do not lock the vault.
   The rule itself is pure Kotlin in `core/security/AutoLockPolicy.kt`
   with unit tests (`AutoLockPolicyTest`); the lifecycle wiring is in
   `presentation/navigation/NavGraph.kt`. Since 2026-12-14 the window
   is user-changeable in Settings (1 / 5 / 15 / 30 minutes, default
   5, deliberately no "Never") and persisted with the theme choice
   via DataStore (`data/settings/SettingsStore.kt`, model in
   `core/settings/VaultSettings.kt`, tests in `VaultSettingsTest`);
   a corrupted store falls back to the defaults rather than leaving
   the vault without a lock.
7. **Clipboard hardening** (2026-12-13): copied secrets auto-clear
   after 30 seconds, and now also — on Android 13+ the clip is
   marked sensitive (`EXTRA_IS_SENSITIVE`) so the system clipboard
   preview masks it; each copy bumps a generation counter so an
   older timer cannot wipe a newer copy of the same secret early
   (pure rule in `core/util/ClipboardClearPolicy.kt`, unit tests in
   `ClipboardClearPolicyTest`); and auto-lock clears our clip
   immediately if it is still on the clipboard, without touching
   anything copied afterwards (only a SHA-256 digest of the last
   copy is kept for the match, never the secret itself).

**16 KB page-size compliance** (2026-12-04): SQLCipher was migrated from
the deprecated `android-database-sqlcipher:4.5.4` to
`sqlcipher-android:4.21.0`, ML Kit barcode scanning from the bundled
`17.3.0` to the Play-services `18.3.1`, DataStore to `1.1.7`, and the
Compose BOM to `2025.01.01`, so every bundled native library is 16 KB
aligned and the app stays releasable on Play (targetSdk 34 today; Play
requires 16 KB support for targetSdk 35+). Verify after building with
`zipalign -c -v 16384 app.apk` — no `libsqlcipher.so`,
`libbarhopper_v3.so` or `libdatastore_shared_counter.so` misalignment
warnings should remain.

**What is NOT secure yet in this starter — be honest about it**

- Master-password and backup-passphrase working copies are now
  `CharArray` and zeroed after use (2026-12-07, see item 5 above).
  Still open: stored credential passwords are `String` in memory
  while the vault is unlocked (Compose/Room use `String`); auto-lock
  pops the unlocked screens after the chosen timeout in the
  background, but the `String` copies are GC-released, not overwritten.
- Auto-lock is wired (default 5 minutes in the background, see item 6
  above) but has only been unit-tested so far — verify on a real
  device: unlock, background the app past the timeout, return,
  expect the unlock screen; return inside it, expect no lock. The
  DataStore-persisted theme + timeout (2026-12-14) also needs that
  device check: change both in Settings, force-stop, reopen, expect
  both kept.
- The health check is local only: it flags weak / reused passwords.
  It does **not** check real breach databases (that needs a
  k-anonymity HIBP lookup, so the password never leaves the device).
- TOTP needs real-device testing: verify codes against Google, GitHub,
  and Microsoft logins, and check behaviour when the device clock is
  off. Encrypted backup/export exists (Settings, 2026-12-06) but has
  only been unit-tested so far — verify an export → wipe → import
  round-trip on a real device too.
- No security audit has been done. Do not store real credentials in
  this starter until the items above are addressed and it has been
  tested on a real device.

## Folder structure

```
app/src/main/java/com/krishna/vault/
├── VaultApplication.kt, MainActivity.kt
├── core/
│   ├── security/  CryptoManager, BiometricHelper, PasswordGenerator,
│   │              PasswordStrength, Totp (RFC 6238, Base32, otpauth parsing),
│   │              TotpBackup (encrypted export), SensitiveData (CharArray zeroing),
│   │              AutoLockPolicy (background lock, default 5 minutes)
│   ├── settings/  VaultSettings (theme + auto-lock timeout model)
│   ├── theme/     Color, Theme (M3 Expressive: soothing palette, shapes, type)
│   └── util/      ClipboardHelper (copy + auto-clear)
├── data/
│   ├── model/     VaultItem, TotpAccount, Category, HealthStatus
│   ├── local/     VaultDatabase (SQLCipher), VaultDao, TotpDao,
│   │              VaultItemEntity, TotpAccountEntity
│   ├── repository/ RoomVaultRepository, RoomTotpRepository,
│   │              InMemoryVaultRepository, InMemoryTotpRepository
│   ├── settings/  SettingsStore (DataStore-persisted theme + timeout)
│   └── autofill/  VaultAutofillService (STUB — see above)
├── domain/
│   ├── repository/ VaultRepository, TotpRepository (interfaces)
│   └── usecase/   PasswordHealthUseCase
├── di/            AppModule (Hilt)
└── presentation/
    ├── navigation/ NavGraph, MainScreen (Passwords | Codes | Generator | Settings)
    ├── vault/     VaultViewModel, UnlockViewModel, GeneratorViewModel,
    │              DetailViewModel, TotpViewModel, SettingsViewModel
    ├── screens/   Unlock, VaultHome, CredentialDetail, AddEditCredential,
    │              AuthenticatorScreen, AddTotpScreen, QrScannerScreen,
    │              Generator, Settings
    └── components/ StrengthMeter, SectionTitle
app/src/test/       PasswordGeneratorTest, PasswordStrengthTest,
                    VaultRepositoryTest, TotpTest (RFC 6238 vectors),
                    MasterPasswordHashTest, TotpBackupTest,
                    SensitiveMemoryTest, AutoLockPolicyTest,
                    ClipboardClearPolicyTest, VaultSettingsTest
app/src/androidTest/ VaultDaoTest (instrumented — needs a device/emulator)
```

## How to run in Android Studio

Prerequisites: Android Studio Hedgehog or newer, JDK 17, Android SDK 34.

```bash
# 1. Open this folder in Android Studio (File > Open)
# 2. Let Gradle sync (first sync downloads AGP 8.5.2, Kotlin 2.0.20, Hilt, Room, SQLCipher, CameraX, ML Kit)
# 3. Create an emulator (API 34) or connect a physical device
# 4. Run > Run 'app'
```

Or from the command line, once the SDK is set up:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest   # needs an emulator/device
```

**First run:** set a master password (min. 8 characters). The vault
ships with 4 clearly-marked demo entries — clear them from Settings
> "Clear all demo data" before adding real credentials.

**Note:** the Gradle wrapper jar (`gradle/wrapper/gradle-wrapper.jar`)
is not included in this starter; Android Studio generates it on first
import, or run `gradle wrapper` with a local Gradle install.

## Next steps

1. ~~CharArray password handling + zeroing on lock~~ — done 2026-12-07
   (SensitiveData, CharArray KDF/backup paths, 10 new tests in
   SensitiveMemoryTest); still open: credential passwords as
   `String` in memory while unlocked (auto-lock now pops the
   unlocked screens, but `String` copies are GC-released, not
   overwritten)
2. ~~DataStore-persisted Settings (incl. a user-changeable auto-lock
   timeout)~~ — done 2026-12-14 (SettingsStore + VaultSettings,
   theme System/Light/Dark, timeout 1/5/15/30 min, 6 tests in
   VaultSettingsTest + 3 custom-timeout tests in AutoLockPolicyTest);
   ~~auto-lock on background~~ done 2026-12-12. Still needs a
   real-device check (change settings, force-stop, reopen)
3. Real Autofill service (unlock-first, then fill) — device-tested
4. ~~Encrypted backup / export for TOTP accounts~~ — done 2026-12-06
   (TotpBackup, Settings > Export/Import); still needs a real-device
   export → wipe → import round-trip
5. HIBP k-anonymity breach check (password never leaves the device)
6. Security audit
