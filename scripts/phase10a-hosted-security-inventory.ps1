param(
    [string]$ProjectRef = "ienbjgclixkfbjkzfeoo",
    [string]$OutputDirectory = ""
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $projectRoot

$hadDatabasePassword = Test-Path Env:SUPABASE_DB_PASSWORD
$previousDatabasePassword = $env:SUPABASE_DB_PASSWORD
Remove-Item Env:SUPABASE_DB_PASSWORD -ErrorAction SilentlyContinue

try {
    if ([string]::IsNullOrWhiteSpace($OutputDirectory)) {
        $OutputDirectory = Join-Path $env:TEMP (
            "fursight-phase10a-" +
            (Get-Date -Format "yyyyMMdd-HHmmss")
        )
    }

    function Invoke-CapturedCommand {
        param(
            [string]$Name,
            [string]$Command,
            [string[]]$Arguments,
            [string]$OutputPath
        )

        Write-Host "`n=== $Name ===" -ForegroundColor Cyan
        $output = @(& $Command @Arguments 2>&1)
        $exitCode = $LASTEXITCODE
        $text = $output -join [Environment]::NewLine
        $output | ForEach-Object { Write-Host $_ }
        Set-Content -LiteralPath $OutputPath -Value $text -Encoding utf8

        if ($exitCode -ne 0) {
            throw "$Name failed with exit code $exitCode."
        }

        if (
            $text -match '(?im)^\s*Result:\s+FAIL\s*$' -or
            $text -match '(?im)^\s*Failed tests?:' -or
            $text -match '(?im)^\s*Parse errors?:' -or
            $text -match '(?im)\bNo plan found\b' -or
            $text -match '(?im)\bBad plan\b' -or
            $text -match '(?im)permission denied for schema' -or
            $text -match '(?im)error running container:\s*exit\s+[1-9][0-9]*'
        ) {
            throw "$Name reported test failures."
        }

        return $text
    }

    foreach ($requiredCommand in @("supabase", "docker")) {
        if (-not (Get-Command $requiredCommand -ErrorAction SilentlyContinue)) {
            throw "$requiredCommand is not available on PATH."
        }
    }

    $requiredPaths = @(
        ".\supabase\.temp\project-ref",
        ".\supabase\tests\phase10a_hosted_security_inventory.test.sql",
        ".\supabase\audits\phase10a_hosted_security_inventory.sql"
    )

    $missingPaths = @(
        $requiredPaths |
            Where-Object { -not (Test-Path -LiteralPath $_) }
    )

    if ($missingPaths) {
        throw "Missing Phase 10A paths: $($missingPaths -join ', ')"
    }

    $linkedProjectRef = (
        Get-Content ".\supabase\.temp\project-ref" -Raw
    ).Trim()

    if ($linkedProjectRef -ne $ProjectRef) {
        throw (
            "Linked project mismatch. Expected $ProjectRef but found " +
            "$linkedProjectRef."
        )
    }

    Write-Host (
        "Passwordless linked CLI flow enabled; no database password is used."
    ) -ForegroundColor DarkGray

    $hostedTestPath =
        ".\supabase\tests\phase10a_hosted_security_inventory.test.sql"
    $hostedTestContent =
        Get-Content -LiteralPath $hostedTestPath -Raw

    if (
        $hostedTestContent -match '(?i)create\s+extension' -or
        $hostedTestContent -match '(?i)\bextensions\.' -or
        $hostedTestContent -match '(?i)\bpgtap\b' -or
        $hostedTestContent -match '(?i)\bplan\s*\('
    ) {
        throw (
            "The hosted inventory test still depends on the pgTAP extension. " +
            "Use the plain-TAP hosted test."
        )
    }

    if ($hostedTestContent -notmatch "(?m)^select '1\.\.47';\s*$") {
        throw "Hosted inventory test is missing the TAP plan 1..47."
    }

    if ($hostedTestContent -notmatch "(?im)^\s*set\s+local\s+role\s+postgres\s*;\s*$") {
        throw (
            "Hosted inventory test must elevate the temporary CLI login " +
            "with SET LOCAL ROLE postgres before reading protected schemas."
        )
    }

    $roleElevationIndex = $hostedTestContent.IndexOf(
        "set local role postgres;",
        [System.StringComparison]::OrdinalIgnoreCase
    )
    $tapPlanIndex = $hostedTestContent.IndexOf(
        "select '1..47';",
        [System.StringComparison]::OrdinalIgnoreCase
    )

    if (
        $roleElevationIndex -lt 0 -or
        $tapPlanIndex -lt 0 -or
        $roleElevationIndex -gt $tapPlanIndex
    ) {
        throw "SET LOCAL ROLE postgres must appear before the TAP plan."
    }

    $testNumbers = @(
        [regex]::Matches(
            $hostedTestContent,
            '(?im)^\s*select\s+(\d+)\s+as\s+test_number\s*,'
        ) |
            ForEach-Object { [int]$_.Groups[1].Value }
    )

    if ($testNumbers.Count -ne 47) {
        throw (
            "Expected 47 plain-TAP assertions, found " +
            "$($testNumbers.Count)."
        )
    }

    $expectedTestNumbers = 1..47
    if (Compare-Object $expectedTestNumbers $testNumbers) {
        throw "Hosted inventory test numbers must be exactly 1 through 47."
    }

    if (
        $hostedTestContent -match '(?im)^\s*(insert|update|delete|alter|drop|grant|revoke|truncate)\b'
    ) {
        throw "Hosted inventory test contains a write statement."
    }

    Write-Host "`n=== Docker preflight ===" -ForegroundColor Cyan
    $dockerInfoOutput = @(
        & docker info --format "{{.OSType}}" 2>&1
    )
    $dockerInfoExitCode = $LASTEXITCODE
    $dockerOsType = ($dockerInfoOutput -join "").Trim()

    if ($dockerInfoExitCode -ne 0) {
        $dockerMessage = $dockerInfoOutput -join [Environment]::NewLine
        throw "Docker is unavailable: $dockerMessage"
    }

    if ($dockerOsType -ne "linux") {
        throw (
            "Supabase pg_prove requires Docker's Linux engine. Found: " +
            "$dockerOsType"
        )
    }

    Write-Host "Docker Linux engine verified."

    New-Item -ItemType Directory -Path $OutputDirectory -Force |
        Out-Null

    $migrationOutput = Invoke-CapturedCommand `
        -Name "Linked migration inventory" `
        -Command "supabase" `
        -Arguments @("migration", "list", "--linked") `
        -OutputPath (Join-Path $OutputDirectory "migration-list.txt")

    $expectedMigrations = @(
        "2025040301",
        "2025040401",
        "2025041301",
        "2026071401",
        "2026071402",
        "2026071501",
        "2026071502",
        "2026071503",
        "2026071504",
        "2026071505",
        "2026071506",
        "2026071507",
        "2026071508",
        "2026072301",
        "20260723023225",
        "20260723030000",
        "20260723040000",
        "20260723040001",
        "20260723050000",
        "20260723060000"
    )

    foreach ($version in $expectedMigrations) {
        $escapedVersion = [regex]::Escape($version)
        $appliedPattern =
            "(?m)^\s*\x60?$escapedVersion\x60?\s*[│|]\s*\x60?$escapedVersion\x60?\s*[│|]"

        if ($migrationOutput -notmatch $appliedPattern) {
            throw "Migration $version is not applied locally and remotely."
        }
    }

    $functionOutput = Invoke-CapturedCommand `
        -Name "Hosted Edge Function inventory" `
        -Command "supabase" `
        -Arguments @("functions", "list", "--project-ref", $ProjectRef) `
        -OutputPath (Join-Path $OutputDirectory "functions-list.txt")

    foreach ($requiredFunction in @(
        "pet-care-chat",
        "vet-clinic-search",
        "dispatch-push-notifications"
    )) {
        if ($functionOutput -notmatch [regex]::Escape($requiredFunction)) {
            throw "Hosted Edge Function $requiredFunction is missing."
        }
    }

    if ($functionOutput -match "check-user-identity") {
        throw "Removed check-user-identity Edge Function is still deployed."
    }

    $secretOutput = Invoke-CapturedCommand `
        -Name "Hosted Edge Function secret-name inventory" `
        -Command "supabase" `
        -Arguments @("secrets", "list", "--project-ref", $ProjectRef) `
        -OutputPath (Join-Path $OutputDirectory "secrets-list.txt")

    foreach ($requiredSecret in @(
        "PHI_API_KEY",
        "GOOGLE_PLACES_API_KEY",
        "PUSH_DISPATCH_SECRET",
        "FIREBASE_SERVICE_ACCOUNT_JSON"
    )) {
        if ($secretOutput -notmatch [regex]::Escape($requiredSecret)) {
            throw "Required hosted secret $requiredSecret is missing."
        }
    }

    Invoke-CapturedCommand `
        -Name "Linked hosted security TAP inventory" `
        -Command "supabase" `
        -Arguments @(
            "test",
            "db",
            ".\supabase\tests\phase10a_hosted_security_inventory.test.sql",
            "--linked"
        ) `
        -OutputPath (Join-Path $OutputDirectory "hosted-security-tests.txt") |
        Out-Null

    Invoke-CapturedCommand `
        -Name "Linked database lint" `
        -Command "supabase" `
        -Arguments @(
            "db",
            "lint",
            "--linked",
            "--level",
            "error",
            "--fail-on",
            "error"
        ) `
        -OutputPath (Join-Path $OutputDirectory "database-lint.txt") |
        Out-Null

    $inspectDirectory = Join-Path $OutputDirectory "database-inspect"
    New-Item -ItemType Directory -Path $inspectDirectory -Force |
        Out-Null

    Invoke-CapturedCommand `
        -Name "Linked database inspection report" `
        -Command "supabase" `
        -Arguments @(
            "inspect",
            "report",
            "--linked",
            "--output-dir",
            $inspectDirectory
        ) `
        -OutputPath (Join-Path $OutputDirectory "inspect-report.txt") |
        Out-Null

    $summary = @(
        "Phase 10A hosted security inventory passed.",
        "Project ref: $ProjectRef",
        "Generated at: $((Get-Date).ToString('o'))",
        "Output directory: $OutputDirectory",
        "The linked test emitted standard TAP directly and did not require database-password or extensions-schema access.",
        "Run the read-only SQL in supabase/audits/phase10a_hosted_security_inventory.sql through the Supabase SQL Editor and archive its JSON result separately."
    )

    Set-Content `
        -LiteralPath (Join-Path $OutputDirectory "summary.txt") `
        -Value $summary `
        -Encoding utf8

    Write-Host "`nPhase 10A hosted security inventory passed." `
        -ForegroundColor Green
    Write-Host "Artifacts: $OutputDirectory"
}
finally {
    if ($hadDatabasePassword) {
        $env:SUPABASE_DB_PASSWORD = $previousDatabasePassword
    }
    else {
        Remove-Item Env:SUPABASE_DB_PASSWORD -ErrorAction SilentlyContinue
    }

    Remove-Variable previousDatabasePassword -ErrorAction SilentlyContinue
}
