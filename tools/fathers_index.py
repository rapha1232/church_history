"""The Church Fathers (#ref-writers): one entry per writer, joining the people directory, the early Christian texts
library and the Fathers' commentary on the Bible. Writes src/data/FATHERS.json.

    python3 tools/fathers_index.py          # rebuild
    python3 tools/fathers_index.py --check  # fail if it is out of date (used by tests/build_check.sh)

For each writer with at least MIN excerpts in site/bible/fath/ (or a work in site/bible/texts/):
  n      number of excerpts on the Bible        d   dates as the commentary gives them ("l" lived / "w" wrote)
  p      the person in the people directory      tx  ids of their works in the texts library
  bk     excerpts per book, in Bible order       wk  their most-quoted works [title, excerpts]
  ch     the chapters they comment on most [book, chapter, excerpts]
  y      a year for ordering (from the people directory, else from the dates)
"""
import json, os, re, sys, unicodedata
from collections import Counter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
FATH = os.path.join(ROOT, 'site', 'bible', 'fath')
TEXTS = os.path.join(ROOT, 'site', 'bible', 'texts', 'index.js')
OUT = os.path.join(ROOT, 'src', 'data', 'FATHERS.json')
MIN = 20
GROUPS = ['law', 'hist', 'wis', 'proph', 'gosp', 'epis', 'dc']
# the commentary's names → the people directory's ids, where the names differ
PERSON = {'Gregory the Dialogist': 'p-gregory-i-the-great', 'Cyprian': 'p-cyprian-of-carthage', 'Irenaeus': 'p-irenaeus-of-lyons', 'Hippolytus of Rome': 'p-hippolytus',
          'Origen of Alexandria': 'p-origen', 'Athanasius of Alexandria': 'p-athanasius', 'Leo the Great': 'p-leo-i-the-great', 'John Damascene': 'p-john-of-damascus',
          'Aphrahat the Persian Sage': 'p-aphrahat', 'Theophylact of Ohrid': 'p-theophylact-of-ohrid'}
# the texts library's author names → the commentary's
TEXT_AUTHOR = {'Cyprian of Carthage': 'Cyprian', 'Irenaeus of Lyons': 'Irenaeus', 'Aphrahat, “the Persian Sage”': 'Aphrahat the Persian Sage', 'Athanasius of Alexandria': 'Athanasius of Alexandria'}
NOT_PEOPLE = {'Apostolic Constitutions', 'Glossa Ordinaria', 'Pseudo-Chrysostom', 'Pseudo-Jerome', 'Ancient Greek Expositor', 'Shepherd of Hermas'}

CANON = ('GEN EXO LEV NUM DEU JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST JOB PSA PRO ECC SOL ISA JER LAM EZE DAN HOS JOE AMO OBA JON MIC NAH HAB '
         'ZEP HAG ZEC MAL TOB JDT WIS SIR BAR 1MA 2MA MAT MAR LUK JOH ACT ROM 1CO 2CO GAL EPH PHI COL 1TH 2TH 1TI 2TI TIT PHM HEB JAM 1PE 2PE 1JO 2JO 3JO JUD REV').split()

def norm(s): return unicodedata.normalize('NFD', s).encode('ascii', 'ignore').decode().lower()
def slug(s): return re.sub(r'[^a-z0-9]+', '-', norm(s)).strip('-')
def load(p):
    s = open(p, encoding='utf-8').read(); return s[s.index('(') + 1:s.rindex(')')]

