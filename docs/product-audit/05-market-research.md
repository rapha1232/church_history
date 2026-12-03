# 05 · Market research

[← 04 Security and performance](04-security-and-performance.md) · [Contents](README.md) · Next: [06 Competitor analysis →](06-competitor-analysis.md)

Research done December 2026 with live web searches. Evidence labels: **[V]** verified on the vendor's own page or store listing,
**[R]** reported by third parties, reviews or press, **[I]** my inference. Full source list in [17](17-research-sources.md).

## 1. The market is six markets

| Segment | Typical products | Business model | Who they serve | What wins |
|---|---|---|---|---|
| **Mass Bible reading** | YouVersion, Bible Gateway, Bible.is | Free (donor-funded) or ads + "Plus" | Everyone, mostly Protestant | Translation breadth, plans, social, habit loops |
| **Deep study** | Logos, Verbum, Olive Tree, Accordance; free: STEP, Blue Letter Bible, Bible Hub, AndBible | Licences ($50–$2,150 for Verbum) or subscriptions; free tools ad-funded or ministry-funded | Pastors, seminarians, serious lay readers | Original languages, commentaries, search power |
| **Prayer and meditation** | Hallow, Pray.com, Abide, Glorify, Amen, Dwell | Subscription ($35–$70/yr), freemium | Practising Christians wanting a routine | Audio, celebrity voices, sleep content, streaks |
| **Liturgical/traditional** | Universalis, iBreviary, Laudate, Divine Office; Orthodox: Synaxis, Orthos, Orthodox Way; Coptic Reader | One-time purchase, free, or diocesan | Catholics, Orthodox, Oriental Orthodox | Correct calendar, official texts, offline |
| **Catechesis and education** | Ascension, BibleProject, Bible Loop (teens), parish platforms | Freemium, donor-funded | Learners, families, youth | Video, structured courses, personalities |
| **Reference libraries** | New Advent, CCEL, Catena, Early Christian Writings | Free, donations | Students, apologists | Completeness, citability |

This app spans the last four and touches the first two. **No single competitor spans more than two** [I, from the profiles in 06].

## 2. Size and momentum signals

- YouVersion reports Scripture in **3,800 versions in 2,400 languages** and its app family adding **160 million installs in 2026** [R, press coverage].
  It launched **Bible Loop** for teens with OneHope in November 2026 (verse memory game, daily prayers) [R, PR Newswire via Webull].
- Ascension's app reached **#1 Bible app in the US App Store** at launch (2023) on the strength of *Bible in a Year* [V, Ascension press release].
- Hallow is the reference subscription product: **$69.99/year** in the US App Store, free tier with daily prayers and the Rosary [V, App Store; Hallow help centre].
- Logos moved to subscriptions; Logos states it had about **10,000 subscribers** on various plans and the change produced sustained complaints from long-time owners [R, Logos community forum].
- Generative AI is the new front: Bible chat apps claim tens of millions of downloads [R, unverified], while YouVersion's CEO says the best models **misquote Scripture 15–60% of the time** and YouVersion has **avoided a public theological chatbot** [R, Christian Post, Christian Daily, 2026]. A Bible Society study found five Bible chatbots leaned toward US evangelical positions [R, Christian Today, Church Times, January 2026].

## 3. What users complain about (recurring, across products)

