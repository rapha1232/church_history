// The Android app's move to https://appassets.androidplatform.net/ (android/src/org/hcc/history/Migrate.kt):
// android/assets/migrate.html copies the reader's data out of the old origin, and js/head/migrate-in.js puts it back on
// the new one before any other script runs. The app's bridge (HCCApp) is played by a stand-in that keeps the files.
// Run: python3 scripts/build_site.py && node tests/android_migrate.js
const { chromium } = require('playwright');
const fs = require('fs'), path = require('path');
const R = path.join(__dirname, '..');
const OLD = 'https://old.test/', NEW = 'https://appassets.androidplatform.net/assets/';
const type = f => /\.html$/.test(f) ? 'text/html' : /\.js$/.test(f) ? 'application/javascript' : /\.css$/.test(f) ? 'text/css' : /\.json$/.test(f) ? 'application/json' : 'application/octet-stream';

// the app's bridge: the test carries its files from one page to the other
const BRIDGE = files => `(() => {
  const F = ${JSON.stringify(files)}, log = window.__mig = {done: 0, failed: 0, files: F};
  window.HCCApp = {
    migrateBegin(){ for (const k in F) delete F[k]; },
    migratePut(n, j){ F[n] = j; return true; },
    migrateDone(){ log.done++; }, migrateFailed(){ log.failed++; },
    migrateNames(){ return JSON.stringify(Object.keys(F).sort()); },
    migrateGet(n){ return F[n] || ''; }, migrateDrop(n){ delete F[n]; },
  };
})();`;

const ED = {id: 'myed', books: {GEN: [[1, [[1, 'In the beginning']]]]}};
let fail = 0;
const ok = (c, m) => { console.log((c ? 'ok   ' : 'FAIL ') + m); if (!c) fail++; };

(async () => {
  const b = await chromium.launch();
  const ctx = await b.newContext();
  await ctx.route('**/*', r => {
    const u = r.request().url();
    const f = u.startsWith(OLD) ? path.join(R, 'android/assets', u.slice(OLD.length).split(/[?#]/)[0] || 'migrate.html')
      : u.startsWith(NEW) ? path.join(R, 'site', u.slice(NEW.length).split(/[?#]/)[0]) : null;
    if (!f) return r.abort();
    if (!fs.existsSync(f)) return r.fulfill({status: 404, body: ''});
    r.fulfill({status: 200, contentType: type(f), body: fs.readFileSync(f)});
  });

  // 1. the old origin: some reading progress, a setting, and one Bible edition added from a file
  const p = await ctx.newPage();
  await p.addInitScript(BRIDGE({}));
  await p.goto(OLD + 'migrate.html?seed');
  await p.evaluate(ed => new Promise(ok => {
    localStorage.clear();
    localStorage.setItem('hcc.notes', '{"x":"my note"}'); localStorage.setItem('theme', 'light');
    localStorage.setItem('hcc.useds', JSON.stringify([{id: ed.id, books: [['GEN', 50, 'Genesis']]}]));
    const r = indexedDB.open('hcc-editions', 1);
    r.onupgradeneeded = () => r.result.createObjectStore('eds');
    r.onsuccess = () => { const t = r.result.transaction('eds', 'readwrite'); t.objectStore('eds').put(ed, ed.id); t.oncomplete = () => { r.result.close(); ok(); }; };
  }), ED);
  await p.goto(OLD + 'migrate.html');
  await p.waitForFunction(() => window.__mig.done || window.__mig.failed);
  const out = await p.evaluate(() => window.__mig);
  ok(out.done === 1 && !out.failed, 'migrate.html finished');
  ok(JSON.parse(out.files['ls.json'] || '{}')['hcc.notes'] === '{"x":"my note"}', 'localStorage copied');
  ok(JSON.parse(out.files['ed-0.json'] || '{}').id === 'myed', 'Bible edition copied');
  ok(await p.evaluate(() => localStorage.getItem('hcc.notes')) === '{"x":"my note"}', 'old origin left as it was');

  // 2. the new origin: one key already there must be kept
  const q = await ctx.newPage();
  await q.addInitScript(BRIDGE(out.files));
  await q.addInitScript(() => { if (!sessionStorage.getItem('seeded')) { sessionStorage.setItem('seeded', 1); localStorage.setItem('theme', 'dark'); } });
  await q.goto(NEW + 'index.html');
  await q.waitForFunction(() => !Object.keys(window.__mig.files).length, null, {timeout: 15000}).catch(() => {});
  const got = await q.evaluate(() => new Promise(ok => {
    const r = indexedDB.open('hcc-editions', 1);
    r.onsuccess = () => { const g = r.result.transaction('eds').objectStore('eds').get('myed'); g.onsuccess = () => ok({
      notes: localStorage.getItem('hcc.notes'), theme: localStorage.getItem('theme'), ed: g.result && g.result.books.GEN[0][1][0][1],
      left: Object.keys(window.__mig.files), useds: !!window.HCCUserEd && window.HCCUserEd.owns('myed') }); };
  }));
  ok(got.notes === '{"x":"my note"}', 'notes arrive on the new origin');
  ok(got.theme === 'dark', 'a key already on the new origin is kept');
  ok(got.ed === 'In the beginning', 'Bible edition arrives in IndexedDB');
  ok(got.useds, 'the page sees the added edition on its first start');
  ok(!got.left.length, 'copied files are deleted once stored');
  await b.close();
  process.exit(fail ? 1 : 0);
})();
