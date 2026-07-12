# FurSight Architecture Refactoring Plan

## Overview
This document outlines the systematic refactoring of the FurSight project to align with the clean architecture standards defined in `.agents/architecture.md`. The migration will be executed in phases to minimize disruption and ensure the app remains functional throughout the process.

**This version was updated by tracing the actual codebase (zip snapshot), not by inspecting folder names alone.** Several items below were marked "not sure" in the previous version — those are now resolved with evidence. Two new blocking issues were found that aren't reflected in folder structure at all.

## Current State Analysis

### Critical Issues Identified
1. **Unresolved git merge conflicts** — 4 files contain literal `<<<<<<<`/`=======`/`>>>>>>>` markers. Invalid Kotlin syntax. See Phase 0.
2. **Package declarations don't match folder locations** — only 12 of 65 files have a package matching where they actually live (the 9 new DI module stubs + 3 `Default*Repository` files). Everything else still declares its pre-refactor package despite being physically moved. The feature-first migration is currently file-system-only. See Phase 0.
3. **Folder structure violations**: some features are missing `local/remote/mapper` subfolder contents (folders exist, mostly empty).
4. **Misplaced core infrastructure**: `SupabaseClient.kt` (package `com.thesis.fursight.data`) sits in `core/network/` but isn't declared there; `SessionStore.kt`/`GoogleSignInManager.kt` similarly misplaced relative to their declared packages.
5. **`unrefactored/` folder**: contains `AppViewModel.kt` and `SessionViewModel.kt`, which are the **actual live production ViewModels** (constructed via `koinViewModel()`, used by every real screen) — not inert legacy code. Treat with care; see Phase 2.
6. **Legacy repositories mixed with new domain-layer interfaces**: three of five features (`auth`, `logs`, `chatbot`) still have a second file in `data/repository/` alongside their `Default*Repository`. Resolution differs per feature — see Phase 1.

### Feature Structure Assessment
- **auth**: has domain/data/presentation; `AuthRepository.kt` in `data/repository/` is live (wired directly in `AppModule.kt`), needs rewiring before removal, not simple deletion.
- **pets**: cleanest feature — only `DefaultPetRepository.kt` in `data/repository/`, already independent of legacy code. Mainly needs package-declaration fixes + DI module.
- **logs**: `Repository.kt` in `data/repository/` is live — used directly by production `AppViewModel`. Cannot be removed until `AppViewModel`'s AppState handling is migrated off it.
- **chatbot**: `PhiRepository.kt` in `data/repository/` is the legacy implementation, correctly wrapped by `DefaultPhiRepository` already. Not a removal decision — a naming/package cleanup.
- **users**: `feature/users/data/UserProfileRepository.kt` (flat, not even in a `repository/` subfolder) confirmed to have zero references anywhere. Safe to delete now.
- **dashboard, settings, vets, calendar**: presentation only, data/domain layers not yet built. Unchanged from prior assessment.

### Unrefactored Files Categorization
- `PermissionScreen.kt` → already physically moved to `core/common/permission/`, but still declares `package com.thesis.fursight.ui.screens` — needs its package fixed, not a relocation task anymore.
- `AppViewModel.kt` → **live**, not dead code to investigate. Combines pet/log/chatbot functionality and directly depends on the legacy `Repository.kt` (logs) for AppState. Splitting it is real, sequenced work, not a "determine if used" task.
- `SessionViewModel.kt` → **live** (1,015 lines, see Phase 4). Depends on `GoogleSignInManager`, `UserProfileStore`, and the domain `AuthRepository` interface — a genuine hybrid, not a pure duplicate of `AuthViewModel`. `AuthViewModel` itself has zero callers anywhere (confirmed orphaned) — so "compare for duplication" undersells it: `AuthViewModel` is the one that's disconnected, not `SessionViewModel`.
- `ViewModelFactory.kt` → confirmed dead via its own doc comment ("deprecated... can be deleted"). No investigation needed, delete anytime.

## Migration Strategy

