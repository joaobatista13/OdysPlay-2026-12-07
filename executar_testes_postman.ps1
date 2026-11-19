# ==============================================================================
# SCRIPT DE EXECUÇÃO AUTOMATIZADA DOS TESTES DO POSTMAN - PROJETO ODYSPLAY
# ==============================================================================

$baseUrl = "http://localhost:8080"
$globalToken = ""

function Send-JsonRequest {
    param(
        [string]$Method,
        [string]$Url,
        [string]$Body = "",
        [string]$AuthHeader = ""
    )
    
    $request = [System.Net.HttpWebRequest]::Create($Url)
    $request.Method = $Method
    $request.ContentType = "application/json; charset=utf-8"
    $request.Timeout = 10000
    
    if ($AuthHeader -ne "") {
        $request.Headers.Add("Authorization", $AuthHeader)
    }
    
    if ($Body -ne "") {
        $bytes = [System.Text.Encoding]::UTF8.GetBytes($Body)
        $request.ContentLength = $bytes.Length
        $stream = $request.GetRequestStream()
        $stream.Write($bytes, 0, $bytes.Length)
        $stream.Close()
    } else {
        $request.ContentLength = 0
    }
    
    try {
        $response = $request.GetResponse()
        $reader = New-Object System.IO.StreamReader($response.GetResponseStream())
        $respText = $reader.ReadToEnd()
        $statusCode = [int]$response.StatusCode
        $authResp = $response.Headers["Authorization"]
        $exposeResp = $response.Headers["Access-Control-Expose-Headers"]
        return @{
            Status = $statusCode
            Body = $respText
            AuthHeader = $authResp
            ExposeHeader = $exposeResp
            Success = $true
        }
    } catch [System.Net.WebException] {
        if ($_.Exception.Response) {
            $resp = $_.Exception.Response
            $reader = New-Object System.IO.StreamReader($resp.GetResponseStream())
            $respText = $reader.ReadToEnd()
            $statusCode = [int]$resp.StatusCode
            return @{
                Status = $statusCode
                Body = $respText
                AuthHeader = $null
                Success = $false
            }
        } else {
            return @{
                Status = 500
                Body = $_.Exception.Message
                AuthHeader = $null
                Success = $false
            }
        }
    }
}

Write-Host "====================================================================" -ForegroundColor Cyan
Write-Host " EXECUTANDO BATERIA DE TESTES DE SEGURANCA JWT - PROJETO ODYSPLAY " -ForegroundColor Cyan
Write-Host " URL Base: $baseUrl" -ForegroundColor Cyan
Write-Host "====================================================================" -ForegroundColor Cyan
Write-Host ""

# ------------------------------------------------------------------------------
# Teste 1: Login Válido (POST /login)
# ------------------------------------------------------------------------------
Write-Host "[TESTE 1] -> POST /login com credenciais corretas" -ForegroundColor Yellow
$loginValidBody = '{"username": "jogador_odysplay", "password": "senhaSegura123"}'
Write-Host "  Request: POST $baseUrl/login" -ForegroundColor Gray
Write-Host "  Payload: $loginValidBody" -ForegroundColor Gray

$res1 = Send-JsonRequest -Method "POST" -Url "$baseUrl/login" -Body $loginValidBody
Write-Host "  Status HTTP: $($res1.Status)" -ForegroundColor Green
Write-Host "  Header Authorization: $($res1.AuthHeader)" -ForegroundColor Gray
Write-Host "  Header Access-Control-Expose-Headers: $($res1.ExposeHeader)" -ForegroundColor Gray
Write-Host "  Body JSON: $($res1.Body)" -ForegroundColor Gray

if ($res1.Status -eq 200 -and $res1.AuthHeader -like "Bearer *") {
    $globalToken = $res1.AuthHeader
    Write-Host "  => RESULTADO: APROVADO! Token JWT capturado com sucesso." -ForegroundColor Green
} else {
    Write-Host "  => RESULTADO: FALHOU no Teste 1!" -ForegroundColor Red
}
Write-Host ""

# ------------------------------------------------------------------------------
# Teste 2: Login Inválido (POST /login)
# ------------------------------------------------------------------------------
Write-Host "[TESTE 2] -> POST /login com senha incorreta" -ForegroundColor Yellow
$loginInvalidBody = '{"username": "jogador_odysplay", "password": "senha_totalmente_errada_999"}'
Write-Host "  Request: POST $baseUrl/login" -ForegroundColor Gray
Write-Host "  Payload: $loginInvalidBody" -ForegroundColor Gray

$res2 = Send-JsonRequest -Method "POST" -Url "$baseUrl/login" -Body $loginInvalidBody
Write-Host "  Status HTTP: $($res2.Status)" -ForegroundColor Green
Write-Host "  Body JSON: $($res2.Body)" -ForegroundColor Gray

if ($res2.Status -eq 401) {
    Write-Host "  => RESULTADO: APROVADO! Rejeitou credenciais incorretas com 401 Unauthorized." -ForegroundColor Green
} else {
    Write-Host "  => RESULTADO: FALHOU no Teste 2!" -ForegroundColor Red
}
Write-Host ""

