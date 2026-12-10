"""Content in other languages: the glossary, the common misconceptions and the episode titles and summaries.

    python3 tools/l10n.py            # build site/l10n/<lang>.js from content/l10n/<lang>.txt
    python3 tools/l10n.py --check    # fail if a translation is incomplete, has lost a link, or a built file is out of date

The interface itself is translated in js/settings.js; whole episodes are translated by tools/l10n_ep.py, and 'epx' here lists
the episodes that have been. These files give
the reader in Spanish, Portuguese, French or Arabic the glossary (also in the pop-ups and the Word of the day widget),
the myths page and a summary at the top of every episode. js/l10n.js loads the reader's language on demand.

content/l10n/<lang>.txt has three sections, fields separated by " | ":
  ## glossary   english key | term | definition (may use <em>)
  ## myths      number | claim | verdict | text (HTML; must keep the English version's links)
  ## episodes   id | title | summary
  ## seasons    id | title | introduction   (every season and part page, vol-i … vol-p4)
  ## people     id | name | dates · role | summary   (every person of the people directory, src/data/X.json;
                every year in the English dates and summary must be in the translation)
  ## days       fingerprint | text   (every dated event of the on-this-day calendar, X2.otd in src/data/X2.json; the
                fingerprint is the first 8 hex digits of the SHA-1 of the English text, so an event whose English changes
                must be translated again; every year in the English must be in the translation)
  ## books      book id | name   (the Bible's books, named as in the language's public-domain Bible)

The verse of the day (src/data/VOTD.json) and the prayers taken from the Bible (src/data/PRAYERS.json) are given in each language's public-domain Bible (LANG_BIBLE in tools/l10n_ep.py),
word for word from content/l10n/ep/bible/<edition>.txt; the check fails if a verse or a book name is missing. Louis Segond
numbers some chapters differently from the English Bibles (the Psalms' titles are verses there): VERS moves those verses.

The other prayers (those with their own text in PRAYERS.json) are our translation, made with AI help, in
content/l10n/prayers/<lang>.txt:
  @ id fingerprint      the fingerprint is of the English title, source, note and text, so a changed prayer must be
  t: title              translated again
  src: source
  n: note               (only where the English has one)
  x:
  the text, line for line as the English: the same number of lines, the same blank lines, and "V. ", "R. ", "[", "]"
  and "N." where the English has them; every number in the English must be in the translation.

The saints and feasts calendar (src/data/SAINTS.json) and the names of the days in the readings (the Maronite, Catholic,
Anglican and Orthodox lectionaries in site/bible) are our translation too, made with AI help, in
content/l10n/saints/<lang>.txt and content/l10n/lect/<lang>.txt: "fingerprint | translation" lines, each under its English as
a "# " comment; every string must be there and keep the English's numbers. The readings' names are built into their own file,
site/l10n/lect-<lang>.js, which js/bible.js loads with the readings.

The quotes of the day (X.quotes in src/data/X.json) are our translation too, made with AI help, in
content/l10n/quotes/<lang>.txt:
  ## names     English | translation   (the authors, the works and the chapter labels that are not made of words)
  ## words     English | translation   (the words chapter labels are made of: "Book X, Chapter XII")
  ## quotes    fingerprint | text      (the fingerprint is of the English quotation; every number in it must be kept)
A quote without a translation, or whose English has changed, is shown in English. The collection it comes from
(Nicene and Post-Nicene Fathers…) is a citation and stays in English.
"""
import hashlib, json, os, re, sys
from l10n_ep import BIBLES, LANG_BIBLE, verses

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
SRC = os.path.join(ROOT, 'content', 'l10n')
OUT = os.path.join(ROOT, 'site', 'l10n')
LANGS = ['es', 'pt', 'fr', 'ar']

