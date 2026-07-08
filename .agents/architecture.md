# Architecture — Standard

This document defines the **standard architecture** for FurSight. The project follows a **hybrid layer-based with feature grouping** approach combining clean architecture principles with practical single-module organization.

## Core Principles
- **Single-Activity** with Jetpack Compose navigation
- **Hybrid structure** — Top-level packages are layers (`data/`, `domain/`, `presentation/`); each layer is organized by feature (`auth/`, `pet/`, `log/`, `ai/`)
- **Unidirectional Data Flow** — UI events → ViewModel → State updates → UI recomposition
- **Repository Pattern** — Single source of truth per domain; interface in domain, implementation in data
- **Dependency Injection** — Koin for constructor injection
- **Pure Domain Layer** — No Android framework dependencies

## Package Structure

Single-module app with hybrid layer-based + feature grouping:

```
com.learning.multipet/
├── data/                          # Data layer implementations
│   ├── auth/                      # Auth feature data
│   │   ├── datasource/            # Supabase, DataStore, etc.
│   │   └── repository/            # Repository implementations
│   ├── pet/                       # Pet feature data
│   │   ├── datasource/
│   │   └── repository/
│   ├── log/                       # Log feature data
│   │   ├── datasource/
│   │   └── repository/
│   ├── user/                      # User profile data
│   │   ├── datasource/
│   │   └── repository/
│   └── ai/                        # AI feature data
│       └── repository/
├── domain/                        # Domain layer (pure Kotlin)
│   ├── auth/                      # Auth feature domain
│   │   ├── models/                # Domain models
│   │   ├── repository/            # Repository interfaces
│   │   └── usecases/              # Optional use cases
│   ├── pet/                       # Pet feature domain
│   │   ├── models/
│   │   ├── repository/
│   │   └── usecases/
│   ├── log/                       # Log feature domain
│   │   ├── models/
│   │   ├── repository/
│   │   └── usecases/
│   ├── user/                      # User profile domain
│   │   ├── models/
│   │   └── repository/
│   └── ai/                        # AI feature domain
│       ├── models/
│       └── repository/
├── presentation/                  # Presentation layer
│   ├── auth/                      # Auth feature presentation
│   │   ├── viewmodel/             # AuthViewModel
│   │   └── state/                 # AuthUiState, AuthStep
│   ├── pet/                       # Pet feature presentation
│   │   ├── viewmodel/
│   │   └── state/
│   ├── log/                       # Log feature presentation
│   │   ├── viewmodel/
│   │   └── state/
│   ├── home/                      # Home/dashboard presentation
│   │   ├── viewmodel/
│   │   └── state/
│   └── settings/                  # Settings presentation
│       └── viewmodel/
├── ui/                            # Shared UI components
│   ├── common/                    # Reusable composables
│   ├── screens/                   # Legacy screens (migrate to presentation)
│   └── Theme.kt                   # App theming
├── di/                            # Dependency injection
│   └── AppModule.kt               # Koin modules
├── core/                          # Core utilities
│   └── ui/                        # UiState, common UI utilities
├── MainActivity.kt                # Single activity entry point
└── MyApp.kt                       # Application class
```

## Layer Responsibilities

### Data Layer (`data/`)
Provide data to domain layer, abstracting Supabase/DataStore/cache.

**Per feature:** `datasource/` (raw access), `repository/` (implementations)

**Rules:**
- Repository implementations live here (`DefaultAuthRepository`)
- Android-specific code allowed (Context, Uri)
- Expose domain models, not data source models
- All network operations are `suspend`

### Domain Layer (`domain/`)
Business logic and use cases. Pure Kotlin, no Android dependencies.

**Per feature:** `models/` (domain models), `repository/` (interfaces), `usecases/` (optional)

**Rules:**
- Repository interfaces defined here (`AuthRepository`)
- Platform-agnostic models (no Context, Uri)
- Use cases optional for complex logic only

### Presentation Layer (`presentation/`)
UI logic and state management per feature.

**Per feature:** `viewmodel/` (ViewModels), `state/` (UiState)

**Rules:**
- Expose `StateFlow<UiState<T>>` for UI state
- No direct repository calls
- No Compose imports in ViewModels
- Resolve via `koinViewModel()`

### UI Layer (`ui/`)
Shared components and screens.

**Structure:** `common/` (reusable composables), `screens/` (legacy, migrate), `Theme.kt`

**Rules:**
- Stateless composables
- No business logic
- Collect state from ViewModels

## Use Cases (Optional)

Use cases for complex business logic involving multiple repositories or cross-feature coordination. Skip for simple CRUD operations.

