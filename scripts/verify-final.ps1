param(
    [switch]$SkipConnectedTests
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $projectRoot

function Invoke-Step {
    param(
        [string]$Name,
        [scriptblock]$Action
    )

    Write-Host "`n=== $Name ===" -ForegroundColor Cyan

    $LASTEXITCODE = 0

    try {
        . $Action
    } catch {
        throw "$Name failed: $($_.Exception.Message)"
    }

    $exitCode = $LASTEXITCODE

    if ($exitCode -ne 0) {
        throw "$Name failed with exit code $exitCode"
    }
}

function Assert-NoMatches {
    param(
        [string]$Name,
        [object[]]$Matches
    )

    if ($Matches) {
        Write-Host "`n$Name" -ForegroundColor Red
        $Matches | ForEach-Object { Write-Host $_ }
        throw "$Name"
    }
}


function Assert-FileContains {
    param(
        [string]$Path,
        [string[]]$Patterns,
        [string]$Message
    )

    $content = Get-Content -LiteralPath $Path -Raw
    $missingPatterns = @(
        $Patterns |
            Where-Object { $content -notmatch $_ }
    )

    if ($missingPatterns.Count -gt 0) {
        Write-Host "`n$Message" -ForegroundColor Red
        $missingPatterns |
            ForEach-Object { Write-Host "Missing pattern: $_" }
        throw $Message
    }
}

function Assert-TextOrder {
    param(
        [string]$Path,
        [string]$EarlierPattern,
        [string]$LaterPattern,
        [string]$Message
    )

    $content = Get-Content -LiteralPath $Path -Raw
    $options =
        [System.Text.RegularExpressions.RegexOptions]::Multiline -bor
        [System.Text.RegularExpressions.RegexOptions]::Singleline
    $earlierMatch =
        [regex]::Match($content, $EarlierPattern, $options)
    $laterMatch =
        [regex]::Match($content, $LaterPattern, $options)

    if (
        -not $earlierMatch.Success -or
        -not $laterMatch.Success -or
        $earlierMatch.Index -ge $laterMatch.Index
    ) {
        throw $Message
    }
}

$requiredPaths = @(
    "AGENTS.md",
    ".agents/architecture.md",
    ".agents/conventions.md",
    "app/build.gradle.kts",
    "app/src/main/java",
    "app/src/main/java/com/thesis/fursight/feature/auth/presentation/viewmodel/AuthViewModel.kt",
    "app/src/main/java/com/thesis/fursight/core/security/PasswordPolicy.kt",
    "app/src/test/java/com/thesis/fursight/core/security/PasswordPolicyTest.kt",
    "docs/security/phase10b-hosted-auth-hardening.md",
    "app/src/main/java/com/thesis/fursight/feature/auth/data/local/SessionStore.kt",
    "app/src/test/java/com/thesis/fursight/feature/auth/data/repository/DefaultAuthRepositoryTest.kt",
    "app/src/androidTest/java/com/thesis/fursight/feature/auth/data/local/SessionStoreInstrumentedTest.kt",
    "docs/security/phase10c-android-session-backup-hardening.md",
    "app/src/main/java/com/thesis/fursight/feature/logs/data/remote/SupabaseLogDataSource.kt",
    "app/src/main/java/com/thesis/fursight/feature/logs/data/local/LogMemoryStore.kt",
    "app/src/main/java/com/thesis/fursight/feature/users/data/remote/SupabaseUserProfileDataSource.kt",
    "app/src/test/java/com/thesis/fursight/feature/users/data/remote/UpsertOwnUserProfileParametersTest.kt",
    "gradlew.bat",
    "supabase/config.toml",
    "supabase/functions/pet-care-chat/index.ts",
    "supabase/functions/pet-care-chat/request.ts",
    "supabase/functions/pet-care-chat/request.test.ts",
    "supabase/functions/pet-care-chat/prompt.ts",
    "supabase/functions/pet-care-chat/prompt.test.ts",
    "supabase/functions/pet-care-chat/provider.ts",
    "supabase/functions/pet-care-chat/provider.test.ts",
    "supabase/functions/pet-care-chat/deno.json",
    "supabase/functions/vet-clinic-search/index.ts",
    "supabase/functions/vet-clinic-search/deno.json",
    "supabase/functions/dispatch-push-notifications/index.ts",
    "supabase/functions/dispatch-push-notifications/deno.json",
    "supabase/migrations/2026072301_remove_user_identity_enumeration.sql",
    "supabase/migrations/20260723023225_add_database_security_guardrails.sql",
    "supabase/migrations/20260723030000_protect_profile_identity_fields.sql",
    "supabase/migrations/20260723040000_add_profile_upsert_rpc.sql",
    "supabase/migrations/20260723040001_restrict_profile_client_writes.sql",
    "supabase/migrations/20260723050000_add_rate_limit_retention_cleanup.sql",
    "supabase/migrations/20260723060000_harden_medical_attachment_storage.sql",
    "supabase/tests/phase18_medical_storage.test.sql",
    "supabase/tests/phase23_identity_privacy.test.sql",
    "supabase/tests/phase23_database_guardrails.test.sql",
    "supabase/tests/phase23_profile_identity.test.sql",
    "supabase/tests/phase23_profile_write_restrictions.test.sql",
    "supabase/tests/phase23_rate_limit_retention.test.sql",
    "supabase/tests/phase23_medical_storage_hardening.test.sql"
)

$missingPaths = @(
    $requiredPaths |
        Where-Object { -not (Test-Path $_) }
)

if ($missingPaths.Count -gt 0) {
    Write-Host "`nRequired project paths are missing:" -ForegroundColor Red
    $missingPaths | ForEach-Object { Write-Host $_ }
    throw "Required project path validation failed."
}

foreach ($requiredCommand in @("git", "deno", "supabase")) {
    if (-not (Get-Command $requiredCommand -ErrorAction SilentlyContinue)) {
        throw "$requiredCommand is not available on PATH."
    }
}

$sourceFiles = @(
    Get-ChildItem `
        "app/src/main/java" `
        -Recurse `
        -File `
        -Filter "*.kt"
)

if ($sourceFiles.Count -eq 0) {
    throw "No Kotlin production source files were found."
}

$legacyLogCachePath =
    "app/src/main/java/com/thesis/fursight/feature/logs/data/local/LogLocalCache.kt"

if (Test-Path $legacyLogCachePath) {
    throw "Legacy process-local LogLocalCache still exists."
}

$legacyLogCacheReferences = @(
    Get-ChildItem `
        "app/src" `
        -Recurse `
        -File `
        -Filter "*.kt"
) |
    Select-String -Pattern '\bLogLocalCache\b'

Assert-NoMatches `
    "Legacy LogLocalCache references found." `
    $legacyLogCacheReferences

$logRemoteDataSourcePath =
    "app/src/main/java/com/thesis/fursight/feature/logs/data/remote/SupabaseLogDataSource.kt"

$logRemoteDataSource =
    Get-Content `
        -LiteralPath $logRemoteDataSourcePath `
        -Raw

if (
    $logRemoteDataSource -notmatch 'from\("health_logs"\)' -or
    $logRemoteDataSource -notmatch 'eq\("user_id",\s*userId\)'
) {
    throw "Quick Logs are not connected to the authenticated health_logs backend."
}

$secretTextExtensions = @(
    ".env",
    ".java",
    ".js",
    ".json",
    ".kt",
    ".kts",
    ".md",
    ".properties",
    ".ps1",
    ".sql",
    ".toml",
    ".ts",
    ".txt",
    ".xml",
    ".yaml",
    ".yml"
)

$secretScanFiles = Get-ChildItem . -Recurse -File |
    Where-Object {
        $_.FullName -notmatch '[\\/](build|\.gradle|\.git|\.kotlin)[\\/]' -and
        $_.Name -ne "local.properties" -and
        (
            $secretTextExtensions -contains $_.Extension.ToLowerInvariant() -or
            $_.Name -match '^\.env(\..+)?$' -or
            $_.Name -eq ".gitignore"
        )
    }

$hardcodedSecrets = @(
    $secretScanFiles |
        Select-String -Pattern @(
            'AIza[0-9A-Za-z_-]{20,}',
            'sk-[0-9A-Za-z_-]{20,}',
            'SUPABASE_ANON_KEY\s*=\s*["'']?eyJ'
        )
)

$phiKeyAssignments =
    $secretScanFiles |
    Select-String `
        -AllMatches `
        -Pattern '(?i)\bPHI_API_KEY\s*=\s*["'']?(?<value>[^"''\s`]+)'

foreach ($assignment in $phiKeyAssignments) {
    $containsRealValue = $false

    foreach ($match in $assignment.Matches) {
        $value = $match.Groups["value"].Value.Trim()
        $normalized = $value.ToLowerInvariant()

        $isPlaceholder =
            [string]::IsNullOrWhiteSpace($value) -or
            $normalized -match '^(your-|example|placeholder|replace[-_]?me|dummy|test[-_]?key|<.*>|\$\{.*\}|env\(.*\))'

        if (-not $isPlaceholder) {
            $containsRealValue = $true
            break
        }
    }

    if ($containsRealValue) {
        $hardcodedSecrets += $assignment
    }
}


$placesKeyAssignments =
    $secretScanFiles |
    Select-String `
        -AllMatches `
        -Pattern '(?i)\bGOOGLE_PLACES_API_KEY\s*=\s*["'']?(?<value>[^"''\s`]+)'

foreach ($assignment in $placesKeyAssignments) {
    $containsRealValue = $false

    foreach ($match in $assignment.Matches) {
        $value = $match.Groups["value"].Value.Trim()
        $normalized = $value.ToLowerInvariant()

        $isPlaceholder =
            [string]::IsNullOrWhiteSpace($value) -or
            $normalized -match '^(your-|example|placeholder|replace[-_]?me|dummy|test[-_]?key|<.*>|\$\{.*\}|env\(.*\))'

        if (-not $isPlaceholder) {
            $containsRealValue = $true
            break
        }
    }

    if ($containsRealValue) {
        $hardcodedSecrets += $assignment
    }
}

Assert-NoMatches "Possible hardcoded secret found." $hardcodedSecrets

$firebaseServiceAccountAssignments =
    $secretScanFiles |
    Select-String `
        -AllMatches `
        -Pattern '(?i)\bFIREBASE_SERVICE_ACCOUNT_JSON\s*=\s*["'']?(?<value>[^"''\r\n]+)'

$pushDispatchSecretAssignments =
    $secretScanFiles |
    Select-String `
        -AllMatches `
        -Pattern '(?i)\bPUSH_DISPATCH_SECRET\s*=\s*["'']?(?<value>[^"''\s`]+)'

$pushSecretMatches = @()

foreach ($assignment in @(
    $firebaseServiceAccountAssignments
    $pushDispatchSecretAssignments
)) {
    foreach ($match in $assignment.Matches) {
        $value = $match.Groups["value"].Value.Trim()
        $normalized = $value.ToLowerInvariant()

        $isPlaceholder =
            [string]::IsNullOrWhiteSpace($value) -or
            $normalized -match '^(your-|example|placeholder|replace[-_]?me|dummy|test[-_]?secret|<.*>|\$\{.*\}|env\(.*\))'

        if (-not $isPlaceholder) {
            $pushSecretMatches += $assignment
            break
        }
    }
}

Assert-NoMatches `
    "Possible hardcoded Firebase or push-dispatch secret found." `
    $pushSecretMatches

$sensitiveLogs = $sourceFiles | Select-String -Pattern @(
    'Log\.[a-zA-Z]+\([^\n]*email',
    'Log\.[a-zA-Z]+\([^\n]*password',
    'Log\.[a-zA-Z]+\([^\n]*session',
    'println\(',
    'printStackTrace\('
)
Assert-NoMatches "Sensitive or ad-hoc logging found." $sensitiveLogs

$wildcardImports = $sourceFiles |
    Select-String -Pattern '^import .+\.\*$'
Assert-NoMatches "Wildcard imports found." $wildcardImports

$androidViewModelImports = Get-ChildItem `
    "app/src/main/java/com/thesis/fursight/feature" `
    -Recurse `
    -Filter "*ViewModel.kt" |
    Select-String -Pattern '^import android\.'
Assert-NoMatches `
    "Android framework import found in a feature ViewModel." `
    $androidViewModelImports

$domainSdkImports = Get-ChildItem `
    "app/src/main/java/com/thesis/fursight" `
    -Recurse `
    -Filter "*.kt" |
    Where-Object {
        $_.FullName -match '[\\/]domain[\\/]'
    } |
    Select-String -Pattern @(
        '^import android\.',
        '^import androidx\.',
        '^import io\.github\.jan\.supabase'
    )
Assert-NoMatches `
    "Android or Supabase import found in a domain package." `
    $domainSdkImports

$clientPhiConfiguration = @(
    Get-ChildItem "app/src" -Recurse -File
    Get-Item "app/build.gradle.kts"
) |
    Select-String -Pattern @(
        'BuildConfig\.PHI_',
        '"PHI_API_KEY"',
        '"PHI_BASE_URL"',
        '"PHI_MODEL"',
        'chat/completions'
    )
Assert-NoMatches `
    "Direct Phi provider configuration found in the Android client." `
    $clientPhiConfiguration

$clientPlacesConfiguration = @(
    Get-ChildItem "app/src" -Recurse -File
    Get-Item "app/build.gradle.kts"
) |
    Select-String -Pattern @(
        'GOOGLE_PLACES_API_KEY',
        'places\.googleapis\.com/v1/places:searchNearby',
        'X-Goog-Api-Key'
    )
Assert-NoMatches `
    "Direct Places web-service configuration found in the Android client." `
    $clientPlacesConfiguration


$clientPushServerConfiguration = @(
    Get-ChildItem "app/src" -Recurse -File
    Get-Item "app/build.gradle.kts"
) |
    Select-String -Pattern @(
        'FIREBASE_SERVICE_ACCOUNT_JSON',
        'PUSH_DISPATCH_SECRET',
        '-----BEGIN PRIVATE KEY-----',
        'fcm\.googleapis\.com/v1/projects/.+/messages:send'
    )

Assert-NoMatches `
    "Server-side Firebase push configuration found in the Android client." `
    $clientPushServerConfiguration



# Phase 1-2: identity-enumeration removal.
if (Test-Path "supabase/functions/check-user-identity") {
    throw "Removed check-user-identity Edge Function was reintroduced."
}

$identityEnumerationMatches = @(
    Get-ChildItem "app/src/main", "app/src/test" -Recurse -File |
        Select-String -Pattern @(
            '\bcheck_user_identity\b',
            '\bcheckEmailProvider\b',
            '\bCheckUserIdentityResponse\b',
            '\bAuthRepositoryInfo\b',
            '\bEmailProviderInfo\b'
        )
)
Assert-NoMatches `
    "Identity-enumeration client code was reintroduced." `
    $identityEnumerationMatches

$authViewModelPath =
    "app/src/main/java/com/thesis/fursight/feature/auth/presentation/viewmodel/AuthViewModel.kt"
Assert-FileContains `
    -Path $authViewModelPath `
    -Patterns @(
        'Unable to sign in with those credentials\.',
        'Unable to create the account\.',
        'Unable to continue with Google\.',
        'If an account exists for this email'
    ) `
    -Message "Generic identity-privacy messages are missing from AuthViewModel."

$authDisclosureMatches = @(
    Get-Item $authViewModelPath |
        Select-String -Pattern @(
            'An account already exists with this email',
            'Checking verification status',
            'Failed to send reset email'
        )
)
Assert-NoMatches `
    "Account-disclosure wording was reintroduced." `
    $authDisclosureMatches

# Phase 3: migration and regression-test plans remain present.
$phase23ExpectedPlans = @{
    "supabase/tests/phase23_identity_privacy.test.sql" = 3
    "supabase/tests/phase23_database_guardrails.test.sql" = 10
    "supabase/tests/phase23_profile_identity.test.sql" = 15
    "supabase/tests/phase23_profile_write_restrictions.test.sql" = 26
    "supabase/tests/phase23_rate_limit_retention.test.sql" = 22
    "supabase/tests/phase23_medical_storage_hardening.test.sql" = 26
}

foreach ($testPath in $phase23ExpectedPlans.Keys) {
    $expectedPlan = $phase23ExpectedPlans[$testPath]
    $testContent = Get-Content -LiteralPath $testPath -Raw

    if ($testContent -notmatch "select\s+plan\($expectedPlan\)") {
        throw "$testPath does not declare the expected pgTAP plan of $expectedPlan."
    }
}

# Phase 4A-4B: hardened server-owned pet-care chat contract.
$chatFunctionPath = "supabase/functions/pet-care-chat/index.ts"
$chatRequestPath = "supabase/functions/pet-care-chat/request.ts"
$chatPromptPath = "supabase/functions/pet-care-chat/prompt.ts"
$chatProviderPath = "supabase/functions/pet-care-chat/provider.ts"

Assert-FileContains `
    -Path $chatFunctionPath `
    -Patterns @(
        '"Cache-Control"\s*:\s*"private, no-store, max-age=0"',
        '"Pragma"\s*:\s*"no-cache"',
        'Allow:\s*"POST, OPTIONS"',
        '"Unsupported media type"',
        '\b415\b',
        'consume_ai_quota',
        'loadPersistedExchange',
        'loadPetCareContext'
    ) `
    -Message "Pet-care chat response, method, quota, or context hardening is missing."

Assert-FileContains `
    -Path $chatRequestPath `
    -Patterns @(
        'MAX_REQUEST_BODY_BYTES\s*=\s*16\s*\*\s*1024',
        'Request body is too large',
        'totalBytes\s*>\s*MAX_REQUEST_BODY_BYTES'
    ) `
    -Message "Pet-care chat bounded request-body handling is missing."

Assert-FileContains `
    -Path $chatProviderPath `
    -Patterns @(
        'DEFAULT_TIMEOUT_MILLIS\s*=\s*15_000',
        'new AbortController\(\)',
        'isAbortError\(error\)\s*\?\s*504\s*:\s*502'
    ) `
    -Message "Pet-care chat provider timeout handling is missing."

Assert-TextOrder `
    -Path $chatFunctionPath `
    -EarlierPattern 'await\s+loadPersistedExchange' `
    -LaterPattern '"consume_ai_quota"' `
    -Message "Idempotent replay must occur before AI quota consumption."

Assert-TextOrder `
    -Path $chatFunctionPath `
    -EarlierPattern '"consume_ai_quota"' `
    -LaterPattern 'const\s+contextResult\s*=\s*await\s+loadPetCareContext' `
    -Message "AI quota must be consumed before pet/log context loading."

$legacyChatPayloadMatches = @(
    Get-ChildItem "supabase/functions/pet-care-chat" -Recurse -File |
        Select-String -Pattern @(
            '"selectedPets"',
            '"relatedLogs"',
            '\bLegacyPetInput\b',
            '\bLegacyLogInput\b',
            '\blegacyLogs\b',
            '\breadLegacyLogs\b',
            '\bisLegacyLogInput\b'
        )
)
Assert-NoMatches `
    "Legacy client-supplied AI context was reintroduced." `
    $legacyChatPayloadMatches

$providerIdentifierMatches = @(
    Get-Item $chatPromptPath |
        Select-String -Pattern @(
            'Pet ID:',
            'User ID:',
            'Storage path:',
            'medical-records/'
        )
)
Assert-NoMatches `
    "Internal identifiers or medical-storage details entered the AI prompt." `
    $providerIdentifierMatches

# Phase 5A-5B: server-owned profile identity and restricted client writes.
$profileDataSourcePath =
    "app/src/main/java/com/thesis/fursight/feature/users/data/remote/SupabaseUserProfileDataSource.kt"
$profileDataSource = Get-Content -LiteralPath $profileDataSourcePath -Raw

if (
    $profileDataSource -notmatch 'function\s*=\s*"upsert_own_user_profile"' -or
    $profileDataSource -notmatch 'Json\.encodeToJsonElement' -or
    $profileDataSource -notmatch '\.jsonObject' -or
    $profileDataSource -notmatch 'persistOwnUserProfile\(createdProfile\)'
) {
    throw "Android profile initialization is not routed through the server-owned RPC."
}

if ($profileDataSource -match 'from\("user_profiles"\)\s*\.upsert\(') {
    throw "Android direct profile-table upsert was reintroduced."
}

Assert-FileContains `
    -Path "supabase/migrations/20260723040001_restrict_profile_client_writes.sql" `
    -Patterns @(
        'revoke\s+insert,\s*update',
        'grant\s+update\s*\(\s*display_name,\s*avatar_url\s*\)'
    ) `
    -Message "Profile column-level write restrictions are missing."

# Phase 6: bounded retention for hourly quota counters.
Assert-FileContains `
    -Path "supabase/migrations/20260723050000_add_rate_limit_retention_cleanup.sql" `
    -Patterns @(
        'ai_rate_limits_window_start_idx',
        'vet_search_rate_limits_window_start_idx',
        'cleanup_expired_rate_limit_counters',
        "interval '7 days'",
        "'17 3 \* \* \*'"
    ) `
    -Message "Rate-limit retention migration is incomplete."

# Phase 7: every Edge Function must use the reviewed exact dependency pin.
$expectedSupabaseJsDependency =
    "npm:@supabase/supabase-js@2.110.7"
$denoConfigs = @(
    Get-ChildItem "supabase/functions" -Recurse -File -Filter "deno.json"
)

if ($denoConfigs.Count -ne 3) {
    throw "Expected exactly three Edge Function deno.json files; found $($denoConfigs.Count)."
}

$incorrectDependencyPins = @()

foreach ($denoConfig in $denoConfigs) {
    $config =
        Get-Content -LiteralPath $denoConfig.FullName -Raw |
        ConvertFrom-Json
    $actualDependency =
        $config.imports.'@supabase/supabase-js'

    if ($actualDependency -ne $expectedSupabaseJsDependency) {
        $incorrectDependencyPins +=
            "$($denoConfig.FullName): $actualDependency"
    }
}

Assert-NoMatches `
    "An Edge Function has an unreviewed Supabase client dependency." `
    $incorrectDependencyPins

$floatingDependencyMatches = @(
    Get-ChildItem "supabase/functions" -Recurse -File |
        Select-String -Pattern `
            'npm:@supabase/supabase-js@(2|2\.x|\^2|~2)(?=["''])'
)
Assert-NoMatches `
    "A floating Supabase client dependency was reintroduced." `
    $floatingDependencyMatches

# The cron-triggered dispatcher is the only function allowed to disable platform JWT checks.
$configToml = Get-Content -LiteralPath "supabase/config.toml" -Raw

if (
    $configToml -notmatch '(?ms)\[functions\.dispatch-push-notifications\].*?verify_jwt\s*=\s*false'
) {
    throw "Push-dispatch JWT exception is missing from supabase/config.toml."
}

$unexpectedJwtExceptions = @(
    [regex]::Matches(
        $configToml,
        '(?ms)\[functions\.([^\]]+)\].*?verify_jwt\s*=\s*false'
    ) |
        ForEach-Object { $_.Groups[1].Value } |
        Where-Object { $_ -ne 'dispatch-push-notifications' }
)
Assert-NoMatches `
    "An unexpected Edge Function disables platform JWT verification." `
    $unexpectedJwtExceptions

# Phase 9: medical attachment Storage must be metadata-bound and private.
$medicalStorageMigration =
    "supabase/migrations/20260723060000_harden_medical_attachment_storage.sql"

Assert-FileContains `
    -Path $medicalStorageMigration `
    -Patterns @(
        'medical_record_attachments_extension_matches_mime_check',
        'medical_record_attachments_original_file_name_safe_check',
        'from\s+public\.medical_record_attachments\s+as\s+attachment',
        'attachment\.storage_path\s*=\s*object_name',
        'medical_record_files_select_own',
        'medical_record_files_insert_own',
        'medical_record_files_delete_own',
        'storage\.filename\(name\)'
    ) `
    -Message "Medical attachment Storage hardening is incomplete."

Assert-FileContains `
    -Path "supabase/config.toml" `
    -Patterns @(
        '\[storage\.buckets\."medical-records"\]',
        'public\s*=\s*false',
        'file_size_limit\s*=\s*"10MiB"',
        'application/pdf',
        'image/png',
        'image/jpeg',
        'image/webp'
    ) `
    -Message "The private medical-records bucket configuration is incomplete."

$medicalStorageTestContent =
    Get-Content `
        -LiteralPath "supabase/tests/phase18_medical_storage.test.sql" `
        -Raw

if (
    $medicalStorageTestContent -notmatch
        'insert\s+into\s+public\.medical_record_attachments'
) {
    throw "The medical Storage regression test does not register attachment metadata before path authorization."
}


# Hosted Auth policy and Android password validation must stay aligned.
Assert-FileContains `
    -Path "supabase/config.toml" `
    -Patterns @(
        '(?m)^jwt_expiry\s*=\s*3600\s*$',
        '(?m)^enable_refresh_token_rotation\s*=\s*true\s*$',
        '(?m)^refresh_token_reuse_interval\s*=\s*10\s*$',
        '(?m)^enable_anonymous_sign_ins\s*=\s*false\s*$',
        '(?m)^enable_manual_linking\s*=\s*false\s*$',
        '(?m)^minimum_password_length\s*=\s*10\s*$',
        '(?m)^password_requirements\s*=\s*"lower_upper_letters_digits_symbols"\s*$',
        '(?m)^enable_confirmations\s*=\s*true\s*$',
        '(?m)^double_confirm_changes\s*=\s*true\s*$',
        '(?m)^secure_password_change\s*=\s*false\s*$',
        '(?m)^max_frequency\s*=\s*"1m"\s*$',
        '(?m)^otp_length\s*=\s*6\s*$',
        '(?m)^otp_expiry\s*=\s*900\s*$'
    ) `
    -Message "Phase 10B hosted Auth configuration is incomplete."

$passwordPolicySources = @(
    "app/src/main/java/com/thesis/fursight/feature/auth/presentation/components/RegisterForm.kt",
    "app/src/main/java/com/thesis/fursight/feature/auth/presentation/components/ForgotPasswordResetForm.kt",
    "app/src/main/java/com/thesis/fursight/feature/users/presentation/components/PasswordEditorDialog.kt",
    "app/src/main/java/com/thesis/fursight/feature/auth/presentation/viewmodel/AuthViewModel.kt"
)

foreach ($passwordPolicySource in $passwordPolicySources) {
    Assert-FileContains `
        -Path $passwordPolicySource `
        -Patterns @('\bPasswordPolicy\b') `
        -Message "$passwordPolicySource does not use the shared password policy."
}

$legacySixCharacterPasswordPolicy = @(
    Get-ChildItem "app/src" -Recurse -File -Filter "*.kt" |
        Select-String -Pattern @(
            'at least 6 characters',
            'length\s*>=\s*6',
            'length\s*<\s*6'
        )
)

Assert-NoMatches `
    "Legacy six-character password policy remains in Android source." `
    $legacySixCharacterPasswordPolicy

Assert-FileContains `
    -Path "docs/security/phase10a-hosted-security-inventory.md" `
    -Patterns @('(?im)^## Baseline result:\s*passed\s*$') `
    -Message "The Phase 10A hosted inventory report is not marked passed."

Assert-FileContains `
    -Path "docs/security/phase10b-hosted-auth-hardening.md" `
    -Patterns @('(?im)^## Baseline result:\s*passed\s*$') `
    -Message "The Phase 10B hosted Auth report is not marked passed."

# Encrypted session storage, offline-safe logout, and no-backup controls.
$sessionStorePath =
    "app/src/main/java/com/thesis/fursight/feature/auth/data/local/SessionStore.kt"
$supabaseClientPath =
    "app/src/main/java/com/thesis/fursight/core/network/SupabaseClient.kt"
$authRepositoryPath =
    "app/src/main/java/com/thesis/fursight/feature/auth/data/repository/DefaultAuthRepository.kt"
$mainActivityPath =
    "app/src/main/java/com/thesis/fursight/MainActivity.kt"

Assert-FileContains `
    -Path $sessionStorePath `
    -Patterns @(
        'class\s+SessionStore[\s\S]*?:\s*SessionManager',
        'AndroidKeyStore',
        'AES/GCM/NoPadding',
        'KEY_SIZE_BITS\s*=\s*256',
        'noBackupFilesDir',
        'AtomicFile',
        'removeLegacyPlaintextSessionState'
    ) `
    -Message "Encrypted no-backup session storage is incomplete."

Assert-FileContains `
    -Path $supabaseClientPath `
    -Patterns @(
        'autoLoadFromStorage\s*=\s*false',
        'autoSaveToStorage\s*=\s*true',
        'sessionManager\s*=\s*secureSessionStore',
        'codeVerifierCache\s*=\s*MemoryCodeVerifierCache\(\)'
    ) `
    -Message "Supabase Auth is not configured for the secure SessionStore."

$legacySessionPersistence = @(
    Get-ChildItem "app/src/main", "app/src/test" -Recurse -File -Filter "*.kt" |
        Select-String -Pattern @(
            'supabase_session_json',
            'serializeCurrentSession',
            'saveSession\(sessionJson',
            'preferencesDataStore\(name\s*=\s*"auth_store"'
        )
)
Assert-NoMatches `
    "Legacy plaintext session persistence remains." `
    $legacySessionPersistence

Assert-FileContains `
    -Path $authRepositoryPath `
    -Patterns @(
        'authDataSource\.signOut\(\)',
        'authDataSource\.clearLocalSession\(\)',
        'sessionStore\.deleteSession\(\)',
        'googleSignInManager\.signOut\(\)\.getOrThrow\(\)',
        'REMOTE_SIGN_OUT_TIMEOUT_MILLIS\s*=\s*3_000L',
    'SESSION_RESTORE_TIMEOUT_MILLIS\s*=\s*15_000L'
    ) `
    -Message "Offline-safe logout or bounded restoration is incomplete."

Assert-TextOrder `
    -Path $mainActivityPath `
    -EarlierPattern 'petsVm\.clearPets\(\)' `
    -LaterPattern 'authVm\.logout\s*(?:\(\)|\{)' `
    -Message "Pet cache must be cleared before logout."
Assert-TextOrder `
    -Path $mainActivityPath `
    -EarlierPattern 'logsVm\.clearLogs\(\)' `
    -LaterPattern 'authVm\.logout\s*(?:\(\)|\{)' `
    -Message "Log cache must be cleared before logout."
Assert-TextOrder `
    -Path $mainActivityPath `
    -EarlierPattern 'profileVm\.clearUserProfile\(\)' `
    -LaterPattern 'authVm\.logout\s*(?:\(\)|\{)' `
    -Message "Profile cache must be cleared before logout."

Assert-FileContains `
    -Path "app/src/main/AndroidManifest.xml" `
    -Patterns @(
        'android:allowBackup="false"',
        'android:dataExtractionRules="@xml/data_extraction_rules"',
        'android:fullBackupContent="@xml/backup_rules"'
    ) `
    -Message "Android backup controls are incomplete."

Assert-FileContains `
    -Path "docs/security/phase10c-android-session-backup-hardening.md" `
    -Patterns @('(?im)^## Baseline result:\s*passed\s*$') `
    -Message "The Phase 10C session and backup report is not marked passed."

$quotaMigrations = @(
    Get-ChildItem `
        "supabase/migrations" `
        -File `
        -Filter "*_create_ai_rate_limit.sql"
)

if ($quotaMigrations.Count -ne 1) {
    Write-Host `
        "`nExpected exactly one AI rate-limit creation migration; found $($quotaMigrations.Count)." `
        -ForegroundColor Red

    $quotaMigrations |
        ForEach-Object {
            Write-Host $_.FullName
        }

    throw "AI rate-limit migration validation failed."
}

$vetQuotaMigrations = @(
    Get-ChildItem `
        "supabase/migrations" `
        -File `
        -Filter "*_create_vet_search_rate_limit.sql"
)

if ($vetQuotaMigrations.Count -ne 1) {
    Write-Host `
        "`nExpected exactly one vet-search rate-limit creation migration; found $($vetQuotaMigrations.Count)." `
        -ForegroundColor Red

    $vetQuotaMigrations |
        ForEach-Object {
            Write-Host $_.FullName
        }

    throw "Vet-search rate-limit migration validation failed."
}

$notificationMigrations = @(
    Get-ChildItem `
        "supabase/migrations" `
        -File `
        -Filter "*_create_notifications_and_due_reminders.sql"
)

if ($notificationMigrations.Count -ne 1) {
    Write-Host `
        "`nExpected exactly one notification/reminder creation migration; found $($notificationMigrations.Count)." `
        -ForegroundColor Red

    $notificationMigrations |
        ForEach-Object {
            Write-Host $_.FullName
        }

    throw "Notification/reminder migration validation failed."
}



$pushDeliveryMigrations = @(
    Get-ChildItem `
        "supabase/migrations" `
        -File `
        -Filter "*_create_push_delivery.sql"
)

if ($pushDeliveryMigrations.Count -ne 1) {
    Write-Host `
        "`nExpected exactly one push-delivery creation migration; found $($pushDeliveryMigrations.Count)." `
        -ForegroundColor Red

    $pushDeliveryMigrations |
        ForEach-Object {
            Write-Host $_.FullName
        }

    throw "Push-delivery migration validation failed."
}

$LASTEXITCODE = 0
$trackedSensitiveFiles = @(
    & git ls-files -- `
        "local.properties" `
        "supabase/.temp/**" `
        ".kotlin/**" `
        "google-services.json" `
        "**/google-services.json"
)
$gitExitCode = $LASTEXITCODE

if ($gitExitCode -ne 0) {
    throw "git ls-files failed with exit code $gitExitCode."
}

if ($trackedSensitiveFiles.Count -gt 0) {
    $trackedSensitiveFiles |
        ForEach-Object {
            Write-Host $_
        }

    throw "Local or generated files are tracked by Git."
}

Invoke-Step "Edge Function formatting" {
    deno fmt --check `
        "supabase/functions/dispatch-push-notifications" `
        "supabase/functions/pet-care-chat" `
        "supabase/functions/vet-clinic-search"
}

Invoke-Step "Edge Function lint" {
    deno lint `
        "supabase/functions/dispatch-push-notifications" `
        "supabase/functions/pet-care-chat" `
        "supabase/functions/vet-clinic-search"
}

Invoke-Step "Push-dispatch type check" {
    deno check `
        --config "supabase/functions/dispatch-push-notifications/deno.json" `
        "supabase/functions/dispatch-push-notifications/index.ts"
}

Invoke-Step "Pet-care chat type check" {
    deno check `
        --config "supabase/functions/pet-care-chat/deno.json" `
        "supabase/functions/pet-care-chat/index.ts"
}

Invoke-Step "Veterinary-search type check" {
    deno check `
        --config "supabase/functions/vet-clinic-search/deno.json" `
        "supabase/functions/vet-clinic-search/index.ts"
}

Invoke-Step "Pet-care chat tests" {
    deno test `
        --config "supabase/functions/pet-care-chat/deno.json" `
        "supabase/functions/pet-care-chat"
}

Invoke-Step "Supabase database tests" {
    $databaseTestOutput = @(
        & supabase test db 2>&1
    )
    $databaseTestExitCode = $LASTEXITCODE
    $databaseTestOutput |
        ForEach-Object {
            Write-Host $_
        }
    $databaseTestText =
        $databaseTestOutput -join "`n"

    $databaseTestsReportedFailure =
        $databaseTestExitCode -ne 0 -or
        $databaseTestText -match
            '(?im)^\s*Result:\s+FAIL\s*$' -or
        $databaseTestText -match
            '(?im)^\s*Failed tests?:' -or
        $databaseTestText -match
            '(?im)^\s*Parse errors?:' -or
        $databaseTestText -match
            '(?im)error running container:\s*exit\s+[1-9][0-9]*'

    if ($databaseTestsReportedFailure) {
        throw (
            "Supabase database tests reported failures. " +
            "Run supabase db reset, rerun supabase test db, " +
            "and fix every failing assertion before continuing."
        )
    }
}

Invoke-Step "Supabase database lint" {
    supabase db lint `
        --local `
        --level error `
        --fail-on error
}

Invoke-Step "Gradle verification" {
    .\gradlew.bat `
        :app:compileDebugKotlin `
        :app:testDebugUnitTest `
        :app:lintDebug `
        :app:assembleRelease `
        --console=plain
}

if (-not $SkipConnectedTests) {
    Invoke-Step "Connected instrumentation tests" {
        .\gradlew.bat `
            :app:connectedDebugAndroidTest `
            --console=plain
    }
}

Write-Host "`nFinal verification passed." -ForegroundColor Green

