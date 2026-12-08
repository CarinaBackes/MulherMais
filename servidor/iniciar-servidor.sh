#!/usr/bin/env bash
# Liga o Mulher+ no servidor (Linux): a API e o site, num endereço só.
# Lê a configuração do arquivo .env desta pasta (variáveis já definidas no sistema têm prioridade).
# Uso: bash iniciar-servidor.sh
set -euo pipefail
cd "$(dirname "$0")"

[ -f .env ] || { echo "Não achei o arquivo .env nesta pasta. Copie o .env.example para .env e preencha." >&2; exit 1; }

while IFS= read -r linha || [ -n "$linha" ]; do
  linha="${linha%$'\r'}"
  linha="${linha#"${linha%%[![:space:]]*}"}"
  case "$linha" in ''|'#'*) continue ;; esac
  [[ "$linha" == *=* ]] || continue
  nome="${linha%%=*}"
  nome="${nome%"${nome##*[![:space:]]}"}"
  valor="${linha#*=}"
  valor="${valor#"${valor%%[![:space:]]*}"}"
  valor="${valor%"${valor##*[![:space:]]}"}"
  if [ ${#valor} -ge 2 ]; then
    primeiro="${valor:0:1}"; ultimo="${valor: -1}"
    if [ "$primeiro" = "$ultimo" ] && { [ "$primeiro" = '"' ] || [ "$primeiro" = "'" ]; }; then
      valor="${valor:1:${#valor}-2}"
    fi
  fi
  [[ "$nome" =~ ^[A-Za-z_][A-Za-z0-9_]*$ ]] || continue
  if [ -z "${!nome:-}" ]; then export "$nome=$valor"; fi
done < .env

falta=""
for v in DB_URL DB_USERNAME DB_PASSWORD ADMIN_TOKENS; do
  [ -n "${!v:-}" ] || falta="$falta $v"
done
[ -z "$falta" ] || { echo "Falta preencher no .env:$falta (tire o # da frente e preencha o valor)." >&2; exit 1; }

command -v java >/dev/null || { echo "Instale o Java 17 ou mais novo (ex.: sudo apt install openjdk-21-jre-headless)." >&2; exit 1; }

porta="${SERVER_PORT:-8080}"
echo "Banco: $DB_URL (usuário $DB_USERNAME)"
echo "Ligando em http://localhost:$porta/  (painel da equipe: http://localhost:$porta/#equipe)"
exec java -jar mulhermais.jar