| Complaint | Evidence | Opportunity for this app |
|---|---|---|
| **Ads in sacred reading**, full-screen ads when opening a passage | Bible Gateway App Store reviews [R]; aggregator summaries [R] | Already ad-free. Say so on the store page. |
| **Subscriptions** for features that used to be owned; billing and refund disputes | Logos forum and Trustpilot [R]; Dwell lifetime-price complaints [R] | Stay free; donations only. |
| **Paywalled translations and content** | Aggregator churn analyses [R, weak]; Coptic Reader reviews about liturgy moved behind purchase [R] | Use public-domain and CC content; say what is free forever. |
| **Offline that doesn't work** | Bible Gateway reviews [R]; BibleProject users asking for offline classes [R]; Blue Letter Bible's Android interlinear is online-only [V, BLB help] | Offline is a core strength. |
| **Sync is unreliable** | Bible Gateway web/app sync [R] | File sync is reliable but manual on iOS; see [08](08-feature-recommendations.md). |
| **Unclear sources and editions** | Catena reviewer: the app "never names the edition it is quoting from", so it is unusable for citations [R, Learn of Christ review] | Every text in this app names its edition and licence. |
| **Tradition blindness** (Protestant canon only, no Eastern fathers, no Orthodox filter) | Catena review: no way to filter to Orthodox fathers [R]; Protestant apps omitting the deuterocanon [R] | Seven traditions, Oriental churches included. |
| **Hidden errors in content** | Laudate reviewers on errors and a disputed commentary source [R] | Build-time verification, public register. |
| **Dated, cluttered interfaces** | Laudate's "tile grid of icons, a lot of small text" [R]; Orthodox apps "slow and clunky" [R] | Design quality is a differentiator. |
| **Privacy** | Mozilla *Privacy Not Included* on a KJV app [V] | No data collected. |

## 4. What users ask for (and rarely get)

From review replies, forums and feature-request threads [R]:

1. **Offline everything**, including video/audio courses.
2. **Audio** with choice of voice, speed and read-along highlighting (Dwell's most praised feature).
3. **Patristic commentary that is citable**: edition, translator, date, authenticity.
4. **Tradition filters**: "show me only Orthodox fathers", "use the Catholic canon", "my church's calendar".
5. **Lifetime or one-time purchase** instead of subscriptions.
6. **Memorisation** tools that actually test recall.
7. **Better notes**: tags, search, export, linking to other notes.
8. **Old Calendar / New Calendar** and fasting rules for Orthodox users (Synaxis, Orthos lead here).

## 5. Gaps nobody fills well [I]

| Gap | Why it is open | Fit for this app |
|---|---|---|
| **Ecumenical, source-first comparison** of what each church teaches, in its own documents | Confessional publishers have no incentive; academic tools have no consumer UX | Already built (`ref-traditions`, `ref-compare`, doctrine timeline). Make it central. |
| **Church history as a reading experience** connected to Scripture and prayer | History apps are rare; YouVersion/Hallow avoid contested history | The app's origin. |
| **Verified patristics** with authenticity labels | Catena has volume, not apparatus; New Advent has texts, not UX | Partly built; finish BUG-05. |
| **Eastern and Oriental Christianity as first-class** (Syriac, Coptic, Armenian, Ethiopian, Maronite) in English and Arabic | Market is Western-first | Built (calendars, Ephrem, Aphrahat, Maronite readings, Arabic Bible). |
| **Trustworthy AI-era research**: answers that are only citations | Chatbots hallucinate; serious tools are expensive | Retrieval over a verified corpus (P3). |
| **Learning that sticks** for history and doctrine | Bible memory apps ignore history; history has no Duolingo | Retrieval practice on existing content (P2). |

## 6. Business-model options

| Model | Fit | Notes |
|---|---|---|
| Free + donations (current, implicit) | **Best** | Hosting cost ≈ $0 on GitHub Pages; avoids every top complaint. Add a "Support this work" page (GitHub Sponsors, Liberapay). |
| One-time "supporter" purchase on Play/App Store | Good | No features locked; a thank-you. Store fees 15%. |
| Subscription | Poor | Conflicts with positioning; triggers the most common complaints. |
| Licensed modern translations (NIV, ESV, NABRE) | Costly | Licences require fees and terms incompatible with a public-domain, offline-first, open repo. See [14](14-data-sources-and-licensing.md). |
| Institutional (parishes, schools) | Later | A free "class mode" with shared study files could attract catechists and teachers (P3). |

## 7. Positioning statement (proposed)

> **The whole Christian tradition, verified.** Scripture, the Fathers, the councils, the prayers and the history of every church,
> connected and cited, free, private and offline.

Compared with: YouVersion (breadth of Scripture, social habit), Hallow (guided prayer audio), Logos (professional research),
Catena (patristic commentary), New Advent (texts). This app should not try to beat YouVersion on translations or Hallow on audio production.
It should be the place people go when they want to **know**, and stay because the knowledge leads into **prayer**.
