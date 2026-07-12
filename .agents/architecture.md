# Architecture — Standard

This document defines the **standard architecture** for FurSight: feature-first, clean-architecture layering, Koin DI. It describes what all code — new or touched — should look like. It does not track current implementation status or migration progress; that lives in `AGENTS.md`.

## Core Principles

- **Single-Activity** with Compose, single-module app.
- **Feature-first** — top-level packages are features (`auth/`, `pet/`, `log/`, `ai/`, `user/`, `vets/`); each feature contains its own `data/domain/presentation/di`.
- **Unidirectional Data Flow (MVVM)** — UI events → ViewModel → `StateFlow<UiState<T>>` → recomposition.
- **Repository Pattern** — interface in `domain/repository`, implementation in `data/repository`.
- **Dependency Injection** — Koin, constructor injection, one module per feature.
- **Pure Domain Layer** — no Android framework imports in `domain/`.

## Package Structure

```
com.thesis.fursight/
├── feature/
│   ├── auth/
│   │   ├── data/
│   │   │   ├── local/          # DataStore (session), device-local auth state
│   │   │   ├── remote/         # Supabase Auth calls
│   │   │   ├── mapper/         # remote/local model → domain model
│   │   │   └── repository/     # AuthRepository implementation
│   │   ├── domain/
│   │   │   ├── model/          # pure Kotlin: AuthProvider, etc.
│   │   │   ├── repository/     # AuthRepository interface
│   │   │   └── usecase/        # optional — see Use Case Guidelines
│   │   ├── presentation/
│   │   │   ├── screen/         # LoginScreen, etc.
│   │   │   ├── viewmodel/
│   │   │   └── components/     # composables used only within auth
│   │   └── di/                 # this feature's Koin module
│   ├── pets/                   # same shape — Pet, Species, pet CRUD
│   ├── logs/                   # same shape — LogEntry, LogType, health logging
│   ├── chatbot/                # same shape — PhiRepository, ChatMessage
│   ├── users/                  # same shape — UserProfile (no screen yet — build when needed)
│   └── vets/                   # same shape — VetMapScreen exists; data/domain built when
│                                # the feature needs more than a direct Maps SDK call
├── core/
│   ├── network/                 # Supabase client setup, shared network config
│   ├── ui/                      # cross-feature composables + theme (Theme.kt, ThemeViewModel, etc.)
│   ├── common/                  # cross-cutting concerns used by 2+ features (e.g. permission
│   │                             # request flow) — not a dumping ground, only real cross-feature code
│   ├── model/                   # only for a model genuinely shared across 2+ features — don't
│   │                             # scaffold this empty
│   └── util/                    # pure stateless helpers (formatting, validation) — no Android
│                                 # framework dependency beyond basics, no shared state
├── di/
│   └── AppModule.kt             # aggregates each feature's di/ module
├── MainActivity.kt
└── MyApp.kt
```

`core/common` vs. `core/util`, settled: `common` is cross-cutting logic tied to Android/UI (e.g. the permission flow used by both `pet` and `vets`); `util` is pure functions with no framework dependency. If something could live in either, it's `util`.

## Layer Responsibilities (within each feature)

| Layer | Responsibility | Depends on | Must not depend on |
|---|---|---|---|
| `presentation/screen` | Composables. Stateless, render state, forward events. | `presentation/viewmodel`, `presentation/components`, `core/ui` | `data`, `domain` directly |
| `presentation/viewmodel` | Owns `StateFlow<UiState<T>>`, orchestrates `domain`/`data` calls, `viewModelScope`. | `domain` (or `data` directly if no use case) | Compose imports |
| `domain/usecase` | Optional — see Use Case Guidelines. | `domain/repository`, `domain/model` | `data`, `presentation`, Android framework |
| `domain/repository` | Interface only. | `domain/model` | `data`, `presentation` |
| `data/repository` | Implements `domain/repository`, combines `local`+`remote`. | `data/local`, `data/remote`, `data/mapper` | `domain/usecase`, `presentation` |
| `data/mapper` | Converts remote/local models → `domain/model`. | `domain/model` | — |

