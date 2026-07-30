# Phase 10C — Android Session, Logout, and Backup Hardening

## Baseline result: passed
Completion date: 2026-07-30
## Scope

Phase 10C protects Android authentication credentials at rest, makes logout locally reliable during network failures, separates remembered and non-remembered sessions, clears user-scoped caches, and prevents app data from entering Android cloud backup or device-to-device transfer.

## Pre-hardening findings

- FurSight serialized the complete Supabase `UserSession` into Preferences DataStore.
- The serialized value included access, refresh, and provider credentials.
- Supabase Auth also used its default Settings-backed session manager, creating a second persistent session path.
- A remote logout exception could prevent local session and Credential Manager cleanup.
- Pet state was not cleared when returning to the login screen.
- Backup rules excluded only selected DataStore files while most application data remained eligible for cloud backup or device transfer.
- Password recovery established an Auth session and did not explicitly clear it after the new password was accepted.

## Implemented controls

### Session persistence

- `SessionStore` is the only Supabase Auth `SessionManager`.
- Remembered sessions are serialized only immediately before encryption.
- Session payloads use AES-256-GCM with an Android Keystore key.
- Encrypted session files are written atomically under `noBackupFilesDir`.
- Non-remembered sessions are never written to persistent storage.
- Automatic Supabase session loading is disabled; restoration is explicit and bounded by a 15-second timeout.
- Refreshed remembered sessions are automatically re-encrypted through the custom manager.
- Legacy plaintext DataStore and supabase-kt Settings keys are removed during initialization.
- The Auth code-verifier cache is memory-only.

### Logout and recovery cleanup

- Remote token revocation is attempted first but cannot block local cleanup.
- Local Supabase state, the encrypted session file, and Google Credential Manager state are always cleared.
- Pet, health-log, and profile UI caches are cleared before navigation returns to login.
- Password-recovery completion updates the password and then performs the same local sign-out cleanup.

### Backup and transfer

- `android:allowBackup` is false.
- Legacy full-backup rules exclude every supported application-data domain.
- Android 12+ cloud-backup and device-transfer rules exclude credential-protected and device-protected application-data domains.
- Session ciphertext is additionally stored under `noBackupFilesDir` as defense in depth.

## Rollout behavior

The first Phase 10C build intentionally deletes legacy plaintext session records instead of migrating them. Users who were signed in on an earlier build must authenticate once again. New remembered sessions are then stored only in the encrypted no-backup format.

## Required manual validation

1. Update an earlier signed-in build to Phase 10C and confirm one-time reauthentication is required.
2. Sign in without Remember me, force-stop and relaunch, and confirm the login screen appears.
3. Sign in with Remember me, force-stop and relaunch, and confirm the session restores.
4. Disable networking, log out, and confirm the login screen appears and no prior pet/profile/log state remains.
5. Force-stop and relaunch while still offline; confirm the logged-out state persists.
6. Re-enable networking and sign in as another account; confirm no data from the previous account appears before or after loading.
7. Complete password recovery and confirm the app requires a fresh sign-in afterward.
8. Confirm Google account selection is shown again after logout rather than silently reusing stale Credential Manager state.
9. Run the encrypted-session instrumentation test on an API 24+ device or emulator.
10. Inspect Android backup behavior and confirm no FurSight app data is included in cloud backup or device transfer.

## Verification evidence

Record the following before changing the baseline result to `passed`:

- `supabase test db` passed.
- `supabase db lint --local --level error --fail-on error` passed.
- `scripts/verify-final.ps1 -SkipConnectedTests` passed.
- `scripts/verify-final.ps1` passed with a connected device or emulator.
- All ten manual validation steps passed.

## Deferred work

- Biometric-gated session access is not required for this release.
- Multi-device remote sign-out remains governed by the hosted Supabase Auth session policy.
- Backup re-enablement requires a separately reviewed data classification and encrypted backup design.

