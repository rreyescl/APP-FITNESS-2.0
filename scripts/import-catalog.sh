#!/usr/bin/env bash
# Importa el catálogo de ejercicios con tutoriales desde el archivo de referencia (solo lectura) a la base LOCAL.
# Idempotente: repetirlo no duplica ejercicios ni modifica planificaciones guardadas.
#   scripts/import-catalog.sh [ruta.xlsx]   (por defecto legacy/data/Entrenamientos/SISTEMA/EJERCICIOS.XLSX)
# Requiere .env.local. El contenido del catálogo no se copia al repositorio: se lee del archivo en cada ejecución.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
FILE="${1:-$ROOT/legacy/data/Entrenamientos/SISTEMA/EJERCICIOS.XLSX}"
[ -f "$ROOT/.env.local" ] || { echo "Falta .env.local"; exit 1; }
set -a; source "$ROOT/.env.local"; set +a
# Otra base local (por ejemplo, la de E2E): AF_CATALOG_DB_URL=jdbc:postgresql://localhost:5432/af_e2e
[ -n "${AF_CATALOG_DB_URL:-}" ] && export AF_DB_URL="$AF_CATALOG_DB_URL"
case "$AF_DB_URL" in jdbc:postgresql://localhost:*|jdbc:postgresql://127.0.0.1:*) ;; *) echo "Solo se permite contra una base local"; exit 1;; esac
export JAVA_HOME="${JAVA_HOME:-$HOME/.jdks/jdk-25.0.5.1+2/Contents/Home}"
JAR="$(ls "$ROOT"/backend/target/app-fitness-backend-*.jar 2>/dev/null | head -1)"
[ -n "$JAR" ] || (cd "$ROOT/backend" && ./mvnw -q -DskipTests package)
JAR="$(ls "$ROOT"/backend/target/app-fitness-backend-*.jar | head -1)"
"$JAVA_HOME/bin/java" -jar "$JAR" --spring.profiles.active=local --server.port=0 \
  --spring.main.banner-mode=off --logging.level.root=WARN --logging.level.com.appfitness.catalog=INFO \
  --spring.datasource.url="$AF_DB_URL" --spring.flyway.url="$AF_DB_URL" \
  --af.catalog.import-file="$FILE" --af.catalog.import-and-exit=true 2>&1 | grep -E "Catálogo importado|Duplicado|Fila [0-9]+|ERROR" || true
