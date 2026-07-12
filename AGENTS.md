# FurSight

Native Android pet-care management thesis project (`com.thesis.fursight`). Users manage pets (dogs/cats), track health logs, get AI-powered advice (Phi-4), and find nearby vets.

**Project Context:** The codebase follows a feature-first architecture (see `architecture.md`). The `architecture.md` and `conventions.md` files define the **standards** to follow for all work — new features, bug fixes, and code cleanup. This file, not those, is where current reality (as opposed to the target standard) is tracked — see "Current State & Migration Notes" below before assuming any file matches the standard.

## Tech Stack (Target)
- Language: Kotlin 2.0.21
- UI: Jetpack Compose (BOM 2024.12.01), Material 3
- Build: Gradle (Kotlin DSL), AGP 8.7.3
- Platforms: minSdk 24, targetSdk 35
- Backend: **Supabase** (Auth, PostgREST, Storage) with Ktor HTTP client
- AI: **Phi-4-mini-instruct** (OkHttp client) — Gemini is a placeholder and will be removed in the future.
- Maps: Google Maps Compose + Play Services Location
- DI: **Koin** (standard for new code)
- Persistence: DataStore (preferences) + Supabase (remote)
- Image Loading: Coil
- Coroutines: 1.9.0

## Setup (Fresh Clone)
1. Create `local.properties` in the project root:
```properties
SUPABASE_URL=https://your-project.supabase.co
SUPABASE_ANON_KEY=your-anon-key
PHI_API_KEY=your-phi-key
PHI_BASE_URL=your-phi-endpoint
PHI_MODEL=phi-4-mini-instruct
GOOGLE_WEB_CLIENT_ID=your-web-client-id.apps.googleusercontent.com
# Google Maps Key - currently hardcoded; move here during development
# GOOGLE_MAPS_API_KEY=your-maps-key
```
Ensure the Google Maps API key is never hardcoded in the manifest for production; use manifest placeholders or BuildConfig referencing local.properties.

## Commands
```bash
# Build and install
.\gradlew installDebug

# Launch app
adb shell am start -n com.thesis.fursight/.MainActivity

# Run emulator
emulator -avd Pixel_8

# Run unit tests
.\gradlew test

# Run instrumentation tests
.\gradlew connectedAndroidTest

# Run lint
.\gradlew lint
```
## Code Style & Architecture
- Follow Kotlin coding conventions in `conventions.md`.
- Target architecture is defined in `architecture.md` — feature-first (`feature/<name>/{data,domain,presentation,di}`), not yet fully realized. See below for what's actually live today.
- New code should follow `architecture.md` from the start. Don't rewrite an untouched file just because it doesn't match yet — see Migration Policy.

## Security
- Secrets live in `local.properties` (gitignored). Never commit real keys.
- Move Google Maps API key from `AndroidManifest.xml` to `local.properties` (use `BuildConfig` or manifest placeholders).
- Never log sensitive data (tokens, passwords, PII).
- Use Supabase Row Level Security (RLS) policies for data access control.
- Validate all user inputs before processing or storage.

## Testing
- Unit tests for ViewModels and Repositories using `kotlinx-coroutines-test` and `MockK`.
- Instrumentation tests for Compose UI using Compose Test APIs.
- Test coverage target: 70% for new features.
- Place unit tests in `src/test/`, instrumentation tests in `src/androidTest/`.

## Permissions (Agent Scope)
- Allowed without asking: Edit Kotlin/XML/Gradle files, add resources, run gradlew commands.
- Ask first: Add new dependencies, change package name, delete existing files, modify `.gitignore`.