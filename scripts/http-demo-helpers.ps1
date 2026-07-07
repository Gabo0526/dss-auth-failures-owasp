param()

try {
    Add-Type -AssemblyName System.Net.Http -ErrorAction Stop
}
catch {
    # En algunos hosts la carga ya viene hecha o no es necesaria; si falla, el script seguirá y mostrará el error real al usar HTTP.
}

function Initialize-Utf8Console {
    try {
        # Fuerza la consola de Windows PowerShell a UTF-8 para evitar caracteres corruptos.
        [Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
        $global:OutputEncoding = [Console]::OutputEncoding
        if ($IsWindows) {
            & chcp.com 65001 > $null
        }
    }
    catch {
        # Si el host no permite cambiar la codificación, el script sigue funcionando.
    }
}

function Invoke-AuthLogin {
    param(
        [Parameter(Mandatory = $true)]
        [string]$BaseUrl,

        [Parameter(Mandatory = $true)]
        [string]$Username,

        [Parameter(Mandatory = $true)]
        [string]$Password
    )

    $uri = "$BaseUrl/api/auth/login"
    $payload = @{ username = $Username; password = $Password } | ConvertTo-Json

    $httpClient = [System.Net.Http.HttpClient]::new()
    try {
        $request = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::Post, $uri)
        $request.Content = [System.Net.Http.StringContent]::new($payload, [System.Text.Encoding]::UTF8, 'application/json')

        $response = $httpClient.SendAsync($request).GetAwaiter().GetResult()
        $bodyText = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()

        if ([string]::IsNullOrWhiteSpace($bodyText)) {
            $bodyText = $response.ReasonPhrase
        }

        return [pscustomobject]@{
            StatusCode = [int]$response.StatusCode
            Body       = $bodyText.Trim()
        }
    }
    finally {
        $httpClient.Dispose()
    }
}

function Write-Section {
    param([Parameter(Mandatory = $true)][string]$Title)

    Write-Host ''
    Write-Host ('=' * 72) -ForegroundColor DarkGray
    Write-Host $Title -ForegroundColor Cyan
    Write-Host ('=' * 72) -ForegroundColor DarkGray
}

function Show-Result {
    param(
        [Parameter(Mandatory = $true)][string]$Label,
        [Parameter(Mandatory = $true)]$Result
    )

    Write-Host ("{0} -> HTTP {1} | {2}" -f $Label, $Result.StatusCode, $Result.Body) -ForegroundColor Yellow
}