def english():
    D = json.load(open(os.path.join(ROOT, 'src', 'data', 'DATA.json'), encoding='utf-8'))
    EP = json.load(open(os.path.join(ROOT, 'src', 'data', 'EP.json'), encoding='utf-8'))
    s = open(os.path.join(ROOT, 'src', 'pages', 'reference', 'ref-myths.html'), encoding='utf-8').read()
    myths = re.findall(r'<div class="myth">(.*?)</div>\n', s, re.S)
    SE = [x['id'] for x in json.load(open(os.path.join(ROOT, 'src', 'data', 'SEASONS.json'), encoding='utf-8'))]
    PE = json.load(open(os.path.join(ROOT, 'src', 'data', 'X.json'), encoding='utf-8'))['people']
    OT = [o[3] for o in json.load(open(os.path.join(ROOT, 'src', 'data', 'X2.json'), encoding='utf-8'))['otd']]
    return D['glossary'], EP, myths, SE, PE, OT

# Louis Segond 1910 against the English numbering, for the chapters of the verses of the day that differ: (book, chapter): shift.
# The Psalms with a title count it as verse 1 (or 1 and 2); found by comparing each chapter's verses with the KJV and Reina-Valera.
VERS = {'lsg1910': {('PSA', c): 1 for c in (3, 4, 5, 8, 9, 18, 19, 20, 30, 31, 34, 36, 40, 42, 46, 55, 56, 57, 61, 62, 63, 65, 68, 84, 89, 92)}}
VERS['lsg1910'].update({('PSA', 51): 2, ('ECC', 12): 2, ('ISA', 9): -1, ('ISA', 64): -1, ('JON', 2): 1, ('2CO', 13): -1})

def wanted():
    """Every Bible passage given in the reader's language, as (what, book, chapter, first verse, last verse): the verses of
    the day (what = their index in VOTD.json) and the prayers taken from the Bible (what = the prayer's id, PRAYERS.json)."""
    V = json.load(open(os.path.join(ROOT, 'src', 'data', 'VOTD.json'), encoding='utf-8'))
    P = json.load(open(os.path.join(ROOT, 'src', 'data', 'PRAYERS.json'), encoding='utf-8'))['list']
    name = {re.sub(r' \d+:.*', '', x['r']): x['b'] for x in V}; name['Psalm'] = 'PSA'
    out = []
    for k, x in enumerate(V):
        m = re.fullmatch(r'.+ (\d+):(\d+)(?:-(\d+))?', x['r']); out.append((k, x['b'], int(m.group(1)), int(m.group(2)), int(m.group(3) or m.group(2))))
    for x in P:
        if not x.get('r'): continue
        m = re.fullmatch(r'(.+) (\d+):(\d+)(?:-(\d+))?', x['r'])
        if not m or m.group(1) not in name: sys.exit('l10n: the prayer %s cites %s, a book not named in VOTD.json' % (x['id'], x['r']))
        out.append((x['id'], name[m.group(1)], int(m.group(2)), int(m.group(3)), int(m.group(4) or m.group(3))))
    return out

def refs(ed, b, c, a, z):
    """The verse keys of a passage in the edition's own numbering, and the shift applied."""
    d = VERS.get(ed, {}).get((b, c), 0); return ['%s %d:%d' % (b, c, v + d) for v in range(a, z + 1)], d

def bible(lang, books):
    """The verses of the day and the Bible prayers in the language's public-domain Bible, word for word:
    {ed: its name, v: [[reference, text]] in the order of VOTD.json, pr: {prayer id: [reference, text]}}."""
    ed = LANG_BIBLE[lang]; have, v, pr = verses(ed), [], {}
    for what, b, c, a, z in wanted():
        ks, d = refs(ed, b, c, a, z); miss = [k for k in ks if k not in have]
        if miss: sys.exit('l10n: %s: %s %d:%d is not in content/l10n/ep/bible/%s.txt (%s)' % (lang, b, c, a, ed, miss))
        if b not in books: sys.exit('l10n: %s: no name for the book %s' % (lang, b))
        x = ['%s %d:%d%s' % (books[b][0], c, a + d, '-%d' % (z + d) if z > a else ''), ' '.join(have[k] for k in ks)]
        if isinstance(what, int): v.append(x)
        else: pr[what] = x
    return {'ed': BIBLES[ed][0], 'v': v, 'pr': pr}

