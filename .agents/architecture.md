# Architecture — Standard

This document defines the canonical architecture for FurSight. All new code and any code that is materially changed must follow this standard. The current implementation status, setup notes, and temporary product limitations belong in `AGENTS.md`, not here.

## Core Principles

- **Single activity, single Android application module.** Jetpack Compose owns the UI.
- **Feature-first organization.** Product capabilities live under `feature/<name>/`.
- **Unidirectional data flow.** UI events flow to a ViewModel or callback owner; observable state flows back to Compose.
- **Clean dependency direction.** Presentation and data depend on domain/core abstractions; domain never depends on presentation or data.
- **Repository pattern.** Interfaces live in `domain/repository`; implementations live in `data/repository`.
- **Koin constructor injection.** Dependencies are supplied explicitly; no service locators or default-constructed repositories.
- **Pure domain contracts.** Domain code contains no Android, Compose, Supabase, Ktor, or other platform SDK types.
- **Shared code is intentional.** Code moves to `core/` only when it is genuinely used across features or defines a cross-feature contract.
- **No structural placeholders.** Create only the layers, packages, and Koin modules a feature currently needs.

## Package Structure

```text
com.thesis.fursight/
├── feature/
│   ├── auth/
│   │   ├── data/
│   │   │   ├── local/
│   │   │   ├── remote/
│   │   │   ├── mapper/          # only when mapping logic is substantial
│   │   │   └── repository/
│   │   ├── domain/
│   │   │   ├── model/           # only feature-owned pure models
│   │   │   ├── repository/
│   │   │   └── usecase/         # optional
│   │   ├── presentation/
│   │   │   ├── screen/
│   │   │   ├── components/
│   │   │   ├── state/
│   │   │   └── viewmodel/
│   │   └── di/                  # only when the feature has injectable bindings
│   ├── calendar/
│   ├── chatbot/
│   ├── dashboard/
│   ├── logs/
│   ├── pets/
│   ├── users/
│   └── vets/
├── core/
│   ├── common/                  # shared Android/UI-aware cross-cutting behavior
│   ├── domain/                  # cross-feature pure contracts
│   ├── model/                   # models genuinely shared by multiple features
│   ├── network/                 # shared client configuration
│   ├── ui/
│   │   ├── components/          # cross-feature composables
│   │   ├── logging/             # logging UI shared by dashboard/calendar/log flows
│   │   └── theme/
│   └── util/                    # pure stateless helpers
├── di/
│   └── AppModule.kt             # shared bindings and module aggregation
├── DashboardScaffold.kt         # root UI composition
├── MainActivity.kt              # application entry point
├── MyApp.kt                     # application/Koin startup
└── PetCareContextAdapter.kt      # root adapter connecting feature repositories
```

A feature does not need every possible layer. For example, a presentation-only feature must not add empty `data`, `domain`, or `di` packages merely for symmetry.

### `core/common` versus `core/util`

- `core/common` contains shared cross-cutting behavior that may depend on Android or Compose, such as permission UI.
- `core/util` contains pure stateless helpers with no Android, Compose, network, or shared mutable state.
- When code could fit either location, prefer `core/util` only if it is fully platform-independent.

## Layer Responsibilities

| Layer                     | Responsibility                                                                | May depend on                                              | Must not depend on                                                   |
|---------------------------|-------------------------------------------------------------------------------|------------------------------------------------------------|----------------------------------------------------------------------|
| `presentation/screen`     | Route/content composables, state collection, local UI state, event forwarding | own presentation code, own domain contracts/models, `core` | feature data implementations, another feature                        |
| `presentation/components` | Focused reusable UI within the feature                                        | own presentation code, own/core models                     | data implementations, another feature                                |
| `presentation/state`      | Immutable UI-state models and UI-only enums                                   | own/core models                                            | data, Android SDK                                                    |
| `presentation/viewmodel`  | State orchestration, repository calls, validation, `viewModelScope`           | own domain, `core`                                         | Compose UI, Android framework, data implementations, another feature |
| `domain/model`            | Pure feature-owned business models                                            | Kotlin standard library, `core/model` when shared          | Android, Compose, data, Supabase/Ktor                                |
| `domain/repository`       | Pure interfaces used by presentation/domain                                   | own/core models and pure flows                             | data implementations, Android, Supabase/Ktor                         |
| `domain/usecase`          | Optional reusable business operations                                         | domain repositories/models, `core/domain`                  | data, presentation, Android                                          |
| `data/local`              | DataStore, in-memory caches, device-local persistence                         | own/core models, Android where required                    | presentation                                                         |
| `data/remote`             | Supabase, HTTP, Storage, Credential Manager, SDK adapters                     | own/core models, platform/network SDKs                     | presentation                                                         |
| `data/repository`         | Implements domain interfaces and coordinates local/remote sources             | own domain, own data sources, `core`                       | presentation                                                         |
| `di`                      | Constructs feature dependencies                                               | own data/domain/presentation and Koin                      | business logic                                                       |

