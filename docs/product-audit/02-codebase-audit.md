# 02 · Codebase audit

[← 01 Executive summary](01-executive-summary.md) · [Contents](README.md) · Next: [03 Bugs and issues →](03-bugs-and-issues.md)

## 1. Stack at a glance

| Layer | Technology | Notes |
|---|---|---|
| Web app | Vanilla ES5-style JavaScript (47 IIFE scripts, 10,720 lines), hand-written CSS (35 files, 3,612 lines), HTML pages | No framework, no bundler, no npm `package.json` |
| Build | `scripts/build_site.py` (Python 3) concatenates `src/` into one `site/index.html` | Deterministic, fails on unused or duplicated files and on id/file mismatch |
| Data | `src/data/*.json` inlined as `window.__NAME__`; large libraries in `site/bible/**.js` loaded on demand with `<script>` (JSONP-style `__BIB(...)`, `__FATH(...)`) | Works from `file://`, where `fetch()` and ES modules don't |
| Content generators | `tools/*.py` (≈40 scripts) from upstream public-domain/CC datasets | Upstream downloads are not in the repo |
| Android | Kotlin/Java WebView shell (2,195 lines): JS bridge, 10 home-screen widgets, notifications, file sync, study packs, self-updater | `minSdk`/`targetSdk` per `build.gradle.kts`; unit tests in `android/test/` (3 files) |
| iOS | PWA built by `scripts/build_pwa.py`: manifest, service worker, self-hosted fonts | "Add to Home Screen" install |
| Hosting | GitHub Pages (web app, study packs), GitHub Releases (APK) | Free |
| CI | `.github/workflows/checks.yml`: build, smoke, a11y (axe-core), visual, lazy, slop | Pull requests only; `release-on-merge.yml` tags and builds the APK |

## 2. Architecture

```mermaid
flowchart LR
  subgraph src["src/ (source)"]
    T[index.html template] --> B
    P[pages/*.html<br/>191 articles] --> B
    C[css/*.css x35] --> B
    J[js/*.js x47] --> B
    D[data/*.json x18] --> B
  end
  B[scripts/build_site.py] --> I[site/index.html<br/>6.7 MB]
  subgraph lib["site/ (static libraries, 139 MB)"]
    BI[bible/ 106 MB<br/>editions, orig, lex, fath, xref, texts]
    IM[img/ 33 MB, 344 webp]
  end
  I -->|script tags on demand| BI
  I --> IM
  I --> W[Web: GitHub Pages]
  I --> PWA[build_pwa.py → sw.js, manifest]
  I --> APK[prepare_assets.py → Android assets]
  APK --> AB[Bridge.kt: HCCApp.*]
  AB -.->|study packs from Pages| BI
```

**Runtime model.** Every page is an `<article id>` inside one `<main>`; `router.js` shows the one matching
`location.hash`. Episodes and season pages are stored as text inside `<script type="text/x-page">` and parsed on
first use (`pages-lazy.js`). Features attach to pages at start-up and communicate through ~46 `window.HCC*` globals
and custom events (`hcc:page`, `hcc:changed`). State lives in `localStorage` under `hcc.*` keys; `js/head/sync-clock.js`
wraps `Storage.prototype.setItem` to timestamp each key for merge-based sync.

### Composition of the built page

| Part | Size |
|---|---|
| Lazy episode/season text | 2,150 KB |
| Eager HTML (reference pages, hubs, partials, sprite) | 2,126 KB |
| Inline JSON data (`DATA`, `X`, `VOTD`, `IMG`, `PRAYERS`…) | 1,601 KB |
| JavaScript | 531 KB |
| CSS | 273 KB |
| **Total** | **6,682 KB** |

## 3. What is done well (keep it)

- **Verification in the build.** `tests/build_check.sh` checks that every doctrine-timeline, study and "what the churches
  teach" quotation matches its source text word for word (`tools/doctrines.py`, `tools/traditions.py`, `tools/studies.py`),
  that generated data is current, and that all 6,425 internal links resolve. This is rare and valuable. **Confirmed passing.**
