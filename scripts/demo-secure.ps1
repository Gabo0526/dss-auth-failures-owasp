[CmdletBinding()]
param(
    [string]$BaseUrl = 'http://localhost:8080'
)

. "$PSScriptRoot/http-demo-helpers.ps1"
Initialize-Utf8Console

Write-Section 'Demo de la versión secure - Gabriel Vásconez'
Write-Host "Base URL: $BaseUrl" -ForegroundColor Gray

Write-Section '1) Intentos con mensaje genérico'
Write-Host 'Esta fase usa usuarios distintos para no contaminar la demostración del bloqueo temporal.' -ForegroundColor Gray

$missingUser = Invoke-AuthLogin -BaseUrl $BaseUrl -Username 'usuario_falso' -Password 'cualquiercosa'
Show-Result -Label 'usuario_falso / cualquiercosa' -Result $missingUser

$validUserWrongPassword = Invoke-AuthLogin -BaseUrl $BaseUrl -Username 'bob' -Password 'incorrecta'
Show-Result -Label 'bob / incorrecta' -Result $validUserWrongPassword

Write-Host ''
Write-Host 'Interpretación:' -ForegroundColor Green
Write-Host '- Ambas respuestas deben ser iguales o equivalentes en contenido: "Credenciales inválidas".'
Write-Host '- Así no se puede saber si el usuario existe.'

Write-Section '2) Bloqueo temporal después de 5 fallos'
$attempts = @('mal1', 'mal2', 'mal3', 'mal4', 'mal5', 'mal6')

for ($i = 0; $i -lt $attempts.Count; $i++) {
    $password = $attempts[$i]
    $result = Invoke-AuthLogin -BaseUrl $BaseUrl -Username 'alice' -Password $password
    Show-Result -Label ("Intento {0} -> alice / {1}" -f ($i + 1), $password) -Result $result
}

Write-Host ''
Write-Host 'Interpretación:' -ForegroundColor Green
Write-Host '- Tras 5 fallos, el sistema debe bloquear temporalmente el login.'
Write-Host '- El usuario legítimo debe esperar antes de volver a intentar.'

Write-Section '3) Rate limiting'
Write-Host 'Se envían peticiones con usuarios distintos para no disparar el bloqueo por cuenta y dejar visible el rate limiting por IP...' -ForegroundColor Gray

$rateLimitUsers = @('rl01', 'rl02', 'rl03', 'rl04', 'rl05', 'rl06', 'rl07', 'rl08', 'rl09', 'rl10', 'rl11', 'rl12')

for ($i = 0; $i -lt $rateLimitUsers.Count; $i++) {
    $username = $rateLimitUsers[$i]
    $result = Invoke-AuthLogin -BaseUrl $BaseUrl -Username $username -Password 'otro-malo'
    Show-Result -Label ("Request {0} -> {1} / otro-malo" -f ($i + 1), $username) -Result $result
}

Write-Host ''
Write-Host 'Conclusión:' -ForegroundColor Green
Write-Host 'La versión secure responde con un mensaje genérico, bloquea intentos repetidos y frena automatización masiva.'


