# 07 · Competitive feature matrix

[← 06 Competitor analysis](06-competitor-analysis.md) · [Contents](README.md) · Next: [08 Feature recommendations →](08-feature-recommendations.md)

**●** full · **◐** partial or limited · **○** absent · **$** paid tier only · **?** unknown.
The **This app** column is verified against the code (file references in the last column). Competitor cells combine
verified listings and prior knowledge (see labels in [06](06-competitor-analysis.md)); cells I could not confirm are `?`.

Columns: **HCC** this app · **YV** YouVersion · **BG** Bible Gateway · **LG** Logos/Verbum · **ST** STEP · **BLB** Blue Letter Bible ·
**BH** Bible Hub · **OT** Olive Tree · **HA** Hallow · **AS** Ascension · **UN** Universalis · **LA** Laudate · **CA** Catena ·
**NA** New Advent · **CR** Coptic Reader · **DW** Dwell · **BP** BibleProject · **AB** AndBible

## Scripture

| Feature | HCC | YV | BG | LG | ST | BLB | BH | OT | HA | AS | UN | LA | CA | NA | CR | DW | BP | AB | HCC evidence / note |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Translations | ◐ 10 PD | ● | ● | ● | ● | ● | ● | ● | ◐ | ◐ | ◐ | ◐ | ◐ | ◐ | ◐ | ● | ○ | ● | `site/bible/manifest.js`; no modern English apart from WEB |
| Modern readable English | ◐ WEB | ● | ● | ● | ● | ● | ● | ● | ● | ● | ● | ● | ? | ○ | ● | ● | ○ | ● | Add BSB (public domain since 2023) |
| Deuterocanon / canons by tradition | ● | ◐ | ◐ | ● | ◐ | ○ | ◐ | ◐ | ● | ● | ● | ● | ● | ● | ● | ? | ○ | ◐ | DRA, KJV+A, LXX, Vulgate; `bible-canon.html` |
| Parallel / compare editions | ◐ per verse | ◐ | ● | ● | ● | ◐ | ● | ● | ○ | ○ | ○ | ○ | ○ | ○ | ● | ○ | ○ | ● | "Editions" tab in verse sheet; compare mode in `bible-extras.js` |
| Interlinear view | ◐ panel | ○ | ◐ $ | ● | ● | ● | ● | ●$ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ● | Word-by-word only inside the verse sheet ("Original") |
| Strong's / lexicon | ● | ○ | ◐ | ● | ● | ● | ● | ● | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ● | `bible/lex`, `bible/conc` (STEPBible) |
| Morphology | ◐ | ○ | ○ | ● | ● | ◐ | ● | ● | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ● | Codes shown; no morphological search |
| Cross-references | ● | ○ | ● | ● | ● | ● | ● TSK | ● | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ● | OpenBible.info; "Links" tab |
| Patristic commentary per verse | ● | ○ | ○ | ●$ | ○ | ○ | ◐ | ◐$ | ○ | ○ | ○ | ○ | ● | ◐ | ○ | ○ | ○ | ◐ | `bible/fath` (HistoricalChristianFaith); see BUG-05 |
| Modern study notes | ○ | ◐ | ●$ | ● | ◐ | ● | ● | ●$ | ○ | ● | ○ | ◐ | ○ | ○ | ○ | ○ | ○ | ◐ | Candidate: Tyndale Open Study Notes (CC BY-SA) |
| Book introductions | ● | ◐ | ● | ● | ● | ● | ● | ● | ○ | ● | ○ | ○ | ○ | ○ | ○ | ○ | ● | ◐ | `BIBX.intro` (tradition / scholarship / date) |
| Maps of a chapter | ● | ○ | ◐ | ● | ● | ◐ | ● | ● | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ◐ | ○ | `bible-places.js` |
| People and places index | ● | ○ | ◐ | ● | ● | ● | ● | ● | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | `names.js` |
| Full-text search | ● | ● | ● | ● | ● | ● | ● | ● | ◐ | ◐ | ◐ | ◐ | ◐ | ◐ | ● | ◐ | ◐ | ● | Bible search chip |
| Audio Bible | ○ | ● | ● | ◐ | ○ | ● | ◐ | ●$ | ● | ● | $ | ◐ | ○ | ○ | ○ | ● | ● | ◐ | Gap |
| Highlights, notes, tags | ● | ● | ● | ● | ◐ | ● | ○ | ● | ○ | ● | ○ | ◐ | ◐ | ○ | ● | ◐ | ○ | ● | `hcc.bnotes` |
| Reading plans (Bible) | ◐ | ● | ● | ● | ○ | ● | ○ | ● | ● | ● | ○ | ◐ | ○ | ○ | ○ | ● | ● | ● | `hcc.bplan` |