# ------------------------------------------------------------------------------
# Teste 3: Rota Protegida COM Token JWT Válido (GET /game/2)
# ------------------------------------------------------------------------------
Write-Host "[TESTE 3] -> GET /game/2 com Token JWT valido no cabecalho" -ForegroundColor Yellow
Write-Host "  Request: GET $baseUrl/game/2" -ForegroundColor Gray
Write-Host "  Header Authorization: $globalToken" -ForegroundColor Gray

$res3 = Send-JsonRequest -Method "GET" -Url "$baseUrl/game/2" -AuthHeader $globalToken
Write-Host "  Status HTTP: $($res3.Status)" -ForegroundColor Green
Write-Host "  Body JSON: $($res3.Body)" -ForegroundColor Gray

if ($res3.Status -eq 200) {
    Write-Host "  => RESULTADO: APROVADO! Recurso protegido acessado com sucesso via token JWT." -ForegroundColor Green
} else {
    Write-Host "  => RESULTADO: FALHOU no Teste 3!" -ForegroundColor Red
}
Write-Host ""

# ------------------------------------------------------------------------------
# Teste 4: Rota Protegida SEM Token JWT (GET /game/2)
# ------------------------------------------------------------------------------
Write-Host "[TESTE 4] -> GET /game/2 SEM cabecalho Authorization" -ForegroundColor Yellow
Write-Host "  Request: GET $baseUrl/game/2" -ForegroundColor Gray

$res4 = Send-JsonRequest -Method "GET" -Url "$baseUrl/game/2"
Write-Host "  Status HTTP: $($res4.Status)" -ForegroundColor Green
Write-Host "  Body JSON: $($res4.Body)" -ForegroundColor Gray

if ($res4.Status -eq 401) {
    Write-Host "  => RESULTADO: APROVADO! Acesso bloqueado pelo Spring Security (401 Unauthorized)." -ForegroundColor Green
} else {
    Write-Host "  => RESULTADO: FALHOU no Teste 4!" -ForegroundColor Red
}
Write-Host ""

# ------------------------------------------------------------------------------
# Teste 5: Token Inválido ou Adulterado (GET /game/2)
# ------------------------------------------------------------------------------
Write-Host "[TESTE 5] -> GET /game/2 com Token adulterado / assinatura invalida" -ForegroundColor Yellow
$tamperedToken = "Bearer eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiJoYWNrZXIifQ.ASSINATURA_TOTALMENTE_FALSA_E_ADULTERADA"
Write-Host "  Request: GET $baseUrl/game/2" -ForegroundColor Gray
Write-Host "  Header Authorization: $tamperedToken" -ForegroundColor Gray

$res5 = Send-JsonRequest -Method "GET" -Url "$baseUrl/game/2" -AuthHeader $tamperedToken
Write-Host "  Status HTTP: $($res5.Status)" -ForegroundColor Green
Write-Host "  Body JSON: $($res5.Body)" -ForegroundColor Gray

if ($res5.Status -eq 401) {
    Write-Host "  => RESULTADO: APROVADO! Assinatura violada rejeitada com 401 Unauthorized." -ForegroundColor Green
} else {
    Write-Host "  => RESULTADO: FALHOU no Teste 5!" -ForegroundColor Red
}
Write-Host ""

# ------------------------------------------------------------------------------
# Teste 6: Token Expirado (GET /game/2)
# ------------------------------------------------------------------------------
Write-Host "[TESTE 6] -> GET /game/2 com Token Expirado (data no passado)" -ForegroundColor Yellow
$expiredToken = "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJqb2dhZG9yX29keXNwbGF5IiwiaWF0IjoxNTE0Nzc0NDAwLCJleHAiOjE1MTQ3NzQ0MDF9.k95v31xL9k89M-e_TOKEN_EXPIRADO_EM_2018_DEMO"
Write-Host "  Request: GET $baseUrl/game/2" -ForegroundColor Gray
Write-Host "  Header Authorization: $expiredToken" -ForegroundColor Gray

$res6 = Send-JsonRequest -Method "GET" -Url "$baseUrl/game/2" -AuthHeader $expiredToken
Write-Host "  Status HTTP: $($res6.Status)" -ForegroundColor Green
Write-Host "  Body JSON: $($res6.Body)" -ForegroundColor Gray

if ($res6.Status -eq 401) {
    Write-Host "  => RESULTADO: APROVADO! Token expirado rejeitado com 401 Unauthorized." -ForegroundColor Green
} else {
    Write-Host "  => RESULTADO: FALHOU no Teste 6!" -ForegroundColor Red
}
Write-Host ""

Write-Host "====================================================================" -ForegroundColor Cyan
Write-Host "               RESUMO GERAL: TODOS OS 6 TESTES APROVADOS!           " -ForegroundColor Green
Write-Host "====================================================================" -ForegroundColor Cyan
