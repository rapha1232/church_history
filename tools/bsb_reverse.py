"""The Berean Standard Bible in its own word order, with the Hebrew or Greek under each English phrase (roadmap P2-01,
the "reverse interlinear").

Usage:
  python3 tools/bsb_reverse.py path/to/bsb_tables.xlsx   build site/bible/bsbr/*.js
  python3 tools/bsb_reverse.py --check                    check the built files against the BSB text in the app

The source is the BSB translation tables (bsb_tables.xlsx, sheet "biblosinterlinear96") from
https://bereanbible.com/bsb_tables.xlsx. The Berean Bible's terms (https://berean.bible/terms.htm) say that all files
offered for download there, translation tables included, are dedicated to the public domain. The English is the BSB's
own wording; the original is the base text of the tables (the Westminster Leningrad Codex for the Hebrew, the
Nestle base text for the Greek), with the tables' transliteration and Strong's numbers. Nothing is reworded.

Each verse is a list of units in English order: [english, original, transliteration, strong, (strong, ...)].
  - english is the BSB phrase with its punctuation and quotation marks; "" when the tables give "-" (a word of the
    original that has no word of its own in the English, such as the Hebrew object marker), "vvv" or ". . ." (a word
    whose sense is given by another phrase of the verse). Words in [brackets] are the tables' mark for English
    words implied by the original; the brackets are kept.
  - an original word that the tables leave without English (its sense is carried by the phrase before it) is joined
    to the unit before it, and its Strong's number is added to that unit.
  - Strong's numbers are written as "H7225" or "G3588", the form the app's lexicons use.
Headings, cross references and footnotes in the tables are left out.

--check rebuilds every verse's English from the units and compares it, letters only, with the BSB edition shipped in
site/bible/bsb/, so the English shown in this mode is the BSB text and nothing else.
"""
import json, os, re, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + '/'
OUT = R + 'site/bible/bsbr/'
OT = 'GEN EXO LEV NUM DEU JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST JOB PSA PRO ECC SOL ISA JER LAM EZE DAN HOS JOE AMO OBA JON MIC NAH HAB ZEP HAG ZEC MAL'.split()
NT = 'MAT MAR LUK JOH ACT ROM 1CO 2CO GAL EPH PHI COL 1TH 2TH 1TI 2TI TIT PHM HEB JAM 1PE 2PE 1JO 2JO 3JO JUD REV'.split()
ALL = OT + NT
GROUPS = [('law', 'GEN EXO LEV NUM DEU'), ('hist', 'JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST'), ('wis', 'JOB PSA PRO ECC SOL'),
          ('proph', 'ISA JER LAM EZE DAN HOS JOE AMO OBA JON MIC NAH HAB ZEP HAG ZEC MAL'), ('gosp', 'MAT MAR LUK JOH ACT'),
          ('epis', 'ROM 1CO 2CO GAL EPH PHI COL 1TH 2TH 1TI 2TI TIT PHM HEB JAM 1PE 2PE 1JO 2JO 3JO JUD REV')]
GRP = {b: g for g, bs in GROUPS for b in bs.split()}
# columns of the sheet
C_ORIG, C_TR, C_SH, C_SG, C_REF, C_BQ, C_EN, C_PN, C_EQ = 5, 7, 10, 11, 12, 17, 18, 19, 22


def s(x):
    """plain text: the verse-number links the tables put inside some Psalm titles are dropped"""
    if x is None: return ''
    x = re.sub(r'<span class=\|reftext\|>.*?</span>', ' ', str(x))
    return re.sub(r'\s+', ' ', re.sub(r'<[^>]+>', '', x)).strip()


