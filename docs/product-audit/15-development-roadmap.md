# 15 · Development roadmap

[← 14 Data sources and licensing](14-data-sources-and-licensing.md) · [Contents](README.md) · Next: [16 Implementation tasks →](16-implementation-tasks.md)

## How to read this

| Priority | Meaning |
|---|---|
| **P0** | Critical: security, data integrity, content integrity. Do before anything else. |
| **P1** | High-impact: makes the app clearly better for most readers, or unblocks P2. |
| **P2** | Important: widens the audience or deepens study and prayer. |
| **P3** | Strategic: differentiators that take longer. |
| **P4** | Long-term or speculative. |

**Effort scale:**
- **S** is a day or less.
- **M** is 2–5 days.
- **L** is 1–3 weeks.
- **XL** is more than 3 weeks. These estimates assume one experienced developer working with agents.

**Complexity and impact** are rated Low, Medium or High.

**"Seen in"** names the competitors with the idea (see [06](06-competitor-analysis.md)).

Acceptance criteria are written so another agent can check them. Granular tasks are in [16](16-implementation-tasks.md).

Nothing here starts until you approve. The design items assume direction **E · Codex** ([10](10-design-directions.md)). If you choose another direction, P1-07 to P1-09 change shape but keep their place.

---

## Quick wins (under a day each, no design decision needed)