## Tradition, prayer, liturgy

| Feature | HCC | YV | BG | LG | ST | BLB | BH | OT | HA | AS | UN | LA | CA | NA | CR | DW | BP | AB | HCC note |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Daily lectionary | ● 4 traditions | ◐ | ◐ | ● | ○ | ○ | ○ | ◐ | ● | ● | ● | ● | ○ | ○ | ● | ○ | ○ | ○ | Catholic refs, Orthodox, BCP, Maronite |
| Calendar of saints | ● 7 traditions | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | ● | ● | ● | ● | ○ | ◐ | ● | ○ | ○ | ○ | `SAINTS.json`, `calendar.js` |
| Orthodox fasting rules | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ● | ○ | ○ | ○ | Gap (Orthodox apps have it) |
| Prayer library | ● 146, 9 traditions | ◐ | ○ | ◐ | ○ | ○ | ○ | ○ | ● | ● | ○ | ● | ○ | ○ | ● | ○ | ○ | ○ | `PRAYERS.json` |
| Your own prayers | ● | ● | ○ | ○ | ○ | ○ | ○ | ○ | ◐ | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | `hcc.prayers.own` |
| Ordered daily office (Hours, Agpeya, BCP office) | ◐ refs | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | ◐ | ○ | ● | ● | ○ | ○ | ● | ○ | ○ | ○ | BCP office readings only |
| Rosary / prayer rope | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ● | ● | ◐ | ● | ○ | ○ | ○ | ○ | ○ | ○ | Gap |
| Examination of conscience | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ● | ◐ | ○ | ● | ○ | ○ | ○ | ○ | ○ | ○ | Gap |
| Guided audio prayer | ○ | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ● | ● | $ | ○ | ○ | ○ | ○ | ● | ○ | ○ | "Pray slowly" mode exists, no audio |
| Liturgy explained (rites, buildings, icons) | ● | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | ◐ | ◐ | ○ | ○ | ○ | ◐ | ● | ○ | ○ | ○ | `ref-rites`, `ref-buildings`, `ref-icons` |
| Reminders / notifications | ● Android | ● | ● | ◐ | ○ | ◐ | ○ | ◐ | ● | ● | ○ | ◐ | ○ | ○ | ○ | ● | ● | ○ | `Daily.java`; none on iOS PWA |
| Home-screen widgets | ● 10 | ● | ◐ | ○ | ○ | ○ | ○ | ○ | ● | ? | ○ | ○ | ○ | ○ | ○ | ? | ○ | ○ | Android only |

## History, theology, reference