def quotes(lang):
    """Our translation of the quotes of the day, in the order of X.quotes: [text, author, work, chapter] or 0."""
    f = os.path.join(SRC, 'quotes', lang + '.txt')
    if not os.path.exists(f): return []
    sec, T = None, {'names': {}, 'words': {}, 'quotes': {}}
    for n, line in enumerate(open(f, encoding='utf-8'), 1):
        line = line.rstrip('\n')
        if not line.strip() or line.startswith('# '): continue
        if line.startswith('## '): sec = line[3:].strip(); continue
        k = line.split(' | ')
        if sec not in T or len(k) != 2: sys.exit('l10n: %s: quotes.txt line %d: expected "English | translation" in a known section' % (lang, n))
        k[0] = re.sub(r'\s+', ' ', k[0])   # a no-break space in the English is a space here
        if k[0] in T[sec]: sys.exit('l10n: %s: quotes.txt line %d: %s is given twice' % (lang, n, k[0]))
        T[sec][k[0]] = k[1]
    Q = json.load(open(os.path.join(ROOT, 'src', 'data', 'X.json'), encoding='utf-8'))['quotes']
    have = {fp(q['q']) for q in Q}
    for h in T['quotes']:
        if h not in have: sys.exit('l10n: %s: quotes.txt: no English quote has the fingerprint %s (changed or removed)' % (lang, h))
    def part(x):
        if x in T['names']: return T['names'][x]
        miss = [w for w in re.findall(r"[A-Za-z’']+", x) if not re.fullmatch(r'[IVXLCDM]+', w) and w not in T['words']]
        if miss: sys.exit('l10n: %s: quotes.txt has no translation for "%s" (in ## names, or the words %s in ## words)' % (lang, x, miss))
        return re.sub(r"[A-Za-z’']+", lambda m: T['words'].get(m.group(0), m.group(0)), x)
    def name(x):   # a whole name, or else each part between ", " and ".—" ("Book II, Chap. I.—On Eating")
        x = re.sub(r'\s+', ' ', x or '')
        if not x or x in T['names']: return T['names'].get(x, x)
        y = ''.join(part(y) if i % 2 == 0 else y for i, y in enumerate(re.split(r'(, |\.—|\. \()', x)))
        return (y[:1].upper() + y[1:]).replace(', ', '، ' if lang == 'ar' else ', ')
    out = []
    for q in Q:
        t = T['quotes'].get(fp(q['q']))
        if t is None: out.append(0); continue
        got = re.findall(r'\d+', t)
        for num in re.findall(r'(?<!\w)\d+(?!\w)', q['q']):
            if num not in got: sys.exit('l10n: %s: the quote "%s…" has lost the number %s' % (lang, q['q'][:40], num))
            got.remove(num)
        out.append([t, name(q['a']), name(q['w']), name(q.get('c', ''))])
    return out

def fptable(f, en, what):
    """A "fingerprint | translation" file, each line under its English as a "# " comment: {English: translation}. Fails on
    a line whose English is unknown (changed or removed), a string given twice, a lost number, or any English left out."""
    lang = os.path.basename(f)[:-4]; name = os.path.basename(os.path.dirname(f)) + '/' + os.path.basename(f)
    by = {fp(x): x for x in en}
    T = {}
    for n, line in enumerate(open(f, encoding='utf-8'), 1):
        line = line.rstrip('\n')
        if not line.strip() or line.startswith('#'): continue
        k = line.split(' | ', 1)
        if len(k) != 2 or k[0] not in by: sys.exit('l10n: %s: %s line %d: expected "fingerprint | translation" for one of the %s (changed or removed?)' % (lang, name, n, what))
        e = by[k[0]]
        if e in T: sys.exit('l10n: %s: %s line %d: given twice' % (lang, name, n))
        got = re.findall(r'\d+', k[1])
        for num in re.findall(r'(?<!\w)\d+(?!\w)', e):
            if num not in got: sys.exit('l10n: %s: %s line %d has lost the number %s' % (lang, name, n, num))
            got.remove(num)
        T[e] = k[1]
    miss = [x for x in en if x not in T]
    if miss: sys.exit('l10n: %s: %s has no translation for %d of the %s, the first "%s"' % (lang, name, len(miss), what, miss[0][:60]))
    return T

