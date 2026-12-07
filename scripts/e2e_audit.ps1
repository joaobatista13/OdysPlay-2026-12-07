$ErrorActionPreference = 'Stop'
$base = if ($env:ODYSPLAY_BASE_URL) { $env:ODYSPLAY_BASE_URL } else { 'http://localhost:8080' }

$results = New-Object System.Collections.Generic.List[object]

function Record-Result($name, $requestLine, $expected, $actual, $ok, $errMsg = '') {
    $results.Add([pscustomobject]@{
        Teste     = $name
        Requisicao = $requestLine
        HTTP      = $actual
        Esperado  = $expected
        Situacao  = if ($ok) { 'APROVADO' } else { 'REPROVADO' }
        Erro      = $errMsg
    })
    if (-not $ok) {
        throw "FALHA [$name] ($requestLine): esperado=$expected, obtido=$actual. $errMsg"
    }
}

# Aguarda servidor pronto (max 30s)
$ready = $false
for ($i = 0; $i -lt 30; $i++) {
    try {
        $r = Invoke-WebRequest -Uri "$base/index.html" -UseBasicParsing -TimeoutSec 2
        if ($r.StatusCode -eq 200) { $ready = $true; break }
    } catch {}
    Start-Sleep -Seconds 1
}
if (-not $ready) { throw "Servidor nao respondeu em $base" }

function Req($method, $path, $token = $null, $body = $null, $rawContentType = 'application/json; charset=utf-8') {
    $headers = @{}
    if ($token) { $headers['Authorization'] = "Bearer $token" }
    $params = @{ Uri = "$base$path"; Method = $method; Headers = $headers; UseBasicParsing = $true }
    if ($null -ne $body) {
        $params['ContentType'] = $rawContentType
        if ($body -is [string]) {
            $params['Body'] = ([System.Text.Encoding]::UTF8.GetBytes($body))
        } else {
            $params['Body'] = ([System.Text.Encoding]::UTF8.GetBytes(($body | ConvertTo-Json -Depth 10)))
        }
    }
    try {
        $resp = Invoke-WebRequest @params
        $json = $null
        if ($resp.Content) {
            try { $json = $resp.Content | ConvertFrom-Json } catch { $json = $resp.Content }
        }
        return @{ Status = [int]$resp.StatusCode; Body = $json }
    } catch [System.Net.WebException] {
        $r = $_.Exception.Response
        if (-not $r) { throw }
        $sr = New-Object System.IO.StreamReader($r.GetResponseStream())
        $txt = $sr.ReadToEnd()
        $json = $null
        try { $json = $txt | ConvertFrom-Json } catch { $json = $txt }
        return @{ Status = [int]$r.StatusCode; Body = $json }
    }
}

# 0. Frontend static pages check
$pages = @(
    'index.html','login.html','signup.html','home.html','post.html','noticias.html',
    'comunidades.html','comunidade.html','gamejams.html','gamejam.html','ofertas.html',
    'recomendados.html','favoritos.html','notificacoes.html','perfil.html','dashboard.html',
    'js/api.js','js/layout.js','css/odysplay.css'
)
foreach ($p in $pages) {
    $res = Req 'GET' "/$p"
    Record-Result "Frontend $p" "GET /$p" 200 $res.Status ($res.Status -eq 200)
}

$sfx = [guid]::NewGuid().ToString().Substring(0,8)
$cnpj = "61.234." + (Get-Random -Minimum 100 -Maximum 999) + "/0001-77"

# 1. Autenticacao: Cadastro Gamer, Dev, Empresa
$gReg = Req 'POST' '/auth/register' $null @{
    tipoPerfil = 'USER'; nome = "Gamer E2E $sfx"; username = "ge2e_$sfx";
    email = "ge2e_$sfx@odysplay.com"; password = 'senhaForte123'; biografia = 'Bio gamer'
}
Record-Result 'Cadastro Gamer' 'POST /auth/register (USER)' 201 $gReg.Status ($gReg.Status -eq 201 -and $gReg.Body.activeProfile -eq 'USER')
$gamerId = $gReg.Body.user.id

