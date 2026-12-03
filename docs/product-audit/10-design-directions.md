# 10 · Design directions

[← 09 UI/UX audit](09-ui-ux-audit.md) · [Contents](README.md) · Next: [11 Information architecture →](11-information-architecture.md)

Four distinct directions and one recommended hybrid. Each has an interactive prototype in [`design-previews/`](design-previews/index.html).
Open `index.html` from disk in any browser. Each prototype has:

- **Eight screens:** Today (home), Bible reader, Study (verse with the Fathers), Pray, Theology library, Timeline, Search and Notebook.
- **Toggles** for phone or desktop width and for light or dark.

All text in the prototypes is real and comes from the app's own data, all of it public domain:

- John 1 in the KJV, WEB and Douay–Rheims; Psalm 23 and Psalm 51 in the KJV; Romans 8 in the WEB.
- Excerpts of the Fathers on John 1:1–3 as the app stores them (Irenaeus, Clement of Alexandria, Tertullian, Hilary, and Chrysostom and Origen via the *Catena Aurea*).
- Prayers from the Book of Common Prayer and the Eastern tradition.
- Calendar entries for 3–6 December.
- Timeline entries from `DATA.json`.

Nothing is lorem ipsum. Where a screen needs content the app does not yet have, such as an ordered evening office, the prototype assembles it from texts the app already has, and the label says so.

**No direction changes the app's voice, its evidence labels or its reading typography standards.** All five keep these:

- Offline-first and account-free.
- The four reading themes.
- The `slop.js` rules: no streaks, no confetti and no gradients on text.

The question is how the app is *entered*, *navigated* and *felt*.

The prototypes are throwaway HTML. They are not proposed code. Fonts load from Google Fonts when online and fall back to system serif and sans offline. The production app self-hosts its fonts, and any direction would do the same.

---

## Direction A · "Lumen": Modern Premium

**Philosophy.** A contemporary product in the class of Hallow, Apple Books or Headspace. Quiet confidence, large type, generous cards, soft depth and one warm accent. The sacred content is framed like a premium editorial magazine, not like a church website.

**Audience.** Younger and mainstream Christians and the curious. People who judge an app in five seconds on the App Store and are used to YouVersion or Hallow.

**Look.**
- **Type:** Inter (or system-ui) for interface text and Fraunces for display. Body text stays serif.
- **Colour:** near-black and porcelain, with one gold accent (`#C8A24A`).
- **Shapes:** rounded 16 px cards and a tab bar with filled icons.

**Key ideas.**
- Today is a vertical "stack" of cards: Continue, Feast of the day, Readings, Pray now, This week in history.
- The Bible has a floating pill toolbar.
- Study opens as a bottom sheet with tabs.
- Pray is a full-screen "session" with a start button and a timer.

| | |
|---|---|
| **Pros** | Strongest first impression; familiar patterns lower the learning curve; easy to market (store screenshots); cards scale to new features. |
| **Cons** | Closest to every competitor, so the app looks like one more Hallow. Cards waste space on dense reference pages. Risks "app-ifying" serious texts. |
| **Accessibility** | Good: large targets, high contrast. Gold on porcelain fails AA for small text, so use it for fills only. |
| **Scalability** | High for daily features; weak for dense reference (councils, apparatus). |
| **Complexity** | Medium. New component set (cards, sheets, session player). CSS only, no framework needed. |
| **Improves on current** | UX-01 (Today), UX-07 (actions in a menu), UX-08 (prayer sessions). |

## Direction B · "Basilica": Classical & Ecclesiastical

**Philosophy.** The app as an illuminated codex. It borrows directly from the books the content comes from:
- Rubrics in red and versals (large initials).
- Ruled margins, running heads and folio-style navigation.
- Liturgical colours that change with the season of the Church year.

It is reverent, beautiful and unmistakably Christian.

