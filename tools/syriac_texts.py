"""The Syriac Fathers in the early Christian texts library (site/bible/texts/): Ephrem the Syrian and Aphrahat.

    python3 tools/syriac_texts.py <folder>

The folder must hold
    npnf213.xml        https://www.ccel.org/ccel/schaff/npnf213.xml  (Nicene and Post-Nicene Fathers, 2nd series,
                       vol. 13, 1898; translations by J. B. Morris, A. Edward Johnston and J. Gwynn; public domain)
    sc/<n>.xml         the Digital Syriac Corpus TEI files of Aphrahat's Demonstrations,
                       https://raw.githubusercontent.com/srophe/syriac-corpus/master/data/tei/<n>.xml for n = 1…24
                       (Parisot's text, Patrologia Syriaca I, 1894-1907, public domain; TEI edition by James E. Walters,
                       CC BY 4.0)

Writes ephrem-nat.js, ephrem-epiph.js, ephrem-pearl.js, aphrahat.js and aphrahat.orig.js, and adds the four works to
index.js (replacing them if they are there already). Uses the paragraph renderer of tools/fathers_texts.py, so
scripture references become links and the translators' notes become footnotes.
"""
import html, json, os, re, sys
sys.argv = sys.argv[:2]
from fathers_texts import render, clean, roman, OUT
from bs4 import BeautifulSoup

SRC = sys.argv[1] if len(sys.argv) > 1 else '.'
NPNF = {'ed': 'Nicene and Post-Nicene Fathers, second series, vol. 13, ed. Philip Schaff and Henry Wace (1898)', 'src': 'https://www.ccel.org/ccel/schaff/npnf213',
        'brackets': 'Square brackets mark words supplied by the translators. Notes are the translators’ and editors’.'}
WORKS = [
 ('ephrem-nat', 'Ephrem the Syrian', 'Hymns on the Nativity', 'Ephrem, Nat.', 'c. 360–373', 'iii.v', 'J. B. Morris'),
 ('ephrem-epiph', 'Ephrem the Syrian', 'Hymns for the Feast of the Epiphany', 'Ephrem, Epiph.', '4th century (attributed; some hymns may be later)', 'iii.vi', 'A. Edward Johnston'),
 ('ephrem-pearl', 'Ephrem the Syrian', 'The Pearl: Seven Hymns on the Faith', 'Ephrem, Pearl', 'c. 360–373', 'iii.vii', 'J. B. Morris'),
 ('aphrahat', 'Aphrahat, “the Persian Sage”', 'Select Demonstrations', 'Aphrahat, Dem.', '336–345 (dated by the author)', 'iii.ix', 'J. Gwynn'),
]

def chapters(x, divid, wid):
    a = x.find('id="%s"' % divid); a = x.rfind('<div2', 0, a); b = x.find('<div2 ', a + 10)
    soup = BeautifulSoup(x[a:b if b > 0 else len(x)], 'html.parser')
    chs = []
    for d in soup.find_all('div3'):
        title = d.get('title', '')
        if title.lower().startswith('title page'): continue
        head = ' '.join(p.get_text(' ') for p in d.find_all('p', class_=['c30', 'c16']) if not p.find_parent('note'))
        head = re.sub(r'\s+', ' ', head).strip()
        if wid == 'aphrahat':
            m = re.search(r'Demonstration\s+([IVXL]+)\.?\s*[—-]*\s*(.*)', head)
            if m: n, t = str(roman(m.group(1))), re.sub(r'\s+', ' ', m.group(2)).strip().rstrip('. ')
            else: n, t = '0', 'Letter of an inquirer'
        else:
            m = re.search(r'Hymn\s+([IVXL]+)\.?\s*(.*)', head) or re.search(r'Hymn\s+([IVXL]+)', title)
            n = str(roman(m.group(1))) if m else str(len(chs) + 1)
            t = (m.group(2).strip().rstrip('.') if m and m.lastindex > 1 else '')
            if t.startswith('('): t = ''
        ch = {'n': n, 't': t, 'p': [], 'fn': []}
        for el in d.find_all('p'):
            if el.find_parent('note') or set(el.get('class') or []) & {'c16', 'c30', 'c53', 'c54', 'c7', 'Centered'}: continue
            s = clean(render(el, ch['fn']))
            if not s or re.fullmatch(r'[—–\- ]+', re.sub(r'<[^>]+>', '', s)): continue
            s = re.sub(r'^((?:<[^>]+>)*)(\d+)\.\s', lambda mm: mm.group(1) + '<b class="ft-sec" data-sec="%s">%s.</b> ' % (mm.group(2), mm.group(2)), s)
            ch['p'].append(s)
        if ch['p']: chs.append(ch)
    return chs

def syriac(n):
    p = os.path.join(SRC, 'sc', '%d.xml' % n)
    x = open(p, encoding='utf-8').read()
    body = x[x.index('<body'):]
    out = []
    for m in re.finditer(r'<div type="section" n="(\d+)">(.*?)</div>', body, re.S):
        t = ' '.join(re.sub(r'<[^>]+>', ' ', pp) for pp in re.findall(r'<p[^>]*>(.*?)</p>', m.group(2), re.S))
        t = html.unescape(re.sub(r'\s+', ' ', t)).strip()
        if t: out.append([m.group(1), t])
    return out

def main():
    x = open(os.path.join(SRC, 'npnf213.xml'), encoding='utf-8').read()
    idxp = os.path.join(OUT, 'index.js')
    s = open(idxp, encoding='utf-8').read()
    cat = json.loads(s[s.index('(') + 1:s.rindex(')')])
    ids = [w[0] for w in WORKS]
    cat = [c for c in cat if c['id'] not in ids]
    for wid, author, title, cite, date, div, tr in WORKS:
        chs = chapters(x, div, wid)
        assert chs, wid
        open(os.path.join(OUT, wid + '.js'), 'w', encoding='utf-8').write('__FT(' + json.dumps({'id': wid, 'ch': chs}, ensure_ascii=False, separators=(',', ':')) + ');\n')
        words = sum(len(re.sub(r'<[^>]+>', ' ', p).split()) for c in chs for p in c['p'])
        e = {'id': wid, 'author': author, 'title': title, 'cite': cite, 'date': date, 'ed': NPNF['ed'], 'tr': tr, 'src': NPNF['src'], 'brackets': NPNF['brackets'],
             'chapters': [[c['n'], c['t'], 0] for c in chs], 'words': words}
        if wid == 'aphrahat':
            o = {'id': 'aphrahat', 'lang': 'syr', 'ed': 'J. Parisot, Aphraatis Sapientis Persae Demonstrationes, Patrologia Syriaca I (Paris, 1894–1907)',
                 'lic': 'Syriac text in the public domain; TEI edition by James E. Walters, Digital Syriac Corpus, CC BY 4.0',
                 'note': 'The numbered sections of the Syriac match the English. The opening of the inquirer’s letter is lost in Syriac (it survives in Armenian), so the translation begins earlier than the Syriac.',
                 'ch': {c['n']: syriac(24 if c['n'] == '0' else int(c['n'])) for c in chs}}
            open(os.path.join(OUT, 'aphrahat.orig.js'), 'w', encoding='utf-8').write('__FTO(' + json.dumps(o, ensure_ascii=False, separators=(',', ':')) + ');\n')
            e['orig'] = 'syr'
        cat.append(e)
        print('%-13s %3d chapters %7d words' % (wid, len(chs), words))
    open(idxp, 'w', encoding='utf-8').write('__FTI(' + json.dumps(cat, ensure_ascii=False, indent=0) + ');\n')

if __name__ == '__main__':
    main()
