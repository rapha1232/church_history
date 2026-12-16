# Mobile experience: what the best apps do, and where this app stands

December 2026. Research for the owner's goal of the best possible experience on phones. It covers both the web app
(the iPhone and iPad home-screen app, and the browser) and the native Android app. Decisions already recorded in
[18-decisions.md](product-audit/18-decisions.md) and the charter still hold: no streaks, no AI, nothing behind an account.

## What the best-regarded apps do

| App | What it does well | Source |
|---|---|---|
| Apple Books, Kindle | Chrome hides while reading; progress is labelled by scope ("page 6 of 128", time left in the chapter); the reader returns to the exact place; contents are kept apart from highlights and notes | [screensdesign: chapter navigation](https://screensdesign.com/articles/mobile-reader-chapter-navigation-ux/) |
| NeuBible | An interface that gets out of the way; gestures for chapters (swipe from the edge) and search; home-screen icon shortcuts (Search, Bookmark, Latest highlight); a dyslexia-friendly font; returns to the last position | [App Store listing](https://apps.apple.com/us/app/neubible/id961857426) |
| Hallow, Ascension | Prayer as a session: one large "pray now" card, then sideways shelves; calm motion | the owner's reference apps; applied in DESIGN.md §10–11 and the native Pray tab |
| Native-feeling web apps | `display: standalone`, safe areas, `theme-color` following light and dark, `user-select: none` on controls only, `overscroll-behavior` where gestures conflict, reduced motion respected, a title per route | [web.dev: PWA app design](https://web.dev/learn/pwa/app-design) |

## Already in the app

Much of this is done: tabs that keep their place, view transitions, pull-down sheets, bars that hide while reading on
phones, swipe between Bible chapters, long-press on a verse, pinch to change the text size, "continue where you left off"
with the minutes left, safe areas, reduced motion, haptics in the Android app, and a native Android app with predictive back.

## Done in this change (web app)

`src/js/native-feel.js`, `src/css/native-feel.css`, checked by the `native-feel` smoke test.

1. **Swipe back from the edge in the iPhone home-screen app.** iOS gives a home-screen web app no back gesture, so a
   page below a tab could only be left with the back arrow. Now a swipe from the left edge (the right edge in Arabic)
   pulls the page with the finger and, past a third of the screen or with a quick flick, goes back as the arrow does.
   Only in the home-screen app: in Safari the browser's own gesture already does this.
2. **The screen stays on** while Listen reads a chapter aloud (in a browser, speech stops when the phone locks), at
   the prayer beads and in the Daily Office. It is let go as soon as the reader leaves those pages, and only where the
   browser supports screen wake lock.
3. **The browser's bar takes the colour of the page** in every theme and look, instead of one fixed dark colour.
4. **A long press on a button, chip or the tab bar no longer selects its label** or opens the system's link menu. Text
   that is read stays selectable.

## Next, in order of value

Web app:

1. **Progress while reading an episode**: time left, shown quietly where the bars are, as Kindle shows time left in
   a chapter. "Continue where you left off" already computes it.
2. **Tap the middle of the text to bring the bars back** once they have hidden (Apple Books, Kindle), besides scrolling up.
3. **Home-screen shortcuts in the web app's manifest** (Today, Bible, Pray, Search) for Android browsers that install it.
4. **iPhone status bar in Light and Sepia**: the home-screen app uses `black-translucent`, so the clock is drawn in white
   over light paper. Needs checking on an iPhone before changing.

Native Android app (left to the work on that app; not touched here to avoid clashing with it):

1. Keep the screen on in prayer sessions (beads, Daily Office) and during read-aloud with the screen on.
2. App shortcuts on the launcher icon: Continue reading, Today's readings, Search (as NeuBible does).
3. Time left in an episode or chapter, labelled by its scope.
4. Tap the middle of the text to show or hide the bars.
