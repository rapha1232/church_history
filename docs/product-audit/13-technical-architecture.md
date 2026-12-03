# 13 · Technical architecture

[← 12 Content and theological integrity](12-content-and-theological-integrity.md) · [Contents](README.md) · Next: [14 Data sources and licensing →](14-data-sources-and-licensing.md)

You asked for no framework migration unless it shows a clear benefit. This document compares three options against the measured problems in [02](02-codebase-audit.md) and [04](04-security-and-performance.md). It recommends the one that changes least.

## 1. The constraints that matter

| Constraint | Source | Implication |
|---|---|---|
| Offline-first, three shells: web/PWA, Android WebView (`file:///android_asset`) and iOS home-screen web app | `README.md`, `android/`, `build_pwa.py` | Whatever loads code or data must work from `file://` on Android, or the Android shell must stop using `file://` |
| No server, GitHub Pages hosting | `release-on-merge.yml` | Static files only |
| One maintainer and agents, deterministic builds, strong CI | git history, `tests/` | Prefer small reversible steps over rewrites |
| 6.8 MB single HTML page, ~28k DOM nodes at start, 3.0 s `DOMContentLoaded` at 4× CPU slowdown | [04 · Performance](04-security-and-performance.md) | Start-up cost grows with every feature |
| 46 `window.HCC*` globals, 32 `hashchange` listeners, ES5 IIFEs | [02 · A-02](02-codebase-audit.md) | Coupling, but explicit and grep-able |

## 2. Options

### Option A · Keep the single file and optimise it

- Move more episode and reference HTML into `<script type="text/x-page">` lazy blocks. The mechanism exists and `tests/lazy_pages.js` covers it.
- Move rarely used inline JSON (`X*.json`, `WORLD.json`, `SPREAD.json`) out of the page into `site/data/*.js` JSONP files, the same pattern as `site/bible/`.

| | |
|---|---|
| Gain | Perhaps −40% of start-up parse; no new concepts |
| Limits | The page still holds every script; JSONP-from-`file://` stays the data protocol; no CSP possible with inline handlers and data |
| Effort | 3–5 days |

<a id="option-b"></a>

### Option B · Static chunks, served properly, without a framework (recommended)

Keep vanilla JS and the existing modules. Change how the app is **served and loaded**:

