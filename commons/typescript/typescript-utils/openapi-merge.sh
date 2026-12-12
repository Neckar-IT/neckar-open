#!/usr/bin/env bash
# Joins the OpenAPI specs (*.json) in build/openapi-specs into build/generated/open-api/merged-openapi-source-files.json.
# The Gradle task `collectOpenapiSpecs` of typescript-utils writes build/openapi-specs from the configuration `openapiSpecs`.

set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"

specDirectory=build/openapi-specs
specFiles=()
if [ -d "$specDirectory" ]; then
  # A command substitution, so set -e sees a failing find; a read loop, since the bash 3.2 of macOS has no mapfile.
  specList="$(find "$specDirectory" -type f -name '*.json' | LC_ALL=C sort)"
  while IFS= read -r specFile; do
    if [ -n "$specFile" ]; then
      specFiles+=("$specFile")
    fi
  done <<<"$specList"
fi
if [ "${#specFiles[@]}" -eq 0 ]; then
  echo "openapi-merge.sh: no *.json in $specDirectory; run the Gradle task collectOpenapiSpecs of typescript-utils" >&2
  exit 1
fi

# Renovate updates the version, so the CLI's own update notice carries nothing.
export REDOCLY_SUPPRESS_UPDATE_NOTICE=true

mkdir -p build/generated/open-api

pnpm exec redocly join "${specFiles[@]}" -o build/generated/open-api/merged-openapi-source-files.json
