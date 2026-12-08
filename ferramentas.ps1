# Funções usadas pelos scripts do Mulher+ (iniciar.ps1, gerar-pacote.ps1, iniciar-servidor.ps1).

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

# Procura um Java 17+: JAVA_HOME, PATH e as pastas de instalação comuns.
# Sem -SemJavac, exige o JDK completo (com javac), que é o que compila a API.
function Find-Jdk([switch]$SemJavac) {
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
        if (-not $SemJavac -and -not (Test-Path (Join-Path $bin 'javac.exe'))) { continue }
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
