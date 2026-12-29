#!/usr/bin/env bash
#
# Compila la app para el navegador y la sube al servidor por SSH.
#
#   ./scripts/deploy-web.sh <usuario@servidor> <https://direccion-de-la-app> [carpeta-remota]
#
# Ejemplo:
#   ./scripts/deploy-web.sh ubuntu@132.145.10.20 https://divishare-app.duckdns.org
#
# La dirección es solo de la app: en la de la API está la portada, y la app la taparía. La API es apiUrlCloud, en gradle.properties.
# Necesita ssh y rsync, y que la carpeta remota exista y sea tuya (ver docs/WEB.md, "Servirla en tu servidor").

set -euo pipefail

if [[ $# -lt 2 ]]; then
    echo "Uso: $0 <usuario@servidor> <https://direccion-de-la-app> [carpeta-remota]" >&2
    exit 1
fi

cd "$(dirname "$0")/.."

SERVER="$1"
SITE_URL="${2%/}"
REMOTE_DIR="${3:-/var/www/divishare-app}"
API_URL="$(sed -n 's/^apiUrlCloud=//p' gradle.properties | tr -d '[:space:]')"
API_URL="${API_URL%/}"

if [[ "$SITE_URL" != https://* ]]; then
    echo "La dirección tiene que empezar por https:// (la cámara y la base de datos de la web lo exigen)." >&2
    exit 1
fi

if [[ "$SITE_URL" == "$API_URL" ]]; then
    echo "En $API_URL está la portada, y la app la taparía. Usa otra dirección, como https://divishare-app.duckdns.org (ver docs/WEB.md)." >&2
    exit 1
fi

echo "Compilando la app para $SITE_URL, que hablará con $API_URL ..."
./gradlew :composeApp:wasmJsBrowserDistribution -PapiEnvironment=cloud

DIST="composeApp/build/dist/wasmJs/productionExecutable"
if [[ ! -f "$DIST/index.html" ]]; then
    echo "No encuentro $DIST/index.html: la compilación no ha generado la web." >&2
    exit 1
fi

if ! grep -q '^const FILES = \[\[' "$DIST/sw.js"; then
    echo "El service worker ($DIST/sw.js) no tiene la lista de archivos: la app instalada no abriría sin conexión." >&2
    exit 1
fi

echo "Subiendo a $SERVER:$REMOTE_DIR ..."
# Caddy tiene que poder leerlos. Se hace aquí y no con --chmod, que el rsync del Mac no entiende
chmod -R u=rwX,go=rX "$DIST"
# --delete quita lo que ya no existe en la versión nueva
# Primero los archivos nuevos y al final los que apuntan a ellos, para que nadie se encuentre una versión a medias
rsync -az --exclude index.html --exclude composeApp.js --exclude sw.js "$DIST/" "$SERVER:$REMOTE_DIR/"
rsync -az --delete "$DIST/" "$SERVER:$REMOTE_DIR/"

# Lo que suele faltar la primera vez. No para nada: la app ya está subida
echo "Comprobando ..."
OK=1
if ! curl -fsSI -m 20 "$SITE_URL/" | tr -d '\r' | grep -qi '^cross-origin-embedder-policy: require-corp'; then
    echo "  FALTA: $SITE_URL no responde o no manda sus cabeceras. Revisa su bloque de Caddy." >&2
    OK=0
fi
if ! curl -fsS -m 20 -o /dev/null -D - -H "Origin: $SITE_URL" "$API_URL/health" | tr -d '\r' | grep -qiF "access-control-allow-origin: $SITE_URL"; then
    echo "  FALTA: la API no deja que la llame. Pon CORS_ALLOWED_ORIGINS=$SITE_URL en su .env y ejecuta: docker compose up -d api" >&2
    OK=0
fi

if [[ $OK == 1 ]]; then echo "Listo: $SITE_URL"; else echo "Subida, pero falta lo de arriba para que funcione." >&2; exit 1; fi
