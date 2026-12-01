# Vault — Secure Password Manager (Android Native)

A clean, trustworthy password manager for Krishna's GitHub portfolio.
Project 3 of 3 (2 Flutter apps + 1 Android native).

Built with **Kotlin + Jetpack Compose + MVVM + Hilt + Room**, using
**SQLCipher-encrypted storage** and **BiometricPrompt unlock**.
No real passwords or keys are in this codebase — the demo vault
contains clearly-marked fake entries only.

> Screenshots: add yours here after your first run
> (e.g. `docs/screenshots/unlock.png`, `docs/screenshots/vault.png`,
> `docs/screenshots/generator.png`).
>
> ![Unlock](docs/screenshots/unlock.png)
> ![Vault](docs/screenshots/vault.png)
> ![Generator](docs/screenshots/generator.png)

## Features

- **Unlock** — master password / PIN setup on first run, BiometricPrompt
  (fingerprint / face) unlock afterwards; biometrics only *unlock*,
  the master password is still required after a restart
- **Vault Home** — search, favourites, categories (Login / Card / Secure Note),
  weak- and reused-password warnings (local check only)
- **Credential Detail** — show/hide password, copy-to-clipboard with
  30-second auto-clear, edit, delete (with confirmation)
- **Add / Edit Credential** — title, username, URL, notes, category,
  live password-strength meter
- **Password Generator** — SecureRandom, length 8–64, upper/lower/digits/
  symbols, ambiguous characters excluded, strength meter, copy with auto-clear
- **Settings** — theme (System / Light / Dark), auto-lock timeout,
  clipboard auto-clear, clear demo data
- **Autofill service: STUB ONLY** — see `data/autofill/VaultAutofillService.kt`.
  It is not registered in the manifest and has not been tested. Do not
  claim Autofill works until it is implemented and device-tested.

## Tech stack

| Area | Choice |
|---|---|
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Architecture | MVVM, Repository abstraction, StateFlow |
| DI | Hilt (see `di/AppModule.kt` — the choice is documented there) |
| Local DB | Room 2.6.1, opened through SQLCipher 4.5.4 |
| Secrets | AndroidX Security Crypto (EncryptedSharedPreferences, Keystore-backed) |
| Biometrics | BiometricPrompt (BIOMETRIC_STRONG + DEVICE_CREDENTIAL) |
| Tests | JUnit 4, kotlinx-coroutines-test, Room in-memory DAO test |

## Security design — read this before trusting the app

**What is encrypted, and how**

1. On first run, a random 32-byte SQLCipher passphrase is generated
   with `SecureRandom` and stored in `EncryptedSharedPreferences`
   (AES256_GCM, key in the Android Keystore).
2. Room opens `vault.db` through SQLCipher's `SupportFactory` using
   that passphrase (`CryptoManager.supportFactory()`), so the database
   file on disk is encrypted at rest.
3. The master password is **never stored**. Only a salted SHA-256 hash
   is kept, to verify unlock attempts.

**What is NOT secure yet in this starter — be honest about it**

- The master-password hash is a single SHA-256, not Argon2 / PBKDF2
  with many iterations. Upgrade to Argon2id (or PBKDF2-HMAC-SHA256,
  600k iterations) before real use.
- Passwords are held as `String` in memory while the vault is unlocked.
  A production app should use `CharArray` and zero it after use, and
  clear the vault from memory on auto-lock.
- Auto-lock on backgrounding and DataStore-persisted settings are
  documented in Settings but not fully wired in this starter.
- The health check is local only: it flags weak / reused passwords.
  It does **not** check real breach databases (that needs a
  k-anonymity HIBP lookup, so the password never leaves the device).
- No security audit has been done. Do not store real credentials in
  this starter until the items above are addressed and it has been
  tested on a real device.

## Folder structure

```
app/src/main/java/com/krishna/vault/
├── VaultApplication.kt, MainActivity.kt
├── core/
│   ├── security/  CryptoManager, BiometricHelper, PasswordGenerator, PasswordStrength
│   ├── theme/     Color, Theme (dark-first, deep blue)
│   └── util/      ClipboardHelper (copy + auto-clear)
├── data/
│   ├── model/     VaultItem, Category, HealthStatus
│   ├── local/     VaultDatabase (SQLCipher), VaultDao, VaultItemEntity
│   ├── repository/ RoomVaultRepository, InMemoryVaultRepository (tests/demo)
│   └── autofill/  VaultAutofillService (STUB — see above)
├── domain/
│   ├── repository/ VaultRepository (interface)
│   └── usecase/   PasswordHealthUseCase
├── di/            AppModule (Hilt)
└── presentation/
    ├── navigation/ NavGraph
    ├── vault/     VaultViewModel, UnlockViewModel, GeneratorViewModel, DetailViewModel
    ├── screens/   Unlock, VaultHome, CredentialDetail, AddEditCredential, Generator, Settings
    └── components/ StrengthMeter, SectionTitle
app/src/test/       PasswordGeneratorTest, PasswordStrengthTest, VaultRepositoryTest
app/src/androidTest/ VaultDaoTest (instrumented — needs a device/emulator)
```

## How to run in Android Studio

Prerequisites: Android Studio Hedgehog or newer, JDK 17, Android SDK 34.

```bash
# 1. Open this folder in Android Studio (File > Open)
# 2. Let Gradle sync (first sync downloads AGP 8.5.2, Kotlin 2.0.20, Hilt, Room, SQLCipher)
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

1. Argon2id / PBKDF2 for the master-password hash
2. CharArray password handling + zeroing on lock
3. DataStore-persisted Settings + auto-lock on background
4. Real Autofill service (unlock-first, then fill) — device-tested
5. HIBP k-anonymity breach check (password never leaves the device)
6. Export / import (encrypted backup), and a security audit
