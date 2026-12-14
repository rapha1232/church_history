#!/usr/bin/env bash
# Checks that the page builds from src/ (every source file used, nothing missing), that the build is
# deterministic, and that the generated data files are up to date. Run from the repository root:
#   bash tests/build_check.sh
set -euo pipefail

TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT

python3 scripts/build_site.py "$TMP/a/index.html"
python3 scripts/build_site.py "$TMP/b/index.html"
if ! cmp -s "$TMP/a/index.html" "$TMP/b/index.html" || ! cmp -s "$TMP/a/index.pages.js" "$TMP/b/index.pages.js"; then
  echo "FAIL: two builds of the same sources differ (the build is not deterministic)"
  exit 1
fi
echo "ok   page builds from src/ and the build is deterministic"

python3 tests/links.py "$TMP/a/index.html"

# the native Android app draws the episodes from JSON: every episode converts, and no word of it is lost
python3 scripts/build_native.py "$TMP/native"
echo "ok   every episode converts to the native app's JSON with all its text"
python3 tests/licenses.py

# the doctrine timeline: every quotation must still be found word for word in its source text
python3 tools/doctrines.py > /dev/null
if ! git diff --quiet -- site/bible/doctrines.js; then
  echo "FAIL: site/bible/doctrines.js is out of date. Run python3 tools/doctrines.py and commit it."
  exit 1
fi
echo "ok   doctrine timeline quotations verified against their sources"

python3 tools/studies.py > /dev/null
if ! git diff --quiet -- site/bible/studies.js; then
  echo "FAIL: site/bible/studies.js is out of date. Run python3 tools/studies.py and commit it."
  exit 1
fi
echo "ok   ready-made study quotations verified against their sources"

python3 tools/people.py --check
echo "ok   people directory matches its data"

python3 tools/places.py --check
echo "ok   places: the gazetteer matches the episodes and data"

python3 tools/fathers_auth.py --check
echo "ok   the Fathers' commentary: every excerpt has an authenticity code; no pseudonymous work under a genuine name"

python3 tools/fathers_index.py --check
echo "ok   the Church Fathers: the index matches the commentary, people and texts"

python3 tools/traditions.py --check
echo "ok   what the churches teach: every quotation verified against its source"

python3 tools/passages.py --check
echo "ok   how the churches read: every passage quotation verified against its source"

python3 tools/rites.py --check
python3 tools/vespers.py --check
python3 tools/compline.py --check
python3 tools/littlehours.py --check
python3 tools/romanvespers.py --check
python3 tools/romanlauds.py --check
python3 tools/romanmattins.py --check
python3 tools/orientalhours.py --check
python3 tools/paths.py --check
python3 tools/debates.py --check
python3 tools/latin.py --check
python3 tools/syriac.py --check
python3 tools/bsb_reverse.py --check
echo "ok   one rite, many names: the page is up to date"

python3 tools/l10n.py --check
python3 tools/l10n_ep.py --check
echo "ok   translations complete, links kept, built files current"

python3 tools/widget_verses.py --check
echo "ok   widget verses: every edition's text matches site/bible"
