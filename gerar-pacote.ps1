# Gera a pasta "pacote": a versão do Mulher+ para o servidor de verdade.
#
# O pacote tem a API (mulhermais.jar), que também serve as páginas do site (pasta site),
# o arquivo .env com a configuração e os scripts para ligar tudo (iniciar-servidor.bat/.sh).
# Para usar em outro computador, copie a pasta "pacote" inteira.
#
# Uso: clique duas vezes em gerar-pacote.bat
#   ou: powershell -ExecutionPolicy Bypass -File gerar-pacote.ps1

$ErrorActionPreference = 'Continue'
$raiz = $PSScriptRoot
$pacote = Join-Path $raiz 'pacote'

. (Join-Path $raiz 'ferramentas.ps1')

Write-Host 'Mulher+ | gerando o pacote do servidor' -ForegroundColor Magenta

# 1. Java e Node.js ----------------------------------------------------------
Write-Etapa 'Procurando o Java (JDK 17 ou mais novo)...'
$jdk = Find-Jdk
if (-not $jdk) {
    Stop-ComErro ("Não encontrei o Java 17 ou mais novo (JDK).`n" +
        "Instale o Java 21 e rode de novo. No PowerShell:`n" +
        "  winget install EclipseAdoptium.Temurin.21.JDK")
}
Write-Host "  Java $($jdk.Versao) em $($jdk.Home)"
$env:JAVA_HOME = $jdk.Home
$env:Path = "$($jdk.Home)\bin;$env:Path"

Write-Etapa 'Procurando o Node.js...'
$node = Find-Node
if (-not $node -or -not $node.Ok) {
    Stop-ComErro ("Preciso do Node.js 20.19+ ou 22.12+ para montar o site. No PowerShell:`n" +
        "  winget install OpenJS.NodeJS.LTS")
}
Write-Host "  Node.js $($node.Versao) em $($node.Pasta)"
$env:Path = "$($node.Pasta);$env:Path"
$npm = Join-Path $node.Pasta 'npm.cmd'

# 2. Site ----------------------------------------------------------------------
Write-Etapa 'Montando o site...'
Push-Location (Join-Path $raiz 'frontend')
if (-not (Test-Path 'node_modules\.bin\vite.cmd')) {
    Write-Host '  Instalando as dependências (precisa de internet)...'
    & $npm install --no-fund --no-audit
    if ($LASTEXITCODE -ne 0) { Pop-Location; Stop-ComErro 'Não consegui instalar as dependências do site (npm install).' }
}
# Sem VITE_API_URL o site chama a API no mesmo endereço em que foi aberto.
Remove-Item Env:VITE_API_URL -ErrorAction SilentlyContinue
& $npm run build
$codigo = $LASTEXITCODE
Pop-Location
if ($codigo -ne 0) { Stop-ComErro 'Não consegui montar o site (npm run build). Veja o erro acima.' }

# 3. API -----------------------------------------------------------------------
Write-Etapa 'Montando a API (na primeira vez o Maven baixa o que precisa)...'
Push-Location (Join-Path $raiz 'backend')
& .\mvnw.cmd -q -DskipTests package
$codigo = $LASTEXITCODE
Pop-Location
if ($codigo -ne 0) { Stop-ComErro 'Não consegui montar a API (mvnw package). Veja o erro acima.' }
$jar = Get-ChildItem (Join-Path $raiz 'backend\target') -Filter 'backend-*.jar' |
    Where-Object { $_.Name -notlike '*plain*' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $jar) { Stop-ComErro 'Não achei o .jar da API em backend\target.' }

# 4. Pacote --------------------------------------------------------------------
Write-Etapa 'Juntando tudo na pasta pacote...'
New-Item -ItemType Directory -Force $pacote | Out-Null
$site = Join-Path $pacote 'site'
if (Test-Path $site) { Remove-Item $site -Recurse -Force }
Copy-Item (Join-Path $raiz 'frontend\dist') $site -Recurse
Copy-Item $jar.FullName (Join-Path $pacote 'mulhermais.jar') -Force
Copy-Item (Join-Path $raiz 'servidor\*') $pacote -Force
Copy-Item (Join-Path $raiz 'ferramentas.ps1') $pacote -Force
Copy-Item (Join-Path $raiz '.env.example') $pacote -Force

# O .env do pacote nunca é sobrescrito: pode já ter a senha do banco preenchida.
$envPacote = Join-Path $pacote '.env'
if (Test-Path $envPacote) {
    Write-Host '  .env do pacote mantido como estava.'
} elseif (Test-Path (Join-Path $raiz '.env')) {
    Copy-Item (Join-Path $raiz '.env') $envPacote
    Write-Host '  .env copiado da pasta do projeto.'
} else {
    Copy-Item (Join-Path $raiz '.env.example') $envPacote
    Write-Host '  .env criado a partir do .env.example: preencha antes de ligar.' -ForegroundColor Yellow
}

Write-Host ''
Write-Host "Pacote pronto em $pacote" -ForegroundColor Green
Write-Host '  1. Confira o .env (banco, chaves da equipe, e-mail).'
Write-Host '  2. Faça o backup do banco (pg_dump) antes da primeira vez.'
Write-Host '  3. Clique duas vezes em iniciar-servidor.bat (Linux: bash iniciar-servidor.sh).'
Write-Host '  Mais detalhes em LEIA-ME.txt.'
exit 0
