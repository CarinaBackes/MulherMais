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

function Write-Etapa([string]$texto) {
    Write-Host ""
    Write-Host "> $texto" -ForegroundColor Cyan
}

function Stop-ComErro([string]$texto) {
    Write-Host ""
    Write-Host $texto -ForegroundColor Red
    exit 1
}

function Get-VersaoJava([string]$java) {
    $saida = (& $java -version 2>&1 | ForEach-Object { "$_" }) -join "`n"
    if ($saida -match 'version "(\d+)(?:\.(\d+))?') {
        $maior = [int]$Matches[1]
        if ($maior -eq 1 -and $Matches[2]) { $maior = [int]$Matches[2] }
        return $maior
    }
    return 0
}

# Procura um JDK 17+ (com javac): JAVA_HOME, PATH e as pastas de instalação comuns.
function Find-Jdk {
    $candidatos = New-Object System.Collections.Generic.List[string]
    if ($env:JAVA_HOME) { $candidatos.Add((Join-Path $env:JAVA_HOME 'bin\java.exe')) }
    Get-Command java -All -ErrorAction SilentlyContinue | ForEach-Object { $candidatos.Add($_.Source) }
    $pastas = @(
        "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Java", "$env:ProgramFiles\Microsoft",
        "$env:ProgramFiles\Zulu", "$env:ProgramFiles\Amazon Corretto", "$env:LOCALAPPDATA\Programs\Eclipse Adoptium"
    )
    foreach ($pasta in $pastas) {
        if (Test-Path $pasta) {
            Get-ChildItem $pasta -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | ForEach-Object {
                $exe = Join-Path $_.FullName 'bin\java.exe'
                if (Test-Path $exe) { $candidatos.Add($exe) }
            }
        }
    }
    foreach ($java in ($candidatos | Select-Object -Unique)) {
        if (-not (Test-Path $java)) { continue }
        $bin = Split-Path $java
        if (-not (Test-Path (Join-Path $bin 'javac.exe'))) { continue }
        $versao = Get-VersaoJava $java
        if ($versao -ge 17) { return [pscustomobject]@{ Home = (Split-Path $bin); Versao = $versao } }
    }
    return $null
}

# Procura o Node.js. O Vite 8 pede Node 20.19+ ou 22.12+.
function Find-Node {
    $candidatos = @()
    $cmd = Get-Command node -ErrorAction SilentlyContinue
    if ($cmd) { $candidatos += $cmd.Source }
    $candidatos += "$env:ProgramFiles\nodejs\node.exe"
    $antigo = $null
    foreach ($node in ($candidatos | Select-Object -Unique)) {
        if (-not (Test-Path $node)) { continue }
        $texto = "$(& $node -v)"
        if ($texto -match '^v(\d+)\.(\d+)') {
            $maior = [int]$Matches[1]
            $menor = [int]$Matches[2]
            if ($maior -ge 23 -or ($maior -eq 22 -and $menor -ge 12) -or ($maior -eq 20 -and $menor -ge 19)) {
                return [pscustomobject]@{ Pasta = (Split-Path $node); Versao = $texto; Ok = $true }
            }
            $antigo = [pscustomobject]@{ Pasta = (Split-Path $node); Versao = $texto; Ok = $false }
        }
    }
    return $antigo
}

function Test-Porta([int]$porta) {
    return [bool](Get-NetTCPConnection -LocalPort $porta -State Listen -ErrorAction SilentlyContinue)
}

function Test-Url([string]$url) {
    try {
        $resposta = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 3
        return $resposta.StatusCode -lt 500
    } catch {
        return $false
    }
}

function Wait-Url([string]$url, [int]$minutos, [string]$erro) {
    $limite = (Get-Date).AddMinutes($minutos)
    while (-not (Test-Url $url)) {
        if ((Get-Date) -gt $limite) { Stop-ComErro $erro }
        Write-Host '.' -NoNewline
        Start-Sleep -Seconds 3
    }
    Write-Host ' pronto.'
}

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