$dReg = Req 'POST' '/auth/register' $null @{
    tipoPerfil = 'DEV'; nome = "Dev E2E $sfx"; username = "de2e_$sfx";
    email = "de2e_$sfx@odysplay.com"; password = 'senhaForte123';
    especialidade = 'Godot'; dataNascimento = '1997-07-07'
}
Record-Result 'Cadastro Dev' 'POST /auth/register (DEV)' 201 $dReg.Status ($dReg.Status -eq 201 -and $dReg.Body.activeProfile -eq 'DEV')
$devUserId = $dReg.Body.user.id
$devId = $dReg.Body.dev.id

$eReg = Req 'POST' '/auth/register' $null @{
    tipoPerfil = 'EMPRESA'; nome = "Emp E2E $sfx"; username = "ee2e_$sfx";
    email = "ee2e_$sfx@odysplay.com"; password = 'senhaForte123';
    nomeEmpresa = "Studio E2E $sfx"; cnpj = $cnpj; setor = 'Indie'
}
Record-Result 'Cadastro Empresa' 'POST /auth/register (EMPRESA)' 201 $eReg.Status ($eReg.Status -eq 201 -and $eReg.Body.activeProfile -eq 'EMPRESA')
$empUserId = $eReg.Body.user.id
$empId = $eReg.Body.empresa.id

# Login dos 3 perfis + /auth/me + token invalido/expirado + logout
$gLogin = Req 'POST' '/login' $null @{ username = "ge2e_$sfx"; password = 'senhaForte123'; profile = 'USER' }
Record-Result 'Login Gamer' 'POST /login (USER)' 200 $gLogin.Status ($gLogin.Status -eq 200 -and [bool]$gLogin.Body.token)
$gTok = $gLogin.Body.token

$dLogin = Req 'POST' '/login' $null @{ username = "de2e_$sfx"; password = 'senhaForte123'; profile = 'DEV' }
Record-Result 'Login Dev' 'POST /login (DEV)' 200 $dLogin.Status ($dLogin.Status -eq 200 -and [bool]$dLogin.Body.token)
$dTok = $dLogin.Body.token

$eLogin = Req 'POST' '/login' $null @{ username = "ee2e_$sfx"; password = 'senhaForte123'; profile = 'EMPRESA' }
Record-Result 'Login Empresa' 'POST /login (EMPRESA)' 200 $eLogin.Status ($eLogin.Status -eq 200 -and [bool]$eLogin.Body.token)
$eTok = $eLogin.Body.token

$meRes = Req 'GET' '/auth/me' $gTok
Record-Result 'Sessao protegida /auth/me' 'GET /auth/me' 200 $meRes.Status ($meRes.Status -eq 200 -and $meRes.Body.user.username -eq "ge2e_$sfx")

$badTok = Req 'GET' '/auth/me' 'token.invalido.assinatura'
Record-Result 'Token JWT invalido' 'GET /auth/me (token invalido)' 401 $badTok.Status ($badTok.Status -eq 401)

$expJwt = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJnZTJlIiwiaWF0IjoxNTE0Nzc0NDAwLCJleHAiOjE1MTQ3NzQ0MDF9.assinatura_expirada'
$expRes = Req 'GET' '/auth/me' $expJwt
Record-Result 'Token JWT expirado' 'GET /auth/me (token expirado)' 401 $expRes.Status ($expRes.Status -eq 401)

$logoutRes = Req 'POST' '/auth/logout' $gTok
Record-Result 'Logout' 'POST /auth/logout' 200 $logoutRes.Status ($logoutRes.Status -eq 200)

# 2. Publicacoes & Noticias & Favoritos & Comentarios
$postRes = Req 'POST' '/noticia' $gTok @{ titulo = "Post E2E $sfx"; conteudo = "Conteudo Godot E2E"; categoria = 'POSTAGEM' }
Record-Result 'Criar publicacao' 'POST /noticia' 201 $postRes.Status ($postRes.Status -eq 201)
$postId = $postRes.Body.id

