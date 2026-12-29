#!/usr/bin/env bash
# Downloads the SQLite Web Worker of AndroidX that Room needs in the browser (composeApp/sqlite-wasm-worker).
# Run it once, then commit the two files it writes. It needs internet access and python3.
#
#   ./scripts/fetch-sqlite-web-worker.sh            # latest worker of AndroidX
#   WORKER_REF=<tag or commit> ./scripts/fetch-sqlite-web-worker.sh   # a specific one
set -euo pipefail

REF="${WORKER_REF:-refs/heads/androidx-main}"
BASE="https://android.googlesource.com/platform/frameworks/support/+/${REF}/sqlite/sqlite-web-worker-test/web-worker"
DEST="$(cd "$(dirname "$0")/.." && pwd)/composeApp/sqlite-wasm-worker"

mkdir -p "$DEST"
# A failed download must not leave an empty half-written file behind
trap 'rm -f "$DEST"/*.tmp' EXIT
for file in worker.js package.json; do
    echo "Downloading $file ($REF)"
    # googlesource serves raw files base64-encoded with ?format=TEXT
    curl -fsSL "$BASE/$file?format=TEXT" \
        | python3 -c 'import base64, sys; sys.stdout.buffer.write(base64.b64decode(sys.stdin.read()))' > "$DEST/$file.tmp"
    mv "$DEST/$file.tmp" "$DEST/$file"
done

# The npm package name must be the one build.gradle.kts and DbFactoryWasmJs.kt use
python3 - "$DEST/package.json" <<'PY'
import json, sys
path = sys.argv[1]
data = json.load(open(path))
data["name"] = "sqlite-wasm-worker"
data.setdefault("version", "1.0.0")
data["private"] = True
json.dump(data, open(path, "w"), indent=2)
open(path, "a").write("\n")
PY

echo "Done: $DEST"
echo "Commit worker.js and package.json, then run ./gradlew :composeApp:wasmJsBrowserDevelopmentRun"
