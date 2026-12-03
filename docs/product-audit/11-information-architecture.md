# 11 · Information architecture

[← 10 Design directions](10-design-directions.md) · [Contents](README.md) · Next: [12 Content and theological integrity →](12-content-and-theological-integrity.md)

## 1. Today's structure

Read from `src/pages/` and the hub pages (`hubs/library.html`, `hubs/series.html`, `hubs/studies.html`, `hubs/prayers.html`):

```mermaid
graph TD
  T[Tab bar] --> H[Home: season hero, Explore shelf]
  T --> S[Series: 15 seasons, ~120 episodes, Parts III–IV]
  T --> B[Bible: reader, study panel, chips]
  T --> ST[Studies]
  T --> L[Library]
  L --> L1[Yours: Studies, Notebook, Plans, Settings, Bookmarks]
  L --> L2[Prayer: Prayers]
  L --> L3[Timelines and calendars: timeline, zoom, calendar, OTD, Easter]
  L --> L4[People and places: people, writers, places, atlas, succession, tree]
  L --> L5[Councils and doctrine: councils, council map, doctrines, heresies, controversies, debates, compare, traditions, churches, rites, Maronite]
  L --> L6[Texts and sources: texts, originals, docs, side by side, Fathers, bibliography]
  L --> L7[Worship and art: icons, buildings, gallery, images]
  L --> L8[Pictures]
  L --> L9[Bible companions: arcs, canon, deuterocanon, maps]
  L --> E[Everything in the app: ~60 tools]
```

**Problems** (see [09](09-ui-ux-audit.md)):
- Prayer, a daily activity, is two levels deep.
- "Yours" mixes personal data with Settings.
- Library groups pages by *format* ("Texts and sources", "Pictures") rather than by the reader's question.
- Studies has a tab, though most readers have none; Prayer has no tab, though most readers pray.

## 2. Proposed structure

Five tabs: **Today · Bible · Pray · Library · You.** Search is global.

```mermaid
graph TD
  T[Tab bar] --> TD[Today]
  T --> B[Bible]
  T --> P[Pray]
  T --> L[Library]
  T --> Y[You]
  TD --> TD1[Continue: episode, chapter, study, plan]
  TD --> TD2[Today in the Church: feast, season, fast, in my tradition]
  TD --> TD3[Readings: lectionary of my tradition]
  TD --> TD4[Pray now: office or prayer for this hour]
  TD --> TD5[From the history: on this day, next in series]
  B --> B1[Reader: Read / Guide]
  B --> B2[Passage guide: Fathers, Greek/Hebrew, links, editions, notes]
  B --> B3[Plans, canon, arcs, maps]
  P --> P1[Offices: morning, evening, compline, Agpeya hours]
  P --> P2[My rule of prayer]
  P --> P3[Prayers by tradition and need]
  P --> P4[Calendar and fasts]
  P --> P5[Rosary, prayer rope, examen]
  L --> L0[Series: 15 seasons]
  L --> LW[Who? People, Fathers, saints, succession]
  L --> LN[When? Timeline, councils in time, Easter]
  L --> LT[What do the churches teach? Doctrines, traditions, creeds, heresies, debates]
  L --> LP[Where? Maps, spread, places]
  L --> LS[Read the sources: texts, originals, documents]
  L --> LA[Worship and art: icons, buildings, rites]
  Y --> Y1[Notebook: notes, highlights]
  Y --> Y2[Studies]
  Y --> Y3[Bookmarks and plans]
  Y --> Y4[Settings, sync, packs]
```

### Old to new mapping

Every existing hash route keeps working. Only the hub pages and the tab bar change.

| Today | Moves to | Route change |
|---|---|---|
| Home (`#home`) | Today | `#home` stays as an alias of `#today` |
| Series tab (`#series`) | Library › Series, plus "Continue" on Today | none |
| Bible tab | Bible | none |
| Studies tab (`#studies`) | You › Studies; "Add to study" stays everywhere | none |
| Library › Yours | You | none |
| Library › Prayer (`#prayers`) | Pray | none |
| `ref-calendar`, `ref-otd`, `ref-easter` | Pray › Calendar, Today, Library › When? | none |
| `ref-plans` | You › Plans and Bible › Plans | none |
| `ref-settings` | You › Settings | none |
| `ref-notebook` | You › Notebook | none |
| Everything else in Library | Library, grouped by question | none |

