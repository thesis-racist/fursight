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

$requiredPaths = @(
    "AGENTS.md",
    ".agents/architecture.md",
    ".agents/conventions.md",
    "app/build.gradle.kts",
    "app/src/main/java",
    "app/src/main/java/com/thesis/fursight/feature/logs/data/remote/SupabaseLogDataSource.kt",
    "app/src/main/java/com/thesis/fursight/feature/logs/data/local/LogMemoryStore.kt",
    "gradlew.bat",
    "supabase/functions/pet-care-chat/index.ts",
    "supabase/functions/vet-clinic-search/index.ts",
    "supabase/functions/dispatch-push-notifications/index.ts",
    "supabase/migrations"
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

if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    throw "Git is not available on PATH."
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