- **Determinism and hygiene.** The build is byte-identical across runs and refuses orphaned or duplicated sources.
- **A written design contract** (`DESIGN.md`) with tokens, a ban list and a CI test (`tests/slop.js`) that enforces it on computed styles.
- **Escaping discipline.** Nearly every `innerHTML` site escapes data with an `esc()` helper. The two exceptions found are in [03](03-bugs-and-issues.md).
- **Privacy by design.** No analytics, no accounts, no third-party scripts at runtime in the APK and PWA (fonts are self-hosted there).
- **Offline everywhere**, including the Android study packs and PWA "save everything".
- **Clean crawl.** All 191 pages, phone and desktop: no page errors, no console errors, no failed requests, no horizontal overflow.

## 4. Findings

Severity: **High** (blocks scale or correctness), **Medium** (slows development or users), **Low** (hygiene).
Type: **Confirmed**, **Risk**, **Preference**.

### A-01 · Single-file page has reached its ceiling — High · Confirmed

*Where:* `scripts/build_site.py`, `src/index.html`. *Evidence:* 6.7 MB HTML; 27,860 DOM elements after start on
`#home`; `DOMContentLoaded` at 758 ms unthrottled and **3,019 ms at 4× CPU throttling** (mid-range phone), with
script only 0.37 s of that: the cost is HTML parsing and layout of pages the reader has not opened.
*Why:* the Android app loads from `file://`, where `fetch()` of local files is blocked, so everything was inlined.
*Consequence:* every new reference page adds to cold-start time for every user, on every platform.
*Fix:* see [13 · Option B](13-technical-architecture.md#option-b): keep the single shell, move reference pages and inline JSON to
on-demand `<script>` chunks (the same JSONP pattern already used for `site/bible/`), or serve the Android assets
through `WebViewAssetLoader` on `https://appassets.androidplatform.net/`, which lifts the `file://` restriction and allows `fetch()` and modules. *When:* P1.

### A-02 · Global-script coupling — Medium · Confirmed

46 `window.HCC*` globals, 32 separate `hashchange` listeners, script order in `src/index.html` is load-bearing
("put the script after anything it uses"). Features patch each other's DOM after the fact (e.g. `deuterocanon.js`
watches the Bible view with a `MutationObserver`). *Consequence:* changes have non-local effects; the lazy-page
system needed a dedicated equivalence test to be safe. *Fix:* a tiny router API (`HCC.route.on(pattern, fn)`), one
`hashchange` dispatcher, and an explicit module registry. No framework needed. *When:* P2, incrementally.

### A-03 · CSS "editions" cascade — Medium · Confirmed

35 stylesheets layered as successive editions (`new-look.css`, `new-look-bible.css`, `design.css` overriding earlier
files), **345 `!important` declarations**. `DESIGN.md §1.4` acknowledges tokens were redefined three times.
*Consequence:* the true value of a property is found only by reading the cascade end to end; redesign cost is high.
*Fix:* adopt `@layer` (base, components, features, design) so order is declared, then delete overridden rules per
component. A redesign (see [10](10-design-directions.md)) is the natural moment. *When:* with the redesign.

### A-04 · Duplicated helpers — Low · Confirmed

`esc()` is defined 35 times, `$`/`$$` and `load/save` wrappers in most files. Not a bug today (implementations are
identical except `media.js`/`series.js`, which turn `0` into `""`), but a security fix must be applied 35 times.
*Fix:* one `js/head/util.js` exposing `HCC.esc`, `HCC.attr`, `HCC.safeUrl`, `HCC.store`. *When:* P1, with BUG-01.

### A-05 · No unit tests for logic — Medium · Confirmed

The browser suites test pages, not functions. Sync merge (`sync.js: merge/combine`), reference parsing
(`HCCBible.parse`), Easter computation (`easter.js`), lectionary selection and the calendar rules have no direct tests.
These are exactly the pieces where a silent error damages trust or data. *Fix:* run the IIFEs in Node with a minimal DOM
stub, or extract pure functions; add table-driven tests (e.g. Easter dates 1900–2100 against a published table).
*When:* P1.

### A-06 · Test dependencies are ad hoc — Low · Confirmed