**Audience.** Liturgical Christians: Orthodox, Catholic, Anglican and Oriental. Lovers of books, and readers who want the app to *feel* like the tradition.

**Look.**
- **Type:** EB Garamond for everything readable and Cormorant SC for running heads. Interface labels are in small caps.
- **Colour:** vellum `#F3EAD7`, iron-gall ink `#2B2118` and vermilion rubric `#B23A2A`. The accent follows the liturgical season: Advent violet in December, which the prototype shows.
- **Shapes:** hairline rules instead of cards, and ornamental section marks (❧).

**Key ideas.**
- Today is a "Kalendar" page: the date in the Church year, the feast with its colour, and readings set as a lectionary page.
- The Bible has drop caps and red verse numbers, like a printed Bible.
- Pray looks like a page of a breviary, with rubrics in red ("*Here may be said…*").
- The library is set as a table of contents with leader dots.

| | |
|---|---|
| **Pros** | Most distinctive; nobody in the market looks like this. It fits the content perfectly (the app *is* a library of ancient texts) and makes the liturgical year visible. |
| **Cons** | Can feel antiquarian or "churchy" to newcomers and Protestants. Ornament competes with dense data. Red rubrics must be checked for colour-blind users (they are always italic too). |
| **Accessibility** | Good contrast on vellum. Garamond at small sizes is weaker on low-DPI Android, so keep body text at 18 px or more. |
| **Scalability** | Excellent for reading, prayer and calendar. Awkward for tools (maps, search, studies) unless those borrow a plainer style. |
| **Complexity** | Medium. Mostly typography and colour tokens; the seasonal accent is a small calendar hook (the app already computes the Church year). |
| **Improves on current** | UX-08 (prayer that looks like prayer), UX-11 (tradition-aware colours), UX-01 (Today as Kalendar). |

## Direction C · "Apparatus": Academic & Research

**Philosophy.** A scholar's workbench in the class of Logos, Accordance or a critical edition, but calm. Information density is a feature. Multiple panes are linked, and every claim shows its source and its apparatus. It is built for reading *with* things.

**Audience.** Seminarians, clergy, teachers, apologists, writers and serious lay students. Today these people pay for Logos or use STEP and Bible Hub.

**Look.**
- **Type:** IBM Plex Sans and Plex Serif, with Plex Mono for references.
- **Colour:** neutral greys with semantic colour only:
  - blue for Scripture
  - green for the Fathers
  - amber for disputed items
  - red for spurious works
- **Layout:** a three-pane desktop layout (navigator · text · guide) and a 12-column grid.
- **Navigation:** a command palette ("⌘K: go to, search, run").

