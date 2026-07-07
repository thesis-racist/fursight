# Architecture — Standard

This document defines the **standard architecture** for all development in FurSight. Legacy modules may deviate, but new features, bug fixes, and intentional refactors must align with this blueprint.

## Pattern
- **Single-Activity** with Jetpack Compose.
- **Unidirectional Data Flow (MVI-inspired):**
  - UI emits events (intents) → ViewModel processes them → ViewModel updates state → UI recomposes.
- **Repository Pattern:** A single source of truth for each domain (Pet, Log, User).
- **Dependency Injection:** **Koin** — use `koinViewModel()` and `single { }` modules.

## Layers

### 1. UI Layer (`ui/`)
- **Responsibility:** Render state, collect user inputs.
- **Rules:**
  - Stateless Composables where possible. State is hoisted to the ViewModel.
  - No business logic. No direct repository calls.
  - Resolve ViewModels via `val viewModel: MyViewModel = koinViewModel()`.

### 2. ViewModel Layer (`viewmodel/`)
- **Responsibility:** Transform UI events into state updates, orchestrate use cases/repositories.
- **Rules:**
  - Expose a single sealed `UiState<T>` per screen (see `conventions.md`).
  - Use `viewModelScope` for coroutines.
  - Do not import Compose UI classes (keep platform-agnostic).
  - Dependencies are injected via Koin constructor injection.

### 3. Repository Layer (`data/`)
- **Responsibility:** Abstract data sources. The Single Source of Truth for domain data.
- **Structure:**
  - `PetRepository` — pet CRUD (Supabase + local cache).
  - `LogRepository` — log entries (Supabase + local cache if needed).
  - `AuthRepository` — authentication (Supabase Auth).
  - `UserRepository` — user profiles (Supabase + DataStore cache).
- **Caching Strategy:** Remote-first with local fallback. Repository exposes `Flow`/`StateFlow` that represents the merged cache.
- **Rules:**
  - No ViewModel or UI imports.
  - Use `kotlinx.serialization` for network models.
  - All network calls are `suspend`.

### 4. AI Layer (`ai/`)
- **Responsibility:** Interact with Phi-4-mini-instruct.
- **Rules:**
  - Single `PhiRepository` (remove Gemini placeholder when touched).
  - Build prompts from repository data.
  - Plain OkHttp client.

## Data Flow (Example: Add Pet)

```kotlin
// 1. UI emits event
PetDetailScreen(
    onSaveClick = { petData -> viewModel.savePet(petData) }
)

// 2. ViewModel processes
fun savePet(pet: Pet) = viewModelScope.launch {
    _uiState.value = UiState.Loading
    _uiState.value = try {
        val result = petRepository.insertPet(pet) // Supabase
        // Repository internally updates its cache/flow
        UiState.Success(result)
    } catch (e: Exception) {
        UiState.Error(e.message ?: "Save failed")
    }
}

// 3. State flows down
val uiState by viewModel.uiState.collectAsState()
when (uiState) {
    is UiState.Loading -> ProgressIndicator()
    is UiState.Success -> ShowPetList(uiState.data)
    is UiState.Error -> ShowError(uiState.message)
}
## Dependency Injection (Koin)
Install Koin (build.gradle.kts):

```kotlin
implementation("io.insert-koin:koin-android:3.5.3")
implementation("io.insert-koin:koin-androidx-compose:3.5.3")
```
Define Modules (di/AppModule.kt):

```kotlin
val appModule = module {
    single { SupabaseClient.getInstance() }
    single { AuthRepository(get()) }
    single { PetRepository(get(), get()) } // Supabase + Storage
    single { PhiRepository(get(), get()) }
    viewModel { AppViewModel(get(), get(), get()) }
}
```
Start Koin in Application class:

```kotlin
startKoin { androidContext(this@MyApp); modules(appModule) }
```
In Composable:

```kotlin
val viewModel: AppViewModel = koinViewModel()
```
## Prohibited Patterns (Avoid in All Code)
- ❌ Default-arg constructors for ViewModels (e.g., `class MyVM(val repo: Repo = Repo())`). This breaks testability and DI.
- ❌ Multiple StateFlow booleans for loading/error per screen. Use sealed UiState<T> instead.
- ❌ Direct Supabase/OkHttp calls inside Composables. Always go through ViewModel → Repository.
- ❌ Business logic in the ui/ package. Keep UI purely presentational.
- ❌ Hardcoded secrets (e.g., Maps API key in AndroidManifest.xml). Use local.properties + BuildConfig.