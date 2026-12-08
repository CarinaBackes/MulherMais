# Liga o Mulher+ no servidor: a API e o site, num endereço só.
# Lê a configuração do arquivo .env desta pasta (variáveis já definidas no sistema têm prioridade).
#
# Uso: clique duas vezes em iniciar-servidor.bat

$ErrorActionPreference = 'Continue'
$pasta = $PSScriptRoot
Set-Location $pasta

. (Join-Path $pasta 'ferramentas.ps1')

Write-Host 'Mulher+ | servidor' -ForegroundColor Magenta

# 1. Configuração (.env) -----------------------------------------------------
Write-Etapa 'Lendo o .env...'
$arquivo = Join-Path $pasta '.env'
if (-not (Test-Path $arquivo)) {
    Stop-ComErro 'Não achei o arquivo .env nesta pasta. Copie o .env.example para .env e preencha.'
}
foreach ($linha in Get-Content $arquivo -Encoding UTF8) {
    $texto = $linha.Trim()
    if (-not $texto -or $texto.StartsWith('#')) { continue }
    $i = $texto.IndexOf('=')
    if ($i -lt 1) { continue }
    $nome = $texto.Substring(0, $i).Trim()
    $valor = $texto.Substring($i + 1).Trim()
    if ($valor.Length -ge 2 -and $valor[0] -eq $valor[-1] -and ($valor[0] -eq '"' -or $valor[0] -eq "'")) {
        $valor = $valor.Substring(1, $valor.Length - 2)
    }
    if ([Environment]::GetEnvironmentVariable($nome)) { continue }
    [Environment]::SetEnvironmentVariable($nome, $valor, 'Process')
}
$faltando = @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD', 'ADMIN_TOKENS') |
    Where-Object { -not [Environment]::GetEnvironmentVariable($_) }
if ($faltando) {
    Stop-ComErro ("Falta preencher no .env: $($faltando -join ', ').`n" +
        "Abra o .env no Bloco de Notas, tire o # da frente dessas linhas e preencha o valor.")
}
Write-Host "  Banco: $env:DB_URL (usuário $env:DB_USERNAME)"

# 2. Java ----------------------------------------------------------------------
Write-Etapa 'Procurando o Java (17 ou mais novo)...'
$java = Find-Jdk -SemJavac
if (-not $java) {
    Stop-ComErro ("Não encontrei o Java 17 ou mais novo. No PowerShell:`n" +
        "  winget install EclipseAdoptium.Temurin.21.JRE")
}
Write-Host "  Java $($java.Versao) em $($java.Home)"

# 3. Liga ----------------------------------------------------------------------
$porta = if ($env:SERVER_PORT) { [int]$env:SERVER_PORT } else { 8080 }
if (Test-Porta $porta) {
    Stop-ComErro "A porta $porta já está em uso. Feche o programa que está nela ou defina SERVER_PORT no .env."
}
Write-Host ''
Write-Host "Ligando em http://localhost:$porta/   (painel da equipe: http://localhost:$porta/#equipe)" -ForegroundColor Green
Write-Host 'Fica pronto quando aparecer "Started BackendApplication". Para parar, feche esta janela.'
Write-Host ''
& (Join-Path $java.Home 'bin\java.exe') -jar (Join-Path $pasta 'mulhermais.jar')
exit $LASTEXITCODE
