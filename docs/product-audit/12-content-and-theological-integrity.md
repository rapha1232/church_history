# 12 · Content and theological integrity

[← 11 Information architecture](11-information-architecture.md) · [Contents](README.md) · Next: [13 Technical architecture →](13-technical-architecture.md)

The app's main asset is trust, so this document gets the same care as the security audit. Each finding is backed by data or code. **Confirmed** means I reproduced or read it; **Risk** means it is plausible but was not demonstrated.

## 1. Safeguards already in place (better than the market)

| Safeguard | Where | Assessment |
|---|---|---|
| **Quotations checked against their sources at build time** | `tools/doctrines.py`, `tools/traditions.py`, `scripts/build_site.py` (verification step) | Rare in any consumer product. Keep it as a CI gate. |
| **Public-domain filter for translations** | `tools/fathers.py:26-40` (`public()`) | Excludes modern copyrighted translations from the commentary database, work by work. Good rights hygiene. |
| **Evidence labels** in the narrative (documented, probable, disputed, legendary) | Episodes, `ref-myths` | Clear and honest. |
| **Authenticity register** (genuine, debated, disputed, spurious) | `src/js/authenticity.js`, used in `texts-reader.js` and Studies | Correct idea; not yet applied to the verse commentary (finding INT-01). |
| **Edition and licence named for every text** | Bible headers, credits, `ref-bib` | Answers the top complaint about Catena ([05](05-market-research.md)). |
| **Neutral, self-chosen names for churches** | e.g. the glossary explains why "Monophysite" and "the Nestorian Church" are outsiders' terms and uses "miaphysite" and "Church of the East" | Correct and pastoral. |
| **Public verification register** | `ref-register`, `ref-report` | Readers can see what was checked. |
| **Studies without verdicts** | "The papacy" ready-made study: 7 for, 8 against, "without a verdict" | The right posture for a non-confessional app. |

## 2. Findings

<a id="int-01"></a>
### INT-01 · Pseudonymous works shown and ranked as the real author's — High · Confirmed

