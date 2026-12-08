# Inicia o Mulher+ neste computador: a API (Spring Boot) e o site (React + Vite).
#
# Roda no modo local de demonstração: banco em memória com voluntárias de exemplo
# (fictícias), e-mails simulados e chaves de teste (dev-maria, dev-andre, dev-carina) no painel da equipe. Nada é gravado
# no banco real.
#
# Uso: clique duas vezes em iniciar.bat
#   ou: powershell -ExecutionPolicy Bypass -File iniciar.ps1 [-SemNavegador]

param([switch]$SemNavegador)

$ErrorActionPreference = 'Continue'
$raiz = $PSScriptRoot
$portaApi = 8080
$portaSite = 5173
$urlApi = "http://localhost:$portaApi/api/v1/localidades/estados"
$urlSite = "http://localhost:$portaSite/"

. (Join-Path $raiz 'ferramentas.ps1')

Write-Host 'Mulher+ | iniciando no modo local (dados de exemplo)' -ForegroundColor Magenta

# 1. Java ------------------------------------------------------------------
Write-Etapa 'Procurando o Java (JDK 17 ou mais novo)...'
$jdk = Find-Jdk
if (-not $jdk) {
    Stop-ComErro ("Não encontrei o Java 17 ou mais novo (JDK).`n" +
        "Instale o Java 21 e rode de novo. No PowerShell:`n" +
        "  winget install EclipseAdoptium.Temurin.21.JDK`n" +
        "ou baixe em https://adoptium.net/")
}
Write-Host "  Java $($jdk.Versao) em $($jdk.Home)"
$env:JAVA_HOME = $jdk.Home
$env:Path = "$($jdk.Home)\bin;$env:Path"

# 2. Node.js ---------------------------------------------------------------
Write-Etapa 'Procurando o Node.js...'
$node = Find-Node
if (-not $node) {
    Stop-ComErro ("Não encontrei o Node.js.`n" +
        "Instale a versão LTS e rode de novo. No PowerShell:`n" +
        "  winget install OpenJS.NodeJS.LTS`n" +
        "ou baixe em https://nodejs.org/")
}
if (-not $node.Ok) {
    Stop-ComErro ("O Node.js instalado é o $($node.Versao), antigo demais para o site (precisa do 20.19+ ou 22.12+).`n" +
        "Atualize e rode de novo. No PowerShell:`n" +
        "  winget install OpenJS.NodeJS.LTS")
}
Write-Host "  Node.js $($node.Versao) em $($node.Pasta)"
$env:Path = "$($node.Pasta);$env:Path"

# 3. Dependências do site ---------------------------------------------------
Write-Etapa 'Conferindo as dependências do site...'
if (Test-Path "$raiz\frontend\node_modules\.bin\vite.cmd") {
    Write-Host '  Já instaladas.'
} else {
    Write-Host '  Instalando (só na primeira vez, precisa de internet)...'
    Push-Location "$raiz\frontend"
    & (Join-Path $node.Pasta 'npm.cmd') install --no-fund --no-audit
    $codigo = $LASTEXITCODE
    Pop-Location
    if ($codigo -ne 0) { Stop-ComErro 'Não consegui instalar as dependências do site (npm install). Confira a internet e rode de novo.' }
}

# 4. API e site, cada um na sua janela --------------------------------------
Write-Etapa 'Abrindo a API e o site...'
if (Test-Url $urlApi) {
    Write-Host "  A API já está rodando na porta $portaApi."
} elseif (Test-Porta $portaApi) {
    Stop-ComErro "A porta $portaApi está ocupada por outro programa. Feche-o e rode de novo."
} else {
    $comando = "title Mulher+ API && cd /d `"$raiz\backend`" && .\mvnw.cmd spring-boot:run `"-Dspring-boot.run.profiles=dev,h2`""
    Start-Process -FilePath 'cmd.exe' -ArgumentList "/k $comando" | Out-Null
    Write-Host '  Janela "Mulher+ API" aberta.'
}

if (Test-Url $urlSite) {
    Write-Host "  O site já está rodando na porta $portaSite."
} elseif (Test-Porta $portaSite) {
    Stop-ComErro "A porta $portaSite está ocupada por outro programa. Feche-o e rode de novo."
} else {
    $comando = "title Mulher+ Site && cd /d `"$raiz\frontend`" && npm.cmd run dev -- --port $portaSite --strictPort"
    Start-Process -FilePath 'cmd.exe' -ArgumentList "/k $comando" | Out-Null
    Write-Host '  Janela "Mulher+ Site" aberta.'
}

# 5. Espera ficar pronto ----------------------------------------------------
Write-Etapa 'Esperando a API ficar pronta (na primeira vez leva alguns minutos: o Maven baixa o que precisa)'
Wait-Url $urlApi 15 'A API não respondeu em 15 minutos. Veja a mensagem de erro na janela "Mulher+ API".'

Write-Etapa 'Esperando o site ficar pronto'
Wait-Url $urlSite 3 'O site não respondeu em 3 minutos. Veja a mensagem de erro na janela "Mulher+ Site".'

if (-not $SemNavegador) { Start-Process $urlSite }

Write-Host ''
Write-Host 'Mulher+ rodando!' -ForegroundColor Green
Write-Host "  Site:               $urlSite"
Write-Host "  Chat:               $($urlSite)#ajuda"
Write-Host "  Seja voluntária:    $($urlSite)#voluntaria"
Write-Host "  Painel da equipe:   $($urlSite)#equipe   (chaves: dev-maria, dev-andre, dev-carina)"
Write-Host ''
Write-Host 'Para parar, feche as janelas "Mulher+ API" e "Mulher+ Site".'
exit 0
