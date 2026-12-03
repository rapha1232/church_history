# 14 · Data sources and licensing

[← 13 Technical architecture](13-technical-architecture.md) · [Contents](README.md) · Next: [15 Development roadmap →](15-development-roadmap.md)

> I am not a lawyer. This is a product-level review of published licence terms as found in December 2026. Check anything marked ⚠ with the rights holder before shipping it.

## 1. Principle

The app is **offline-first, free and open**. That rules out two kinds of content:
1. Content whose licence forbids redistribution in an open repository or app bundle.
2. Content whose licence requires a per-user or online-only API.

So any **API is a build-time source or a test oracle, never a runtime dependency.**

## 2. What the app uses today

From `README.md` ("Credits") and `tools/`:

| Content | Source | Licence | Notes |
|---|---|---|---|
| KJV, WEB, Douay–Rheims, Brenton LXX, Clementine Vulgate and other editions | eBible.org and others | Public domain | KJV is under Crown patent **in the UK only** ⚠. Common practice is to ship it worldwide, and the patent does not bind outside the UK. |
| Arabic Van Dyck | eBible.org | Public domain | |
| Greek and Hebrew word data, lexicons | STEPBible Data (Tyndale House) | CC BY 4.0 | Attribution shown in the study panel. ✓ |
| Cross-references | OpenBible.info | CC BY | ✓ |
| Fathers' commentary | HistoricalChristianFaith Commentaries Database; translations ANF, NPNF and the Oxford *Catena Aurea* | Public-domain translations, filtered by `tools/fathers.py:public()` | ✓. See [12 · INT-02/03](12-content-and-theological-integrity.md) for curation. |
| Early Christian texts | CCEL editions of public-domain translations | Public domain (texts) | CCEL's own markup has terms; the app re-extracts the text. ✓ |
| Greek and Latin originals | Open Greek and Latin | CC BY-SA 4.0 | ⚠ Share-alike applies to derived data files. Keep these in separate files with the licence notice. |
| Syriac Fathers | NPNF and the Digital Syriac Corpus | Public domain and CC BY 4.0 | ✓ |
| BCP daily office lectionary | reubenlillie/daily-office (JSON) | MIT (JSON); the 1979 BCP is public domain | ✓ |
| Maronite calendar and readings | Eparchial liturgical calendars | ⚠ The calendars are published by eparchies. Facts such as dates and references are not copyrightable, but copied prose would be. Store references only. |
| Images | Wikimedia Commons (344 WebP) | Per-image CC or public domain, credited | Fix the `&amp;` credit ([BUG-09](03-bugs-and-issues.md#bug-09)). |
| Fonts | Literata, Source Sans 3 | SIL OFL | ✓ |

## 3. Candidates to add

| Content | Source | Licence (as published) | Fit | Recommendation |
|---|---|---|---|---|
| **Berean Standard Bible** (modern English) | [berean.bible/licensing](https://berean.bible/licensing.htm) | **Public domain since April 2023**; attribution requested; derivatives should not use the BSB name | Fills the biggest gap: a modern, readable, free translation | **Add (P1, F-01).** Ship unmodified; credit as requested. |
| Berean Interlinear / Literal | same | Public domain (BSB family) | Interlinear and reverse interlinear | Add with F-03 |
| **MACULA Greek and Hebrew** (syntax trees, glosses, semantic data) | [Clear-Bible/macula-greek](https://github.com/Clear-Bible/macula-greek) | CC BY 4.0, **with exceptions** for some layers (MARBLE/SIL lexical data) ⚠ | Phrase-level glosses, participant tracking | Add the CC BY layers only; read each subfolder's licence |
| **Tyndale Open Study Notes** | [Open Bible Data TOSN](https://freely-given.org/OBD/TOSN/details.htm) | CC BY-SA 4.0 | Good evangelical study notes | ⚠ Add only as an **optional pack**, labelled "Tyndale (evangelical) notes". Share-alike applies, and the notes are confessional, so label them by tradition. |
| Bible geocoding | [OpenBible.info Bible-Geocoding-Data](https://github.com/openbibleinfo/Bible-Geocoding-Data) | CC BY 4.0, some parts ODbL ⚠ | Places with confidence scores | Add CC BY parts to `PLACES.json` |
| Theographic knowledge graph | [theographic](https://theographic.netlify.app/about) | Licence stated inconsistently ⚠ | People, places, events linked to verses | **Hold** until the author confirms the licence. viz.bible's derived data is CC BY-SA 4.0. |
| Additional Fathers | CCEL ANF/NPNF texts not yet ingested | Public domain | More works per Father | Add gradually through `tools/fathers_texts.py` |
| Agpeya (Coptic Book of Hours) | 19th–20th-century English translations | ⚠ Most current English Agpeyas are copyright of dioceses or publishers | Needed for F-30 Oriental offices | Find a public-domain translation, or ask the Coptic Orthodox Diocese for permission. Do not scrape. |
| Book of Common Prayer 1662 | Cambridge University Press holds it under **Crown letters patent in the UK** ⚠ | Restricted in the UK; public domain elsewhere | The app already quotes collects | Low risk for short prayers. For a full 1662 office, use the 1928 US BCP or the 1979 BCP, both public domain. |
| *Catechism of the Catholic Church* | Libreria Editrice Vaticana | **Copyright** | Users want it | **Reference only**: paragraph numbers with links to vatican.va. Do not ship the text. |
| Modern licensed Bibles (NIV, ESV, NABRE, NRSV, NKJV) | Publishers | Licences with fees and terms | | **Do not add.** Incompatible with an open repo and offline bundle. Cite the BSB and WEB instead. |
| Audio Bibles | Faith Comes By Hearing (Bible.is), others | Restrictive | | Use device text-to-speech (F-02). LibriVox public-domain KJV recordings are a possible later pack. |

## 4. Free APIs (checked against the public-apis list)

Following your preference, I searched the [public-apis](https://github.com/public-apis/public-apis) catalogue (README fetched December 2026). Relevant entries:

| API | Auth | What it offers | Use here |
|---|---|---|---|
| [Bible-api](https://bible-api.com/) ([seven1m/bible_api](https://github.com/seven1m/bible_api)) | None | Public-domain translations (KJV, WEB, others) by reference | **Test oracle:** a CI job that spot-checks 100 random verses of the app's KJV and WEB against it. Not a runtime source. |
| [Sovereign Logos](https://sovereignlogos.com/developers) | None | Septuagint, KJV with Apocrypha, Geneva, WEB with citation links | Second oracle for the LXX and KJVA texts. Check its terms before automated use ⚠. |
| [Church Calendar](http://calapi.inadiutorium.cz/) (inadiutorium) | None | The Catholic (Roman) liturgical calendar | **Test oracle** for `calendar.js`: compare the app's Roman feasts and movable dates for 2026–2030 at build time. HTTP only, so use it in CI, never in the app. |
| [Hebcal](https://www.hebcal.com/home/developer-apis) | None | Hebrew calendar and Jewish holidays | Optional: show Passover next to Easter on `ref-easter` (precomputed at build time). Check the attribution terms. |
| [api.bible](https://docs.api.bible) | API key | Many licensed translations | **Do not use.** Its terms bind each translation's licence and need online use. |
| [A Bíblia Digital](https://www.abibliadigital.com.br/en), [Bible Verse](https://bibleverse-api.com/docs/) | API key | Multi-version text | Not needed. |
| [HelloAO Free Use Bible API](https://github.com/HelloAOLab/bible-api) (not in public-apis) | None | Free-use translations as static JSON (BSB among them) | A convenient **build-time** source for the BSB import. |

**Why no runtime APIs:** each call leaks the reader's reference to a third party, fails offline, and adds a dependency the app cannot control. All of these go against the [charter](12-content-and-theological-integrity.md#charter).

## 5. Compliance checklist (to add to the repo)

1. `LICENSES.md` listing every dataset, its licence, its attribution text and the files it is in. Today this is spread across the `README` credits and `ref-bib`.
2. Keep share-alike (CC BY-SA) data in **separate files**, each with its notice.
3. A CI check that every file in `site/bible/` and `src/data/` is listed in `LICENSES.md`.
4. An "About these texts" sheet in the app per edition, which mostly exists already.
5. A privacy statement ([SEC-08](04-security-and-performance.md)). Google Play requires one even when no data is collected.
