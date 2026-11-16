# FurSight

Native Android pet-care management thesis project (`com.thesis.fursight`). Users manage dogs and cats, track health logs, receive Phi-powered pet-care guidance, and find nearby veterinary clinics.

## Authoritative Project Guidance

- `.agents/architecture.md` defines the canonical architecture.
- `.agents/conventions.md` defines coding, testing, and security conventions.
- This `AGENTS.md` records the current implementation, setup, commands, and known product limitations.

The architecture migration and production hardening are complete. New and changed code should follow the standards directly; do not recreate legacy coordinator, cross-feature, or placeholder-layer patterns.

## Current Architecture

- Single-activity, single-module Jetpack Compose application.
- Feature packages:
  - `auth`
  - `calendar`
  - `chatbot`
  - `dashboard`
  - `logs`
  - `notifications`
  - `pets`
  - `users`
  - `vets`
- Shared models and contracts live in `core/model` and `core/domain`.
- Shared logging UI lives in `core/ui/logging`.
- Root composition is handled by `MainActivity`, `DashboardScaffold`, `AppModule`, and `PetCareContextAdapter`.
- Koin modules currently exist only for features with injectable dependencies:
  - `authModule`
  - `petModule`
  - `logModule`
  - `chatbotModule`
  - `dashboardModule` (upcoming medical care dates)
  - `calendarModule` (scheduled care dates)
  - `vetModule` (nearby clinic search)
  - `userModule`
  - `notificationModule` (inbox, preferences, and FCM registration)
- Every declared `*Module.kt` must be listed in the `di/AppModule.kt` `allModules` collection. An unregistered module compiles cleanly but throws `NoBeanDefFoundException` at runtime; `AppModuleRegistrationTest` guards this.
- The project intentionally has no generic global `UiState`. Use feature-specific state models or focused read-only flows.

## Tech Stack

