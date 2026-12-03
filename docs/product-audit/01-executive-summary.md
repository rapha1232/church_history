# 01 · Executive summary

[← Contents](README.md) · Next: [02 Codebase audit →](02-codebase-audit.md)

## What the app is today

*History of the Christian Church* is an offline-first, account-free, ad-free reference and reading app that ships as one
web page (`site/index.html`, 6.8 MB built), an Android WebView app and an installable iPhone/iPad web app. It holds:

- **A narrative history** in 15 seasons and ~120 episodes, with footnotes, evidence labels, primary-source boxes and a cast of 262 people.
- **The Bible** in ten public-domain editions (KJV, WEB, Douay–Rheims, Brenton LXX, Clementine Vulgate, Greek LXX, Arabic Van Dyck and others), Greek and Hebrew word data with lexicons (STEPBible), cross-references (OpenBible.info), and **the Church Fathers on every verse** (HistoricalChristianFaith commentaries database).
- **Daily life**: lectionaries for Catholic, Orthodox, Anglican and Maronite use; a calendar of saints in seven traditions; 146 prayers from nine traditions; reading plans; widgets and daily notifications on Android.
- **Reference**: councils, heresies, creeds and confessions in full, a doctrine timeline, "what the churches teach" across seven traditions, apostolic succession, maps, a zoomable timeline, an animated map of the spread of Christianity, the full texts of Eusebius, Augustine's *Confessions*, Athanasius, Ephrem and more.
- **Your own work**: highlights and notes, bookmarks, tags, "Studies" (for/against evidence boards), Word and Markdown export, citation in four styles, sync through a file on Google Drive/Dropbox/OneDrive or a transfer link.

Its orientation, read from the content, is **historical and ecumenical**: it describes each tradition in its own
documents, labels evidence (documented / probable / disputed / legendary), checks quotations against sources at build
time, flags pseudonymous works, and keeps a public verification register. It gives unusual attention to the Eastern
churches (Maronite, Syriac, Coptic, Armenian, Ethiopian) and ships Arabic. It does not take a confessional side.

## The verdict

**This is already a better-made and more trustworthy product than most of the market, in a niche nobody else owns.**
No competitor combines a narrative church history, the Fathers on every verse, multi-tradition calendars and
prayer, and comparative doctrine with source verification, offline and free. The closest are Catena (patristic
commentary, no history, no citations of editions), Logos/Verbum (deep, but $50–$2,150 or a subscription), New Advent
(the texts, on a 1990s website) and Bible Hub (breadth, ads, no tradition awareness).

The engineering is disciplined for a vanilla-JS project: deterministic builds, build-time quotation verification,
a link checker, smoke, accessibility, visual-regression and "slop" tests in CI, a written design contract. The
crawl of all 191 pages found **zero JavaScript errors and zero failed requests**.

But it is not yet ready for "thousands of users" in public, for five reasons:

