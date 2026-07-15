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
    & $Action
    if ($LASTEXITCODE -ne 0) {
        throw "$Name failed with exit code $LASTEXITCODE"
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

$sourceFiles = Get-ChildItem "app/src/main/java" -Recurse -Filter "*.kt"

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

Assert-NoMatches "Possible hardcoded secret found." $hardcodedSecrets

$sensitiveLogs = $sourceFiles | Select-String -Pattern @(
    'Log\.[a-zA-Z]+\([^\n]*email',
    'Log\.[a-zA-Z]+\([^\n]*password',
    'Log\.[a-zA-Z]+\([^\n]*session',
    'println\(',
    'printStackTrace\('
)
Assert-NoMatches "Sensitive or ad-hoc logging found." $sensitiveLogs

$wildcardImports = $sourceFiles | Select-String -Pattern '^import .+\.\*$'
Assert-NoMatches "Wildcard imports found." $wildcardImports

$androidViewModelImports = Get-ChildItem `
    "app/src/main/java/com/thesis/fursight/feature" `
    -Recurse `
    -Filter "*ViewModel.kt" |
    Select-String -Pattern '^import android\.'
Assert-NoMatches "Android framework import found in a feature ViewModel." $androidViewModelImports

$domainSdkImports = Get-ChildItem `
    "app/src/main/java/com/thesis/fursight" `
    -Recurse `
    -Filter "*.kt" |
    Where-Object { $_.FullName -match '[\\/]domain[\\/]' } |
    Select-String -Pattern @(
        '^import android\.',
        '^import androidx\.',
        '^import io\.github\.jan\.supabase'
    )
Assert-NoMatches "Android or Supabase import found in a domain package." $domainSdkImports


$clientPhiConfiguration = @(
    Get-ChildItem "app/src" -Recurse -File
    Get-Item "app/build.gradle.kts"
) | Select-String -Pattern @(
    'BuildConfig\.PHI_',
    '"PHI_API_KEY"',
    '"PHI_BASE_URL"',
    '"PHI_MODEL"',
    'chat/completions'
)
Assert-NoMatches "Direct Phi provider configuration found in the Android client." $clientPhiConfiguration

$edgeFunctionPath =
    "supabase/functions/pet-care-chat/index.ts"

if (-not (Test-Path $edgeFunctionPath)) {
    throw "The authenticated pet-care-chat Edge Function is missing."
}

$quotaMigration = Get-ChildItem `
    "supabase/migrations" `
    -Filter "*_create_ai_rate_limit.sql"

if (-not $quotaMigration) {
    throw "The AI rate-limit migration is missing."
}

$trackedSensitiveFiles = git ls-files -- local.properties "supabase/.temp/**" ".kotlin/**"
if ($trackedSensitiveFiles) {
    $trackedSensitiveFiles | ForEach-Object { Write-Host $_ }
    throw "Local or generated files are tracked by Git."
}

Invoke-Step "Unit tests" {
    .\gradlew.bat :app:testDebugUnitTest --console=plain
}

Invoke-Step "Debug lint" {
    .\gradlew.bat :app:lintDebug --console=plain
}

Invoke-Step "Release assembly with R8" {
    .\gradlew.bat :app:assembleRelease --console=plain
}

if (-not $SkipConnectedTests) {
    Invoke-Step "Connected instrumentation tests" {
        .\gradlew.bat :app:connectedDebugAndroidTest --console=plain
    }
}

Write-Host "`nFinal verification passed." -ForegroundColor Green
