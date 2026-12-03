# 08 · Feature recommendations

[← 07 Feature matrix](07-competitive-feature-matrix.md) · [Contents](README.md) · Next: [09 UI/UX audit →](09-ui-ux-audit.md)

Rule used to admit a feature: **a named user, a real job, a source we can legally use, and an implementation that fits the stack.**
Each entry lists *who*, *why*, *what exists already* (verified in code), *competitor reference*, *how*, *effort* (S ≤ 3 days, M ≤ 2 weeks,
L ≤ 6 weeks, XL > 6 weeks for one developer) and *priority* (see [15](15-development-roadmap.md)). Personas are defined in [11](11-information-architecture.md#personas).

---

## 1. Bible reading and study

### F-01 · Berean Standard Bible as the default modern English edition — P1, S
- **Who:** casual reader, newcomer, anyone reading aloud. **Why:** every English edition today is 1611–1899 or the WEB; modern readers bounce off "shewed".
- **Source:** BSB dedicated to the public domain on 30 April 2023 ([berean.bible](https://berean.bible/licensing.htm)); request: don't use the Berean name on altered text.
- **How:** add to `tools/bible.py` from eBible.org (`engbsb`); Protestant canon only, so pair with DRA/KJV+A for deuterocanon (with the notice from BUG-10).
- **Acceptance:** BSB selectable; default for new English users; verse-of-the-day and widgets include it.

### F-02 · Read-along audio with text-to-speech — P1, M
- **Who:** commuters, low-vision readers, people who pray while walking. **Competitors:** Dwell (read-along), YouVersion, Hallow.
- **Exists:** nothing (`speechSynthesis` not used).
- **How:** Web Speech API on web/PWA; Android `TextToSpeech` through the bridge (better voices, works offline). Highlight the current verse/sentence; speed 0.75–1.5×; sleep timer; continue across chapters; works for episodes and prayers too. Respect `lang` per edition (Arabic, Greek, Latin voices where installed).
- **Later (P3):** human recordings only where licences allow (e.g. public-domain LibriVox KJV readings; check each recording's terms).
- **Acceptance:** plays any chapter or episode offline on Android; current sentence highlighted; controls reachable by keyboard and screen reader.

### F-03 · Interlinear and reverse-interlinear reading modes — P2, M
- **Who:** student, seminarian, researcher. **Competitors:** STEP, BLB, Bible Hub, Logos.
- **Exists:** word-by-word data and lexicon per verse in the verse sheet ("Original" tab, `bible/orig`).
- **How:** a third reading mode beside Read/Study: each verse as stacked word blocks (original, transliteration, gloss, Strong's, morphology on demand). Reverse mode: English text with original lemmas on tap. Data already loaded per book group.
- **Acceptance:** John 1 renders as interlinear in < 300 ms after data load; switching modes keeps the scroll position.

### F-04 · Passage Guide: "everything about this verse" locked to the text — P1, M
- **Who:** everyone who studies. **Competitors:** Olive Tree Resource Guide (lock to follow scrolling), Logos Passage Guide, Bible Hub verse pages.
- **Exists:** the verse sheet has Original, Editions, Links, Commentary tabs; episodes that cite the verse are linked from elsewhere.
- **How:** on wide screens make the sheet a persistent right pane that follows the verse in view (lock toggle). Sections: Fathers (with authenticity labels, BUG-05), cross-references, **episodes that discuss this passage**, **councils and confessions that cite it**, **prayers and liturgy that use it**, **feasts where it is read** (lectionary reverse index), your notes. Most of the reverse indices can be generated at build time.
- **Acceptance:** for John 1:1, the guide lists ≥ 1 episode, ≥ 1 creed/confession, the Christmas lectionary use, and the Fathers; all links work.

### F-05 · "How the churches read this": disputed-passage panels — P2, L
- **Who:** apologist, theology student, curious reader. **Unique** (no competitor does this with primary sources).
- **Passages:** Matthew 16:18; John 6:53–58; James 2:24; Romans 3:28; 1 John 5:7 (Comma); Mark 16:9–20; Isaiah 7:14 (LXX/MT); Genesis 3:15 (Vulgate *ipsa*); Luke 1:28; Matthew 1:25; John 20:22–23; 1 Corinthians 11:23–29; Hebrews 10:10–14; John 15:26 (Filioque).
- **How:** per passage, short neutral framing, then each tradition's official reading **in its own documents** (catechism/confession quotation, verified like `tools/traditions.py`), the patristic witnesses, the text-critical facts, and an "agreement" line. Reuse the "Read both ways" convention from the doctrine timeline.
- **Acceptance:** each panel passes the quotation verifier; each tradition's section names its source document and paragraph.

### F-06 · Textual notes for famous variants — P3, M
- **Who:** researcher, apologist. **Source:** SBLGNT apparatus (CC BY 4.0) for the NT; for the OT the LXX/MT differences already in the data.
- **How:** mark verses with a known variant (Comma Johanneum, longer ending of Mark, Pericope Adulterae, Luke 22:43–44) with a dagger; tap for a plain explanation and which editions include it.

### F-07 · Parallel reading view — P2, S
- **Exists:** compare mode in `bible-extras.js` (verify scope) and the Editions tab. **How:** a two-column synchronized chapter view (any two editions, including Greek/Latin/Arabic with RTL), stacked on phones verse by verse.

### F-08 · Verse images and share cards with attribution — exists, polish P2
- `quote-cards.js` already makes share cards. Add the edition name and licence automatically (BSB, KJV, WEB are fine to share).

---

## 2. Theology and apologetics

### F-10 · Doctrine hubs ("Factbook") — P2, L
- **Who:** theology student, catechist, apologist. **Competitor:** Logos Factbook.
- **Exists (scattered):** doctrine timeline (`ref-doctrines`), what the churches teach (`ref-traditions`), councils, heresies, glossary, studies, episodes.
- **How:** one page per doctrine (Trinity, Christology, Eucharist, justification, Mary, papacy, icons, purgatory, Filioque, sacraments, canon, Scripture and tradition…) that gathers: definition (glossary), key Scripture (with F-05 panels), the Fathers (timeline), councils, each tradition's teaching, the episodes, the debates, and ready-made studies. Generated from existing data plus a mapping file.
- **Acceptance:** ≥ 12 hubs; each section populated from data, no hand-copied text; every quotation verified.

### F-11 · Argument maps from Studies — P3, M
- **Exists:** Studies have For/Against columns and "answers" links between items (`it.answers`).
- **How:** a map view that draws claims, evidence and rebuttals as a tree (SVG), with the strength labels the app already uses. Export as image/PDF.
- **Why:** visualises the structure of a debate; unique in the market.

### F-12 · Guided study paths — P2, M
- Paths such as "Why Christians disagree about the Eucharist (6 sessions)", "Introduction to the Church Fathers (10)", "The creeds line by line (8)". Each session: an episode, a passage with the Fathers, a primary text excerpt, and three recall questions (F-30).

### F-13 · Catechisms and creeds as navigable texts — P2, M
- **Exists:** creeds and confessions in `ref-texts` (Orthodox Longer Catechism, Luther's Small Catechism, Baptist Confession 1689, Westminster, etc.).
- **Add:** paragraph-level anchors, cross-links from paragraphs to Scripture and Fathers, and compare-by-article (Nicene Creed article 8 vs the Filioque in each tradition). The *Catechism of the Catholic Church* is copyrighted (Libreria Editrice Vaticana): link to vatican.va paragraphs rather than reproducing; the *Roman Catechism* (Trent) and the Baltimore Catechism are public domain.

---

## 3. Church history

### F-20 · "The Church in a Year" — P1, S
- **Who:** casual reader, practising Christian. **Competitor:** Ascension's *Bible in a Year* drove a #1 app.
- **Exists:** ~120 episodes, reading plans engine (`hcc.plan`).
- **How:** a 365-day plan: one episode or a short reading per day (5–8 minutes), paired with a Scripture passage and a prayer from the same period; Android widget and daily reminder already exist. Start any day; no streak penalties.
- **Acceptance:** plan covers all episodes; each day has reading + Scripture + prayer; progress syncs.

### F-21 · Threads: follow anything through time — P3, L
- **Who:** historian, student. **Unique.**
- **How:** pick a person, place, doctrine, council or text; see a vertical timeline of every episode paragraph, council, Father and document that mentions it, with the map position at each point. Data: the people directory, gazetteer, episode tags and dates already extracted by `cast-maps-notebook.js` date detection; build the index at build time.
- **Example:** "Alexandria" → Philo, Clement, Origen, Arius, Athanasius, Cyril, Chalcedon, the Coptic Church, the Arab conquest, the modern Coptic Patriarchate.

### F-22 · Synchronised timeline: history × Scripture × doctrine — P3, M
- Extend `ref-zoom` with lanes for (1) when NT books were written (with scholarly ranges), (2) councils and doctrinal definitions, (3) the Fathers' lifespans, (4) the spread map. Selecting a span filters every lane. Use ranges and "disputed" styling rather than false precision.

### F-23 · Primary-source reader with parallel original — exists, extend P2
- **Exists:** `texts-reader.js` with Greek/Latin/Syriac originals for some texts. **Add:** more texts from public-domain ANF/NPNF (CCEL), e.g. Chrysostom's homilies on the Gospels, Augustine's *City of God*, Cyril's *Catechetical Lectures*, Gregory of Nyssa; chapter navigation; footnotes from the translators; authenticity box on every text.

---

## 4. Prayer and spiritual life

### F-30 · Daily Office builder (public-domain offices) — P1, L
- **Who:** practising Christian of any tradition. **Competitors:** Universalis, iBreviary, Divine Office, Coptic Reader.
- **Licensing reality:** the modern Roman *Liturgy of the Hours* (ICEL/USCCB) and current Orthodox translations are copyrighted. Public-domain options: **BCP 1662 Morning and Evening Prayer and Compline** (Crown copyright in the UK only via letters patent; public domain elsewhere; see [14](14-data-sources-and-licensing.md)), the **Coverdale Psalter**, **Agpeya** in older public-domain English (verify edition), **Horologion** excerpts from public-domain translations, the Latin **Breviarium Romanum** (1911/1960 typical editions) with public-domain English translations.
- **How:** an ordered office for the hour and season, built from the existing lectionaries (BCP office already present), psalter cycle and prayers. Layered text with role toggles (Coptic Reader's idea): officiant/people, rubrics on/off, language layers.
- **Acceptance:** BCP Morning/Evening Prayer for any date matches the 1662 rubrics for psalms and lessons (test 30 dates); Compline available offline.

### F-31 · Prayer rule / routine builder — P1, M
- **Who:** practising Christian. **Exists:** prayers, favourites, "Pray slowly" mode, notifications on Android.
- **How:** a routine is an ordered list (e.g. Trisagion prayers → Psalm 51 → Jesus Prayer ×33 → intercessions → Lord's Prayer) with optional reminders. Ship templates per tradition (Orthodox morning rule, Anglican Compline, Catholic Angelus at noon, Coptic Agpeya hour). Step-by-step full-screen "pray" view, distraction-free (Direction D).
- **Acceptance:** create, reorder, run and schedule a routine; works offline; nothing gamified.

### F-32 · Rosary and prayer-rope counters — P2, S
- Tap-anywhere bead counter with haptics, mysteries by day (Catholic), Jesus Prayer counter (Orthodox, 33/50/100), Chaplet; texts already in `PRAYERS.json` (Hail Mary, Glory be, Jesus Prayer).

### F-33 · Examination of conscience — P2, S
- Several public-domain forms (based on the Ten Commandments, the Beatitudes, the Seven Deadly Sins; an Ignatian Examen in a neutral wording). **Never stored by default**; an explicit "keep a private note" option, stored encrypted if the device PIN API allows.

### F-34 · Intentions and a spiritual journal — P2, M
- Private intentions list (people, needs) with "remember in prayer" reminders and a record of answered prayers; a journal with entries linked to verses, prayers and episodes (backlinks). Stored locally; included in backup; optional passphrase encryption (Web Crypto).

### F-35 · Church-year companion — P1, S
- **Exists:** calendar in seven traditions, Easter computation, lectionaries. **Add:** a Home panel that explains *today* in the reader's tradition (season, feast, fasting rule, readings, saint), and **Orthodox fasting guidance** (Old/New Calendar), the most requested Orthodox feature in competitor reviews.

---

## 5. Learning

### F-40 · Recall practice on history and doctrine — P2, M
- **Who:** student, catechist, casual learner. **Open ground** in the category.
- **How:** 3–5 questions at the end of each episode generated **by hand or by template from structured data** (dates, people, councils), never by an LLM at runtime. Spaced repetition (SM-2 or FSRS, both small) across everything the reader has studied. No leaderboards.
- **Acceptance:** each episode has ≥ 3 questions with an answer that cites the paragraph; review queue persists; no question references a fact not in the app.

### F-41 · Scripture and creed memorisation — P2, S
- First-letter mode, cloze deletion, type-the-verse; creeds and short prayers too (Nicene Creed, Lord's Prayer, Jesus Prayer). Spaced repetition shared with F-40.

### F-42 · Biblical language primers — P4, L
- 20 short lessons for Koine Greek and Biblical Hebrew built on the existing lexicon and the most frequent words (vocabulary lists by frequency from the concordance). Reuse F-41 flashcards.

### F-43 · Class mode — P3, M
- A teacher shares a study or path file; students import; nothing goes through a server. Presentation mode (Coptic Reader) for projecting a passage, a map or the timeline.

---

## 6. Personal knowledge

### F-50 · One notebook across the app — P1, M
- **Exists separately:** episode highlights (`hcc.notes`), Bible notes and tags (`hcc.bnotes`), bookmarks (`marks`), studies, own prayers.
- **How:** a unified **Notebook** with filters (kind, tag, book, season), full-text search, backlinks ("3 notes mention Nicaea"), and export (Markdown, Word, JSON). Storage in IndexedDB (A-08).

### F-51 · Workspaces — P3, M
- **Competitor:** AndBible workspaces, Logos layouts. Save a desktop layout (Bible + Fathers + a text + a study) as a named workspace; reopen it in one click.

### F-52 · Low-friction sync — P2, M (optional, never required)
- Keep file sync. Add: (a) iCloud Drive/Files-based sync on iOS through the File System Access fallback (an "Export to Files" + "Open from Files" flow with merge), and (b) optional end-to-end-encrypted sync through a passkey-derived key and any WebDAV/Nextcloud URL the reader supplies. No server operated by the project.

---

## 7. Innovative, differentiating

| ID | Idea | Why it is unique | Priority |
|---|---|---|---|
| F-60 | **Source-only research assistant**: a question returns *only* passages, with citations, from the app's verified corpus (Bible, Fathers, councils, catechisms, episodes), ranked by semantic similarity; no generated prose | Avoids the 15–60% misquotation problem; answers are verifiable by construction | P3 |
| F-61 | **Knowledge graph explorer** (people ↔ places ↔ councils ↔ doctrines ↔ texts ↔ verses) as a navigable graph and as "Threads" (F-21) | The data already exists; no Christian app exposes it | P3 |
| F-62 | **Interpretation through time**: for a verse, a timeline of how it was read (Fathers → medieval → Reformation → modern magisterial statements), from public-domain sources | Shows development honestly | P4 |
| F-63 | **Liturgy across rites**: one moment (e.g. the Creed, the epiclesis, the dismissal) shown in Roman, Byzantine, Maronite, Coptic, Armenian, Anglican forms side by side | `ref-rites` started this; extend with texts where public domain | P3 |
| F-64 | **Pilgrim mode**: places in the gazetteer near you (opt-in location, on device only), with the episodes and saints connected to them | Uses `PLACES.json` coordinates | P4 |
| F-65 | **Dispute ledger**: every "disputed" label in the app collected on one page with the scholarly positions and sources | Turns honesty into a feature | P2 |

## 8. Deliberately not recommended

| Idea | Why not |
|---|---|
| Generative AI chat about faith | Misquotation and bias risk documented in 2026 reporting; contradicts the app's core promise. See [12](12-content-and-theological-integrity.md#ai). |
| Streaks with loss penalties, leaderboards | Turns prayer into performance; frequent complaint pattern in habit apps. Use gentle "days you prayed this month" instead, private. |
| Social feed, comments, public prayer walls | Moderation burden, privacy risk, needs a server. Share files and links instead. |
| Licensed modern translations (NIV, ESV, NABRE) bundled | Fees and terms incompatible with a free, open, offline app. The user-edition import already lets readers add their own. |
| Video production | Expensive; BibleProject already does it well. Link out where helpful. |
| Celebrity-narrated content | Brand risk, cost, not aligned with the "sources first" identity. |
