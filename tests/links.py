"""Every internal link resolves. Run after python3 scripts/build_site.py:

    python3 tests/links.py [built page]      (default site/index.html; tests/build_check.sh passes its own build)

Checks, in the built site/index.html:
  1. every href="#…" in the page points at an element id; for routes with a part after "~" (#ref-fathers~iren-ah3~5,
     #ref-places~nicaea, #ref-writers~jerome…) the page must exist and the part must name something real;
  2. every link stored in the data the scripts turn into links: episodes of people, councils, the calendar, places,
     the chronology, "On this day", the spread map, the atlas and the family tree; people ids where a person is meant.
Links built by scripts from these data are covered by 2; links written inside scripts are not checked.
"""
import html, json, os, re, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
built = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, 'site', 'index.html')
page = open(built, encoding='utf-8').read()
# the lazy pages' text is in a file of its own beside the page (index.html -> index.pages.js; scripts/build_site.py)
pj = os.path.splitext(built)[0] + '.pages.js'
if os.path.exists(pj):
    t = open(pj, encoding='utf-8').read()
    page += ''.join(json.loads(json.loads(t[t.index('JSON.parse(') + 11:t.rindex(')')])).values())
D = lambda n: json.load(open(os.path.join(ROOT, 'src', 'data', n + '.json'), encoding='utf-8'))
ids = set(re.findall(r'\sid="([^"]+)"', page))
arts = set(re.findall(r'<article id="([^"]+)"', page))
X = D('X'); P = X['people']; X2 = D('X2'); X3 = D('X3'); DATA = D('DATA'); PL = D('PLACES')['places']; FA = {w['id']: w for w in D('FATHERS')['writers']}
cat = open(os.path.join(ROOT, 'site', 'bible', 'texts', 'index.js'), encoding='utf-8').read()
TEXTS = {w['id']: w for w in json.loads(cat[cat.index('(') + 1:cat.rindex(')')])}
bad = []

def sub_ok(base, rest):
    """the part of a route after '~'"""
    if base == 'ref-fathers':
        w = TEXTS.get(rest[0]); return bool(w) and (len(rest) < 2 or any(c[0] == rest[1] for c in w['chapters']))
    if base == 'ref-places': return rest[0] in PL
    if base == 'ref-writers': return rest[0] in FA
    if base == 'ref-sidebyside': return rest[0] in ('p', 'c', 't')
    if base in ('ref-easter', 'ref-spread'): return re.fullmatch(r'-?\d{1,4}', rest[0]) is not None
    if base == 'ref-calendar': return re.fullmatch(r'm([1-9]|1[0-2])|roman|byzantine|maronite|anglican|coptic|ethiopian|armenian', rest[0]) is not None
    return True   # other routes (the Bible, studies…) are read by their own scripts

# 1. links in the page
for h in re.findall(r'href="#([^"]*)"', page):
    if "'" in h or '+' in h: continue          # a link put together inside a script
    h = html.unescape(h)
    if not h: continue
    base, *rest = h.split('~')
    if base not in ids: bad.append('page: #%s (no element with id "%s")' % (h, base)); continue
    if rest and base in arts and not sub_ok(base, rest): bad.append('page: #%s (no such %s)' % (h, base))

# 2. links in the data
def art(where, e, allow_empty=True):
    if not e and allow_empty: return
    if e not in arts: bad.append('%s: "%s" is not a page' % (where, e))
def art_or_person(where, e):
    if not e: return
    if e.startswith('p-'):
        if e not in P: bad.append('%s: "%s" is not a person' % (where, e))
    else: art(where, e)
for k, p in P.items():
    art('people %s link' % k, p.get('link', ''))
    for e in p.get('ep', []): art('people %s ep' % k, e)
    for r in p.get('rel', {}).values():
        for i in r:
            if i not in P: bad.append('people %s rel: "%s" is not a person' % (k, i))
for k, c in X3['councils'].items(): art('council %s' % k, c.get('ep', ''))
S = D('SAINTS')
for r in S['fixed'] + S['movable'] + S.get('alex', []):
    art_or_person('calendar "%s"' % r[2], r[5] if len(r) > 5 else '')
for r in DATA['timeline']: art('chronology %s' % r[1], r[4] if len(r) > 4 else '')
for r in X2['otd']: art('on this day %s/%s/%s' % (r[1], r[0], r[2]), r[4] if len(r) > 4 else '')
for r in D('SPREAD'): art_or_person('spread %s %s' % (r[0], r[1]), r[5] if len(r) > 5 else '')
for t in X2.get('tree', {}).values(): art('tree %s' % t.get('l'), t.get('ep', ''))
for mk, m in DATA['maps'].items():
    for p in m['places']: art('atlas %s' % p['n'], p.get('s', ''))
for k, p in PL.items():
    for t in p.get('t', []): art('place %s' % k, t[1])
    for e in p.get('ep', []): art('place %s ep' % k, e[0])
    for e in p.get('pe', []):
        if e not in P: bad.append('place %s: "%s" is not a person' % (k, e))
for k, w in FA.items():
    if w.get('p') and w['p'] not in P: bad.append('writer %s: "%s" is not a person' % (k, w['p']))
    for t in w.get('tx', []):
        if t not in TEXTS: bad.append('writer %s: "%s" is not a text' % (k, t))
for e in D('EP'): art('episode list', e)

if bad:
    print('%d broken internal link%s:' % (len(bad), '' if len(bad) == 1 else 's'))
    for b in bad[:200]: print('  ' + b)
    sys.exit(1)
print('ok   every internal link resolves (%d in the page, and the data the scripts link from)' % len(re.findall(r'href="#', page)))
