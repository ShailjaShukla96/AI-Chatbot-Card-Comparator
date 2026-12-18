#!/usr/bin/env bash
# Local demo launcher for macOS/Linux. Loads .env, starts backend (8085) and frontend (5173).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

JAR="backend/target/card-advisor-backend-0.1.0-SNAPSHOT.jar"
BACKEND_LOG="${TMPDIR:-/tmp}/card-advisor-backend.log"
FRONTEND_LOG="${TMPDIR:-/tmp}/card-advisor-frontend.log"
BACKEND_PID=""
FRONTEND_PID=""

cleanup() {
  [ -n "$FRONTEND_PID" ] && kill "$FRONTEND_PID" 2>/dev/null || true
  [ -n "$BACKEND_PID" ] && kill "$BACKEND_PID" 2>/dev/null || true
  echo "Stopped."
}
trap cleanup EXIT INT TERM

# 1) Load .env before any service starts
if [ ! -f .env ]; then
  echo "Missing .env. Copy .env.example to .env and fill in the values." >&2
  exit 1
fi
set -a
# shellcheck disable=SC1091
. ./.env
set +a

# 2) Start backend
if [ ! -f "$JAR" ]; then
  (cd backend && mvn -q -B -DskipTests package)
fi
java -jar "$JAR" > "$BACKEND_LOG" 2>&1 &
BACKEND_PID=$!

# 3) Wait for the health endpoint
echo "Waiting for backend on http://localhost:8085 ..."
for _ in $(seq 1 90); do
  if curl -fsS http://localhost:8085/api/health >/dev/null 2>&1; then
    break
  fi
  if ! kill -0 "$BACKEND_PID" 2>/dev/null; then
    echo "Backend stopped during startup. See $BACKEND_LOG" >&2
    exit 1
  fi
  sleep 1
done
curl -fsS http://localhost:8085/api/health >/dev/null || { echo "Backend not ready. See $BACKEND_LOG" >&2; exit 1; }
echo "Backend is ready."

# 4) Start frontend
if [ ! -d frontend/node_modules ]; then
  (cd frontend && npm install)
fi
(cd frontend && exec ./node_modules/.bin/vite --port 5173 --strictPort --host localhost) > "$FRONTEND_LOG" 2>&1 &
FRONTEND_PID=$!
for _ in $(seq 1 60); do
  curl -fsS http://localhost:5173 >/dev/null 2>&1 && break
  sleep 1
done

# 5) Open the browser
URL="http://localhost:5173"
if command -v xdg-open >/dev/null 2>&1; then xdg-open "$URL" >/dev/null 2>&1 || true
elif command -v open >/dev/null 2>&1; then open "$URL" || true
fi

# 6) Stop instructions
echo ""
echo "Demo running: $URL"
echo "Backend: http://localhost:8085/api/health  (logs: $BACKEND_LOG)"
echo "Stop: press Ctrl+C in this terminal. Both servers will stop."
wait "$BACKEND_PID"
