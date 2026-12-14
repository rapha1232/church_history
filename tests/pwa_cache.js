// Offline cache: a data file that changes in a release is fetched again, and one that did not change stays cached.
// Run after building the web app:  python3 scripts/build_pwa.py /tmp/pwa && node tests/pwa_cache.js /tmp/pwa
const fs = require('fs'), path = require('path'), http = require('http');
const { chromium } = require('playwright');
const DIR = path.resolve(process.argv[2] || 'pwa');
const TYPES = { '.html': 'text/html', '.js': 'text/javascript', '.json': 'application/json', '.css': 'text/css', '.webmanifest': 'application/manifest+json' };
const server = http.createServer((req, res) => {
  const f = path.join(DIR, decodeURIComponent(new URL(req.url, 'http://x').pathname).replace(/\/$/, '/index.html'));
  if (!f.startsWith(DIR) || !fs.existsSync(f)) { res.writeHead(404); return res.end(); }
  res.writeHead(200, { 'Content-Type': TYPES[path.extname(f)] || 'application/octet-stream', 'Cache-Control': 'no-cache' });
  fs.createReadStream(f).pipe(res);
});
const fail = m => { console.log('FAIL pwa-cache: ' + m); process.exitCode = 1; };
(async () => {
  await new Promise(r => server.listen(0, r));
  const url = 'http://127.0.0.1:' + server.address().port + '/';
  const sw = fs.readFileSync(path.join(DIR, 'sw.js'), 'utf8');
  const vers = JSON.parse(sw.match(/const VERS = (\{.*?\});/)[1]);
  const changed = Object.keys(vers).find(f => f.startsWith('bible/') && f.endsWith('.js'));
  const kept = Object.keys(vers).find(f => f.startsWith('bible/') && f.endsWith('.js') && f !== changed);
  const file = path.join(DIR, changed), orig = fs.readFileSync(file);
  const browser = await chromium.launch();
  const ctx = await browser.newContext();
  const p = await ctx.newPage();
  await p.addInitScript(() => { try { localStorage.setItem('hcc.onb', '1'); localStorage.setItem('hcc.ia2', 'true'); } catch (e) {} });
  const read = f => p.evaluate(f => fetch(f).then(r => r.text()), f);
  try {
    await p.goto(url + '#home');
    await p.evaluate(() => navigator.serviceWorker.ready);
    await p.reload(); await p.evaluate(() => navigator.serviceWorker.ready);
    if (!(await p.evaluate(() => !!navigator.serviceWorker.controller))) throw new Error('service worker did not take control');
    const a = await read(changed); await read(kept);
    if (a !== orig.toString()) fail('first fetch returned the wrong file');
    // a release: one file changes, sw.js gets its new hash
    fs.writeFileSync(file, '/*changed*/' + orig);
    fs.writeFileSync(path.join(DIR, 'sw.js'), sw.replace('"' + changed + '":"' + vers[changed] + '"', '"' + changed + '":"0000000000"').replace(/hcc-shell-[0-9a-f]+/, 'hcc-shell-test'));
    for (let i = 0; i < 2; i++) { await p.reload(); await p.evaluate(() => navigator.serviceWorker.ready); await p.waitForTimeout(800); }
    // wait until the new worker has installed and finished activating (it creates the new shell cache and deletes the
    // old one). The page registers the worker on "load", so on a slow machine the update may not have been found yet:
    // ask for it again instead of relying on the two reloads above.
    const swapped = () => p.evaluate(() => caches.keys().then(ks => ks.includes('hcc-shell-test') && ks.length <= 2));
    for (let i = 0; i < 75 && !(await swapped()); i++) {
      if (i % 10 === 0) await p.evaluate(() => navigator.serviceWorker.getRegistration().then(r => r && r.update()).catch(() => {}));
      await p.waitForTimeout(200);
    }
    const b = await read(changed);
    if (!b.startsWith('/*changed*/')) fail('the changed file is still served from the old cache');
    const keys = await p.evaluate(() => caches.open('hcc-data-v2').then(c => c.keys()).then(ks => ks.map(k => new URL(k.url).pathname + new URL(k.url).search)));
    if (!keys.some(k => k.endsWith(kept + '?v=' + vers[kept]))) fail('the unchanged file was dropped from the offline cache');
    if (process.env.DEBUG) console.log(keys.filter(k => k.includes(changed)), await p.evaluate(() => caches.keys()));
    if (keys.some(k => k.endsWith(changed + '?v=' + vers[changed]))) fail('the old version of the changed file is still cached');
    if (!process.exitCode) console.log('ok   pwa-cache');
  } catch (e) { fail(e.message); }
  finally { fs.writeFileSync(file, orig); fs.writeFileSync(path.join(DIR, 'sw.js'), sw); await browser.close(); server.close(); }
})();
