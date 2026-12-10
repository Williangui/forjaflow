$ErrorActionPreference = 'Stop'

$envFile = Join-Path $PSScriptRoot '.env'
if (-not (Test-Path $envFile)) {
    throw 'Missing .env. Copy .env.example to .env and configure the database and application credentials first.'
}

Get-Content $envFile | ForEach-Object {
    $line = $_.Trim()
    if (-not $line -or $line.StartsWith('#')) {
        return
    }

    $separator = $line.IndexOf('=')
    if ($separator -le 0) {
        throw "Invalid .env entry: $line"
    }

    $name = $line.Substring(0, $separator).Trim()
    $value = $line.Substring($separator + 1).Trim()
    if ($value.Length -ge 2 -and
        (($value.StartsWith('"') -and $value.EndsWith('"')) -or
         ($value.StartsWith("'") -and $value.EndsWith("'")))) {
        $value = $value.Substring(1, $value.Length - 2)
    }
    [Environment]::SetEnvironmentVariable($name, $value, 'Process')
}

foreach ($requiredName in @('DB_USERNAME', 'DB_PASSWORD', 'APP_ADMIN_USER', 'APP_ADMIN_PASSWORD', 'FORJAFLOW_JWT_SECRET')) {
    if (-not [Environment]::GetEnvironmentVariable($requiredName, 'Process')) {
        throw "Missing $requiredName in .env."
    }
}

if (-not $env:SPRING_DATASOURCE_URL) {
    $env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5432/forjaflow'
}

Push-Location $PSScriptRoot
try {
    & (Join-Path $PSScriptRoot 'mvnw.cmd') spring-boot:run
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
}
finally {
    Pop-Location
}
