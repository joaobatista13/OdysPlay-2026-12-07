$ErrorActionPreference = 'Stop'

$envFile = Join-Path $PSScriptRoot '..\.env'
if (Test-Path -LiteralPath $envFile) {
    Get-Content -LiteralPath $envFile | ForEach-Object {
        if ($_ -match '^\s*([^#=]+)=(.*)$') {
            [System.Environment]::SetEnvironmentVariable($Matches[1].Trim(), $Matches[2], 'Process')
        }
    }
}

$wrapper = Join-Path $PSScriptRoot '..\mvnw.cmd'
& $wrapper @args
exit $LASTEXITCODE
