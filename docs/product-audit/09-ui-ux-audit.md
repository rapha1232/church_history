# 09 · UI/UX audit

[← 08 Feature recommendations](08-feature-recommendations.md) · [Contents](README.md) · Next: [10 Design directions →](10-design-directions.md)

All screenshots come from the built `site/index.html` in Chromium: phone at 390×844, desktop at 1366×860, captured December 2026.
They are in [`screenshots/`](screenshots/). The design contract is in [`DESIGN.md`](../../DESIGN.md) ("scriptorium": Literata for reading,
Source Sans 3 for interface text, warm paper and ink, pigment accents). The contract is good. Most of the problems below come from
**scale** (60+ tools on a five-tab structure), not from taste.

Severity: **High** (blocks or misleads), **Medium** (friction for many readers), **Low** (polish). Each finding says whether it is
**Confirmed** in the running app or a **Preference**.

## 1. What already works (keep it)

| Strength | Where | Why it matters |
|---|---|---|
| **Reading typography** | Episodes, Bible, texts | Literata at a generous size, a sensible line length and old-style figures. This reads better than YouVersion or Bible Gateway, and close to a printed book. |
| **Four themes that are real themes** | Light, sepia, dark, black (`look.js`) | The sepia episode ([episode-phone-sepia](screenshots/episode-phone-sepia.jpg)) and the dark Bible ([bible-phone-dark](screenshots/bible-phone-dark.jpg)) are each designed, not inverted. |
| **Honest content chrome** | Episode header: season, date, reading time, "Previously", image credit with licence | Trust signals sit where the reader looks. No competitor credits images this carefully. |
| **Original-language grid** | Bible study panel ([bible-study-desktop](screenshots/bible-study-desktop.jpg)) | Greek, transliteration and gloss for each word in a tappable grid. The STEPBible attribution is under it. |
| **Fathers count on each verse** | Bible reader | The small numbered badge is a quiet, useful signal: "4 Fathers comment on this verse". |
| **Calendar across seven traditions** | [calendar-desktop](screenshots/calendar-desktop.jpg) | Filter chips by tradition, today first, then the movable feasts with "Why the dates differ". |
| **Restraint** | Everywhere | No streaks, no badges, no confetti, no ads. `tests/slop.js` enforces it. |

## 2. Findings

### UX-01 · Home is a film poster for one season, not a front door — High · Confirmed
[home-desktop-dark](screenshots/home-desktop-dark.jpg), [home-phone-dark](screenshots/home-phone-dark.jpg)

The whole first screen is one season's hero image with "Play S1 E1". On the phone that is the only thing visible above the fold.
A reader who came for the Bible, for today's feast or for a prayer sees nothing about any of them until they scroll. A returning
reader is not shown where they left off unless they scroll past the hero. The fifteen-item season list on desktop repeats the Series tab.

