
$ErrorActionPreference = "Stop"

# Resolve project directories
$backendDir = Split-Path -Parent $PSScriptRoot
$projectRoot = Split-Path -Parent $backendDir
$envFile = Join-Path $projectRoot "config.env"
$logDir = Join-Path $projectRoot "logs"
$logFile = Join-Path $logDir "jkservice.log"

Write-Host "Starting JKServices development environment..." -ForegroundColor Cyan

# Validate environment file
if (-not (Test-Path $envFile)) {
    throw "Environment file not found: $envFile"
}

# Load environment variables
Get-Content $envFile | ForEach-Object {
    $line = $_.Trim()

    if ([string]::IsNullOrWhiteSpace($line) -or $line.StartsWith("#")) {
        return
    }

    if ($line -notmatch '^([A-Za-z_][A-Za-z0-9_]*)=(.*)$') {
        throw "Invalid environment variable declaration."
    }

    $name = $Matches[1]
    $value = $Matches[2].Trim()

    if ($value.StartsWith('"') -or $value.StartsWith("'")) {
        throw "Quoted values are not supported by this development loader."
    }

    [Environment]::SetEnvironmentVariable(
            $name,
            $value,
            [EnvironmentVariableTarget]::Process
    )
}

# Validate required environment variables
$requiredVariables = @(
    "DB_URL",
    "DB_USERNAME",
    "DB_PASSWORD",
    "JWT_SECRET"
)

foreach ($name in $requiredVariables) {
    $value = [Environment]::GetEnvironmentVariable(
            $name,
            [EnvironmentVariableTarget]::Process
    )

    if ([string]::IsNullOrWhiteSpace($value)) {
        throw "Required environment variable is missing: $name"
    }
}

# Activate development profile
$env:SPRING_PROFILES_ACTIVE = "dev"

# Explicit logging configuration
New-Item -ItemType Directory -Force -Path $logDir | Out-Null

$env:LOGGING_FILE_NAME = $logFile
$env:LOGGING_LEVEL_ROOT = "INFO"
$env:LOGGING_LEVEL_COM_JKSERVICE = "DEBUG"

Write-Host "Environment configuration loaded." -ForegroundColor Green
Write-Host "Active Spring profile: $env:SPRING_PROFILES_ACTIVE" -ForegroundColor Green
Write-Host "Log file: $logFile" -ForegroundColor Green

# Start backend from its own directory
Push-Location $backendDir

try {
    Write-Host "Starting Spring Boot using Maven..." -ForegroundColor Cyan

    mvn spring-boot:run

    if ($LASTEXITCODE -ne 0) {
        throw "Spring Boot startup failed. Maven exit code: $LASTEXITCODE"
    }
}
finally {
    Pop-Location
}
