"""Verse of the day in every edition the widgets offer.

Adds "x": {edition: text} to each entry of tools/verses.json (the WEB text stays in "t"), taken from the
app's own Bible files in site/bible/. Psalms are renumbered for the editions that follow the Greek and Latin
numbering, as the Bible reader does (src/js/bible.js, mapCh). An edition that lacks a verse is left out of
that entry, and the widget falls back to the WEB. Where an edition numbers a psalm verse differently,
"xc": {edition: [chapter, verse]} gives its own numbering, so a tap opens the verse in that edition.

  python3 tools/widget_verses.py           rewrite tools/verses.json
  python3 tools/widget_verses.py --check   fail if tools/verses.json is out of date
"""
import json, os, re, sys

R = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + '/'
OUT = R + 'tools/verses.json'
# widget edition -> Bible source folders, in the order they are searched
EDS = {'kjv': ['kjv'], 'dra': ['dra'], 'lxx': ['lxx', 'kjv'], 'vul': ['vul'], 'arb': ['arb'], 'lxxg': ['lxxg', 'grk']}
GREEKPS = {'dra', 'lxx', 'lxxg', 'vul'}


def heb_to_greek(c):
    if c <= 8 or c >= 148: return c
    if c in (9, 10): return 9
    if c <= 113: return c - 1
    if c in (114, 115): return 113
    if c == 116: return 114
    if c <= 146: return c - 1
    return 146


BOOKS = {}
def book(src, b):
    if (src, b) not in BOOKS:
        BOOKS[(src, b)] = None
        d = R + 'site/bible/' + src
        for f in sorted(os.listdir(d)) if os.path.isdir(d) else []:
            for m in re.finditer(r'__BIB\("[^"]+","(\w+)",(.*?)\);?\s*(?=__BIB\(|$)', open(d + '/' + f, encoding='utf-8').read(), re.S):
                BOOKS.setdefault((src, m.group(1)), None)
                if BOOKS[(src, m.group(1))] is None:
                    BOOKS[(src, m.group(1))] = {c: {v[0]: v[1] for v in vs} for c, vs in json.loads(m.group(2))}
    return BOOKS[(src, b)]


def text(src, b, c, a, z):
    """(text, chapter, first verse) in this source's numbering, or None."""
    data = book(src, b)
    if not data: return None
    if b == 'PSA' and src in GREEKPS:
        # Psalms the Greek numbering merges or splits are left to the WEB
        if c in (9, 10, 114, 115, 116, 147): return None
        heb = book('web', 'PSA').get(c) or {}
        c = heb_to_greek(c)
        # the Greek and Latin count a psalm's title as its own verse(s)
        shift = max(0, len(data.get(c) or {}) - len(heb))
        a, z = a + shift, z + shift
    ch = data.get(c) or {}
    parts = [ch.get(v) for v in range(a, z + 1)]
    if not all(parts): return None
    return re.sub(r'\s+', ' ', ' '.join(re.sub(r'[¶\[\]]', '', p) for p in parts)).strip(), c, a


def build():
    vs = json.load(open(OUT, encoding='utf-8'))
    for e in vs:
        m = re.search(r':(\d+)(?:-(\d+))?$', e['r'])
        a = int(m.group(1)); z = int(m.group(2) or a)
        x, xc = {}, {}
        for ed, srcs in EDS.items():
            for src in srcs:
                t = text(src, e['b'], e['c'], a, z)
                if t:
                    x[ed] = t[0]
                    if (t[1], t[2]) != (e['c'], a): xc[ed] = [t[1], t[2]]
                    break
        e['x'] = x
        e.pop('xc', None)
        if xc: e['xc'] = xc
    return vs


def dump(vs): return json.dumps(vs, ensure_ascii=False, separators=(',', ':'))


if __name__ == '__main__':
    new = dump(build())
    if '--check' in sys.argv:
        if open(OUT, encoding='utf-8').read() != new:
            sys.exit('tools/verses.json is out of date: run python3 tools/widget_verses.py')
        sys.exit(0)
    open(OUT, 'w', encoding='utf-8').write(new)
    vs = json.loads(new)
    print(len(vs), 'verses;', {ed: sum(1 for v in vs if ed in v['x']) for ed in EDS})