**Example:**
```kotlin
class CompleteSignUpUseCase(
    private val authRepository: AuthRepository,
    private val userProfileRepository: UserProfileRepository
) {
    suspend operator fun invoke(
        email: String,
        password: String,
        profile: UserProfile
    ): Result<Unit> {
        return authRepository.signUp(email, password)
            .flatMap { userProfileRepository.createProfile(profile) }
    }
}
```

## Dependency Rules

**Allowed:** Presentation → Domain, Presentation → UI, Data → Domain, Data → Data
**Prohibited:** Domain → Data, Domain → Presentation, Data → Presentation, Presentation → Data

## Repository Pattern

**Interface (domain):**
```kotlin
// domain/auth/repository/AuthRepository.kt
interface AuthRepository {
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signUp(email: String, password: String): Result<Unit>
    fun getCurrentUserId(): String?
}
```

**Implementation (data):**
```kotlin
// data/auth/repository/DefaultAuthRepository.kt
class DefaultAuthRepository(
    private val authDataSource: SupabaseAuthDataSource,
    private val sessionStore: SessionStore
) : AuthRepository {
    override suspend fun signIn(email: String, password: String): Result<Unit> {
        return runCatching { authDataSource.signInWithEmail(email, password) }
    }
}
```

**Naming:** Interface: `<Feature>Repository`, Implementation: `Default<Feature>Repository`

## State Management

Use `UiState<T>` pattern (defined in `conventions.md`):

```kotlin
// ViewModel
private val _uiState = MutableStateFlow<UiState<List<Pet>>>(UiState.Loading)
val uiState: StateFlow<UiState<List<Pet>>> = _uiState.asStateFlow()

fun loadPets() = viewModelScope.launch {
    _uiState.value = try {
        UiState.Success(petRepository.getPets())
    } catch (e: Exception) {
        UiState.Error("Failed to load pets", e)
    }
}
```

Feature-specific state in `presentation/<feature>/state/`:
```kotlin
sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()
    data class Success(val message: String = "") : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}
```

## Koin DI

Organize by feature in `di/AppModule.kt`:

```kotlin
val appModule = module {
    // Data sources
    single { SupabaseClient.client }
    single { SessionStore(androidContext()) }

    // Auth feature
    single { SupabaseAuthDataSource(get()) }
    single<AuthRepository> { DefaultAuthRepository(get(), get()) }
    viewModel { AuthViewModel(get(), get(), get()) }

    // Pet feature
    single { PetLocalCache() }
    single<PetRepository> { DefaultPetRepository(get(), get()) }
    viewModel { HomeViewModel(get(), get(), get()) }
}
```

## Data Flow Example

```kotlin
// 1. UI emits event
AddPetScreen(onSaveClick = { petData, imageUri -> viewModel.addPet(petData, imageUri) })

// 2. ViewModel processes
fun addPet(pet: Pet, imageUri: Uri? = null) {
    viewModelScope.launch {
        _uiState.value = HomeUiState.Loading
        val result = petRepository.createPet(pet)
        result.onSuccess { _uiState.value = HomeUiState.Success(it) }
              .onFailure { _uiState.value = HomeUiState.Error(it.message ?: "Failed") }
    }
}

// 3. Repository abstracts data sources
override suspend fun createPet(pet: Pet): Result<Pet> {
    return remoteDataSource.createPet(pet.toLegacyPet())
        .map { it.toDomainPet().also { localCache.addPet(it) } }
}

// 4. State flows to UI
when (val state = viewModel.uiState.collectAsState().value) {
    is HomeUiState.Loading -> CircularProgressIndicator()
    is HomeUiState.Success -> ShowSuccessMessage(state.data)
    is HomeUiState.Error -> ShowError(state.message)
}
```

## Migration Strategy

**Current state:** Mixed architecture with legacy files (`data/`, `ui/screens/`) and new clean architecture (`domain/`, `presentation/`).

**Approach:**
- New features: Follow hybrid structure immediately
- Existing features: Migrate when touched (interfaces → domain, implementations → data, ViewModels → presentation)
- Keep legacy working during migration

**Priority:** Auth → Pet → Log → AI → User profile

## Prohibited Patterns

- ❌ Default-arg constructors for ViewModels
- ❌ Multiple StateFlow booleans for loading/error - use sealed UiState
- ❌ Direct Supabase/OkHttp calls in UI/ViewModels
- ❌ Business logic in UI layer
- ❌ Hardcoded secrets - use local.properties
- ❌ Domain → Data/Presentation dependencies
- ❌ Repository implementations in domain layer
- ❌ Object singletons - use Koin `single { }`