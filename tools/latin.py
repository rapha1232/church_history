"""Builds site/bible/latin.js for the Latin primer (#ref-primer, roadmap P4-01): the 50 word forms that occur most often
in the Clementine Vulgate shipped in the app (site/bible/vul), each with how often it occurs and one verse that shows it,
in the Vulgate and in the Douay-Rheims (site/bible/dra), the English translation made from the Vulgate, with the
Douay-Rheims name of the book (site/bible/manifest.js).

  python3 tools/latin.py           write site/bible/latin.js
  python3 tools/latin.py --check   fail if it is out of date

The app has no Latin lexicon or tagged Latin text, so there are no glosses and no dictionary forms: the list counts the
forms as they are spelled (et, in, est, non...), and the verse with its Douay-Rheims beside it lets the reader see what
the word does. The example verse is the shortest New Testament verse that contains the form (the shortest in the Old
Testament for a form the New Testament lacks), ties broken by order in the Bible.
"""
import json, os, re, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + '/'
OUT = R + 'site/bible/latin.js'
NT = 'MAT MAR LUK JOH ACT ROM 1CO 2CO GAL EPH PHI COL 1TH 2TH 1TI 2TI TIT PHM HEB JAM 1PE 2PE 1JO 2JO 3JO JUD REV'.split()


def load(ed):
    out = []
    for f in ('ot1', 'ot2', 'nt'):
        for line in open(R + 'site/bible/%s/%s.js' % (ed, f), encoding='utf-8'):
            m = re.match(r'^__BIB\((.*)\);$', line.strip())
            if not m: continue
            x = json.loads('[' + m.group(1) + ']')
            for c, vs in x[-1]:
                for v, t in vs: out.append((x[-2], c, v, re.sub(r'<[^>]+>', '', t)))
    return out


def names():
    t = open(R + 'site/bible/manifest.js', encoding='utf-8').read()
    m = json.loads(t[t.index('(') + 1:t.rindex(')')])
    eds = m['eds'] if isinstance(m, dict) else m
    d = [e for e in eds if e['id'] == 'dra'][0]
    return {b[0]: b[2] for b in d['books']}


def build():
    nm = names()
    vul, dra = load('vul'), {(b, c, v): t for b, c, v, t in load('dra')}
    count, where = {}, {}
    for i, (b, c, v, t) in enumerate(vul):
        for w in set(re.findall(r'[^\W\d_]+', t.lower())):
            where.setdefault(w, []).append(i)
        for w in re.findall(r'[^\W\d_]+', t.lower()):
            count[w] = count.get(w, 0) + 1
    top = sorted(count, key=lambda w: (-count[w], w))[:50]
    words = []
    for w in top:
        cands = [i for i in where[w] if (vul[i][0], vul[i][1], vul[i][2]) in dra]
        nt = [i for i in cands if vul[i][0] in NT]
        i = min(nt or cands, key=lambda i: (len(vul[i][3]), i))
        b, c, v, t = vul[i]
        words.append([w, count[w], '%s~%d~%d' % (b, c, v), t, dra[(b, c, v)], '%s %d:%d' % (nm[b], c, v)])
    return '__LATIN(' + json.dumps({'total': sum(count.values()), 'words': words}, ensure_ascii=False, separators=(',', ':')) + ');\n'


if __name__ == '__main__':
    s = build()
    if '--check' in sys.argv:
        if not os.path.exists(OUT) or open(OUT, encoding='utf-8').read() != s:
            sys.exit('FAIL: site/bible/latin.js is out of date. Run python3 tools/latin.py and commit it.')
        print('latin: the 50 most frequent Vulgate word forms, each with a verse in the Vulgate and the Douay-Rheims')
    else:
        open(OUT, 'w', encoding='utf-8').write(s); print('wrote', OUT, len(s), 'bytes')
