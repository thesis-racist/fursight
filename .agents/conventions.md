# Conventions — Standard

These are the **universal coding standards** for FurSight. Legacy code may not comply, but new files and any file you modify should be brought into alignment.

## Naming

| Type | Convention | Example |
|------|------------|---------|
| Class / Interface | PascalCase | `PetRepository`, `AppViewModel` |
| Function / Property | camelCase | `savePet()`, `isLoading` |
| Constants | SCREAMING_SNAKE_CASE | `MAX_RETRY_COUNT` |
| Packages | lowercase, no underscores | `com.learning.multipet.data` |
| Composable Function | PascalCase | `@Composable fun PetListScreen()` |
| ViewModel Class | `<Feature>ViewModel` | `AppViewModel`, `AuthViewModel` |
| Repository Interface | `<Domain>Repository` | `PetRepository` |
| Repository Implementation | `<Domain>RepositoryImpl` or `Default<Domain>Repository` | `DefaultPetRepository` |
| DataStore Wrapper | `<Domain>LocalStore` | `UserProfileLocalStore` |

## Kotlin & Compose

- **Imports:** Order: `android.*` → `androidx.*` → `com.*` → `org.*` → `kotlin.*` → `java.*`. Avoid wildcard imports (e.g., `.*`).
- **Modifier Order:** Place common modifiers first: `Modifier.fillMaxSize().padding(16.dp).background(...)`.
- **State Hoisting:** Composables must be stateless. All mutable state lives in the ViewModel and flows down via parameters.
- **Recomposition:** Avoid unnecessary lambda allocations inside Composables. Use `remember` for expensive objects.

## Error Handling (Mandatory)

All asynchronous operations (network, DB) must use a sealed `UiState<T>` to represent loading, success, and error states uniformly.

**Define it once** (`ui/UiState.kt`):
```kotlin
sealed class UiState<out T> {
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String, val throwable: Throwable? = null) : UiState<Nothing>()
}
```
Usage in ViewModel:

```kotlin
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
Usage in Composable:

```kotlin
when (val state = viewModel.uiState.collectAsState().value) {
    is UiState.Loading -> CircularProgressIndicator()
    is UiState.Success -> PetList(state.data)
    is UiState.Error -> Text("Error: ${state.message}")
}
```
## Dependency Injection (Koin)
- Use Koin constructor injection for all ViewModels and Repositories.
- Do not use object singletons for dependencies (use Koin single { }).
- Do not use default argument values for injected dependencies.

```kotlin
// ✅ Correct
class AppViewModel(
    private val petRepo: PetRepository,
    private val authRepo: AuthRepository,
    private val phiRepo: PhiRepository
) : ViewModel()

// ❌ Incorrect (Legacy pattern to avoid)
class AppViewModel(
    private val repo: Repository = Repository()
) : ViewModel()
```
## Repository Pattern
- Define an interface for each repository.
- Implement with Impl or Default suffix.
- Repository exposes Flow<T> or StateFlow<T> for reactive state.
- Repository decides whether to fetch from network (Supabase) or local (cache/DataStore).

```kotlin
// ✅ Correct
interface PetRepository {
    suspend fun getPets(): List<Pet>
    suspend fun insertPet(pet: Pet): Pet
    fun observePets(): Flow<List<Pet>> // if using reactive cache
}

class DefaultPetRepository(
    private val supabaseClient: SupabaseClient,
    private val localCache: MutableStateFlow<List<Pet>> // or DataStore
) : PetRepository { ... }
```
## Testing (Target)
- Unit Tests: Use `kotlinx-coroutines-test` and `MockK` for ViewModels and Repositories. Place in `src/test/`.
- Instrumentation Tests: Use Compose Test APIs. Place in `src/androidTest/`.
- Rule: Every new Repository must have unit tests. Every new ViewModel must have unit tests for its state flow.

## Development Checklist (Definition of Done)
Before submitting a change (new feature, bug fix, or refactor), ensure:
- [ ] No default-arg constructors for ViewModels.
- [ ] Uses `UiState<T>` sealed class for loading/error in async operations.
- [ ] No direct Supabase/network client calls in UI or ViewModel (goes through Repository).
- [ ] Compose functions are stateless.
- [ ] Secrets are not hardcoded (Maps key moved to `local.properties`).
- [ ] Follows naming conventions defined above.
- [ ] New repositories/ViewModels include basic unit tests.