- Language: Kotlin 2.2.10 (the `kotlin("plugin.serialization")` plugin is pinned separately to 2.0.21)
- Build: Gradle Kotlin DSL, AGP 9.2.1
- UI: Jetpack Compose, Compose BOM 2024.12.01, Material 3
- Platforms: minSdk 24, compileSdk/targetSdk 35
- Dependency injection: Koin 3.5.3
- Backend: Supabase Auth, PostgREST, Storage, and Edge Functions
- Supabase baseline: `user_profiles`, profile triggers, `avatars`, and `pet-images` are reproducible from migrations and `config.toml`
- Health-log backend: Android Quick Logs read and write structured `health_logs` rows through authenticated PostgREST; rows remain pet-owned and protected by RLS
- Medical-record backend: `medical_records`, attachment metadata, and a private `medical-records` bucket are owner-protected
- Chat backend: `chat_conversations` and immutable `chat_messages` support opt-in durable AI history; `chat_message_feedback` holds the owner's rating and optional thumbs-down reason per reply
- Veterinary finder backend: authenticated `vet-clinic-search` proxies the Geoapify Places API (`pet.veterinary` category) without persisting coordinates or clinic content
- Breed catalog backend: authenticated `breed-catalog` proxies TheDogAPI and TheCatAPI `/v1/breeds` with a 24-hour server-side cache and returns breed names with metric weight ranges where providers supply them; `THE_DOG_API_KEY` and `THE_CAT_API_KEY` stay in Supabase secrets
- Knowledge base backend (owner decision, 2026-11-15, from the panel's revision list): `knowledge_passages` holds passages of the Merck/Merial Manual for Pet Health (Home Edition) with a gte-small embedding (pgvector, 384 numbers) and a full-text column. It is server-only (RLS on, no client policy or grant). The secret-protected `knowledge-ingest` Edge Function embeds and stores passages; `pet-care-chat` reads them through `match_knowledge_passages`
- Notification backend: durable `notification_preferences` and `notifications` generate deduplicated medical due reminders through Supabase Cron
- Push backend: FCM device registrations and delivery attempts are server-controlled, deduplicated, and dispatched through a secret-protected Edge Function
- Account deletion: authenticated `delete-account` purges the caller's Storage objects and removes the Supabase Auth user, cascading every durable table
- Networking: Ktor for Supabase; OkHttp for authenticated Edge Function clients
- AI: Phi-4-mini-instruct through the authenticated `pet-care-chat` Edge Function and the Hugging Face Space
- FurSight AI conversation is text-only and uses the current Phi-4-mini-instruct deployment. Chat has no file or image upload action.
- AI context: with the owner's explicit approval, the Edge Function loads selected pet profiles, their Care Passport records, active special conditions shared with the AI, their recent health logs, each pet's health state (derived from the last 14 days of daily-check codes, never notes), and recent chat text; pet photos and other pets' notes are excluded
- AI scope (owner decision, 2026-11-12): picking or naming pets gives a FOCUSED context (full profiles, records, recent logs) for those pets only. General guidance with no pet picked or named is a household OVERVIEW: every owned pet in brief, ordered by attention (Contact your vet first), with health state, shared conditions, ongoing illness/medication titles and next care dates only. No raw logs and no record notes are sent in an overview. The prompt tells the model to answer general care questions generally and mention a pet only when it changes the advice. Overview chats save no context pets, so they stay "General guidance" in chat history. An owner with no pets gets GENERAL (no pet data).
- AI knowledge base (owner decisions, 2026-11-15): for every question `pet-care-chat` looks up the closest passages (`knowledge.ts`). Meaning search comes first: the question, plus the species and current concern words of one or two focused pets, is embedded with the Edge Runtime's built-in gte-small model and matched by cosine similarity (`MIN_SIMILARITY` 0.8, up to 3 passages). Keyword search is the backup and runs only when the embedding could not be made; a keyword match must share two key words with the question. The passages join the pet-context system message as "Vetted reference notes", and the best passage becomes the reply's source line (`source` in the response, `chat_messages.source_citation` in history through `persist_chat_exchange_with_source`). The app shows one line under the reply, "Source: book - section, p. N" (`ReplySourceLine`), and never the book's text. No passage means no source line and the reply works as before, so an empty knowledge base changes nothing. A lookup failure never fails the chat. The similarity threshold has not been tuned against real questions yet, because the book has not been imported. Only structured check words reach the lookup: never pet names, notes or record text.
- FurSight AI screen (owner decision, 2026-11-14): the pet-picker chip ("General guidance" / "About X") is gone; a **Chat history** button sits in its place under the title, and the top bar keeps only New chat. Pets still focus a chat three ways: Ask AI on a pet profile (`initialPetId`), naming a pet in the question (server-side), and reopening a saved conversation. `PetPickerBottomSheet`, `QuickScopeRow` and `PremiumFocusCard` are no longer used by the screen but were kept (deleting production files needs the owner's OK).
- Persistence:
  - Supabase for durable remote pet/profile data, structured health logs, medical records, private attachment metadata, in-app notifications, and push-delivery state
  - Android Keystore-protected AES-GCM storage in `noBackupFilesDir` only when the user enables Remember me
  - DataStore for non-secret profile cache and theme preferences
  - In-memory Android flows as synchronized UI projections of durable `health_logs`; Supabase remains the source of truth
  - In-memory state for non-remembered sessions and transient selected-pet state
- Maps: Google Maps Compose and Play Services Location
- Places: Geoapify Places API through the authenticated `vet-clinic-search` Edge Function (replaced Google Places due to a billing requirement)
- Image loading: Coil
- Coroutines: 1.9.0
- Tests: JUnit 4, MockK, kotlinx-coroutines-test, AndroidX Test, Espresso, Compose Test

## Fresh Clone Setup

Create `local.properties` in the repository root:

```properties
sdk.dir=your-android-sdk-path
SUPABASE_URL=https://your-project.supabase.co
SUPABASE_ANON_KEY=your-anon-key
GOOGLE_WEB_CLIENT_ID=your-web-client-id.apps.googleusercontent.com
GOOGLE_MAPS_API_KEY=your-android-maps-key
FIREBASE_APP_ID=your-firebase-android-app-id
FIREBASE_API_KEY=your-firebase-android-api-key
FIREBASE_PROJECT_ID=your-firebase-project-id
FIREBASE_SENDER_ID=your-firebase-sender-id

# Optional: release signing. Without these, assembleRelease produces an unsigned APK.
RELEASE_STORE_FILE=C:/path/outside/repo/fursight-release.jks
RELEASE_STORE_PASSWORD=your-store-password
RELEASE_KEY_ALIAS=fursight
RELEASE_KEY_PASSWORD=your-key-password
```

Keep the release keystore outside the repository and back it up; Android refuses updates signed with a different key. Its SHA-1 must be registered alongside the debug SHA-1 for the Google Sign-In Android OAuth client, the restricted `GOOGLE_MAPS_API_KEY`, and the Firebase Android app.

Do not place Phi provider credentials in `local.properties`, Gradle, Android resources, or source code.

Configure hosted Edge Function secrets instead:

```powershell
supabase secrets set `
    PHI_API_KEY="<your-hugging-face-token>" `
    PHI_REQUESTS_PER_HOUR="20"
```

Configure a server-side Places key (do not put it in Android source):

```powershell
supabase secrets set `
    GEOAPIFY_API_KEY="<your-geoapify-api-key>" `
    VET_SEARCH_REQUESTS_PER_HOUR="30"
```

Configure the breed data keys (hosted secrets only; never put them in Android source or `BuildConfig`):

```powershell
supabase secrets set `
    THE_DOG_API_KEY="<your-thedogapi-key>" `
    THE_CAT_API_KEY="<your-thecatapi-key>"
```

Configure the knowledge base import secret (at least 32 characters; hosted secrets only):

```powershell
supabase secrets set `
    KNOWLEDGE_INGEST_SECRET="<a-long-random-secret>"
```

Apply migrations and deploy the authenticated Edge Functions to the correct linked Supabase project. Run `supabase db push` first: the app and `pet-care-chat` read columns and functions the migrations create.

```powershell
supabase db push
supabase functions deploy pet-care-chat
supabase functions deploy vet-clinic-search
supabase functions deploy delete-account
supabase functions deploy breed-catalog
supabase functions deploy knowledge-ingest
```

`knowledge-ingest` fills the knowledge base. It accepts `POST` with the header `x-fursight-ingest-secret` and a JSON body `{ "sourceTitle": "...", "passages": [{ "chapter", "section", "pageStart", "pageEnd", "species", "content" }] }`, at most 10 passages per request. Sending the same passage text again updates it. Keep JWT verification on for it too (send the anon key as the bearer token); the secret is the real guard.

Do not deploy `pet-care-chat`, `vet-clinic-search`, `delete-account`, `breed-catalog`, or `knowledge-ingest` with `--no-verify-jwt`.

## Common Commands

```powershell
# Compile
.\gradlew.bat :app:compileDebugKotlin --console=plain

# Install and launch
.\gradlew.bat :app:installDebug --console=plain
adb shell am start -n com.thesis.fursight/.MainActivity

# JVM tests
.\gradlew.bat :app:testDebugUnitTest --console=plain

# Instrumentation tests
.\gradlew.bat :app:connectedDebugAndroidTest --console=plain

# Lint
.\gradlew.bat :app:lintDebug --console=plain

# Minified release validation
.\gradlew.bat :app:assembleRelease --console=plain

# Edge Function format, lint, and type check
deno fmt --check supabase/functions
deno lint supabase/functions
deno check --config supabase/functions/<name>/deno.json supabase/functions/<name>/index.ts

# Edge Function type-check and tests (format, lint, check, test above); breed-catalog and pet-care-chat have Deno test suites
supabase db lint --local --level error --fail-on error
```

Connected instrumentation tests must pass before final acceptance. Before accepting a change, the Gradle checks above, the Deno Edge Function format/lint/check, and `supabase db lint --local --level error --fail-on error` must all pass.

## Current Testing Baseline

- 451 JVM unit tests covering the FurSight AI source line (label and reply mapping), the first-run permission list, reproductive status by sex, the pet card brief and today's check marks, Furi feedback thanks copy and thumbs-down reasons, the avatar object path, carousel pet memory, inbox count labels, reply scope labels, concern follow-up nudges, the scheduled-care choices (complete, reschedule, remove), the state-led carousel (ring fill, ordering, the 3-day concern window, mention-only weight), picker order and mood wording, the notification inbox (grouping, filters, check-in bundles, relative time, streak card copy, optimistic dismiss), the Care Passport health history and conditions, pet tone and state, Daily check batch saving, reminder grouping, concern urgency (observe versus urgent), the Wellness Score (daily points, completeness caps, red flags, 7/14-day windows, mood), the Care Score (coverage, follow-through, scheduled care, load bonus, streak, badges), ranked Home quests, calendar care-date edit and removal, Quick Log mood categories and mood icon mapping, ViewModels, repositories, password policy, session cleanup, in-memory projections, row mapping, domain validation, the vets clinic-search integration, breed catalog loading, suggestion filtering, field synchronization, chat suggestion-prompt visibility, dashboard load-start timing, and the home skeleton readiness/timeout predicate.
- 133 instrumentation tests covering the FurSight AI source line under a reply, the FurSight reminder notification (logo icon and green), reproductive status options by sex, Furi feedback reasons, calendar pet filter chips and care-date removal, login, registration, OTP verification, forgot-password, calendar, dashboard log-history controls, the vaccination passport, vet clinic cards, breed autocomplete suggestions, AI chat suggestion visibility, the dashboard skeleton placeholders, the offline banner, and encrypted remembered-session storage.
- `GoogleNetworkCheckInstrumentedTest` and `DashboardConnectivityInstrumentedTest` assert the device is offline, so they only pass when the device under test has no network. Run `connectedDebugAndroidTest` with the emulator/device in airplane mode (`adb shell svc wifi disable; adb shell svc data disable`) or those tests will fail with "Expected the device to be offline for this test" for environmental reasons. Filter single connectivity checks with `-Pandroid.testInstrumentationRunnerArguments.class=<fully-qualified-class-name>` (quoted, one class per run) instead of `--tests`, which newer AGP rejects for `connectedDebugAndroidTest`.
- New and changed behavior should target at least 70% meaningful coverage.
- Test source sets are not packaged into the release APK and should remain version-controlled.
- The `breed-catalog` Edge Function has provider response-mapping Deno tests.
- `pet-care-chat` has knowledge base Deno tests (`knowledge_test.ts`: key words, species, lookup and keyword backup, source line, reference notes), and `knowledge-ingest` has batch validation Deno tests (`passages_test.ts`).

## Security Requirements

- `local.properties`, signing files, `.env` files, build outputs, and `supabase/.temp/` must remain untracked.
- Android client configuration may be injected from `local.properties`; privileged provider credentials must remain in Supabase secrets.
- The Android app must call the authenticated `pet-care-chat` Edge Function rather than the Phi provider directly.
- The Android app must call `vet-clinic-search` rather than the Places provider directly; `GEOAPIFY_API_KEY` belongs only in Supabase secrets.
- `THE_DOG_API_KEY` and `THE_CAT_API_KEY` belong only in Supabase secrets; never embed them in Android source, `BuildConfig`, resources, or the APK.
- Keep `GOOGLE_MAPS_API_KEY` separate and restrict it to the Android package/signing certificates and Maps SDK for Android.
- Do not persist user search coordinates or Geoapify place content; clinic results are transient and returned with `Cache-Control: no-store`.
- Chat messages are persisted only through `persist_chat_exchange`; authenticated clients may read their history but may not forge assistant messages.
- AI context consent for the Care Passport (owner decision, 2026-11-12): `pet-care-chat` sends each context pet's `medical_records` rows (title, type, dates, clinic, notes, illness/medication status) and its active `pet_conditions` rows whose `share_with_ai` is true. Conditions share by default and can be switched off per condition; only a condition's name, category, severity and avoid list are sent, never its notes. Attachment metadata, Storage paths and medical files must never be sent to the AI.
- The knowledge base is server-only. `knowledge_passages` must keep RLS on with no client policy or grant, `match_knowledge_passages` must stay executable by `service_role` only, and the app must never receive a passage's text: only the short source line (book, section, page). `knowledge-ingest` must reject every request without the matching `KNOWLEDGE_INGEST_SECRET`, and the app must never call it. Questions are embedded inside the Edge Runtime; do not send them to an outside embedding service.
- Never log tokens, passwords, email addresses, health notes, profile data, provider responses, or other PII.
- Keep Android cleartext traffic disabled.
- Keep Android app backup disabled and preserve complete cloud-backup and device-transfer exclusions for every app-data domain.
- Never persist access, refresh, or provider tokens in DataStore, ordinary SharedPreferences, databases, logs, or backup-eligible files.
- Remembered Supabase sessions must use the custom Android Keystore AES-GCM `SessionStore` under `noBackupFilesDir`; non-remembered sessions remain memory-only.
- Session persistence is opt-in. `rememberMe` is hoisted in `LoginScreen` (via `rememberSaveable`), starts `false`, and drives `LoginForm` through `RememberMeCheckbox`. `RegisterForm` has no checkbox and takes no `rememberMe` parameter: `LoginScreen` forwards the same hoisted value to `onRegister` and to the register screen's Google callback, so registration still honours a choice made on the login screen without asking twice. Every sign-in path must honour it: `AuthViewModel.signUp` records it in `_pendingRememberMe` so `verifyRegistrationOtp` persists only when the user opted in, and `verifyPasswordAndLinkGoogle` always persists `false` because that dialog offers no checkbox. Never hardcode `rememberMe = true` or seed the checkbox checked — writing an encrypted session file must be an explicit user choice on every path.
- `LoginScreen` keeps its navigation state (`mode`, `sharedEmail`, `isLoginVerification`) in `rememberSaveable` so a rotation does not return the user to the login screen mid-flow. Never move OTP digits or password fields to `rememberSaveable`: the saved-instance-state bundle may be written to disk by the platform, and those are authentication secrets. Restoring the OTP screen after process death is safe only because `verifyRegistrationOtp` and `verifyPasswordResetOtp` report `MSG_NO_PENDING_REGISTRATION` / `MSG_NO_PENDING_RESET` instead of silently doing nothing.
- Logout and password-recovery completion must clear the Supabase local session, encrypted session file, Google Credential Manager state, and every user-scoped in-memory cache even when remote revocation fails.
- Keep hosted Auth password policy and Android validation aligned. Hosted Auth sets a minimum length of 8 and no character requirements, so `PasswordStrengthPolicy.meetsPolicy` — length >= `PasswordStrengthPolicy.MIN_LENGTH` — is the only rule permitted to block submission on `RegisterForm`, `ForgotPasswordResetForm`, and `PasswordEditorDialog`. The digit and complexity checklist entries stay advisory: they guide the user toward a stronger password without rejecting one the hosted backend accepts. Never gate submission on the checklist, or letter-only and digit-only 8-character passwords become unsubmittable even though the server permits them.
- `supabase/config.toml` configures only the local `supabase start` stack and does not describe the hosted project. Its password settings are stale and must never be treated as hosted policy; do not run `supabase config push` (see the Auth redirect rule above).
- Hosted secure-password-change enforcement must stay disabled. When enabled, GoTrue requires a reauthentication nonce for password reset too, because reset reuses the same `updateUser` call (supabase/supabase#15653); supabase-kt3.0.2 exposes neither `reauthenticate()` nor a `nonce` field, so `updatePasswordAfterReset` fails with "Password update requires reauthentication." and the reset flow dead-ends at the final step.
- Auth transport failures must be classified by inspecting `io.github.jan.supabase.exceptions.HttpRequestException`, which supabase-kt 3.0.2 throws for every failed HTTP call. It extends `java.lang.Exception` and carries no nested cause, so an `IOException`-only check silently misses offline requests.
- Credential Manager reports offline Google sign-in failures as a `GetCredentialException` subtype, which also extends plain `java.lang.Exception` and never carries an `IOException` cause; Play Services logs the real `net::ERR_INTERNET_DISCONNECTED` internally. `GoogleSignInManager.toCredentialFailure` must therefore convert such failures to `IOException` using a `ConnectivityManager` check so the shared `AuthFailure.NetworkUnavailable` mapping applies. Consult connectivity only after Credential Manager has failed, and never reclassify `CancellationException` or `GetCredentialCancellationException`, so dismissing the account picker is not misreported as a connectivity problem.
- Registration must never surface `AuthFailure.EmailAlreadyRegistered` on this project. Measured against hosted GoTrue (logcat tag `FurSightSignupDiag`, 2026-10-05): registering an existing **confirmed** address returns HTTP **200** with a *sanitized fake user* (`identities` empty, `confirmed_at` null), not `email_exists`/`user_already_exists`. In `signup.go`, `ErrorCodeUserAlreadyExists` is returned **only** when `config.Mailer.Autoconfirm || config.Sms.Autoconfirm` is true; with email confirmation required, confirmed duplicates instead fall through to `sanitizeUser(...)` + `sendJSON(200, sanitizedUser)`. This is hardcoded, has no config flag, and is tracked upstream as supabase/auth#1517 (open, `Type: bug`).
- Therefore the Android client **cannot** distinguish a confirmed duplicate from a new signup, and must not try. Two approaches are forbidden: (a) probing with a password sign-in — GoTrue returns `email_not_confirmed` for *every* unconfirmed account, including one the signup just created, so it proves nothing; (b) branching on the sanitized response's empty `identities` — that field is exactly the anti-enumeration signal GoTrue emits pre-authentication, so reading it turns registration into an account-existence oracle for anyone who types an address.
- A successful signup is therefore always ambiguous, and the client must always show the OTP screen. `MSG_EMAIL_ALREADY_REGISTERED` and `AuthFailure.EmailAlreadyRegistered` are unreachable on this project; keep the mapping in `toAuthFailure()` only as defensive handling for a future tenant whose Auth config enables autoconfirm.
- The OTP screen for a successful *registration* must carry the exact sign-in hint `Didn't get a code? Try logging in.`, shown unconditionally so its presence cannot be used to infer whether an account already exists. The sign-in-verification OTP screen must not show it. Keep the hint short and generic, and do not mention password reset, sign-in verification, or any other screen in the registration flow; `OtpVerifyFormTest` guards both the copy and its registration-only wiring.
- With email confirmation enabled, signUp issues no session, so never treat the signup response's returned user as proof of authentication.
- Generic invalid-credential and password-reset messaging must stay non-enumerating; never reveal whether an address is registered.
- Require email confirmation, dual email-change confirmation, a 60-second email resend interval, and 15-minute email OTP expiry.
- The 60-second resend interval is enforced client-side by `AuthViewModel.resendSecondsRemaining`, which starts on every successful send (sign-up, registration resend, and password-reset send) and blocks the resend paths while it runs. Hosted Auth remains the authority; the countdown only avoids a guaranteed rate-limit rejection. It is derived from local send time and never from the server response, so it must stay identical for a genuinely new signup and for an ambiguous duplicate signup.
- Every primary auth button (Login, Create account, Send Reset Code, Reset Password) must use the shared `authButtonColors()`. A button that omits the disabled container colour falls back to the Material default and looks washed out next to the others.
- Do not enable hosted secure-password-change enforcement until the Android client can submit `currentPassword` or a reauthentication nonce; supabase-kt 3.0.2 does not expose the required current-password field.
- Do not enable Auth CAPTCHA until Android supplies CAPTCHA tokens for signup, verification, and recovery requests.
- Do not add wildcard production Auth redirects; preserve only explicitly approved URLs and mobile schemes.
- Hosted confirmation and recovery email templates must deliver `{{ .Token }}` because Android verifies six-digit OTP codes directly.
- Use custom SMTP before production traffic; the built-in hosted mailer is only suitable for low-volume testing.
- Do not run `supabase config push` for hosted Auth hardening while `config.toml` still contains local Site URL and redirect values; change the approved hosted Auth fields in the Dashboard instead.
- Maintain RLS and storage ownership policies for all durable Supabase data.
- A health-log row must reference a pet owned by the same `user_id`; preserve the composite `(pet_id, user_id)` foreign key.
- Quick Log writes must preserve the structured `log_type`, `category_code`, `numeric_value`, and `unit` contract instead of reconstructing values from display text.
- A medical record and its attachment metadata must reference the same user-owned pet; preserve all composite ownership foreign keys.
- Medical attachments belong in the private `medical-records` bucket and must use `<user-id>/<pet-id>/<record-id>/<attachment-id>.<ext>` paths.
- Create attachment metadata before uploading the corresponding medical file; Storage reads and uploads require an exact registered `storage_path`. Delete the Storage object before deleting its metadata or parent record.
- Profile client access is authenticated-only; trigger functions must not be directly executable by client roles.
- Security-definer functions require explicit privileges and a controlled `search_path`.
- Reminder generation must remain server-controlled; clients may read notifications and update only `read_at` and `dismissed_at`.
- FCM registration tokens are confidential server-side routing identifiers; never log them or expose push-delivery tables through client grants.
- `dispatch-push-notifications` disables platform JWT verification only because Supabase Cron cannot provide a user JWT; the function must reject every request without the matching `PUSH_DISPATCH_SECRET`.
- Account deletion must remain server-controlled. The Android app has only the anon key, so it can never delete an Auth user directly; it must call the authenticated `delete-account` Edge Function, which resolves the target user solely from the verified JWT and never from a request body.
- `delete-account` must purge the caller's `avatars`, `pet-images`, and `medical-records` Storage objects before removing the Auth user. Postgres cascades do not clean `storage.objects`, and the row-level context needed to reach those objects is gone once the Auth row is deleted.
- Account deletion is a hard delete and is unrecoverable. There is no grace period or tombstone.
- Do not persist notification payloads containing medical notes, provider names, attachment filenames, or Storage paths.

## Wellness Score, Care Score and Reminders

- Scoring is pure Kotlin in `feature/dashboard/presentation/state` (`WellnessScore.kt`, `CareScore.kt`, `CareQuest.kt`) and reads only structured `category_code` / `numeric_value`, never note text.
- Wellness Score (pet health): five factors at 20% each. Appetite, stool and energy are daily checks; a missing one earns 0 and caps the day (2 of 3 at 79, 1 of 3 at 59). Weight (latest weigh-in within 14 days, else profile weight) and vaccines carry over; a weight with no breed reference (or no birth date) is unmeasured and left out of the denominator, never scored 5. Blood in stool caps the day at 39 and counts if logged at any time that day (a later normal stool cannot hide it); diarrhea and very poor appetite cap at 59 and follow the latest log. Windows are Today, 7 days and 14 days (days 8-14 at half weight). 7D and 14D average only logged days: missed logs are owner effort and belong to the Care Score, so an empty window has no score rather than 0. Nothing older than 14 days counts.
- Pet tone and state (`PetTone.kt`, spec `.agents/pet-tone-and-state-spec.md`) are the single health signal behind every chip, card colour, mood face, ring and status panel. Each logged day's target is 80% the average of the checks logged plus 20% vaccines, capped by red flags; weight is left out because it is mention-only (owner decision, 2026-11-13). The tone replays 14 days, falling faster (0.40) than it recovers (0.25), blood snaps it to 15, and silent days hold it. States (shown labels): Doing great, Doing well, Drifting, Observe, Needs a closer look, Contact your vet, Recovering, Quiet. "Doing great" and "Doing well" replaced "Thriving" and "Steady" on 2026-11-13 (owner decision); the code names stay `THRIVING` and `STEADY`, and the label lives only in `PetHealthState.label` and `STATE_LABELS` in `healthState.ts`. An urgent concern forces Contact your vet and any concern holds at least Observe, so the chip, headline and colour cannot disagree. Do not add a second health colour or label source.
- Everything the owner sees follows the state, never the tone number (owner decision, 2026-11-13). Each state has one colour (`petStateColor`: Thriving green, Steady lime, Drifting yellow, Observe amber, Needs a closer look orange, Contact your vet red, Recovering blue, Quiet grey) and a fixed ring fill (`ringFill`: 100/80/65/60/45/30/15%, Quiet an empty dashed grey ring), and the ring's spoken label is the state. The Home carousel and View all are ordered by `orderCardsByHealthState`: state rank (Contact your vet, Needs a closer look, Observe, Drifting, Recovering, Quiet, Steady, Thriving), then the stronger concern or care need, then the lower tone, then name. View all filters by state.
- A daily-check concern counts only while its log is within `CONCERN_WINDOW_DAYS` (3 calendar days: today and the 2 before); a newer normal log of the same check still clears it sooner. A weight outside the breed range is mention-only: it can lead the card ("Review X's weight") and a Reminder, but it never sets the concern level or the state, and a daily-check concern always wins the headline.
- The Wellness card, the Care Trophy and the profile's Care score chip are hidden behind `SHOW_SCORE_CARDS = false` (owner decision, 2026-11-13). Both scores keep running: Reminders rank by Care, and the streak feeds the inbox and streak reminders.
- `pet-care-chat` computes the same state server-side (`healthState.ts`, a port of `PetTone.kt` and the concern rules of `PetCarePriority.kt` from the daily-check codes only) and adds one line per pet to the AI context, including the current concern in owner words ("diarrhea, logged today"). Logs reach the AI as owner words (`checkWords`), never raw codes. The app sends its `localDate` with every chat request, so the server's "today" matches the phone (it falls back to UTC when the date is missing or more than a day off). Keep the two implementations aligned; their tests cover the same scenarios. The prompt tells the model to name symptoms with the exact words of the concern line ("loose stool" is not diarrhea). `ensureHealthDisclaimer` appends "This is general information, not a diagnosis…" to any health answer that lacks it, and the response carries `focusPetIds`, so the app labels a reply "About Cassie" instead of "General guidance" when a pet was picked or named.
- Care Score (owner effort, kept separate from health): per pet 50% daily-check coverage, 25% follow-through within 48 hours of a concern, 25% scheduled care not overdue; a part with nothing to measure gives its share to the others. Overall = 0.7 x average + 0.3 x lowest pet + load bonus min(8, 2 x (pets - 1)), only while every pet is at 50 or above.
- Streak: consecutive days on which every pet has at least 2 of 3 daily checks; today joins once it qualifies.
- Home shows Reminders below the pet carousel (the Care Trophy is hidden). Reminders rank: logged concern, overdue care date, weakest pet's checks, care due today, dates within 7 days, other missing checks; two or more ordinary "Log X's daily checks" rows group into one expandable "Daily checks · N pets left" row (the weakest pet keeps its own row). Dates further out live only in the Calendar. Reminders only redirect: a care date opens the Calendar, a logged concern scrolls Home up and swipes the carousel to that pet's card, and daily-check rows open the pet profile. On a concern's last day in the 3-day window its row asks "Is Leo's stool back to normal?" (`concernFollowUpNudge`) and opens the profile to log. The carousel remembers the shown pet, not the position, so a reorder after logging keeps the same pet. There is no quick logging from Reminders.
- Concerns use an urgency scale so one off day is not alarming. `ConcernLevel.OBSERVE` (amber, "Observe") is the default; `ConcernLevel.URGENT` applies only to blood in stool, the same serious sign (diarrhea, very poor appetite, tiredness) on another day within 2 days, or two severe signs at once, and makes the state "Contact your vet". Headlines name what is off ("Cardo's stool is a little off"). Red is never used for a single diarrhea log.
- Care Score colours are success, primary and info only; amber and red stay reserved for pet health.
- Log pickers run in a fixed order (owner decisions, 2026-11-13 and 2026-11-14): Appetite Excellent, Very good, Normal, Low, Very poor; Stool Normal, Soft, Hard, Loose, Mucus present, Diarrhea, Blood present; Mood Happy, Energetic, Anxious, Sad, Angry, Tired. Only labels and order changed; stored codes (`JOY`, `ANXIETY`, `ANGER`, `FEAR`, ...) did not. Love is no longer offered: old `LOVE` rows show and count as Happy (`petEmotionForCode`), and `LOVE` stays valid in the database. Log history headlines use the same words (`dailyCheckLabel`). The appetite rename (2026-11-14) is labels only: `VERY_GOOD` reads "Excellent" and `GOOD` reads "Very good", with the same codes and scores; `isSavedCheckLabel` hides the older "Good"/"Very good" words saved in notes, the Calendar titles use `dailyCheckLabel` instead of raw codes, and `healthState.ts` `CHECK_WORDS` gives the AI the same words. The appetite and stool pickers open on Normal (Normal is the middle appetite card), and nothing is chosen until the owner swipes or taps.
- Daily-check sheets never pre-choose a value: Save stays disabled until the owner swipes or taps a card. The Daily check sheet asks only the checks still missing today and saves them through `LogsViewModel.addLogs` (chained `addLog` calls are dropped while a save runs). Appetite notes never store an "(n/5)" score; the level lives in `category_code`, and appetite/stool icons are read from `category_code` with note text only as a fallback for old rows.
- Care dates have one source: `HomeCareViewModel.items` (from `medical_records.next_due_on`). The Calendar edits and removes them through `CalendarCareRepository`, then refreshes that source, so Home and the pet profile update too. Removing a VACCINATION/DEWORMING date, or any record with attachments, clears only `next_due_on`/`next_due_time`; other calendar entries are deleted.
- The pet profile's "Update scheduled care" sheet (`ScheduledCareOutcomeSheet`) offers three large choice cards: Completed (needs a note), Not done (needs a note and a new date) and Remove from schedule (owner decision, 2026-11-13). Remove always asks for confirmation ("Remove this scheduled care?", Keep it / Remove); the item then hides at once and a snackbar offers Undo, and only when it closes (or the profile closes) is the removal sent, using the same `CalendarCareRepository.removeCareDate` rule, wired by `DashboardScaffold` through `CalendarCareViewModel` and followed by a `HomeCareViewModel` refresh. Choice cards use an opaque tint: a translucent container on an elevated `Surface` shows the shadow as a grey block.
- The pet profile opens from the Home pet card carousel; its Care dates button opens the Calendar filtered to that pet. The Pets tab stays the Manage pets screen.
- Every full-screen `DashboardRoute` (Profile, Notifications, FurSight AI, View all, Care Passport) must handle the phone's Back and return to Home; without a `BackHandler`, Back closes the app.
- Home pet cards are photo-first (owner decision, 2026-11-13): the whole card is the one tap target (press-scale, spoken as "Open X's profile") and carries no buttons. A slim see-through strip (`PetCardInfo`) shows the name, breed · age, one brief line with an icon (`petCardBrief`: the concern or its follow-up question, then an off weight, then care due today or overdue, then daily checks left or "All checks done today") and three small today marks for appetite, stool and energy (`todayChecks`: done, off or missing, from the latest log of each today). Keep the strip slim; do not move buttons, scores or extra rows back onto the photo.
- Energy logs accept `LETHARGIC` ("Tired"). Migration `2026111101_add_lethargic_energy.sql` must be applied to the hosted project before shipping, or saving a Tired log is rejected by `health_logs_value_shape_check`.

## Current Product Limitations

- Quick Logs are durable through `public.health_logs`; the Android in-memory store is only a synchronized Compose projection and is cleared on sign-out.
- The Care Passport has four tabs: Vaccines, Deworming, History and Conditions. History covers illnesses (`DIAGNOSIS`, Ongoing/Recovered via `status` and `resolved_on`), checkups (`CHECKUP`), medication (`PRESCRIPTION`, end date in `expires_on`, instructions recorded as prescribed by the vet), lab results and surgeries, each with optional private photo attachments. Checkups use `CHECKUP`, never `VET_VISIT`: `VET_VISIT`/`OTHER` rows are scheduled Calendar appointments, and every Passport type is in `PASSPORT_RECORD_TYPES` so removing a Calendar date only clears `next_due_on`. Photos are re-encoded to JPEG (EXIF stripped, max 1.9 MB), registered in `medical_record_attachments` before upload, and removed from Storage before their row. Special conditions live in `pet_conditions` (owner-only RLS, composite pet ownership FK) and appear only in the Passport's Conditions tab and in FurSight AI context; the pet profile deliberately does not show them (owner decision, 2026-11-12).
- Durable chat tables and the server-owned Edge Function contract support saved conversations once the updated function and token secret are deployed.
- Saved FurSight AI replies take a thumbs-up or thumbs-down in `chat_message_feedback`. A thumbs-down offers optional reasons (Not accurate, Not about my pet, Too long, Not helpful) stored in `reason` (migration `2026111301_chat_feedback_reason.sql`, applied to hosted 2026-11-13; reasons are allowed only on `NEGATIVE`, and changing the rating clears the reason). The row shows "Thanks for the feedback", "What went wrong?" or "Thanks, this helps Furi improve". Helpful rate for reporting: `select count(*) filter (where rating = 'POSITIVE') * 100.0 / count(*) from public.chat_message_feedback;`. The chat's new-conversation label reads "New chat".
- Pet and profile data are durable in Supabase.
- In the add/edit pet sheet, reproductive status follows sex (owner decision, 2026-11-13): Male greys out Spayed, Female greys out Neutered, Intact always stays available (`ReproductiveStatus.fitsSex`). Changing sex clears a status that no longer fits. An older pet saved with a mismatch keeps that option tappable so the owner can clear it.
- Pet breed suggestions come from TheDogAPI/TheCatAPI through the authenticated `breed-catalog` Edge Function, merged with the offline-safe local fallback list (`Aspin`, `Puspin`, and other local options); the breed field always accepts free text.
- Profile settings auto-save and have no Save Changes button. Appearance and avatar persist immediately; the notification, reminder, and AI-suggestion toggles persist to DataStore on toggle; the display name commits to `public.user_profiles.display_name` on focus loss or back press. The display name is app-managed and is never mirrored into `auth.users.raw_user_meta_data`, so Authentication → Users does not reflect in-app name edits.
- Notification and reminder toggles synchronize to `notification_preferences`; AI suggestions remain device-local.
- Clearing the display name to blank does not erase the stored name: `user_profiles_display_name_nonblank_check` rejects blank values, so `updateDisplayName` treats blank as a no-op success.
- Selected-pet state is process-local unless explicitly persisted in a future product change.
- Calendar and dashboard do not currently need repositories or ViewModels; do not add placeholder layers.
- The vets feature is wired end-to-end to `vet-clinic-search` (Geoapify-backed); `VetClinic.businessStatus` is always `null` because Geoapify does not expose an open/closed status field. The Vets screen re-reads the location permission and the phone's Location switch whenever the owner returns, so allowing either in settings works without reopening it, and a switched-off phone location gets its own message. Locating tries a fix under 5 minutes old, then a balanced fix, then GPS (9 s each, 20 s overall), and finally accepts a known position up to 60 minutes old rather than failing.
- Durable in-app reminders from `medical_records.next_due_on` appear in the Android notification inbox, where users can read individual items or mark all as read.
- The inbox loads only non-dismissed rows, newest 100, filtered and ordered in PostgREST; mark-all-read and dismiss are one request each (`in` filter). It shows a care-streak card (from the same `careStreak` rule as Home), Today/Yesterday/This week/Earlier groups, All/Unread/Care/Account filters, and swipe-left to dismiss (sets `dismissed_at`, restored on failure). Three or more plain daily check-ins created within 30 minutes collapse into one expandable row; streak, care-date and account notices never bundle. Tapping a daily check-in opens that pet's profile; a care date opens the Calendar on that pet and `due_on`. Bundle copy never claims checks are still missing, because a notification is a snapshot.
- Streak reminders (migration `2026111203_care_streak_reminders.sql`): `care_streak_days` (service_role only) mirrors the Android streak rule, and `daily_log_copy` swaps in "Keep your N-day care streak going 🔥" (morning) or "Don't forget your care streak 🔥" (evening) when the owner has a streak through yesterday and the pet has fewer than 2 checks today. Only copy changes; creation, dedupe, quiet hours and the one-care-push-per-day limit are untouched. The app recognises streak reminders by "streak" in a `DAILY_LOG` title.
- Care reminders use pet names and varied friendly copy. After `2026100804_friendly_care_push_reminders.sql` is applied, each phone receives at most one ordinary care reminder per local day, between 09:00 and 19:00 in the saved time zone. Every due item remains in the inbox. Password alerts bypass the care quota and quiet hours, while respecting the global notification toggle.
- Calendar care dates and notes store a local time (new entries default to 09:00); timed due-day push reminders follow care times within five minutes (the reminder and push-dispatch cron jobs run every five minutes; `2026101804_throttle_care_cron_jobs.sql` replaced the every-minute cadence after it saturated the Nano-tier database on 2026-10-19 — do not schedule them every minute again), while the existing one-care-push-per-device/day limit remains in place. The selected time appears in dashboard reminders and pet logs.
- Password changes create account notifications through the `2026100803_account_security_notifications.sql` trigger. Migrations `2026100803` and `2026100804` were deployed to the hosted FurSight project on 2026-10-08, following the existing hosted push-window and daily-log migrations at `2026100801` and `2026100802`.
- First run (owner decision, 2026-11-13, revised the same day): a newly installed app shows Android's own permission prompts right at launch, before sign-in, with no FurSight screen in front: notifications (Android 13+), location and camera (`FirstRunPermissionRequest` and `firstRunPermissions` in `core/common/permission`, called from `AppRoot`). It asks once per install (`permission_setup_done` in DataStore, not cleared on sign-out). Nothing is gated on the answers: Vets asks for location again when needed, Take photo asks for camera (the manifest declares `CAMERA`, so `TakePicture` must only launch once it is granted), and the bell or Profile switch asks for notifications. Push registers when notifications become allowed while the app was in the background. The Profile notifications switch shows on only when both the saved preference and the phone allow notifications; switching it on asks Android again, or opens the app's notification settings when blocked. The phone's Camera app may ask for its own location (to tag photos); that prompt belongs to the Camera app, not FurSight.
- Profile → Phone permissions (owner decision, 2026-11-13): Camera and Location switches (`PhonePermissionsSection`) show what the phone really allows and refresh on return. Switching one on asks Android, or opens FurSight's app settings when Android will not ask again; switching one off opens the app settings, because Android does not let an app take back a permission.
- Android registers FCM tokens on every app start when the notification preference is on (and again right after permission is granted), once the four Firebase values are set in `local.properties`. It creates the `medical_reminders` channel and displays foreground push messages through `buildReminderNotification`. Phone notifications use the FurSight logo: `ic_notification` is a one-colour paw-in-ring silhouette (Android draws small icons from their shape only) tinted `fursight_logo_green`, set in the builder and as the Firebase `default_notification_icon`/`default_notification_color` for pushes that arrive while the app is closed. No large icon is set, because newer Android already shows the full-colour app logo beside the text. The updated dispatcher was deployed on 2026-10-08 and accepts account notices without medical due dates. A live temporary-table trigger probe passed without changing an account password, and the scheduled dispatcher health check returned HTTP 200. Receipt on the user's phone still requires a device test.
- Daily-log generation uses explicit morning/evening slots and correctly finds missing appetite, stool, and energy entries. Its deduplication index applies only to `DAILY_LOG`, so separate medical records due for the same pet can all appear in the inbox. Scheduled medical care takes priority over check-ins when selecting the one daily phone reminder.
- The Storage buckets enforce a 2 MiB image limit. Avatars, pet photos and Passport photos are all re-encoded on the phone to JPEG under 1.9 MB with EXIF (including GPS location) stripped (`encodePhotoAsJpeg`); avatars are capped at 1024 px.
- Avatars use the flat `<user-id>_<timestamp>.jpg` path in the public `avatars` bucket. After a new avatar is saved, the previous upload is deleted best effort (`avatarObjectPath` only accepts the user's own `<user-id>_` files, never a Google photo URL).
- The inbox loads the newest 100 notifications, so filter counts at that size read "99+".
- Account deletion is a hard delete. The confirmation gate is a typed `DELETE` phrase only; there is no password re-authentication, so it prevents accidents rather than a hostile attacker who already holds the session.
- If account deletion fails offline, the local DataStore profile cache is retained until the user signs out; remote data is untouched.

## Change Policy

- Follow `.agents/architecture.md` and `.agents/conventions.md` for all new or touched code.
- Do not perform unrelated rewrites during a focused bug fix or feature change.
- Do not introduce a generic global `UiState` solely for consistency.
- Do not add use cases, Koin modules, mappers, or layer directories until real code requires them.
- Keep cross-feature integration behind `core` contracts and root composition adapters.
- Preserve the Supabase Edge Function boundary for privileged AI requests.

## Agent Permissions

Allowed without asking:

- Edit Kotlin, XML, Gradle, SQL migration, Edge Function, test, and project-guidance files.
- Add resources and tests.
- Run Gradle, lint, test, Supabase verification, and local inspection commands.

Ask first before:

- Adding a new dependency.
- Changing the application/package ID.
- Deleting existing production files.
- Modifying `.gitignore`.
- Applying destructive database migrations or changing production RLS policies.
