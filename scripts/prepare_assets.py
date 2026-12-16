"""Copy the web app into android/assets for the APK.
The study packs listed in PACKS are not bundled: the app downloads them from the web app the first time
they are needed (or all at once from Settings) and keeps them. assets/packs.json lists their files."""
import glob, json, os, re, shutil, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + '/'
A = R + 'android/assets/'
# word-by-word Greek and Hebrew, lexicons, concordance, the Greek Bible and the Latin Vulgate
PACKS = {'study': ['bible/orig', 'bible/bsbr', 'bible/lex', 'bible/conc', 'bible/var'], 'greek': ['bible/lxxg'], 'latin': ['bible/vul'], 'arabic': ['bible/arb'],
         'spanish': ['bible/rv1909'], 'french': ['bible/lsg1910'], 'portuguese': ['bible/bpm']}

sys.path.insert(0, R + 'scripts')
from build_site import build, with_csp, pages_js
ext = {}
s = build(ext=ext, ext_name='index.pages.js')  # the page, built from src/, and its lazy pages' text
open(A + 'index.pages.js', 'w', encoding='utf-8').write(pages_js(ext))
s = re.sub(r'<link rel="preconnect"[^>]*>', '', s)
s = re.sub(r'<link href="https://fonts\.googleapis\.com/css2[^"]*" rel="stylesheet">', '<link href="fonts.css" rel="stylesheet">', s)
s = s.replace('<meta name="claude:viewport-fit-sides" content="cover">\n', '')
assert 'fonts.googleapis' not in s
# Draw nothing until the whole page is parsed (the app's launch screen covers the wait): without this the WebView lays out
# and paints the half-built page several times on the way, which costs about a quarter of the start-up time
# (DOMContentLoaded at 4x CPU slowdown, median of seven loads: about 2.6 s -> 1.95 s). WebViews before Chrome 124 ignore it.
s = s.replace('<meta charset="utf-8">', '<meta charset="utf-8">\n<link rel="expect" href="#hcc-parsed" blocking="render">', 1)
i = s.rindex('</body>'); s = s[:i] + '<div id="hcc-parsed" hidden></div>\n' + s[i:]
open(A + 'index.html', 'w', encoding='utf-8').write(with_csp(s))
skip = {d for ds in PACKS.values() for d in ds}
for d in ('img', 'bible', 'l10n'):
    shutil.rmtree(A + d, ignore_errors=True)
    shutil.copytree(R + 'site/' + d, A + d, ignore=lambda src, names: [n for n in names if os.path.relpath(os.path.join(src, n), R + 'site').replace(os.sep, '/') in skip])
# the full edition list, as the page has it (site/bible/manifest.js is an older, shorter copy)
open(A + 'bible/manifest.js', 'w', encoding='utf-8').write('__BIBMAN(' + open(R + 'src/data/BIBMAN.json', encoding='utf-8').read().strip() + ');')
# the native screens: every episode as JSON (scripts/build_native.py) and the season and episode lists
shutil.rmtree(A + 'native', ignore_errors=True)
import subprocess
subprocess.run([sys.executable, R + 'scripts/build_native.py', A + 'native'], check=True)
# scripture references in the episodes (js/bible.js bookRx, findRefs): each becomes a link (a run's "sref": "JOH~3~16"),
# and REFIDX.json lists, by chapter, the episodes that cite it and which verses ("In the history" under a chapter)
_bm = open(R + 'site/bible/manifest.js', encoding='utf-8').read(); _bm = json.loads(_bm[_bm.index('(') + 1:_bm.rindex(')')])
_names = {}
for _e in _bm['eds']:
    for _b in _e['books']:
        if re.match(r'^(Esther|Daniel) \(', _b[2]) or re.search('additions', _b[2], re.I): continue
        _names.setdefault(re.sub(r'\s*\(.*\)$', '', _b[2]), _b[0])