## Dependency Rules

The source dependency direction is:

```text
presentation ──→ domain/core
      data ────→ domain/core
composition root/DI ──→ concrete implementations
```

Rules:

1. `domain` never imports `data`, `presentation`, Android, Compose, Supabase, or Ktor.
2. Presentation depends on repository interfaces and pure models, never concrete data classes.
3. A feature must not import another feature's `data`, `domain`, `presentation`, or `di` packages.
4. Cross-feature contracts and shared models belong in `core/domain` or `core/model` only when multiple features genuinely need them.
5. `core` never imports a feature.
6. Root composition files may import multiple features to connect them.
7. When a cross-feature relationship needs concrete repositories, create a root adapter implementing a pure `core/domain` contract, as with `PetCareContextAdapter`.

## Screen and Route Composition

A Compose entry point may act as a route-level composable and obtain a ViewModel through Koin. Route-level responsibilities may include:

- Collecting `StateFlow` values.
- Holding navigation or transient UI state with `remember`/`rememberSaveable`.
- Translating ViewModel operations into callbacks.

Focused content composables should receive plain state and callbacks and remain independent of Koin and repositories.

Split a route and content composable when the screen becomes difficult to test, reuse, or understand. A small route-level screen does not require an artificial wrapper solely for structural consistency.

## State Management

There is no project-wide generic `UiState` requirement.

Use a feature-specific immutable state model when values form one coupled screen concern:

```kotlin
data class PetsUiState(
    val pets: List<Pet> = emptyList(),
    val selectedPetId: String? = null,
    val lastActivePetId: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
```

Separate read-only `StateFlow` values are acceptable when the values are independently consumed or combining them would reduce clarity, such as authentication steps, chatbot messages, or repository-owned streams.

Standards:

- Mutable flows remain private.
- Expose `StateFlow`, `SharedFlow`, or another read-only flow type.
- Use `SharedFlow` or channels only for true one-off events.
- Keep transient UI-only state in Compose with `remember` or `rememberSaveable`.
- Do not expose raw exceptions or backend response bodies to UI state.
- Avoid boolean proliferation when the values represent one state machine; use an enum or feature-specific state model instead.

## Repository Pattern

### Domain interface

```kotlin
interface PetRepository {
    val pets: StateFlow<List<Pet>>
    val selectedPetId: StateFlow<String?>

    suspend fun getPetsForCurrentUser(): Result<List<Pet>>
    suspend fun createPet(pet: Pet): Result<Pet>
    suspend fun updatePet(pet: Pet): Result<Unit>
    suspend fun deletePet(petId: String): Result<Unit>

    fun selectPet(petId: String)
}
```

### Data implementation

```kotlin
class DefaultPetRepository(
    private val remoteDataSource: SupabasePetDataSource,
    private val localCache: PetLocalCache
) : PetRepository {
    override val pets = localCache.pets
    override val selectedPetId = localCache.selectedPetId

    override suspend fun createPet(pet: Pet): Result<Pet> =
        remoteDataSource.createPet(pet)
            .onSuccess(localCache::addPet)
}
```

Naming:

- Interface: `<Feature>Repository`.
- Implementation: `Default<Feature>Repository`.
- SDK/backend adapter: descriptive source name such as `SupabasePetDataSource` or `PhiRemoteDataSource`.
- Do not create a class named only `Repository`.

A repository may use Android/SDK types internally in the data layer, but its domain interface must expose platform-neutral values such as IDs, strings, byte arrays, or pure models.

## Use-Case Guidelines

Use cases are optional. Add one only when it:

