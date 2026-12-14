# 16 · Implementation tasks

[← 15 Development roadmap](15-development-roadmap.md) · [Contents](README.md) · Next: [17 Research sources →](17-research-sources.md)

A backlog that another developer or agent can pick up one task at a time. Each task has:
- the files involved;
- the steps;
- the test that proves it is done.

Line numbers refer to commit `03928d2`.

**Conventions for every task:**
- Work on a branch.
- Run `tests/build_check.sh`, `node tests/smoke.js` and `node tests/slop.js` before opening a PR.
- Update `DESIGN.md` when a token or component changes.
- Change no production behaviour beyond the task.

---

## Sprint 0 · P0 and quick wins (about two working days)

### T-01 · Escape study items (BUG-01) — S
- **Files:** `src/js/navigation-studies.js:255-290`
- **Steps:**
  1. Wrap `it.type` (`:274`) and every other interpolated field in `esc()`.
  2. Restrict `it.type` to a whitelist (`bible`, `father`, `council`, `doc`, `episode`, `note`, `link`). Unknown types render as `note`.
- **Test:** add `tests/xss_study.js`. It loads the page, imports `evil.study.json` (from the audit's script) and asserts `window.__pwn1 === undefined`.

### T-02 · Safe links in studies (BUG-02) — S
- **Files:** `src/js/navigation-studies.js:267`
- **Steps:**
  1. Parse with `new URL(it.url, location.href)`.
  2. Allow only `http:` and `https:`; otherwise render the URL as text.
  3. Add `rel="noopener noreferrer"`.
- **Test:** extend `tests/xss_study.js` with a `javascript:` link and assert that it is not an `<a href>`.

### T-03 · Schema validation for imports (SEC-01, BUG-13) — M
- **Files:** new `src/js/schema.js`; `src/js/sync.js` (merge paths); `src/js/navigation-studies.js` (import)
- **Steps:**
  1. Write a minimal validator: types, required keys, string length caps and array caps.
  2. Write schemas for `study`, `backup` and `transfer`.
  3. Before merging, show a summary ("12 notes, 3 studies, 40 highlights. Merge?") in the app's own sheet, not `confirm()` (BUG-16).
- **Test:** `node --test tests/unit/schema.test.js` with valid exports from the last three releases, plus 10 malformed cases.

### T-04 · Versioned PWA data cache (SEC-04) — S/M
- **Files:** `scripts/build_pwa.py:40-53`
- **Steps:**
  1. Compute a SHA-256 over the list of cached files and their sizes and mtimes. Set `DATA = "hcc-data-" + hash[:10]`.
  2. Remove `ignoreSearch: true`.
  3. In `activate`, delete caches not in the current set.
- **Test:** `tests/pwa_cache.js`:
  1. Build and serve, then load once.
  2. Change one verse, rebuild and reload twice.
  3. Assert the new text.

### T-05 · Bible bar and reference errors (BUG-03, BUG-04) — S
- **Files:** `src/js/bible.js:130-137`, `:1559`
- **Steps:**
  1. Move the chapter clamp before `setBar()`.
  2. When the book is unknown, stay on the Bible, show a toast ("No book called …") and keep the hash.
- **Test:** extend `tests/smoke.js` with these cases:
  - `#bible~kjv~JOH~99` shows the bar "John 21".
  - `#bible~kjv~XYZ~1` shows the toast and does not navigate to `#home`.

### T-06 · Search duplicates and counts (BUG-06, BUG-07) — S
- **Files:** `src/js/search.js:21-34`, `:105`
- **Steps:**
  1. Index text with separators: join `textContent` of block children with " · ".
  2. Keep one result per page id (the best paragraph).
  3. Make the group count the number of distinct pages.
- **Test:** a smoke search for "Nicaea" asserts no duplicate titles and that the count equals the number of rows.

### T-07 · Content fixes (BUG-08, BUG-09, BUG-14, BUG-15) — S
- **Files:**
  - `src/pages/intro/home.html` (Explore tiles)
  - `src/data/IMG.json` (`&amp;`)
  - `src/js/look.js:38` ("under Aa")
  - `scripts/build_pwa.py` (manifest description)
- **Test:** the crawl script finds 0 `img[src=""]` and 0 literal `&amp;`.

### T-08 · Rank Fathers by the date of the work (INT-01) — S
- **Files:** `tools/fathers.py:70`, `:80`; `tools/fdates.py`
- **Steps:**
  1. Replace the no-op conditional with a sortable year derived from `fdates.date_for(au, st)`, parsing the first number. Unknown dates go last.
  2. Map titles matching `Pseudo-` to the author `Pseudo-<Name>`.
  3. Regenerate `site/bible/fath/*.js`.
- **Test:** a new assertion in `tests/build_check.sh`: no excerpt with `Pseudo` in its work has an author without `Pseudo`.

### T-09 · Authenticity in the verse panel (BUG-05, P0-03) — M
- **Files:** `tools/fathers.py` (emit an `auth` code); `src/js/bible.js:255-260` (render); `src/js/authenticity.js` (shared map); CSS badge tokens
- **Steps:**
  1. Emit one of `g` (genuine), `v` (via Catena), `d` (disputed or debated) or `s` (spurious) per excerpt.
  2. Render a text badge with a colour token.
  3. Sort the panel g → v → d → s.
- **Test:** the smoke test opens John 1:1 and asserts that the excerpt from "Tarsians" shows "Pseudonymous" and is listed last.

### T-10 · Edition fallback notice (BUG-10, P0-04) — S
- **Files:** `src/js/bible.js` (edition load path for `arb`)
- **Test:** the smoke test opens Tobit 1 in `arb` and asserts the notice is shown and the edition is unchanged.

### T-11 · Storage quota handling (BUG-12) — S
- **Files:** `src/js/head/sync-clock.js` (the `setItem` wrapper)
- **Steps:** catch errors, emit `hcc:storage-full` and show a sheet with "Back up now".
- **Test:** a unit test with a stub `Storage` that throws.

### T-12 · Accessibility quick fixes (QW-7) — S
- **Files:** `src/js/bible.js` (badge markup), the original-language renderers
- **Test:** `tests/a11y.js` still passes; add an assertion that `.fcount` elements have an `aria-label`.

### T-13 · "My tradition" in Settings (UX-11, QW-9) — S
- **Files:** `src/pages/reference/ref-settings.html`, `src/js/settings.js`, `src/js/look.js` (export the picker from onboarding)
- **Steps:**
  1. Reuse `TRADS`.
  2. Add the options Coptic, Armenian, Ethiopian and Syriac. They map to the calendar codes C, H, T and the Maronite/Syriac lectionary where one exists; otherwise to "all".
- **Test:** the smoke test changes the tradition in Settings and the calendar default filter changes.

### T-14 · Privacy statement and LICENSES.md (SEC-08) — S
- **Files:** new `PRIVACY.md` and `LICENSES.md`; a link in Settings
- **Test:** the CI check that every directory in `site/bible/` is named in `LICENSES.md`.

---

## Sprint 1 · Foundation (Option B, [13](13-technical-architecture.md#option-b))

| Task | Files | Done when |
|---|---|---|
| T-20 · Move rarely used inline data out of the page | `scripts/build_site.py`, consumers of `window.__X__`, `__WORLD__`, `__SPREAD__` | Page −1.5 MB; those pages still render (crawl) |
| T-21 · Hashed filenames for data files | `build_site.py`, `build_pwa.py` | Files are named `name.<hash>.js`; the service worker precache lists them |
| T-22 · Android: back up before switching origin (**done December 2026**: the switching version copies the data itself first, see 18 · P1-10) | `android/.../MainActivity.kt`, `Bridge.kt` | A release writes `hcc-migrate.json` to app storage on start |
| T-23 · Android: `WebViewAssetLoader` (**done December 2026**) | `MainActivity.kt`, `build.gradle.kts` (androidx.webkit) | App loads from `https://appassets.androidplatform.net/`; data restored from T-22; `allowFileAccess=false` |
| T-24 · CSP (report-only, then enforced) | `src/index.html` meta; remove inline handlers | No CSP violations in the crawl |
| T-25 · Page chunks on demand | `build_site.py` (write `pages/*.html`), router | Initial DOM < 5,000 nodes; `DOMContentLoaded` < 1.2 s at 4× |
| T-26 · Unit tests for pure logic | `tests/unit/*.test.js`, `package.json` (devDeps pinned) | Calendar, reference parser, merge and search ranking covered |
| T-27 · IndexedDB for notes and studies | new `src/js/db.js`; `sync.js` | Migration from `localStorage` is lossless; export format unchanged |

## Sprint 2 · Codex Phase 1 (after design approval)

| Task | Files | Done when |
|---|---|---|
| T-30 · Tokens: `--season`, badge colours; posture classes | `src/css/design.css`, `src/css/scriptorium.css`, `DESIGN.md` | Visual baselines re-recorded and reviewed |
| T-31 · Actions menu replaces button rows | `src/js/print.js`, `src/js/cite.js`, `src/js/navigation-studies.js` (where the page buttons are built) | At most 1 primary and 1 secondary button above content |
| T-32 · Today page | new `src/pages/intro/today.html`, `src/js/today.js` | Renders continue, feast, readings, pray-now and history from existing data |
| T-33 · Tab bar: Today · Bible · Pray · Library · You | `src/js/tabbar.js`, `src/partials/chrome.html`, `src/js/router.js` | All previous routes resolve; "What moved" sheet shown once |
| T-34 · Pray tab with Pray mode | `src/pages/hubs/prayers.html`, `src/js/prayers.js` | Chrome hidden in Pray mode; true step-through; text size respected |
| T-35 · Library grouped by question | `src/pages/hubs/library.html` | Every existing tool is reachable within two taps |
| T-36 · Search results page | `src/js/search.js`, new route `#search~q` | Shareable URL; scope chips |

## Sprint 3 · P1 features

| Task | Ref | Done when |
|---|---|---|
| T-40 · BSB importer and edition | P1-01 | 100-verse oracle check against bible-api passes in CI |
| T-41 · TTS read-along (web Speech API; Android bridge `speak()`) | P1-02 | Highlight follows; background play on Android |
| T-42 · Passage Guide locked to scroll | P1-03 | IntersectionObserver drives the guide; lock toggle |
| T-43 · "The Church in a Year" plan data | P1-04 | 365 entries reviewed; on Today |
| T-44 · Evening office (BCP 1979) | P1-05 | Correct for 30 sample dates against the lectionary |
| T-45 · Prayer rule builder | P1-05 | Create, reorder, pray, export |
| T-46 · Church-year companion with fasts | P1-06 | 2026–2030 dates verified against the Church Calendar API (CI) and published Orthodox calendars |
| T-47 · Unified notebook | P1-11 | Bible, episode and study notes in one list, tags, Markdown export |

---

## Definition of done (every task)

1. Behaviour matches the acceptance test, and the test is committed.
2. `tests/build_check.sh`, `smoke.js`, `lazy_pages.js`, `slop.js` and `a11y.js` pass.
3. No new runtime network calls.
4. `DESIGN.md` and the docs are updated if anything user-visible changed.
5. The change log entry is written in plain language.
