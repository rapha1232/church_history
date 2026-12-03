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
| New tabs: Today · Bible · Pray · Library · You | Next | |
| P1, then P2–P4 (without sync and AI) | Planned | |