Based on project requirements:
- **Priority**: Fix Phase 0 blockers first — they affect every other phase. Then structure, then code issues.
- **Package naming**: Already renamed at the Gradle/namespace level (`com.thesis.fursight` confirmed in `build.gradle.kts` and all folder paths). What's *not* done is updating individual file package declarations to match — see Phase 0.
- **Folder creation**: Create as needed (not all upfront).
- **Legacy ViewModels**: Keep and refactor — both `AppViewModel` and `SessionViewModel` are live production code, not candidates for blind removal.

## Migration Phases

### Phase 0: Critical Blockers — Fix Before Anything Else ✅ **DONE**

**Objective**: Get the codebase into a state where "which folder is this in" and "what package is this actually in" agree, and where nothing contains invalid syntax.

**Tasks**:
1. **Fix package declarations to match physical folders, project-wide.** 53 of 65 files are affected. Recommend doing this as one mechanical pass (IDE "move to correct package" refactor, or scripted `sed` across the source tree) rather than fixing files one at a time as they come up in later phases — otherwise every subsequent phase keeps tripping over the same root cause.
2. Also fix the still-wrong package on the 4 conflict-marker files themselves (`com.thesis.fursight.ui.screens` → their real `feature/<name>/presentation/screen` location) while resolving their conflicts in step 1 — don't do it twice.

**Verification**: Zero grep matches for `<<<<<<<`/`=======`/`>>>>>>>` in `*.kt`. Every file's `package` declaration matches its folder path. ✅ **VERIFIED**

---

### Phase 1: Feature-by-Feature Structure Fixes

#### Phase 1a: Auth Feature
**Objective**: Restructure auth feature to follow architecture standards

**Remaining Tasks**:
1. Verify `DefaultAuthRepository` (built on `SupabaseAuthDataSource`) covers everything the legacy `AuthRepository.kt` (built directly on the Supabase SDK) currently provides.
2. Rewire `di/AppModule.kt` to bind the domain `AuthRepository` interface to `DefaultAuthRepository` instead of constructing the legacy `AuthRepository` class directly — **this must happen before step 3, not after**.
3. Once step 2 is verified working, remove `feature/auth/data/repository/AuthRepository.kt`.
4. Update root `AppModule.kt` to use `authModule` (currently an empty stub).

**Verification**: Auth feature builds and functions correctly; sign-in/sign-up still work after the rewire.

#### Phase 1b: Pets Feature
**Objective**: Restructure pets feature to follow architecture standards

**Remaining Tasks**:
1. Update root `AppModule.kt` to use `petModule` (currently an empty stub).

**Verification**: Pets feature builds and functions correctly.

#### Phase 1c: Logs Feature
**Objective**: Restructure logs feature to follow architecture standards

**Remaining Tasks**:
1. Migrate `unrefactored/viewmodel/AppViewModel.kt`'s AppState/log handling off the legacy `Repository.kt` — this is a real, non-trivial step, not a one-line deletion. `Repository.kt` cannot be removed until this is done, since `AppViewModel` depends on it directly and is live production code.
2. Once step 1 is complete, remove `feature/logs/data/repository/Repository.kt`.
3. Update root `AppModule.kt` to use `logModule` (currently an empty stub).

**Verification**: Logs feature builds and functions correctly; app doesn't crash on log entry/view after `AppViewModel` is decoupled from `Repository.kt`.

#### Phase 1d: Chatbot Feature
**Objective**: Restructure chatbot feature to follow architecture standards

**Remaining Tasks**:
1. Not a removal decision — `feature/chatbot/data/repository/PhiRepository.kt` is the legacy implementation, already correctly wrapped by `DefaultPhiRepository`. Fix its package declaration (currently `com.thesis.fursight.ai`) to match its actual location.
2. Consider renaming it to `LegacyPhiRepository.kt` to avoid sharing a simple class name with the domain interface `PhiRepository`.
3. Update root `AppModule.kt` to use `chatbotModule` (currently an empty stub).