$listPosts = Req 'GET' '/noticia' $gTok
Record-Result 'Listar publicacoes' 'GET /noticia' 200 $listPosts.Status ($listPosts.Status -eq 200 -and @($listPosts.Body | Where-Object { $_.id -eq $postId }).Count -eq 1)

$detailPost = Req 'GET' "/noticia/$postId" $gTok
Record-Result 'Detalhes publicacao' "GET /noticia/$postId" 200 $detailPost.Status ($detailPost.Status -eq 200 -and $detailPost.Body.titulo -eq "Post E2E $sfx")

$editPost = Req 'PUT' "/noticia/$postId" $gTok @{ titulo = "Post E2E Editado $sfx" }
Record-Result 'Editar publicacao' "PUT /noticia/$postId" 204 $editPost.Status ($editPost.Status -eq 204)

$likeRes = Req 'POST' "/noticia/$postId/curtir" $dTok
Record-Result 'Curtir publicacao' "POST /noticia/$postId/curtir" 200 $likeRes.Status ($likeRes.Status -eq 200 -and $likeRes.Body.curtidaPeloUsuario -eq $true)

$favRes = Req 'GET' '/noticia/favoritos' $dTok
Record-Result 'Listar favoritos' 'GET /noticia/favoritos' 200 $favRes.Status ($favRes.Status -eq 200 -and @($favRes.Body | Where-Object { $_.id -eq $postId }).Count -eq 1)

$unlikeRes = Req 'POST' "/noticia/$postId/curtir" $dTok
Record-Result 'Remover curtida' "POST /noticia/$postId/curtir (toggle)" 200 $unlikeRes.Status ($unlikeRes.Status -eq 200 -and $unlikeRes.Body.curtidaPeloUsuario -eq $false)

$comAdd = Req 'POST' "/noticia/$postId/comentarios" $dTok @{ conteudo = 'Comentario E2E!' }
Record-Result 'Comentar publicacao' "POST /noticia/$postId/comentarios" 201 $comAdd.Status ($comAdd.Status -eq 201)
$commentId = $comAdd.Body.id

$comList = Req 'GET' "/noticia/$postId/comentarios" $gTok
Record-Result 'Listar comentarios' "GET /noticia/$postId/comentarios" 200 $comList.Status ($comList.Status -eq 200 -and @($comList.Body | Where-Object { $_.id -eq $commentId }).Count -eq 1)

$recRes = Req 'GET' '/noticia/recomendados' $dTok
Record-Result 'Recomendacoes' 'GET /noticia/recomendados' 200 $recRes.Status ($recRes.Status -eq 200)

# 3. Comunidades
$commRes = Req 'POST' '/comunidade' $gTok @{ nome = "ComE2E $sfx"; descricao = 'Desc E2E'; regras = 'Regras'; topicoPrincipal = 'Godot' }
Record-Result 'Criar comunidade' 'POST /comunidade' 201 $commRes.Status ($commRes.Status -eq 201)
$commId = $commRes.Body.id

$commList = Req 'GET' '/comunidade' $gTok
Record-Result 'Listar comunidades' 'GET /comunidade' 200 $commList.Status ($commList.Status -eq 200 -and @($commList.Body | Where-Object { $_.id -eq $commId }).Count -eq 1)

$commDetail = Req 'GET' "/comunidade/$commId" $gTok
Record-Result 'Detalhes comunidade' "GET /comunidade/$commId" 200 $commDetail.Status ($commDetail.Status -eq 200)

$commJoin = Req 'POST' "/comunidade/$commId/entrar" $dTok
Record-Result 'Inscrever em comunidade' "POST /comunidade/$commId/entrar" 200 $commJoin.Status ($commJoin.Status -eq 200 -and $commJoin.Body.membro -eq $true)

