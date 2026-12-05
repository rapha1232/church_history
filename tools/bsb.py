"""Add the Berean Standard Bible to the Bible library (roadmap P1-01).

Usage: python3 tools/bsb.py path/to/bsb.txt

The text is the BSB as published at https://bereanbible.com/bsb.txt (tab-separated: "Genesis 1:1<TAB>text"). The
Berean Standard Bible was dedicated to the public domain in April 2023 (https://berean.bible/licensing.htm). Its
publishers ask that the text be credited and that a modified text not be called the BSB, so it is shipped exactly as
given: no word is changed.

Verses the BSB leaves out of the text and notes in a footnote (Matthew 17:21, Acts 8:37 and the like) are empty in
the source file; they are left out here too, as the BSB prints them (the verse number is skipped). The source has no
footnotes, so the footnote wording is not shown.

This writes site/bible/bsb/{ot1,ot2,nt}.js in the same format as the other editions and adds (or replaces) the
"bsb" edition in src/data/BIBMAN.json, in the order of the KJV books.
"""
import json, os, re, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + '/'
MAN = R + 'src/data/BIBMAN.json'
OUT = R + 'site/bible/bsb/'


def parse(path):
    """-> ([book names in file order], {name: {chapter: [[verse, text]]}}, number of verses, [empty verse refs])"""
    order, books, n, empty = [], {}, 0, []
    for line in open(path, encoding='utf-8-sig'):
        p = line.rstrip('\n').split('\t')
        m = re.match(r'^(.+) (\d+):(\d+)$', p[0]) if len(p) == 2 else None
        if not m: continue
        name, c, v, t = m.group(1), int(m.group(2)), int(m.group(3)), p[1].replace('\xa0', ' ').strip()
        if name not in books: order.append(name); books[name] = {}
        books[name].setdefault(c, [])
        if not t: empty.append(p[0]); continue
        books[name][c].append([v, t]); n += 1
    return order, books, n, empty


def main(path):
    order, data, n, empty = parse(path)
    man = json.load(open(MAN, encoding='utf-8'))
    kjv = next(e for e in man['eds'] if e['id'] == 'kjv')
    assert len(order) == len(kjv['books']) == 66, 'expected 66 books, found %d' % len(order)
    files, books = {}, []
    for name, (code, _, kname, kch, sec) in zip(order, kjv['books']):
        chs = data[name]
        assert max(chs) == kch, '%s: %d chapters, KJV has %d' % (name, max(chs), kch)
        files.setdefault(man['sgrp'][man['grp'][code]], []).append(
            '__BIB("bsb","%s",%s);' % (code, json.dumps([[c, chs[c]] for c in sorted(chs)], ensure_ascii=False, separators=(',', ':'))))
        books.append([code, 'bsb', kname, max(chs), sec])
    os.makedirs(OUT, exist_ok=True)
    for f, parts in files.items():
        open(OUT + f + '.js', 'w', encoding='utf-8').write('\n'.join(parts) + '\n')
    ed = {'id': 'bsb', 'name': 'Berean Standard Bible', 'short': 'BSB', 'trad': 'Protestant', 'year': '2016–2023 (modern English)', 'books': books,
          'note': 'A modern English translation from the Hebrew, Aramaic and Greek, with the 66-book Protestant canon, '
                  'dedicated to the public domain in 2023 and shown here unchanged. Verses that the BSB leaves out of the text '
                  'and gives only in a footnote, because the oldest manuscripts do not have them (Matthew 17:21, Acts 8:37 and '
                  'others), are skipped here as in the BSB; the World English Bible and the King James Version include them.'}
    eds = [e for e in man['eds'] if e['id'] != 'bsb']
    at = next(i for i, e in enumerate(eds) if e['id'] == 'web')
    man['eds'] = eds[:at] + [ed] + eds[at:]
    man['src']['bsb'] = 'The Holy Bible, Berean Standard Bible (BSB), public domain; BereanBible.com'
    json.dump(man, open(MAN, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    open(MAN, 'a').write('\n')
    print('bsb:', len(books), 'books,', n, 'verses;', len(empty), 'left out as in the BSB:', ', '.join(empty))


if __name__ == '__main__':
    main(sys.argv[1])
