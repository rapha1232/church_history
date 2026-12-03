# 03 · Bugs and issues

[← 02 Codebase audit](02-codebase-audit.md) · [Contents](README.md) · Next: [04 Security and performance →](04-security-and-performance.md)

Every item here was reproduced in Chromium against `site/index.html` built from commit `03928d2`, unless marked
**Risk**. Severity: **Critical** (security or data loss), **High** (wrong content or broken core flow), **Medium**
(visible defect, workaround exists), **Low** (polish). Priority maps to the [roadmap](15-development-roadmap.md).

| ID | Title | Severity | Priority | Status |
|---|---|---|---|---|
| [BUG-01](#bug-01) | Study import executes script (stored XSS) | Critical | P0 | Confirmed |
| [BUG-02](#bug-02) | Study links accept `javascript:` URLs | Critical | P0 | Confirmed (href); execution platform-dependent |
| [BUG-03](#bug-03) | Bible bar shows a chapter that does not exist ("John 99" over John 21) | High | P0 | Confirmed |
| [BUG-04](#bug-04) | Bible deep links are erased from the address bar and history; invalid ones fail silently | High | P1 | Confirmed |
| [BUG-05](#bug-05) | Pseudonymous works shown under the real Father's name in verse commentary | High | P0 | Confirmed |
| [BUG-06](#bug-06) | Search shows duplicate results and run-together metadata | Medium | P1 | Confirmed |
| [BUG-07](#bug-07) | Search group counts are paragraph hits, labelled as episodes | Medium | P1 | Confirmed |
| [BUG-08](#bug-08) | Three Home "Explore" tiles have empty images | Medium | P1 | Confirmed |
| [BUG-09](#bug-09) | Literal `&amp;` in an image credit | Low | P2 | Confirmed |
| [BUG-10](#bug-10) | Arabic edition silently switches to KJV+A for deuterocanonical books | Medium | P1 | Confirmed |
| [BUG-11](#bug-11) | Unknown routes silently show Home | Low | P2 | Confirmed |
| [BUG-12](#bug-12) | Writes to storage fail silently when full | High | P1 | Risk |
| [BUG-13](#bug-13) | "Merge from a file" merges without confirmation or validation | High | P0 | Confirmed |
| [BUG-14](#bug-14) | Onboarding says settings are "under Aa" | Low | P2 | Confirmed |
| [BUG-15](#bug-15) | PWA manifest says "nine editions" | Low | P2 | Confirmed |
| [BUG-16](#bug-16) | Native `alert`/`confirm`/`prompt` dialogs in sync and import flows | Low | P2 | Confirmed |

---

<a id="bug-01"></a>
## BUG-01 · Study import executes script (stored XSS)

- **Severity:** Critical · **Priority:** P0 · **Status:** Confirmed
- **Where:** `src/js/navigation-studies.js:274` (`itemHTML`), import at `:431–437`, `addStudy` at `:442`.
- **Problem:** Each evidence item renders as `'<li class="st-it t-' + it.type + …`. `it.type` is not escaped. An imported
  study can set `type` to `x" onmouseover="…" style="position:fixed;inset:0"`, which closes the attribute and adds an
  event handler that covers the screen. Import performs no schema validation (`Array.isArray(o.study.sides)` only).
- **Why it matters:** Studies are designed to be shared ("Share as a file" → another reader imports). Script runs in the
  app's origin: it can read every note, prayer and study in `localStorage`, send them anywhere, and in the Android app
  call the native bridge (`HCCApp.syncWrite` can overwrite the reader's sync file on Google Drive with garbage, which
  then propagates to their other devices).
- **Reproduce:**
  1. Save as `evil.study.json`:
     ```json
     {"app":"church-history","kind":"study","v":1,"study":{"title":"Evil","sides":[{"label":"For","items":[{"id":"a","type":"x\" onmouseover=\"window.__pwn=1\" style=\"position:fixed;inset:0;z-index:99999","title":"t"}]},{"label":"Against","items":[]}]}}
     ```
  2. Open `#studies` → **Import a study file** → choose it.
  3. Move the mouse anywhere. `window.__pwn === 1`. (Verified in Chromium with Playwright.)
- **Fix:**
  1. Render with `esc()` and whitelist: `var ty = TYPES[it.type] ? it.type : "note";`.
  2. Validate imports against a schema (types, string lengths, allowed keys, id format, item count ≤ 500), dropping unknown fields.
  3. Add a test that imports a hostile fixture and asserts no attribute other than the expected ones on `.st-it`.
- **Acceptance:** importing the fixture above renders a plain "Note" item; no inline event attributes exist anywhere under `#studies` (`[on*]` query returns 0).

<a id="bug-02"></a>
## BUG-02 · Study links accept `javascript:` URLs

- **Severity:** Critical · **Priority:** P0 · **Status:** Confirmed (attribute); execution depends on platform (**Risk**)
- **Where:** `src/js/navigation-studies.js:267`: `'<a href="'+esc(it.url)+'" target="_blank" …>'`.
- **Problem:** `esc()` stops attribute break-out but not dangerous schemes. The import test produced
  `href="javascript:window.opener=null;window.__pwn2=1"`. In a desktop browser `target=_blank` with `noopener` limits the
  damage; in the Android WebView, which has no multi-window support, `_blank` navigations load in the same view, so the
  script would run in the app's origin. The "Add evidence → Link" form accepts the same input.
- **Fix:** one shared `safeUrl(u)` that returns the URL only if `new URL(u).protocol` is `http:` or `https:` (and `mailto:` if wanted), else `""`. Use it in every place user or imported data becomes an `href` (search for `href="'+esc(`).
- **Acceptance:** a link item with `javascript:`, `data:` or `vbscript:` renders as plain text; unit test for `safeUrl`.

<a id="bug-03"></a>
## BUG-03 · Bible bar shows a chapter that does not exist

- **Severity:** High · **Priority:** P0 · **Status:** Confirmed
- **Where:** `src/js/bible.js:130` calls `setBar()` before the chapter is clamped at `:137`.
- **Problem:** Opening `#bible~kjv~JOH~99~1` shows **"John 99"** in the book button while the text and the large numeral are
  John 21. `#bible~kjv~PSA~151~1` shows "Psalms 151 · KJV" over the text of Psalm 150 (the KJV has no Psalm 151;
  the LXX does). Screenshot: the pill reads "John 99" above "JOHN 21". Anything that builds links (widgets, studies, citations
  from other apps) can produce such references.
- **Fix:** clamp `st.c` before `setBar()`; if the requested chapter does not exist in the edition, show a one-line notice
  ("The King James Version has 150 Psalms; Psalm 151 is in the Septuagint. Open it there?") with an action.
- **Acceptance:** for every edition, `#bible~ed~BOOK~(max+1)~1` shows the last chapter in both bar and text, plus the notice.

<a id="bug-04"></a>
## BUG-04 · Bible deep links are erased and invalid ones fail silently

- **Severity:** High · **Priority:** P1 · **Status:** Confirmed
- **Where:** `src/js/bible.js:1559`: `history.replaceState(null, "", "#home"); go(…)`, then `go()` sets `location.hash = "bible"`.
- **Problem:**
  1. After opening `#bible~web~ROM~8~28`, the address bar shows `#bible`. Copying the URL, bookmarking it in the browser,
     or reloading loses the passage (it is restored from `localStorage`, so on another device it opens wherever that device was).
  2. The history entry of the deep link is replaced by `#home`, so **Back** from the Bible goes to Home, not to where the reader came from.
  3. An unknown book (`#bible~kjv~XXX~1~1`) leaves the reader on Home with no message (`go()` returns `false`).
- **Fix:** make the canonical Bible URL carry its state (`#bible/kjv/JHN.3.16`, OSIS-style), update it with `replaceState` as the reader
  moves, and show an inline "We couldn't find that passage" with the parsed attempt and a picker.
- **Acceptance:** the address bar always reflects the passage shown; reload restores it on any device; Back returns to the previous page; invalid references show a message.

<a id="bug-05"></a>
## BUG-05 · Pseudonymous works shown under the real Father's name in verse commentary

- **Severity:** High (content integrity) · **Priority:** P0 · **Status:** Confirmed
- **Where:** verse commentary in `src/js/bible.js` (`FATH` rendering, `:255–260`) and `bible-extras.js`; data in `site/bible/fath/*.js`.
  The authenticity labels in `src/js/authenticity.js` are applied only in `texts-reader.js` and Studies (`navigation-studies.js:255`).
- **Problem:** The first entry on John 1:1 is attributed to **"Ignatius of Antioch"**, from the *Epistle of Pseudo-Ignatius to the Tarsians*,
  which the app's own authenticity entry `ignlong` describes as a 4th-century composition that "is not evidence for the beliefs of the
  early 2nd century". 21 commentary entries have "Pseudo" in the work title; other spurious or doubtful works (e.g. those catalogued
  under Pseudo-Dionysius, the Pseudo-Clementines, the Apostolic Constitutions) may appear without it.
- **Root cause in the data tool:** `tools/fathers.py:70` sorts excerpts by the folder author's year (a no-op conditional), so the 4th-century
  pseudepigraphon ranks as if written c. 110 and is shown *first*. See [12 · INT-01](12-content-and-theological-integrity.md#int-01).
- **Why it matters:** the app's credibility rests on exactly this distinction; an apologist quoting from the commentary panel would be misled.
- **Fix:** run `HCCAuth.match(author, work)` on each commentary entry and show the label inline (e.g. "Not by Ignatius: 4th-century expansion"),
  sort spurious entries after genuine ones, and add a build check in `tools/fathers.py` that every work is mapped to an authenticity class or explicitly marked genuine.
- **Acceptance:** no commentary entry for a work classed `spurious` or `disputed` renders without its label; a build test enumerates works without a class.

<a id="bug-06"></a>
## BUG-06 · Search shows duplicate results and run-together metadata

- **Severity:** Medium · **Priority:** P1 · **Status:** Confirmed ([screenshot](screenshots/search-desktop.jpg))
- **Where:** `src/js/search.js:21–34` (index built from `textContent`), `:103` (up to two hits per page allowed).
- **Problem:** Searching "Nicaea" lists "S4 · E6 The road to Nicaea and the Creed of 325" **twice with the same snippet**
  (the synopsis appears both in the hero and in the body). The third result reads "c. 325–3613 minPrevious: The road to Nicaea…":
  `textContent` joins block elements with no separator, producing "361" + "3 min" + "Previous:".
- **Fix:** index only body paragraphs (exclude `header`, `.upnext`, hero meta); collapse hits with identical snippets; build snippets
  from `innerText`-like text by inserting spaces between block children.
- **Acceptance:** no two results in one group have the same title and snippet; no snippet contains a digit run-on across elements (test: "Nicaea", "Chalcedon", "Luther").

<a id="bug-07"></a>
## BUG-07 · Search group counts are paragraph hits

- **Severity:** Medium · **Priority:** P1 · **Status:** Confirmed
- **Where:** `src/js/search.js:105`: `counts.push([…, list.length])` and the header `<span>` use the number of matching paragraphs.
- **Problem:** "Episodes 142" for "Nicaea" although the series has about 120 episodes. The filter chip shows the same number.
- **Fix:** count distinct pages (`new Set(list.map(h => h.e.act.art)).size`); show "142 passages in 23 episodes" if both are useful.

<a id="bug-08"></a>
## BUG-08 · Three Home "Explore" tiles have empty images

- **Severity:** Medium · **Priority:** P1 · **Status:** Confirmed
- **Where:** Home, "Explore" shelf: tiles for **Master chronology**, **Image atlas** and **The councils** render `<img src="">` (found by the crawl on both phone and desktop).
- **Problem:** blank coloured tiles among illustrated ones; `src=""` is invalid markup and some browsers request the page URL for it.
- **Fix:** assign an image key from `IMG.json` (the timeline and councils pages have suitable images) or render the `.th none` variant the code already supports for tools without pictures.

<a id="bug-09"></a>
## BUG-09 · Literal `&amp;` in an image credit

- **Severity:** Low · **Status:** Confirmed · **Where:** `src/data/IMG.json:662`, `"a": "Jules &amp; Jenny from Lincoln, UK"`, shown escaped again on `#ref-images` as "Jules &amp; Jenny".
- **Fix:** store plain text in data; add a build check that rejects `&[a-z]+;` in JSON string values.

<a id="bug-10"></a>
## BUG-10 · Arabic edition silently switches to KJV+A for deuterocanonical books

- **Severity:** Medium · **Status:** Confirmed · **Where:** `bible.js: go()`, the `alt` fallback.
- **Problem:** `#bible~arb~TOB~1~1` opens Tobit in "KJV+A" with no notice, so an Arabic reader suddenly sees English.
  The Van Dyck Bible has no deuterocanon; the fallback is reasonable, the silence is not.
- **Fix:** a one-line notice ("Tobit is not in the Van Dyck Bible. Showing the KJV with Apocrypha.") and, longer term, an Arabic
  deuterocanon source (see [14](14-data-sources-and-licensing.md)).

<a id="bug-11"></a>
## BUG-11 · Unknown routes silently show Home

`#nonexistent-page` shows Home with the unknown hash still in the address bar. Old links (renamed pages) will look like the app
"forgot" them. **Fix:** a not-found state with search prefilled from the hash and a redirect table for renamed ids.

<a id="bug-12"></a>
## BUG-12 · Writes to storage fail silently when full

- **Severity:** High · **Status:** Risk (not reproduced; quota not reached in testing)
- **Where:** almost every `save()`/`put()` helper wraps `localStorage.setItem` in `try{}catch(e){}`.
- **Problem:** with a ~5 MB quota and notes that store verse text, a heavy user can exceed the limit; new notes then vanish with no message.
- **Fix:** central `store.set` that reports `QuotaExceededError` with a toast and a link to Settings → storage; move user data to IndexedDB (A-08).

<a id="bug-13"></a>
## BUG-13 · "Merge from a file" merges without confirmation or validation

- **Severity:** High · **Priority:** P0 · **Status:** Confirmed by reading `src/js/sync.js:146–152`.
- **Problem:** the transfer-link path asks "Add the notes… from your other device?"; the file path does not. Both accept any key that
  `mine()` allows (`hcc.*`, `theme`, `marks`) with any value, so a crafted backup can replace studies with hostile ones (BUG-01) or corrupt
  JSON values that other features then fail to parse (most `load()` helpers fall back to defaults, which **silently discards** the user's data on next save).
- **Fix:** validate each key against its schema (A-07) before merging; show a summary ("12 notes, 1 study, 3 settings") and ask; keep an automatic pre-merge backup that can be restored for 7 days.

<a id="bug-14"></a>
## BUG-14 · Onboarding says settings are "under Aa"

`src/js/look.js:38`: "You can change everything later under Aa." Since the navigation redesign (DESIGN.md §4), language and other settings are under the gear; Aa holds only reading options. **Fix:** "…later in Settings (the gear) and Aa (reading)."

<a id="bug-15"></a>
## BUG-15 · PWA manifest says "nine editions"

`scripts/build_pwa.py:26` description: "with the whole Bible in nine editions" (the app now has ten). **Fix:** derive the count from `site/bible/manifest.js` at build time.

<a id="bug-16"></a>
## BUG-16 · Native dialogs in sync and import

`sync.js` and `cast-maps-notebook.js` use `alert()`, `confirm()` and `prompt()`. They break the visual language, cannot be styled for
RTL/Arabic, and in some WebViews are suppressed. **Fix:** the app already has a dialog component (`navigation-studies.js: dialog()`); use it.

---

## Not bugs, but checked

- **Crawl:** 191 pages × 2 viewports, no JS errors, no 4xx/5xx, no overflow, all images load except BUG-08.
- **Unknown sub-routes** (`#ref-fathers~nope~99`, `#ref-spread~99999`, `#ref-calendar~nonsense`, `#prayers~zzz`, `#studies~nope`) fall back to the page without errors.
- **Hash injection** (`#ref-people~<img onerror>`, `#search=<b>`) did not execute or render markup.
- **Smoke, lazy-pages and slop suites:** pass.