$commMembers = Req 'GET' "/comunidade/$commId/membros" $gTok
Record-Result 'Participantes comunidade' "GET /comunidade/$commId/membros" 200 $commMembers.Status ($commMembers.Status -eq 200 -and @($commMembers.Body).Count -eq 2)

$commLeave = Req 'DELETE' "/comunidade/$commId/sair" $dTok
Record-Result 'Sair da comunidade' "DELETE /comunidade/$commId/sair" 200 $commLeave.Status ($commLeave.Status -eq 200 -and $commLeave.Body.membro -eq $false)

$commEditForbidden = Req 'PUT' "/comunidade/$commId" $dTok @{ topicoPrincipal = 'Hack' }
Record-Result 'Permissao edicao comunidade' "PUT /comunidade/$commId (nao dono)" 403 $commEditForbidden.Status ($commEditForbidden.Status -eq 403)

# 4. Game Jams
$jamRes = Req 'POST' '/game' $eTok @{
    nomeGameJam = "Jam E2E $sfx"; tema = 'Cyberpunk'; regras = 'Regras E2E';
    descricaoGameJam = 'Desc E2E'; premios = 'R$ 5000'; maxParticipantes = 10;
    dataLimiteInscricao = '2027-12-01'; dataResultado = '2027-12-10'
}
Record-Result 'Criar Game Jam (Empresa)' 'POST /game' 201 $jamRes.Status ($jamRes.Status -eq 201)
$jamId = $jamRes.Body.id

$jamGet = Req 'GET' "/game/$jamId" $dTok
Record-Result 'Consultar Game Jam' "GET /game/$jamId" 200 $jamGet.Status ($jamGet.Status -eq 200)

$jamInsc = Req 'POST' "/game/$jamId/inscrever" $dTok @{ nomeProjeto = 'NeonE2E'; observacao = 'Solo' }
Record-Result 'Inscrever Dev em Game Jam' "POST /game/$jamId/inscrever" 201 $jamInsc.Status ($jamInsc.Status -eq 201)

$jamListInsc = Req 'GET' "/game/$jamId/inscricoes" $eTok
Record-Result 'Verificar inscricao Game Jam' "GET /game/$jamId/inscricoes" 200 $jamListInsc.Status ($jamListInsc.Status -eq 200 -and @($jamListInsc.Body | Where-Object { $_.idDev -eq $devId }).Count -eq 1)

$jamDup = Req 'POST' "/game/$jamId/inscrever" $dTok @{ nomeProjeto = 'NeonE2E' }
Record-Result 'Impedir inscricao duplicada Jam' "POST /game/$jamId/inscrever (dup)" 409 $jamDup.Status ($jamDup.Status -eq 409)

$jamGamerForbidden = Req 'POST' "/game/$jamId/inscrever" $gTok @{ nomeProjeto = 'No' }
Record-Result 'Impedir Gamer em Game Jam' "POST /game/$jamId/inscrever (USER)" 403 $jamGamerForbidden.Status ($jamGamerForbidden.Status -eq 403)

# 5. Vagas de emprego & Candidaturas
$jobRes = Req 'POST' '/oferta' $eTok @{
    titulo = "Dev Godot E2E $sfx"; descricao = 'Vaga 2D'; requisitos = 'Godot 4';
    tipoContrato = 'PJ'; modalidade = 'Remoto'; nivel = 'Pleno'; salario = 'R$ 7000'
}
Record-Result 'Criar Vaga (Empresa)' 'POST /oferta' 201 $jobRes.Status ($jobRes.Status -eq 201)
$jobId = $jobRes.Body.id

$jobsList = Req 'GET' '/oferta?nivel=Pleno&modalidade=Remoto' $dTok
Record-Result 'Consultar Vagas' 'GET /oferta?nivel=Pleno&modalidade=Remoto' 200 $jobsList.Status ($jobsList.Status -eq 200 -and @($jobsList.Body | Where-Object { $_.id -eq $jobId }).Count -eq 1)

