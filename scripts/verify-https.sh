#!/usr/bin/env bash
# Verificación del entorno HTTPS local (ENV-03 a ENV-06): certificado de la CA local, cookies seguras, CSRF, cabeceras y
# que solo el proxy escucha en la red. Requiere `scripts/local-env.sh https` en marcha. Datos ficticios.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CA="$("$ROOT/scripts/local-env.sh" ca)"
IP="$(ipconfig getifaddr en0)"
B="https://$IP:8443"
JAR="$(mktemp)"; trap 'rm -f "$JAR"' EXIT
FAIL=0
check() { if eval "$2"; then echo "ok: $1"; else echo "FALLO: $1"; FAIL=1; fi; }
c() { curl -s --cacert "$CA" -b "$JAR" -c "$JAR" "$@"; }

check "el certificado de $B valida con la CA local" "[ \"\$(curl -s --cacert '$CA' -o /dev/null -w '%{ssl_verify_result}' $B/)\" = 0 ]"
check "sin confiar en la CA local la conexión se rechaza" "! curl -s -o /dev/null $B/"
H=$(c -D - -o /dev/null "$B/api/v1/auth/csrf")
check "XSRF-TOKEN con Secure" "grep -qi 'set-cookie: XSRF-TOKEN=.*Secure' <<<\"\$H\""
check "HSTS presente" "grep -qi 'strict-transport-security' <<<\"\$H\""
X=$(awk '/XSRF-TOKEN/{print $7}' "$JAR")
E="https.$RANDOM$RANDOM@example.test"; P="clave-https-larga-$RANDOM$RANDOM"
check "registro por HTTPS" "[ \"\$(c -o /dev/null -w '%{http_code}' -H 'X-XSRF-TOKEN: $X' -H 'Content-Type: application/json' -d '{\"email\":\"$E\",\"displayName\":\"Profe HTTPS\",\"password\":\"$P\",\"acceptTerms\":true}' $B/api/v1/auth/registrations)\" = 202 ]"
TXT=""
for _ in $(seq 1 20); do
  ID=$(curl -s "http://127.0.0.1:8025/api/v1/search?query=to:$E" | python3 -c "import json,sys;m=json.load(sys.stdin)['messages'];print(m[0]['ID'] if m else '')")
  [ -n "$ID" ] && TXT=$(curl -s "http://127.0.0.1:8025/api/v1/message/$ID" | python3 -c "import json,sys;print(json.load(sys.stdin)['Text'])") && break
  sleep 0.5
done
check "el enlace del correo usa el origen HTTPS" "grep -q '$B/verify-email#token=' <<<\"\$TXT\""
TOK=$(grep -o 'token=[A-Za-z0-9_-]*' <<<"$TXT" | head -1 | cut -d= -f2)
check "verificación por HTTPS" "[ \"\$(c -o /dev/null -w '%{http_code}' -H 'X-XSRF-TOKEN: $X' -H 'Content-Type: application/json' -d '{\"token\":\"$TOK\",\"password\":\"$P\"}' $B/api/v1/auth/email-verifications)\" = 204 ]"
L=$(c -D - -o /dev/null -H "X-XSRF-TOKEN: $X" -H 'Content-Type: application/json' -d "{\"email\":\"$E\",\"password\":\"$P\"}" "$B/api/v1/auth/sessions")
check "inicio de sesión 200" "grep -q '^HTTP/[0-9.]* 200' <<<\"\$L\""
check "cookie SESSION con HttpOnly, Secure y SameSite=Lax" "grep -i 'set-cookie: SESSION=' <<<\"\$L\" | grep -qi 'HttpOnly' && grep -i 'set-cookie: SESSION=' <<<\"\$L\" | grep -qi 'Secure' && grep -i 'set-cookie: SESSION=' <<<\"\$L\" | grep -qi 'SameSite=Lax'"
check "/me con la sesión segura" "[ \"\$(c -o /dev/null -w '%{http_code}' $B/api/v1/me)\" = 200 ]"
check "operación sin cabecera anti-CSRF rechazada (403)" "[ \"\$(curl -s --cacert '$CA' -b '$JAR' -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' -d '{\"acceptTerms\":true}' $B/api/v1/me/teacher-profile)\" = 403 ]"
check "frontend con CSP estricta" "curl -s --cacert '$CA' -D - -o /dev/null $B/ | grep -qi \"content-security-policy: default-src 'self'; script-src 'self'\""
check "la documentación del contrato no se publica por el proxy" "[ \"\$(curl -s --cacert '$CA' -o /dev/null -w '%{http_code}' $B/v3/api-docs)\" = 404 ]"
NONLOCAL=$(lsof -nP -iTCP -sTCP:LISTEN | awk 'NR>1{print $1, $9}' | grep -E '^(java|caddy|postgres|mailpit|node)' | grep -vE ' (127\.0\.0\.1|\[::1\]):' | sort -u)
check "solo Caddy escucha fuera de la interfaz local (ENV-06): [$NONLOCAL]" "[ \"\$(grep -v '^caddy ' <<<\"\$NONLOCAL\" | grep -c . || true)\" = 0 ]"
check "el backend no es accesible por la IP de la red local" "! curl -s -m 2 -o /dev/null http://$IP:8090/api/v1/auth/csrf"
check "no hay HTTP inseguro desde la red local (puerto 8443 solo TLS)" "[ \"\$(curl -s -m 2 -o /dev/null -w '%{http_code}' http://$IP:8443/)\" != 200 ]"
# ENV-04: ningún secreto del entorno llega al frontend publicado.
DIST="$ROOT/frontend/dist/frontend/browser"
LEAK=0
for k in AF_DB_APP_PASSWORD AF_DB_MIGRATOR_PASSWORD; do
  v="$(grep "^$k=" "$ROOT/.env.local" | cut -d= -f2-)"
  [ -n "$v" ] && grep -rqF -- "$v" "$DIST" && LEAK=1
done
check "el frontend compilado no contiene secretos de .env.local" "[ $LEAK = 0 ]"
exit $FAIL