def lect_en():
    """The names of the days in the readings (site/bible/maro.js, lect2.js and lect.js): the Maronite seasons and days, the
    Catholic seasons and celebrations, the Anglican (BCP) days and weeks, and the Orthodox days and feasts, in that order."""
    def load(f):
        t = open(os.path.join(ROOT, 'site', 'bible', f), encoding='utf-8').read(); return json.loads(t[t.index('(') + 1:t.rindex(')')])
    m, l2, l = load('maro.js'), load('lect2.js'), load('lect.js')
    en = []
    def add(x):
        if x and x not in en: en.append(x)
    for x in m['seasons']: add(x)
    for e in m['e']: add(e[0])
    for k in sorted(l2['cath']): add(l2['cath'][k][0]); add(l2['cath'][k][1].split('|')[0])
    for y in ('y1', 'y2', 'hd'):
        for r in l[y]: add(r.get('title')); add(r.get('week'))
    for r in l2['orth']['d']: add(r[3]); add(r[4]); add(r[5])
    for y in ('y1', 'y2'):
        for r in l[y]: add(r.get('season'))
    add('Year One'); add('Year Two')   # the Anglican two-year cycle, js/office.js
    for r in l2['orth']['r']: add(r[3]); add(r[4])   # the Orthodox readings' labels ("Epistle", "3rd Matins Gospel", "St Anna")
    for k in ('r', 'd'):                                # the Orthodox commemorations of the day ("Prophet Malachi")
        for r in l2['orth'][k]:
            if len(r) > 7: add(r[7])
    for a in m['a']:                                    # the Maronite "also remembered" saints, without the rank letters
        for p in a.split(' · '):                         # (", M", ", C") and the "(USA)"/"(Canada)" tags, which the page keeps
            add(re.sub(r' \((?:USA|Canada)\)', '', re.sub(r'(?:, (?:M|C|D|V|Ap|Ev|An))+$', '', p)))
    return en

def lect(lang):
    """Our translation of the names of the days in the readings, content/l10n/lect/<lang>.txt (as saints): {English: translation}."""
    f = os.path.join(SRC, 'lect', lang + '.txt')
    return fptable(f, lect_en(), 'names of the days in the readings') if os.path.exists(f) else {}

def saints(lang):
    """Our translation of the saints and feasts calendar (SAINTS.json: each name and note, and the closing note):
    {English: translation}. content/l10n/saints/<lang>.txt gives "fingerprint | translation" lines, each under a
    "# English" comment; every string must be there, and the numbers in the English kept."""
    f = os.path.join(SRC, 'saints', lang + '.txt')
    if not os.path.exists(f): return {}
    S = json.load(open(os.path.join(ROOT, 'src', 'data', 'SAINTS.json'), encoding='utf-8'))
    en = []
    for r in S['fixed'] + S['movable'] + S['alex']:
        for x in (r[2], r[4]):
            if x and x not in en: en.append(x)
    en.append(S['note'])
    return fptable(f, en, 'names or notes')

def places_en():
    """The strings of the places page (data/PLACES.json) in order: the regions, the names, then each place's notes,
    chronology, spread and "On this day" lines."""
    P = json.load(open(os.path.join(ROOT, 'src', 'data', 'PLACES.json'), encoding='utf-8'))
    en = []
    def add(x):
        if x and x not in en: en.append(x)
    for r in P['regions']: add(r)
    for p in P['places'].values(): add(p['n'])
    for p in P['places'].values():
        for k, i in (('t', 0), ('tl', 1), ('sp', 1), ('od', 3)):
            for r in p.get(k) or []: add(r[i])
    return en

def places(lang):
    """Our translation of the places page, content/l10n/places/<lang>.txt (as saints): {English: translation}."""
    f = os.path.join(SRC, 'places', lang + '.txt')
    return fptable(f, places_en(), 'place strings') if os.path.exists(f) else {}

def councils_en():
    """The councils' strings (data/X3.json) in order: for each council its name, place, who was present, who called it
    and what it decided."""
    X = json.load(open(os.path.join(ROOT, 'src', 'data', 'X3.json'), encoding='utf-8'))
    en = []
    for c in X['councils'].values():
        for k in ('n', 'pl', 'b', 'by', 'd'):
            if c.get(k) and c[k] not in en: en.append(c[k])
    return en