1. **A stored XSS in Study import** (P0, confirmed). A `.study.json` file, which the app invites readers to share
   with each other, can run arbitrary script on import. In the Android app that script can reach the native bridge
   (overwrite the reader's sync file, change settings). Links in studies also accept `javascript:` URLs. See [03 · BUG-01/02](03-bugs-and-issues.md#bug-01).
2. **The web app can serve stale Scripture and data forever** (P0). The service worker caches `bible/`, `img/` and
   `l10n/` under a fixed cache name, cache-first, ignoring query strings. Any correction to a Bible file, a commentary
   or a ready-made study never reaches someone who already cached it. See [04 · SEC-04](04-security-and-performance.md#sec-04).
3. **Integrity gaps where the app's own standards are not applied everywhere** (P1). Pseudonymous works such as the
   *Epistle to the Tarsians* appear in the verse commentary under "Ignatius of Antioch" with no authenticity label,
   although the app has that label and shows it elsewhere. See [12](12-content-and-theological-integrity.md).
4. **The single-file architecture is at its ceiling** (P1). 6.8 MB of HTML, ~28,000 DOM elements at start,
   3.0 s to `DOMContentLoaded` on a mid-range phone profile. Each new feature makes start-up slower. See [04](04-security-and-performance.md) and [13](13-technical-architecture.md).
5. **The breadth has outgrown the navigation** (P1). Some 60 tools sit behind "Library" and "Everything in the app".
   A newcomer and a seminarian get the same surface. See [09](09-ui-ux-audit.md) and [11](11-information-architecture.md).

## What it is missing, compared with the market

Things competitors' users treat as basic and this app lacks (verified by reading the code, see [07](07-competitive-feature-matrix.md)):

| Gap | Who has it | Why it matters here |
|---|---|---|
| **Audio** (Bible, prayers, episodes) | YouVersion, Dwell, Hallow, Ascension, Divine Office | Commuters, the visually impaired, prayer while walking. Text-to-speech can ship first at no cost. |
| **A modern readable translation** | Everyone | All English editions are 1611–1899 or the WEB. The **Berean Standard Bible** became public domain in 2023 and fills this gap legally. |
| **Structured daily prayer** (Hours, Agpeya, Rosary, Examen, prayer rule) | Universalis, iBreviary, Laudate, Hallow, Coptic Reader | The app has 146 prayers but no ordered office or routine builder. |
| **Learning loops** (memorisation, spaced repetition, quizzes) | Bible Memory apps, Bible Loop, Duolingo-style apps | The history is rich content for retrieval practice; nothing helps it stick. |
| **Interlinear and parallel reading as views** | STEP, Blue Letter Bible, Bible Hub, Olive Tree | Word data exists per verse in a side panel; not as a reading mode. |
| **Low-friction sync** | YouVersion, Logos, Hallow | File-based sync is clever and private but works automatically only on Android and Chromium desktop. |

## What it could become

A **trustworthy map of the Christian tradition**: one connected library where a verse leads to the Fathers who read it,
the councils that argued over it, the prayers that quote it, the feasts that proclaim it, and what each church teaches
about it today, with every claim sourced and every disagreement shown honestly. Its differentiators should be:

- **Verified, not generated.** Every quotation checked; every attribution labelled; every disputed claim marked. In a
  market where AI chat apps misquote Scripture 15–60% of the time ([Christian Post, 2026](https://www.christianpost.com/news/ais-bible-misquotes-range-from-15-to-60-youversion-ceo.html)), this is the moat.
- **All the churches, in their own words.** Catholic, Orthodox, Oriental, Protestant, Anglican, side by side, with the
  Eastern churches first-class rather than an appendix.
- **Free, private, offline.** No ads, no account required, no tracking: the opposite of the most common complaints in
  the category (ads in chapter views, paywalls on translations, subscriptions; see [05](05-market-research.md)).
- **A knowledge graph, made visible.** The data already links people, places, councils, verses and texts. Exposing that
  as navigation (a "thread" through any topic) is the feature no competitor has. See [08 · P3](08-feature-recommendations.md).

## Decisions I need from you

These shape everything after P0 and should not be made by an agent:

1. **Design direction.** Four distinct directions and a recommended hybrid are prototyped in [`design-previews/`](design-previews/index.html). My recommendation: **E, "Codex"** (Classical restraint for reading, Academic density for study, Contemplative mode for prayer). See [10](10-design-directions.md).
2. **Scope.** Stay a *history-first* app with Bible and prayer as companions, or become a *general Christian platform*
   in which history is one pillar? The roadmap is written for the second, gated so that the first remains coherent.
3. **Orientation statement.** Publish the app's stance (historical, ecumenical, non-confessional, sources first) as a
   one-page charter. It protects the project when content is challenged. Draft in [12](12-content-and-theological-integrity.md#charter).
4. **Accounts and cloud.** Keep account-free (current), or add *optional* end-to-end-encrypted sync? Recommendation: keep
   the file sync, add optional passkey-based sync later (P2), never require it.
5. **AI.** Recommendation: **no generative chat**. Retrieval-only "find the sources" search over the app's verified
   corpus (P3), every answer a list of citations. See [12 · AI](12-content-and-theological-integrity.md#ai).
6. **Money.** Hosting is near-free today (GitHub Pages). Recommendation: stay free, add optional donations; never ads.

## Fix now (this week)

| ID | What | Effort |
|---|---|---|
| [BUG-01](03-bugs-and-issues.md#bug-01) | Escape `it.type` in study items; validate imported studies against a schema | 2 h |
| [BUG-02](03-bugs-and-issues.md#bug-02) | Allow only `http(s):` in study links | 30 min |
| [SEC-04](04-security-and-performance.md#sec-04) | Version the PWA data cache; stop `ignoreSearch` | 2 h |
| [BUG-03](03-bugs-and-issues.md#bug-03) | Clamp the Bible chapter before drawing the bar; report invalid references | 1 h |
| [BUG-05](03-bugs-and-issues.md#bug-05) | Authenticity labels in the verse commentary | 3 h |
| [SEC-01](04-security-and-performance.md#sec-01) | Schema-check backups and transfer links before merging | 4 h |

Total about two working days. Details and acceptance criteria in [16](16-implementation-tasks.md).
