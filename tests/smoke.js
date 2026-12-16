// Smoke test: opens the built app (site/index.html) in Chromium and fails on any JavaScript error,
// page wider than a phone screen, or a broken core feature. Run from the repository root:
//   python3 scripts/build_site.py && node tests/smoke.js
// Needs Playwright (npm install playwright, then npx playwright install chromium).
const path = require('path');
const { chromium } = require('playwright');

const ROOT = path.resolve(__dirname, '..');
const URL = 'file://' + path.join(ROOT, 'site', 'index.html');
const PHONE = { width: 390, height: 844 }, DESK = { width: 1366, height: 900 };

// [name, viewport, hash]
const ROUTES = [
  ['home', PHONE, '#home'], ['season', PHONE, '#vol-iv'], ['episode', PHONE, '#iv-6'],
  ['bible-kjv', PHONE, '#bible~kjv~JOH~1~1'], ['bible-dra-tobit', PHONE, '#bible~dra~TOB~1~1'],
  ['bible-greek', PHONE, '#bible~lxxg~GEN~1~1'],
  ['series', PHONE, '#series'], ['library', PHONE, '#library'], ['studies', PHONE, '#studies'],
  ['people', PHONE, '#ref-people'], ['glossary', PHONE, '#ref-glossary'], ['texts', PHONE, '#ref-texts'],
  ['settings', PHONE, '#ref-settings'], ['timeline', PHONE, '#ref-zoom'], ['prayers', PHONE, '#prayers'],
  ['home-desktop', DESK, '#home'], ['episode-desktop', DESK, '#iv-6'], ['bible-desktop', DESK, '#bible~web~ROM~8~28'],
  ['bible-arabic', PHONE, '#bible~arb~JOH~3~16'], ['calendar', PHONE, '#ref-calendar'], ['succession', PHONE, '#ref-succession'],
  ['heresies', PHONE, '#ref-heresies'], ['buildings', PHONE, '#ref-buildings'], ['icons', PHONE, '#ref-icons'], ['spread', PHONE, '#ref-spread'],
  ['tools', PHONE, '#ref-tools'], ['traditions', PHONE, '#ref-traditions'], ['rites', PHONE, '#ref-rites'], ['rites-desktop', DESK, '#ref-rites'],
  ['maronite', PHONE, '#ref-maronite'], ['calendar-maronite', PHONE, '#ref-calendar~maronite'],
  ['fathers-syriac', PHONE, '#ref-fathers~aphrahat~1'], ['spread-year', PHONE, '#ref-spread~451'], ['charter', PHONE, '#ref-charter'],
];

const failures = [];
const fail = (name, msg) => { failures.push(name + ': ' + msg); console.log('  FAIL ' + name + ': ' + msg); };

async function page(browser, name, vp) {
  const p = await browser.newPage({ viewport: vp, hasTouch: vp.width < 500, isMobile: vp.width < 500 });
  await p.addInitScript(() => { try { localStorage.setItem('hcc.onb', '1'); localStorage.setItem('hcc.ia2', 'true'); } catch (e) {} });
  p.on('pageerror', e => fail(name, 'page error: ' + e.message.split('\n')[0]));
  p.on('console', m => {
    if (m.type() !== 'error') return;
    const t = m.text();
    if (/net::ERR_|Failed to load resource/.test(t)) return; // missing optional files on file://, reported below if they matter
    fail(name, 'console error: ' + t.split('\n')[0]);
  });
  return p;
}

async function finish(browser) {
  await browser.close();
  if (failures.length) { console.log('\n' + failures.length + ' failure(s)'); process.exit(1); }
  console.log('\nAll smoke tests passed');
  process.exit(0);
}

