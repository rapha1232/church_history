// Screenshot tests: the home page, an episode and the Bible in the three themes, compared with the pictures in
// tests/visual/. Catches changes to the look that the smoke and accessibility tests cannot see.
//   python3 scripts/build_site.py && node tests/visual.js            compare
//   python3 scripts/build_site.py && UPDATE=1 node tests/visual.js   make new reference pictures after a deliberate change
// The clock is fixed (15 June 2026, 10:00) and advanced by hand, motion is reduced and the fonts are the bundled ones
// (android/assets/fonts), so the pictures do not depend on the day, timers or the network. Pictures are JPEG (quality 85) to keep the repository small. A picture passes when no
// more than LIMIT of its pixels differ noticeably; on failure the new picture and a map of the differences are written
// to tests/visual/_out/ (not committed).
// The reference pictures are made by the Checks workflow on ubuntu-latest: fonts are drawn a little differently on other
// systems, so compare on the same kind of machine. To accept a deliberate change, download the "visual-differences"
// artifact of the failed run and copy its .jpg files into tests/visual/ (or run UPDATE=1 on such a machine).
const { chromium } = require('playwright');
const fs = require('fs'), path = require('path');
const ROOT = path.join(__dirname, '..'), DIR = path.join(__dirname, 'visual'), OUT = path.join(DIR, '_out');
const PAGE = 'file://' + path.join(ROOT, 'site', 'index.html');
const UPDATE = process.env.UPDATE === '1', LIMIT = 0.01, TOL = 40;
const SHOTS = [['home', 'home'], ['episode', 'iv-6'], ['bible', 'bible~kjv~JOH~1~1']];
const THEMES = ['dark', 'light', 'sepia'];

// the bundled fonts instead of Google Fonts
const FONTS = path.join(ROOT, 'android', 'assets');
const fontCSS = fs.readFileSync(path.join(FONTS, 'fonts.css'), 'utf8').replace(/url\(fonts\//g, 'url(https://fonts.local/');

async function shoot(browser, hash, theme) {
  const ctx = await browser.newContext({ viewport: { width: 900, height: 680 }, bypassCSP: true, deviceScaleFactor: 1, reducedMotion: 'reduce', locale: 'en-GB', timezoneId: 'UTC' });
  await ctx.route('https://fonts.googleapis.com/**', r => r.fulfill({ contentType: 'text/css', body: fontCSS }));
  await ctx.route('https://fonts.local/**', r => r.fulfill({ contentType: 'font/woff2', body: fs.readFileSync(path.join(FONTS, 'fonts', path.basename(new URL(r.request().url()).pathname))) }));
  await ctx.route('https://fonts.gstatic.com/**', r => r.abort());
  const p = await ctx.newPage();
  await p.clock.install({ time: new Date('2026-06-15T10:00:00Z') });
  await p.addInitScript(t => { try { localStorage.setItem('hcc.onb', '1'); localStorage.setItem('hcc.ia2', 'true'); localStorage.setItem('theme', JSON.stringify(t)); localStorage.setItem('hcc.whatsnew', '"999"'); } catch (e) {} }, theme);
  const errors = []; p.on('pageerror', e => errors.push(e.message));
  await p.goto(PAGE + '#' + hash);
  for (let i = 0; i < 6; i++) { await p.clock.runFor(1000); await p.waitForTimeout(250); }
  // the "New in this version" card changes with every release
  await p.addStyleTag({ content: '.dv-whatsnew{display:none!important}' });
  await p.evaluate(() => document.fonts.ready);
  await p.waitForTimeout(300);
  const png = await p.screenshot({ animations: 'disabled', caret: 'hide', type: 'jpeg', quality: 85 });
  await ctx.close();
  return { png, errors };
}
// compare two pictures in the browser: the share of pixels that differ by more than TOL in any channel, and a diff picture
async function compare(browser, a, b) {
  const p = await browser.newPage();
  const r = await p.evaluate(async ([a, b, tol]) => {
    const load = s => new Promise((ok, no) => { const i = new Image(); i.onload = () => ok(i); i.onerror = no; i.src = 'data:image/jpeg;base64,' + s; });
    const [ia, ib] = await Promise.all([load(a), load(b)]);
    if (ia.width !== ib.width || ia.height !== ib.height) return { ratio: 1, size: true };
    const c = document.createElement('canvas'); c.width = ia.width; c.height = ia.height; const x = c.getContext('2d');
    x.drawImage(ia, 0, 0); const da = x.getImageData(0, 0, c.width, c.height);
    x.drawImage(ib, 0, 0); const db = x.getImageData(0, 0, c.width, c.height);
    const out = x.createImageData(c.width, c.height); let n = 0;
    for (let i = 0; i < da.data.length; i += 4) {
      const d = Math.max(Math.abs(da.data[i] - db.data[i]), Math.abs(da.data[i + 1] - db.data[i + 1]), Math.abs(da.data[i + 2] - db.data[i + 2]));
      if (d > tol) { n++; out.data[i] = 255; out.data[i + 3] = 255; } else { out.data[i] = out.data[i + 1] = out.data[i + 2] = da.data[i] / 3; out.data[i + 3] = 255; }
    }
    x.putImageData(out, 0, 0);
    return { ratio: n / (da.data.length / 4), diff: c.toDataURL('image/png').split(',')[1] };
  }, [a.toString('base64'), b.toString('base64'), TOL]);
  await p.close(); return r;
}
(async () => {
  fs.mkdirSync(DIR, { recursive: true });
  const browser = await chromium.launch();
  let failed = 0;
  for (const [name, hash] of SHOTS) for (const theme of THEMES) {
    const file = path.join(DIR, name + '-' + theme + '.jpg'), { png, errors } = await shoot(browser, hash, theme);
    if (errors.length) { console.log('FAIL ' + name + ' (' + theme + '): script errors: ' + errors.join('; ')); failed++; continue; }
    if (UPDATE || !fs.existsSync(file)) { fs.writeFileSync(file, png); console.log('new  ' + path.relative(ROOT, file)); continue; }
    const r = await compare(browser, fs.readFileSync(file), png);
    if (r.ratio > LIMIT) {
      failed++; fs.mkdirSync(OUT, { recursive: true });
      fs.writeFileSync(path.join(OUT, name + '-' + theme + '.jpg'), png);
      if (r.diff) fs.writeFileSync(path.join(OUT, name + '-' + theme + '.diff.png'), Buffer.from(r.diff, 'base64'));
      console.log('FAIL ' + name + ' (' + theme + '): ' + (r.size ? 'different size' : (r.ratio * 100).toFixed(2) + '% of pixels differ') + '; see tests/visual/_out/');
    } else console.log('ok   ' + name + ' (' + theme + ')' + (r.ratio ? ' · ' + (r.ratio * 100).toFixed(2) + '% differ' : ''));
  }
  await browser.close();
  if (failed) { console.log(failed + ' picture(s) changed. If the change is intended, run UPDATE=1 node tests/visual.js and commit tests/visual/.'); process.exit(1); }
})();
