# 18 · Decisions

[← 17 Research sources](17-research-sources.md) · [Contents](README.md)

The owner's answers to the open questions in [01](01-executive-summary.md), recorded 3 December 2026. These override anything in documents 08–16 that conflicts with them.

| # | Question | Decision | Effect on the plan |
|---|---|---|---|
| 1 | Design direction | **E · Codex is the default.** Readers can switch to **A · Lumen** or **D · Stillness** in Settings. **B · Basilica and C · Apparatus are not built.** | P1-07 adds a "Look" setting with three values (`codex`, `lumen`, `stillness`). Codex ships first; Lumen and Stillness are token sets over the same markup, not separate screens. Stillness keeps DESIGN.md A6: its dark mode uses the warm near-black, not pure black. |
| 2 | Tab set | **Yes:** Today · Bible · Pray · Library · You | P1-08 as written. Every old route keeps working. |
| 3 | Scope | **All** of P0–P4 | Built in the order in [15 · Sequencing](15-development-roadmap.md#sequencing), each step releasable. |
| 4 | Editorial charter | **Approved** as drafted in [12](12-content-and-theological-integrity.md#charter) | Published in the app and the repository (`CHARTER.md`). |
| 5 | Cloud sync | **Not now** | P2-09 (F-52) is removed. File sync and transfer links stay as they are. |
| 6 | AI | **No AI** | P3-01 (F-60, source-only assistant) is removed. No generative or embedding-based features. Build-time "related passages" lists, if any, use explicit cross-reference data only. |
| 7 | Money | **Keep as is** | Free, no ads, no tracking, no accounts. |

## Progress

| Step | Status | Notes |
|---|---|---|
| Sprint 0 (T-01 to T-14, QW-1 to QW-10) | **Done**, merged in rapha1232/church_history#33 | Import validation and escaping (studies, notebook, backups, sync, transfer links), in-app confirmation sheet, versioned offline cache, Bible link fixes (chapter clamp, address carries the passage, unknown books and missing books announced), search de-duplication and page counts, Explore tiles and credits, Fathers authenticity labels and ranking (`tools/fathers_auth.py`), "Your tradition" in Settings with the Oriental churches, storage-full notice, `lang` on Greek and Latin text, `LICENSES.md`, `PRIVACY.md`, `CHARTER.md` and the in-app charter page. New CI jobs: unit tests, offline cache. |
| Design system: Codex default, Lumen and Stillness as options | **Done** | `data-look` with token sets in `src/css/looks.css`; Look picker in Settings, the Aa panel and onboarding; saved as `hcc.look` and applied before first paint. No new fonts: Lumen's Inter/Fraunces and Stillness's Newsreader became Literata and Source Sans 3. Stillness at night is warm `#12110f`, not black. DESIGN.md §8. The slop and accessibility checks now run in every look; a smoke test covers switching. |
| New tabs: Today · Bible · Pray · Library · You | **Done**, merged in rapha1232/church_history#35 | Tab bar and desktop menu are Today · Bible · Pray · Library · You. `#today` is an alias of `#home`; every old route resolves and lights the right tab (smoke test `tabs`). Today puts the reader's day first: greeting, Continue, Today in the Church, Pray now, verse, on this day, quote, then the Series (`css/today.css`). Library starts with the Series and groups the rest by question (Who? When? Where? What do the churches teach? Read the sources, Worship and art, Bible companions, About this app). A new You page holds the notebook, studies, plans, bookmarks and Settings. Pray (`#prayers`) links to the calendar. A one-time "What moved" note is shown to returning readers only. |
| P1-09 Search results page | **Done** | `#search~words[~group]`: every result, grouped, with chips and page counts; the same index and ranking as the dropdown, which now ends with "See all results". The address is shareable. |
| P1-04 The Church in a Year | **Done** | 365 days: the 122 episodes in order, every New Testament chapter then Genesis, Proverbs and six shorter Old Testament books (365 chapters, each once), a psalm and a prayer each day. On Today and Reading plans. No streak: today is the first day not marked read. Saved as `hcc.year`, so it is in backups. |
| P1-11 Unified notebook | **Done** | My notebook lists episode highlights and Bible highlights and notes together, with search, an Episodes/Bible filter, tags (Bible tags and any #word in a note) and one Markdown export of what is shown. |
| P1-02 Listen (read-along) | **Done on the web; Android background play not yet** | A headphones button in the Bible bar reads the chapter verse by verse with the device's voice, highlights the verse being read and goes on to the next chapter; speed and voice are remembered. It uses the Web Speech API. Playing with the screen off on Android needs a native text-to-speech service in the app, which is not built yet. |
| P1-06 The church year on Today | **Done** | A card at the top of Today names the season and any fast for the reader's tradition (Western, Maronite, Byzantine, Coptic and other Oriental families), with a short explanation. Easter and Pascha are computed, with unit tests for 2026–2030. Ethiopian, Armenian and Syriac fasting rules are not included yet, and the card says so rather than guess. |
| P1 remaining, then P2–P4 (without sync and AI) | Planned | |