def councils(lang):
    """Our translation of the councils, content/l10n/councils/<lang>.txt (as saints): {English: translation}."""
    f = os.path.join(SRC, 'councils', lang + '.txt')
    return fptable(f, councils_en(), 'council strings') if os.path.exists(f) else {}

def prayers(lang):
    """Our translation of the prayers that have their own text: {id: [title, source, note, text]} (see above)."""
    f = os.path.join(SRC, 'prayers', lang + '.txt')
    if not os.path.exists(f): return {}
    P = {x['id']: x for x in json.load(open(os.path.join(ROOT, 'src', 'data', 'PRAYERS.json'), encoding='utf-8'))['list'] if x.get('x')}
    out, cur, key = {}, None, None
    for n, line in enumerate(open(f, encoding='utf-8').read().split('\n'), 1):
        if line.startswith('@ '):
            i, h = line[2:].split(); cur = out[i] = {'ln': n, 'h': h, 'x': []}; key = None; continue
        if cur is None or line.startswith('# ') and key != 'x': continue
        m = re.match(r'(t|src|n|x):\s?(.*)$', line) if key != 'x' else None   # the text runs to the next "@ "
        if m:
            key = m.group(1)
            if key != 'x': cur[key] = m.group(2)
            continue
        if key == 'x': cur['x'].append(line)
    res = {}
    for i, y in out.items():
        e = P.get(i)
        if not e: sys.exit('l10n: %s: prayers.txt line %d: no prayer %s with its own text' % (lang, y['ln'], i))
        if y['h'] != fp('\n'.join([e['t'], e.get('src', ''), e.get('n', ''), e['x']])):
            sys.exit('l10n: %s: the prayer %s has changed in English since it was translated' % (lang, i))
        x = '\n'.join(y['x']).strip('\n'); a, b = e['x'].split('\n'), x.split('\n')
        if not y.get('t') or not y.get('src') or bool(e.get('n')) != bool(y.get('n')):
            sys.exit('l10n: %s: the prayer %s needs a title, a source%s' % (lang, i, ' and a note' if e.get('n') else ' and no note'))
        if len(a) != len(b): sys.exit('l10n: %s: the prayer %s has %d lines, the English %d' % (lang, i, len(b), len(a)))
        for k, (u, v) in enumerate(zip(a, b)):
            for mk in ('V. ', 'R. '):
                if u.startswith(mk) != v.startswith(mk): sys.exit('l10n: %s: prayer %s line %d: "%s" where the English has it or not' % (lang, i, k + 1, mk.strip()))
            if (u == '') != (v == '') or u.startswith('[') != v.startswith('[') or u.endswith(']') != v.endswith(']') or u.count('N.') != v.count('N.'):
                sys.exit('l10n: %s: prayer %s line %d does not keep the shape of the English: %s / %s' % (lang, i, k + 1, v, u))
        for en, tr in ((e['x'], x), (e['src'], y['src'])):
            have = re.findall(r'\d+', tr)
            for num in re.findall(r'(?<!\w)\d+(?!\w)', en):
                if num not in have: sys.exit('l10n: %s: the prayer %s has lost the number %s' % (lang, i, num))
                have.remove(num)
        res[i] = [y['t'], y['src'], y.get('n') or '', x]
    return res

def fp(text): return hashlib.sha1(text.encode('utf-8')).hexdigest()[:8]

def parse(lang):
    sec, out = None, {'glossary': {}, 'myths': {}, 'episodes': {}, 'seasons': {}, 'people': {}, 'days': {}, 'books': {}}
    for n, line in enumerate(open(os.path.join(SRC, lang + '.txt'), encoding='utf-8'), 1):
        line = line.rstrip('\n')
        if not line.strip() or line.startswith('# '): continue
        if line.startswith('## '): sec = line[3:].strip(); continue
        f = [x.strip() for x in line.split(' | ')]
        want = {'glossary': 3, 'myths': 4, 'episodes': 3, 'seasons': 3, 'people': 4, 'days': 2, 'books': 2}[sec]
        if len(f) != want: sys.exit('l10n: %s.txt line %d: %d fields, expected %d' % (lang, n, len(f), want))
        out[sec][f[0]] = f[1:]
    return out

