#!/usr/bin/env bash
# Prints the next release tag after the highest vMAJOR[.MINOR[.PATCH]] tag (test tags such as v168.1.1-test.4 are ignored).
#   scripts/next_version.sh major   v168.2.3 -> v169.0.0   (Play Store release: full checks)
#   scripts/next_version.sh minor   v168.2.3 -> v168.3.0   (default: an ordinary merge)
#   scripts/next_version.sh patch   v168.2.3 -> v168.2.4   (a small fix)
# Old tags count as MAJOR.MINOR.0 (v168 -> v168.1.0). Reads tags from the local clone (fetch them first).
set -euo pipefail
latest=$(git tag --list 'v[0-9]*' | grep -E '^v[0-9]+(\.[0-9]+){0,2}$' | sort -V | tail -1 || true)
IFS=. read -r ma mi pa <<< "${latest#v}"; ma=${ma:-0}; mi=${mi:-0}; pa=${pa:-0}
case "${1:-minor}" in
  major) echo "v$((ma + 1)).0.0" ;;
  minor) echo "v$ma.$((mi + 1)).0" ;;
  patch) echo "v$ma.$mi.$((pa + 1))" ;;
  *) echo "usage: $0 [major|minor|patch]" >&2; exit 1 ;;
esac
