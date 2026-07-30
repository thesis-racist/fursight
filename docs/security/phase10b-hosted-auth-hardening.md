# Phase 10B — Hosted Auth Configuration Hardening

## Baseline result: passed
Completion date: 2026-07-30
## Target policy

- JWT expiry remains 3,600 seconds.
- Refresh-token rotation remains enabled with the 10-second reuse interval.
- Anonymous sign-in remains disabled.
- Manual identity linking remains disabled.
- Email confirmation is required before email/password sign-in.
- Email changes require confirmation at both addresses.
- Hosted secure-password-change enforcement remains disabled in this phase because
  the project uses supabase-kt 3.0.2, which predates the `currentPassword` update
  field added in 3.5.0.
- Passwords require at least 10 characters with lowercase, uppercase, digits,
  and an allowed symbol.
- Signup, recovery, and confirmation emails have a 60-second resend interval.
- Email OTPs remain six digits and expire after 900 seconds.
- Android registration, recovery, and profile password forms enforce the same
  policy before making a network request.

## Hosted preconditions

Before changing the hosted settings:

- Confirm the Email provider remains enabled.
- Confirm the signup-confirmation and recovery templates deliver `{{ .Token }}`,
  because Android verifies six-digit OTP codes instead of handling email links.
- Confirm Google provider settings remain unchanged.
- Confirm whether custom SMTP is configured. The built-in hosted mailer is
  acceptable only for low-volume testing and must not be treated as the
  production delivery baseline.

## Existing-user rollout warning

Strengthened hosted password requirements also apply when an existing email/password
user signs in or changes a password. Existing passwords cannot be inspected. Before
applying the hosted policy, ensure every test or production email/password user has a
recovery path and can reset to the new policy. Google-only sign-in is unaffected.

## Deployment boundary

Apply the hosted changes through the Supabase Dashboard only. Do not run
`supabase config push` in this phase: the repository config intentionally retains
local-development Site URL and redirect values, while that command updates the
linked project from the complete local configuration file.

Change only the approved Phase 10B Auth fields. Do not change:

- Google provider enablement, client IDs, or secrets;
- SMTP credentials or sender identity;
- Site URL or redirect allowlist;
- Edge Function settings;
- Storage, PostgREST, Realtime, or database configuration.

Record the hosted values after applying them and leave every unrelated setting
unchanged.

## Deferred controls

CAPTCHA is not enabled in this phase because the Android client does not yet
collect or pass a CAPTCHA token. Enabling it first would break signup and
password-recovery requests.

Secure-password-change enforcement, TOTP MFA, passkeys, session timeboxing,
single-session enforcement, and leaked password protection are not exit criteria
for this phase. They require an SDK upgrade or dedicated product flows, plan
verification, and separate acceptance testing.

## Verification

After applying the hosted configuration:

1. Re-open the hosted Auth settings and confirm every target value exactly.
2. Register a new email user and confirm that sign-in is blocked until the
   six-digit confirmation OTP is verified.
3. Confirm a second email request is rate-limited for 60 seconds.
4. Confirm an invalid password is blocked locally without a network request.
5. Confirm a valid policy password can register, reset, and update successfully.
6. Confirm Google native ID-token sign-in remains successful.
7. Run `scripts/verify-final.ps1 -SkipConnectedTests`.
8. Run `scripts/verify-final.ps1` with a connected device or emulator.


