$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$java = Join-Path $env:USERPROFILE '.jdks\openjdk-21.0.2\bin\java.exe'
if (!(Test-Path -LiteralPath $java)) { $java = (Get-Command java.exe).Source }
if (!$env:DB_USER) { $env:DB_USER = Read-Host 'MySQL username for campus_demo' }
if (!$env:DB_PASSWORD) {
    $secret = Read-Host 'MySQL password' -AsSecureString
    $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
}
$env:RUN_MIGRATIONS = 'false'
Write-Host 'After startup open http://127.0.0.1:8080/'
try { & $java -jar '.\campus-venue.jar' }
finally { Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue }
