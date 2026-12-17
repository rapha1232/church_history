# Licences of the texts and data

Everything the app ships is in the public domain or under an open licence. This file lists each dataset, where it
came from, its licence, the attribution it asks for, and the files that hold it. A CI check
(`python3 tests/licenses.py`) fails if a folder or file in `site/bible/` is not named here.

The app's own code is under the licence in [`LICENSE`](LICENSE). Narrative text written for this app (the seasons and
episodes, reference pages, study notes) is part of this repository under the same licence, and so are its translations
(`content/l10n/`, `site/l10n/`), which were made with AI help and are marked as such in the app.

## Bible texts

| Files | Content | Source | Licence | Attribution |
|---|---|---|---|---|
| `site/bible/kjv/` | King James Version, with Apocrypha (KJV, KJV+A) | eBible.org | Public domain (Crown patent applies in the UK only) | "King James Version (eBible.org edition, public domain)" |
| `site/bible/bsb/` | Berean Standard Bible (BSB), unchanged | BereanBible.com (`bsb.txt`) | Public domain since April 2023; credit requested, and a modified text may not use the BSB name | "The Holy Bible, Berean Standard Bible (BSB), public domain; BereanBible.com" |
| `site/bible/bsbr/` | The BSB in its own word order, with the Hebrew or Greek word, transliteration and Strong's number of each phrase | BereanBible.com translation tables (`bsb_tables.xlsx`) | Public domain: "All files offered for download via BereanBible.com … are dedicated to the public domain. This includes … translation tables" (berean.bible/terms.htm) | "Berean Standard Bible translation tables (BereanBible.com, public domain)" |
| `site/bible/web/` | World English Bible, with its Catholic and Orthodox canons (WEB, WEB-C, WEB-O) | eBible.org | Public domain | "World English Bible (eBible.org, public domain)" |
| `site/bible/dra/` | Douay–Rheims, 1899 American edition | eBible.org | Public domain | |
| `site/bible/lxx/` | Brenton, *The Septuagint Version of the Old Testament* (1851), English | eBible.org | Public domain | |
| `site/bible/lxxg/` | The Septuagint Greek text as printed by Brenton | eBible.org | Public domain | |
| `site/bible/vul/` | Vulgata Clementina | eBible.org | Public domain | |
| `site/bible/arb/` | Arabic Van Dyck Bible | eBible.org | Public domain | |
| `site/bible/rv1909/` | Reina-Valera 1909 (Spanish), built by `tools/bibles.py` | eBible.org (spaRV1909) | Public domain | |
| `site/bible/lsg1910/` | Louis Segond 1910 (French), built by `tools/bibles.py` | eBible.org (fraLSG) | Public domain | |
| `site/bible/bpm/` | Bíblia Portuguesa Mundial (Portuguese), built by `tools/bibles.py` | eBible.org (porbrbsl) | Public domain | |
| `site/bible/grk/` | Greek New Testament (NA28 text), with word data | STEPBible.org, Tyndale House Cambridge: TAGNT | CC BY 4.0 | "STEPBible.org, Tyndale House Cambridge, CC BY 4.0" (shown in the study panel) |
| `site/bible/wj.js` | Words of Jesus (red letters), as character ranges | eBible.org USFM `\wj` markers | Public domain | |
| `site/bible/manifest.js` | List of editions and books, with each edition's source line | Built from the above | As above | |
| `site/l10n/ep/` (Bible verses quoted in translated episodes; kept in `content/l10n/ep/bible/`) | The few verses an episode quotes, word for word, in the reader's language | eBible.org: Reina-Valera 1909 (spaRV1909), Louis Segond 1910 (fraLSG), Bíblia Portuguesa Mundial (porbrbsl); Arabic from `site/bible/arb/` (Van Dyck) | Public domain | The edition is named under each quoting paragraph |

## Original languages, lexicons and study data

| Files | Content | Source | Licence | Attribution |
|---|---|---|---|---|
| `site/bible/orig/` | Greek and Hebrew word data per verse (TAGNT, TAHOT) | STEPBible.org | CC BY 4.0 | "STEPBible.org, CC BY 4.0" |
| `site/bible/lex/` | Greek and Hebrew lexicons (TBESG, TBESH) and the Greek form index | STEPBible.org | CC BY 4.0 | as above |
| `site/bible/var/` | Differences between the Textus Receptus and Nestle–Aland that change a translation (from TAGNT; `tools/variants.py`) | STEPBible.org | CC BY 4.0 | as above |
| `site/bible/conc/` | Strong's-number concordance, built from the word data | STEPBible.org | CC BY 4.0 | as above |
| `site/bible/names.js` | People and places in the Bible | STEPBible.org (TIPNR) | CC BY 4.0 | as above |
| `site/bible/xref/` | Cross-references | OpenBible.info | CC BY | "Cross-references: OpenBible.info" |
| `site/bible/arcs.js` | Chapter-level cross-reference arcs, built from the cross-references | OpenBible.info | CC BY | as above |
| `site/bible/topics.js` | Topical index | OpenBible.info | CC BY | as above |
| `site/bible/dcnt.js` | Allusions to the deuterocanon in the New Testament | Built by `tools/dc_allusions.py` from the texts above | As its sources | |

