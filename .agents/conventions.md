# Conventions — Standard

These are the **universal coding standards** for FurSight. Follow Kotlin official conventions and Android best practices. Architecture standards are defined in `architecture.md`.

## Naming Conventions

| Type | Convention | Example |
|------|------------|---------|
| Class / Interface | PascalCase | `PetRepository`, `AuthViewModel` |
| Function / Property | camelCase | `savePet()`, `isLoading` |
| Constants | SCREAMING_SNAKE_CASE | `MAX_RETRY_COUNT` |
| Packages | lowercase, no underscores | `com.thesis.fursight.feature.pet.data` |
| Composable Function | PascalCase | `@Composable fun PetListScreen()` |
| ViewModel Class | `<Feature>ViewModel` | `AuthViewModel`, `HomeViewModel` |
| Repository Interface | `<Feature>Repository` | `PetRepository`, `AuthRepository` |
| Repository Implementation | `Default<Feature>Repository` | `DefaultPetRepository` |
| Use Case | `<Action>UseCase` | `SignInUseCase`, `CompleteSignUpUseCase` |

## Kotlin Code Style

### File Organization
- One class/interface per file (name matches class)
- Multiple closely related declarations allowed in same file
- Class layout: properties → secondary constructors → methods → companion object
- Keep related methods together, not alphabetically

### Naming Rules
- Packages: lowercase, no underscores (`com.thesis.fursight.feature.pet.data`)
- Classes: PascalCase, descriptive nouns (`PetRepository`, `UserProfile`)
- Functions: camelCase, descriptive verbs (`savePet`, `loadUserData`)
- Constants: SCREAMING_SNAKE_CASE (`MAX_RETRY_COUNT`, `DEFAULT_TIMEOUT`)
- Private backing properties: underscore prefix (`_elementList`)

### Imports
- Order: `android.*` → `androidx.*` → `com.*` → `org.*` → `kotlin.*` → `java.*`
- Avoid wildcard imports (`.*`)
- Remove unused imports

### Formatting
- 4-space indentation (no tabs)
- Opening brace at end of line, closing brace on new line
- Line length: ~120 characters max
- One statement per line

## Jetpack Compose Conventions

### Composable Functions
- PascalCase naming (`PetListScreen`, `UserProfileCard`)
- Add `@Composable` annotation
- Keep functions small and focused
- State hoisting: lift state to caller when possible

### Modifier Order
Place common modifiers first:
```kotlin
Modifier
    .fillMaxSize()
    .padding(16.dp)
    .background(Color.White)
    .clickable { onClick() }
```

### State Management
- Use `remember` for local state
- Use `rememberSaveable` for state that survives recomposition
- Collect `StateFlow` with `collectAsState()`
- Avoid unnecessary lambda allocations

### Performance
- Use `key()` parameters in list composables
- Prefer stable types for parameters
- Avoid expensive calculations in composable bodies
- Use `derivedStateOf` for computed state

## Android Conventions

### Resource Naming
- Layouts: `snake_case` (`activity_main.xml`, `item_pet.xml`)
- Strings: `snake_case` with prefixes (`pet_name_hint`, `error_message`)
- Drawables: `snake_case` (`ic_pet_icon`, `bg_card_background`)

### ViewModel Best Practices
- Expose `StateFlow` for UI state
- Use `SharedFlow` for one-off events
- Coroutines in `viewModelScope`
- No Android framework imports in ViewModels (except Lifecycle)

### Coroutines
- Use structured concurrency
- Prefer `viewModelScope` in ViewModels
- Use appropriate dispatchers (IO for network/database, Main for UI)
- Handle exceptions properly

## Error Handling

Use `UiState<T>` pattern for async operations (defined in `core/ui/UiState.kt`):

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

// Composable
when (val state = viewModel.uiState.collectAsState().value) {
    is UiState.Loading -> CircularProgressIndicator()
    is UiState.Success -> PetList(state.data)
    is UiState.Error -> Text("Error: ${state.message}")
}
```

## Dependency Injection (Koin)

- Constructor injection only
- No default argument values for dependencies
- Use Koin `single { }` instead of object singletons

```kotlin
// ✅ Correct
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val sessionStore: SessionStore
) : ViewModel()

// ❌ Incorrect
class AuthViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel()
```

## Testing Conventions

### Unit Tests
- Place in `src/test/`
- Use `kotlinx-coroutines-test` for coroutines
- Use MockK for mocking
- Test naming: `` `should do something when condition` ``

### Instrumentation Tests
- Place in `src/androidTest/`
- Use Compose Test APIs for UI tests
- Test naming with underscores: `test_login_with_valid_credentials`

## Code Quality Checklist

Before submitting changes:
- [ ] Follows naming conventions
- [ ] No wildcard imports
- [ ] Proper error handling with `UiState<T>`
- [ ] No hardcoded secrets
- [ ] Composables are stateless where possible
- [ ] ViewModels use constructor injection
- [ ] Coroutines use appropriate scopes
- [ ] Code is properly formatted
- [ ] Comments added only when necessary