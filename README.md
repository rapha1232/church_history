# History of the Christian Church

A story-driven history of the Church in fifteen seasons, with the whole Bible in fourteen editions (Spanish, French, Portuguese and Arabic among them),
the original Greek and Hebrew with a lexicon, the Church Fathers on every verse, maps, a zoomable
timeline, daily readings for Catholic, Orthodox and Anglican traditions, a book of prayers
from across the Church, sorted by theme, a calendar of saints and feasts (Roman, Byzantine, Maronite,
Anglican, Coptic, Ethiopian and Armenian), the lists of apostolic succession, the heresies and the councils that answered them,
guides to church buildings, the liturgy and icons, and an animated map of how Christianity spread.
It also compares what seven traditions teach in their own confessions, names the parts of worship in four rites,
maps every place in a Bible chapter, searches everything the Fathers wrote on the Bible, and has Ephrem's hymns and
Aphrahat's Demonstrations (with the Syriac), Eusebius' *Church History*, Augustine's *Confessions*, Athanasius, Tertullian,
Egeria's pilgrimage and the Rule of Benedict in full. A page for each of 45 Church Fathers, a gazetteer of ninety places,
side-by-side comparisons of people, councils and traditions, and a page on how the date of Easter is reckoned complete
the reference shelf; the calendar also follows the Coptic, Ethiopian and Armenian years. Every page can be cited
(Chicago, MLA, APA, BibTeX), and a study can be saved as a Word handout. The glossary, misconceptions, episode summaries and season introductions are also in
Spanish, Portuguese, French and Arabic. Notes and progress can be synced through a file on Google Drive, Dropbox or OneDrive,
or moved with a link. **Everything in the app** (`#ref-tools`) lists every page and tool.
Every page can be printed or saved as PDF. It runs as a web page,
an Android app and an installable iPhone/iPad web app, and works fully offline.

## Get the app

- **Android:** open the [latest release](../../releases/latest) and download `ChurchHistory-<version>.apk`.
  Open it on your phone to install it (allow installs from your browser or files app if asked). After that the app
  **updates itself**: it offers each new release when you open it. See [docs/DISTRIBUTION.md](docs/DISTRIBUTION.md).
- **iPhone and iPad:** open the web app (GitHub Pages, see below) in Safari, tap **Share → Add to Home Screen**.
  On the home page, **Save everything for offline** stores all texts and images on the device.

## What is in this repository