No `package.json`; CI installs `playwright@1.63.0` and `axe-core@4.10.3` with `--no-save`. Fine for CI, but local
runs need instructions and versions can drift between jobs. *Fix:* a `tests/package.json` with exact versions and a
lockfile. `tests/a11y.js` also exceeded 500 s locally (see [04](04-security-and-performance.md#perf-04)).

### A-07 · Data shape is implicit — Medium · Confirmed

`localStorage` keys (`hcc.bnotes`, `hcc.studies`, `hcc.notes`, `hcc.prayers.own`, `marks`, …) have no schema and no
version, and imports (`.study.json`, backups, transfer links) are trusted structurally. This is the root cause of
BUG-01 and SEC-01. *Fix:* a `schemas.js` with validators per key, a `v` field, and migration functions.
*When:* P0 for imports, P1 for the rest.

### A-08 · `localStorage` as the only database — Medium · Risk

Typical quota is 5 MB per origin. Each Bible note stores the verse text (`n.txt`) and a reference string; studies store
quotations. A heavy user with thousands of notes plus studies can approach the limit; `save()` swallows the
`QuotaExceededError` silently (`try{…}catch(e){}` in nearly every file), so writes would be lost without warning.
*Fix:* move user data to IndexedDB (already used for the sync handle), surface write failures, and show storage use in Settings. *When:* P1.

### A-09 · Content and code share one repository and one release train — Low · Preference

A typo fix in an episode tags a new APK version (`release-on-merge.yml`). Content editors must know the build.
Acceptable at this size. Revisit if contributors join: separate content packs from the shell with their own version.

### A-10 · Android shell — mostly sound — Low · Confirmed

- `allowFileAccess = true` on a WebView loading `file:///android_asset/` with a JS bridge: any script injection (BUG-01)
  can call every `@JavascriptInterface` method (`syncWrite`, `setLanguage`, `packRemove`, `saveFile`…). Fixing BUG-01
  removes the path; moving to `WebViewAssetLoader` (A-01) also lets you turn `allowFileAccess` off.
- `shouldOverrideUrlLoading` sends every non-`file:` URL to an external app: good.
- Study packs and the updater fetch over HTTPS from GitHub; packs are JavaScript executed in the app's origin with
  no integrity hash. Add SHA-256 per pack file to `manifest.js` and verify before use (P2).

### A-11 · Strings and localisation are spread across files — Low · Confirmed

UI translations live in `settings.js` (a 4-language dictionary inline), `strings-more.js`, `l10n.js` and Android
`res/values-*/`. Content translations in `content/l10n/`. Coverage is partial (the UI and selected content in
Spanish, Portuguese, French and Arabic). *Fix:* one message catalogue (`src/i18n/<lang>.json`) with a coverage report in CI.

## 5. Dependencies

| Dependency | Where | Status |
|---|---|---|
| Google Fonts (Literata, Source Sans 3, Atkinson Hyperlegible) | Web build only | Removed in APK/PWA builds (self-hosted). On the plain web page this sends visitors' IP addresses to Google; a 2022 Munich court ruling found that unlawful under GDPR without consent. Self-host everywhere (P1). |
| `qrcode-generator` (MIT) | Vendored as `js/qrcode.js` (57 KB) | Fine; lazy-load it only when a transfer link is made. |
| Playwright 1.63.0, axe-core 4.10.3 | CI | Pinned in workflow; move to a lockfile. |
| Python, Pillow | Build of PWA icons | Not pinned; add `requirements.txt`. |
| Android Gradle/Kotlin | `android/` | Not reviewed for CVEs here (no network build in this session). |

## 6. Maintainability score (subjective)

| Area | Score | Comment |
|---|---|---|
| Correctness safeguards | 4/5 | Build-time verification is exceptional; logic lacks unit tests |
| Readability | 3/5 | Dense one-line functions; good comments on intent |
| Modularity | 2/5 | Globals, ordering, DOM patching between features |
| Styling system | 2/5 | Good tokens, heavy cascade |
| Performance headroom | 2/5 | Single-file ceiling |
| Security posture | 3/5 | Careful escaping, two holes, implicit trust of imports |
| Documentation | 4/5 | `README`, `src/README`, `DESIGN.md` are clear and current |

See [13 · Technical architecture](13-technical-architecture.md) for the recommended path, which **does not** require a framework migration.