## 3. Personas

<a id="personas"></a>

These personas are hypotheses drawn from the market research ([05](05-market-research.md)) and the app's content. They have not been validated with users. Interviewing three people per persona is the cheapest next step; see [15](15-development-roadmap.md).

| Persona | Who | Comes for | Stays for | Needs from the IA |
|---|---|---|---|---|
| **The curious newcomer** | 25, no church, saw a documentary | "How did Christianity start?" | The series as a story | Today shows "Start the story"; no jargon in tabs |
| **The daily reader** | Parish member, any church | Daily readings, a verse | Prayer at evening | Today and Pray in the tab bar; tradition set once |
| **The liturgical Christian** | Orthodox, Catholic, Coptic, Maronite | Correct calendar and fasts | Fathers on the readings | Tradition setting drives calendar, lectionary and prayers |
| **The student or teacher** | Seminarian, catechist, RE teacher | Sources for an essay or a class | Studies, citations, export | A guide beside the text; citable editions; class sharing |
| **The apologist or debater** | Reads across traditions | "What did the early Church say about X?" | Doctrine timelines, for/against studies | Library › What do the churches teach?; authenticity labels everywhere |
| **The Arabic-speaking reader** | Middle East or diaspora, often Maronite or Orthodox | Van Dyck Bible, Maronite readings | Their own church's history | Arabic interface; RTL everywhere; Syriac and Maronite content near the top |

## 4. Progressive disclosure

| Layer | Who sees it | Example |
|---|---|---|
| **1. Default** | Everyone | Today, the reader, Pray, a short Library grouped by question |
| **2. One tap** | Anyone curious | The Passage Guide, original-language words, the Fathers, the calendar of other traditions |
| **3. Opt in** | Students | Parallel editions, interlinear, faceted search, studies, citation styles, workspaces |
| **4. Settings** | Power users | Sync, packs, update channel, developer register (`ref-register`, `ref-report`) |

Rules:
1. Never remove a feature to simplify. Move it down a layer.
2. A layer-3 feature always has a layer-1 entry point in context. For example, "Add to study" stays on every verse.
3. The tradition setting ([09 · UX-11](09-ui-ux-audit.md)) filters defaults. It never hides other traditions.

## 5. Search

- **One field, scoped by context.**
  - On Bible it searches Scripture first.
  - On Pray it searches prayers first.
  - Everywhere else it searches all content.
- **A results page with scope chips:** Episodes, Bible, Fathers, Prayers, People, Texts, Tools, Timeline. Each group counts pages, not paragraphs.
- **A command palette** on desktop (Ctrl K exists today) for "go to John 3:16", "open the councils map" and so on.

## 6. Module boundaries

These boundaries match the code split proposed in [13](13-technical-architecture.md). Each module owns its routes, data and storage keys.

| Module | Routes | Data | Storage keys (existing, from `src/js`) |
|---|---|---|---|
| core (shell, router, search, settings) | `#today`, `#search`, `ref-settings` | `DATA.json` (index), l10n | `hcc.lang`, `hcc.trad`, `hcc.accent`, `theme`, `hcc.onb`, `hcc.sync*` |
| series | `vol-*`, `i-1`… | `EP.json`, `SEASONS.json`, `IMG.json` | `hcc.read`, `hcc.watch`, `hcc.recent`, `marks` |
| bible | `#bible~…` | `site/bible/**` | `hcc.bible`, `hcc.bible.*`, `hcc.bnotes`, `hcc.bplan` |
| pray | `#prayers`, calendar | `PRAYERS.json`, `SAINTS.json`, `lect*.js` | `hcc.prayers.*`, `hcc.cal` (+ new: prayer rule) |
| library | `ref-*` | `X*.json`, `FATHERS.json`, `PLACES.json`, `SPREAD.json`, `WORLD.json` | none |
| you | notebook, studies, plans | `studies.js` (ready-made) | `hcc.notes`, `hcc.studies`, `hcc.plan` |