def build(lang):
    G, EP, M, SE, PE, OT = english()
    t = parse(lang)
    miss = [k for k in G if k not in t['glossary']] + [k for k in EP if k not in t['episodes']] + [str(i + 1) for i in range(len(M)) if str(i + 1) not in t['myths']] + [k for k in SE if k not in t['seasons']]
    extra = [k for k in t['glossary'] if k not in G] + [k for k in t['episodes'] if k not in EP] + [k for k in t['seasons'] if k not in SE]
    if t['people']:
        miss += [k for k in PE if k not in t['people']]; extra += [k for k in t['people'] if k not in PE]
    if t['days']:
        miss += ['day: ' + x for x in OT if fp(x) not in t['days']]; extra += [k for k in t['days'] if k not in {fp(x) for x in OT}]
    if miss or extra: sys.exit('l10n: %s: missing %s; unknown %s' % (lang, miss, extra))
    # every number standing alone in the English (a year, not "4th" or "650s") must be in the translation
    lone = lambda x: re.findall(r'(?<!\w)\d+(?!\w)', x)
    def kept(en, tr):
        have = re.findall(r'\d+', tr)
        for n in lone(en):
            if n not in have: return False
            have.remove(n)
        return True
    for k, (n, d, sm) in t['people'].items():
        if not kept(PE[k]['d'], d) or not kept(PE[k]['sum'], sm):
            sys.exit('l10n: %s: person %s has lost a number: %s / %s, the English has %s / %s' % (lang, k, d, sm, PE[k]['d'], PE[k]['sum']))
    for x in OT:
        if fp(x) in t['days'] and not kept(x, t['days'][fp(x)][0]):
            sys.exit('l10n: %s: the day "%s" has lost a number: %s' % (lang, x, t['days'][fp(x)][0]))
    for i, m in enumerate(M):
        a = sorted(re.findall(r'href="(#(?!fn-)[^"]+)"', m)); b = sorted(re.findall(r'href="(#[^"]+)"', t['myths'][str(i + 1)][2]))
        if a != b: sys.exit('l10n: %s: myth %d links %s, the English has %s' % (lang, i + 1, b, a))
    data = {'lang': lang, 'glossary': {k: t['glossary'][k] for k in G}, 'myths': [t['myths'][str(i + 1)] for i in range(len(M))],
            'ep': {k: t['episodes'][k] for k in EP}, 'se': {k: t['seasons'][k] for k in SE},
            'pe': {k: t['people'][k] for k in PE if k in t['people']},
            'otd': {x: t['days'][fp(x)][0] for x in OT if fp(x) in t['days']},
            'votd': bible(lang, t['books']) if t['books'] else None,
            'prx': prayers(lang),
            'qx': quotes(lang),
            'sx': saints(lang),
            'plx': places(lang),
            'cox': councils(lang),
            'epx': sorted(f[:-4] for f in os.listdir(os.path.join(SRC, 'ep', lang)) if f.endswith('.txt')) if os.path.isdir(os.path.join(SRC, 'ep', lang)) else []}
    return '__L10N(' + json.dumps(data, ensure_ascii=False, separators=(',', ':')) + ');\n'

def main():
    check = '--check' in sys.argv
    os.makedirs(OUT, exist_ok=True)
    for lang in LANGS:
        if not os.path.exists(os.path.join(SRC, lang + '.txt')): continue
        out = [(lang + '.js', build(lang))]
        lx = lect(lang)
        if lx: out.append(('lect-' + lang + '.js', '__L10NLECT(' + json.dumps({'lang': lang, 't': lx}, ensure_ascii=False, separators=(',', ':')) + ');\n'))
        for name, js in out:
            p = os.path.join(OUT, name)
            if check:
                if not os.path.exists(p) or open(p, encoding='utf-8').read() != js: sys.exit('l10n: site/l10n/%s is out of date; run python3 tools/l10n.py' % name)
            else:
                open(p, 'w', encoding='utf-8').write(js); print('site/l10n/' + name)

if __name__ == '__main__':
    main()
