# Conventions — Standard

These are the universal coding standards for FurSight. Follow Kotlin official conventions, Android best practices, and `.agents/architecture.md`.

## Naming Conventions

| Type                      | Convention                     | Example                                        |
|---------------------------|--------------------------------|------------------------------------------------|
| Class / Interface         | PascalCase                     | `PetRepository`, `AuthViewModel`               |
| Function / Property       | camelCase                      | `savePet`, `isLoading`                         |
| Constants                 | SCREAMING_SNAKE_CASE           | `MAX_RETRY_COUNT`                              |
| Packages                  | lowercase, no underscores      | `com.thesis.fursight.feature.pets.data`        |
| Composable Function       | PascalCase                     | `PetListCard`, `LoginScreen`                   |
| ViewModel Class           | `<Concern>ViewModel`           | `PetsViewModel`, `ProfileViewModel`            |
| Repository Interface      | `<Feature>Repository`          | `PetRepository`, `AuthRepository`              |
| Repository Implementation | `Default<Feature>Repository`   | `DefaultPetRepository`                         |
| Remote/SDK Adapter        | `<Backend><Concern>DataSource` | `SupabasePetDataSource`, `PhiRemoteDataSource` |
| Use Case                  | `<Action>UseCase`              | `CompleteSignUpUseCase`                        |
| UI State                  | `<Concern>UiState`             | `PetsUiState`, `ProfileUiState`                |

Use plural feature package names where the existing feature is plural: `pets`, `logs`, and `users`.

## Kotlin Code Style

### File Organization

- Prefer one primary class or interface per file, with the filename matching it.
- Closely related small declarations may share a file when separating them would reduce clarity.
- Organize a class as: public state/API, private state, initialization, public operations, private helpers, companion object.
- Keep related methods together rather than sorting mechanically.
- Avoid oversized files; extract focused components or helpers when a file becomes difficult to scan or test.

### Naming Rules

- Classes and interfaces use descriptive nouns.
- Functions use descriptive verbs or verb phrases.
- Boolean names begin with `is`, `has`, `can`, `should`, or another clear predicate.
- Private mutable backing flows may use an underscore prefix, such as `_isLoading`.
- Avoid vague names such as `Repository`, `Manager`, `Helper`, `Utils`, `data`, or `value` when a precise name is available.

### Imports

- Never use wildcard imports.
- Remove unused imports.
- Use Android Studio's **Optimize Imports** rather than manually maintaining fragile ordering.
- Keep aliases only when they resolve a real naming collision and the alias remains descriptive.

### Formatting

- Use four spaces; never tabs.
- Put the opening brace at the end of the declaration line and the closing brace on its own line.
- Keep lines near 120 characters or fewer when practical.
- Use one statement per line.
- Prefer trailing commas in multiline declarations and calls when they improve diffs.
- Do not reformat unrelated files during a focused change.

### Comments and Documentation

Production code under `app/src/main/java` should be self-documenting.

- Do not add routine explanatory comments, section banners, commented-out code, or KDoc that merely repeats a declaration.
- Preserve license headers, tool-generated notices, and framework/code-generator comments.
- Add a developer-written comment only when it explains a non-obvious constraint, security decision, interoperability requirement, or workaround that cannot be expressed clearly in code.
- Keep such comments short and update or remove them when the constraint changes.
- Document public APIs only when their contract is not evident from naming and types.

## Jetpack Compose Conventions

### Route and Content Composables

A route-level composable may:

- Resolve a ViewModel through Koin.
- Collect flows.
- Hold navigation and transient UI state.
- Translate ViewModel operations into callbacks.

Focused content components should:

- Receive plain state and callbacks.
- Avoid Koin, repositories, and data sources.
- Stay small, previewable, and reusable where practical.

Split route and content composables when the screen becomes difficult to test or understand; do not create wrappers only for symmetry.

### Composable Functions

- Use PascalCase and `@Composable`.
- Hoist state when the caller needs to control or share it.
- Use `remember` for recomposition-local state.
- Use `rememberSaveable` only for values that should survive activity recreation and are safe/appropriate to save.
- Do not perform repository calls directly from composables.
- Side effects belong in `LaunchedEffect`, `DisposableEffect`, or a ViewModel as appropriate.
- Keep business rules out of rendering code.

### Modifier Order

Apply modifiers in a predictable semantic order:

```kotlin
Modifier
    .fillMaxSize()
    .padding(16.dp)
    .background(MaterialTheme.colorScheme.background)
    .clickable(onClick = onClick)
```

Use layout/size first, then placement/padding, drawing, interaction, and semantics unless behavior requires a different order.

### State Collection

- Collect `StateFlow` with lifecycle-aware APIs when a lifecycle owner is available; otherwise use the established project pattern consistently.
- Avoid collecting the same flow repeatedly in one composable tree.
- Derive cheap values directly; use `remember` or `derivedStateOf` only when recomputation is meaningful.
- Give lazy-list items stable keys.

### Accessibility

- Provide meaningful content descriptions for actionable icons unless accompanying text already supplies the semantics.
- Use semantic roles and state descriptions for custom controls.
- Maintain sufficient touch targets and contrast.
- Do not use color alone to communicate status.

## ViewModel Conventions

- Extend plain `ViewModel` unless a documented platform requirement makes `AndroidViewModel` unavoidable.
- Feature ViewModels must not import Android framework classes, Compose UI, or data implementations.
- Use constructor injection with domain/core abstractions.
- Launch asynchronous work in `viewModelScope`.
- Keep mutable flows private and expose read-only flows.
- Use a feature-specific immutable UI-state class when values form one coupled concern.
- Separate flows are acceptable for independent state or repository-owned streams.
- Use `SharedFlow` or channels only for true one-off effects.
- Convert technical failures into controlled user-facing state; do not expose raw exception messages.

## Repository and Data Conventions

- Domain repositories expose platform-neutral contracts and `Result` for recoverable operations.
- Data repositories coordinate local and remote sources and update caches only after successful mutations.
- Remote adapters own Supabase, HTTP, Credential Manager, Storage, and provider-specific details.
- Android types such as `Context` or `Uri` may exist only inside the data/platform boundary and must not leak into domain or ViewModel contracts.
- Dispatch blocking work to an appropriate dispatcher inside the data layer.
- Do not catch and silently discard failures unless the operation is explicitly best-effort.

## Coroutines and Flows

- Use structured concurrency.
- Do not create unmanaged application-wide coroutine scopes in feature code.
- Prefer suspend functions for one-shot operations and flows for observable state.
- Use `stateIn`/`shareIn` with an intentional sharing strategy.
- Avoid `GlobalScope`.
- Preserve cancellation by not broadly swallowing `CancellationException`.
- Tests use `runTest`, `advanceUntilIdle`, and a controlled `Dispatchers.Main` when needed.

## Error Handling

Use feature-specific state or focused flows rather than a removed generic `UiState` wrapper.

```kotlin
data class PetsUiState(
    val pets: List<Pet> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
```

```kotlin
fun loadPets() {
    viewModelScope.launch {
        isLoading.value = true
        errorMessage.value = null

        petRepository.getPetsForCurrentUser()
            .onFailure {
                errorMessage.value =
                    "Failed to load pets. Please check your internet connection."
            }

        isLoading.value = false
    }
}
```

Rules:

- User messages are actionable, generic, and safe.
- Never show raw HTTP bodies, provider errors, stack traces, or secret-bearing exceptions.
- Validate input before invoking repositories.
- Clear stale errors when a new operation begins or after the UI consumes them.

## Dependency Injection with Koin

- Constructor injection only.
- No default values for dependencies.
- No repository or ViewModel construction in composables or activities.
- Use `single` for shared data sources, caches, clients, and repository implementations.
- Use `viewModel` for ViewModels.
- Put feature bindings in that feature's module.
- Put shared clients and root adapters in `appModule`.
- Do not create empty modules.

```kotlin
class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel()
```

```kotlin
val authModule = module {
    single { SupabaseAuthDataSource() }
    single { SessionStore(androidContext()) }
    single { GoogleSignInManager(androidContext(), get()) }
    single<AuthRepository> {
        DefaultAuthRepository(get(), get(), get())
    }
    viewModel { AuthViewModel(get()) }
}
```

## Security Conventions

- Never commit secrets, signing credentials, `.env` files, or `local.properties`.
- Privileged provider credentials must remain in Supabase secrets and must not enter Android `BuildConfig`.
- Do not log credentials, tokens, email addresses, health notes, profile data, or provider responses.
- Use controlled generic error messages in the UI.
- Preserve RLS and storage-policy ownership checks when modifying backend access.
- Keep session/profile DataStore files excluded from Android backups.
- Treat URLs, access tokens, and user-generated health data as sensitive even when they are not passwords.

## Testing Conventions

### JVM Tests

- Place tests in `app/src/test`.
- Use JUnit 4, MockK, and `kotlinx-coroutines-test`.
- Name tests with readable backtick phrases:

```kotlin
@Test
fun `should expose load error and clear it`() = runTest {
}
```

- Test externally observable behavior, state transitions, repository calls, cache synchronization, and failure handling.
- Avoid assertions against private implementation details.

### Instrumentation Tests

- Place tests in `app/src/androidTest`.
- Use Compose Test APIs for semantics and interaction.
- Use descriptive underscore names where required by existing instrumentation style:

```kotlin
@Test
fun test_login_submits_trimmed_email_password_and_remember_me() {
}
```

- Prefer stable semantic matchers over hierarchy or pixel-position assumptions.

## Code Quality Checklist

Before committing:

- [ ] Package and filename match the declaration.
- [ ] No wildcard or unused imports.
- [ ] No cross-feature or `core → feature` dependency.
- [ ] Domain contracts contain no Android or SDK types.
- [ ] Presentation imports no data implementation.
- [ ] ViewModels use constructor injection and read-only flows.
- [ ] UI state follows the feature-specific or focused-flow standard.
- [ ] Composables contain no repository calls or business rules.
- [ ] No privileged secret or sensitive logging was introduced.
- [ ] New behavior has meaningful unit or UI tests.
- [ ] Unit tests, lint, minified release assembly, and relevant instrumentation tests pass.
- [ ] Developer comments are absent unless they document a necessary non-obvious constraint.