The verse commentary shows the *Epistle of Pseudo-Ignatius to the Tarsians*, a 4th-century work, as "Ignatius of Antioch". It shows no authenticity label (see [BUG-05](03-bugs-and-issues.md#bug-05)).

The prototypes surfaced a cause in the data pipeline. In `tools/fathers.py:70` each excerpt's sort year comes from the folder author `d`, not from the work:

```python
E[(b, c)].append([v1, v2, au, yrs.get(d, 9999) if au == d else yrs.get(d, 9999), st, q])
```

Both branches of the conditional are the same, so the condition does nothing. Line 80 then sorts by that year ("preferring … earlier writers"). The 4th-century pseudepigraphon therefore ranks as if written around 110 and takes **first place** on John 1:1 and 1:3. `tools/fdates.py:58` already knows the right date for display ("4th century"), so the display date and the ranking disagree.

- **Fix:**
  - Rank by `fdates.date_for(au, st)`.
  - Map pseudonymous titles to a separate author ("Pseudo-Ignatius").
  - Carry an `auth` field into `site/bible/fath/*.js` from the same register `authenticity.js` uses.
  - Show the label in the verse panel.
- **Acceptance:**
  - No excerpt whose title matches `Pseudo-` is shown under a genuine author's name.
  - Every excerpt in the verse panel shows its authenticity status.
  - A test asserts both.

<a id="int-02"></a>
### INT-02 · Secondary quotations look like primary ones — Medium · Confirmed

Excerpts from the *Catena Aurea* (Thomas Aquinas's 13th-century compilation, in the 1841 Oxford translation) are re-attributed to the Father the catena names, such as "Origen of Alexandria" or "John Chrysostom". This happens in `tools/fathers.py:66-69`, and the work title is still "Catena Aurea by Aquinas".

This is reasonable, but readers are not told that the words come **through a medieval anthology**, often paraphrased or abridged. Scholars would not cite them as Origen's text.

- **Fix:**
  - Label these excerpts "via the *Catena Aurea*".
  - Rank them after primary texts by the same author.
  - Where possible, link to the primary work. CCEL holds much of Chrysostom's homilies on John.

<a id="int-03"></a>
### INT-03 · Off-topic or heresiological excerpts attached to verses — Medium · Confirmed

The excerpt for John 1:2 under "Hippolytus of Rome" (*Refutation of All Heresies*, Book V) is Hippolytus **reporting a Naassene (Gnostic) interpretation** ("the cup of Anacreon…"). It is not his own reading of the verse.

The authorship of the *Refutation* is also debated in current scholarship. Matching by verse reference alone brings in passages that quote a verse only to report an opponent.

- **Fix:**
  - Keep a reviewed deny-list of excerpt IDs.
  - Add a "context: reports an opposing view" flag.
  - Start with the most-read chapters (Genesis 1–3, Psalms, the Gospels, Romans) and review a sample of 200 excerpts by hand.
- **Note:** this is a quality-of-curation issue, not a falsification. The text is a real quotation.

<a id="int-04"></a>
### INT-04 · Inconsistent work titles — Low · Confirmed

The same work appears as "Irenaeus Against Heresies Book 3" and "Against Heresies Book III". Other titles are in capitals ("AGAINST PRAXEAS 5"). This hurts citation, search and the planned "everything by this Father" views.

- **Fix:** normalise titles with a canonical work ID (CPG or CPL numbers where they exist) in `tools/fathers.py`.

<a id="int-05"></a>
### INT-05 · Arabic reader silently changes edition — Medium · Confirmed

See [BUG-10](03-bugs-and-issues.md#bug-10). Changing the edition without saying so is an integrity issue, not only a usability one.

<a id="int-06"></a>
### INT-06 · Doctrine coverage is narrow and phrased from one side each — Low · Preference

`doctrines.js` traces three doctrines: the primacy of Rome, the Eucharist and justification. Each is tested against **one tradition's** statement, for example "Sinners are justified … by faith alone". This is fair, because each statement is tested for and against. But a reader may infer that the app frames each question in one church's terms.

- **Fix:**
  - When adding doctrines, take the test statement from the tradition that holds it, and say so ("as the Augsburg Confession puts it").
  - Add doctrines where the East–West or Chalcedonian–non-Chalcedonian axis is primary: the Filioque, icons, the two natures (Chalcedon), purgatory and theosis, the Immaculate Conception.

<a id="int-07"></a>
### INT-07 · No visible editorial policy or corrections channel — Medium · Confirmed

The verification register shows *what* was checked. Nothing says *how* content is chosen, who reviews it, or how a reader reports an error. These are what institutions (parishes, schools) look for before recommending an app.

- **Fix:** publish the charter below, add a corrections form (a GitHub issue template plus an in-app "Report a problem with this text" link that pre-fills the reference) and keep a public change log of content corrections.

<a id="int-08"></a>
### INT-08 · Risk: generative features would undo the moat — High · Risk

There is no AI today. The [market](05-market-research.md) is moving to chatbots that misquote Scripture 15–60% of the time and lean towards one tradition. Adding a generative chat would make this app one more of them. See the [AI policy](#ai).

## 3. Editorial charter (draft for approval)

<a id="charter"></a>

> **What this app is.** A historical and ecumenical library of the Christian tradition. It describes what each church believes in that church's own documents and voices. It does not take a confessional side. Where Christians disagree, it shows the evidence each side cites and does not give a verdict.
>
> **Sources first.**
> - Every quotation names its author, work, edition and translation, and is checked against that source.
> - Every attribution carries its authenticity status (genuine, debated, disputed, spurious).
> - Every historical claim carries an evidence label (documented, probable, disputed, legendary).
>
> **Names.** Each church is called by the name it uses for itself. Historical labels used by opponents are explained and not used as the default.
>
> **Scripture.**
> - Bible texts are shown exactly as published by the named edition.
> - Missing books are never silently filled from another edition.
> - The canon of each tradition is respected and labelled.
>
> **Corrections.** Errors are corrected in public. Every correction is listed with its date, and the reporter is credited if they wish.
>
> **No generated theology.** The app never presents machine-generated text as teaching, interpretation or prayer. Automated tools may help find and check sources. They never speak for the Church or for the app.
>
> **Free and private.** The app has no ads, no tracking and no account requirement. Content will not be placed behind a paywall.

## 4. Editorial workflow (proposed)

1. **Sources:** only public-domain or openly licensed texts ([14](14-data-sources-and-licensing.md)). New sources are recorded in `ref-bib` with their licence.
2. **Ingest:** a tool in `tools/` turns each source into data. It runs the quotation check and the authenticity map.
3. **Review:** for new narrative content, one reviewer from a different tradition than the author reads it before merge. A `CONTENT_REVIEW.md` checklist covers: names, evidence labels, at least two traditions' views on contested points, and no loaded adjectives.
4. **Release:** CI gates are the quotation check, the link check, the authenticity labels present (new) and the edition-fallback check (new).
5. **Corrections:** an issue template labelled `content-correction`. Fix within 14 days or mark the passage "under review" in the app.

## 5. AI policy

<a id="ai"></a>

**Recommendation: no generative chat. Build retrieval-only "find the sources" search (P3).**

| Allowed | Not allowed |
|---|---|
| Semantic search over the app's own verified corpus, returning **only quotations with citations** | Free-text answers to theological questions |
| "Related passages" suggestions computed offline at build time | Generated summaries of what a church teaches |
| Machine help for *editors*: finding candidate quotations, flagging possible misattributions, OCR of public-domain books, always reviewed by a human before release | Generated prayers, homilies or devotions |
| Optional on-device models only. No reader text leaves the device. | Sending notes, highlights or queries to a third-party API by default |

**Why:**
1. It protects the moat ([01](01-executive-summary.md)): "verified, not generated".
2. It avoids the measured failure rates of Bible chatbots.
3. It keeps the privacy promise.
4. It can be built cheaply: embeddings computed at build time, a small index in a pack, and cosine search in the browser.

**Evaluation before any release:** a test set of 200 queries across the traditions, written by reviewers from at least three traditions. Pass criteria:
- 100% of results are real quotations with correct citations.
- No result is presented as the app's own claim.

## 6. Sensitive topics: handling guide

| Topic | Rule |
|---|---|
| Schisms (431, 451, 1054, 1517) | Present each side's account in its own words. Date the mutual excommunications and their lifting (1965) or the dialogues (e.g. the Christological agreements with the Oriental churches since the 1970s and 1990s). |
| Papacy and primacy | Use the existing Study model: evidence for and against, no verdict. |
| Persecutions *by* Christians (Crusades, Inquisition, wars of religion, colonial missions) | Do not omit or soften. Use documented, probable and disputed labels for numbers. |
| Living churches' self-understanding | Quote their own current documents, such as the Catechism of the Catholic Church by reference only (it is copyrighted; see [14](14-data-sources-and-licensing.md)), the Orthodox Longer Catechism, and the Westminster Confession. |
| Legends (e.g. Nicholas of Myra striking Arius at Nicaea, which `ref-myths` already rates "later legend") | Keep `ref-myths`. Mark these with the "legendary" label wherever they appear. |