**Verification**: Chatbot feature builds and functions correctly.

#### Phase 1e: Users Feature
**Objective**: Restructure users feature to follow architecture standards

**Remaining Tasks**:
1. Remove `feature/users/data/UserProfileRepository.kt` (flat, not in a `repository/` subfolder) — confirmed zero references anywhere in the codebase. Safe now, no sequencing needed.
2. Update root `AppModule.kt` to use `userModule` (currently an empty stub).

**Verification**: Users feature builds and functions correctly.

#### Phase 1f: Dashboard Feature
**Objective**: Add missing data and domain layers to dashboard feature

**Remaining Tasks**:
1. Move dashboard-specific data models from other features if needed (check `MainActivity.kt` and `Homescreen.kt` once Phase 0 has resolved the latter's conflicts).
2. Create repository implementations for dashboard data aggregation.
3. Update root `AppModule.kt` to use `dashboardModule`.

**Verification**: Dashboard feature builds and functions correctly.

#### Phase 1g: Settings Feature
**Objective**: Add missing data and domain layers to settings feature

**Remaining Tasks**:
1. Create domain models for theme preferences.
2. Update root `AppModule.kt` to use `settingsModule`.

**Verification**: Settings feature builds and functions correctly.

#### Phase 1h: Vets Feature
**Objective**: Add missing data and domain layers to vets feature

**Remaining Tasks**:
1. Create repository for vet location data (Google Maps integration).
2. Update root `AppModule.kt` to use `vetsModule`.

**Verification**: Vets feature builds and functions correctly.

#### Phase 1i: Calendar Feature
**Objective**: Add missing data and domain layers to calendar feature

**Remaining Tasks**:
1. Create repository for calendar/log data integration.
2. Update root `AppModule.kt` to use `calendarModule`.

**Verification**: Calendar feature builds and functions correctly.

---

### Phase 2: Unrefactored File Categorization

**Objective**: Properly categorize and migrate files from `unrefactored/` folder

**Remaining Tasks**:
1. **`PermissionScreen.kt`**: physically already in `core/common/permission/` — just needs its package declaration fixed (part of Phase 0's systemic pass).
2. **`AppViewModel.kt`**: live, confirmed via `koinViewModel()` wiring in `MainActivity`. Splitting into feature-specific ViewModels depends on Phase 1c (logs) being complete first, since its AppState handling is entangled with the legacy `Repository.kt`.
3. **`SessionViewModel.kt`**: live, not a pure duplicate of `AuthViewModel` — it's a hybrid already using the domain `AuthRepository` interface alongside legacy `GoogleSignInManager`/`UserProfileStore`. Note: `AuthViewModel` (the "new" one) has zero callers anywhere — decide whether `SessionViewModel` migrates into `feature/auth/presentation/viewmodel/` as the real implementation, or `AuthViewModel` gets built out to replace it. Don't assume `AuthViewModel` is further along just because it's in the new location.
4. **`ViewModelFactory.kt`**: confirmed dead via its own doc comment. Delete anytime, no further investigation needed.
5. **Delete `unrefactored/` folder**: once all files above are migrated or removed, and no references to old paths remain.

**Verification**: No unrefactored folder remains, all files properly categorized.

---

### Phase 3: DI Module Creation and Organization

**Objective**: Fill in the per-feature Koin modules — currently all 9 are empty stubs (`package` + `import org.koin.dsl.module` + a TODO comment only).

**Tasks**: unchanged from prior version — see each feature's `di/<Name>Module.kt`. Cross-reference with Phase 1's per-feature tasks, since several `Default*Repository` bindings depend on Phase 1's rewiring being done first (especially auth).

**Final structure**:
```kotlin
// di/AppModule.kt
val appModule = module {
    // Core/shared bindings only
}

val allModules = listOf(
    appModule,
    authModule, petModule, logModule, chatbotModule,
    userModule, dashboardModule, settingsModule, vetsModule, calendarModule
)
```

**Verification**: App launches successfully, all dependencies resolve via Koin.

---

### Phase 4: Large File Decomposition

**Objective**: Split files over ~1,000 lines for maintainability. **Must happen after Phase 0** — four of these files currently contain unresolved merge conflicts; splitting a file before its conflicts are resolved just duplicates the mess across multiple new files.

| File | Lines | Note |
|------|-------|------|
| `feature/dashboard/presentation/screen/Homescreen.kt` | 3,074 | Has 2 conflict blocks — Phase 0 first |
| `MainActivity.kt` | 1,596 | |
| `feature/pets/presentation/screen/ManagePetsScreen.kt` | 1,532 | Has 1 conflict block — Phase 0 first |
| `feature/calendar/presentation/screen/CalendarScreen.kt` | 1,217 | Has 1 conflict block — Phase 0 first |
| `feature/chatbot/presentation/screen/ChatbotScreen.kt` | 1,064 | Has 1 conflict block — Phase 0 first |
| `unrefactored/viewmodel/SessionViewModel.kt` | 1,015 | Live production code — see Phase 2 |
| `feature/auth/presentation/screen/LoginScreen.kt` | 931 | |
| `feature/vets/presentation/screen/VetMapScreen.kt` | 570 | |
| `feature/auth/data/repository/AuthRepository.kt` | 570 | Being removed in Phase 1a — don't split, replace |
| `feature/dashboard/presentation/screen/AccurateAiRecommendation.kt` | 501 | |

**Tasks**:
1. For screen files (`Homescreen.kt`, `ManagePetsScreen.kt`, `CalendarScreen.kt`, `ChatbotScreen.kt`, `LoginScreen.kt`, `VetMapScreen.kt`, `AccurateAiRecommendation.kt`): extract sub-composables into `presentation/components/` within the same feature — this is what that folder exists for.
2. `MainActivity.kt` at 1,596 lines is unusually large for a single-activity entry point — likely doing per-screen setup inline. Worth checking whether navigation/state setup can move into feature-level composables it just calls into.
3. `SessionViewModel.kt` — don't split in isolation; resolve alongside Phase 2's `AppViewModel`/`SessionViewModel` consolidation decision, or a split now may need re-splitting later.
4. `AuthRepository.kt` (570 lines) — not a split candidate, it's being removed per Phase 1a once `DefaultAuthRepository` is confirmed to cover its functionality.

**Verification**: No single file exceeds a reasonable threshold (suggest ~500 lines as a soft target for screens); each split file still builds and the app functions identically.

---

### Phase 5: Legacy Code Cleanup and Final Verification

**Objective**: Remove all legacy code and verify final architecture

**Tasks**:
1. **Remove legacy repository implementations**: by this phase, only genuinely dead files should remain to remove — everything else was handled with proper sequencing in Phase 1.
2. **Remove duplicate ViewModels**: resolve the `AppViewModel`/`SessionViewModel` vs. `HomeViewModel`/`AuthViewModel`/`SettingsViewModel` question from Phase 2 — don't leave both live and orphaned versions coexisting.
3. **Verify UiState usage**: ensure all ViewModels use `UiState<T>` pattern; remove multiple boolean StateFlows for loading/error; update composables to use sealed UiState.
4. **Verify constructor injection**: ensure all ViewModels and Repositories use constructor injection; remove default argument values; remove manual singleton patterns.
5. **Verify domain layer purity**: no Android framework imports in domain layer; domain layer doesn't depend on data/presentation.
6. **Run full test suite**: `./gradlew test`, `./gradlew connectedAndroidTest`. Fix any failures due to refactoring.
7. **Run lint checks**: `./gradlew lint`. Fix any lint issues.
8. **Final build verification**: `./gradlew clean`, `./gradlew build`. Install and test on emulator/device.

**Verification**:
- Project builds successfully
- All tests pass
- Lint checks pass
- App functions correctly on device
- Architecture matches standards in `architecture.md` — including package declarations, not just folder structure

---

## Architecture Compliance Checklist

After completing all phases, verify the following. **Honest current status noted in brackets** based on the traced codebase, not the folder tree alone.

### Package Structure
- [ ] All packages use `com.thesis.fursight` *[namespace/applicationId: done; individual file package declarations: NOT done — only 12/65 files]*
- [ ] Feature-first structure: `feature/<name>/{data,domain,presentation,di}` *[folders: done; actual package declarations matching: NOT done]*
- [ ] Core structure: `core/{network,ui,common,model,util}` *[folders exist; `core/model` and `core/util` not yet populated]*
- [ ] DI structure: `di/AppModule.kt` aggregating feature modules *[NOT done — per-feature modules are empty stubs, AppModule.kt still constructs legacy classes directly]*

### Layer Structure
- [ ] Each `data/` has: `local/`, `remote/`, `mapper/`, `repository/` *[folders exist for all features; several are empty]*
- [ ] Each `domain/` has: `model/`, `repository/`, `usecase/` (usecase only if needed)
- [ ] Each `presentation/` has: `screen/`, `viewmodel/`, `components/` *[`components/` mostly unused — see Phase 4]*
- [ ] Each feature has: `di/` with Koin module *[folders exist, modules empty]*

### Dependency Rules
- [ ] No feature imports another feature's internal layers
- [ ] `domain/` has no Android framework imports
- [ ] `domain/` doesn't depend on `data/` or `presentation/`
- [ ] `core/` doesn't depend on any feature

### Code Standards
- [ ] Repository pattern: interface in domain, implementation in data
- [ ] Naming: `<Feature>Repository` / `Default<Feature>Repository` *[naming collision currently exists: legacy `AuthRepository`/`PhiRepository` classes share simple names with the domain interfaces — see Phase 1a/1d]*
- [ ] UiState pattern used for async operations
- [ ] Constructor injection via Koin (no default args)
- [ ] No hardcoded secrets

### Removed Items
- [ ] No unrefactored/ folder *[contains 3 files, 2 of which are live production code]*
- [ ] No ViewModelFactory (Koin handles it) *[confirmed dead, not yet deleted]*
- [ ] No legacy repository implementations *[3 of 5 features still have one — see Phase 1]*
- [ ] No duplicate ViewModels *[`AuthViewModel`/`HomeViewModel`/`SettingsViewModel` built but orphaned — zero callers — alongside live `AppViewModel`/`SessionViewModel`]*
- [ ] No package name mismatches *[applicationId/namespace: done; per-file package declarations: the majority of the codebase]*
- [ ] No unresolved merge conflicts *(new item — not in original checklist)* [4 files affected]

## Timeline Estimation

- **Phase 0**: 2-4 hours (conflict resolution + systemic package fix — new, not in original estimate)
- **Phase 1**: 8-12 hours (all features, ~1-1.5 hours each; auth and logs take longer due to sequencing)
- **Phase 2**: 2-3 hours (unrefactored files — larger than original estimate since `AppViewModel`/`SessionViewModel` are live, not simple triage)
- **Phase 3**: 2-3 hours (DI modules)
- **Phase 4**: 3-5 hours (large file decomposition — new)
- **Phase 5**: 2-3 hours (cleanup and verification)

**Total estimated time**: 19-30 hours

## Risk Mitigation

1. **Backup current state**: Create a git branch before starting — especially before Phase 0's conflict resolution, since that touches your 4 largest files.
2. **Incremental testing**: Build and test after each phase, not just at the end. Phase 0 in particular should be verified with a clean build before moving to Phase 1.
3. **Rollback plan**: Each phase can be reverted independently.
4. **Feature flags**: If needed, use feature flags to switch between old/new implementations.
5. **Documentation**: Update this plan with any issues discovered during migration — this revision itself is an example of that.

## Success Criteria

- Project builds without errors
- All existing functionality works correctly
- Architecture matches `architecture.md` standards — including actual package declarations, not just folder placement
- Code follows `conventions.md` standards
- No technical debt introduced
- Team can continue development with new structure