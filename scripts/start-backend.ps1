[CmdletBinding()]
param(
    [ValidateSet('vulnerable', 'secure')]
    [string]$Profile = 'vulnerable',

    [int]$Port = 8080
)

$projectRoot = $PSScriptRoot | Split-Path -Parent
$mvnw = Join-Path $projectRoot 'mvnw.cmd'

if (-not (Test-Path $mvnw)) {
    throw "No se encontró mvnw.cmd en $projectRoot"
}

Write-Host "Iniciando backend..." -ForegroundColor Cyan
Write-Host "Perfil: $Profile" -ForegroundColor Cyan
Write-Host "Puerto:  $Port" -ForegroundColor Cyan
Write-Host ''
Write-Host 'Para detenerlo, usa Ctrl+C en esta misma terminal.' -ForegroundColor Yellow

& $mvnw "-Dspring-boot.run.profiles=$Profile" "-Dspring-boot.run.arguments=--server.port=$Port" spring-boot:run