**Key ideas.**
- Today is a dashboard: recent work, open studies and saved searches.
- The Bible is text plus a **Passage Guide locked to the scroll position** ([F-04](08-feature-recommendations.md#1-bible-reading-and-study)). It shows interlinear lines, Fathers grouped by tradition with authenticity badges, and cross-references.
- The library is a faceted index: filter by century, tradition, genre and authenticity.
- Search is a results page with facets.
- The notebook is linked notes with backlinks.

| | |
|---|---|
| **Pros** | Makes the app's real depth visible. Directly answers the Passage Guide, search and authenticity findings. The strongest case against Logos, at $0. |
| **Cons** | Intimidating for newcomers. Three panes do not fit a phone, so the phone version is a different design (stacked, with a guide drawer). Weakest emotionally: prayer in this skin feels clinical. |
| **Accessibility** | Strong structure (landmarks, tables). Dense layouts need care for zoom at 200% and for screen-reader pane order. |
| **Scalability** | Highest for content and tools: any new dataset becomes a facet or a pane. |
| **Complexity** | High. Linked panes need a shared selection model, which is not in today's global-script architecture (see [13](13-technical-architecture.md)). |
| **Improves on current** | UX-04 (search page), UX-05/UX-06 (study as companion), UX-12 (orientation), BUG-05 (badges in context). |

## Direction D · "Stillness": Minimalist & Contemplative

**Philosophy.** Remove almost everything. One text, one action and a lot of silence. Influenced by contemplative practice (lectio divina, the Jesus Prayer, the examen) and by apps like Abide and Calm, but without music or narration. Interface elements appear only when asked for. Typography and space carry all the meaning.

**Audience.** People who pray. People overwhelmed by feature-heavy apps. Anyone who opens the app at night or in church.

**Look.**
- **Type:** Newsreader or Literata only, light weights and large sizes.
- **Colour:** two-tone paper and ink, almost no colour. The dark mode is true black for OLED and night use, with warm dim text.
- **Layout:** centred, with no tab bar on reading screens; a single "≡" reveals navigation. Motion is slow fades of 400 ms or more, and the reduced-motion setting is respected.

**Key ideas.**
- Today shows one sentence: the verse of the day or the antiphon of the season. "Begin" opens prayer and "Read" opens the Bible.
- The Bible is pure text with verse numbers hidden until tapped.
- Pray uses one line per screen at the reader's pace (the Jesus Prayer, a psalm verse by verse), with an optional breath pacer that is not a timer.
- The library is a single search field.

| | |
|---|---|
| **Pros** | Most beautiful for prayer and reading. Lowest cognitive load. A clear answer to "apps that shout". Excellent at night. |
| **Cons** | Hides the app's depth: the history, the councils and the studies become hard to discover. Discoverability depends on search. A poor fit for study and reference. The true-black night mode conflicts with `DESIGN.md` finding A6 (halation in long reading); it suits short prayer, not long reading. |
| **Accessibility** | Excellent for low vision and cognitive load. The hidden navigation must stay keyboard and screen-reader reachable, with a visible skip link. |
| **Scalability** | Low for features; high for calm. |
| **Complexity** | Low to build; high to get right (pacing, gestures). |
| **Improves on current** | UX-07 (chrome above content), UX-08 (prayer). Worsens UX-02 (discoverability). |

---

## Direction E · "Codex": recommended hybrid

**One app, three postures, one visual language.** The app already has three modes of use: *reading*, *studying* and *praying*. Each direction above is excellent at one and poor at the others. Codex gives each mode the treatment that fits it, on a shared foundation:

| Posture | Borrowed from | What it looks like |
|---|---|---|
| **Read** (episodes, Bible, texts) | B · Basilica, restrained | Literata (kept from today), red rubric verse numbers, a drop cap on chapter openings, running head. No ornament beyond the rubric colour and one section mark. |
| **Study** (Passage Guide, library, search, notebook) | C · Apparatus | A guide pane locked to the text (a drawer on phones), authenticity and tradition badges, faceted search page, linked notes. Plain sans for tools. |
| **Pray** (offices, prayers, rule) | D · Stillness | Chrome falls away, type grows, one prayer at a time, optional pacing, a true-black night mode. |
| **Today** (home) | A · Lumen, quietened | A short ordered list, not a feed: Continue · Today in the Church (feast, colour, readings) · Pray now · From the history. |

**Foundation kept from today's `DESIGN.md`:**
- Literata and Source Sans 3.
- The four themes.
- The paper-and-ink palette and pigment accents.
- The evidence labels.

**Added:**
- The **liturgical accent**: the theme accent follows the Church season in the reader's tradition. This is off by default for readers who choose "no tradition".
- **Semantic badges** for authenticity and tradition.
- **Five tabs:** Today · Bible · Pray · Library · You. Series moves into Library and onto Today; Studies and the notebook move into You. See [11](11-information-architecture.md).

| | |
|---|---|
| **Why** | It answers all six points of the redesign brief in [09 §5](09-ui-ux-audit.md#5-summary-of-the-redesign-brief) without abandoning the existing design contract. Evolution, not replacement, so the visual-regression baselines and the `DESIGN.md` rules carry over. |
| **Pros** | Each activity gets the right density. Distinctive (the rubric and the seasonal accent) without being antiquarian. Reuses today's fonts and tokens. |
| **Cons** | Three postures mean more design rules to maintain. Needs discipline so that "Study" chrome does not leak into "Pray". |
| **Accessibility** | Inherits the current AA baseline. Pray mode improves low-vision use, and badges always pair colour with text. |
| **Scalability** | High: new reference tools go into the Study posture; new devotions into Pray. |
| **Complexity** | Medium. Phase 1 needs no architecture change: tokens, Today, the Pray tab and moving the actions into a menu. Phase 2, the locked Passage Guide, depends on the module work in [13](13-technical-architecture.md). |

## Comparison

Scores are my judgement from 1 to 5 against the brief in [09](09-ui-ux-audit.md); higher is better. Build effort is in the opposite sense: higher means less effort.

| Criterion | A Lumen | B Basilica | C Apparatus | D Stillness | **E Codex** |
|---|---|---|---|---|---|
| First impression / store appeal | **5** | 4 | 2 | 4 | 4 |
| Distinctiveness in the market | 2 | **5** | 3 | 3 | 4 |
| Reading comfort | 4 | **5** | 3 | **5** | **5** |
| Study depth made visible | 2 | 2 | **5** | 1 | 4 |
| Prayer experience | 4 | 4 | 1 | **5** | **5** |
| Discoverability of 60+ tools | 3 | 3 | **5** | 1 | 4 |
| Newcomer friendliness | **5** | 3 | 2 | 4 | 4 |
| Fit with existing `DESIGN.md` | 2 | 4 | 3 | 4 | **5** |
| Build effort (5 = least) | 3 | 4 | 2 | 4 | 3 |
| **Total** | 30 | 34 | 26 | 31 | **38** |

## Screenshots

Captured from the prototypes. Desktop is 1280 px wide; phone is 390 px. Click through to the HTML for all eight screens.

| Direction | Today (desktop, light) | Study (desktop, dark) | Pray (phone, dark) |
|---|---|---|---|
| **A · Lumen** | ![](design-previews/shots/a-lumen-today-desktop-light.jpg) | ![](design-previews/shots/a-lumen-study-desktop-dark.jpg) | ![](design-previews/shots/a-lumen-pray-phone-dark.jpg) |
| **B · Basilica** | ![](design-previews/shots/b-basilica-today-desktop-light.jpg) | ![](design-previews/shots/b-basilica-study-desktop-dark.jpg) | ![](design-previews/shots/b-basilica-pray-phone-dark.jpg) |
| **C · Apparatus** | ![](design-previews/shots/c-apparatus-today-desktop-light.jpg) | ![](design-previews/shots/c-apparatus-study-desktop-dark.jpg) | ![](design-previews/shots/c-apparatus-pray-phone-dark.jpg) |
| **D · Stillness** | ![](design-previews/shots/d-stillness-today-desktop-light.jpg) | ![](design-previews/shots/d-stillness-study-desktop-dark.jpg) | ![](design-previews/shots/d-stillness-pray-phone-dark.jpg) |
| **E · Codex** | ![](design-previews/shots/e-codex-today-desktop-light.jpg) | ![](design-previews/shots/e-codex-study-desktop-dark.jpg) | ![](design-previews/shots/e-codex-pray-phone-dark.jpg) |

## What I need from you

1. **Choose a direction**, or tell me which parts to combine differently. If you choose E, the first implementation step is Phase 1 in [15](15-development-roadmap.md): tokens, the Today home, the Pray tab and the actions menu. None of it is irreversible.
2. **Seasonal accent:** on by default for readers who pick a tradition? (Recommended: yes.)
3. **Tab set:** accept Today · Bible · Pray · Library · You? This moves Series and Studies out of the tab bar. Episode links stay where they are and every existing hash route keeps working.

No change to `src/` will be made until you decide.
