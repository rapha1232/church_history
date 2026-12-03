# Product audit: History of the Christian Church

An end-to-end review of this repository (December 2026, commit `03928d2`): the code, the running app, the content,
the market, and where the product could go. It was produced **before** any change to the app. Nothing in `src/`,
`site/`, `android/` or `tests/` was modified; the design prototypes are isolated in [`design-previews/`](design-previews/).

## How to read this

| If you want… | Read |
|---|---|
| The verdict in ten minutes | [01 · Executive summary](01-executive-summary.md) |
| What to fix first | [03 · Bugs and issues](03-bugs-and-issues.md) → [04 · Security and performance](04-security-and-performance.md) |
| To choose a design direction | [10 · Design directions](10-design-directions.md) and open [`design-previews/index.html`](design-previews/index.html) in a browser |
| The plan | [15 · Roadmap](15-development-roadmap.md) and [16 · Implementation tasks](16-implementation-tasks.md) |

## Contents

1. [Executive summary](01-executive-summary.md): what the app is, what is excellent, what is broken, what it could become, and the decisions I need from you.
2. [Codebase audit](02-codebase-audit.md): architecture, stack, data, build, tests, maintainability.
3. [Bugs and issues](03-bugs-and-issues.md): every confirmed defect with reproduction steps, severity and fix.
4. [Security and performance](04-security-and-performance.md): XSS, data integrity, offline caching, load time, storage.
5. [Market research](05-market-research.md): the categories, the business models, what users complain about.
6. [Competitor analysis](06-competitor-analysis.md): 25 products, one profile each.
7. [Competitive feature matrix](07-competitive-feature-matrix.md): this app against the field, feature by feature.
8. [Feature recommendations](08-feature-recommendations.md): what to build, for whom, and why.
9. [UI/UX audit](09-ui-ux-audit.md): screen by screen, with screenshots.
10. [Design directions](10-design-directions.md): four distinct redesigns plus a recommended hybrid, with interactive prototypes.
11. [Information architecture](11-information-architecture.md): navigation, modules, personas, progressive disclosure.
12. [Content and theological integrity](12-content-and-theological-integrity.md): safeguards for Scripture, quotations, traditions and AI.
13. [Technical architecture](13-technical-architecture.md): what to change in the stack, and what to leave alone.
14. [Data sources and licensing](14-data-sources-and-licensing.md): what can legally be added, from where.
15. [Development roadmap](15-development-roadmap.md): P0–P4 with effort, impact and acceptance criteria.
16. [Implementation tasks](16-implementation-tasks.md): a granular backlog another agent can pick up.
17. [Research sources](17-research-sources.md): every external source cited, with what it was used for.
18. [Decisions](18-decisions.md): the owner's answers, which override the plan where they differ.

Supporting material:

- [`screenshots/`](screenshots/): the current app, captured from the built `site/index.html` in Chromium (phone 390×844, desktop 1366×860).
- [`design-previews/`](design-previews/): self-contained HTML prototypes of each design direction. [`all-directions.html`](design-previews/all-directions.html) bundles all five in one file that opens anywhere. Open `index.html`
  directly from disk; no build, no server, no network needed (fonts fall back to system serif/sans offline).

## Method

- **Read** the whole repository: `README.md`, `DESIGN.md`, `src/` (47 scripts, 35 stylesheets, 18 data files, 191 pages),
  `scripts/`, `tools/`, `tests/`, `android/`, the CI workflows and the git history (89 commits).
- **Ran** everything that can run here: `tests/build_check.sh` (all pass), `tests/smoke.js` (all pass),
  `tests/lazy_pages.js` (pass), `tests/slop.js` (pass), `tests/a11y.js` (passes: no serious or critical problems on 24 pages × 3 themes × 2 sizes, but slow; see 04).
- **Crawled** all 191 pages at 375 px and 1280 px over HTTP, recording console errors, failed requests, overflow,
  broken images and literal HTML entities.
- **Probed** edge cases (invalid Bible references, malformed routes), import paths (study files, backups, transfer
  links) with hostile payloads, and performance under 4× CPU throttling.
- **Researched** the market with live web searches (app stores, vendor pages, help centres, forums, news),
  December 2026. Claims are marked **verified** (from the vendor or a primary page), **reported** (third parties,
  reviews), or **inferred** (my judgement). See [17](17-research-sources.md).

Labels used throughout: **Confirmed** (reproduced), **Risk** (plausible, not reproduced), **Preference** (subjective).
