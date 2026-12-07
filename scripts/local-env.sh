#!/usr/bin/env bash
# Arranque del entorno local de App Fitness con datos ficticios (ADR-T07).
#   scripts/local-env.sh http    -> solo este MacBook: backend (perfil local, 127.0.0.1:8080) + ng serve en http://localhost:4200
#   scripts/local-env.sh https   -> otros dispositivos: backend (perfil https, 127.0.0.1:8090) + frontend compilado + Caddy en :8443
#   scripts/local-env.sh stop    -> detiene lo que arrancó este script
#   scripts/local-env.sh ca      -> muestra la ruta del certificado raíz de la CA local (para confiar en él en un dispositivo)
# Requiere PostgreSQL 18 y Mailpit en marcha (ver README) y .env.local con los secretos locales.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
RUN="$HOME/.local/state/app-fitness"
CADDY_DATA="$HOME/.local/share/app-fitness"   # fuera del repositorio: aquí vive la clave privada de la CA local
mkdir -p "$RUN" "$CADDY_DATA"
export JAVA_HOME="${JAVA_HOME:-$HOME/.jdks/jdk-25.0.5.1+2/Contents/Home}"
LAN_IP="$(ipconfig getifaddr en0 2>/dev/null || echo 127.0.0.1)"
LAN_HOST="$(scutil --get LocalHostName 2>/dev/null || hostname -s).local"

load_env() {
  [ -f "$ROOT/.env.local" ] || { echo "Falta .env.local (copie .env.example y complete los valores)"; exit 1; }
  set -a; source "$ROOT/.env.local"; set +a
}

start_bg() { # nombre comando...
  local name="$1"; shift
  nohup "$@" > "$RUN/$name.log" 2>&1 &
  echo $! > "$RUN/$name.pid"
  echo "$name iniciado (registro: $RUN/$name.log)"
}

wait_url() {
  for _ in $(seq 1 90); do curl -sk -o /dev/null "$1" && return 0; sleep 1; done
  echo "No respondió $1"; exit 1
}

jar() {
  (cd "$ROOT/backend" && ./mvnw -q -DskipTests package)
  ls "$ROOT"/backend/target/app-fitness-backend-*.jar | head -1
}

case "${1:-}" in
  http)
    load_env
    start_bg backend-http "$JAVA_HOME/bin/java" -jar "$(jar)" --spring.profiles.active=local --server.port=8080
    wait_url http://127.0.0.1:8080/api/v1/auth/csrf
    (cd "$ROOT/frontend" && start_bg frontend npx ng serve --host 127.0.0.1 --port 4200)
    wait_url http://localhost:4200/
    echo "Listo: http://localhost:4200 (solo este equipo). Correo capturado en http://127.0.0.1:8025"
    ;;
  https)
    load_env
    export AF_PUBLIC_BASE_URL="https://${AF_PUBLIC_HOST:-$LAN_IP}:8443"
    (cd "$ROOT/frontend" && npx ng build >/dev/null)
    start_bg backend-https "$JAVA_HOME/bin/java" -jar "$(jar)" --spring.profiles.active=https --server.port=8090
    wait_url http://127.0.0.1:8090/api/v1/auth/csrf
    AF_HTTPS_PORT=8443 AF_BACKEND_PORT=8090 AF_FRONTEND_DIST="$ROOT/frontend/dist/frontend/browser" AF_LAN_IP="$LAN_IP" AF_LAN_HOST="$LAN_HOST" \
      XDG_DATA_HOME="$CADDY_DATA" start_bg caddy caddy run --config "$ROOT/local/Caddyfile" --adapter caddyfile
    wait_url https://localhost:8443/
    echo "Listo: $AF_PUBLIC_BASE_URL (también https://localhost:8443 y https://$LAN_HOST:8443)"
    echo "Certificado raíz para los dispositivos de prueba: $("$0" ca)"
    ;;
  stop)
    for f in "$RUN"/*.pid; do [ -f "$f" ] && kill "$(cat "$f")" 2>/dev/null || true; rm -f "$f"; done
    echo "Detenido."
    ;;
  ca)
    echo "$CADDY_DATA/caddy/pki/authorities/local/root.crt"
    ;;
  *)
    sed -n '2,8p' "$0"; exit 1;;
esac
