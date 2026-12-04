// Lazy pages (js/pages-lazy.js) must not change any page. Builds the page twice, with lazy pages and with every page
// as plain HTML (HCC_EAGER=1), opens every page in both, and compares what each page holds once the scripts have run.
//   node tests/lazy_pages.js
// Needs Playwright (npm install playwright). Pages whose content depends on the moment (the home page's carousel,
// "today" widgets) are compared after the same steps in both, so they should still match.
const { chromium } = require('playwright');
const { execFileSync } = require('child_process');
const fs = require('fs'), os = require('os'), path = require('path');
const ROOT = path.join(__dirname, '..');
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'hcc-lazy-'));
// both builds live in site/ so that images and the Bible library load the same way
const LAZY = path.join(ROOT, 'site', '_lazy_test.html'), EAGER = path.join(ROOT, 'site', '_eager_test.html');
execFileSync('python3', [path.join(ROOT, 'scripts', 'build_site.py'), LAZY], { stdio: 'ignore' });
execFileSync('python3', [path.join(ROOT, 'scripts', 'build_site.py'), EAGER], { stdio: 'ignore', env: Object.assign({}, process.env, { HCC_EAGER: '1' }) });

function norm(h) {
  // left out: what changes from one moment to the next (times, generated ids, image loading and parallax)
  h = h.replace(/ data-chsun="\d+"/g, '').replace(/studies~[a-z0-9]+/g, 'studies~ID').replace(/ style="--py:[^"]*"/g, '').replace(/ loading="(lazy|eager)"/g, '');
  return h.replace(/\s(aria-current|aria-pressed|aria-expanded|tabindex)="[^"]*"/g, '')
          .replace(/ class="([^"]*)"/g, (m, c) => ' class="' + c.split(/\s+/).filter(x => x && !/^(active|on|in|seen|vis|shown|ok|here)$/.test(x)).sort().join(' ') + '"')
          .replace(/ class=""/g, '').replace(/\s+/g, ' ');
}
async function collect(file, ids, wait) {
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: 1280, height: 900 } });
  await p.addInitScript(() => { try { localStorage.setItem('hcc.onb', '1'); localStorage.setItem('hcc.ia2', 'true'); } catch (e) {} });
  const errors = []; p.on('pageerror', e => errors.push(e.message));
  await p.goto('file://' + file + '#home'); await p.waitForTimeout(1500);
  if (!ids) ids = await p.$$eval('main > article', as => as.map(a => a.id));
  const out = {};
  for (const id of ids) {
    await p.evaluate(i => { location.hash = i; }, id); await p.waitForTimeout(wait || 700);
    out[id] = await p.evaluate(i => { const a = document.getElementById(i); return a ? a.outerHTML : ''; }, id);
  }
  await b.close(); return { ids, out, errors };
}
(async () => {
  const e = await collect(EAGER), l = await collect(LAZY, e.ids);
  const EAGER2 = EAGER, LAZY2 = LAZY;
  let diff = e.ids.filter(id => norm(e.out[id]) !== norm(l.out[id]));
  if (diff.length && diff.length < 20) {
    // a heavy page before it can leave scripts still working: look again, alone and with more time
    for (const id of diff) {
      const e2 = await collect(EAGER2, ['home', id], 2500), l2 = await collect(LAZY2, ['home', id], 2500);
      if (norm(e2.out[id]) === norm(l2.out[id])) { e.out[id] = l.out[id] = ''; }
      else { e.out[id] = e2.out[id]; l.out[id] = l2.out[id]; }
    }
    diff = diff.filter(id => norm(e.out[id]) !== norm(l.out[id]));
  }
  fs.rmSync(LAZY, { force: true }); fs.rmSync(EAGER, { force: true }); fs.rmSync(tmp, { recursive: true, force: true });
  if (l.errors.length) { console.log('script errors with lazy pages:\n  ' + l.errors.join('\n  ')); }
  if (diff.length) {
    console.log(diff.length + ' page(s) differ with lazy pages: ' + diff.join(', '));
    for (const id of diff.slice(0, process.env.ALL ? 99 : 1)) {
      const a = norm(e.out[id]), b = norm(l.out[id]); let i = 0; while (i < a.length && a[i] === b[i]) i++;
      console.log('first difference in ' + id + ':\n  eager: …' + a.slice(Math.max(0, i - 120), i + 200) + '\n  lazy:  …' + b.slice(Math.max(0, i - 120), i + 200));
    }
  }
  if (diff.length || l.errors.length > e.errors.length) process.exit(1);
  console.log('ok   lazy pages: all ' + e.ids.length + ' pages are the same as without them');
})();