$candRes = Req 'POST' "/oferta/$jobId/candidatar" $dTok @{ mensagem = 'Tenho interesse!' }
Record-Result 'Candidatura Dev' "POST /oferta/$jobId/candidatar" 201 $candRes.Status ($candRes.Status -eq 201)
$candId = $candRes.Body.id

$candsList = Req 'GET' "/oferta/$jobId/candidaturas" $eTok
Record-Result 'Verificar Candidatura' "GET /oferta/$jobId/candidaturas" 200 $candsList.Status ($candsList.Status -eq 200 -and @($candsList.Body | Where-Object { $_.id -eq $candId }).Count -eq 1)

$candDup = Req 'POST' "/oferta/$jobId/candidatar" $dTok @{ mensagem = 'Dup' }
Record-Result 'Impedir candidatura duplicada' "POST /oferta/$jobId/candidatar (dup)" 409 $candDup.Status ($candDup.Status -eq 409)

$candUpd = Req 'PATCH' "/oferta/candidatura/$candId/status" $eTok @{ status = 'ACEITA' }
Record-Result 'Atualizar status candidatura' "PATCH /oferta/candidatura/$candId/status" 200 $candUpd.Status ($candUpd.Status -eq 200 -and $candUpd.Body.status -eq 'ACEITA')

$candGamer = Req 'POST' "/oferta/$jobId/candidatar" $gTok @{ mensagem = 'No' }
Record-Result 'Impedir Gamer em vaga' "POST /oferta/$jobId/candidatar (USER)" 403 $candGamer.Status ($candGamer.Status -eq 403)

# 6. Notificacoes
$notifs = Req 'GET' '/notificacao' $dTok
Record-Result 'Consultar notificacoes Dev' 'GET /notificacao' 200 $notifs.Status ($notifs.Status -eq 200 -and $notifs.Body.naoLidasCount -ge 1)

$firstNotifId = $notifs.Body.notificacoes[0].id
$readOne = Req 'PATCH' "/notificacao/$firstNotifId/lida" $dTok
Record-Result 'Marcar notificacao como lida' "PATCH /notificacao/$firstNotifId/lida" 200 $readOne.Status ($readOne.Status -eq 200 -and $readOne.Body.lida -eq $true)

$readAll = Req 'PATCH' '/notificacao/ler-todas' $dTok
Record-Result 'Marcar todas como lidas' 'PATCH /notificacao/ler-todas' 200 $readAll.Status ($readAll.Status -eq 200)

# 7. Perfis: Consultar, Atualizar e Alternar
$getGamer = Req 'GET' "/user/$gamerId" $gTok
Record-Result 'Consultar Gamer' "GET /user/$gamerId" 200 $getGamer.Status ($getGamer.Status -eq 200)

$updGamer = Req 'PUT' "/user/$gamerId" $gTok @{ biografia = 'Bio gamer atualizada' }
Record-Result 'Atualizar Gamer' "PUT /user/$gamerId" 204 $updGamer.Status ($updGamer.Status -eq 204)

$getDev = Req 'GET' "/dev/$devId" $dTok
Record-Result 'Consultar Dev' "GET /dev/$devId" 200 $getDev.Status ($getDev.Status -eq 200)

$updDev = Req 'PUT' "/dev/$devId" $dTok @{ status = 'FREELANCER'; biografia = 'Dev indie E2E' }
Record-Result 'Atualizar Dev' "PUT /dev/$devId" 204 $updDev.Status ($updDev.Status -eq 204)

$projRes = Req 'POST' '/projeto' $dTok @{ nomeJogo = "Jogo E2E $sfx"; sinopse = 'Sinopse'; generos = 'RPG'; tags = '#indie' }
Record-Result 'Criar Projeto Dev' 'POST /projeto' 201 $projRes.Status ($projRes.Status -eq 201)

$getEmp = Req 'GET' "/empresa/$empId" $eTok
Record-Result 'Consultar Empresa' "GET /empresa/$empId" 200 $getEmp.Status ($getEmp.Status -eq 200)