_names.update({"Psalm": "PSA", "Song of Solomon": "SOL", "Ecclesiasticus": "SIR", "Apocalypse": "REV"})
_names.update({"Gen":"GEN","Exod":"EXO","Ex":"EXO","Lev":"LEV","Num":"NUM","Deut":"DEU","Josh":"JOS","Judg":"JDG","1 Sam":"1SA","2 Sam":"2SA","1 Kgs":"1KI","2 Kgs":"2KI","1 Chron":"1CH","2 Chron":"2CH","Neh":"NEH","Ps":"PSA","Pss":"PSA","Prov":"PRO","Eccl":"ECC","Isa":"ISA","Jer":"JER","Lam":"LAM","Ezek":"EZE","Dan":"DAN","Hos":"HOS","Mic":"MIC","Zech":"ZEC","Mal":"MAL","Matt":"MAT","Mt":"MAT","Mk":"MAR","Lk":"LUK","Jn":"JOH","Rom":"ROM","1 Cor":"1CO","2 Cor":"2CO","Gal":"GAL","Eph":"EPH","Phil":"PHI","Col":"COL","1 Thess":"1TH","2 Thess":"2TH","1 Tim":"1TI","2 Tim":"2TI","Tit":"TIT","Heb":"HEB","Jas":"JAM","1 Pet":"1PE","2 Pet":"2PE","1 Jn":"1JO","Rev":"REV","Sir":"SIR","Wis":"WIS","Tob":"TOB","1 Macc":"1MA","2 Macc":"2MA","Esth":"EST","Obad":"OBA","Hab":"HAB","Zeph":"ZEP","Hag":"HAG","Phlm":"PHM","Philem":"PHM","2 Jn":"2JO","3 Jn":"3JO","1 Thes":"1TH","2 Thes":"2TH","1 Kings":"1KI","2 Kings":"2KI","1 Chr":"1CH","2 Chr":"2CH","Song":"SOL","Bar":"BAR","Jdt":"JDT","Apoc":"REV"})
_bkmap = {k.lower(): v for k, v in _names.items()}
_bkrx = re.compile(r'\b(' + '|'.join(re.escape(k).replace(r'\ ', r'\s') for k in sorted(_names, key=len, reverse=True)) + r')\.?\s(\d{1,3}):(\d{1,3})(?:\s?[–-]\s?(\d{1,3})(?!:))?')
_LINKED = ('href', 'bib', 'doc', 'person', 'gl', 'fn', 'ev', 'sref')
def _srefs(o, hits):
    if isinstance(o, list):
        if o and all(isinstance(r, dict) and 'text' in r for r in o):
            out = []
            for r in o:
                if any(k in r for k in _LINKED) or ':' not in r['text']: out.append(r); continue
                t, pos = r['text'], 0
                for m in _bkrx.finditer(t):
                    b = _bkmap.get(re.sub(r'\s+', ' ', m.group(1)).lower())
                    if not b: continue
                    if m.start() > pos: out.append(dict(r, text=t[pos:m.start()]))
                    out.append(dict(r, text=m.group(0), sref='%s~%s~%s' % (b, m.group(2), m.group(3)))); pos = m.end()
                    hits.append((b, int(m.group(2)), int(m.group(3)), int(m.group(4) or m.group(3))))
                if pos < len(t): out.append(dict(r, text=t[pos:]) if pos else r)
            return out
        return [_srefs(x, hits) for x in o]
    if isinstance(o, dict): return {k: (_srefs(v, hits) if k != 'credit' else v) for k, v in o.items()}
    return o
