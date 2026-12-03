"""Authenticity and order of the Fathers' commentary on the Bible (site/bible/fath/*.js). Audit INT-01, INT-02, BUG-05.

Each excerpt is [v1, v2, author, work, text, date, date kind]. This tool:
  1. gives pseudonymous works their own author ("Epistle of Pseudo-Ignatius to the Tarsians" is by Pseudo-Ignatius,
     not by Ignatius of Antioch), and names the Church of Smyrna for the Martyrdom of Polycarp;
  2. adds an eighth field, the authenticity code:
       g  genuine (including works whose authorship is accepted with open questions)
       v  quoted through a later compilation (the Catena Aurea, a later writer) rather than from the work itself
       d  authorship disputed or doubtful
       s  pseudonymous: written later under the author's name
  3. orders the excerpts on each verse: genuine first, then via, disputed, pseudonymous; within each, by the date of the
     work (not of the person whose name it bears), earliest first.

    python3 tools/fathers_auth.py          # rewrite site/bible/fath/*.js
    python3 tools/fathers_auth.py --check  # fail if they are not up to date (used by tests/build_check.sh)

tools/fathers.py calls classify() and order() when it regenerates the commentary from its source database, so a fresh
build and this tool agree. Running this tool twice changes nothing.
"""
import json, os, re, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
FATH = os.path.join(ROOT, 'site', 'bible', 'fath')
RANK = {'g': 0, 'v': 1, 'd': 2, 's': 3}
PSEUDO_NAMES = {'Ignatius': 'Pseudo-Ignatius', 'Tertullian': 'Pseudo-Tertullian', 'Cyprian': 'Pseudo-Cyprian', 'Clement': 'Pseudo-Clement',
                'Chrysostom': 'Pseudo-Chrysostom', 'Augustine': 'Pseudo-Augustine', 'Jerome': 'Pseudo-Jerome', 'Origen': 'Pseudo-Origen',
                'Dionysius': 'Pseudo-Dionysius the Areopagite', 'Justin': 'Pseudo-Justin', 'Athanasius': 'Pseudo-Athanasius'}


def classify(author, work):
    """(author, code) for one excerpt."""
    a, w = author or '', work or ''
    m = re.search(r'Pseudo-(\w+)', w)
    if m: return PSEUDO_NAMES.get(m.group(1), 'Pseudo-' + m.group(1)), 's'
    if a.startswith('Pseudo-'): return a, 's'
    if a == 'Apostolic Constitutions': return a, 's'   # a 4th-century church order presented as the apostles' own
    if 'Catena Aurea' in w: return a, 'v'
    if a == 'Polycarp of Smyrna' and re.search(r'Martyrdom', w, re.I): return 'Church of Smyrna', 'g'
    if a == 'Ignatius of Antioch' and re.search(r"Origen", w): return a, 'v'
    if re.search(r'Dionysius (Syrus|Barsalibi)', w): return a, 'v'
    if re.search(r'Spurious', w, re.I): return a, 's'
    if re.search(r'Dubious|Doubtful', w, re.I): return a, 'd'
    if a == 'Hippolytus of Rome' and re.search(r'Refutation', w, re.I): return a, 'd'   # authorship debated (INT-03)
    return a, 'g'


def year(label):
    """A sortable year from a date label: 'c. 206–212' -> 206, '4th century' -> 350, 'd. c. 110' -> 110; unknown last."""
    s = str(label or '')
    m = re.search(r'(\d+)(?:st|nd|rd|th)\s*(?:–\s*\d+(?:st|nd|rd|th)\s*)?centur', s)
    if m: return (int(m.group(1)) - 1) * 100 + 50
    m = re.search(r'\d{2,4}', s)
    if m:
        y = int(m.group(0))
        return -y if re.search(r'\bBC\b', s) else y
    return 9999


def code(e):
    return e[7] if len(e) > 7 and e[7] in RANK else 'g'


def order(excerpts):
    """Stable order within each verse start: by authenticity rank, then by the work's date."""
    out, i = [], 0
    while i < len(excerpts):
        j = i
        while j < len(excerpts) and excerpts[j][0] == excerpts[i][0]: j += 1
        out += sorted(excerpts[i:j], key=lambda e: (RANK[code(e)], year(e[5] if len(e) > 5 else '')))
        i = j
    return out


def fix(e):
    au, c = classify(e[2], e[3])
    e = list(e[:7]) + [None] * (7 - len(e[:7]))
    e[2] = au
    if c == 's' and au == 'Pseudo-Ignatius': e[5], e[6] = '4th century', 'l'
    return e + [c]


def process(text):
    out = []
    for line in text.splitlines():
        m = re.match(r'^__FATH\(("[^"]+"),(.*)\);$', line)
        if not m: out.append(line); continue
        data = json.loads(m.group(2))
        data = [[ch, order([fix(e) for e in ex])] for ch, ex in data]
        out.append('__FATH(%s,%s);' % (m.group(1), json.dumps(data, ensure_ascii=False, separators=(',', ':'))))
    return '\n'.join(out)


def main():
    check = '--check' in sys.argv
    stale = []
    for fn in sorted(os.listdir(FATH)):
        if not fn.endswith('.js'): continue
        p = os.path.join(FATH, fn)
        old = open(p, encoding='utf-8').read()
        new = process(old)
        if old.rstrip('\n') != new.rstrip('\n'):
            stale.append(fn)
            if not check: open(p, 'w', encoding='utf-8').write(new if not old.endswith('\n') else new + '\n')
    if check and stale:
        print('FAIL: site/bible/fath/ needs python3 tools/fathers_auth.py (%s)' % ', '.join(stale)); sys.exit(1)
    # the rule the audit asked for: nothing whose title says Pseudo- is shown under a genuine author's name
    bad = 0
    for fn in os.listdir(FATH):
        for line in open(os.path.join(FATH, fn), encoding='utf-8'):
            m = re.match(r'^__FATH\("[^"]+",(.*)\);$', line.strip())
            if not m: continue
            for ch, ex in json.loads(m.group(1)):
                for e in ex:
                    if 'Pseudo-' in e[3] and not e[2].startswith('Pseudo-'): bad += 1
                    if len(e) < 8 or e[7] not in RANK: bad += 1
    if bad:
        print('FAIL: %d excerpts lack an authenticity code or carry a pseudonymous work under a genuine name' % bad); sys.exit(1)
    if not check: print('updated', len(stale), 'files')


if __name__ == '__main__':
    main()
