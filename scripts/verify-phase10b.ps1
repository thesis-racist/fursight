param(
    [switch]$SkipGradle
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $projectRoot

$expectedProjectRef = "ienbjgclixkfbjkzfeoo"
$actualProjectRef =
    (Get-Content ".\supabase\.temp\project-ref" -Raw).Trim()

if ($actualProjectRef -ne $expectedProjectRef) {
    throw "Linked project ref is '$actualProjectRef', expected '$expectedProjectRef'."
}

$config = Get-Content ".\supabase\config.toml" -Raw

$requiredConfigPatterns = @(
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
)

foreach ($pattern in $requiredConfigPatterns) {
    if ($config -notmatch $pattern) {
        throw "Missing Phase 10B config pattern: $pattern"
    }
}

$requiredPaths = @(
    ".\app\src\main\java\com\thesis\fursight\core\security\PasswordPolicy.kt",
    ".\app\src\test\java\com\thesis\fursight\core\security\PasswordPolicyTest.kt",
    ".\docs\security\phase10b-hosted-auth-hardening.md"
)

$missingPaths = $requiredPaths |
    Where-Object { -not (Test-Path $_) }

if ($missingPaths) {
    throw "Missing Phase 10B paths: $($missingPaths -join ', ')"
}

$passwordSources = @(
    ".\app\src\main\java\com\thesis\fursight\feature\auth\presentation\components\RegisterForm.kt",
    ".\app\src\main\java\com\thesis\fursight\feature\auth\presentation\components\ForgotPasswordResetForm.kt",
    ".\app\src\main\java\com\thesis\fursight\feature\users\presentation\components\PasswordEditorDialog.kt",
    ".\app\src\main\java\com\thesis\fursight\feature\auth\presentation\viewmodel\AuthViewModel.kt"
)

foreach ($source in $passwordSources) {
    $content = Get-Content $source -Raw
    if ($content -notmatch '\bPasswordPolicy\b') {
        throw "$source does not use the shared PasswordPolicy."
    }
}

$legacyPasswordMessages = Get-ChildItem ".\app\src" -Recurse -File -Filter "*.kt" |
    Select-String -Pattern 'at least 6 characters|length\s*>=\s*6|length\s*<\s*6'

if ($legacyPasswordMessages) {
    $legacyPasswordMessages | ForEach-Object { Write-Host $_ }
    throw "Legacy six-character password policy remains in Android source."
}

$phase10AReport =
    Get-Content ".\docs\security\phase10a-hosted-security-inventory.md" -Raw

if ($phase10AReport -notmatch '(?im)^## Baseline result:\s*passed\s*$') {
    throw "The Phase 10A report is not marked passed."
}

if (-not $SkipGradle) {
    & .\gradlew.bat `
        :app:compileDebugKotlin `
        :app:testDebugUnitTest `
        :app:lintDebug `
        --console=plain

    if ($LASTEXITCODE -ne 0) {
        throw "Phase 10B Gradle verification failed with exit code $LASTEXITCODE."
    }
}

Write-Host "`nPhase 10B repository verification passed." -ForegroundColor Green