def build(path):
    import openpyxl
    ws = openpyxl.load_workbook(path, read_only=True)['biblosinterlinear96']
    books, names, book, c, v, cur = {}, [], None, 0, 0, None
    for i, r in enumerate(ws.iter_rows(values_only=True)):
        if i == 0:
            assert s(r[C_EN]) == 'BSB version' and s(r[C_REF]) == 'VerseId', 'unexpected columns'
            continue
        if r[C_REF]:
            m = re.match(r'^(.+) (\d+):(\d+)$', s(r[C_REF]))
            name, c, v = m.group(1), int(m.group(2)), int(m.group(3))
            if name not in names: names.append(name)
            book = ALL[names.index(name)]
            cur = []
            books.setdefault(book, {}).setdefault(c, []).append([v, cur])
        orig, en = s(r[C_ORIG]), r[C_EN]
        if not orig and en is None: continue
        st = ('H%d' % r[C_SH]) if r[C_SH] else ('G%d' % r[C_SG]) if r[C_SG] else ''
        en = s(re.sub(r'\bvvv\b|\. \. \.', ' ', s(en)))
        text = s(r[C_BQ]) + ('' if en == '-' else en) + s(r[C_PN]) + s(r[C_EQ])
        if r[C_EN] is None and cur:  # an original word with no English of its own: joined to the phrase before it
            u = cur[-1]
            u[1] = (u[1] + ' ' + orig).strip(); u[2] = (u[2] + ' ' + s(r[C_TR])).strip()
            if st and st not in u[3:]: u.append(st)
            u[0] = (u[0] + text).strip() if text else u[0]
            continue
        cur.append([text, orig, s(r[C_TR])] + ([st] if st else []))
    assert len(names) == 66, 'expected 66 books, found %d' % len(names)
    os.makedirs(OUT, exist_ok=True)
    files = {}
    for b in ALL:
        arr = [[ch, books[b][ch]] for ch in sorted(books[b])]
        files.setdefault(GRP[b], []).append('__BSBR(%s,%s);' % (json.dumps(b), json.dumps(arr, ensure_ascii=False, separators=(',', ':'))))
    for g, parts in files.items():
        open(OUT + g + '.js', 'w', encoding='utf-8').write('\n'.join(parts) + '\n')
        print(g, os.path.getsize(OUT + g + '.js') // 1024, 'KB')
    check()


def letters(t):
    return re.sub(r'[^a-z0-9]', '', re.sub(r'<[^>]+>', '', t).lower())


def loadjs(path, fn):
    out = {}
    for line in open(path, encoding='utf-8'):
        m = re.match(r'^' + fn + r'\((.*)\);$', line.strip())
        if not m: continue
        a = json.loads('[' + m.group(1) + ']')
        out[a[-2]] = a[-1]
    return out


def check():
    bsb = {}
    for f in ('ot1', 'ot2', 'nt'): bsb.update(loadjs(R + 'site/bible/bsb/%s.js' % f, '__BIB'))
    rev = {}
    for g, _ in GROUPS:
        p = OUT + g + '.js'
        if not os.path.exists(p): raise SystemExit('bsb_reverse: %s is missing; build it from bsb_tables.xlsx' % p)
        rev.update(loadjs(p, '__BSBR'))
    bad, n, units = [], 0, 0
    for b in ALL:
        txt = {(c, v): t for c, vs in bsb[b] for v, t in vs}
        for c, vs in rev[b]:
            for v, us in vs:
                n += 1; units += len(us)
                want = txt.get((c, v))
                got = letters(''.join(u[0] for u in us))
                if want is None:
                    if got: bad.append('%s %d:%d is not in the BSB edition' % (b, c, v))
                    continue
                if got != letters(want): bad.append('%s %d:%d' % (b, c, v))
    if bad:
        print('bsb_reverse: %d of %d verses differ from the BSB text:' % (len(bad), n), ', '.join(bad[:20]))
        sys.exit(1)
    print('bsb_reverse: %d verses, %d units; the English of every verse is the BSB text' % (n, units))


if __name__ == '__main__':
    if sys.argv[1:] == ['--check']: check()
    else: build(sys.argv[1])
