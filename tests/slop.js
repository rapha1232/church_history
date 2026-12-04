// Slop check: looks at the rendered pages of the built app in Chromium and fails on the "AI default" patterns
// banned in DESIGN.md §2.4. It checks computed styles, so a rule in an early stylesheet that a later one
// overrides is not reported, and a pattern added from JavaScript is.
// Run from the repository root:
//   npm install --no-save playwright && python3 scripts/build_site.py && node tests/slop.js
// Set SLOP_ROUTES=all to check every page (slow), not just the main ones.
const path = require('path');
const { chromium } = require('playwright');

const ROOT = path.resolve(__dirname, '..');
const URL = 'file://' + path.join(ROOT, 'site', 'index.html');
const PHONE = { width: 390, height: 844 }, DESK = { width: 1280, height: 900 };
// 'dark:lumen' is the night theme in the Lumen look (src/css/looks.css)
const THEMES = ['dark', 'light', 'sepia', 'dark:lumen', 'light:lumen', 'dark:stillness', 'light:stillness'];
const ACCENTS = ['', 'blue', 'green', 'gold', 'rose', 'purple'];
const MAIN = ['#home', '#you', '#series', '#vol-iv', '#iv-6', '#library', '#bible~web~JOH~3~16', '#prayers', '#ref-people', '#ref-settings',
  '#ref-calendar', '#ref-succession', '#ref-heresies', '#ref-buildings', '#ref-icons', '#ref-spread', '#ref-tools', '#ref-traditions',
  '#ref-rites', '#ref-places~nicaea', '#ref-writers~augustine-of-hippo', '#ref-easter', '#ref-sidebyside', '#ref-fathers~euseb-he3',
  '#ref-glossary', '#ref-councils', '#ref-tree', '#ref-otd', '#ref-deutero', '#ref-doctrines', '#ref-texts'];

// Accepted exceptions: [rule, selector fragment, reason]. Keep this list short and explain each entry.
const KNOWN = [
  ['gradient', '.sw', 'the theme swatch in Settings shows the two halves of a theme, not a decoration'],
];