- Encapsulates business logic reused by multiple ViewModels.
- Coordinates multiple repositories.
- Represents a meaningful domain operation with validation or policy.

Simple pass-through operations remain `ViewModel → Repository`. Do not create empty `usecase` packages.

## Koin Organization

Only features with injectable dependencies require modules.

```kotlin
val petModule = module {
    single { PetLocalCache() }
    single { SupabasePetDataSource(get(), get(), get()) }
    single<PetRepository> { DefaultPetRepository(get(), get()) }
    viewModel { PetsViewModel(get()) }
}
```

Shared clients and cross-feature adapters belong in `appModule`:

```kotlin
val appModule = module {
    single { SupabaseClient.client }
    single { SupabaseClient.auth }
    single { SupabaseClient.postgrest }
    single { SupabaseClient.storage }
    single<PetCareContextProvider> { PetCareContextAdapter(get(), get()) }
}

val allModules = listOf(
    appModule,
    authModule,
    petModule,
    logModule,
    chatbotModule,
    userModule
)
```

Do not create empty modules for presentation-only features.

## Persistence and Data Ownership

FurSight currently uses:

- **Supabase Auth/PostgREST/Storage** for authenticated remote data and media.
- **DataStore** for session preferences, cached profile information, and theme preferences.
- **Supabase PostgREST** as the source of truth for structured health logs, with an in-memory flow used only as a synchronized UI projection.
- **In-memory state** for transient selected-pet selection where persistence is intentionally not implemented.
- **Supabase Edge Functions** for privileged server-side operations, including Phi provider access.

Do not introduce Room or another local database without an explicit architecture decision and migration plan. Supabase is not the only persistence mechanism; DataStore and intentional in-memory state are part of the architecture.

## AI and Backend Boundary

The Android client must not contain privileged Phi credentials or contact the provider directly.

```text
Android app
    ↓ authenticated Supabase request
pet-care-chat Edge Function
    ↓ server-side provider credential
Phi endpoint
```

The Android client may contain public client configuration required to connect to Supabase and Google services. Privileged provider credentials must remain in Supabase secrets.

## Secrets and Security

- `local.properties` is gitignored and may contain Android client configuration:
  - `SUPABASE_URL`
  - `SUPABASE_ANON_KEY`
  - `GOOGLE_WEB_CLIENT_ID`
  - `GOOGLE_MAPS_API_KEY`
- Privileged AI configuration belongs in Supabase secrets:
  - `PHI_API_KEY`
  - `PHI_BASE_URL`
  - `PHI_MODEL`
  - `PHI_REQUESTS_PER_HOUR`
- Breed provider configuration belongs in Supabase secrets:
  - `THE_DOG_API_KEY`
  - `THE_CAT_API_KEY`
- Never log tokens, passwords, emails, health notes, provider responses, or personally identifiable information.
- All durable Supabase tables and storage buckets must use reviewed RLS/storage policies.
- Security-definer database functions must have explicit privileges and a controlled `search_path`.
- Session and profile DataStore files must remain excluded from Android cloud backup and device transfer.

## Testing Expectations

- ViewModels and repositories require JVM unit tests for new or changed behavior.
- Coroutine code uses `kotlinx-coroutines-test` and a controlled main dispatcher.
- Compose UI behavior uses instrumentation tests when interaction or semantics matter.
- New feature behavior should target at least 70% meaningful coverage; coverage quality matters more than line-count gaming.
- Release validation includes unit tests, lint, minified release assembly, and connected instrumentation tests.

## Prohibited Patterns

- Cross-feature imports from one feature into another.
- `core` importing feature code.
- Presentation importing concrete data implementations.
- Android, Compose, Supabase, or Ktor types in domain contracts.
- Default dependency values in ViewModel or repository constructors.
- Service locators or manually constructed repositories inside UI code.
- Generic classes named only `Repository` or `Manager` when a precise role exists.
- Empty feature layers, use-case directories, or Koin modules created for symmetry.
- Raw backend errors, exception messages, or response bodies shown to users.
- Privileged secrets in source code, `BuildConfig`, resources, manifests, or the APK.
- Business rules embedded in composable rendering code.
- A mandatory generic `UiState` wrapper for every screen.
- Room or another local database introduced without an approved architecture decision.