| Feature | HCC | YV | BG | LG | ST | BLB | BH | OT | HA | AS | UN | LA | CA | NA | CR | DW | BP | AB | HCC note |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Narrative church history | ● 120 episodes | ○ | ○ | ◐ books | ○ | ○ | ○ | ◐ books | ◐ | ◐ | ○ | ○ | ○ | ◐ encycl. | ○ | ○ | ◐ | ○ | Core |
| Interactive timeline | ● | ○ | ○ | ● | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | `ref-zoom` |
| Historical maps / spread | ● | ○ | ○ | ● | ● | ◐ | ● | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ◐ | ○ | `ref-spread`, `ref-atlas` |
| Councils and heresies | ● | ○ | ○ | ● | ○ | ○ | ○ | ○ | ○ | ◐ | ○ | ○ | ○ | ● | ○ | ○ | ○ | ○ | `ref-councils`, `ref-heresies` |
| Creeds and confessions, full text | ● | ○ | ◐ | ● | ○ | ◐ | ◐ | ◐ | ○ | ◐ | ○ | ◐ | ○ | ◐ | ○ | ○ | ○ | ◐ | `ref-texts`, `content/docs.json` |
| Cross-tradition doctrine comparison | ● 7 traditions, verified quotes | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | **Unique**: `ref-traditions`, doctrine timeline |
| Patristic texts library | ● selected | ○ | ○ | ●$ | ○ | ○ | ○ | ◐$ | ○ | ○ | ○ | ○ | ◐ | ● | ○ | ○ | ○ | ◐ | `bible/texts` |
| Authenticity labels | ● (not everywhere) | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | **Unique**; BUG-05 |
| Evidence-strength labels | ● | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | **Unique** |
| Apostolic succession lists | ● | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | `ref-succession` |
| Citations (Chicago/MLA/APA/BibTeX) | ● | ○ | ○ | ● | ○ | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | `cite.js` |
| Factbook-style hubs (person/place/topic) | ◐ | ○ | ○ | ● | ◐ | ○ | ◐ | ◐ | ○ | ○ | ○ | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | Bio sheets, gazetteer; not unified |
| Knowledge graph navigation | ◐ data only | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | Opportunity (P3) |

## Learning and personal tools

| Feature | HCC | YV | BG | LG | ST | BLB | BH | OT | HA | AS | UN | LA | CA | NA | CR | DW | BP | AB | HCC note |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Structured courses | ◐ plans | ● | ○ | ● $ | ○ | ○ | ○ | ○ | ● | ● | ○ | ○ | ○ | ○ | ○ | ○ | ● | ○ | 7 reading plans through the series |
| Quizzes / recall | ○ | ◐ | ○ | ◐ | ○ | ○ | ○ | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | Gap |
| Memorisation / spaced repetition | ○ | ◐ | ○ | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | Gap |
| Argument / evidence boards | ● Studies | ○ | ○ | ◐ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | **Unique** |
| Export (Word/Markdown/PDF) | ● | ○ | ◐ | ● | ◐ | ◐ | ○ | ● | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ● | `docx.js`, `print.js` |
| Cross-device sync | ◐ file-based | ● | ● | ● | ○ | ● | ○ | ● | ● | ● | ○ | ○ | ○ | ○ | ● | ● | ● | ● | Automatic only on Android and Chromium desktop |
| Offline | ● | ◐ | ◐ | ● | ◐ | ◐ | ○ | ● | ◐ | ◐ | ● | ● | ● | ○ | ● | ● | ○ | ● | Core strength |
| No ads, no tracking | ● | ● | ◐ $ | ● | ● | ● | ○ | ● | ● | ● | ● | ◐ | ● | ◐ | ● | ◐ | ● | ● | |
| Free | ● | ● | ◐ | ◐ | ● | ● | ● | ◐ | ◐ | ◐ | ◐ | ● | ● | ● | ◐ | ◐ | ● | ● | |
| Languages (UI) | ◐ 5 | ● | ● | ● | ● | ◐ | ○ | ◐ | ● | ◐ | ◐ | ● | ? | ○ | ◐ 2 | ◐ | ● | ● | EN, ES, PT, FR, AR (partial) |
| AI assistant | ○ | ○ (by choice) | ○ | ●$ | ○ | ○ | ○ | ? | ? | ? | ○ | ○ | ○ | ○ | ○ | ○ | ○ | ○ | See [12 · AI](12-content-and-theological-integrity.md#ai) |

## Reading the matrix

- **Unique today:** cross-tradition doctrine comparison with verified quotations, authenticity and evidence labels, evidence boards (Studies),
  narrative history connected to the Bible, seven-tradition calendar including Oriental churches.
- **Table-stakes gaps:** audio, a modern public-domain translation, interlinear as a view, reminders on iOS, low-friction sync.
- **Tradition gaps:** Orthodox fasting rules, an ordered daily office, Rosary/prayer rope, examination of conscience.
- **Learning gap:** nobody in the category does retrieval practice on church history and doctrine; it is open ground.