## Church Fathers and early Christian texts

| Files | Content | Source | Licence | Attribution |
|---|---|---|---|---|
| `site/bible/fath/` | The Fathers' commentary on the Bible: excerpts, each with an authenticity code (`tools/fathers_auth.py`) | HistoricalChristianFaith Commentaries Database; translations from the Ante-Nicene and Nicene and Post-Nicene Fathers and the Oxford *Catena Aurea* (1841–45), filtered to public-domain translations by `tools/fathers.py:public()` | Public domain (translations) | "via the HistoricalChristianFaith Commentaries Database" |
| `src/pages/reference/ref-rites.html` (the same moment in eight liturgies) | Short quotations from eight eucharistic liturgies (`tools/liturgies.py`) | *The Roman Missal translated into the English language for the use of the laity* (1861); I. F. Hapgood, *Service Book of the Holy Orthodox-Catholic Apostolic Church* (1906); *Ante-Nicene Fathers* vol. 7 (1886): the liturgies of St James, St Mark and Addai and Mari; F. E. Brightman, *Liturgies Eastern and Western* vol. 1 (1896): the Armenian liturgy and the Ethiopian Anaphora of the Apostles; the Book of Common Prayer (1662) | Public domain (published before 1930); in the United Kingdom the 1662 Prayer Book text is under the Crown's perpetual rights, and only short passages are quoted | Each source named on the page |
| `site/bible/texts/*.js` (except `*.orig.js`) | Early Christian texts in English | CCEL editions of the ANF, NPNF, Lightfoot's *Apostolic Fathers* and others; each text names its edition and translator | Public domain (texts) | Edition and translator shown on every text |
| `site/bible/texts/*.orig.js` (Greek, Latin) | Original-language texts | Open Greek and Latin (First1KGreek, csel-dev), digital editions of public-domain printed texts | **CC BY-SA 4.0** (kept in separate files, as share-alike requires) | Edition named in each file (`ed`, `lic`) |
| `site/bible/texts/aphrahat.orig.js` (Syriac) | Aphrahat, *Demonstrations* | Parisot's edition (public domain), TEI by James E. Walters, Digital Syriac Corpus | CC BY 4.0 | "Digital Syriac Corpus, CC BY 4.0" |
| `site/bible/doctrines.js` | Doctrine timelines: quotations, each verified against its source text at build time | Quotations from the public-domain texts above; selection and notes written for this app | As its sources | |
| `site/bible/studies.js` | Ready-made studies: quotations verified against their sources | as above | As its sources | |

## Calendars and readings