| ID | What | Why | Ref |
|---|---|---|---|
| QW-1 | Escape `it.type` and every study field; allow only `http(s):` links | Closes stored XSS | [BUG-01/02](03-bugs-and-issues.md#bug-01) |
| QW-2 | Clamp the Bible chapter before drawing the bar; toast on invalid reference | Wrong chapter titles | [BUG-03/04](03-bugs-and-issues.md#bug-03) |
| QW-3 | Fill the three empty Explore tiles; fix `&amp;` in the IMG credit | Visible defects on Home | [BUG-08/09](03-bugs-and-issues.md#bug-08) |
| QW-4 | Search: de-duplicate per page, separate metadata with a separator, count pages not paragraphs | Search looks broken | [BUG-06/07](03-bugs-and-issues.md#bug-06) |
| QW-5 | Onboarding text: "change everything later in Settings"; manifest "ten editions" | Wrong copy | [BUG-14/15](03-bugs-and-issues.md#bug-14) |
| QW-6 | Study chip row: sticky offset under the toolbar | Clipped controls | [09 · UX-05](09-ui-ux-audit.md) |
| QW-7 | `aria-label` on Fathers-count badges; `lang="grc"`/`lang="hbo"` on original words | Screen readers | [09 §3](09-ui-ux-audit.md#3-accessibility) |
| QW-8 | Fix the no-op ranking in `tools/fathers.py:70` (rank by work date) | Pseudepigrapha ranked first | [12 · INT-01](12-content-and-theological-integrity.md#int-01) |
| QW-9 | Add "My tradition" to Settings (reuse the onboarding picker) | Choice cannot be changed later | [09 · UX-11](09-ui-ux-audit.md) |
| QW-10 | `PRIVACY.md` and a Settings link: "This app collects nothing" | Play policy and trust | [SEC-08](04-security-and-performance.md) |

---

## P0 · Critical

### P0-01 · Close the study-import XSS and validate every import
- **What:** escape all study fields. Validate `.study.json`, backups and `#sync=` links against JSON Schemas before merging. Ask for confirmation, with a summary, before merging.
- **Why:** shared study files can run script, and on Android they can reach the native bridge.
- **Benefit:** readers can safely share studies, which is the basis of class mode (F-43).
- **Seen in:** every mature app sanitises imports.
- **Effort / complexity / impact:** M / Medium / High.
- **Depends on:** none.
- **Risk:** rejecting valid old backups. Mitigate with a schema written from real exports of past releases.
- **Approach:** a `schema.js` with a hand-written validator (no dependency); `esc()` everywhere in `navigation-studies.js`; a confirmation sheet.
- **Acceptance:**
  - The hostile `evil.study.json` from the audit does not execute.
  - Old backups from tags v1… still import.
  - Invalid files show a reason and change nothing.

### P0-02 · Correct the offline cache
- **What:** versioned, hashed names for data and Bible files. Drop `ignoreSearch`. Remove old caches on activation.
- **Why:** corrected Scripture and commentary never reach readers who already have them cached.
- **Benefit:** corrections reach everyone.
- **Seen in:** standard PWA practice.
- **Effort / complexity / impact:** S–M / Medium / High.
- **Depends on:** none.
- **Risk:** the first update re-downloads the caches. Acceptable.
- **Approach:** `build_pwa.py` writes a manifest of file hashes; the service worker uses `cache-name = hcc-data-<hash-of-manifest>`.
- **Acceptance:** changing one verse in `site/bible/kjv/*.js` and rebuilding means an installed PWA shows the new verse after one reload.

### P0-03 · Authenticity labels on every patristic excerpt
- **What:** carry `auth` into the commentary data. Show the labels in the verse panel. Rank genuine works first. Label "via the *Catena Aurea*".
- **Why:** the app's own standard is not applied where most readers meet the Fathers.
- **Benefit:** this is the reason a serious reader would trust this app over Catena.
- **Seen in:** no competitor does it, which is why it differentiates.
- **Effort / complexity / impact:** M / Medium / High.
- **Depends on:** QW-8.
- **Risk:** classifications contested by scholars. Use the existing register and link to its sources.
- **Approach:** see [12 · INT-01–03](12-content-and-theological-integrity.md#int-01).
- **Acceptance:**
  - A build test fails if any excerpt's work has no authenticity class.
  - No `Pseudo-` work is shown under a genuine author's name.

### P0-04 · No silent edition fallback
- **What:** when the Arabic edition lacks a book, say so and offer the alternative. Never switch silently.
- **Why:** this is a Scripture integrity issue.
- **Effort / complexity / impact:** S / Low / Medium.
- **Acceptance:** opening Tobit in the Van Dyck edition shows "This edition does not include Tobit" with a choice of editions.

### P0-05 · Storage failures are visible
- **What:** catch `QuotaExceededError`. Tell the reader and offer a backup.
- **Effort / complexity / impact:** S / Low / Medium.
- **Acceptance:** filling storage in a test shows a non-blocking warning, and no note is lost silently.

---

## P1 · High impact

### P1-01 · Berean Standard Bible (F-01)
- **What:** add the BSB as an edition and make it the default modern English text for "Protestant" and "Just exploring".
- **Why:** there is no readable modern translation today; this was the main gap against every competitor.
- **Seen in:** YouVersion, Bible Gateway and STEP all lead with modern translations.
- **Effort / complexity / impact:** S–M / Low / High.
- **Depends on:** P0-02, so the new files are cached correctly.
- **Risk:** naming. Do not rename or modify the text, per its terms.
- **Approach:** a new `tools/bsb.py` importer from the public-domain source ([14](14-data-sources-and-licensing.md)); same JSONP shape.
- **Acceptance:**
  - Every verse in the source file is present (the count matches the source; footnoted omissions such as Matthew 17:21 follow the BSB's own presentation).
  - A spot-check against bible-api for 100 random verses passes.
  - The credit line is shown.

### P1-02 · Read-along text-to-speech (F-02)
- **What:** play a chapter or prayer with device speech synthesis, highlight each verse, and allow speed and voice choice. On Android, use the native TTS through the bridge for background play.
- **Why:** audio is the most requested missing feature, and also an accessibility gain.
- **Seen in:** Dwell, YouVersion, Hallow.
- **Effort / complexity / impact:** M / Medium / High.
- **Risk:** voice quality varies by device. State that it uses the device's voice.
- **Acceptance:**
  - Play, pause and next work.
  - The highlight follows the verse being read.
  - Playback continues with the screen off on Android.

### P1-03 · Passage Guide locked to the text (F-04)
- **What:** the study panel follows the verse at the top of the reading area. It groups the Fathers by tradition and status and includes Greek, links, editions and notes.
- **Why:** turns study into a companion to reading ([09 · UX-06](09-ui-ux-audit.md)).
- **Seen in:** Olive Tree Resource Guide, Logos Passage Guide.
- **Effort / complexity / impact:** M–L / Medium / High.
- **Depends on:** P0-03; benefits from B6 in [13](13-technical-architecture.md).
- **Acceptance:**
  - Scrolling from verse 1 to 10 updates the guide without a tap.
  - Turning "Lock" off restores tap-to-select.
  - It works at 390 px as a drawer.

### P1-04 · "The Church in a Year" (F-20)
- **What:** a 365-day path through the series, paired with a Bible reading and a prayer each day, using the existing plans engine.
- **Why:** a guided year built Ascension's #1 launch; this app has the content.
- **Effort / complexity / impact:** S–M / Low / High.
- **Acceptance:**
  - The plan appears on Today.
  - Missed days do not "break" anything (no streak).
  - Progress is exported with backups.

### P1-05 · Daily Office and prayer rule (F-30, F-31)
- **What:**
  - Ordered offices (morning, evening, compline) assembled from public-domain texts for the Anglican, Roman (from public-domain sources) and Byzantine traditions.
  - A personal rule of prayer: the reader picks prayers and times.
- **Seen in:** Universalis, Divine Office, Coptic Reader, Hallow.
- **Effort / complexity / impact:** L / Medium / High.
- **Depends on:** P1-08 (Pray tab).
- **Risk:** licensing of modern office texts. Use only sources cleared in [14](14-data-sources-and-licensing.md).
- **Acceptance:**
  - Evening prayer for any date shows the right collect and psalms for the BCP 1979 lectionary.
  - A rule of five items can be built, reordered and prayed in Pray mode.

### P1-06 · Church-year companion (F-35)
- **What:** Today shows the season, the feast and the fast in the reader's tradition, with an explanation. This includes Orthodox and Oriental fasting guidance.
- **Seen in:** Synaxis, Orthos, Laudate.
- **Effort / complexity / impact:** M / Medium / Medium–High.
- **Acceptance:**
  - For 2026–2030, Western Easter, Orthodox Pascha, Advent, Great Lent and the Nativity Fast dates match the Church Calendar API and published Orthodox calendars.
  - Each item has an "explain" link.

### P1-07 · Design tokens and postures (Codex, Phase 1)
- **What:** add `--season` and badge tokens to `DESIGN.md` and the CSS. Define the Read, Study and Pray posture classes. Move page actions into a "⋯" menu ([UX-07](09-ui-ux-audit.md)).
- **Effort / complexity / impact:** M / Low / Medium.
- **Acceptance:**
  - The visual tests are updated and pass.
  - `slop.js` passes.
  - No page shows more than one primary and one secondary button above its content.

### P1-08 · New tab structure: Today · Bible · Pray · Library · You
- **What:** the IA in [11](11-information-architecture.md).
- **Why:** UX-01, UX-02 and UX-08.
- **Effort / complexity / impact:** M–L / Medium / High.
- **Depends on:** P1-07.
- **Risk:** existing readers lose their bearings. Show a one-time "What moved" sheet.
- **Acceptance:**
  - Every hash route from the previous release resolves.
  - The crawl finds 0 dead routes.
  - Today renders in under 300 ms after the shell.

### P1-09 · Search results page (UX-04)
- **What:** a full results page with scope chips and page-level counts. The current dropdown remains for quick jumps.
- **Effort / complexity / impact:** M / Medium / Medium.
- **Acceptance:** "Nicaea" returns each page once, the counts match the listed results, and the result URL is shareable.

### P1-10 · Faster start (Option B, steps B2 and B4)
- **What:** move data and pages out of the single file ([13](13-technical-architecture.md#option-b)).
- **Effort / complexity / impact:** L / Medium / High.
- **Acceptance:**
  - `DOMContentLoaded` under 1.2 s at 4× CPU slowdown.
  - Initial DOM under 5,000 nodes.
  - All existing tests pass.

### P1-11 · Unified notebook (F-50)
- **What:** one notebook for episode notes, Bible notes (`hcc.bnotes`) and study notes, with tags, search and export.
- **Effort / complexity / impact:** M / Medium / Medium.
- **Acceptance:** a note made in the Bible and a note made in an episode both appear in You › Notebook, filtered by tag, and export to Markdown together.

---

## P2 · Important

| ID | Item | Seen in | Effort | Impact | Depends on | Acceptance (summary) |
|---|---|---|---|---|---|---|
| P2-01 | Interlinear and reverse-interlinear reading modes (F-03) | STEP, BLB, Bible Hub | M | High for students | P1-10 | Toggle in the toolbar; Greek and Hebrew under each English word; `lang` set |
| P2-02 | Parallel view, 2–3 editions (F-07) | Bible Hub, Bolls, Olive Tree | S | Medium | none | Synchronised verses; phone shows 2 |
| P2-03 | "How the churches read this" panels on 30 contested passages (F-05) | none | L | High | P0-03 | Each panel quotes at least 3 traditions with sources |
| P2-04 | Doctrine hubs (Factbook) (F-10) and dispute ledger (F-65) | Logos Factbook | L | High | P1-09 | Every person, council and doctrine page lists all references in the app |
| P2-05 | Guided study paths (F-12); catechisms as navigable texts (F-13) | Ascension, BibleProject | M | Medium | none | 5 paths; Westminster, Orthodox Longer and Luther's Small Catechism navigable by question |
| P2-06 | Rosary and prayer-rope counters (F-32); examen (F-33) | Hallow, Laudate | S | Medium | P1-08 | Counter works offline, with no streaks |
| P2-07 | Intentions and spiritual journal (F-34) | Hallow, Glorify | M | Medium | P1-11 | Private and exportable |
| P2-08 | Recall practice on history (F-40) and memorisation (F-41) | Bible Memory, Bible Loop | M | Medium | none | Spaced-repetition queue from bookmarks; no badges |
| P2-09 | Optional end-to-end-encrypted sync (F-52) | YouVersion, Logos | L | Medium | P0-01, B5 | Server stores only ciphertext; file sync still works |
| P2-10 | Verse share cards with attribution (F-08 polish) | YouVersion | S | Medium | none | Every card names the edition |
| P2-11 | Oriental offices (Agpeya, Armenian Hours) | Coptic Reader | L | Medium | rights cleared ([14](14-data-sources-and-licensing.md)) | Only with a licence or a public-domain text |
| P2-12 | Arabic interface completeness and RTL audit | none in this niche | M | High for Arabic readers | none | axe RTL checks pass; every screen mirrored |

## P3 · Strategic

| ID | Item | Why | Effort | Risk |
|---|---|---|---|---|
| P3-01 | Source-only research assistant (F-60) | "Verified, not generated" made into a feature | L | Must pass the evaluation in [12 · AI](12-content-and-theological-integrity.md#ai) |
| P3-02 | Threads and knowledge-graph explorer (F-21, F-61) | Nobody exposes these links | L–XL | Graph UI complexity; start with "Threads" lists |
| P3-03 | Synchronised timeline: history × Scripture × doctrine (F-22) | Unique view | M | none significant |
| P3-04 | Liturgy across rites (F-63) | Extends `ref-rites` | L | Text licences |
| P3-05 | Class mode: shared study files, teacher notes (F-43) | Parishes and schools | M | Depends on P0-01 |
| P3-06 | Workspaces (F-51) | Research sessions | M | May need Option C if the state grows |
| P3-07 | Native iOS shell (13 §5) | Notifications, widgets, App Store | L | Review policies for "web wrapper" apps |
| P3-08 | Textual-variant notes (F-06) | Honesty about the text | M | Sources: public-domain apparatus only |

## P4 · Long-term

| ID | Item | Note |
|---|---|---|
| P4-01 | Biblical language primers (F-42) | Large content effort; partner with an open course |
| P4-02 | Interpretation through time (F-62) | Needs P2-03 and P3-01 first |
| P4-03 | Pilgrim mode (F-64) | Location stays on the device and is opt-in |
| P4-04 | More interface languages (French, Spanish, Portuguese, Syriac script) | Content stays English unless public-domain translations exist |

---

## Sequencing

```mermaid
gantt
  dateFormat  YYYY-MM-DD
  title Proposed order (relative; starts on approval)
  section P0
  QW-1..10 + P0-01..05      :p0, 2027-01-04, 10d
  section Foundation
  B1-B2 data out, LICENSES   :b2, after p0, 6d
  B3 Android origin (2 releases) :b3, after b2, 10d
  B4 page chunks             :b4, after b3, 5d
  section Product P1
  P1-01 BSB                  :after p0, 3d
  P1-07 tokens and postures  :t, after p0, 5d
  P1-08 new tabs + Today     :after t, 10d
  P1-03 Passage Guide        :after b4, 10d
  P1-02 TTS                  :after p0, 5d
  P1-05/06 Office + year     :after t, 15d
```

## Validation (before and after P1)

- **Five interviews per persona** ([11](11-information-architecture.md#personas)): show prototype E and the current app; ask them to find today's readings, read the Fathers on a verse, and pray evening prayer.
- **Measure:** time to each task, plus a simple post-task rating. No analytics in the app; this is done in sessions with consent.
- **Success:**
  - A reader finds today's readings in under 10 seconds.
  - A reader sees an authenticity label without help.
  - At least 4 of 5 readers prefer the new Today.