(async () => {
  const browser = await chromium.launch();

  for (const [name, vp, hash] of ROUTES) {
    const p = await page(browser, name, vp);
    await p.goto(URL + hash);
    await p.waitForTimeout(1500);
    const over = await p.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);
    if (over > 1) fail(name, 'page is ' + over + 'px wider than the screen');
    const shown = await p.evaluate(() => { const a = document.querySelector('main > article.active'); return a ? a.id : ''; });
    if (!shown) fail(name, 'no page is shown');
    console.log('  ok   ' + name + (shown ? ' (' + shown + ')' : ''));
    await p.close();
  }

  // Bible: verse text loads
  {
    const p = await page(browser, 'bible-text', PHONE);
    await p.goto(URL + '#bible~web~JOH~3~16');
    await p.waitForTimeout(2000);
    const txt = await p.evaluate(() => document.querySelector('#bible').innerText);
    if (!/God so loved the world/.test(txt)) fail('bible-text', 'John 3:16 (WEB) did not render');
    else console.log('  ok   bible-text');
    await p.close();
  }

  // Bible links: chapter clamped in the bar, the address carries the passage, bad books and missing books are announced
  {
    const p = await page(browser, 'bible-links', PHONE);
    const toast = () => p.evaluate(() => { const t = document.querySelector('.hcc-toast.on'); return t ? t.textContent : ''; });
    await p.goto(URL + '#series');
    await p.waitForTimeout(800);
    await p.evaluate(() => { location.hash = 'bible~kjv~JOH~99~1'; });
    await p.waitForTimeout(1500);
    const bar = await p.$eval('#bible .bib-chip.bk', b => b.textContent.trim());
    if (!/^John 21\b/.test(bar)) fail('bible-links', 'bar shows "' + bar + '" for John 99 (expected John 21)');
    if (!/21 chapters/.test(await toast())) fail('bible-links', 'no notice that John has 21 chapters');
    const h = await p.evaluate(() => location.hash);
    if (h !== '#bible~kjv~JOH~21') fail('bible-links', 'address is ' + h + ' (expected #bible~kjv~JOH~21)');
    await p.goBack(); await p.waitForTimeout(800);
    const back = await p.evaluate(() => document.querySelector('main > article.active').id);
    if (back !== 'series') fail('bible-links', 'Back went to ' + back + ' (expected the page before)');
    await p.evaluate(() => { location.hash = 'bible~kjv~XYZ~1'; });
    await p.waitForTimeout(1200);
    const on = await p.evaluate(() => document.querySelector('main > article.active').id);
    if (on !== 'bible') fail('bible-links', 'an unknown book left the Bible for ' + on);
    if (!/No book called/.test(await toast())) fail('bible-links', 'no message for an unknown book');
    await p.evaluate(() => { location.hash = 'bible~arb~TOB~1~1'; });
    await p.waitForTimeout(1500);
    if (!/does not include Tobit/.test(await toast())) fail('bible-links', 'Arabic → Tobit changed edition without saying so');
    if (!failures.some(f => f.startsWith('bible-links'))) console.log('  ok   bible-links');
    await p.close();
  }

  // Settings → Your tradition: can be changed after onboarding, includes the Oriental churches, and the calendar follows
  {
    const p = await page(browser, 'tradition', PHONE);
    await p.goto(URL + '#ref-settings');
    await p.waitForTimeout(1500);
    const opts = await p.$$eval('#setTrad option', x => x.map(o => o.value));
    if (!['coptic', 'ethiopian', 'armenian', 'syriac', 'catholic', 'orthodox'].every(v => opts.includes(v))) fail('tradition', 'Settings lacks traditions: ' + opts.join(','));
    await p.selectOption('#setTrad', 'coptic');
    await p.waitForTimeout(500);
    await p.evaluate(() => { location.hash = 'ref-calendar'; });
    await p.waitForTimeout(1200);
    const r = await p.evaluate(() => [JSON.parse(localStorage.getItem('hcc.cal') || '{}').t, JSON.parse(localStorage.getItem('hcc.bible') || '{}').ed]);
    if (r[0] !== 'C' || r[1] !== 'webo') fail('tradition', 'after choosing Coptic: calendar ' + r[0] + ', Bible ' + r[1]);
    if (!failures.some(f => f.startsWith('tradition'))) console.log('  ok   tradition');
    await p.close();
  }

  // Tabs: Today · Bible · Pray · Library · You; every old route still resolves and lights the right tab (P1-08)
  {
    const p = await page(browser, 'tabs', PHONE);
    await p.goto(URL + '#home');
    await p.waitForTimeout(1500);
    const labels = await p.$$eval('.tabbar.ed21-tabs [data-sec] span', x => x.map(s => s.textContent));
    if (labels.join() !== 'Today,Bible,Pray,Library,You') fail('tabs', 'tab bar reads ' + labels.join());
    const cases = [['today', 'home', 'home'], ['home', 'home', 'home'], ['series', 'series', 'library'], ['i-1', 'i-1', 'library'], ['studies', 'studies', 'you'],
      ['prayers', 'prayers', 'pray'], ['ref-calendar', 'ref-calendar', 'pray'], ['ref-settings', 'ref-settings', 'you'], ['ref-notebook', 'ref-notebook', 'you'],
      ['you', 'you', 'you'], ['library', 'library', 'library'], ['ref-people', 'ref-people', 'library'], ['bible', 'bible', 'bible']];
    for (const [h, id, tab] of cases) {
      await p.evaluate(h => { location.hash = h; }, h);
      await p.waitForTimeout(350);
      const r = await p.evaluate(() => [document.querySelector('main > article.active').id, (document.querySelector('.tabbar.ed21-tabs [aria-current="true"]') || {dataset: {}}).dataset.sec]);
      if (r[0] !== id || r[1] !== tab) fail('tabs', '#' + h + ' shows ' + r[0] + ' with tab ' + r[1] + ' (want ' + id + ', ' + tab + ')');
    }
    // each tab keeps its place (js/flow.js): Pray goes back to the last Pray page (the calendar), a second tap to its first page
    await p.click('.tabbar.ed21-tabs [data-sec="pray"]'); await p.waitForTimeout(600);
    if (await p.evaluate(() => location.hash) !== '#ref-calendar') fail('tabs', 'Pray tab does not return to #ref-calendar');
    await p.click('.tabbar.ed21-tabs [data-sec="pray"]'); await p.waitForTimeout(600);
    if (await p.evaluate(() => location.hash) !== '#prayers') fail('tabs', 'a second tap on Pray does not open #prayers');
    await p.click('.tabbar.ed21-tabs [data-sec="you"]'); await p.waitForTimeout(300);
    const you = await p.$$eval('#you a[href]', x => x.map(a => a.getAttribute('href')));
    if (!['#ref-notebook', '#studies', '#ref-settings'].every(h => you.includes(h))) fail('tabs', 'You lacks ' + you.join(' '));
    const lib = await p.evaluate(() => { location.hash = 'library'; return new Promise(r => setTimeout(() => r([...document.querySelectorAll('#library h3')].map(h => h.textContent)), 400)); });
    if (!lib.includes('The Series') || !lib.includes('Who?') || lib.includes('Yours')) fail('tabs', 'Library groups: ' + lib.join(' | '));
    if (!failures.some(f => f.startsWith('tabs'))) console.log('  ok   tabs');
    await p.close();
  }

  // What moved: shown once to a reader who knew the old tabs (then remembered), never to a new reader
  for (const returning of [true, false]) {
    const p = await browser.newPage({ viewport: PHONE });
    await p.addInitScript(r => { try { localStorage.clear(); if (r) localStorage.setItem('hcc.onb', '1'); } catch (e) {} }, returning);
    await p.goto(URL + '#home');
    await p.waitForTimeout(2200);
    const r = await p.evaluate(() => [(document.querySelector('.hcc-toast.on') || {}).textContent || '', localStorage.getItem('hcc.ia2')]);
    if (returning && (!/tabs have changed/i.test(r[0]) || r[1] !== 'true')) fail('what-moved', 'returning reader: note "' + r[0] + '", remembered ' + r[1]);
    if (!returning && (/tabs have changed/i.test(r[0]) || r[1] !== 'true')) fail('what-moved', 'new reader: note "' + r[0] + '", remembered ' + r[1]);
    await p.close();
  }
  if (!failures.some(f => f.startsWith('what-moved'))) console.log('  ok   what-moved');

  // Search results page: shareable address, counts that match the results, one group at a time (P1-09)
  {
    const p = await page(browser, 'search-page', PHONE);
    await p.goto(URL + '#search~nicaea');
    await p.waitForTimeout(2500);
    const r = await p.evaluate(() => {
      const groups = [...document.querySelectorAll('#sxpRes .sx-g[data-sxg]')].map(g => [g.dataset.sxg, +((g.querySelector('.sx-h span') || {}).textContent || 0), g.querySelectorAll(':scope > a').length]);
      return { sum: document.querySelector('#sxpSum').textContent, groups };
    });
    const ep = r.groups.find(g => g[0] === 'ep');
    if (!ep || ep[1] < 5) fail('search-page', 'no episode results for Nicaea: ' + JSON.stringify(r));
    const total = r.groups.reduce((a, g) => a + g[1], 0);
    if (!r.sum.startsWith(total + ' pages')) fail('search-page', 'summary "' + r.sum + '" but groups add up to ' + total);
    await p.click('#sxpRes [data-sxf="ep"]'); await p.waitForTimeout(800);
    const f = await p.evaluate(() => [location.hash, [...document.querySelectorAll('#sxpRes .sx-g[data-sxg]:not([hidden])')].map(g => g.dataset.sxg), document.querySelectorAll('#sxpRes .sx-g:not([hidden]) > a').length,
      new Set([...document.querySelectorAll('#sxpRes .sx-g:not([hidden]) > a')].map(a => a.getAttribute('href'))).size]);
    if (f[0] !== '#search~nicaea~ep' || f[1].join() !== 'ep' || f[2] !== ep[1] || f[3] !== ep[1]) fail('search-page', 'episode filter: ' + JSON.stringify(f) + ', expected ' + ep[1] + ' distinct pages');
    await p.fill('#sxpQ', 'Chalcedon'); await p.press('#sxpQ', 'Enter'); await p.waitForTimeout(1500);
    if (!/^#search~Chalcedon$/.test(await p.evaluate(() => location.hash))) fail('search-page', 'the form does not update the address');
    if (!failures.some(f => f.startsWith('search-page'))) console.log('  ok   search-page');
    await p.close();
  }

  // The Church in a Year: 365 days, every chapter once, on Today and Reading plans, no streak (P1-04)
  {
    const p = await page(browser, 'year', PHONE);
    await p.goto(URL + '#home');
    await p.waitForTimeout(1800);
    const r = await p.evaluate(() => {
      const Y = window.HCCYear, ch = Y.chapters.map(c => c[0] + c[2]);
      const eps = new Set(); for (let d = 1; d <= Y.days; d++) eps.add(Y.day(d).ep);
      return { days: Y.days, chapters: ch.length, unique: new Set(ch).size, eps: eps.size, card: !!document.querySelector('#home .yr-card [data-yrdone="1"]') };
    });
    if (r.days !== 365 || r.chapters !== 365 || r.unique !== 365) fail('year', 'chapters: ' + JSON.stringify(r));
    if (r.eps < 120) fail('year', 'only ' + r.eps + ' episodes in the year');
    if (!r.card) fail('year', 'no card on Today');
    await p.click('#home .yr-card [data-yrdone="1"]'); await p.waitForTimeout(300);
    await p.click('#home .yr-card [data-yrgo="1"]'); await p.click('#home .yr-card [data-yrgo="1"]'); await p.waitForTimeout(200);
    await p.click('#home .yr-card [data-yrdone="4"]'); await p.waitForTimeout(300);   // skip days 2 and 3
    const s = await p.evaluate(() => [JSON.parse(localStorage.getItem('hcc.year')).done.join(), HCCYear.current(), document.querySelector('#home .yr-card .shelf-h').textContent]);
    if (s[0] !== '1,4' || s[1] !== 2 || !/Day 2 of 365/.test(s[2])) fail('year', 'after reading days 1 and 4: ' + s.join(' | '));
    await p.evaluate(() => { location.hash = 'ref-plans'; }); await p.waitForTimeout(1200);
    if (!(await p.$('#ref-plans .yr-card'))) fail('year', 'not on Reading plans');
    if (!failures.some(f => f.startsWith('year'))) console.log('  ok   year');
    await p.close();
  }

  { // study paths: five paths, answers revealed, "Session done" kept in hcc.paths
    const p = await page(browser, 'paths', PHONE);
    await p.goto(URL + '#ref-paths'); await p.waitForTimeout(1800);
    const n = await p.evaluate(() => [document.querySelectorAll('#ref-paths .pth').length, document.querySelectorAll('#ref-paths .pth-q > li').length]);
    if (n[0] !== 5 || n[1] < 90) fail('paths', 'paths and questions: ' + n.join(' '));
    await p.click('#pth-fathers .pth-d summary'); await p.click('#pth-fathers .pth-q summary');
    if (!(await p.isVisible('#pth-fathers .pth-q p'))) fail('paths', 'answer not shown');
    await p.check('#pth-fathers input[data-pth]'); await p.waitForTimeout(200);
    const s = await p.evaluate(() => [localStorage.getItem('hcc.paths'), document.querySelector('#pth-fathers .pth-prog').textContent]);
    if (!/fathers~iii-1/.test(s[0]) || !/1 of 8 sessions done/.test(s[1])) fail('paths', 'progress: ' + s.join(' | '));
    if (!failures.some(f => f.startsWith('paths'))) console.log('  ok   paths');
    await p.close();
  }

  // Unified notebook: an episode note and a Bible note in one list, filtered by tag, exported together (P1-11)
  {
    const p = await page(browser, 'notebook', PHONE);
    await p.addInitScript(() => { try {
      localStorage.setItem('hcc.notes', JSON.stringify([{ id: 'n1', art: 'iv-5', text: 'Arius taught that the Son had a beginning', at: 0, c: 'y', note: 'Compare with #trinity in John', t: 1 }]));
      localStorage.setItem('hcc.bnotes', JSON.stringify({ 'JOH.1.1': { h: 'y', n: 'The Word was God', g: ['trinity'] }, 'PSA.23.1': { h: 'g' } }));
    } catch (e) {} });
    await p.goto(URL + '#ref-notebook');
    await p.waitForTimeout(1800);
    const all = await p.$$eval('#nbList .nb-item', x => x.length);
    if (all !== 3) fail('notebook', all + ' items, want 3 (one episode note, two Bible entries)');
    await p.click('#nbList [data-nbt="trinity"]'); await p.waitForTimeout(200);
    const f = await p.$$eval('#nbList .nb-item', x => x.map(i => i.textContent));
    if (f.length !== 2 || !f.some(t => /Arius/.test(t)) || !f.some(t => /John 1:1/.test(t))) fail('notebook', 'tag #trinity shows: ' + f.join(' | '));
    const md = await p.evaluate(() => HCCNotebook.md());
    if (!/Arius taught/.test(md) || !/\*\*John 1:1\*\*/.test(md) || /Psalm/.test(md)) fail('notebook', 'Markdown export: ' + md.slice(0, 300));
    if (!failures.some(f => f.startsWith('notebook'))) console.log('  ok   notebook');
    await p.close();
  }

  // Listen: reads verse by verse with the highlight following, then goes on to the next chapter (P1-02).
  // Speech is faked here (a headless browser has no voices): each verse "ends" after 30 ms.
  {
    const p = await page(browser, 'listen', PHONE);
    await p.addInitScript(() => {
      const said = window.__said = [];
      const fake = { speaking: false, getVoices: () => [], cancel() { clearTimeout(this.t); }, addEventListener() {},
        speak(u) { said.push(u.text); this.t = setTimeout(() => u.onend && u.onend(), 30); } };
      Object.defineProperty(window, 'speechSynthesis', { value: fake, configurable: true });
    });
    await p.goto(URL + '#bible~kjv~3JO~1');
    await p.waitForTimeout(1800);
    await p.click('#bibBar [data-listen]');
    await p.waitForTimeout(120);
    const mid = await p.evaluate(() => [document.querySelectorAll('#bibView .bv.tts-on').length, window.__said[0] || '']);
    if (mid[0] !== 1 || !/^The elder unto/.test(mid[1])) fail('listen', 'first verse: highlighted ' + mid[0] + ', said "' + mid[1].slice(0, 40) + '"');
    await p.waitForTimeout(2500);
    const end = await p.evaluate(() => [location.hash, window.__said.length, HCCListen.on]);
    if (/3JO/.test(end[0]) || !/#bible~kjv~(JUD|REV)/.test(end[0]) || end[1] < 16 || !end[2]) fail('listen', 'did not go on from 3 John to the next chapter: ' + JSON.stringify(end));
    await p.click('.tts-bar [data-tts="stop"]');
    if (await p.evaluate(() => HCCListen.on || !document.querySelector('.tts-bar').hidden)) fail('listen', 'stop did not stop');
    if (!failures.some(f => f.startsWith('listen'))) console.log('  ok   listen');
    await p.close();
  }

  // Listen in the Android app (P1-02): the page hands the chapter and the rest of the book to the app's reading
  // service and follows what it reports. The app's bridge is faked here, recording what the page asks of it.
  {
    const p = await page(browser, 'listen-app', PHONE);
    await p.addInitScript(() => {
      const log = window.__app = [];
      window.HCCApp = { isApp: () => false, ttsStart: j => log.push(['start', JSON.parse(j)]), ttsSeek: i => log.push(['seek', i]), ttsPause: () => log.push(['pause']),
        ttsResume: () => log.push(['resume']), ttsStop: () => log.push(['stop']), ttsRate: r => log.push(['rate', r]), ttsVoice: v => log.push(['voice', v]),
        ttsVoices: () => '[["en-us-x-sfg-local","en-US"]]', ttsState: () => '{"on":false}' };
    });
    await p.goto(URL + '#bible~kjv~1JO~4');
    await p.waitForTimeout(1800);
    await p.click('#bibBar [data-listen]');
    await p.waitForTimeout(600);
    const s = await p.evaluate(() => { const x = (window.__app.find(e => e[0] === 'start') || [])[1] || {}; return [(x.items || []).length, x.from, (x.items || [[]])[0][0], ((x.items || [])[21] || [])[0], ((x.items || [[]])[0][1] || '').slice(0, 20), document.querySelectorAll('#bibView .bv.tts-on').length]; });
    if (s[0] !== 42 || s[1] !== 0 || s[2] !== '1 John 4:1' || s[3] !== '1 John 5:1' || !/^Beloved, believe not/.test(s[4]) || s[5] !== 1) fail('listen-app', 'queue handed to the app: ' + JSON.stringify(s));
    await p.evaluate(() => HCCListen._nat({ev: 'at', i: 22}));
    await p.waitForTimeout(1500);
    const a = await p.evaluate(() => [location.hash, (document.querySelector('#bibView .bv.tts-on') || {dataset: {}}).dataset.v, HCCListen.on, document.querySelectorAll('#ttsVoice option').length]);
    if (a[0] !== '#bible~kjv~1JO~5' || a[1] !== '2' || !a[2] || a[3] !== 2) fail('listen-app', 'following the app into chapter 5: ' + JSON.stringify(a));
    if (await p.evaluate(() => window.__app.filter(e => e[0] === 'start').length) !== 1) fail('listen-app', 'turning the page restarted the reading');
    await p.click('.tts-bar [data-tts="play"]');
    await p.evaluate(() => HCCListen._nat({ev: 'stop', i: 22}));
    const z = await p.evaluate(() => [window.__app.map(e => e[0]).join(), HCCListen.on, document.querySelector('.tts-bar').hidden]);
    if (!/pause/.test(z[0]) || z[1] || !z[2]) fail('listen-app', 'pause and stop: ' + JSON.stringify(z));
    if (!failures.some(f => f.startsWith('listen-app'))) console.log('  ok   listen-app');
    await p.close();
  }

  // The church year on Today follows the reader's tradition (P1-06)
  {
    const p = await page(browser, 'church-year', PHONE);
    await p.goto(URL + '#home');
    await p.waitForTimeout(1600);
    const a = await p.evaluate(() => { const c = document.querySelector('#home .cy-card'); return c ? [c.querySelector('h3').textContent, HCCChurchYear.on(new Date(), '').season] : null; });
    if (!a || a[0] !== a[1]) fail('church-year', 'card ' + JSON.stringify(a));
    await p.evaluate(() => { HCCTradition.set('coptic'); });
    await p.waitForTimeout(300);
    const b = await p.evaluate(() => [document.querySelector('#home .cy-card .shelf-h').textContent, document.querySelector('#home .cy-card h3').textContent, HCCChurchYear.on(new Date(), 'coptic').season]);
    if (!/Coptic/.test(b[0]) || b[1] !== b[2]) fail('church-year', 'after choosing Coptic: ' + b.join(' | '));
    if (!failures.some(f => f.startsWith('church-year'))) console.log('  ok   church-year');
    await p.close();
  }

  // Evening Prayer: the office for a set date, with the day's collect, its psalms and readings in the reader's Bible,
  // and the date controls moving to the next day
  {
    const p = await page(browser, 'office', PHONE);
    await p.goto(URL + '#ref-office~ep~2027-03-25');
    await p.waitForTimeout(3000);
    const a = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { parts: m.querySelectorAll('.of-part').length, day: (m.querySelector('.of-day') || {}).textContent, collect: [...m.querySelectorAll('.of-part h4')].map(h => h.textContent).find(t => /Collect of the Day/.test(t)), texts: [...m.querySelectorAll('.of-text')].map(x => x.textContent.trim().length), moved: (m.querySelector('.of-note') || {}).textContent }; });
    if (a.parts < 8 || a.day !== 'Maundy Thursday' || !/Maundy Thursday/.test(a.collect || '')) fail('office', 'office for 25 March 2027: ' + JSON.stringify(a));
    if (!a.texts.length || a.texts.some(n => n < 60)) fail('office', 'psalms and readings not all shown: ' + a.texts.join(','));
    if (!/Annunciation/.test(a.moved || '')) fail('office', 'the Annunciation is not noted as moved');
    await p.click('#offMount [data-ofd="1"]');
    await p.waitForTimeout(800);
    const b = await p.evaluate(() => [document.querySelector('#ofDate').value, (document.querySelector('#offMount .of-day') || {}).textContent]);
    if (b[0] !== '2027-03-26' || b[1] !== 'Good Friday') fail('office', 'next day: ' + b.join(' | '));
    const link = await p.evaluate(() => !!document.querySelector('#prayers a[href="#ref-office"]'));
    if (!link) fail('office', 'no link from the Pray tab');
    // Morning Prayer (P1-05): Sunday 1 December 2024, the First Sunday of Advent: the Advent sentences and antiphon, and
    // the canticles the Prayer Book suggests for a Sunday in Advent (11 and 16)
    await p.click('#offMount [data-ofk="mp"]'); await p.fill('#ofDate', '2024-12-01'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(1500);
    const mp = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { hash: location.hash, on: (m.querySelector('[data-ofk][aria-checked="true"]') || {}).textContent, ant: (m.querySelector('.of-ant') || {}).textContent, h4: [...m.querySelectorAll('.of-part h4')].map(h => h.textContent), sent: (m.querySelector('.of-s cite') || {}).textContent }; });
    if (mp.on !== 'Morning Prayer' || !/ref-office~mp/.test(mp.hash)) fail('office', 'Morning Prayer not chosen: ' + JSON.stringify(mp));
    if (!/Our King and Savior now draws near/.test(mp.ant || '')) fail('office', 'Advent antiphon: ' + mp.ant);
    if (!/^(Mark 13|Isaiah 40)/.test(mp.sent || '')) fail('office', 'Advent sentence: ' + mp.sent);
    if (!mp.h4.some(t => /Third Song of Isaiah/.test(t)) || !mp.h4.some(t => /Song of Zechariah/.test(t)) || !mp.h4.some(t => /First Sunday of Advent/.test(t))) fail('office', 'Advent Sunday canticles or collect: ' + mp.h4.join(' | '));
    // Compline: the same office every night; on a Saturday in Eastertide, the Saturday collect and the alleluias
    await p.click('#offMount [data-ofk="cp"]'); await p.fill('#ofDate', '2025-05-03'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(800);
    const cp = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { h4: [...m.querySelectorAll('.of-part h4')].map(h => h.textContent), ant: (m.querySelector('.of-ant') || {}).textContent, verses: m.querySelectorAll('.of-part .of-v').length }; });
    if (!cp.h4.some(t => /A Collect for Saturdays/.test(t)) || !/Guide us waking.*Alleluia, alleluia, alleluia\./.test(cp.ant || '') || cp.verses < 2) fail('office', 'Compline: ' + JSON.stringify(cp));
    // Byzantine Vespers (P1-05): on a Wednesday, Wednesday's prokeimenon; the five psalms in the reader's Bible
    await p.click('#offMount [data-ofk="bv"]'); await p.waitForSelector('#offMount .bv-lit', {timeout: 15000}).catch(() => {});
    await p.fill('#ofDate', '2025-05-07'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(2500);
    const bv = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { hash: location.hash, parts: m.querySelectorAll('.of-part').length, pk: [...m.querySelectorAll('.of-part > h4')].map(h => h.textContent).find(t => /Prokeimenon/.test(t)), text: m.textContent, ps: [...m.querySelectorAll('.of-text')].map(x => x.textContent.trim().length), w: document.documentElement.scrollWidth }; });
    if (!/ref-office~bv/.test(bv.hash) || bv.parts < 12 || !/Wednesday evening/.test(bv.pk || '') || !/O gladsome radiance/.test(bv.text) || !/Save me, O God, for thy Name/.test(bv.text) || bv.ps.length !== 5 || bv.ps.some(n => n < 60) || bv.w > 391)
      fail('office', 'Byzantine Vespers: ' + JSON.stringify(Object.assign(bv, {text: bv.text.length})));
    // Roman Compline (P1-05): on 26 April 2025, Saturday after Easter, the alleluias of Paschal time and the Regina caeli
    await p.click('#offMount [data-ofk="rc"]'); await p.waitForSelector('#offMount .rc-v', {timeout: 15000}).catch(() => {});
    await p.fill('#ofDate', '2025-04-26'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(800);
    const rc = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { hash: location.hash, v: m.querySelectorAll('.rc-v').length, t: m.textContent, w: document.documentElement.scrollWidth }; });
    if (!/ref-office~rc/.test(rc.hash) || rc.v < 36 || !/Regina caeli/.test(rc.t) || !/I commend my spirit\. Alleluia, Alleluia/.test(rc.t) || !/The slain and Risen Son/.test(rc.t) || /Have mercy upon me, O Lord, and hear my prayer/.test(rc.t) || rc.w > 391)
      fail('office', 'Roman Compline: ' + JSON.stringify(Object.assign(rc, {t: rc.t.length})));
    // Terce, Sext and None (P1-05): on Wednesday 5 March 2025, Ash Wednesday, Sext has the Lenten antiphon and Chapter
    await p.click('#offMount [data-ofk="rh"]'); await p.waitForSelector('#offMount [data-lhh]', {timeout: 15000}).catch(() => {});
    await p.fill('#ofDate', '2025-03-05'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(800);
    await p.click('#offMount [data-lhh="s"]'); await p.waitForTimeout(300);
    const rh = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { hash: location.hash, v: m.querySelectorAll('.rc-v').length, t: m.textContent, on: (m.querySelector('[data-lhh][aria-checked="true"]') || {}).textContent, w: document.documentElement.scrollWidth }; });
    if (!/ref-office~rh/.test(rh.hash) || rh.on !== 'Sext' || rh.v !== 48 || !/Let us approve ourselves in much patience, in much fasting/.test(rh.t) || !/Isa\. lv\. 7/.test(rh.t) || !/O God, Who canst not change nor fail/.test(rh.t) || /Hold Thou me up, O Lord, and I shall be safe\./.test(rh.t.replace('Hold Thou me up and I shall be safe', '')) || rh.w > 391)
      fail('office', 'Sext in Lent: ' + JSON.stringify(Object.assign(rh, {t: rh.t.length})));
    await p.fill('#ofDate', '2025-01-19'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(800);
    const rs = await p.evaluate(() => document.querySelector('#offMount').textContent);
    if (!/Gal\. vi\. 2/.test(rs) || !/For ever, O Lord, Thy word is settled\./.test(rs) || !/Alleluia, Alleluia, Alleluia\./.test(rs)) fail('office', 'Sext on a Sunday through the year: no Sunday Chapter, responsory or antiphon');
    // Prime on Friday 7 March 2025, in Lent: Psalm 21 in place of Psalm 117, the Lenten antiphon, the weekday Chapter
    await p.fill('#ofDate', '2025-03-07'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(800);
    await p.click('#offMount [data-lhh="p"]'); await p.waitForTimeout(300);
    const pr = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { h4: [...m.querySelectorAll('h4')].map(x => x.textContent), t: m.textContent }; });
    if (!pr.h4.some(x => /^Psalm 21\b/.test(x)) || pr.h4.some(x => /^Psalm 117\b/.test(x)) || pr.h4.some(x => /Athanasius/.test(x)) || !/As I live, saith the Lord/.test(pr.t) || !/Love peace and truth/.test(pr.t) || !/Holy God, Holy Mighty, Holy Immortal/.test(pr.t) || !/into the patience of Christ/.test(pr.t) || /Seek ye the Lord, while He may be found/.test(pr.t))
      fail('office', 'Prime on a Friday in Lent: ' + pr.h4.join(' | '));
    // Roman Vespers (P1-05) on Monday 20 January 2025, a weekday through the year: Psalms 114-120 from the Bible, the Psalter's
    // Chapter, Monday's hymn and Magnificat antiphon; in Lent (Thursday 6 March) the Chapter and hymn are proper and the Preces open
    await p.fill('#ofDate', '2025-01-20'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(800);
    await p.click('#offMount [data-lhh="v"]'); await p.waitForSelector('#offMount [data-ofref]', {timeout: 15000}).catch(() => {}); await p.waitForTimeout(1500);
    const rv = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { h4: [...m.querySelectorAll('h4')].map(x => x.textContent), t: m.textContent, on: (m.querySelector('[data-lhh][aria-checked="true"]') || {}).textContent, filled: [...m.querySelectorAll('.of-text')].filter(x => !x.querySelector('.bib-load')).length, w: document.documentElement.scrollWidth }; });
    if (rv.on !== 'Vespers' || !rv.h4.some(x => /^Psalm 114 Psalm 116:1-9/.test(x)) || !rv.h4.some(x => /^Psalm 120 Psalm 121/.test(x)) || rv.filled < 5 || !/Lord of unbounded space/.test(rv.t) || !/for God hath regarded my lowliness/.test(rv.t) || !/2 Cor\. i\. 3/.test(rv.t) || !/Through Thy Cross's holy sign/.test(rv.t) || rv.w > 391)
      fail('office', 'Roman Vespers on a Monday: ' + JSON.stringify(Object.assign(rv, {t: rv.t.length})));
    await p.fill('#ofDate', '2025-03-06'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(800);
    const rl = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { t: m.textContent, open: !!m.querySelector('details.of-opt[open]') }; });
    if (/Ambitious of heaven/.test(rl.t) || /2 Cor\. i\. 3/.test(rl.t) || !rl.open || !/the Chapter is proper/.test(rl.t)) fail('office', 'Roman Vespers in Lent: the Psalter Chapter or hymn shown, or the Preces closed');
    // Roman Lauds (P1-05) on Tuesday 21 January 2025: Psalms 50, 42, 62 and 66, Hezekiah's Song and 148-150 from the Bible, the
    // Psalter's antiphons, Chapter and hymn, the Benedictus, and Alma Redemptoris with its Christmas prayer
    await p.fill('#ofDate', '2025-01-21'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(800);
    await p.click('#offMount [data-lhh="l"]'); await p.waitForSelector('#offMount [data-ofref]', {timeout: 15000}).catch(() => {}); await p.waitForTimeout(1500);
    const rla = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { h4: [...m.querySelectorAll('h4')].map(x => x.textContent), t: m.textContent, on: (m.querySelector('[data-lhh][aria-checked="true"]') || {}).textContent, filled: [...m.querySelectorAll('.of-text')].filter(x => !x.querySelector('.bib-load')).length, w: document.documentElement.scrollWidth }; });
    if (rla.on !== 'Lauds' || !rla.h4.some(x => /^Psalm 42 Psalm 43/.test(x)) || !rla.h4.some(x => /^The Song of Hezekiah, King of Judah Isaiah 38:10-20/.test(x)) || !rla.h4.some(x => /^Psalms 148, 149 and 150$/.test(x)) || rla.filled < 7 || !/Day's herald bird/.test(rla.t) || !/The night is far spent/.test(rla.t) || !/The health of countenance, and my God/.test(rla.t) || !/Maiden, Mother of Him Who redeemed us/.test(rla.t) || !/After thy delivery/.test(rla.t) || rla.w > 391)
      fail('office', 'Roman Lauds on a Tuesday: ' + JSON.stringify(Object.assign(rla, {t: rla.t.length})));
    await p.fill('#ofDate', '2025-07-06'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(800);
    const rls = await p.evaluate(() => document.querySelector('#offMount').textContent);
    if (!/O all ye works of the Lord, bless ye the Lord/.test(rls) || !/Paler have grown the shades of night/.test(rls) || !/Blessing, and glory, and wisdom/.test(rls) || !/Hail, O Queen, Mother of mercy/.test(rls) || /Framer of the earth/.test(rls)) fail('office', 'Roman Lauds on a summer Sunday');
    // Roman Mattins (P1-05) on Sunday 19 January 2025: the Invitatory with Psalm 94, three Nocturns (Psalms 1-20 from the
    // Bible), the Absolutions and Blessings, the Te Deum; on Wednesday 22 January one Nocturn of twelve psalms
    await p.fill('#ofDate', '2025-01-19'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(800);
    await p.click('#offMount [data-lhh="m"]'); await p.waitForSelector('#offMount [data-ofref]', {timeout: 15000}).catch(() => {}); await p.waitForTimeout(1500);
    const mm = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { h4: [...m.querySelectorAll('h4')].map(x => x.textContent), t: m.textContent, on: (m.querySelector('[data-lhh][aria-checked="true"]') || {}).textContent, slots: m.querySelectorAll('.of-text').length, w: document.documentElement.scrollWidth }; });
    if (mm.on !== 'Mattins' || !mm.h4.some(x => /^Psalm 9 Psalm 9 and 10/.test(x)) || !mm.h4.some(x => /^Psalm 20 Psalm 21/.test(x)) || mm.slots !== 18 || !/He is our Maker/.test(mm.t) || !/To-day the Blessed Three in One/.test(mm.t) || !/Thou shalt keep us, O Lord, and preserve us/.test(mm.t) || !/We praise Thee, O God: we acknowledge/.test(mm.t) || !/Ninth Blessing/.test(mm.t) || mm.w > 391)
      fail('office', 'Roman Mattins on a Sunday: ' + JSON.stringify(Object.assign(mm, {t: mm.t.length})));
    await p.fill('#ofDate', '2025-01-22'); await p.dispatchEvent('#ofDate', 'change'); await p.waitForTimeout(800);
    const mw = await p.evaluate(() => { const m = document.querySelector('#offMount'); return { t: m.textContent, slots: m.querySelectorAll('.of-text').length }; });
    if (mw.slots !== 12 || !/In Thy hand, O Lord, are the inmost depths/.test(mw.t) || !/May His blessing be upon us/.test(mw.t) || !/O God, I have declared my life unto Thee/.test(mw.t) || /We praise Thee, O God: we acknowledge/.test(mw.t)) fail('office', 'Roman Mattins on a Wednesday: ' + mw.slots);
    if (!failures.some(f => f.startsWith('office'))) console.log('  ok   office');
    await p.close();
  }

  // My rule of prayer: build five items, reorder them, pray through them, and find a prayer's "Add to my rule" button
  {
    const p = await page(browser, 'rule', PHONE);
    await p.goto(URL + '#ref-rule');
    await p.waitForTimeout(1200);
    await p.click('#ruleMount [data-rladd="office"]');
    await p.click('#ruleMount [data-rladd="silence~2"]');
    await p.fill('#rlQ', 'peace'); await p.waitForTimeout(400); await p.click('#rlFound [data-rlp]');
    await p.click('#ruleMount [data-rladd="psalm"]');
    await p.fill('#rlQ', 'night'); await p.waitForTimeout(400); await p.click('#rlFound [data-rlp]');
    await p.click('#ruleMount [data-rlmv="1~-1"]');
    const k = await p.evaluate(() => HCCRule.items.map(i => i.k));
    if (k.join() !== 'silence,office,p,psalm,p') fail('rule', 'items after reordering: ' + k.join());
    const saved = await p.evaluate(() => JSON.parse(localStorage.getItem('hcc.prayers.rule')).items.length);
    if (saved !== 5) fail('rule', 'saved ' + saved + ' items');
    await p.click('#ruleMount [data-rl="pray"]');
    for (let i = 0; i < 2; i++) await p.click('.rl-pray [data-rlg="1"]');
    await p.waitForTimeout(500);
    const pr = await p.evaluate(() => [document.querySelector('.rl-pray .eyebrow').textContent, document.querySelector('.rl-pray .pr-stext').textContent.trim().length]);
    if (!/3 of 5/.test(pr[0]) || pr[1] < 40) fail('rule', 'praying: ' + pr.join(' | '));
    await p.keyboard.press('Escape');
    await p.goto(URL + '#prayers'); await p.waitForTimeout(1000);
    const btn = await p.evaluate(() => !!document.querySelector('#prayers [data-pra="rule"]'));
    if (!btn) fail('rule', 'no "Add to my rule" on prayers');
    if (!failures.some(f => f.startsWith('rule'))) console.log('  ok   rule');
    await p.close();
  }

  // Catechisms by question (P2-05): Questions in the reader lists every question; a number finds one and Enter goes to it
  {
    const p = await page(browser, 'catechism', PHONE);
    await p.goto(URL + '#ref-texts');
    await p.waitForTimeout(1500);
    await p.evaluate(() => document.querySelector('[data-doc="wsc"]').click());
    await p.waitForTimeout(300);
    const n = await p.evaluate(() => [document.querySelector('#rtocBtn').textContent, document.querySelectorAll('#rtoc .rq-list a[data-qn]').length]);
    if (n[0] !== 'Questions' || n[1] < 100) fail('catechism', 'index: ' + n.join());
    await p.click('#rtocBtn'); await p.fill('#rqQ', '40'); await p.press('#rqQ', 'Enter'); await p.waitForTimeout(400);
    const d = await p.evaluate(() => document.querySelector('#rq-40').getBoundingClientRect().top - document.querySelector('#rbody').getBoundingClientRect().top);
    if (Math.abs(d - 12) > 4) fail('catechism', 'question 40 is ' + d + 'px from the top of the text');
    await p.click('#rclose');
    await p.evaluate(() => document.querySelector('[data-doc="luthersmall"]').click());
    await p.waitForTimeout(300);
    const l = await p.evaluate(() => document.querySelectorAll('#rtoc .rq-list a[data-qn]').length);
    if (l < 20) fail('catechism', 'Luther: ' + l + ' entries');
    if (!failures.some(f => f.startsWith('catechism'))) console.log('  ok   catechism');
    await p.close();
  }

  // Parallel view (P2-02): a third edition beside the two on a wide screen; a phone keeps two columns
  {
    const p = await page(browser, 'parallel3', {width: 1100, height: 800});
    await p.goto(URL + '#bible~kjv~JOH~1');
    await p.waitForTimeout(1500);
    await p.selectOption('#bibCmp', 'dra'); await p.waitForTimeout(1200);
    await p.selectOption('#bibCmp3', 'web'); await p.waitForTimeout(1500);
    const w = await p.evaluate(() => [document.querySelectorAll('.bib-par.three .bib-ph b').length, document.querySelectorAll('.bib-row')[0].children.length]);
    if (w[0] !== 3 || w[1] !== 3) fail('parallel3', 'wide: ' + w.join());
    await p.setViewportSize({width: 390, height: 844});
    // redraw at phone width by opening the next chapter, not by reloading: Chromium can lose a file:// page's localStorage
    // on reload when the machine is busy (seen in CI and reproduced locally), which is not something the app can control
    await p.evaluate(() => { location.hash = '#bible~kjv~JOH~2'; });
    await p.waitForFunction(() => document.querySelectorAll('.bib-ph b').length >= 2, null, {timeout: 15000}).catch(() => {}); await p.waitForTimeout(300);
    const n = await p.evaluate(() => [document.querySelectorAll('.bib-ph b').length, !!document.querySelector('#bibCmp3') && getComputedStyle(document.querySelector('#bibCmp3').closest('label')).display]);
    if (n[0] !== 2 || n[1] !== 'none') fail('parallel3', 'phone: ' + n.join() + ' ' + JSON.stringify(await p.evaluate(() => [location.hash, localStorage.getItem('hcc.bible'), (document.querySelector('#bibView') || {}).textContent.slice(0, 120)])));
    if (!failures.some(f => f.startsWith('parallel3'))) console.log('  ok   parallel3');
    await p.close();
  }

  // Words mode (P2-01): the chapter word by word, the place kept, a word opens its lexicon entry; on a phone it is a
  // tool chip and the bar does not overflow
  {
    const p = await page(browser, 'interlinear', DESK);
    await p.goto(URL + '#bible~kjv~JOH~1'); await p.waitForTimeout(1500);
    await p.evaluate(() => { const v = document.querySelector('.bv[data-v="14"]'); window.scrollTo(0, v.getBoundingClientRect().top + scrollY - 140); }); await p.waitForTimeout(300);
    await p.click('#bibBar [data-study="2"]'); await p.waitForSelector('.il-v', {timeout: 15000}).catch(() => {}); await p.waitForTimeout(400);
    const r = await p.evaluate(() => [document.querySelectorAll('.il-v').length, (document.querySelector('.il-w b') || {}).textContent, ([...document.querySelectorAll('.il-v')].find(x => x.getBoundingClientRect().top >= 120) || {dataset: {}}).dataset.v]);
    if (r[0] !== 51 || (r[1] || '').normalize('NFC') !== 'Ἐν'.normalize('NFC')) fail('interlinear', 'John 1: ' + r.slice(0, 2).join());
    if (Math.abs(+r[2] - 14) > 1) fail('interlinear', 'place not kept: verse ' + r[2]);
    await p.click('.il-v[data-v="14"] .il-w >> nth=2'); await p.waitForTimeout(1500);
    const l = await p.evaluate(() => [document.querySelector('#vsH').textContent.replace(/\s+/g, ' ').trim(), ((document.querySelector('.vw.on b') || {}).textContent || '').normalize('NFC'), /G3056/.test(document.querySelector('#vsLex').textContent)]);
    if (l[0] !== 'John 1:14' || l[1] !== 'λόγος'.normalize('NFC') || !l[2]) fail('interlinear', 'lexicon: ' + JSON.stringify(l));
    await p.close();
    const q = await page(browser, 'interlinear', PHONE);
    await q.goto(URL + '#bible~kjv~1TH~1'); await q.waitForTimeout(1500);
    const bar = await q.evaluate(() => { const b = document.querySelector('.bib-bar'); return b.scrollWidth <= b.clientWidth; });
    if (!bar) fail('interlinear', 'the Bible bar overflows on a phone');
    if (!(await q.isVisible('#bibTools [data-words]'))) { await q.click('#bibBar [data-more]'); await q.waitForTimeout(300); }
    await q.click('#bibTools [data-words]', {timeout: 8000}); await q.waitForSelector('.il-v', {timeout: 15000}).catch(() => {});
    if (!(await q.$('.il-v'))) fail('interlinear', 'the Word by word chip does not switch the mode');
    if (!failures.some(f => f.startsWith('interlinear'))) console.log('  ok   interlinear');
    await q.close();
  }

  // English order (P2-01, reverse interlinear): with the BSB, Words mode can follow the English, each phrase over the
  // Hebrew or Greek word it translates; a phrase opens that word's lexicon entry; the choice is kept
  {
    const p = await page(browser, 'english-order', DESK);
    await p.goto(URL + '#bible~bsb~GEN~1'); await p.waitForTimeout(1500);
    await p.click('#bibBar [data-study="2"]'); await p.waitForSelector('.il-ord', {timeout: 15000}).catch(() => {});
    await p.click('[data-ilo="e"]'); await p.waitForSelector('.il-rev', {timeout: 15000}).catch(() => {});
    const r = await p.evaluate(() => { const u = [...document.querySelectorAll('.il-v[data-v="1"] .il-r')];
      return [document.querySelectorAll('.il-rev .il-v').length, u.map(x => x.querySelector('.il-e').textContent).join(' '), ((u[0] || document).querySelector('b') || {}).textContent, u.length]; });
    if (r[0] !== 31 || r[1] !== 'In the beginning God – created the heavens and the earth.' || (r[2] || '').normalize('NFC') !== 'בְּרֵאשִׁ֖ית'.normalize('NFC'))
      fail('english-order', 'Genesis 1: ' + JSON.stringify(r));
    await p.click('.il-v[data-v="1"] .il-r >> nth=1'); await p.waitForTimeout(2000);
    const l = await p.evaluate(() => [document.querySelector('#vsH').textContent.replace(/\s+/g, ' ').trim(), (document.querySelector('.vw.on') || {dataset: {}}).dataset.s, /H0?430/.test(document.querySelector('#vsLex').textContent)]);
    if (l[0] !== 'Genesis 1:1' || !/^H0*430/.test(l[1] || '') || !l[2]) fail('english-order', 'the phrase “God” opens: ' + JSON.stringify(l));
    await p.close();
    const q = await page(browser, 'english-order', PHONE);
    // stored before the page loads: a write followed at once by reload() is sometimes lost in Chromium on file:// pages
    await q.addInitScript(() => { const b = JSON.parse(localStorage.getItem('hcc.bible') || '{}'); b.il = true; b.ilo = 'e'; b.study = false; localStorage.setItem('hcc.bible', JSON.stringify(b)); });
    await q.goto(URL + '#bible~bsb~JOH~1'); await q.waitForSelector('.il-rev', {timeout: 15000}).catch(() => {});
    const n = await q.evaluate(() => [((document.querySelector('.il-v[data-v="1"] .il-r b') || {}).textContent || '').normalize('NFC'), document.documentElement.scrollWidth <= innerWidth, (document.querySelector('[data-ilo="e"]') || {}).ariaPressed]);
    if (n[0] !== 'Ἐν'.normalize('NFC') || !n[1] || n[2] !== 'true') fail('english-order', 'John 1 on a phone: ' + JSON.stringify(n));
    if (!failures.some(f => f.startsWith('english-order'))) console.log('  ok   english-order');
    await q.close();
  }

  // Textual variants (P3-08): in Study mode a dagger marks verses where the printed Greek texts differ; the verse
  // sheet's Original tab says how
  {
    const p = await page(browser, 'variants', DESK);
    await p.goto(URL + '#bible~kjv~JOH~1'); await p.waitForTimeout(1500);
    await p.click('#bibBar [data-study="1"]');
    await p.waitForSelector('.bv[data-v="18"] .bv-var', {timeout: 15000}).catch(() => {});
    const d = await p.evaluate(() => [!!document.querySelector('.bv[data-v="18"] .bv-var'), !!document.querySelector('.bv[data-v="14"] .bv-var')]);
    if (!d[0] || d[1]) fail('variants', 'daggers on John 1:18 and 1:14: ' + d.join());
    await p.click('.bv[data-v="18"]');
    await p.waitForSelector('.vs-var', {timeout: 15000}).catch(() => {});
    const t = await p.evaluate(() => ((document.querySelector('.vs-var') || {}).textContent || '').normalize('NFC'));
    if (!/A different word/.test(t) || t.indexOf('υἱός'.normalize('NFC')) < 0) fail('variants', 'John 1:18 sheet: ' + t.slice(0, 160));
    await p.click('#bibBar [data-study="0"]'); await p.waitForTimeout(300);
    if (await p.$('.bv-var')) fail('variants', 'daggers stay after leaving Study mode');
    if (!failures.some(f => f.startsWith('variants'))) console.log('  ok   variants');
    await p.close();
  }

  // Passage guide (P1-03): in Study mode the panel follows the reading once its verse scrolls out of sight, at desk
  // width (docked) and phone width (drawer); "Follow" off keeps the tapped verse
  for (const [nm, vp] of [['desk', DESK], ['phone', PHONE]]) {
    const p = await page(browser, 'guide-' + nm, vp);
    await p.goto(URL + '#bible~web~JHN~1'); await p.waitForSelector('.bv[data-v="14"]');
    await p.click('#bibBar [data-study="1"]'); await p.waitForTimeout(300);
    await p.click('.bv[data-v="1"]'); await p.waitForTimeout(500);
    const at = v => p.$eval('.bv[data-v="' + v + '"]', x => window.scrollTo(0, x.getBoundingClientRect().top + scrollY - 70)).then(() => p.waitForTimeout(500)).then(() => p.$eval('#vsH', x => x.textContent));
    const a = await at(10), b0 = await p.$eval('#vsH', x => x.textContent);
    await p.click('.vsheet [data-vs="follow"]'); const c = await at(14);
    await p.click('.vsheet [data-vs="follow"]'); await p.waitForTimeout(300); const d = await p.$eval('#vsH', x => x.textContent);
    if (a !== 'John 1:10' || c !== 'John 1:10' || d !== 'John 1:14') fail('guide', nm + ': followed ' + [a, b0, c, d].join(' / '));
    await p.close();
  }
  if (!failures.some(f => f.startsWith('guide'))) console.log('  ok   passage guide');

  // How the churches read this (P2-03): the Commentary tab quotes each tradition's own documents; a source opens the
  // document over the verse sheet
  {
    const p = await page(browser, 'passages', DESK);
    await p.goto(URL + '#bible~kjv~MAT~16'); await p.waitForTimeout(1500);
    await p.click('#bibBar [data-study="1"]'); await p.waitForTimeout(300);
    await p.click('.bv[data-v="18"]'); await p.waitForTimeout(500);
    await p.click('.vs-tabs [data-tab="comm"]');
    await p.waitForSelector('.tr-vq', {timeout: 15000}).catch(() => {});
    const r = await p.evaluate(() => [document.querySelectorAll('.tr-card .tr-vq').length, (document.querySelector('.tr-card') || {}).textContent || '']);
    if (r[0] < 4 || !/Vicar of Jesus Christ/.test(r[1]) || !/no other head of the Church/.test(r[1]) || !/Q\. 261/.test(r[1])) fail('passages', 'Matthew 16:18 panel: ' + r[0] + ' quotations; ' + r[1].slice(0, 200));
    await p.click('.tr-card .tr-src >> nth=0'); await p.waitForTimeout(700);
    const o = await p.evaluate(() => { const rd = document.querySelector('#reader'); if (!rd || rd.hidden) return 'reader not open'; const e = document.elementFromPoint(innerWidth / 2, innerHeight / 2); return rd.contains(e) ? '' : 'reader under ' + (e && e.className); });
    if (o) fail('passages', o);
    if (!failures.some(f => f.startsWith('passages'))) console.log('  ok   passages');
    await p.close();
  }

  // A passage through time (P4-02): the Fathers on Matthew 16:18, then the churches' statements, dated and in order
  {
    const p = await page(browser, 'through-time', DESK);
    await p.goto(URL + '#bible~kjv~MAT~16~18'); await p.waitForTimeout(1500);
    await p.evaluate(() => { HCCBibleX.st.fq = 'Matthew 16:18'; HCCBibleX.st.fa = ''; HCCBibleX.tool('fathers'); });
    await p.waitForSelector('#bibView .fa-doc', {timeout: 15000}).catch(() => {});
    const r = await p.evaluate(() => {
      const secs = [...document.querySelectorAll('#bibView .fp-sec')].map(s => s.querySelector('.shelf-h').textContent);
      const docs = [...document.querySelectorAll('#bibView .fa-doc')];
      const ys = [...document.querySelectorAll('#bibView .fp-sec .fa')].map(a => a.classList.contains('fa-doc') ? +a.querySelector('.fa-d').textContent : 0);
      return {secs, n: docs.length, t: docs.map(d => d.textContent).join(' | '), fathers: document.querySelectorAll('#bibView .fp-sec .fa:not(.fa-doc)').length,
        ordered: ys.filter(Boolean).every((y, i, a) => !i || a[i - 1] <= y), sum: (document.querySelector('#bibView .bs-sum') || {}).textContent || ''};
    });
    if (r.n < 4 || r.fathers < 3 || !r.ordered || !/Pastor aeternus/.test(r.t) || !/1870/.test(r.t) || !r.secs.includes('19th century') || !/statements of the churches/.test(r.sum))
      fail('through-time', JSON.stringify(r).slice(0, 400));
    await p.click('#bibView .fa-doc .tr-src >> nth=0'); await p.waitForTimeout(700);
    if (await p.evaluate(() => { const rd = document.querySelector('#reader'); return !rd || rd.hidden; })) fail('through-time', 'the document did not open');
    if (!failures.some(f => f.startsWith('through-time'))) console.log('  ok   through-time');
    await p.close();
  }

  // The same moment in eight liturgies (P3-04): five moments, eight liturgies each, quoted; on a phone nothing overflows
  for (const [nm, vp] of [['liturgies', PHONE], ['liturgies-desktop', DESK]]) {
    const p = await page(browser, nm, vp);
    await p.goto(URL + '#ref-rites'); await p.waitForTimeout(1200);
    await p.click('#ref-rites .tr-nav a[href="#rt-moments"]'); await p.waitForTimeout(500);
    const r = await p.evaluate(() => {
      const s = document.getElementById('rt-moments'); if (!s) return 'no section';
      const m = s.querySelectorAll('.lm-m'); if (m.length !== 5) return m.length + ' moments';
      for (const x of m) if (x.querySelectorAll('.lm-c').length !== 8) return 'a moment without eight liturgies';
      if (s.querySelectorAll('.lm-q').length < 28) return s.querySelectorAll('.lm-q').length + ' quotations';
      if (!/Lift up your hearts/.test(m[0].textContent) || !/They are towards Thee/.test(m[0].textContent)) return 'dialogue text';
      if (!/no words of institution/.test(m[2].querySelector('[data-rite="addai"]').textContent)) return 'Addai and Mari note';
      if (document.documentElement.scrollWidth > innerWidth + 1) return 'page overflows: ' + document.documentElement.scrollWidth;
      const h = document.querySelector('.rt-head'); const b = s.getBoundingClientRect();
      if (h && getComputedStyle(h).display !== 'none') { const hb = h.getBoundingClientRect(); if (hb.bottom > b.top + 4 && hb.top < innerHeight && b.top < innerHeight && hb.bottom > 0 && b.top < hb.bottom - 4) return 'the four-rite header covers the section'; }
      return '';
    });
    if (r) fail(nm, r);
    if (!failures.some(f => f.startsWith(nm))) console.log('  ok   ' + nm);
    await p.close();
  }

  // Berean Standard Bible (P1-01): the Protestant and "Just exploring" default, its credit, the verses it leaves out
  {
    const p = await page(browser, 'bsb', PHONE);
    await p.goto(URL + '#home');
    const ed = await p.evaluate(() => { HCCTradition.set('exploring'); return JSON.parse(localStorage.getItem('hcc.bible') || '{}').ed; });
    if (ed !== 'bsb') fail('bsb', '"Just exploring" sets ' + ed);
    await p.evaluate(() => { location.hash = '#bible~bsb~MAT~17'; });
    await p.waitForSelector('.bv[data-v="22"]', {timeout: 15000}).catch(() => {});
    const r = await p.evaluate(() => [!!document.querySelector('.bv[data-v="20"]'), !!document.querySelector('.bv[data-v="21"]'), !!document.querySelector('.bv[data-v="22"]'),
      (document.querySelector('.bib-src') || {}).textContent || '', (document.querySelector('.bv[data-v="1"]') || {}).textContent || '']);
    if (!r[0] || r[1] || !r[2]) fail('bsb', 'Matthew 17:20-22 shown as ' + r.slice(0, 3).join());
    if (!/Berean Standard Bible/.test(r[3])) fail('bsb', 'no credit line: ' + r[3]);
    if (!/After six days Jesus took with Him Peter, James, and John/.test(r[4])) fail('bsb', 'Matthew 17:1 reads ' + r[4]);
    if (!failures.some(f => f.startsWith('bsb'))) console.log('  ok   bsb');
    await p.close();
  }

  // Language primers (P4-01): both alphabets, the most frequent words from the concordance, a chapter in Words mode
  {
    const p = await page(browser, 'primer', PHONE);
    await p.goto(URL + '#ref-primer');
    await p.waitForFunction(() => document.querySelectorAll('.pr-voc li').length >= 50, null, {timeout: 20000}).catch(() => {});
    const g = await p.evaluate(() => [document.querySelectorAll('.pr-ab tbody tr').length, document.querySelectorAll('.pr-voc li').length, (document.querySelector('.pr-voc li b') || {}).textContent]);
    if (g[0] !== 24 || g[1] !== 50 || g[2] !== 'ὁ') fail('primer', 'Greek: ' + g.join());
    await p.click('[data-prl="h"]');
    await p.waitForFunction(() => document.querySelectorAll('.pr-voc li').length >= 50, null, {timeout: 20000}).catch(() => {});
    const h = await p.evaluate(() => [document.querySelectorAll('.pr-ab tbody tr').length, document.querySelectorAll('.pr-voc li').length]);
    if (h[0] !== 22 || h[1] !== 50) fail('primer', 'Hebrew: ' + h.join());
    await p.click('[data-prread]'); await p.waitForSelector('.il-v', {timeout: 15000}).catch(() => {});
    if ((await p.evaluate(() => location.hash)) !== '#bible~kjv~GEN~1' || !(await p.$('.il-ws[lang="hbo"]'))) fail('primer', 'Genesis 1 does not open word by word');
    // Latin: pronunciation, the 50 most frequent Vulgate forms with a verse each, the Lord's Prayer beside the Douay-Rheims
    await p.goto(URL + '#ref-primer'); await p.waitForTimeout(800);
    await p.click('[data-prl="l"]');
    await p.waitForFunction(() => document.querySelectorAll('.pr-lat li').length >= 50, null, {timeout: 20000}).catch(() => {});
    const l = await p.evaluate(() => [document.querySelectorAll('.pr-ab tbody tr').length, document.querySelectorAll('.pr-lat li').length, (document.querySelector('.pr-lat li b') || {}).textContent, (document.querySelector('.pr-lat .sref') || {}).textContent]);
    if (l[0] < 20 || l[1] !== 50 || l[2] !== 'et' || !/^[1-3]? ?[A-Z][a-z]+ \d+:\d+$/.test(l[3] || '')) fail('primer', 'Latin: ' + l.join());
    await p.click('[data-prread]'); await p.waitForTimeout(2500);
    const lp = await p.evaluate(() => [location.hash, JSON.parse(localStorage.getItem('hcc.bible') || '{}').cmp, document.body.innerText.indexOf('Pater noster') >= 0]);
    if (!/^#bible~vul~MAT~6/.test(lp[0]) || lp[1] !== 'dra' || !lp[2]) fail('primer', 'Lord\'s Prayer in Latin: ' + lp.join());
    // Syriac: the alphabet, the 50 most frequent Peshitta lexemes with a verse each, the Lord's Prayer word by word
    await p.goto(URL + '#ref-primer'); await p.waitForTimeout(800);
    await p.click('[data-prl="s"]');
    await p.waitForFunction(() => document.querySelectorAll('.pr-lat li').length >= 50, null, {timeout: 20000}).catch(() => {});
    const sy = await p.evaluate(() => [document.querySelectorAll('.pr-ab tbody tr').length, document.querySelectorAll('.pr-lat li').length, (document.querySelector('.pr-lat li b') || {}).textContent, document.querySelectorAll('#prPray .pr-pv').length, document.querySelectorAll('.pr-lat mark').length, (document.querySelector('#prPray .pr-en') || {}).textContent || '']);
    if (sy[0] !== 22 || sy[1] !== 50 || sy[2] !== 'ܠ' || sy[3] !== 5 || sy[4] !== 50 || !/Our Father/.test(sy[5])) fail('primer', 'Syriac: ' + sy.join());
    // how to say it: every word of the prayer after "pray ye" (4 words) has a sound-spelling, it starts "ah-boon"; the
    // word list has some; one player per recording that has been downloaded
    const recs = require('fs').existsSync(require('path').join(__dirname, '../site/bible/audio')) ? require('fs').readdirSync(require('path').join(__dirname, '../site/bible/audio')).filter(f => /^syriac-.*\.ogg$/.test(f)).length : 0;
    const say = await p.evaluate(() => [document.querySelectorAll('#prPray .pr-say:not(.pr-none)').length, document.querySelectorAll('#prPray .pr-none').length, (document.querySelector('#prPray .pr-say:not(.pr-none)') || {}).textContent, document.querySelectorAll('.pr-lat .pr-say').length, document.querySelectorAll('#prAud audio').length]);
    if (say[0] < 40 || say[1] !== 4 || say[2] !== 'ah-boon' || say[3] < 30 || say[4] !== recs) fail('primer', 'Syriac sound-spellings: ' + say.join());
    if (!failures.some(f => f.startsWith('primer'))) console.log('  ok   primer');
    await p.close();
  }

  // Doctrine hubs (P2-04): 24 hubs from the matrix; each gathers definitions, the churches, passages, witnesses, councils
  {
    const p = await page(browser, 'hubs', PHONE);
    await p.goto(URL + '#ref-hubs'); await p.waitForTimeout(1500);
    const n = await p.$$eval('.hb-idx a', a => a.length);
    if (n < 24) fail('hubs', n + ' hubs');
    await p.goto(URL + '#ref-hubs~eucharist'); await p.waitForTimeout(2500);
    const r = await p.evaluate(() => {
      const S = {}; document.querySelectorAll('.hb-sec').forEach(s => { S[s.querySelector('h3').textContent] = s; });
      return [Object.keys(S).join('|'), S['What the churches teach'] ? S['What the churches teach'].querySelectorAll('tr').length : 0,
        S['Key passages'] ? [...S['Key passages'].querySelectorAll('.hb-vt')].filter(x => x.textContent.length > 10).length : 0,
        S['Witnesses through the centuries'] ? S['Witnesses through the centuries'].querySelectorAll('li').length : 0,
        S['Councils'] ? [...S['Councils'].querySelectorAll('b')].map(b => b.textContent).join() : ''];
    });
    if (r[1] !== 12) fail('hubs', 'churches: ' + r[1]);
    if (r[2] < 5) fail('hubs', 'passages with text: ' + r[2]);
    if (r[3] < 5) fail('hubs', 'witnesses: ' + r[3]);
    if (!/Lateran IV/.test(r[4]) || !/Trent/.test(r[4])) fail('hubs', 'councils: ' + r[4]);
    await p.goto(URL + '#ref-hubs~trinity'); await p.waitForTimeout(1200);
    const c = await p.evaluate(() => [...document.querySelectorAll('.hb-sec')].map(s => s.textContent).join(' '));
    if (!/Nicaea I/.test(c) || /Council of Arles/.test(c)) fail('hubs', 'Trinity councils are wrong');
    if (!failures.some(f => f.startsWith('hubs'))) console.log('  ok   hubs');
    await p.close();
  }

  // Class mode (P3-05): notes and questions on a study, presenting a study and a Bible passage
  {
    const p = await page(browser, 'class-mode', DESK);
    await p.goto(URL + '#bible~kjv~JOH~1'); await p.waitForTimeout(1500);
    await p.click('.bv[data-v="1"]'); await p.waitForTimeout(400); await p.click('[data-a="present"]'); await p.waitForTimeout(500);
    const b = await p.evaluate(() => [document.querySelector('.pz-h').textContent, document.querySelector('.pz-body').textContent, parseFloat(getComputedStyle(document.querySelector('.pz-body p')).fontSize)]);
    if (b[0] !== 'John 1:1–3') fail('class-mode', 'first slide: ' + b[0]);
    if (!/^1 In the beginning/.test(b[1])) fail('class-mode', 'slide text: ' + b[1].slice(0, 40));
    if (b[2] < 26) fail('class-mode', 'slide text only ' + b[2] + 'px');
    await p.keyboard.press('ArrowRight'); await p.waitForTimeout(150);
    if ((await p.textContent('.pz-h')) !== 'John 1:4–6') fail('class-mode', 'arrow key does not advance');
    await p.keyboard.press('Escape'); await p.waitForTimeout(200);
    await p.goto(URL + '#studies'); await p.waitForTimeout(800); await p.click('[data-st="new"]'); await p.waitForTimeout(800);
    await p.click('.st-class summary'); await p.fill('#stLead', 'Read John 1 first.'); await p.fill('#stQs', 'What is the Word?\nWho is John?'); await p.waitForTimeout(600);
    const s = await p.evaluate(() => JSON.parse(localStorage.getItem('hcc.studies')).list[0]);
    if (s.lead !== 'Read John 1 first.' || (s.qs || []).length !== 2) fail('class-mode', 'notes not saved: ' + JSON.stringify([s.lead, s.qs]));
    await p.click('[data-st="present"]'); await p.waitForTimeout(500); await p.keyboard.press('End'); await p.waitForTimeout(150);
    if ((await p.$$('.pz-body li')).length !== 2) fail('class-mode', 'no question slide');
    if (!failures.some(f => f.startsWith('class-mode'))) console.log('  ok   class-mode');
    await p.close();
  }

  // Workspaces (P3-06): a named set of places; the bar on every page; a Bible place brings back its comparison edition
  {
    const p = await page(browser, 'workspaces', DESK);
    await p.goto(URL + '#bible~kjv~JOH~1'); await p.waitForTimeout(1500);
    await p.selectOption('#bibCmp', 'web'); await p.waitForTimeout(300);
    await p.goto(URL + '#ref-councils'); await p.waitForTimeout(600);
    await p.goto(URL + '#ref-workspaces'); await p.waitForTimeout(800);
    await p.fill('#wsName', 'Nicaea'); await p.click('[data-ws="new"]'); await p.waitForTimeout(1500);
    const r = await p.evaluate(() => [location.hash, document.querySelectorAll('.ws-bar .ws-places a').length, !!document.querySelector('#bible .ws-bar')]);
    if (r[0] !== '#bible~kjv~JOH~1' || r[1] < 2 || !r[2]) fail('workspaces', 'open: ' + r.join());
    await p.selectOption('#bibCmp', ''); await p.waitForTimeout(300);
    await p.click('.ws-bar [data-wsv="1"]'); await p.waitForTimeout(800);
    await p.goto(URL + '#ref-zoom'); await p.waitForTimeout(800);
    await p.click('[data-wsadd]'); await p.waitForTimeout(300);
    const n = await p.evaluate(() => JSON.parse(localStorage.getItem('hcc.workspaces'))[0].pages.length);
    if (n !== 3) fail('workspaces', 'add this page: ' + n + ' places');
    await p.click('.ws-bar [data-wsv="0"]'); await p.waitForTimeout(1500);
    const c = await p.evaluate(() => [location.hash, document.querySelector('#bibCmp').value]);
    if (c[1] !== 'web') fail('workspaces', 'comparison edition not restored: ' + c.join());
    await p.click('.ws-bar [data-wsclose]'); await p.waitForTimeout(300);
    if (await p.evaluate(() => !document.querySelector('.ws-bar').hidden)) fail('workspaces', 'bar stays after closing');
    if (!failures.some(f => f.startsWith('workspaces'))) console.log('  ok   workspaces');
    await p.close();
  }

  // Synchronised timeline (P3-03): New Testament dates, the spread and a doctrine's witnesses on the line, and the span
  // in view listed lane by lane
  {
    const p = await page(browser, 'sync-timeline', PHONE);
    await p.goto(URL + '#ref-zoom'); await p.waitForTimeout(1500);
    await p.click('[data-tr="-200,150"]'); await p.waitForTimeout(500);
    const r = await p.evaluate(() => [document.querySelectorAll('.tl-it.l-nt').length, document.querySelectorAll('.tl-it.l-nt.disp').length, document.querySelectorAll('.tl-it.l-sp').length,
      [...document.querySelectorAll('.tl-col h4')].map(h => h.firstChild.textContent.trim())]);
    if (r[0] !== 27) fail('sync-timeline', r[0] + ' New Testament books on the line');
    if (r[1] < 5) fail('sync-timeline', 'only ' + r[1] + ' disputed datings marked');
    if (!r[2]) fail('sync-timeline', 'no spread on the line');
    if (!['Episodes', 'New Testament written', 'Spread'].every(x => r[3].includes(x))) fail('sync-timeline', 'span list: ' + r[3].join());
    await p.click('[data-tall="nt"]'); await p.waitForTimeout(200);
    const n = await p.evaluate(() => [document.querySelectorAll('[data-lane="nt"] .tl-row').length, document.activeElement.classList.contains('tl-row')]);
    if (n[0] !== 27 || !n[1]) fail('sync-timeline', 'show all: ' + n.join());
    await p.selectOption('#tlDoc', 'rome'); await p.waitForTimeout(800);
    const d = await p.evaluate(() => document.querySelectorAll('.tl-it.l-dc').length);
    if (d < 5) fail('sync-timeline', 'doctrine witnesses: ' + d);
    if (!failures.some(f => f.startsWith('sync-timeline'))) console.log('  ok   sync-timeline');
    await p.close();
  }

  // Pilgrim mode (P4-03): the places nearest the reader (an opt-in position, never stored) or a chosen place
  {
    const ctx = await browser.newContext({viewport: PHONE, geolocation: {latitude: 31.78, longitude: 35.23}, permissions: ['geolocation']});
    const p = await ctx.newPage();
    p.on('pageerror', e => fail('pilgrim', e.message));
    await p.goto(URL + '#ref-places'); await p.waitForTimeout(1200);
    await p.click('[data-plnear]'); await p.waitForTimeout(800);
    const r = await p.evaluate(() => [document.querySelector('#plNearH') && document.querySelector('#plNearH').textContent, document.querySelector('.pl-nearest li b') && document.querySelector('.pl-nearest li b').textContent,
      Object.keys(localStorage).filter(k => /31\.78|35\.23/.test(localStorage.getItem(k) || '')).length]);
    if (r[0] !== 'Nearest to you' || r[1] !== 'Jerusalem') fail('pilgrim', 'near me: ' + r.join());
    if (r[2]) fail('pilgrim', 'the position was stored');
    await p.selectOption('#plFrom', 'nicaea'); await p.waitForTimeout(300);
    const n = await p.evaluate(() => document.querySelector('.pl-nearest li b').textContent);
    if (n !== 'Chalcedon') fail('pilgrim', 'nearest to Nicaea: ' + n);
    await p.goto(URL + '#ref-places~alexandria'); await p.waitForTimeout(800);
    if (!(await p.$('a[href="#ref-threads~pl-alexandria"]'))) fail('pilgrim', 'no thread link on a place');
    if (!failures.some(f => f.startsWith('pilgrim'))) console.log('  ok   pilgrim');
    await ctx.close();
  }

  // Threads (P3-02): a person or a place followed through the episodes, in series order, with the paragraphs that name
  // them and no citation apparatus
  {
    const p = await page(browser, 'threads', PHONE);
    await p.goto(URL + '#ref-threads');
    await p.waitForTimeout(1200);
    await p.fill('#thQ', 'athanas'); await p.press('#thQ', 'Enter'); await p.waitForTimeout(800);
    const r = await p.evaluate(() => {
      const eps = [...document.querySelectorAll('.th-tl .th-ep a')].map(a => a.getAttribute('href').slice(1)), O = window.__DATA__.order;
      const idx = eps.map(e => O.indexOf(e));
      return [location.hash, eps.length, idx.every((v, i) => !i || v > idx[i - 1]), document.querySelectorAll('.th-tl mark').length, [...document.querySelectorAll('.th-p')].filter(x => /Checked against|· checked/.test(x.textContent)).length];
    });
    if (r[0] !== '#ref-threads~p-athanasius' || r[1] < 10) fail('threads', 'Athanasius: ' + r.slice(0, 2).join());
    if (!r[2]) fail('threads', 'episodes are not in series order');
    if (r[3] < 10) fail('threads', 'only ' + r[3] + ' highlighted mentions');
    if (r[4]) fail('threads', r[4] + ' paragraphs from the notes or citations');
    await p.goto(URL + '#ref-threads~pl-alexandria'); await p.waitForTimeout(800);
    const a = await p.evaluate(() => document.querySelectorAll('.th-tl > li').length);
    if (a < 30) fail('threads', 'Alexandria: ' + a + ' episodes');
    // the connections graph (F-61): Athanasius's strongest links, each a link to its thread, inside the phone's width
    await p.goto(URL + '#ref-threads~p-athanasius'); await p.waitForTimeout(800);
    const g = await p.evaluate(() => { const svg = document.querySelector('.th-g svg'); const b = svg && svg.getBoundingClientRect();
      return { nodes: document.querySelectorAll('.th-g a.tg-n').length, list: [...document.querySelectorAll('.th-cl a')].map(a => a.textContent), w: b ? Math.round(b.right) : 0, page: document.documentElement.scrollWidth,
        texts: [...document.querySelectorAll('.th-g text')].map(t => { const r = t.getBoundingClientRect(); return r.left >= -1 && r.right <= innerWidth + 1; }).every(Boolean) }; });
    if (g.nodes < 8 || g.list[0] !== 'Alexandria' || !g.list.includes('Arius') || !g.texts || g.page > 391) fail('threads', 'connections: ' + JSON.stringify(g));
    await p.click('.th-cl a >> text=Arius'); await p.waitForTimeout(800);
    if (await p.evaluate(() => location.hash) !== '#ref-threads~p-arius') fail('threads', 'a connection does not open its thread');
    if (!failures.some(f => f.startsWith('threads'))) console.log('  ok   threads');
    await p.close();
  }

  // Arabic interface (P2-12): the top bar and tab bar read right to left, every tab is labelled in Arabic, the back arrow
  // points right, Arabic paragraphs take their own direction and English ones keep theirs
  {
    const p = await page(browser, 'arabic', PHONE);
    await p.addInitScript(() => { try { localStorage.setItem('hcc.lang', '"ar"'); } catch (e) {} });
    await p.goto(URL + '#iv-6');
    await p.waitForTimeout(1500);
    const r = await p.evaluate(() => {
      const tabs = [...document.querySelectorAll('.ed21-tabs [data-sec]')];
      const x = tabs.map(b => b.getBoundingClientRect().left);
      const back = document.querySelector('.hn-back svg');
      return [getComputedStyle(document.querySelector('.topbar')).direction, x[0] > x[x.length - 1], tabs.filter(b => /[A-Za-z]/.test(b.textContent)).map(b => b.textContent).join('|'),
        back ? getComputedStyle(back).transform : 'none', document.querySelector('.co-act') ? document.querySelector('.co-act').textContent.indexOf('Start episode') : -1];
    });
    if (r[0] !== 'rtl' || !r[1]) fail('arabic', 'bars not mirrored: ' + r.slice(0, 2).join());
    if (r[2]) fail('arabic', 'tabs still in English: ' + r[2]);
    if (!/matrix\(-1/.test(r[3])) fail('arabic', 'back arrow not flipped: ' + r[3]);
    if (r[4] >= 0) fail('arabic', '"Start episode" not translated');
    await p.goto(URL + '#ref-settings'); await p.waitForTimeout(800);
    const s = await p.evaluate(() => { const h = document.querySelector('#ref-settings h2'), r = document.createRange(); r.selectNodeContents(h); const q = r.getBoundingClientRect(), a = h.getBoundingClientRect(); return [h.textContent, a.right - q.right < q.left - a.left]; });
    if (!s[1]) fail('arabic', 'the Arabic heading "' + s[0] + '" is not set from the right');
    const sw = await p.evaluate(() => { const x = document.querySelector('#ref-settings input.switch'); return x ? x.getBoundingClientRect().width : 0; });
    if (sw !== 44) fail('arabic', 'the settings switch is ' + sw + 'px wide, not 44');
    if (!failures.some(f => f.startsWith('arabic'))) console.log('  ok   arabic');
    await p.close();
  }

  // A whole episode in the reader's language (tools/l10n_ep.py): every block of i-1 in Arabic, the note says it was
  // translated with AI, a quotation offers its English original, and English comes back when the language is changed
  {
    const p = await page(browser, 'episode-l10n', PHONE);
    await p.addInitScript(() => { try { if (!sessionStorage.getItem('el')) { sessionStorage.setItem('el', '1'); localStorage.setItem('hcc.lang', '"ar"'); } } catch (e) {} });
    await p.goto(URL + '#i-1');
    await p.waitForTimeout(2000);
    const r = await p.evaluate(() => { const a = document.getElementById('i-1'); return [a.dataset.l10n || '', a.querySelectorAll('[lang="ar"]:not(.l10n-sum):not(.l10n-sum *)').length, (a.querySelector('h3[lang="ar"]') || {}).textContent || '', a.querySelectorAll('.l10n-en').length, /الذكاء الاصطناعي/.test((a.querySelector('.l10n-sum .l10n-note') || {}).textContent || ''), a.querySelectorAll('h3[lang="ar"][dir="rtl"]').length > 0]; });
    if (r[0] !== 'ar' || r[1] < 20 || r[2] !== 'الأصول: ما تسمح به الأدلة' || r[3] !== 2 || !r[4] || !r[5]) fail('episode-l10n', 'Arabic i-1: ' + r.join());
    await p.click('#i-1 .l10n-en');
    const en = await p.evaluate(() => { const b = document.querySelector('#i-1 [aria-pressed="true"]'); return b ? b.parentElement.getAttribute('lang') + ' ' + /House of David/.test(b.parentElement.textContent) : ''; });
    if (en !== 'en true') fail('episode-l10n', 'the English original is not shown: ' + en);
    // each translated block lands on its own English block: i-2's opening paragraph begins with the same sentence as
    // the summary card above it, and once got the summary's one-line translation instead of its own
    await p.goto(URL + '#i-2'); await p.waitForTimeout(1200);
    const p1 = await p.evaluate(() => { const e = document.querySelector('#i-2 p[lang="ar"]:not(.l10n-sum *)'); return e ? e.textContent : ''; });
    if (!/من دون أرض ولا ملك/.test(p1)) fail('episode-l10n', 'i-2 opening paragraph got the wrong block: ' + p1.slice(0, 80));
    // a Bible quotation names its public-domain edition, and keeps the name after showing the English and coming back
    await p.goto(URL + '#ii-8'); await p.waitForTimeout(1200);
    const bib = () => p.evaluate(() => { const b = document.querySelector('#ii-8 .l10n-en').parentElement; return (b.querySelector('.l10n-bib') || {}).textContent || ''; });
    const b0 = await bib(); await p.click('#ii-8 .l10n-en'); await p.click('#ii-8 .l10n-en'); const b1 = await bib();
    if (!/Van Dyck/.test(b0) || b1 !== b0) fail('episode-l10n', 'Bible edition label: ' + b0 + ' / ' + b1);
    await p.goto(URL + '#ref-settings'); await p.waitForTimeout(800);
    await p.selectOption('#setLang', 'en'); await p.goto(URL + '#i-1'); await p.waitForTimeout(800);
    const back = await p.evaluate(() => [document.getElementById('i-1').dataset.l10n || '', document.querySelectorAll('#i-1 [lang="ar"]').length, document.querySelector('#i-1 h3').textContent]);
    if (back[0] || back[1] || back[2] !== 'Origins: what the evidence allows') fail('episode-l10n', 'English not restored: ' + back.join());
    if (!failures.some(f => f.startsWith('episode-l10n'))) console.log('  ok   episode-l10n');
    await p.close();
  }

  // Learn by heart and recall (P2-08); intentions and journal (P2-07); recent pages kept apart from recent searches
  {
    const p = await page(browser, 'memory', PHONE);
    await p.addInitScript(() => { try { if (!sessionStorage.getItem('mm')) { sessionStorage.setItem('mm', '1'); localStorage.setItem('hcc.bnotes', JSON.stringify({'JOH.3.16': {k: true}})); localStorage.setItem('hcc.recent', JSON.stringify(['iv-6', 'nicaea'])); } } catch (e) {} });
    await p.goto(URL + '#ref-memory');
    await p.waitForTimeout(1200);
    await p.click('#memMount [data-mmv="JOH.3.16"]');
    await p.click('#memMount [data-mmp="our-father"]');
    await p.click('#memMount [data-mm="learn"]'); await p.waitForTimeout(600);
    const letters = await p.evaluate(() => document.querySelector('.mm-pray .mm-body').textContent);
    if (!/^F G s l t w/.test(letters)) fail('memory', 'first letters: ' + letters.slice(0, 40));
    await p.click('.mm-pray [data-mm="show"]'); await p.click('.mm-pray [data-mmg="4"]'); await p.waitForTimeout(300);
    await p.keyboard.press('Escape');
    const d = await p.evaluate(() => JSON.parse(localStorage.getItem('hcc.memory')).items.map(i => (i.d || 0) - HCCMemory.day()).join());
    if (d !== '1,0') fail('memory', 'due in: ' + d);
    await p.click('#memMount [data-mm="tl"]'); await p.waitForTimeout(300);
    const q = await p.evaluate(() => [document.querySelectorAll('.mm-pray .mm-opt').length, new Set([...document.querySelectorAll('.mm-pray .mm-opt')].map(b => b.textContent)).size]);
    if (q[0] !== 4 || q[1] !== 4) fail('memory', 'options: ' + q.join());
    await p.click('.mm-pray .mm-opt');
    const cite = await p.evaluate(() => { const a = document.querySelector('.mm-pray .mm-src a'); return a && document.getElementById(a.getAttribute('href').slice(1)) ? 1 : 0; });
    if (!cite) fail('memory', 'the answer does not link to its episode');
    await p.keyboard.press('Escape');
    const rec = await p.evaluate(() => [JSON.parse(localStorage.getItem('hcc.recent.pages') || 'null'), document.querySelector('#q') && 1]);
    if (!Array.isArray(rec[0]) || rec[0].indexOf('iv-6') < 0) fail('memory', 'recent pages not carried over: ' + JSON.stringify(rec[0]));
    await p.goto(URL + '#ref-journal'); await p.waitForTimeout(800);
    await p.fill('#jrInt', 'For a friend'); await p.press('#jrInt', 'Enter');
    await p.fill('#jrTxt', 'A first entry'); await p.click('#jrMount [data-jr="ent"]'); await p.waitForTimeout(200);
    await p.click('#jrMount [data-jra]'); await p.waitForTimeout(200);
    const md = await p.evaluate(() => HCCJournal.md());
    if (!/## Answered\n\n- For a friend/.test(md) || !/A first entry/.test(md)) fail('memory', 'journal export: ' + md.slice(0, 120));
    await p.goto(URL + '#you'); await p.waitForTimeout(600);
    const links = await p.evaluate(() => document.querySelectorAll('#you a[href="#ref-memory"], #you a[href="#ref-journal"]').length);
    if (links !== 2) fail('memory', links + ' links on You');
    if (!failures.some(f => f.startsWith('memory'))) console.log('  ok   memory');
    await p.close();
  }

  // Prayer beads and the examen (P2-06): the Rosary has 74 steps and shows the bead within a decade; the prayer rope
  // counts taps and stops at its number; nothing but the choices is stored; the examen loads Scripture and stores nothing.
  {
    const p = await page(browser, 'beads', PHONE);
    await p.goto(URL + '#ref-counter');
    await p.waitForTimeout(1200);
    await p.click('#beadMount [data-bdset="joyful"]');
    await p.click('#beadMount [data-bd="rosary"]');
    for (let i = 0; i < 11; i++) await p.keyboard.press('ArrowRight');
    const r = await p.evaluate(() => [document.querySelector('.bd-pray .eyebrow').textContent, document.querySelector('.bd-pray h2').textContent, document.querySelectorAll('.bd-pray .bd-b.done').length]);
    if (!/Joyful.*12 of 74/.test(r[0]) || r[1] !== 'Hail Mary' || r[2] !== 2) fail('beads', 'rosary: ' + r.join(' | '));
    await p.keyboard.press('Escape');
    await p.click('#beadMount [data-bdn="50"]');
    await p.click('#beadMount [data-bd="rope"]');
    for (let i = 0; i < 3; i++) await p.click('.bd-pray .bd-tap');
    const c = await p.evaluate(() => document.querySelector('.bd-pray .bd-count').textContent);
    if (c.replace(/\s/g, '') !== '3/50') fail('beads', 'rope count: ' + c);
    await p.keyboard.press('Escape');
    const keys = await p.evaluate(() => Object.keys(JSON.parse(localStorage.getItem('hcc.beads'))).sort().join());
    if (keys !== 'n,rp,set,vib') fail('beads', 'stored: ' + keys);
    await p.goto(URL + '#ref-examen'); await p.waitForTimeout(800);
    const ig = await p.evaluate(() => document.querySelectorAll('#exMount .ex-pts li').length);
    if (ig !== 5) fail('beads', 'examen: ' + ig + ' points');
    await p.click('#exMount [data-exf="beatitudes"]'); await p.waitForTimeout(1500);
    const bt = await p.evaluate(() => [document.querySelector('#exMount .ex-text').textContent, document.querySelectorAll('#exMount textarea, #exMount input').length]);
    if (!/Blessed/.test(bt[0]) || bt[1]) fail('beads', 'beatitudes: ' + bt[0].slice(0, 60) + ' | inputs ' + bt[1]);
    if (!failures.some(f => f.startsWith('beads'))) console.log('  ok   beads');
    await p.close();
  }

  // Page actions (UX-07): one secondary button and a "⋯" menu above a reference page; the menu opens, holds Print and
  // Cite, and Escape closes it and gives focus back to its button. On an episode, Bookmark is in the menu.
  {
    const p = await page(browser, 'more-menu', PHONE);
    await p.goto(URL + '#ref-councils');
    await p.waitForTimeout(1500);
    const vis = await p.evaluate(() => [...document.querySelectorAll('#ref-councils .ed21-ptools > button, #ref-councils .ed21-ptools > .ed21-more > button')].filter(b => b.offsetParent).length);
    if (vis !== 2) fail('more-menu', vis + ' buttons above the content, expected Bookmark and ⋯');
    await p.click('#ref-councils .ed21-morebtn');
    const items = await p.evaluate(() => [...document.querySelectorAll('#ref-councils .ed21-moremenu:not([hidden]) .ed21-mi')].map(b => b.textContent.trim()));
    if (items.join('|') !== 'Print or save as PDF|Cite') fail('more-menu', 'menu items: ' + items.join('|'));
    await p.keyboard.press('Escape');
    const st = await p.evaluate(() => [document.activeElement.classList.contains('ed21-morebtn'), document.querySelector('#ref-councils .ed21-moremenu').hidden]);
    if (!st[0] || !st[1]) fail('more-menu', 'Escape: focus on ⋯ ' + st[0] + ', closed ' + st[1]);
    await p.goto(URL + '#iv-6'); await p.waitForTimeout(1500);
    const ep = await p.evaluate(() => [!!document.querySelector('#iv-6 .ed21-moremenu .ed21-mark'), [...document.querySelectorAll('#iv-6 .co-act > a, #iv-6 .co-act > button, #iv-6 .co-act > .docstrip > *')].filter(b => b.offsetParent).length]);
    if (!ep[0]) fail('more-menu', 'Bookmark is not in the episode menu');
    if (!failures.some(f => f.startsWith('more-menu'))) console.log('  ok   more-menu');
    await p.close();
  }

  // Start-up size (P1-10): the heavy reference pages are lazy, so the app starts with far fewer elements; keep it so
  {
    const p = await page(browser, 'start-size', PHONE);
    await p.goto(URL + '#home');
    await p.waitForTimeout(1500);
    const n = await p.evaluate(() => document.getElementsByTagName('*').length);
    if (n > 15000) fail('start-size', n + ' elements at start (was about 12,300 after P1-10; 28,000 before)');
    const lz = await p.evaluate(() => ['ref-texts', 'ref-people', 'ref-images'].map(id => HCCPages.lazy(id)));
    if (lz.some(x => !x)) fail('start-size', 'heavy reference pages are not lazy: ' + lz.join());
    await p.goto(URL + '#ref-texts'); await p.waitForTimeout(800);
    const t = await p.evaluate(() => { const q = document.querySelector('#libq'); if (!q) return -1; q.value = 'nicene'; q.dispatchEvent(new Event('input')); return [...document.querySelectorAll('#textlib details.doctext')].filter(d => !d.hidden).length; });
    if (!(t > 0)) fail('start-size', 'the texts library filter does not work on the lazy page (' + t + ')');
    if (!failures.some(f => f.startsWith('start-size'))) console.log('  ok   start-size (' + n + ' elements)');
    await p.close();
  }

  // Looks: Codex is the default; Lumen and Stillness change the tokens, survive a reload, and leave the theme alone
  {
    const p = await page(browser, 'looks', PHONE);
    await p.goto(URL + '#ref-settings');
    await p.waitForTimeout(1500);
    const tok = () => p.evaluate(() => [document.documentElement.getAttribute('data-look'), getComputedStyle(document.documentElement).getPropertyValue('--paper').trim(), document.documentElement.getAttribute('data-theme')]);
    const codex = await tok();
    if (codex[0] !== null) fail('looks', 'default look is ' + codex[0] + ', not Codex');
    const picks = await p.$$eval('#ref-settings [data-look-pick]', x => x.map(b => b.dataset.lookPick));
    if (picks.join() !== 'codex,lumen,stillness') fail('looks', 'Settings offers ' + picks.join());
    await p.click('#ref-settings [data-look-pick="lumen"]');
    const lumen = await tok();
    if (lumen[0] !== 'lumen' || lumen[1] === codex[1] || lumen[2] !== codex[2]) fail('looks', 'Lumen: ' + lumen.join(' '));
    await p.click('#ref-settings [data-look-pick="stillness"]');
    // a fresh start with the saved storage, rather than reload(): Chromium can drop file:// localStorage on a reload
    // under load, which made this check fail at random (the same cause as parallel3)
    const saved = await p.evaluate(() => Object.fromEntries(Object.keys(localStorage).map(k => [k, localStorage.getItem(k)])));
    const stored = Object.keys(saved).filter(k => /look/i.test(k)).map(k => k + '=' + saved[k]).join(' ');
    const ctx2 = await browser.newContext({ viewport: PHONE, hasTouch: true, isMobile: true });
    await ctx2.addInitScript(s => { for (const k in s) try { if (localStorage.getItem(k) === null) localStorage.setItem(k, s[k]); } catch (e) {} }, saved);
    const p2 = await ctx2.newPage();
    p2.on('pageerror', e => fail('looks', 'page error: ' + e.message.split('\n')[0]));
    await p2.goto(URL + '#ref-settings'); await p2.waitForTimeout(1200);
    const tok2 = () => p2.evaluate(() => [document.documentElement.getAttribute('data-look'), getComputedStyle(document.documentElement).getPropertyValue('--paper').trim(), document.documentElement.getAttribute('data-theme')]);
    const still = await tok2();
    if (still[0] !== 'stillness' || still[1] === lumen[1]) fail('looks', 'Stillness in a fresh start: ' + still.join(' ') + ' (stored: ' + stored + ')');
    await p2.click('#ref-settings [data-look-pick="codex"]');
    if ((await tok2())[0] !== null) fail('looks', 'Codex did not come back');
    await ctx2.close();
    if (!failures.some(f => f.startsWith('looks'))) console.log('  ok   looks');
    await p.close();
  }

  // Storage full: the reader is told, with a way to back up (BUG-12)
  {
    const p = await page(browser, 'storage-full', PHONE);
    await p.goto(URL + '#home');
    await p.waitForTimeout(1200);
    await p.evaluate(() => { try { localStorage.setItem('hcc.test.big', 'x'.repeat(12e6)); } catch (e) {} });
    await p.waitForTimeout(300);
    const t = await p.evaluate(() => { const x = document.querySelector('.hcc-toast.on'); return x ? x.textContent : ''; });
    if (!/storage .* is full/.test(t) || !/Back up now/.test(t)) fail('storage-full', 'no message when storage is full (' + t + ')');
    else console.log('  ok   storage-full');
    await p.close();
  }

  // Arabic Bible: right to left, and the text loads
  {
    const p = await page(browser, 'bible-arabic-text', PHONE);
    await p.goto(URL + '#bible~arb~JOH~3~16');
    await p.waitForTimeout(2000);
    const r = await p.evaluate(() => { const t = document.querySelector('#bible .bib-text'); return t ? [t.dir, t.lang, t.textContent] : null; });
    if (!r || r[0] !== 'rtl' || r[1] !== 'ar' || !/هكذا أحب ٱلله ٱلعالم/.test(r[2].replace(/[\u064B-\u0652\u0670]/g, ''))) fail('bible-arabic-text', 'John 3:16 (Van Dyck) did not render right to left');
    else console.log('  ok   bible-arabic-text');
    await p.close();
  }

  // Edition 25 reference pages: the calendar's Easter dates, heresy filters, the spread map, search filters, print
  {
    const p = await page(browser, 'edition25', PHONE);
    await p.goto(URL + '#ref-calendar');
    await p.waitForTimeout(1500);
    const e = await p.evaluate(() => [2025, 2026, 2027].map(y => { const w = HCCCalendar.easter(y), o = HCCCalendar.pascha(y); return (w.getMonth() + 1) + '/' + w.getDate() + ' ' + (o.getMonth() + 1) + '/' + o.getDate(); }).join(', '));
    if (e !== '4/20 4/20, 4/5 4/12, 3/28 5/2') fail('edition25', 'Easter / Pascha dates wrong: ' + e);
    await p.evaluate(() => { location.hash = 'ref-heresies'; });
    await p.waitForTimeout(800);
    await p.click('#ref-heresies [data-hth="christ"]');
    const vis = await p.$$eval('#ref-heresies .hx', x => x.filter(c => !c.hidden).length);
    if (vis < 5 || vis > 12) fail('edition25', 'heresy filter "Christ" shows ' + vis + ' entries');
    await p.evaluate(() => { location.hash = 'ref-spread'; });
    await p.waitForTimeout(800);
    await p.evaluate(() => { const r = document.querySelector('#spR'); r.value = 1000; r.dispatchEvent(new Event('input', { bubbles: true })); });
    const sp = await p.$$eval('#spDots .sp-pt.on', x => x.length);
    if (sp < 30 || sp > 45) fail('edition25', 'spread map shows ' + sp + ' places in AD 1000');
    await p.evaluate(() => { location.hash = 'iv-6'; });
    await p.waitForTimeout(1500);
    if (!(await p.$('#iv-6 .ed21-print'))) fail('edition25', 'no Print button on an episode');
    if (!(await p.$('#iv-6 .mw li'))) fail('edition25', 'no "Meanwhile in the world" strip on an episode');
    for (const term of ['Nicaea', 'Chalcedon', 'Luther']) {   // BUG-06/07: no duplicates, counts are pages, no run-on numbers
      await p.fill('#q', term);
      await p.waitForTimeout(800);
      const r = await p.$$eval('#results .sx-g[data-sxg]', gs => gs.map(g => {
        const rows = [...g.querySelectorAll('a[data-sx]')].map(a => a.querySelector('.rt').textContent + '|' + a.querySelector('.rs').textContent);
        const n = +((g.querySelector('.sx-h span') || {}).textContent || 0);
        return { g: g.dataset.sxg, rows, n };
      }));
      for (const g of r) {
        if (new Set(g.rows).size !== g.rows.length) fail('edition25', term + ': duplicate results in ' + g.g);
        if (g.n && g.n < g.rows.length) fail('edition25', term + ': count ' + g.n + ' is less than the ' + g.rows.length + ' rows shown in ' + g.g);
        if (g.rows.some(x => /\d{4}\d+ min/.test(x))) fail('edition25', term + ': run-together numbers in a snippet');
      }
      const ep = r.find(g => g.g === 'ep');
      if (ep && ep.n > 130) fail('edition25', term + ': ' + ep.n + ' episodes (more than exist)');
    }
    await p.fill('#q', 'Athanasius');
    await p.waitForTimeout(800);
    await p.click('#results [data-sxf="people"]');
    const groups = await p.$$eval('#results .sx-g', x => x.filter(g => getComputedStyle(g).display !== 'none').map(g => g.dataset.sxg).join(','));
    if (groups !== 'people') fail('edition25', 'search filter "People" shows ' + groups);
    if (!failures.some(f => f.startsWith('edition25'))) console.log('  ok   edition25');
    await p.close();
  }

  // Studies: import a study file, verses load, Default Bible changes the edition
  {
    const p = await page(browser, 'studies-import', PHONE);
    await p.goto(URL + '#studies');
    await p.waitForTimeout(1200);
    const fixture = path.join(__dirname, 'fixtures', 'study.json');
    const input = await p.$('input[type=file][data-st="import"]');
    if (!input) { fail('studies-import', 'the Import study files button is missing'); await p.close(); return finish(browser); }
    await input.setInputFiles(fixture);
    await p.waitForTimeout(400);
    if (!(await p.$('.hcc-ask [data-ask="1"]'))) fail('studies-import', 'no confirmation sheet before import');
    else await p.click('.hcc-ask [data-ask="1"]');
    await p.waitForTimeout(2500);
    const n = await p.$$eval('.st-it', x => x.length);
    if (n !== 3) fail('studies-import', 'expected 3 items after import, found ' + n);
    const re = await p.$$eval('.st-re .st-go', x => x.length), rby = await p.$$eval('.st-it.is-answered', x => x.length);
    if (re !== 1 || rby !== 1) fail('studies-import', 'answer link lost on import (answers ' + re + ', answered ' + rby + ')');
    await p.click('[data-view=threads]'); await p.waitForTimeout(300);
    if (await p.$$eval('.st-root .st-thread .st-tn', x => x.length) !== 1) fail('studies-import', 'Threads view does not nest the answer');
    await p.click('[data-view=cols]'); await p.waitForTimeout(300);
    const v = await p.$$eval('.st-it.t-verse .st-q', x => x.map(e => e.textContent));
    if (!v.length || /Loading/.test(v[0])) fail('studies-import', 'verse text did not load');
    // Change the default and re-open the study in the same page. (A reload is avoided on purpose: headless
    // Chromium can drop localStorage writes made just before reloading a file:// page.)
    const study = await p.evaluate(() => location.hash);
    await p.evaluate(() => { localStorage.setItem('hcc.bible.def', '"dra"'); location.hash = 'home'; });
    await p.waitForTimeout(500);
    await p.evaluate(h => { location.hash = h; }, study);
    await p.waitForTimeout(2500);
    const lab = await p.$$eval('.st-it.t-verse .st-head', x => x.map(e => e.textContent));
    if (!lab.length || !/DRA/.test(lab[0])) fail('studies-import', 'Default Bible (DRA) not applied: ' + lab.join(' | '));
    if (!failures.some(f => f.startsWith('studies-import'))) console.log('  ok   studies-import');
    await p.close();
  }

  // Studies: a zip of two studies imports both into a folder named after the zip; a study moves out of it
  {
    const p = await page(browser, 'studies-zip', PHONE);
    await p.goto(URL + '#studies');
    await p.waitForTimeout(1200);
    await (await p.$('input[type=file][data-st="import"]')).setInputFiles(path.join(__dirname, 'fixtures', 'studies.zip'));
    await p.waitForTimeout(800);
    if (!(await p.$('.hcc-ask [data-ask="1"]'))) fail('studies-zip', 'no confirmation sheet before import');
    else await p.click('.hcc-ask [data-ask="1"]');
    await p.waitForTimeout(800);
    const f = await p.$$eval('.st-fold', x => x.map(d => d.querySelector('summary').textContent + ':' + d.querySelectorAll('.st-list li').length));
    if (f.join() !== 'studies 2:2') fail('studies-zip', 'expected folder "studies" with 2 studies, found ' + f.join());
    await p.click('.st-fold .st-list a'); await p.waitForTimeout(800);
    await p.selectOption('#stFold', ''); await p.waitForTimeout(300);
    await p.evaluate(() => { location.hash = 'studies'; }); await p.waitForTimeout(800);
    const g = await p.$$eval('.st-fold summary', x => x.map(e => e.textContent));
    if (g.join() !== 'studies 1') fail('studies-zip', 'moving a study out of its folder failed: ' + g.join());
    if (!failures.some(x => x.startsWith('studies-zip'))) console.log('  ok   studies-zip');
    await p.close();
  }

  // Studies: the same zip twice adds nothing; find, select, share a folder as a ZIP; a new folder is named in the app's sheet
  {
    const p = await page(browser, 'studies-list', PHONE);
    await p.goto(URL + '#studies');
    await p.waitForTimeout(1200);
    const zip = path.join(__dirname, 'fixtures', 'studies.zip');
    const imp = async () => { await (await p.$('input[type=file][data-st="import"]')).setInputFiles(zip); await p.waitForTimeout(800); };
    await imp(); await p.click('.hcc-ask [data-ask="1"]'); await p.waitForTimeout(800);
    const n1 = await p.evaluate(() => JSON.parse(localStorage.getItem('hcc.studies')).list.length);
    await imp();
    if (await p.$('.hcc-ask')) fail('studies-list', 'asked to import studies that are already here');
    const n2 = await p.evaluate(() => JSON.parse(localStorage.getItem('hcc.studies')).list.length);
    if (n2 !== n1) fail('studies-list', 're-importing the same zip added studies: ' + n1 + ' then ' + n2);
    await p.fill('#stFind', 'second'); await p.waitForTimeout(200);
    const shown = await p.$$eval('.st-list strong', x => x.map(e => e.textContent));
    if (shown.join() !== 'Second fixture') fail('studies-list', 'find "second" shows ' + shown.join(' | '));
    await p.fill('#stFind', 'zzzz-nothing'); await p.waitForTimeout(200);
    if (!(await p.$('[data-st="clearfind"]'))) fail('studies-list', 'no "Show all" when nothing matches');
    await p.click('[data-st="clearfind"]'); await p.waitForTimeout(200);
    await p.click('[data-st="select"]'); await p.waitForTimeout(200);
    await p.click('[data-st="selall"]'); await p.waitForTimeout(200);
    if (await p.$$eval('[data-pick]:checked', x => x.length) !== n2) fail('studies-list', 'Select all did not select every study');
    const [dl] = await Promise.all([p.waitForEvent('download', {timeout: 5000}).catch(() => null), p.click('[data-st="selzip"]')]);
    if (!dl || !/\.zip$/.test(dl.suggestedFilename())) fail('studies-list', 'Share as a ZIP gave no zip');
    await p.click('[data-st="select"]'); await p.waitForTimeout(200);
    await p.click('[data-st="newfold"]'); await p.waitForTimeout(200);
    if (!(await p.$('.hcc-ask #hccAskI'))) fail('studies-list', 'New folder does not ask in the app sheet');
    else { await p.fill('#hccAskI', 'Kept'); await p.keyboard.press('Enter'); await p.waitForTimeout(300); }
    const folds = await p.$$eval('.st-fold summary', x => x.map(e => e.textContent));
    if (!folds.some(x => x.startsWith('Kept'))) fail('studies-list', 'new folder missing: ' + folds.join());
    await p.click('.st-fold .st-list a'); await p.waitForTimeout(600);
    if (!(await p.$('.st-bal'))) fail('studies-list', 'no balance line in a study');
    if (!failures.some(x => x.startsWith('studies-list'))) console.log('  ok   studies-list');
    await p.close();
  }

  // Studies: the newer kinds of evidence (council, church teaching, prayer, early text) can be added and exported
  {
    const p = await page(browser, 'studies-kinds', DESK);
    await p.goto(URL + '#studies');
    await p.waitForTimeout(1200);
    await p.click('[data-st="new"]'); await p.waitForTimeout(800);
    const add = async (kind, pick) => {
      await p.click('[data-st="add"][data-i="0"]'); await p.waitForTimeout(400);
      await p.click('[data-ty="' + kind + '"]'); await p.waitForTimeout(400);
      await pick(); await p.waitForTimeout(300);
      await p.click('[data-dok]'); await p.waitForTimeout(500);
      const err = await p.$('.ed21-err.top'); if (err) { fail('studies-kinds', kind + ': ' + await err.textContent()); await p.click('[data-dx]'); }
    };
    const second = async sel => { await p.selectOption(sel, {index: 1}); await p.dispatchEvent(sel, 'change'); };
    await add('council', () => second('#ed21f-council'));
    await add('teach', () => second('#ed21f-tt'));
    await add('prayer', () => second('#ed21f-pid'));
    await add('text', async () => { await p.waitForSelector('#ed21f-tw option[value]:not([value=""])', {timeout: 8000}).catch(() => {}); await second('#ed21f-tw'); await p.waitForTimeout(200); await second('#ed21f-tn'); });
    const kinds = await p.$$eval('.st-it', x => x.map(e => e.className.match(/\bt-(\w+)/)[1]));
    if (kinds.join() !== 'council,teach,prayer,text') fail('studies-kinds', 'items are ' + kinds.join());
    const empty = await p.$$eval('.st-it .st-head', x => x.filter(e => !e.textContent.trim()).length);
    if (empty) fail('studies-kinds', empty + ' item(s) without a heading');
    const [dl] = await Promise.all([p.waitForEvent('download', {timeout: 5000}).catch(() => null), p.click('[data-st="md"]')]);
    if (!dl) fail('studies-kinds', 'no Markdown export');
    // the argument map: one box per item, a curve per answer; a box opens the item
    await p.click('[data-st="answer"]'); await p.waitForTimeout(400);
    await p.fill('[data-f="text"]', 'A reply'); await p.click('[data-dok]'); await p.waitForTimeout(500);
    await p.click('[data-view="map"]'); await p.waitForTimeout(300);
    const boxes = await p.$$eval('.am-n', x => x.length), curves = await p.$$eval('.am-e', x => x.length);
    if (boxes !== 5 || curves !== 1) fail('studies-kinds', 'map has ' + boxes + ' boxes and ' + curves + ' curves (expected 5 and 1)');
    await p.focus('.am-n'); await p.keyboard.press('Enter'); await p.waitForTimeout(500);
    if (!(await p.$('[data-view="cols"][aria-checked="true"]'))) fail('studies-kinds', 'a map box does not open the item');
    if (!failures.some(x => x.startsWith('studies-kinds'))) console.log('  ok   studies-kinds');
    await p.close();
  }

  // Studies: a hostile study file runs no script and makes no javascript: link (BUG-01, BUG-02)
  {
    const p = await page(browser, 'studies-xss', PHONE);
    await p.goto(URL + '#studies');
    await p.waitForTimeout(1200);
    await (await p.$('input[type=file][data-st="import"]')).setInputFiles(path.join(__dirname, 'fixtures', 'evil.study.json'));
    await p.waitForTimeout(400);
    const ask = await p.$('.hcc-ask [data-ask="1"]');
    if (ask) await ask.click();
    await p.waitForTimeout(1500);
    const pwn = await p.evaluate(() => [window.__pwn0, window.__pwn1, window.__pwn2, window.__pwn3].filter(Boolean).length);
    if (pwn) fail('studies-xss', pwn + ' injected script(s) ran');
    const js = await p.$$eval('a[href]', x => x.filter(a => /^javascript:/i.test(a.getAttribute('href'))).length);
    if (js) fail('studies-xss', js + ' javascript: link(s) rendered');
    if (await p.$$eval('.st-it', x => x.length) !== 3) fail('studies-xss', 'the three items were not kept as safe notes');
    if (!failures.some(f => f.startsWith('studies-xss'))) console.log('  ok   studies-xss');
    await p.close();
  }

  // Early Christian texts: catalogue, a deep link to a section, scripture links
  {
    const p = await page(browser, 'fathers', PHONE);
    await p.goto(URL + '#ref-fathers');
    await p.waitForTimeout(1500);
    const n = await p.$$eval('#ref-fathers .ed21-rows li', x => x.length);
    // 18 works, plus Eusebius and the Confessions (one row each for their books), Athanasius (2), Tertullian, Benedict, Egeria
    if (n !== 25) fail('fathers', 'expected 25 rows in the catalogue, found ' + n);
    await p.evaluate(() => { location.hash = 'ref-fathers~iren-ah3~3~2'; });
    await p.waitForTimeout(1500);
    const here = await p.$eval('.ft-here', x => x.textContent).catch(() => '');
    if (!/every Church should agree with this Church/.test(here)) fail('fathers', 'Irenaeus 3.3.2 did not open at its section');
    if (await p.$$eval('#ft-3 [data-sref]', x => x.length) < 1) fail('fathers', 'no scripture links in Irenaeus 3.3');
    if (!(await p.$('#ft-3 .au-box'))) fail('fathers', 'no authenticity note on Irenaeus 3.3');
    const m = await p.evaluate(() => [HCCAuth.match('Ignatius of Antioch', 'Letter to the Smyrnaeans 8'), HCCAuth.match('Ignatius', 'Epistle to the Tarsians'), HCCAuth.match('Augustine', 'Sermon 131')].join(','));
    if (m !== 'ign7,ignlong,') fail('fathers', 'authenticity matcher returned ' + m);
    await p.evaluate(() => { location.hash = 'ref-fathers~ign-rom~0'; });
    await p.waitForTimeout(1500);
    await p.click('[data-ft=orig]'); await p.waitForTimeout(1200);
    const gk = await p.$eval('#ft-0 .ft-o', x => x.textContent).catch(() => '');
    if (!/προκαθημένη τῆς ἀγάπης/.test(gk)) fail('fathers', 'Greek of Romans greeting not shown');
    await p.click('[data-ft=orig]'); await p.waitForTimeout(300);
    if (!failures.some(f => f.startsWith('fathers'))) console.log('  ok   fathers');
    await p.close();
  }

  // Quote cards carry the edition, and long quotes are marked abridged
  {
    const p = await page(browser, 'cards', PHONE);
    await p.goto(URL + '#home');
    await p.waitForTimeout(1500);
    const r = await p.evaluate(() => {
      HCCShareCard('In the beginning God created the heaven and the earth.', 'Genesis 1:1 (KJV)', '');
      const a = !document.querySelector('.cardprev.ed25').hidden && document.querySelector('.ed25-cut').hidden;
      HCCCard({q: 'word '.repeat(400), by: 'Test', sub: '', src: 'Test edition'});
      const b = !document.querySelector('.ed25-cut').hidden;
      return a && b;
    });
    if (!r) fail('cards', 'card preview or abridged notice did not behave as expected');
    else console.log('  ok   cards');
    await p.close();
  }

  // Fathers on this verse: Matthew 16:18 has 7 excerpts in the bundled commentary
  {
    const p = await page(browser, 'fathers-count', PHONE);
    await p.goto(URL + '#bible~kjv~MAT~16~18');
    await p.waitForTimeout(2500);
    const n = await p.$eval('#bibView .bv[data-v="18"] .fv', x => x.textContent).catch(() => '');
    if (n !== '7') fail('fathers-count', 'expected 7 on Matthew 16:18, found "' + n + '"');
    const lab = await p.$eval('#bibView .bv[data-v="18"] .fv', x => x.getAttribute('aria-label') || '').catch(() => '');
    if (!/7/.test(lab)) fail('fathers-count', 'the count badge has no spoken label');
    // John 1:1: every excerpt carries its authenticity, and the pseudonymous letter is listed last under its own name (INT-01)
    await p.goto(URL + '#bible~kjv~JOH~1~1~comm');
    await p.waitForTimeout(3000);
    const fa = await p.$$eval('.fa', x => x.map(f => [f.querySelector('.fa-h b').textContent, (f.querySelector('.fa-au') || {}).textContent || '']));
    if (!fa.length) fail('fathers-count', 'no commentary on John 1:1');
    else {
      if (fa.some(x => !x[1])) fail('fathers-count', 'an excerpt on John 1:1 has no authenticity label');
      const last = fa[fa.length - 1];
      if (last[0] !== 'Pseudo-Ignatius' || !/Pseudonymous/.test(last[1])) fail('fathers-count', 'John 1:1: expected Pseudo-Ignatius, Pseudonymous, last; got ' + JSON.stringify(fa));
      if (fa.some(x => x[0] === 'Ignatius of Antioch')) fail('fathers-count', 'John 1:1 still shows a pseudonymous letter as Ignatius of Antioch');
    }
    if (!failures.some(f => f.startsWith('fathers-count'))) console.log('  ok   fathers-count');
    await p.close();
  }

  // The deuterocanon in the New Testament: 10 visible parallels and a marker on Hebrews 1:3
  {
    const p = await page(browser, 'dcnt', PHONE);
    await p.goto(URL + '#bible-dcnt');
    await p.waitForTimeout(2500);
    const n = await p.$$eval('.dc-pair', x => x.filter(e => e.offsetHeight > 0).length);
    if (n !== 10) fail('dcnt', 'expected 10 visible parallels, found ' + n);
    await p.goto(URL + '#bible~kjv~HEB~1~3');
    await p.waitForTimeout(2500);
    const m = await p.$$eval('#bibView .dcm', x => x.map(b => b.textContent).join('|'));
    if (!/Wisdom 7:25/.test(m)) fail('dcnt', 'no Wisdom marker on Hebrews 1:3 (' + m + ')');
    if (!failures.some(f => f.startsWith('dcnt'))) console.log('  ok   dcnt');
    await p.close();
  }

  // How doctrines developed: three doctrines, the Eucharist tab has 10 witnesses
  {
    const p = await page(browser, 'doctrines', PHONE);
    await p.goto(URL + '#ref-doctrines~eucharist');
    await p.waitForTimeout(2500);
    const tabs = await p.$$eval('[data-dt]', x => x.length), n = await p.$$eval('.dt-it', x => x.length);
    if (tabs !== 3 || n !== 10) fail('doctrines', 'expected 3 doctrines and 10 Eucharist witnesses, found ' + tabs + ' and ' + n);
    else console.log('  ok   doctrines');
    await p.close();
  }

  // Ready-made studies: ten offered; adding one creates a study with its verses loaded
  {
    const p = await page(browser, 'ready-studies', PHONE);
    await p.goto(URL + '#studies');
    await p.waitForTimeout(1200);
    await p.click('[data-st=ready]'); await p.waitForTimeout(1200);
    const n = await p.$$eval('[data-ready]', x => x.length);
    if (n !== 10) fail('ready-studies', 'expected 10 ready-made studies, found ' + n);
    else {
      await p.click('[data-ready="0"]'); await p.waitForTimeout(2500);
      const r = await p.evaluate(() => [document.querySelectorAll('.st-it').length, [...document.querySelectorAll('.st-it.t-verse .st-q')].filter(e => !/Loading/.test(e.textContent)).length]);
      if (r[0] !== 14 || r[1] !== 6) fail('ready-studies', 'papacy study: expected 14 items and 6 loaded verses, found ' + r.join(' and '));
      else console.log('  ok   ready-studies');
    }
    await p.close();
  }

  // Settings: exactly one Default Bible section listing every edition
  {
    const p = await page(browser, 'settings-default-bible', PHONE);
    await p.goto(URL + '#ref-settings');
    await p.waitForTimeout(1500);
    const secs = await p.$$eval('#ref-settings .set-sec h3', h => h.filter(x => x.textContent === 'Default Bible').length);
    const opts = await p.$$eval('#setDefEd option', o => o.length);
    if (secs !== 1) fail('settings-default-bible', 'expected one Default Bible section, found ' + secs);
    if (opts < 10) fail('settings-default-bible', 'expected at least 10 options, found ' + opts);
    if (secs === 1 && opts >= 10) console.log('  ok   settings-default-bible');
    await p.close();
  }

  // a Bible reference typed in the search bar opens that verse
  {
    const p = await page(browser, 'search-bible-ref', DESK);
    await p.goto(URL + '#home');
    await p.waitForTimeout(1500);
    await p.focus('#q');
    await p.type('#q', 'John 3:36');
    await p.keyboard.press('Enter');
    await p.waitForTimeout(1500);
    const r = await p.evaluate(() => ({ hash: location.hash, st: window.HCCBible && HCCBible.state(), hl: (document.querySelector('#bible .bv.hl') || {}).dataset }));
    if (!/^#bible(~|$)/.test(r.hash) || !r.st || r.st.b !== 'JOH' || r.st.c !== 3 || !r.hl || r.hl.v !== '36') fail('search-bible-ref', 'expected John 3:36, got ' + JSON.stringify(r));
    else console.log('  ok   search-bible-ref');
    await p.close();
  }

  // the Prayers page: themes filter the list, Bible prayers load their text
  {
    const p = await page(browser, 'prayers', PHONE);
    await p.goto(URL + '#prayers');
    await p.waitForTimeout(1500);
    const themes = await p.$$eval('#prayers .pr-th', b => b.length);
    await p.click('#prayers .pr-th[data-prth="night"]');
    await p.waitForTimeout(400);
    const night = await p.$$eval('#prResults .pr-card', d => d.length);
    await p.click('#prResults [data-pid="ps-4-8"] summary');
    await p.waitForTimeout(1500);
    const verse = await p.$eval('#prResults [data-pid="ps-4-8"] .pr-text', e => e.textContent);
    if (themes < 20 || night < 10 || !/peace/i.test(verse)) fail('prayers', 'themes ' + themes + ', night prayers ' + night + ', Psalm 4:8 "' + verse.slice(0, 60) + '"');
    else console.log('  ok   prayers');
    await p.close();
  }

  // Prayers of your own: the form checks its fields, the prayer is listed under Mine, found by its theme,
  // edited, kept in storage, and the [ ] page keys do nothing while "Pray slowly" is open
  {
    const p = await page(browser, 'prayers-own', PHONE);
    await p.goto(URL + '#prayers');
    await p.waitForTimeout(1500);
    await p.click('#prayers [data-prw="new"]');
    await p.click('#prWrite button[type="submit"]');
    const errs = await p.evaluate(() => !document.getElementById('prwTe').hidden && !document.getElementById('prwXe').hidden);
    await p.fill('#prwT', 'For my <family>');
    await p.fill('#prwX', 'Lord, keep them safe.\n\nAmen.');
    await p.check('#prWrite .pr-wth input[value="family"]');
    await p.click('#prWrite button[type="submit"]');
    await p.waitForTimeout(400);
    const mine = await p.evaluate(() => ({ tab: document.querySelector('[data-prtab="mine"]').textContent, title: (document.querySelector('#prResults .pr-t') || {}).textContent }));
    await p.click('#prResults [data-pra="edit"]');
    await p.fill('#prwT', 'For my family');
    await p.click('#prWrite button[type="submit"]');
    await p.waitForTimeout(300);
    await p.click('#prayers .pr-th[data-prth="family"]');
    await p.waitForTimeout(300);
    const inTheme = await p.$$eval('#prResults .pr-t', t => t.some(x => x.textContent === 'For my family'));
    const stored = await p.evaluate(() => JSON.parse(localStorage.getItem('hcc.prayers.own') || '[]'));
    const card = '#prResults .pr-card:has(.pr-t:text-is("For my family"))';
    if (!(await p.$eval(card, d => d.open))) await p.click(card + ' summary');
    await p.click(card + ' [data-pra="slow"]');
    await p.keyboard.press(']');
    await p.waitForTimeout(300);
    const stayed = await p.evaluate(() => location.hash);
    if (!errs || mine.tab !== 'Mine · 1' || mine.title !== 'For my <family>' || !inTheme || stored.length !== 1 || stored[0].t !== 'For my family' || stayed !== '#prayers')
      fail('prayers-own', JSON.stringify({ errs, mine, inTheme, stored: stored.map(s => s.t), stayed }));
    else console.log('  ok   prayers-own');
    await p.close();
  }

  // Library: the index of sections scrolls to the section (the router used to send it back to the top)
  {
    const p = await page(browser, 'library-index', PHONE);
    await p.goto(URL + '#library');
    await p.waitForTimeout(1500);
    const n = await p.$$eval('#library .hn-lidx a', a => a.length);
    await p.click('#library .hn-lidx a >> nth=4');
    await p.waitForTimeout(1200);
    const r = await p.evaluate(() => { const a = document.querySelectorAll('#library .hn-lidx a')[4], s = a && document.getElementById(a.dataset.to); return { y: scrollY, top: s ? Math.round(s.getBoundingClientRect().top) : -1, cur: a && a.getAttribute('aria-current') }; });
    if (n < 5 || r.y < 200 || r.top < 0 || r.top > 300 || r.cur !== 'true') fail('library-index', JSON.stringify(Object.assign({ n }, r)));
    else console.log('  ok   library-index');
    await p.close();
  }

  // Bible tools: lexicon, the Fathers on a passage, parallel passages
  {
    const p = await page(browser, 'bible-tools', DESK);
    await p.goto(URL + '#bible~web~JOH~1~1');
    await p.waitForTimeout(2000);
    await p.evaluate(() => HCCBible.lexicon('shalom'));
    await p.waitForTimeout(3000);
    const lex = await p.$$eval('#bibView .lx-res li', l => l.length);
    await p.evaluate(() => { HCCBibleX.st.fq = 'John 1'; HCCBibleX.tool('fathers'); });
    await p.waitForTimeout(2500);
    const fa = await p.$$eval('#bibView .fp-sec .fa', l => l.length);
    await p.evaluate(() => { HCCBibleX.st.pi = 0; HCCBibleX.tool('parallels'); });
    await p.waitForTimeout(2000);
    const cols = await p.$$eval('#plCols .hg-col p sup', l => l.length);
    if (lex < 1 || fa < 20 || cols < 10) fail('bible-tools', 'lexicon ' + lex + ', Fathers ' + fa + ', parallel verses ' + cols);
    else console.log('  ok   bible-tools');
    await p.close();
  }

  // Today's path (js/today.js): three steps for the day; a step opens its page and is ticked for today
  {
    const p = await page(browser, 'today-path', PHONE);
    await p.goto(URL + '#home'); await p.waitForTimeout(2500);
    const n = await p.$$eval('.tp-card .tp-step', x => x.length);
    if (n !== 3) fail('today-path', 'Today\'s path has ' + n + ' steps (want 3)');
    else {
      await p.click('.tp-step >> nth=1'); await p.waitForTimeout(800);
      if (await p.evaluate(() => location.hash) !== '#prayers') fail('today-path', 'the Pray step does not open #prayers');
      await p.evaluate(() => { location.hash = 'home'; }); await p.waitForTimeout(800);
      if (!(await p.$('.tp-step.tp-ok'))) fail('today-path', 'the Pray step is not ticked');
    }
    if (!failures.some(f => f.startsWith('today-path'))) console.log('  ok   today-path');
    await p.close();
  }

  // Native feel (js/native-feel.js): an edge swipe goes back in the iPhone home-screen app; the screen stays on at the
  // prayer beads and is let go elsewhere; the bar colour follows the theme
  {
    const p = await page(browser, 'native-feel', PHONE);
    await p.addInitScript(() => {
      document.documentElement.classList.add('nf-edge');
      window.__wl = {req: 0, rel: 0};
      Object.defineProperty(navigator, 'wakeLock', {configurable: true, value: {request: () => { __wl.req++; const t = new EventTarget(); t.release = () => { __wl.rel++; t.dispatchEvent(new Event('release')); return Promise.resolve(); }; return Promise.resolve(t); }}});
    });
    await p.goto(URL + '#home'); await p.waitForTimeout(1500);
    await p.evaluate(() => { location.hash = 'iv-6'; }); await p.waitForTimeout(1200);
    await p.evaluate(() => {
      const m = document.querySelector('main'), T = (x) => new Touch({identifier: 1, target: m, clientX: x, clientY: 400});
      const fire = (type, x) => m.dispatchEvent(new TouchEvent(type, {bubbles: true, cancelable: true, touches: type === 'touchend' ? [] : [T(x)], changedTouches: [T(x)]}));
      fire('touchstart', 8); for (const x of [30, 90, 160, 240]) fire('touchmove', x); fire('touchend', 240);
    });
    await p.waitForTimeout(900);
    const back = await p.evaluate(() => location.hash);
    if (back !== '#home') fail('native-feel', 'an edge swipe on an episode went to ' + back + ' (want #home)');
    await p.evaluate(() => { location.hash = 'ref-counter'; }); await p.waitForTimeout(800);
    const on = await p.evaluate(() => HCCNativeFeel.awake());
    await p.evaluate(() => { location.hash = 'library'; }); await p.waitForTimeout(800);
    const wl = await p.evaluate(() => [HCCNativeFeel.awake(), __wl.req, __wl.rel]);
    if (!on || wl[0] || wl[1] !== 1 || wl[2] !== 1) fail('native-feel', 'screen lock at the beads ' + on + ', after leaving ' + wl[0] + ', asked ' + wl[1] + ', let go ' + wl[2]);
    const tint = await p.evaluate(async () => {
      const r = document.documentElement, m = () => document.querySelector('meta[name="theme-color"]').content;
      r.setAttribute('data-theme', 'dark'); await new Promise(f => setTimeout(f, 50)); const a = m();
      r.setAttribute('data-theme', 'light'); await new Promise(f => setTimeout(f, 50)); const b = m();
      return [a, b, getComputedStyle(r).getPropertyValue('--paper').trim()];
    });
    if (tint[0] === tint[1] || tint[1] !== tint[2]) fail('native-feel', 'bar colour ' + tint.join(' / '));
    if (!failures.some(f => f.startsWith('native-feel'))) console.log('  ok   native-feel');
    await p.close();
  }

  await finish(browser);
})().catch(e => { console.error(e); process.exit(1); });
