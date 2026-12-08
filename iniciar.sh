#!/usr/bin/env bash
# Inicia o Mulher+ neste computador (Linux ou macOS): a API e o site.
# Modo local de demonstração: banco em memória com voluntárias de exemplo,
# e-mails simulados e chaves de teste (dev-maria, dev-andre, dev-carina) no painel da equipe.
#
# Uso: bash iniciar.sh      (Ctrl+C para parar tudo)
set -euo pipefail
cd "$(dirname "$0")"

erro() { printf '\n%s\n' "$*" >&2; exit 1; }

command -v java >/dev/null || erro "Não encontrei o Java. Instale o JDK 21 (https://adoptium.net/) e rode de novo."
command -v javac >/dev/null || erro "Encontrei o Java, mas não o JDK (falta o javac). Instale o JDK 21 (https://adoptium.net/)."
versao_java=$(java -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -n 1)
[ "${versao_java:-0}" -ge 17 ] || erro "O Java instalado é a versão ${versao_java:-?}; o Mulher+ precisa da 17 ou mais nova."
command -v npm >/dev/null || erro "Não encontrei o Node.js. Instale a versão LTS (https://nodejs.org/) e rode de novo."
command -v curl >/dev/null || erro "Não encontrei o curl, usado para saber quando a API está pronta."

if [ ! -e frontend/node_modules/.bin/vite ]; then
  echo "> Instalando as dependências do site (só na primeira vez)..."
  (cd frontend && npm install --no-fund --no-audit)
fi

echo "> Abrindo a API (na primeira vez leva alguns minutos: o Maven baixa o que precisa)..."
(cd backend && exec sh ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev,h2) &
pid_api=$!
trap 'kill "$pid_api" 2>/dev/null || true' EXIT

printf '> Esperando a API ficar pronta'
until curl -fs http://localhost:8080/api/v1/localidades/estados >/dev/null 2>&1; do
  kill -0 "$pid_api" 2>/dev/null || erro "A API parou. Veja a mensagem de erro acima."
  printf '.'
  sleep 3
done
echo " pronto."

echo
echo "Mulher+ rodando em http://localhost:5173 (painel da equipe: #equipe, chaves: dev-maria, dev-andre, dev-carina)"
echo "Ctrl+C para parar tudo."
cd frontend
npm run dev -- --port 5173 --strictPort --open
