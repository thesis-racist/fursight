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
  - `userModule`
- Calendar, dashboard, and vets are presentation-only and intentionally have no empty Koin modules.
- The project intentionally has no generic global `UiState`. Use feature-specific state models or focused read-only flows.

## Tech Stack

- Language: Kotlin 2.0.21
- Build: Gradle Kotlin DSL, AGP 8.13.2
- UI: Jetpack Compose, Compose BOM 2024.12.01, Material 3
- Platforms: minSdk 24, compileSdk/targetSdk 35
- Dependency injection: Koin 3.5.3
- Backend: Supabase Auth, PostgREST, Storage, and Edge Functions
- Networking: Ktor for Supabase; OkHttp for the authenticated Edge Function client
- AI: Phi-4-mini-instruct through the `pet-care-chat` Supabase Edge Function
- Persistence:
  - Supabase for durable remote pet/profile data
  - DataStore for session, profile cache, and theme preferences
  - In-memory flows for health logs and transient selected-pet state
- Maps: Google Maps Compose and Play Services Location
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
GOOGLE_MAPS_API_KEY=your-maps-key
```

Do not place Phi provider credentials in `local.properties`, Gradle, Android resources, or source code.

Configure hosted Edge Function secrets instead:

```powershell
supabase secrets set `
    PHI_API_KEY="your-provider-key" `
    PHI_BASE_URL="your-provider-base-url" `
    PHI_MODEL="Phi-4-mini-instruct" `
    PHI_REQUESTS_PER_HOUR="20"
```

Apply migrations and deploy the AI proxy to the correct linked Supabase project:

```powershell
supabase db push
supabase functions deploy pet-care-chat
```

Do not deploy `pet-care-chat` with `--no-verify-jwt`.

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

# Complete repository verification
.\scripts\verify-final.ps1
```

Use `-SkipConnectedTests` only for local iteration when no emulator/device is available. Connected tests must pass before final acceptance.

## Current Testing Baseline

- 41 JVM unit tests covering ViewModels, repositories, caches, and domain behavior.
- 2 Compose instrumentation tests covering login form interactions.
- New and changed behavior should target at least 70% meaningful coverage.
- Test source sets are not packaged into the release APK and should remain version-controlled.

## Security Requirements

- `local.properties`, signing files, `.env` files, build outputs, and `supabase/.temp/` must remain untracked.
- Android client configuration may be injected from `local.properties`; privileged provider credentials must remain in Supabase secrets.
- The Android app must call the authenticated `pet-care-chat` Edge Function rather than the Phi provider directly.
- Never log tokens, passwords, email addresses, health notes, profile data, provider responses, or other PII.
- Keep Android cleartext traffic disabled.
- Keep session and profile DataStore files excluded from cloud backup and device transfer.
- Maintain RLS and storage ownership policies for all durable Supabase data.
- Security-definer functions require explicit privileges and a controlled `search_path`.

## Current Product Limitations

- Health logs are intentionally stored in memory only and do not survive process death or reinstall.
- Pet and profile data are durable in Supabase.
- Selected-pet state is process-local unless explicitly persisted in a future product change.
- Calendar, dashboard, and vets do not currently need repositories or ViewModels; do not add placeholder layers.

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