def title(t):
    """A work's title without its book, chapter or section number, in title case if the source shouts it."""
    t = str(t).strip()
    if t == 'Catena Aurea by Aquinas': return 'Quoted in Aquinas, Catena Aurea'
    t = re.sub(r'^(Irenaeus|Hippolytus|Victorinus|Methodius|Peter of Alexandria)\s+(?=[A-Z])', '', t)   # "Methodius From the Discourse…"
    for _ in range(3):
        u = re.sub(r'[\s,.]*\b(?:(?:Book|Chapter|Section)\s*)?[IVXLC\d]+[\s.,:–-]*$', '', t).strip(' ,.')
        if not u: break
        t = u
        t = re.sub(r'[\s,]+\b(Book|Chapters?|Sections?|Canon|Part|Etc|Oration)$', '', t).strip(' ,.-')
    t = re.sub(r'^Treatise [IVXLC]+\.?\s+', '', t)
    if t.isupper(): t = re.sub(r"\b(Of|The|On|And|In|To|A|An|For|Against|Concerning)\b", lambda m: m.group(1).lower(), t.title()).replace("'S", "'s")
    if t in ('Letter', 'Sermon', 'Epistle', 'Homily', 'Fragment'): t = 'Letters' if t == 'Letter' else 'Homilies' if t == 'Homily' else t + 's'
    return t[:1].upper() + t[1:] if t else ''

def year(d):
    m = re.search(r'(\d{3,4})', d or ''); c = re.search(r'(\d+)(?:st|nd|rd|th) century', d or '')
    return int(m.group(1)) if m else (int(c.group(1)) - 1) * 100 + 50 if c else 9999

def build():
    order = []; book = {}; work = {}; chap = {}; n = Counter(); dates = {}
    for g in GROUPS:
        s = open(os.path.join(FATH, g + '.js'), encoding='utf-8').read()
        for m in re.finditer(r'__FATH\("([0-9A-Z]{3})",', s):
            b = m.group(1); chs = json.JSONDecoder().raw_decode(s, m.end())[0]
            if b not in order: order.append(b)
            for c, ex in chs:
                for e in ex:
                    a = e[2]; n[a] += 1
                    book.setdefault(a, Counter())[b] += 1
                    wt = title(e[3])
                    if wt: work.setdefault(a, Counter())[wt] += 1
                    chap.setdefault(a, Counter())[(b, c)] += 1
                    if a not in dates and len(e) > 5: dates[a] = [e[5], e[6] if len(e) > 6 else 'l']
    X = json.load(open(os.path.join(ROOT, 'src', 'data', 'X.json'), encoding='utf-8'))['people']
    byname = {v['name']: k for k, v in X.items()}
    cat = json.loads(load(TEXTS))
    tx = {}
    for w in cat: tx.setdefault(TEXT_AUTHOR.get(w['author'], w['author']), []).append(w['id'])
    out = []
    for a in sorted(set(k for k, v in n.items() if v >= MIN) | set(k for k in tx if k in n)):
        pid = PERSON.get(a) or byname.get(a)
        p = X.get(pid) if pid else None
        y = (p.get('dd') or p.get('b')) if p else None
        e = {'id': slug(a), 'n': a, 'c': n[a], 'd': dates.get(a, ['', 'l']), 'y': y if y is not None else year(dates.get(a, [''])[0]),
             'bk': [[b, book[a][b]] for b in order if book[a][b]],
             'wk': [[t, c] for t, c in work.get(a, Counter()).most_common(8)],
             'ch': [[b, c, k] for (b, c), k in sorted(chap[a].items(), key=lambda kv: (-kv[1], order.index(kv[0][0]), kv[0][1]))[:10]]}
        if pid and p: e['p'] = pid
        if a in tx: e['tx'] = tx[a]
        if a in NOT_PEOPLE: e['w'] = 1
        out.append(e)
    out.sort(key=lambda e: (e['y'], e['n']))
    canon = [b for b in CANON if b in order] + [b for b in order if b not in CANON]
    for e in out: e['bk'].sort(key=lambda x: canon.index(x[0]))
    order = canon
    return {'books': order, 'writers': out}

def main():
    s = json.dumps(build(), ensure_ascii=False, indent=1) + '\n'
    if '--check' in sys.argv:
        if not os.path.exists(OUT) or open(OUT, encoding='utf-8').read() != s:
            sys.exit('fathers_index.py: src/data/FATHERS.json is out of date; run python3 tools/fathers_index.py')
        return
    open(OUT, 'w', encoding='utf-8').write(s)
    d = json.loads(s)['writers']
    print('%d writers; %d in the people directory; %d with texts' % (len(d), sum(1 for w in d if w.get('p')), sum(1 for w in d if w.get('tx'))))

if __name__ == '__main__':
    main()