| Files | Content | Source | Licence | Attribution |
|---|---|---|---|---|
| `site/bible/lect.js` | Book of Common Prayer (1979) daily office lectionary | reubenlillie/daily-office (JSON) | MIT (data); the 1979 BCP is public domain | |
| `site/bible/office.js` | Book of Common Prayer (1979): the collects (contemporary) and Daily Evening Prayer, Rite Two | bcponline.org transcription, built by `tools/office.py` | Public domain (the 1979 BCP) | |
| `site/bible/vespers.js` | Great Vespers of the Byzantine rite: its fixed parts | I. F. Hapgood, *Service Book of the Holy Orthodox-Catholic Apostolic (Greco-Russian) Church* (1906), built by `tools/vespers.py` | Public domain (published 1906) | "Hapgood, Service Book (1906)" |
| `site/bible/orientalhours.js` | The Armenian Hours (Terce, Sext and None) and the order of the Coptic Agpeya (its psalms and Gospels, read from the reader's Bible) | F. C. Conybeare, *Rituale Armenorum* (Oxford, 1905), Appendix I, built by `tools/orientalhours.py`; the Agpeya's order of psalms and Gospels as listed in *The Agpeya* (St Mark Coptic Orthodox Church, Jersey City): facts, no text quoted | Public domain (published 1905) | Named under the office |
| `site/bible/compline.js` | Compline of the Roman Breviary (the Breviary of Trent before 1911) | John, Marquess of Bute, *The Roman Breviary* (1879), vol. 1; hymns in J. H. Newman's translation; built by `tools/compline.py` | Public domain (published 1879) | "Bute, The Roman Breviary (1879)" |
| `site/bible/littlehours.js` | Prime, Terce, Sext and None of the Roman Breviary: Psalter texts, antiphons, chapters and responsories | John, Marquess of Bute, *The Roman Breviary* (1879), vol. 1, pp. 114–145 (archive.org `romanbre01cath`); hymns in Newman's translation | Public domain (published 1879) | "Bute, The Roman Breviary (1879)" |
| `site/bible/romanlauds.js` | Lauds of the Roman Breviary for each day of the week: antiphons, the Song of the Three Holy Children, chapters, hymns, Benedictus, Preces, Commemorations, anthems of the Blessed Virgin (the psalms and other canticles are read from the reader's Bible) | John, Marquess of Bute, *The Roman Breviary* (1879), vol. 1, pp. 84–113 (archive.org `romanbre01cath`); hymns in Newman's translation; built by `tools/romanlauds.py` | Public domain (published 1879) | "Bute, The Roman Breviary (1879)" |
| `site/bible/romanmattins.js` | Mattins of the Roman Breviary for each day of the week: Invitatory with Psalm 94, hymns, antiphons, Verses, Absolutions and Blessings, the Te Deum (the psalms are read from the reader's Bible; the Lessons and Responsories are proper and not included) | John, Marquess of Bute, *The Roman Breviary* (1879), vol. 1, the Psalter, pp. 1–83 (archive.org `romanbre01cath`); hymns in Newman's translation; built by `tools/romanmattins.py` | Public domain (published 1879) | "Bute, The Roman Breviary (1879)" |
| `site/bible/romanvespers.js` | Vespers of the Roman Breviary for each day of the week: antiphons, chapters, hymns, Magnificat, Preces, Commemorations (the psalms are read from the reader's Bible) | John, Marquess of Bute, *The Roman Breviary* (1879), vol. 1, pp. 146–171 (archive.org `romanbre01cath`); hymns in Newman's translation; built by `tools/romanvespers.py` | Public domain (published 1879) | "Bute, The Roman Breviary (1879)" |
| `site/bible/latin.js` | The 50 most frequent word forms of the Vulgate, each with a verse in Latin and in the Douay-Rheims (Latin primer, made by `tools/latin.py`) | Counted from `site/bible/vul/` and `site/bible/dra/` above (eBible.org) | Public domain | |
| `site/bible/syriac.js` | The 50 most frequent lexemes of the Peshitta New Testament, each with a verse in Syriac and the KJV, and the Lord's Prayer word by word (Syriac primer, made by `tools/syriac.py`) | ETCBC/syrnt (github.com/ETCBC/syrnt), the Text-Fabric edition of the SEDRA database by George A. Kiraz and James W. Bennett; English from `site/bible/kjv/` | Peshitta text public domain; the dataset MIT | "Peshitta text and lexemes: SEDRA (Kiraz and Bennett), via ETCBC/syrnt (MIT)" (shown on the page); how to say the words: Gareth Hughes's transliteration of the Lord's Prayer on Wikimedia Commons (GFDL / CC BY-SA 3.0), the vowel-pointed text on "File:Recording 1648798987707.ogg" by Florin Ciprian Bodin (CC BY 3.0), and Wiktionary (CC BY-SA 4.0), each word checked by `tools/syriac.py` |
| `src/js/examen.js` (in `site/index.html`) | St Ignatius of Loyola, the General Examen (*Spiritual Exercises* §43) | Translated by Father Elder Mullan, S.J. (New York: P.J. Kenedy, 1914), as transcribed by the Christian Classics Ethereal Library | Public domain (published 1914) | Named in the app |
| `site/bible/lect2.js` | Catholic Mass reading references; Orthodox (OCA) lectionary | cpbjr/catholic-readings-api; brianglass/orthocal | MIT (references only, no liturgical text) | |
| `site/bible/maro.js` | Maronite celebrations and reading references | Liturgical calendars of the Eparchy of Saint Maron of Brooklyn and the Eparchy of Saint Maron of Canada | Facts and references only; no liturgical text is copied | Named in the app |

## Images, fonts and code

| Files | Content | Source | Licence |
|---|---|---|---|
| `site/img/` | 344 pictures | Wikimedia Commons | Public domain or Creative Commons, per image; author, licence and source shown in the app (`src/data/IMG.json`) |
| `android/assets/fonts/`, `android/res/font/` | Literata, Source Sans 3, Atkinson Hyperlegible | Google Fonts | SIL Open Font License 1.1 |
| `src/js/qrcode.js` | QR code generator | Kazuhiko Arase, qrcode-generator | MIT |

## Not included, on purpose

Modern copyrighted translations (NIV, ESV, NABRE, NRSV, NKJV), the text of the *Catechism of the Catholic Church*, and
current copyrighted liturgical books are not shipped. A reader may add a translation they have the right to use with
**Settings → Bible editions from a file**; it stays on their device.