_refidx = {}
for _pf in sorted(glob.glob(A + 'native/pages/*.json')) + sorted(glob.glob(A + 'native/pages/*/*.json')):
    _pg = json.load(open(_pf, encoding='utf-8')); _hits = []
    _pg['blocks'] = _srefs(_pg.get('blocks', []), _hits)
    json.dump(_pg, open(_pf, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
    if os.path.dirname(_pf).endswith('pages'):
        for _b, _c, _v, _v2 in _hits:
            _vs = _refidx.setdefault('%s.%d' % (_b, _c), {}).setdefault(_pg['id'], [])
            for _x in range(_v, min(_v2, _v + 200) + 1):
                if _x not in _vs: _vs.append(_x)
json.dump(_refidx, open(A + 'native/REFIDX.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))

# the dates in an episode (js/cast-maps-notebook.js firstYear): each top-level block's first year, as "y", for the dates
# rail and the year chip; and the span it covers ("yr"), for "Meanwhile in the world" (js/explore.js, data/WORLD.json)
_YR = re.compile(r'(?:\b(?:in|by|from|until|till|after|before|since|c\.|ca\.|AD|around|circa|of)\s+(?:the\s+(?:year\s+)?)?|\(|–|-|,\s)(\d{2,4})(?:\s*(BC|BCE|AD|CE))?(?=[\s.,;:)\]–-]|$)')
_Y_NOUN = re.compile(r'^(?:\s+(?:[A-Z]?[a-z]+\s+)?(?:bishops|books|years|people|km|members|percent|million|thousand|men|monks|copies|words|chapters|canons|signatories|delegates|churches|martyrs|servants|names|lines|letters|pages|soldiers|days|times|cities|dioceses|manuscripts|clergy|priests)\b|%|,\d|\.\d)', re.I)
_Y_PRE = re.compile(r'(?:chapter|ch\.|canons?|vol\.|pp?\.|no\.|Psalm|Genesis|Exodus|Matthew|Mark|Luke|John|Acts|Romans|Corinthians|Galatians|Hebrews|Isaiah|article|art\.|session|book|letter|epistle|homily|sermon|§|number|figure|about|some|over|nearly|perhaps|roughly|approximately|least|than|DH|Novel|Gaius|Antiquities|Tanner)\W{0,3}$', re.I)
_Y_BIB = re.compile(r'(ANF|NPNF|Trans\.|Press|Oxford|Cambridge|Chicago|Princeton|Leiden|Turnhout|Wiesbaden|Brunswick|Harvard|Clarendon|Brepols|Zeitschrift|ed\.|eds\.|edition)', re.I)
_Y_SCHOLAR = re.compile(r'(?:[A-Z][a-z]+,\s*$|["”\'’]\s*,?\s*\(?$|(?:thesis|research|category|model|construct|study|book|term)\W*\($|\s,\s*$)')
def _first_year(t):
    for m in _YR.finditer(t):
        y, era = int(m.group(1)), m.group(2); ns = t.find(m.group(1), m.start())
        pre, post = t[max(0, ns - 30):ns], t[m.end():m.end() + 26]
        if _Y_PRE.search(re.sub(r'[( –-]+$', '', t[max(0, ns - 18):ns])): continue
        if _Y_BIB.search(t[max(0, ns - 40):ns]): continue
        if re.search(r'\d[,.:]\s*\d*\s*[–-]?\s*$', pre): continue
        if y >= 1800 and (re.search(r"[A-Z][a-zA-Zé'’]+\s*\($|[A-Z][a-z]+'s [A-Z][^()]{0,30}\($", pre) or _Y_SCHOLAR.search(pre)): continue
        if _Y_NOUN.search(post): continue
        if era and era.startswith('B'): y = -y
        if y > 2026 or y == 0 or (0 < y < 30 and not era): continue
        if 0 < y < 100 and not era and not re.match(r'^\s*[–-]\s*\d', post) and not re.search(r'(c\.|AD)\s*$', pre): continue
        return y
    return None
def _plain(o):
    if isinstance(o, dict):
        if 'text' in o and not o.get('t'): return '' if any(k in o for k in ('fn', 'ev', 'gl', 'person', 'doc')) else o['text']
        return ' '.join(_plain(v) for k, v in o.items() if k in ('runs', 'blocks', 'items', 'rows'))
    if isinstance(o, list): return ''.join(_plain(x) if isinstance(x, dict) and 'text' in x and not x.get('t') else ' ' + _plain(x) for x in o)
    return ''
for _pf in sorted(glob.glob(A + 'native/pages/*.json')):
    _pg = json.load(open(_pf, encoding='utf-8'))
    if not _pg.get('ep'): continue
    _ys = []
    for _bl in _pg['blocks']:
        if _bl.get('t') in ('p', 'list', 'quote', 'table') or (_bl.get('t') == 'h' and _bl.get('level') == 3) or (_bl.get('t') == 'box' and _bl.get('kind') == 'deeper'):
            _y = _first_year(re.sub(r'\s+', ' ', _plain(_bl)))
            if _y is not None: _bl['y'] = _y; _ys.append(_y)
    if len(_ys) >= 2:
        _ys.sort(); _lo, _hi = _ys[int(len(_ys) * .15)], _ys[min(len(_ys) - 1, int(len(_ys) * .85))]
        if _hi - _lo < 40: _mid = (_lo + _hi) / 2; _lo, _hi = round(_mid - 40), round(_mid + 40)
        _pg['yr'] = [_lo, _hi]
    json.dump(_pg, open(_pf, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
shutil.copy(R + 'src/data/WORLD.json', A + 'native/WORLD.json')
# authenticity labels (js/authenticity.js): its entries, the works and chapters they belong to, read by running the file in node
_au = "const fs=require('fs');let s=fs.readFileSync(process.argv[1],'utf8').replace('window.HCCAuth = {','window.__AU={A:A,WORKS:WORKS,CHAPTERS:CHAPTERS,KIND:KIND};window.HCCAuth = {');global.window={};global.HCCUtil={esc:x=>x};eval(s);process.stdout.write(JSON.stringify(window.__AU))"
try: _auj = subprocess.run(['node', '-e', _au, R + 'src/js/authenticity.js'], check=True, capture_output=True, text=True).stdout
except (OSError, subprocess.CalledProcessError) as _ex: sys.exit('FAIL: node is needed to read js/authenticity.js: %s' % _ex)
open(A + 'native/AUTH.json', 'w', encoding='utf-8').write(_auj)
for f in ('EP.json', 'SEASONS.json', 'PRAYERS.json', 'PLACES.json', 'FATHERS.json', 'BIBX2.json', 'PARALLELS.json'):
    shutil.copy(R + 'src/data/' + f, A + 'native/' + f)
# "how the churches read this" for the verse study: BIBX.json's panels and their quotations (tools/passages.py)
_bx = json.load(open(R + 'src/data/BIBX.json', encoding='utf-8'))
json.dump({k: _bx[k] for k in ('trad', 'tq', 'intro', 'ty')}, open(A + 'native/BIBX.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
# each season's own page gives the native season screen its dates, introduction and cover
import html as _h
_se = json.load(open(R + 'src/data/SEASONS.json', encoding='utf-8'))
for _s in _se:
    for _l in open(R + 'src/pages/order.txt', encoding='utf-8'):
        if _l.strip().endswith('/' + _s['id'] + '.html'):
            _v = open(R + 'src/pages/' + _l.strip(), encoding='utf-8').read()
            _k = re.search(r'<p class="co-kick"><span>[^<]*</span><span>([^<]*)</span>', _v)
            _y = re.search(r'<p class="co-syn">(.*?)</p>', _v, re.S)
            _i = re.search(r'<img class="on" src="img/(\w+)\.webp"', _v)
            if _k: _s['k'] = _h.unescape(_k.group(1))
            if _y: _s['y'] = re.sub(r'\s+', ' ', _h.unescape(re.sub(r'<[^>]+>', '', _y.group(1)))).strip()
            if _i: _s['i'] = _i.group(1)
json.dump(_se, open(A + 'native/SEASONS.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
for f in ('quotes.json', 'onthisday.json', 'verses.json'):
    shutil.copy(R + 'tools/' + f, A + f)
# the Saint of the day and Word of the day widgets: the calendar and the glossary, from the page's own data
X = json.load(open(R + 'src/data/X.json', encoding='utf-8'))['people']
# the creeds compared (js/cast-maps-notebook.js renderCmp), with the page's tab labels
json.dump({'tabs': [[k, _h.unescape(l)] for k, l in re.findall(r'data-c="(\w+)" aria-selected="\w+">([^<]+)', open(R + 'src/pages/reference/ref-compare.html', encoding='utf-8').read())],
           'creeds': json.load(open(R + 'src/data/X.json', encoding='utf-8'))['creeds']}, open(A + 'native/CREEDS.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
S = json.load(open(R + 'src/data/SAINTS.json', encoding='utf-8'))
def link(l):
    if l.startswith('p-'): return X.get(l, {}).get('link', '') or 'ref-calendar'
    return l or ''
json.dump({'fixed': [r[:5] + [link(r[5] if len(r) > 5 else '')] for r in S['fixed']],
           'movable': [r[:5] + [link(r[5] if len(r) > 5 else '')] for r in S['movable']],
           'alex': [r[:5] + [link(r[5] if len(r) > 5 else '')] + r[6:] for r in S.get('alex', [])]}, open(A + 'saints.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
# the native timeline: tracks [id, name, colour] and events [year, label, text, track, link]; CSS colours resolved to the day palette
D = json.load(open(R + 'src/data/DATA.json', encoding='utf-8'))
css = dict(re.findall(r'--(lapis|porphyry|gold):\s*(#[0-9a-fA-F]+)', open(R + 'src/css/design.css', encoding='utf-8').read()))
json.dump({'tracks': [[k, v, re.sub(r'var\(--(\w+)\)', lambda m: css[m.group(1)], D['trackColors'][k])] for k, v in D['tracks'].items()], 'items': D['timeline']},
          open(A + 'native/TIMELINE.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
# the native app's people cards: who someone was, where they appear, and who they learned from, taught, succeeded and opposed
json.dump({k: {f: p[f] for f in ('name', 'd', 'sum', 'img', 'ep', 'link', 'rel', 'b', 'dd', 'roles', 'trad') if p.get(f) is not None and p.get(f) != ''} for k, p in X.items()},
          open(A + 'native/PEOPLE.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
# the native reading plans: [id, title, blurb, [episode ids]] (the blurb from the plans page)
_pl = open(R + 'src/pages/reference/ref-plans.html', encoding='utf-8').read()
_bl = dict(re.findall(r'data-plan="(\w+)"><div class="plan-hd"><p class="pk">[^<]*</p><h3>[^<]*</h3><p>([^<]*)</p>', _pl))
json.dump([[p['id'], p['t'], _bl.get(p['id'], ''), p['eps']] for p in json.load(open(R + 'src/data/X2.json', encoding='utf-8'))['plans']],
          open(A + 'native/PLANS.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
# the traditions the reader can choose (js/look.js TRADS): [id, name, blurb, Bible edition, readings]
json.dump(json.loads(re.search(r'var TRADS = (\[.*?\]\]);', open(R + 'src/js/look.js', encoding='utf-8').read(), re.S).group(1)),
          open(A + 'native/TRADS.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
# the native family tree: the page's own SVG (splits, axis, branches) with each branch's colour, story and run [x0, x1, y] for taps
_tv = open(R + 'src/pages/reference/ref-tree.html', encoding='utf-8').read()
_tc = dict(re.findall(r'\.tb\[data-t="(\w+)"\]\{--sc:(#[0-9a-f]+)\}', open(R + 'src/css/tree-otd-plans.css', encoding='utf-8').read()))
_tl = {t: (float(x), float(y)) for x, y, t in re.findall(r'<text x="([\d.]+)" y="([\d.]+)" class="tl" data-t="(\w+)"', _tv)}
_tx = json.load(open(R + 'src/data/X2.json', encoding='utf-8'))['tree']
_br = []
for href, t, d in re.findall(r'<a href="#([\w-]+)" class="tb" data-t="(\w+)"[^>]*><title>[^<]*</title><path class="hit" d="([^"]+)"', _tv):
    n = [float(v) for v in re.findall(r'[\d.]+', d)]
    _br.append([t, d, _tc.get(t, '#7a6a55'), [n[-4], n[-2], n[-1]], list(_tl.get(t, (0, 0))), _tx[t]['l'], _tx[t]['s'], _tx[t].get('e'), _tx[t]['n'], _tx[t].get('ep') or href, d.count('C') > 0 and t != 'apostolic'])
json.dump({'splits': [[float(x), float(y), _h.unescape(l)] for x, y, l in re.findall(r'<text x="([\d.]+)" y="(\d+)" class="tsl">([^<]+)', _tv)],
           'axis': [[float(x), l] for x, l in re.findall(r'<text x="([\d.]+)" y="\d+" class="tax">([^<]+)', _tv)], 'branches': _br},
          open(A + 'native/TREE.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
# the native maps: the atlas's three maps (land, graticule, places) and the two shared outlines (landR: geoXY, landW: worldXY)
_lp = open(R + 'src/partials/land-paths.html', encoding='utf-8').read()
json.dump({'atlas': json.load(open(R + 'src/data/DATA.json', encoding='utf-8'))['maps'],
           'bible': json.load(open(R + 'src/data/BIBX.json', encoding='utf-8'))['maps'],   # Bible maps: stops already in landR coordinates
           'landR': re.search(r'id="landR" d="([^"]+)"', _lp).group(1), 'landW': re.search(r'id="landW" d="([^"]+)"', _lp).group(1),
           'spread': json.load(open(R + 'src/data/SPREAD.json', encoding='utf-8')),
           'councils': (lambda v, x3: {'box': [float(n) for n in re.search(r'<svg viewBox="([\d. ]+)" role="img" aria-label="Map of church councils"', v).group(1).split()],
                                       'kinds': [[k, _h.unescape(l)] for k, l in re.findall(r'data-ck="(\w+)" aria-pressed="false">([^<]+)', v)],
                                       'pins': {i: [float(a), float(b)] for i, a, b in re.findall(r'data-c="(\w+)" data-y="\d+" transform="translate\(([\d.]+) ([\d.]+)\)', v)},
                                       'list': x3['councils'], 'trads': x3['trads'], 'rec': x3['rec']})(
               open(R + 'src/pages/reference/ref-councilmap.html', encoding='utf-8').read(), json.load(open(R + 'src/data/X3.json', encoding='utf-8')))},
          open(A + 'native/MAPS.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
# the native image atlas, read from the page's own tiles: groups [id, name] and images [img, group, title, caption]
import html as _h
g = open(R + 'src/pages/reference/ref-gallery.html', encoding='utf-8').read()
json.dump({'groups': [[v, _h.unescape(n)] for v, n in re.findall(r'class="chip"[^>]*data-v="(\w+)">([^<]+)', g) if v != 'all'],
           'images': [[i, c, _h.unescape(t).strip(), _h.unescape(cap)] for i, c, t, cap in re.findall(r'data-img="(\w+)" data-cat="(\w+)">.*?<span class="tc">([^<]*)<small>([^<]*)</small>', g)]},
          open(A + 'native/GALLERY.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
G = json.load(open(R + 'src/data/DATA.json', encoding='utf-8'))['glossary']
def plain(h): return re.sub(r'\s+', ' ', re.sub(r'<[^>]+>', '', h)).strip()
json.dump([[t[:1].upper() + t[1:], plain(d[0]), d[1] if len(d) > 1 else ''] for t, d in sorted(G.items())], open(A + 'glossary.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
for f in sorted(os.listdir(R + 'site/l10n')) if os.path.isdir(R + 'site/l10n') else []:
    m = re.match(r'(\w\w)\.js$', f)
    if not m: continue
    t = open(R + 'site/l10n/' + f, encoding='utf-8').read(); d = json.loads(t[t.index('(') + 1:t.rindex(')')])
    gl = d.get('glossary') or {}
    if gl: json.dump([[v[0], plain(v[1]), (G.get(k) or ['', ''])[1] if len(G.get(k) or []) > 1 else '', k] for k, v in sorted(gl.items(), key=lambda kv: kv[1][0])],
                     open(A + 'glossary_%s.json' % m.group(1), 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
packs = {}
for name, dirs in PACKS.items():
    files = []
    for d in dirs:
        for root, _, fs in os.walk(R + 'site/' + d):
            for f in sorted(fs):
                p = os.path.relpath(os.path.join(root, f), R + 'site').replace(os.sep, '/')
                files.append([p, os.path.getsize(R + 'site/' + p)])
    packs[name] = sorted(files)
json.dump(packs, open(A + 'packs.json', 'w'), separators=(',', ':'))
print('assets ready; packs:', {k: round(sum(x[1] for x in v) / 1e6, 1) for k, v in packs.items()}, 'MB')

# "Everything in the app" (js/discover.js FEATURES): [id, group, title, what it does, search words], and the group names
_ds = open(R + 'src/js/discover.js', encoding='utf-8').read()
_fa = _ds.index('var FEATURES = ['); _fb = _ds.index('];', _fa)
_fe = json.loads(re.sub(r',\s*\]', ']', re.sub(r'/\*.*?\*/', '', _ds[_fa + len('var FEATURES = '):_fb + 1], flags=re.S)))
_fg = json.loads(re.search(r'var G = (\[[^\]]*\]);', _ds).group(1))
def _jsobj(name):
    a = _ds.index('var ' + name + ' = {'); b = _ds.index('};', a)
    src = _ds[a + len('var ' + name + ' = '):b + 1]
    return json.loads(re.sub(r'([{,]\s*)([A-Za-z][\w]*)\s*:', r'\1"\2":', src))
json.dump({'groups': _fg, 'list': _fe, 'topic': _jsobj('BY_TOPIC'), 'related': _jsobj('RELATED')}, open(A + 'native/FEATURES.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))

# the interactive timeline (js/look.js collect): [lane, from, to, title, gloss, address, disputed] for episodes, New Testament
# books (when written, from the book introductions), councils, people, the spread of the faith and dated events
def _span(p):
    n = re.findall(r'-?\d+', (p or '').replace('\u2013', '-'))
    if not n: return None
    a = int(n[0]); b = int(n[1]) if len(n) > 1 else a
    if 'BC' in p and a > 0:
        a = -a
        if len(n) > 1 and 'AD' not in p: b = -b
    if b < a and len(str(b)) < len(str(a)): b = int(str(a)[:len(str(a)) - len(str(b))] + str(b))
    return [a, max(a, b)]
def _ntspan(s):
    y = []
    for m in re.finditer(r'(early |late )?(\d{2,3})(s)?\b', s):
        n = int(m.group(2))
        if n < 30 or n > 200: continue
        if m.group(3): y += [n + 5 if m.group(1) == 'late ' else n, n + 4 if m.group(1) == 'early ' else n + 9]
        else: y.append(n)
    return [min(y), max(y), bool(re.search(r'\bor\b|view|later', s, re.I))] if y else None
_zi = []
_ep = json.load(open(R + 'src/data/EP.json', encoding='utf-8'))
for _f in sorted(glob.glob(R + 'src/pages/seasons/*/*.html')):
    _m = re.search(r'<article id="([^"]+)"[^>]*data-period="([^"]*)"', open(_f, encoding='utf-8').read())
    if _m and _m.group(1) in _ep and _span(_m.group(2)):
        _sp = _span(_m.group(2)); _zi.append(['ep', _sp[0], _sp[1], _ep[_m.group(1)]['t'], _ep[_m.group(1)]['g'], _m.group(1), 0])
for _k, _c in json.load(open(R + 'src/data/X3.json', encoding='utf-8')).get('councils', {}).items():
    _zi.append(['co', _c['s'], _c['e'], _c['n'], _c.get('pl', ''), 'ref-councilmap', 0])
for _k, _p in json.load(open(R + 'src/data/X.json', encoding='utf-8')).get('people', {}).items():
    if _p.get('b') is not None: _zi.append(['pe', _p['b'], _p['dd'] if _p.get('dd') is not None else _p['b'] + 40, _p['name'], _p.get('d', ''), _k, 0])
_intro = json.load(open(R + 'src/data/BIBX.json', encoding='utf-8'))['intro']
_ntb = 'MAT MAR LUK JOH ACT ROM 1CO 2CO GAL EPH PHI COL 1TH 2TH 1TI 2TI TIT PHM HEB JAM 1PE 2PE 1JO 2JO 3JO JUD REV'.split()
_bn = {'MAT': 'Matthew', 'MAR': 'Mark', 'LUK': 'Luke', 'JOH': 'John', 'ACT': 'Acts', 'ROM': 'Romans', '1CO': '1 Corinthians', '2CO': '2 Corinthians', 'GAL': 'Galatians', 'EPH': 'Ephesians', 'PHI': 'Philippians', 'COL': 'Colossians', '1TH': '1 Thessalonians', '2TH': '2 Thessalonians', '1TI': '1 Timothy', '2TI': '2 Timothy', 'TIT': 'Titus', 'PHM': 'Philemon', 'HEB': 'Hebrews', 'JAM': 'James', '1PE': '1 Peter', '2PE': '2 Peter', '1JO': '1 John', '2JO': '2 John', '3JO': '3 John', 'JUD': 'Jude', 'REV': 'Revelation'}
for _b in _ntb:
    _t = _intro.get(_b)
    if not _t: continue
    _src = _t; _d = re.match(r'^As (.+?)\.?$', _t[2])
    if _d: _src = next((_intro[o] for o in _ntb if _bn[o] == _d.group(1) and o in _intro), _t)
    _sp = _ntspan(_src[2])
    if _sp: _zi.append(['nt', _sp[0], _sp[1], _bn[_b], 'Written ' + _src[2].rstrip('.') + '. ' + _t[1], 'bible~~' + _b + '~1', 1 if _sp[2] else 0])
for _o in json.load(open(R + 'src/data/SPREAD.json', encoding='utf-8')):
    _zi.append(['sp', _o[0], _o[0], _o[1], _o[4], _o[5] or '', 0])
for _o in json.load(open(R + 'src/data/X2.json', encoding='utf-8')).get('otd', []):
    if _o[2] is not None: _zi.append(['ev', _o[2], _o[2], _o[3], '%d/%d' % (_o[0], _o[1]), _o[4], 0])
_zs = [[_s['id'], _s.get('t', ''), min(_x[1] for _x in _zi if _x[0] == 'ep' and _x[5] in _s['e']), max(_x[2] for _x in _zi if _x[0] == 'ep' and _x[5] in _s['e'])]
       for _s in json.load(open(R + 'src/data/SEASONS.json', encoding='utf-8')) if any(_x[0] == 'ep' and _x[5] in _s['e'] for _x in _zi)]
json.dump({'items': _zi, 'seasons': _zs}, open(A + 'native/ZOOM.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))

# the doctrine hubs (js/hubs.js), gathered here once: definitions, the matrix row, key passages, councils, episodes
_hj = open(R + 'src/js/hubs.js', encoding='utf-8').read()
_map = json.loads(re.sub(r'(?<=[{,\s])(\w+):', r'"\1":', re.search(r'var MAP = (\{.*?\n\});', _hj, re.S).group(1)))
_D = json.load(open(R + 'src/data/DATA.json', encoding='utf-8'))
_EP = json.load(open(R + 'src/data/EP.json', encoding='utf-8'))
_CO = json.load(open(R + 'src/data/X3.json', encoding='utf-8'))['councils']
_tops = {t: r for g in json.loads(open(R + 'site/bible/topics.js', encoding='utf-8').read().split('(', 1)[1].rsplit(')', 1)[0]) for t, r in g[1]}
_mx = {}
for k, row in re.findall(r'<tr data-key="(\w+)">(.*?)</tr>', open(R + 'src/pages/parts/p3-matrix.html', encoding='utf-8').read(), re.S):
    go = re.search(r'class="go" href="#([^"]+)"', row); cap = re.search(r'<div class="caption">(.*?)</div>', row, re.S)
    _mx[k] = {'name': plain(re.search(r'<strong>(.*?)</strong>', row, re.S).group(1)), 'go': go.group(1) if go else '', 'note': plain(cap.group(1)) if cap else '',
              'cells': [[n, plain(c)] for t, n in _D['mxtrad'] for c in re.findall(r'<td data-t="' + re.escape(t) + r'">(.*?)</td>', row, re.S)[:1]]}
def _hub(k, m):
    r = re.compile(m['rx'], re.I); x = re.compile(m['x'], re.I) if m.get('x') else None
    hit = lambda t: bool(r.search(t)) and not (x and x.search(t))
    refs = list(dict.fromkeys(ref for t in m.get('tp', []) for ref in _tops.get(t, [])))[:12]
    return dict(_mx[k], id=k, defs=[[t, _D['glossary'][t][0], _D['glossary'][t][1] if len(_D['glossary'][t]) > 1 else ''] for t in m.get('g', []) if t in _D['glossary']],
                refs=refs, tp=m.get('tp', []), dc=m.get('dc', ''),
                councils=[[c['n'], str(c['s']) + ('–' + str(c['e']) if c.get('e') and c['e'] != c['s'] else ''), c.get('d', '')] for c in sorted(_CO.values(), key=lambda c: c['s']) if hit(c.get('n', '') + ' ' + c.get('d', ''))],
                eps=[e for e in _D['order'] if e in _EP and hit(_EP[e].get('t', '') + ' ' + _EP[e].get('y', ''))])
json.dump([_hub(k, m) for k, m in _map.items() if k in _mx], open(A + 'native/HUBS.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))

# the language primers (js/primer.js): its alphabets and notes, and the 50 most frequent Greek and Hebrew words, counted
# here from the concordance with the lexicon's form and gloss, as HCCBible.vocab does in the page
_pj = open(R + 'src/js/primer.js', encoding='utf-8').read()
_arr = lambda n: json.loads(re.search(r'var ' + n + r' = (\[.*?\n\]);', _pj, re.S).group(1))
_unwrap = lambda f: json.loads(re.search(r'^\w+\("\w+",(.*)\)\s*;?\s*$', open(R + 'site/bible/' + f, encoding='utf-8').read(), re.S).group(1))
def _vocab(k, n=50):
    C, L = _unwrap('conc/' + k + '.js'), _unwrap('lex/' + k + '.js'); by = {}
    for i, r in C.items():
        cnt = len(str(r[1]).split('|')) if r and r[1] else 0; s = re.sub(r'[A-Z]$', '', i)
        if s not in by or by[s][1] < cnt: by[s] = [i, cnt]
    def lex(i):
        b = re.sub(r'[A-Z]$', '', i); return next((L[x] for x in (i, b, b + 'A', b + 'G', b + 'H') if x in L), None)
    out = [[s, e[0], e[1], e[3], c] for s, (i, c) in by.items() for e in [lex(i)] if e]
    return sorted(out, key=lambda x: -x[4])[:n]
_jskeys = lambda js: json.loads(re.sub(r'("(?:[^"\\]|\\.)*")|(\b\w+\b)(?=\s*:)', lambda m: m.group(1) or '"' + m.group(2) + '"', js))   # a JS object literal: quote its keys, never inside strings
json.dump({'langs': _jskeys(re.search(r'var L = (\{.*?\n\});', _pj, re.S).group(1)),
           'alpha': {'g': _arr('GREEK'), 'h': _arr('HEBREW'), 'l': _arr('LATIN'), 's': _arr('SYRIAC')}, 'vocab': {'g': _vocab('g'), 'h': _vocab('h')}},
          open(A + 'native/PRIMER.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))

# the study editor's choices (js/navigation-studies.js KIND.doc, .council, .teach): documents, councils, and what each church teaches
_tx = open(R + 'src/pages/reference/ref-texts.html', encoding='utf-8').read()
_tr = open(R + 'src/pages/reference/ref-traditions.html', encoding='utf-8').read()
def _at(tag, k): m = re.search(k + r'="([^"]*)"', tag); return _h.unescape(m.group(1)) if m else ''
def _tx1(pat, h): m = re.search(pat, h, re.S); return plain(_h.unescape(m.group(1))) if m else ''
json.dump({'docs': [[_at(t, 'data-doc-id'), _at(t, 'data-title'), _at(t, 'data-date'), _at(t, 'data-fam')] for t in re.findall(r'<details class="doctext"[^>]*>', _tx)],
           'councils': sorted([[k, v['n'], v['s'], v['e'], v.get('pl', ''), v.get('d', ''), v.get('ep', '')] for k, v in _CO.items()], key=lambda r: r[2]),
           'teach': [{'id': tid, 'title': _tx1(r'<h3>(.*?)</h3>', sec), 'rows': [[tr, _tx1(r'class="tr-t">(.*?)</h4>', row), _tx1(r'class="tr-s">(.*?)</p>', row),
                      _tx1(r'class="tr-q"><p>(.*?)</p>', row).strip('“”"'), _tx1(r'class="tr-q">.*?<footer>(.*?)</footer>', row)]
                      for tr, row in re.findall(r'<div class="tr-row" data-trad="(\w+)">(.*?)</div></div>', sec)]}
                     for tid, sec in re.findall(r'<section class="tr-topic" id="tr-([\w-]+)">(.*?)</section>', _tr, re.S)]},
          open(A + 'native/STUDYK.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))

# the verification register's rows (reg-Q16…), opened as a card from an episode's quotation marks: [title, what and how checked, episode]
_rg = open(R + 'src/pages/reference/ref-register.html', encoding='utf-8').read()
_reg = {}
for rid, row in re.findall(r'<tr class="regrow" id="(reg-[\w-]+)"[^>]*>(.*?)</tr>', _rg, re.S):
    td = [plain(_h.unescape(x)) for x in re.findall(r'<td[^>]*>(.*?)</td>', row, re.S)]
    ep = re.search(r'href="#([\w-]+)"', row)
    if len(td) >= 6: _reg[rid] = [td[0] + ' · ' + td[1], '\n\n'.join(x for x in (td[2], 'Source: ' + td[4] if td[4] else '', td[5] + ('. ' + td[6] if len(td) > 6 and td[6] else '')) if x), ep.group(1) if ep else '']
# each language's pages translated whole (site/l10n/ep/<lang>/<id>.js): English block -> translated block, for the register's rows and the tools' titles and ledes
sys.path.insert(0, R + 'tools'); import l10n_ep
LANGS = ('es', 'pt', 'fr', 'ar')
def _epl(lang, pid):
    f = R + 'site/l10n/ep/%s/%s.js' % (lang, pid)
    if not os.path.exists(f): return None
    t = open(f, encoding='utf-8').read(); return json.loads(t[t.index('(') + 1:t.rindex(')')])
def _pairs(lang, pid):
    d = _epl(lang, pid); e = l10n_ep.english(pid) if d else []
    return {plain(_h.unescape(a)): plain(_h.unescape(b)) for a, b in zip(e, d['b']) if b} if d and len(e) == d['n'] else {}
_SRC = {'es': 'Fuente: ', 'pt': 'Fonte: ', 'fr': 'Source : ', 'ar': 'المصدر: '}
_regl = {'en': _reg}
for _l in LANGS:
    _p = _pairs(_l, 'ref-register'); _regl[_l] = {}
    for rid, row in re.findall(r'<tr class="regrow" id="(reg-[\w-]+)"[^>]*>(.*?)</tr>', _rg, re.S):
        td = [_p.get(x, x) for x in (plain(_h.unescape(x)) for x in re.findall(r'<td[^>]*>(.*?)</td>', row, re.S))]
        if len(td) >= 6: _regl[_l][rid] = [td[0] + ' · ' + td[1], '\n\n'.join(x for x in (td[2], _SRC[_l] + td[4] if td[4] else '', td[5] + ('. ' + td[6] if len(td) > 6 and td[6] else '')) if x), _reg[rid][2]]
json.dump(_regl, open(A + 'native/REG.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))

# the interface's words for the native screens: the page's own (js/settings.js T, js/strings-more.js) and the native app's (android/native_ui.json); en -> [es, pt, fr, ar]
_ui = {}
for f in ('src/js/settings.js', 'src/js/strings-more.js'):
    for k, v in re.findall(r'("(?:[^"\\]|\\.)+")\s*:\s*(\[\s*(?:"(?:[^"\\]|\\.)*"\s*,?\s*){4}\])', open(R + f, encoding='utf-8').read()):
        try: _ui[json.loads(k)] = json.loads(v)
        except ValueError: pass
_ui = {**{k: v for k, v in json.load(open(R + 'android/native_ui.json', encoding='utf-8')).items() if k != '_'}, **_ui}   # the page's wording wins
_uil = {l: {k: v[i] for k, v in _ui.items() if len(v) > i and v[i]} for i, l in enumerate(LANGS)}
for _id, (_ti, _le) in json.load(open(A + 'native/titles.json', encoding='utf-8')).items():   # the tools' titles and ledes, from their pages' translations
    for _l in LANGS:
        _d = _epl(_l, _id)
        if not _d: continue
        if _d.get('t'): _uil[_l].setdefault(_ti, plain(_h.unescape(_d['t'])))
        if _le and _le in _pairs(_l, _id): _uil[_l].setdefault(_le, _pairs(_l, _id)[_le])
json.dump(_uil,
          open(A + 'native/UI.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