1. **Android: `WebViewAssetLoader`** (AndroidX WebKit). Serve `android_asset/site/` at `https://appassets.androidplatform.net/`. This gives a real origin, so:
   - `fetch()` and ES modules work;
   - `allowFileAccess` and `allowFileAccessFromFileURLs` can be switched off (closes part of [SEC-03](04-security-and-performance.md#sec-03));
   - a Content-Security-Policy can be set.

   About 50 lines of Kotlin in `MainActivity.kt`.
2. **Split the page.** `index.html` holds only the shell, Today and the router. Episodes, reference pages and data become static files fetched on first use:
   - `pages/*.html`
   - `data/*.json`
   - `js/*.js`

   `build_site.py` already assembles these pieces; it would write them as files instead of inlining them. The PWA service worker precaches the shell and caches chunks with **versioned names** (content hash in the filename), which fixes [SEC-04](04-security-and-performance.md#sec-04) as a by-product.
3. **Modules gradually.** New code is written as ES modules (`type="module"`, which works in any Android System WebView from Chrome 61 and in iOS Safari 11+). The existing IIFEs stay and are converted only when touched. A ~40-line event bus replaces new `hashchange` listeners with a single router dispatch.
4. **Storage.** Notes, highlights and studies move from `localStorage` to IndexedDB through a ~100-line wrapper, with a one-time migration. `localStorage` stays for settings. This removes the ~5 MB quota risk ([BUG-12](03-bugs-and-issues.md#bug-12)) and allows larger notebooks. Sync and export formats stay unchanged.
5. **Schemas.** JSON Schemas for study files, backups and transfer links, checked on import ([SEC-01](04-security-and-performance.md#sec-01), [BUG-01](03-bugs-and-issues.md#bug-01)). The same schemas document the data shapes ([02 · A-07](02-codebase-audit.md)).
6. **Tests.** Add `node --test` unit tests for pure logic: calendar computations, Bible reference parsing, merge sync and search ranking. This needs no new dependencies. Pin the test tools in a `package.json` devDependencies block ([02 · A-06](02-codebase-audit.md)).

| | |
|---|---|
| Gain | Start-up becomes the shell only. The expected `DOMContentLoaded` is well under 1 s at 4× slowdown; to be measured after step 2. Also gives CSP, cache correctness and room for the new Today, Pray and Passage Guide work. |
| Risks | Android migration of stored data: `localStorage` is per-origin, so moving from `file://` to `https://appassets…` **loses existing data** unless migrated. Fix: on first launch on the new origin, the app asks the native bridge for a backup made on the old origin, using the existing backup format. Ship a release that writes this backup *before* the release that switches origin. |
| Effort | 2–3 weeks in steps, each releasable |

### Option C · Migrate to a framework (Svelte/Preact + Vite, or similar)

| | |
|---|---|
| Gain | Components, reactive state, tooling ecosystem |
| Cost | Rewrite of 10,700 lines of JS and 3,600 lines of CSS; every visual and smoke test baseline re-recorded; months of parallel maintenance; a build toolchain and dependency updates where today there are none |
| What it would fix that B does not | Little for this app: most screens are documents, not interactive state machines. The interactive parts (Bible panel, studies, notebook, calendar) are a few thousand lines and manageable as modules. |
| Verdict | **Not recommended now.** Revisit only if a P3 feature such as workspaces or class mode needs complex shared state *and* Option B's modules prove insufficient. |

## 3. Recommendation

**Option B, in this order.** Each step is releasable and reversible:

| Step | What | Unblocks | Effort |
|---|---|---|---|
| B0 | P0 fixes: XSS, cache naming, schema checks ([16](16-implementation-tasks.md)) | Safety | 2 days |
| B1 | `LICENSES.md`, privacy statement, CSP report-only on the web build | Trust | 1 day |
| B2 | Data out of the page (Option A's second bullet) as JSON files with hashed names | −1.6 MB start-up | 3 days |
| B3 | Android backup-before-migration release, then `WebViewAssetLoader` | Real origin, CSP, `fetch` | 4 days and one release cycle |
| B4 | Page chunks loaded on demand; service-worker precache manifest | Fast start | 4 days |
| B5 | IndexedDB for notes and studies, with migration | Large notebooks | 3 days |
| B6 | ES-module event bus and router dispatch for new screens (Today, Pray, Guide) | Redesign Phase 2 | 2 days |

## 4. Optional cloud sync (later, never required)

Today, sync goes through a file (Android or the Chromium File System Access API) or a transfer link. This is private and works, but is manual on iOS.

If an automatic option is wanted (P2, F-52):

- **Model:** end-to-end encrypted blobs. The device encrypts the merged backup (existing format) with a key derived from a passkey or passphrase. The server stores opaque blobs keyed by a random ID and never sees content.
- **Hosting:** any object store with a minimal API, such as Cloudflare R2 with a Worker, or Supabase storage. Cost is near zero at this scale.
- **Failure mode:** if the server disappears, file sync keeps working. No content is ever locked in.
- **Do not** add accounts with email and profiles. The privacy promise is a feature.

## 5. iOS

The home-screen web app works. It lacks:
- notifications (web push works on iOS 16.4+ for installed web apps);
- widgets;
- App Store discoverability.

A thin native shell (Capacitor, or a Swift `WKWebView` using the same Option B static files) is **P3**. It reuses the Android bridge contract (`HCCApp.*`) as a TypeScript interface.

## 6. What not to change

- The **data pipeline in `tools/`** and build-time verification: the most valuable code in the repository.
- **Hash routes**: they are stable public URLs that people have bookmarked and cited.
- **`DESIGN.md` and the slop test**: they keep quality from drifting.
- **No runtime third-party calls**: see [14](14-data-sources-and-licensing.md).