## Use Case Guidelines

Optional. Add a `usecase` only when logic is genuinely reused across ViewModels or combines multiple repositories with real complexity. Simple pass-through calls stay direct — `viewmodel → repository`, no use case in between.

## Dependency Rules

- `presentation → domain → data`, or `presentation → data` directly when there's no use case.
- No feature imports another feature's `data`/`domain`/`presentation` directly. Cross-feature needs go through `core/`.
- `core/*` may be depended on by any feature. Nothing in `core/` depends on a feature.
- `domain/` never imports Android framework classes, `data/`, or `presentation/`.

## Repository Pattern Standards

**Interface (`domain/repository`):**
```kotlin
// feature/auth/domain/repository/AuthRepository.kt
interface AuthRepository {
    suspend fun signIn(email: String, password: String): Result<Unit>
    fun getCurrentUserId(): String?
}
```

**Implementation (`data/repository`):**
```kotlin
// feature/auth/data/repository/DefaultAuthRepository.kt
class DefaultAuthRepository(
    private val remote: SupabaseAuthDataSource,
    private val local: SessionStore
) : AuthRepository {
    override suspend fun signIn(email: String, password: String): Result<Unit> =
        runCatching { remote.signInWithEmail(email, password) }
}
```

**Naming:** interface `<Feature>Repository`, implementation `Default<Feature>Repository`.

## State Management

One sealed `UiState<T>` per screen/concern, defined once in `core/ui`:

```kotlin
sealed class UiState<out T> {
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String, val throwable: Throwable? = null) : UiState<Nothing>()
}
```

## Koin DI Organization

One module per feature, aggregated at the root:

```kotlin
// feature/auth/di/AuthModule.kt
val authModule = module {
    single { SupabaseAuthDataSource() }
    single<AuthRepository> { DefaultAuthRepository(get(), get()) }
    viewModel { AuthViewModel(get()) }
}

// di/AppModule.kt
val appModule = module {} // shared/core bindings only
val allModules = listOf(appModule, authModule, petModule, logModule, aiModule, userModule, vetsModule)
```

## Data Flow Example

```kotlin
// feature/pet/presentation/screen/AddPetScreen.kt
AddPetScreen(onSaveClick = { pet, imageUri -> viewModel.addPet(pet, imageUri) })

// feature/pet/presentation/viewmodel/PetViewModel.kt
fun addPet(pet: Pet, imageUri: Uri?) = viewModelScope.launch {
    _uiState.value = UiState.Loading
    _uiState.value = try {
        UiState.Success(petRepository.createPet(pet))
    } catch (e: Exception) {
        UiState.Error(e.message ?: "Failed to add pet", e)
    }
}

// feature/pet/data/repository/DefaultPetRepository.kt
override suspend fun createPet(pet: Pet): Pet {
    val remotePet = remote.createPet(mapper.toRemote(pet))
    local.addPet(mapper.toDomain(remotePet))
    return mapper.toDomain(remotePet)
}
```

## Prohibited Patterns

- ❌ Room, or any local database — Supabase is the only persistence backend.
- ❌ Cross-feature imports — a feature depending on another feature's internals directly.
- ❌ Default-arg constructors for ViewModels or Repositories — Koin provides everything.
- ❌ Multiple `StateFlow` booleans for loading/error — use sealed `UiState`.
- ❌ Business logic in `presentation/screen` — Composables stay stateless.
- ❌ Hardcoded secrets — `local.properties` only.
- ❌ `domain/` depending on Android framework, `data/`, or `presentation/`.
- ❌ Empty `usecase/`, `core/model`, or `core/util` folders scaffolded "for consistency" — only create them when something real goes in them.