| Folder | Contents |
|---|---|
| `src/` | **The web app's source.** Pages (one file per `<article>`), stylesheets, scripts, JSON data and partials, put together into `site/index.html` by `scripts/build_site.py`. See [src/README.md](src/README.md) for how to edit a page or add a feature. |
| `site/` | The built app. `index.html` is generated from `src/` and not committed. Also here: all images (`img/`, 344 pictures) and the Bible library (`bible/`: fourteen editions, Greek and Hebrew word data, lexicons, cross-references, the Fathers' commentary, topics, people and places, lectionaries, early Christian texts). This is exactly what ships in the APK and the web app. |
| `android/` | The Android project (Gradle, Kotlin and Java): WebView shell, bridge, widgets, notifications, study packs, backup, updater, resources in five languages, bundled fonts, unit tests in `android/test/`. |
| `DESIGN.md` | The design contract: audit of the app, design direction and research, tokens, components, banned patterns and a checklist. Read it before changing the look. The design layer itself is `src/css/design.css` and `src/js/design.js`. |
| `docs/` | `DISTRIBUTION.md`: signing key, releases, self-updates and free ways to distribute the app. |
| `tools/` | Generators for the data in `site/bible/`: Bible texts (`bible.py`, `orig.py`, `bib2.py`, `tipnr.py`, `topics.py`, `wj.py`, `lect2.py`), the Fathers' commentary (`fathers.py`) and the index of the Church Fathers built from it (`fathers_index.py`), the gazetteer of places (`places.py`), the early Christian texts (`fathers_texts.py` and `more_texts.py`, from public-domain CCEL editions, and `originals.py`, the Greek and Latin originals from Open Greek and Latin, CC BY-SA 4.0), the deuterocanon parallels (`dc_allusions.py`), the doctrine timeline (`doctrines.py`, which checks every quotation against its source), what the churches teach (`traditions.py`, the same check; it also added the Orthodox Longer Catechism, Luther's Small Catechism and the Baptist Confession of 1688 to the library), the people directory (`people.py`), one rite, many names (`rites.py`), the Maronite calendar and readings (`maronite.py` with `maronite_parse.py`, from the eparchial liturgical calendars, with the rules of the Maronite year for the years they do not cover), the Syriac Fathers (`syriac_texts.py`, from NPNF and the Digital Syriac Corpus, CC BY 4.0), the verse of the day in every edition the widgets offer (`widget_verses.py`), the translations (`l10n.py`), the ready-made studies (`studies.py`) and the Arabic Bible (`arabic.py`, from eBible.org's public-domain Van Dyck text). Also the Android resources (`widget_res.py`, `strings_res.py`, `icon.py`), fonts (`fonts.js`) and the widget data (`quotes.json`, `verses.json`, `onthisday.json`). |
| `content/` | `docs.json`: the creeds and confessions library that `tools/doctrines.py` and `tools/traditions.py` check quotations against. `l10n/<lang>.txt`: the glossary, misconceptions and episode summaries in Spanish, Portuguese, French and Arabic (built by `tools/l10n.py` into `site/l10n/`). |
| `scripts/` | `build_site.py` (builds `site/index.html` from `src/`), `build_native.py` (turns every episode into JSON for the native Android app in progress; the website is unchanged), `build_apk.sh` (Android build, APK and AAB), `prepare_assets.py` (copies the site into the app, leaving out the study packs) and `build_pwa.py` (iPhone/iPad web app). Both packaging scripts build the page themselves. |
| `tests/` | `build_check.sh` (the page builds; generated data is current; quotations and translations checked; `links.py`: every internal link resolves), `smoke.js` (the app runs in Chromium), `a11y.js` (axe-core finds no serious WCAG 2.1 AA problem on the main pages, in every theme), `visual.js` (screenshots of the home page, an episode and the Bible in every theme, compared with `tests/visual/`; `UPDATE=1` makes new ones after a deliberate change) `lazy_pages.js` (lazy pages leave every page as it is) and `slop.js` (no pattern from the DESIGN.md ban list in the rendered pages: default indigo, decorative gradients, emoji icons, sans-serif display headings, rounded cards with a coloured left border, invented metrics, filler copy, placeholder image services). |
| `.github/workflows/` | Checks on every pull request, automatic releases and the web app (below). |

The generators in `tools/` were written for a working tree that also holds the downloaded source
data (Bible texts from eBible.org, STEPBible data, OpenBible.info cross-references and topics,
the HistoricalChristianFaith commentaries, CCEL texts). Those downloads are large and are not
stored here; everything they produce is already in `site/bible/`. To change the app, edit `src/`
and push.

## Releases: a downloadable APK for every release (and self-updates)

The **Release APK** workflow builds the Android app from `site/` and `android/` and attaches the APK
to a GitHub release. Start it in any of these ways:

```bash
git tag v169.0.0
git push origin v169.0.0
```

or publish a release from the GitHub website with such a tag, or run the workflow by hand
(Actions → Release APK → Run workflow). Versions are `MAJOR.MINOR.PATCH`, and the tag sets both the version name
and the Android version code, `MAJOR×100000 + MINOR×100 + PATCH` (`v169.2.3` → code 16900203; older tags such as
`v168` count as `168.0.0`). Google Play needs that code to grow with every upload, and it does.

**Automatic releases.** Merging a change to `src/`, `site/` or `android/` into `main` makes the **Release on merge**
workflow tag that commit with the next version (`scripts/next_version.sh`) and start the Release APK build for it.
Label the pull request to pick the kind of release:

| Label (or word in the merge message) | Version | Checks |
| --- | --- | --- |
| `major` / `[major]`: a Play Store release | `v168.4.2` → `v169.0.0` | the full checks (a11y, visual, slop) on the pull request and again on `main` before tagging; no tag if they fail; Android unit tests |
| none: an ordinary release | `v168.4.2` → `v168.5.0` | the quick checks (build, smoke, lazy, unit, pwa) on the pull request; Android unit tests |
| `patch` / `[patch]`: a small fix | `v168.4.2` → `v168.4.3` | as above |
| `[skip release]` | no release | |

**Test builds.** To try a small feature on a phone before merging, run **Actions → Test build → Run workflow** on its
branch. It builds that branch with no tests and publishes a pre-release such as `v168.4.3-test.12`. Installed apps
don't offer pre-releases as updates, so install its APK by hand; the next real release installs over it.

### One-time setup: the signing key

Android only installs an update if it is signed with the same key as the installed app. The key is
not stored in this public repository. Add it once under **Settings → Secrets and variables → Actions**:

- `KEYSTORE_B64`: the release keystore, base64-encoded (`base64 -w0 release.jks`)
- `KEYSTORE_PASS`: its password

Without these secrets the workflow still produces an APK, signed with a temporary key and marked
with a warning; it installs on a new phone but cannot update an existing installation.

## The web app on GitHub Pages (no file limits)

The **Web app** workflow publishes the iPhone/iPad web app on every push to `main` that touches
`src/` or `site/`. Enable it once under **Settings → Pages → Build and deployment → Source: GitHub Actions**.
It is then served at `https://<owner>.github.io/church_history/`.

## Build locally

```bash
python3 scripts/build_site.py                      # the page: site/index.html (open it in a browser)
python3 scripts/build_pwa.py pwa                     # web app into pwa/
KEYSTORE=release.jks KEYSTORE_PASS=... bash scripts/build_apk.sh 1900 19.0   # APK and AAB into dist/
(cd android && ./gradlew testDirectReleaseUnitTest)                                 # unit tests
```

`build_apk.sh` needs JDK 17 or later, the Android SDK (platform android-36; set `ANDROID_HOME`) and Python 3.
Gradle downloads everything else. Widget resources and the interface strings come from `tools/widget_res.py` and
`tools/strings_res.py` (English, Spanish, Portuguese, French and Arabic).

### Study packs

The word-by-word Greek and Hebrew, the lexicons and concordance, the Greek Bible and the Vulgate are left out of the
APK. That brings it down from 63 MB to about 50 MB. The app downloads each file from the GitHub Pages web app the
first time it is needed and keeps it. **Settings → Offline study packs** downloads a whole pack ahead of time.
The web app must stay published for this.

### Bible editions from a file

**Settings → Bible editions from a file** adds a translation from a JSON file to the device it is used on
(formats: `[{book, chapters:[{chapter, verses:[{verse, text}]}]}]`, `{books:[…]}` or `{"Genesis":{"1":{"1":"…"}}}`).
It is stored only on that device and never added to this repository. Use it only for translations you have the right
to use: copyrighted translations such as the NABRE (© Confraternity of Christian Doctrine) cannot be redistributed
in this public app without the publisher's licence.

## Sources and licences

The full list, file by file, is in [LICENSES.md](LICENSES.md). The editorial charter is in [CHARTER.md](CHARTER.md) and
the privacy statement in [PRIVACY.md](PRIVACY.md): the app collects nothing.

Texts and data are public domain or openly licensed: KJV, WEB, Douay–Rheims, Brenton’s Septuagint
and Clementine Vulgate (eBible.org, public domain); Greek and Hebrew word data, lexicons and the
people and places index (STEPBible.org, CC BY 4.0); cross-references and topics (OpenBible.info,
CC BY); the Fathers’ commentary (public-domain translations via the HistoricalChristianFaith
Commentaries Database); BCP daily office (public domain; JSON by reubenlillie/daily-office, MIT);
Orthodox lectionary (orthocal, MIT); Catholic reading references (catholic-readings-api, MIT); Maronite celebrations and reading references from the liturgical calendars of the Eparchy of Saint Maron of Brooklyn and the Eparchy of Saint Maron of Canada (facts and references only; no liturgical text); Aphrahat's Syriac text
(Parisot, public domain; TEI edition by James E. Walters, Digital Syriac Corpus, CC BY 4.0); QR codes drawn with
qrcode-generator by Kazuhiko Arase (MIT).
Images are public domain or Creative Commons; each picture’s author, licence and source are shown
in the app.
