"""Builds site/bible/syriac.js for the Syriac primer (#ref-primer, roadmap P4-01): the 50 lexemes (dictionary words)
that occur most often in the Peshitta New Testament, each with how often it occurs and one verse that shows it, in
Syriac and in the King James Version (site/bible/kjv), and the Lord's Prayer (Matthew 6:9-13) word by word.

  python3 tools/syriac.py PATH/TO/syrnt   write site/bible/syriac.js from a checkout of github.com/ETCBC/syrnt
  python3 tools/syriac.py --check         check the shipped file against the app's KJV and itself

The Syriac text and its lexemes come from the ETCBC/syrnt Text-Fabric dataset (MIT; the Peshitta text is in the public
domain; the lexical database is SEDRA by George A. Kiraz and James W. Bennett), read with the text-fabric package.
SEDRA gives no English glosses in that dataset, so, as in the Latin primer, there are no glosses: each word has the
shortest verse that contains it (ties broken by order in the New Testament) with the KJV beside it. The prefixes d-, w-,
b- and l-, written joined to the next word, are not lexemes of their own in SEDRA and are not counted. --check needs
neither the dataset nor text-fabric: it checks that every example form is in its verse, that every form in the Lord's
Prayer is a word of the verse, and that the English is the app's KJV text of that verse.
"""
import json, os, re, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + '/'
OUT = R + 'site/bible/syriac.js'
BOOKS = {'Matthew': 'MAT', 'Mark': 'MAR', 'Luke': 'LUK', 'John': 'JOH', 'Acts': 'ACT', 'Romans': 'ROM',
         '1_Corinthians': '1CO', '2_Corinthians': '2CO', 'Galatians': 'GAL', 'Ephesians': 'EPH', 'Philippians': 'PHI',
         'Colossians': 'COL', '1_Thessalonians': '1TH', '2_Thessalonians': '2TH', '1_Timothy': '1TI', '2_Timothy': '2TI',
         'Titus': 'TIT', 'Philemon': 'PHM', 'Hebrews': 'HEB', 'James': 'JAM', '1_Peter': '1PE', '2_Peter': '2PE',
         '1_John': '1JO', '2_John': '2JO', '3_John': '3JO', 'Jude': 'JUD', 'Revelation': 'REV'}


def kjv():
    out, names = {}, {}
    for line in open(R + 'site/bible/kjv/nt.js', encoding='utf-8'):
        m = re.match(r'^__BIB\((.*)\);$', line.strip())
        if not m: continue
        x = json.loads('[' + m.group(1) + ']')
        for c, vs in x[-1]:
            for v in vs: out[(x[-2], c, v[0])] = re.sub(r'<[^>]+>', '', v[1])
    t = open(R + 'site/bible/manifest.js', encoding='utf-8').read()
    m = json.loads(t[t.index('(') + 1:t.rindex(')')])
    for b in [e for e in m['eds'] if e['id'] == 'kjv'][0]['books']: names[b[0]] = b[2]
    return out, names


def build(path):
    from tf.fabric import Fabric
    api = Fabric(locations=os.path.join(path, 'tf/0.1'), silent=True).load('book chapter verse word lexeme', silent=True)
    F, L, T = api.F, api.L, api.T
    en, nm = kjv()
    verses = []                                     # (code, chapter, verse, [(form, lexeme)])
    for v in F.otype.s('verse'):
        b, c, n = T.sectionFromNode(v)
        verses.append((BOOKS[b], c, n, [(F.word.v(w), F.lexeme.v(w)) for w in L.d(v, otype='word')]))
    count, where = {}, {}
    for i, (b, c, n, ws) in enumerate(verses):
        for f, x in ws:
            count[x] = count.get(x, 0) + 1
            where.setdefault(x, [])
            if not where[x] or where[x][-1] != i: where[x].append(i)
    total = sum(count.values())
    words = []
    for x in sorted(count, key=lambda x: (-count[x], x))[:50]:
        i = min((i for i in where[x] if verses[i][:3] in en), key=lambda i: (len(' '.join(f for f, _ in verses[i][3])), i))
        b, c, n, ws = verses[i]
        words.append([x, count[x], [f for f, y in ws if y == x][0], ' '.join(f for f, _ in ws), '%s~%d~%d' % (b, c, n),
                      en[(b, c, n)], '%s %d:%d' % (nm[b], c, n)])
    prayer = [[n, [[f, x] for f, x in ws], en[(b, c, n)]] for b, c, n, ws in verses if b == 'MAT' and c == 6 and 9 <= n <= 13]
    d = {'total': total, 'lexemes': len(count), 'words': words, 'prayer': prayer}
    return '__SYRIAC(' + json.dumps(d, ensure_ascii=False, separators=(',', ':')) + ');\n'


def check():
    t = open(OUT, encoding='utf-8').read()
    d = json.loads(t[t.index('(') + 1:t.rindex(')')])
    en, _ = kjv()
    bad = []
    if len(d['words']) != 50: bad.append('%d words, not 50' % len(d['words']))
    syr = re.compile(r'^[ܐ-ݏ܀-܏]+$')
    for x, n, f, v, ref, e, label in d['words']:
        b, c, vn = ref.split('~')
        if not syr.match(x) or not syr.match(f): bad.append('not Syriac: ' + x)
        if f not in v.split(' '): bad.append('%s: %s is not in %s' % (x, f, ref))
        if en.get((b, int(c), int(vn))) != e: bad.append('%s: the English of %s is not the KJV text' % (x, ref))
    if [v[0] for v in d['prayer']] != [9, 10, 11, 12, 13]: bad.append('the Lord\'s Prayer is not Matthew 6:9-13')
    for n, ws, e in d['prayer']:
        if en.get(('MAT', 6, n)) != e: bad.append('Matthew 6:%d is not the KJV text' % n)
        if not all(syr.match(f) and syr.match(x) for f, x in ws): bad.append('Matthew 6:%d: not Syriac' % n)
    if bad: sys.exit('FAIL: site/bible/syriac.js:\n  ' + '\n  '.join(bad))
    print('syriac: the 50 most frequent Peshitta lexemes, each form in its verse, the English the app\'s KJV')


if __name__ == '__main__':
    if '--check' in sys.argv: check()
    elif len(sys.argv) == 2:
        s = build(sys.argv[1]); open(OUT, 'w', encoding='utf-8').write(s); print('wrote', OUT, len(s), 'bytes')
    else: sys.exit(__doc__)
