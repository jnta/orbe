#!/usr/bin/env bash
# Backend real de teste para Playwright: PostgreSQL descartável em Docker + jar do backend.
# O runner (scripts/e2e.mjs) garante ORBE_E2E_USER, ORBE_E2E_PASSWORD e ORBE_E2E_DB_PASSWORD.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
JAR="$ROOT/backend/build/libs/orbe-backend.jar"
PG_NAME="orbe-e2e-pg"
BACKEND_PORT="${ORBE_E2E_BACKEND_PORT:-18081}"
PG_PORT="${ORBE_E2E_DB_PORT:-55435}"
DB_PASSWORD="${ORBE_E2E_DB_PASSWORD:?ORBE_E2E_DB_PASSWORD não definida}"
SEED_USER="${ORBE_E2E_USER:?ORBE_E2E_USER não definido}"
SEED_PASSWORD="${ORBE_E2E_PASSWORD:?ORBE_E2E_PASSWORD não definida}"
LOG="/tmp/opencode/orbe-e2e-backend-$$.log"

test -f "$JAR" || { echo "jar não encontrado: $JAR (rode o build antes)" >&2; exit 1; }

limpar() {
  if [[ -n "${APP_PID:-}" ]]; then
    kill "$APP_PID" >/dev/null 2>&1 || true
    wait "$APP_PID" >/dev/null 2>&1 || true
  fi
  docker rm -f "$PG_NAME" >/dev/null 2>&1 || true
}
trap limpar EXIT INT TERM

docker rm -f "$PG_NAME" >/dev/null 2>&1 || true
docker run -d --rm --name "$PG_NAME" \
  -e POSTGRES_DB=orbe -e POSTGRES_USER=orbe -e POSTGRES_PASSWORD="$DB_PASSWORD" \
  -p "$PG_PORT:5432" postgres:17-alpine >/dev/null

for _ in $(seq 1 60); do
  if docker exec "$PG_NAME" pg_isready -U orbe -d orbe >/dev/null 2>&1; then break; fi
  sleep 1
done

ORBE_DB_URL="jdbc:postgresql://127.0.0.1:$PG_PORT/orbe" \
ORBE_DB_USER=orbe \
ORBE_DB_PASSWORD="$DB_PASSWORD" \
ORBE_SEED_USERNAME="$SEED_USER" \
ORBE_SEED_PASSWORD="$SEED_PASSWORD" \
ORBE_PORT="$BACKEND_PORT" \
ORBE_COOKIE_SECURE=false \
  java -jar "$JAR" >"$LOG" 2>&1 &
APP_PID=$!

wait "$APP_PID"
