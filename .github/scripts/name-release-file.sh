#!/usr/bin/env bash
# Copies the single file matching a glob into dist/ as DiviShare-v<version>.<extension>.
# The version comes from appVersionName in gradle.properties, the only place it is defined.
# Usage: name-release-file.sh "<glob of the built file>"
set -euo pipefail

version="$(grep -m1 '^appVersionName=' gradle.properties | cut -d= -f2 | tr -d '[:space:]')"
[ -n "$version" ] || { echo "appVersionName not found in gradle.properties" >&2; exit 1; }

shopt -s nullglob
matches=($1)
[ "${#matches[@]}" -eq 1 ] || { echo "Expected exactly one file for '$1', found ${#matches[@]}" >&2; exit 1; }

source_file="${matches[0]}"
mkdir -p dist
cp "$source_file" "dist/DiviShare-v${version}.${source_file##*.}"
ls -l dist
