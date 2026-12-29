#!/usr/bin/env bash
# Exporta o OpenAPI gerado pelo backend para frontend/openapi/orbe-v1.json.
# Sobe PostgreSQL descartável em Docker e o jar do backend; credenciais são aleatórias por execução.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PG_NAME="orbe-openapi-pg-$$"
DB_PASSWORD="$(openssl rand -hex 16)"
SEED_USER="openapi-export"
SEED_PASSWORD="$(openssl rand -hex 16)"
BACKEND_PORT="${ORBE_OPENAPI_PORT:-18080}"
PG_PORT="${ORBE_OPENAPI_PG_PORT:-55434}"
LOG="/tmp/opencode/orbe-openapi-backend-$$.log"
mkdir -p /tmp/opencode
TMP_SAIDA="$(mktemp /tmp/opencode/orbe-openapi-XXXXXX.json)"

cleanup() {
  if [[ -n "${BACKEND_PID:-}" ]]; then
    kill "$BACKEND_PID" >/dev/null 2>&1 || true
    wait "$BACKEND_PID" >/dev/null 2>&1 || true
  fi
  docker rm -f "$PG_NAME" >/dev/null 2>&1 || true
  rm -f "$TMP_SAIDA"
}
trap cleanup EXIT

mkdir -p "$ROOT/frontend/openapi"
if [[ "${ORBE_SKIP_BUILD:-0}" != "1" ]]; then
  (cd "$ROOT/backend" && ./gradlew bootJar --console=plain -q)
fi
JAR="$ROOT/backend/build/libs/orbe-backend.jar"
test -f "$JAR" || { echo "jar não encontrado: $JAR" >&2; exit 1; }

docker run -d --rm --name "$PG_NAME" \
  -e POSTGRES_DB=orbe -e POSTGRES_USER=orbe -e POSTGRES_PASSWORD="$DB_PASSWORD" \
  -p "$PG_PORT:5432" postgres:17-alpine >/dev/null

for _ in $(seq 1 60); do
  if docker exec "$PG_NAME" pg_isready -U orbe -d orbe >/dev/null 2>&1; then break; fi
  sleep 1
done

ORBE_DB_URL="jdbc:postgresql://localhost:$PG_PORT/orbe" \
ORBE_DB_USER=orbe \
ORBE_DB_PASSWORD="$DB_PASSWORD" \
ORBE_SEED_USERNAME="$SEED_USER" \
ORBE_SEED_PASSWORD="$SEED_PASSWORD" \
ORBE_PORT="$BACKEND_PORT" \
ORBE_COOKIE_SECURE=false \
  java -jar "$JAR" >"$LOG" 2>&1 &
BACKEND_PID=$!

SAIDA="$ROOT/frontend/openapi/orbe-v1.json"
OK=0
for _ in $(seq 1 90); do
  CODIGO="$(curl -sS -o "$TMP_SAIDA" -w '%{http_code}' --max-time 5 "http://localhost:$BACKEND_PORT/v3/api-docs" 2>/dev/null || true)"
  if [[ "$CODIGO" == "200" && -s "$TMP_SAIDA" ]]; then
    OK=1
    break
  fi
  if ! kill -0 "$BACKEND_PID" >/dev/null 2>&1; then
    echo "backend encerrou antes de expor /v3/api-docs; log:" >&2
    tail -80 "$LOG" >&2 || true
    exit 1
  fi
  sleep 1
done
if [[ "$OK" != "1" ]]; then
  echo "tempo esgotado aguardando /v3/api-docs responder HTTP 200; log:" >&2
  tail -80 "$LOG" >&2 || true
  exit 1
fi

# Remove o servidor de desenvolvimento (porta local) para o contrato ficar relativo à origem do app.
python3 - "$TMP_SAIDA" <<'PY'
import json
import sys
from pathlib import Path

caminho = Path(sys.argv[1])
dados = json.loads(caminho.read_text(encoding="utf-8"))
dados.pop("servers", None)
caminho.write_text(json.dumps(dados, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
PY
mv "$TMP_SAIDA" "$SAIDA"
echo "OpenAPI exportado: $SAIDA"