$updEmp = Req 'PUT' "/empresa/$empId" $eTok @{ setor = 'Indie Publisher' }
Record-Result 'Atualizar Empresa' "PUT /empresa/$empId" 204 $updEmp.Status ($updEmp.Status -eq 204)

$swUser = Req 'POST' '/auth/switch-profile' $dTok @{ profile = 'USER' }
Record-Result 'Alternar perfil Dev -> Gamer' 'POST /auth/switch-profile (USER)' 200 $swUser.Status ($swUser.Status -eq 200 -and $swUser.Body.activeProfile -eq 'USER')
$dScopedGamerTok = $swUser.Body.token

$swDev = Req 'POST' '/auth/switch-profile' $dScopedGamerTok @{ profile = 'DEV' }
Record-Result 'Alternar perfil Gamer -> Dev' 'POST /auth/switch-profile (DEV)' 200 $swDev.Status ($swDev.Status -eq 200 -and $swDev.Body.activeProfile -eq 'DEV')

# 8. Matriz de Seguranca
$gamerProj = Req 'POST' '/projeto' $gTok @{ nomeJogo='X'; sinopse='S'; generos='G' }
Record-Result 'Seguranca: Gamer -> Projeto Dev' 'POST /projeto (USER)' 403 $gamerProj.Status ($gamerProj.Status -eq 403)

$gamerJob = Req 'POST' '/oferta' $gTok @{ titulo='X'; descricao='D'; tipoContrato='PJ'; modalidade='Remoto'; nivel='Pleno' }
Record-Result 'Seguranca: Gamer -> Vaga Empresa' 'POST /oferta (USER)' 403 $gamerJob.Status ($gamerJob.Status -eq 403)

$devJam = Req 'POST' '/game' $dTok @{ nomeGameJam='X'; tema='T'; regras='R'; descricaoGameJam='D' }
Record-Result 'Seguranca: Dev -> Game Jam Empresa' 'POST /game (DEV)' 403 $devJam.Status ($devJam.Status -eq 403)

$empApply = Req 'POST' "/oferta/$jobId/candidatar" $eTok
Record-Result 'Seguranca: Empresa -> Candidatura Dev (sem body)' "POST /oferta/$jobId/candidatar (EMPRESA)" 403 $empApply.Status ($empApply.Status -eq 403)

$otherUserRead = Req 'GET' "/user/$gamerId" $dTok
Record-Result 'Seguranca: Ler conta de outro usuario' "GET /user/$gamerId (terceiro)" 403 $otherUserRead.Status ($otherUserRead.Status -eq 403)

$otherPostEdit = Req 'PUT' "/noticia/$postId" $dTok @{ titulo='Hack' }
Record-Result 'Seguranca: Editar post de terceiro' "PUT /noticia/$postId (terceiro)" 403 $otherPostEdit.Status ($otherPostEdit.Status -eq 403)

$otherPostDel = Req 'DELETE' "/noticia/$postId" $eTok
Record-Result 'Seguranca: Excluir post de terceiro' "DELETE /noticia/$postId (terceiro)" 403 $otherPostDel.Status ($otherPostDel.Status -eq 403)

# 9. Limpeza de contas de teste
$delG = Req 'DELETE' "/user/$gamerId" $gTok
$delD = Req 'DELETE' "/user/$devUserId" $dTok
$delE = Req 'DELETE' "/user/$empUserId" $eTok
Record-Result 'Limpeza conta Gamer' "DELETE /user/$gamerId" 204 $delG.Status ($delG.Status -eq 204)
Record-Result 'Limpeza conta Dev' "DELETE /user/$devUserId" 204 $delD.Status ($delD.Status -eq 204)
Record-Result 'Limpeza conta Empresa' "DELETE /user/$empUserId" 204 $delE.Status ($delE.Status -eq 204)

$results | Format-Table -AutoSize
Write-Output "TOTAL_CENARIOS_E2E=$($results.Count)"
Write-Output "TODOS_APROVADOS=$(@($results | Where-Object { $_.Situacao -ne 'APROVADO' }).Count -eq 0)"