- **Why it matters:** the app is now a Bible, a prayer book, a calendar and a library as well as a series. Home should answer
  "what is today, and where was I?" ([Hallow](06-competitor-analysis.md#hallow) and Ascension open on *today*; YouVersion opens on *your* plan and verse).
- **Fix:** a *Today* home. First: continue reading (episode, chapter or study), today's feast in your tradition, today's readings
  and a prayer for this hour. Below: the series as one shelf among others. Prototyped in all four directions in [10](10-design-directions.md).

### UX-02 · "Library" hides most of the app — High · Confirmed
[library-desktop](screenshots/library-desktop.jpg)

Library has nine tabs ("Yours", "Prayer", "Timelines and calendars", "People and places", "Councils and doctrine",
"Texts and sources", "Worship and art", "Pictures", "Bible companions") and an "Everything in the app" list. Prayer, which
competitors put on the tab bar, is two taps deep and shares a tab with Studies and Settings. "Yours" mixes personal data
(studies, notebook) with Settings.

- **Fix:** see [11](11-information-architecture.md): a tab for **Pray**, a tab for **You** (notebook, studies, bookmarks, plans),
  and **Library** for reference only, grouped by question ("Who?", "When?", "What do the churches teach?") rather than by format.

### UX-03 · The phone has no way back to Home except the tab bar, and the top bar changes meaning — Medium · Confirmed
[episode-phone-sepia](screenshots/episode-phone-sepia.jpg), [settings-phone](screenshots/settings-phone.jpg)

On inner pages the logo becomes a back arrow; on top-level pages it is the logo. The search field says "Search the history" even
on the Bible page, where readers expect to search Scripture. On Settings the gear is shown in the "active" state but there is no
title in the bar, so the bar reads as "search, Aa, settings" on every page.

- **Fix:** a per-section search placeholder ("Search the Bible", "Search prayers") with scope chips in the results; keep the back arrow but
  show a short title next to it after scrolling.

### UX-04 · Search results duplicate and run text together — High · Confirmed
[search-desktop](screenshots/search-desktop.jpg)

"S4 · E6 · The road to Nicaea" appears twice in a row; a result line reads "c. 325–3613 minPrevious: The road to…"; the group says
"Episodes 142" when there are a handful of episodes. Details and fix in [03 · BUG-06/07](03-bugs-and-issues.md#bug-06).
Search is also only a dropdown under the field; there is no results *page* that can be filtered, linked or opened full-screen on a phone.

### UX-05 · Bible study chips are clipped under the toolbar — Medium · Confirmed
[bible-study-desktop](screenshots/bible-study-desktop.jpg)

In Study mode the row of chips ("Search", "Today's readings", "Reading plans", "My notes", "Topics", "People & places", "Map of the chapter")
slides under the sticky toolbar; only the bottom third of each chip is visible. The chips are also the only way to reach several
Bible tools, so they matter.

- **Fix:** give the chip row its own sticky offset below the toolbar, or move these tools into the "⋯" menu and a Bible-specific Library section.

### UX-06 · The verse panel is a destination, not a companion — Medium · Confirmed
[bible-study-desktop](screenshots/bible-study-desktop.jpg), [bible-verse-sheet](screenshots/bible-verse-sheet.jpg)

The side panel (desktop) and sheet (phone) show one verse at a time with four tabs (Original, Editions, Links, Commentary).
They do not follow the text as the reader scrolls; to read the Fathers on verse 3 the reader must tap verse 3. The commentary
tab mixes authentic and pseudonymous works without labels ([BUG-05](03-bugs-and-issues.md#bug-05)).
Highlight colours, Bookmark and Note crowd the header above the tabs.

- **Fix:** a **Passage Guide** ([F-04](08-feature-recommendations.md#1-bible-reading-and-study))
  that follows the scroll position, with Fathers grouped by tradition and labelled for authenticity; move highlight colours into the selection toolbar.

### UX-07 · Every page leads with three utility buttons — Low · Confirmed
[prayers-phone](screenshots/prayers-phone.jpg), [calendar-desktop](screenshots/calendar-desktop.jpg), [episode-phone-sepia](screenshots/episode-phone-sepia.jpg)

"Bookmark · Print or save as PDF · Cite" sit above the content on almost every reference page. On the Prayers page they push the
prayer itself below the fold on a phone. On episodes, six buttons sit above the text (Start, Creed, Bookmark, Add to study, Print, Cite).

- **Fix:** one primary action, plus a single "⋯" (or share) menu holding Bookmark, Add to study, Print and Cite. Show "Cite" inline
  only on pages that scholars cite (texts, councils).

### UX-08 · Prayer is presented as reference, not as prayer — Medium · Confirmed
[prayers-phone](screenshots/prayers-phone.jpg), [prayers-desktop](screenshots/prayers-desktop.jpg)

"A prayer for this evening" is good. Everything else is a long categorised list in the same visual language as the councils.
There is no quiet mode (no chrome, larger type, no links), no ordered office, and no way to keep one's own rule of prayer.

- **Fix:** a **Pray** mode with reduced chrome, explicitly designed in direction D and in the hybrid E ([10](10-design-directions.md)),
  and the office and rule builders ([F-30, F-31](08-feature-recommendations.md#4-prayer-and-spiritual-life)).

### UX-09 · Studies looks empty and under-explained — Medium · Confirmed
[studies-desktop](screenshots/studies-desktop.jpg)

Studies is one of the most original features (evidence for and against, from Scripture, Fathers, councils and notes). The page is
a title, three buttons and one card. Nothing shows what a study looks like inside, or that "Add to study" exists on every episode and verse.

- **Fix:** show the two-column structure of a study in the empty state, list the ready-made studies inline, and link from each
  "Add to study" button to the study it went into.

### UX-10 · Settings is one long page of cards — Low · Confirmed
[settings-phone](screenshots/settings-phone.jpg)

Language, Fathers-in-the-Bible toggle, default Bible, editions, packs, backup and updates are one long column. The toggle on
"Church Fathers in the Bible" sits outside the card's text column and has no visible label of its state.

- **Fix:** group into Reading, Bible, Prayer and tradition, Your data, About; use labelled switches ("On/Off").

### UX-11 · The tradition choice is made once, partly applied and hard to change — Medium · Confirmed
[onboarding-phone](screenshots/onboarding-phone.jpg) · `src/js/look.js:29-58`

**What works.** Onboarding already asks "Your tradition" and offers six answers: Catholic, Maronite, Orthodox, Protestant, Anglican and Just exploring. The choice is stored as `hcc.trad` and sets the default Bible edition and lectionary. `calendar.js` and `bible.js` read it.

**The gaps:**
1. **No answer for the Oriental churches.** There is no Coptic, Armenian, Ethiopian or Syriac option, although the calendar supports all four.
2. **Prayer ignores it.** The prayer page does not read `hcc.trad`.
3. **No way back to it.** `HCCOnboard` is not called from anywhere else, so readers cannot reopen the question. They can only change the edition and the lectionary one by one.
4. **Onboarding text is wrong** ([BUG-14](03-bugs-and-issues.md#bug-14)).

**Fix:** put "My tradition" in Settings and in the Today header (the "My tradition" chip in prototype E). Add the Oriental options. Let the choice also set the default prayer book and the seasonal accent.

### UX-12 · Dense reference pages have no "you are here" — Low · Confirmed
[timeline-desktop](screenshots/timeline-desktop.jpg), [traditions-desktop](screenshots/traditions-desktop.jpg), [doctrines-desktop](screenshots/doctrines-desktop.jpg)

Long pages such as the traditions comparison and the doctrine timeline have no in-page table of contents or sticky section headers.
Readers lose their place on a phone.

- **Fix:** a sticky mini-contents ("On this page") on desktop and a section picker on phones.

### UX-13 · Explore tiles with no image — Low · Confirmed
Three Home tiles render with an empty `src` ([BUG-08](03-bugs-and-issues.md#bug-08)).

## 3. Accessibility

The repository's own axe-core suite (`tests/a11y.js`) **passes**: no serious or critical problems on 24 pages × 3 themes × 2 sizes. Automated checks catch about a third of real problems, so the table adds what the code and screenshots show:

| Area | Status | Notes |
|---|---|---|
| Contrast | Good on body text | Secondary text in dark mode (e.g. "c. 325 · 4 min", tab labels) is near the AA limit; check `--ink-3` at 4.5:1. |
| Touch targets | Mostly good | The Fathers badges on verses are about 22 px; give them a 44 px hit area. Highlight swatches are fine. |
| Keyboard | Good | Ctrl K for search, focus rings present. Verse selection by keyboard needs checking. |
| Screen readers | Partial | Verse numbers and Fathers badges are read inline with the verse text ("1 4 In the beginning…"). Give badges an `aria-label` ("4 Church Fathers comment") or move them out of the text flow. |
| Motion | Good | `prefers-reduced-motion` respected in `look.js` and the spread map. |
| Language | Partial | Greek and Hebrew words need `lang="grc"` / `lang="hbo"` for correct pronunciation; Arabic pages need `dir="rtl"` checked on every component. |
| Text size | Good | "Aa" lets readers scale text; layouts reflow. |

## 4. Mobile and desktop

- **Phone:** the five-tab bar is right. The tab set is not (see UX-02 and [11](11-information-architecture.md)). Sheets work well. Long reference pages need section pickers.
- **Tablet:** not designed. At 768–1024 px the desktop layout is used with a narrow side panel. A two-pane layout (text + guide) fits iPad well.
- **Desktop:** the 1366 px layouts leave the right third empty on most reference pages ([studies-desktop](screenshots/studies-desktop.jpg)).
  That space could hold the Passage Guide, the on-page contents or related items.

## 5. Summary of the redesign brief

The redesign should not change the app's voice or its reading typography. It should:

1. Open on **Today** and on **where I was** (UX-01).
2. Give **Pray** and **You** their own places (UX-02, UX-08).
3. Make study a **companion** to reading, not a separate page (UX-06).
4. Reduce **chrome above content** (UX-07).
5. Make search a **page**, with scopes (UX-04).
6. Make **the reader's tradition** visible, changeable and applied everywhere (UX-11).

These six points are the acceptance test applied to each direction in [10](10-design-directions.md).