// Everything below runs in the page.
function scan() {
  const INDIGO = ['#6366f1', '#4f46e5', '#4338ca', '#3730a3', '#8b5cf6', '#7c3aed', '#a855f7'];
  const rgbOf = hex => 'rgb(' + [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16)).join(', ') + ')';
  const INDIGO_RGB = INDIGO.map(rgbOf);
  const out = [];
  const sel = el => {
    let s = el.tagName.toLowerCase();
    if (el.id) return s + '#' + el.id;
    if (el.classList.length) s += '.' + [...el.classList].slice(0, 3).join('.');
    const p = el.parentElement;
    return (p && p !== document.body ? (p.id ? '#' + p.id : p.className && typeof p.className === 'string' ? '.' + p.className.trim().split(/\s+/)[0] : p.tagName.toLowerCase()) + ' > ' : '') + s;
  };
  const visible = el => { const r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; };
  const add = (rule, el, detail) => out.push({ rule, sel: sel(el), detail });

  // 1. Default indigo as accent.
  const acc = getComputedStyle(document.documentElement).getPropertyValue('--accent').trim().toLowerCase();
  if (INDIGO.includes(acc)) out.push({ rule: 'indigo', sel: ':root', detail: '--accent is ' + acc });

  const roots = ['main > article.active', '.topbar', '.tabbar', '#sidebar', '.sidebar'].map(s => document.querySelector(s)).filter(Boolean);
  const els = new Set();
  roots.forEach(r => { els.add(r); r.querySelectorAll('*').forEach(e => els.add(e)); });

  const hue = (r, g, b) => {
    r /= 255; g /= 255; b /= 255;
    const mx = Math.max(r, g, b), mn = Math.min(r, g, b), d = mx - mn;
    if (!d) return { h: 0, s: 0 };
    const l = (mx + mn) / 2, s = d / (1 - Math.abs(2 * l - 1));
    let h = mx === r ? ((g - b) / d) % 6 : mx === g ? (b - r) / d + 2 : (r - g) / d + 4;
    return { h: (h * 60 + 360) % 360, s };
  };
  const EMOJI = /\p{Emoji_Presentation}/u;
  const FILLER = /lorem ipsum|feature (one|two|three)\b|placeholder text|sample content/i;
  const METRIC = /\b\d+(\.\d+)?\s?[×x]\s(faster|more|better|cheaper|quicker)\b|\b99\.9+\s?%\s*uptime/i;
  const CDN = /unsplash\.com|placehold\.co|placekitten\.com|picsum\.photos/i;

  for (const el of els) {
    if (!visible(el)) continue;
    const cs = getComputedStyle(el);
    const tag = el.tagName;

    // 1b. Indigo used as a solid colour.
    for (const p of ['color', 'background-color', 'border-top-color', 'border-left-color'])
      if (INDIGO_RGB.includes(cs.getPropertyValue(p))) { add('indigo', el, p + ' ' + cs.getPropertyValue(p)); break; }

    // 2. Decorative gradients: radial/conic anywhere; linear ones between two saturated hues.
    //    Image scrims (neutral colour to transparent) and masks are allowed.
    const bg = cs.backgroundImage;
    if (bg && bg.includes('gradient')) {
      if (/radial-gradient|conic-gradient/.test(bg)) add('gradient', el, bg.slice(0, 120));
      else {
        const stops = [...bg.matchAll(/rgba?\((\d+), (\d+), (\d+)(?:, ([\d.]+))?\)/g)]
          .filter(m => m[4] === undefined || +m[4] > 0.05).map(m => hue(+m[1], +m[2], +m[3])).filter(c => c.s > 0.3);
        const hs = stops.map(c => c.h);
        const spread = hs.length > 1 ? Math.max(...hs.map(a => Math.max(...hs.map(b => Math.min(Math.abs(a - b), 360 - Math.abs(a - b)))))) : 0;
        if (spread > 30) add('gradient', el, bg.slice(0, 120));
      }
    }
    // Gradient text.
    if ((cs.webkitBackgroundClip === 'text' || cs.backgroundClip === 'text') && bg.includes('gradient')) add('gradient-text', el, bg.slice(0, 80));

    // 3. Emoji as icons in headings, buttons, list items and icon slots.
    if (/^(H[1-6]|BUTTON|LI)$/.test(tag) || /icon/i.test(typeof el.className === 'string' ? el.className : '')) {
      const own = [...el.childNodes].filter(n => n.nodeType === 3).map(n => n.nodeValue).join('');
      const m = own.match(EMOJI);
      if (m) add('emoji', el, JSON.stringify(m[0]) + ' in "' + el.textContent.trim().slice(0, 40) + '"');
    }

    // 4. Display headings must use the display serif.
    if ((tag === 'H1' || tag === 'H2') && !/^"?Literata/i.test(cs.fontFamily.trim()))
      add('display-font', el, cs.fontFamily.slice(0, 60) + ' on "' + el.textContent.trim().slice(0, 40) + '"');

    // 5. Rounded card with a coloured left border.
    const lw = parseFloat(cs.borderLeftWidth), tw = parseFloat(cs.borderTopWidth);
    const radius = parseFloat(cs.borderTopLeftRadius) + parseFloat(cs.borderBottomLeftRadius);
    if (lw >= 2 && radius > 0 && cs.borderLeftStyle !== 'none' && (lw > tw + 0.5 || cs.borderLeftColor !== cs.borderTopColor))
      add('left-border-card', el, lw + 'px ' + cs.borderLeftColor + ', radius ' + cs.borderTopLeftRadius);

    // P1. Placeholder image services.
    if ((tag === 'IMG' && CDN.test(el.currentSrc || el.src || '')) || CDN.test(bg)) add('placeholder-cdn', el, (el.src || bg).slice(0, 80));
  }

  // 6, 7. Invented metrics and filler copy in the page being shown.
  const art = document.querySelector('main > article.active');
  if (art) {
    const t = art.innerText;
    const f = t.match(FILLER), m = t.match(METRIC);
    if (f) out.push({ rule: 'filler', sel: '#' + art.id, detail: f[0] });
    if (m) out.push({ rule: 'metric', sel: '#' + art.id, detail: m[0] });
  }
  return out;
}

(async () => {
  const browser = await chromium.launch();
  let routes = MAIN;
  if (process.env.SLOP_ROUTES === 'all') {
    const p = await browser.newPage();
    await p.goto(URL + '#home'); await p.waitForTimeout(1200);
    routes = await p.evaluate(() => [...document.querySelectorAll('main > article[id]')].map(a => '#' + a.id));
    await p.close();
  }
  const found = new Map();
  const note = (where, f) => {
    if (KNOWN.some(k => k[0] === f.rule && f.sel.includes(k[1]))) return;
    const key = f.rule + ' ' + f.sel.replace(/^#[\w~-]+ > /, '').replace(/#dc-[\w-]+/, '.dc-pair');
    if (!found.has(key)) found.set(key, { ...f, where: [] });
    const e = found.get(key); e.n = (e.n || 0) + 1; if (e.where.length < 3) e.where.push(where);
  };
  for (const vp of [PHONE, DESK]) for (const hash of routes) {
    const p = await browser.newPage({ viewport: vp });
    await p.addInitScript(() => { try { localStorage.setItem('hcc.onb', '1'); localStorage.setItem('hcc.ia2', 'true'); } catch (e) {} });
    await p.goto(URL + hash);
    await p.waitForTimeout(1200);
    for (const theme of THEMES) {
      await p.evaluate(t => { const [th, lk] = t.split(':'), r = document.documentElement; r.setAttribute('data-theme', th); if (lk) r.setAttribute('data-look', lk); else r.removeAttribute('data-look'); }, theme);
      await p.waitForTimeout(400);
      for (const f of await p.evaluate(scan)) note(theme + ' ' + (vp === PHONE ? 'phone' : 'desktop') + ' ' + hash, f);
    }
    await p.close();
  }
  // Every accent colour, in every theme.
  const p = await browser.newPage({ viewport: DESK });
  await p.goto(URL + '#home'); await p.waitForTimeout(1200);
  for (const theme of THEMES) for (const a of ACCENTS) {
    const v = await p.evaluate(([t, a]) => {
      const r = document.documentElement, [th, lk] = t.split(':'); r.setAttribute('data-theme', th); if (lk) r.setAttribute('data-look', lk); else r.removeAttribute('data-look');
      if (a) r.setAttribute('data-accent', a); else r.removeAttribute('data-accent');
      return getComputedStyle(r).getPropertyValue('--accent').trim().toLowerCase();
    }, [theme, a]);
    if (['#6366f1', '#4f46e5', '#4338ca', '#3730a3', '#8b5cf6', '#7c3aed', '#a855f7'].includes(v))
      note(theme + ' accent ' + (a || 'default'), { rule: 'indigo', sel: ':root', detail: '--accent is ' + v });
  }
  await browser.close();

  if (!found.size) { console.log('slop: no banned pattern on ' + routes.length + ' pages, phone and desktop, ' + THEMES.join('/')); return; }
  for (const f of found.values()) console.log('[' + f.rule + '] ' + f.sel + '  ' + f.detail + '\n    at ' + f.where.join('; ') + (f.n > 3 ? ' and ' + (f.n - 3) + ' more' : ''));
  console.log('\nslop: ' + found.size + ' banned pattern(s). See DESIGN.md §2.4.');
  process.exit(1);
})();
