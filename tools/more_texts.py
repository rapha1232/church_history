"""More works for the early Christian texts library (site/bible/texts/): Eusebius, Augustine, Athanasius,
Tertullian, the Rule of Benedict and Egeria.

    python3 tools/more_texts.py <folder>

The folder must hold these CCEL files (CCEL marks each of them "Public Domain"):
    npnf201.xml   https://www.ccel.org/ccel/schaff/npnf201.xml   Eusebius, Church History, trans. A. C. McGiffert (NPNF 2.1, 1890)
    npnf101.xml   https://www.ccel.org/ccel/schaff/npnf101.xml   Augustine, Confessions, trans. J. G. Pilkington (NPNF 1.1, 1886)
    npnf204.xml   https://www.ccel.org/ccel/schaff/npnf204.xml   Athanasius, On the Incarnation (A. Robertson) and
                                                                Life of Antony (H. Ellershaw) (NPNF 2.4, 1892)
    anf03.xml     https://www.ccel.org/ccel/schaff/anf03.xml     Tertullian, The Prescription against Heretics, trans. P. Holmes (ANF 3, 1885)
    rule.xml      https://www.ccel.org/ccel/benedict/rule.xml    The Rule of Benedict, trans. Boniface Verheyen
    etheria.html  https://ccel.org/ccel/mcclure/etheria/files/etheria.html
                  The Pilgrimage of Etheria, ed. and trans. M. L. McClure and C. L. Feltoe (London: SPCK, 1919),
                  HTML transcription by A. K. M. Adam

Writes one <id>.js per work (books of long works are separate files, loaded on demand) and adds the works to
index.js, replacing them if they are there already. Works divided into books carry "set" (the name of the whole work)
and "book" (the book number), so the catalogue shows them as one row and citations read "Euseb. HE 3.39.4".
"unit": "section" names the divisions sections, not chapters; "zero" names division 0 (Preface, Prologue).
Uses the paragraph renderer of tools/fathers_texts.py: scripture references become links, notes become footnotes.
"""
import html, json, os, re, sys
sys.argv = sys.argv[:2]
from fathers_texts import render, clean, roman, OUT
from bs4 import BeautifulSoup, NavigableString

SRC = sys.argv[1] if len(sys.argv) > 1 else '.'
CCEL_BR = 'Square brackets mark words supplied by the translators. Notes are the translators’ and editors’.'

def src(vol, ed):
    return {'ed': ed, 'src': 'https://www.ccel.org/ccel/' + vol, 'brackets': CCEL_BR}

NPNF201 = src('schaff/npnf201', 'Nicene and Post-Nicene Fathers, second series, vol. 1, ed. Philip Schaff and Henry Wace (1890)')
NPNF101 = src('schaff/npnf101', 'Nicene and Post-Nicene Fathers, first series, vol. 1, ed. Philip Schaff (1886)')
NPNF204 = src('schaff/npnf204', 'Nicene and Post-Nicene Fathers, second series, vol. 4, ed. Philip Schaff and Henry Wace (1892)')
ANF03 = dict(src('schaff/anf03', 'Ante-Nicene Fathers, vol. 3, ed. Alexander Roberts and James Donaldson, American edition with notes by A. Cleveland Coxe (1885)'),
             brackets='Square brackets mark words supplied by the translator and remarks by the American editor, A. Cleveland Coxe (1885); they are not part of the ancient text.')
RULE = {'ed': 'The Holy Rule of St. Benedict, trans. Rev. Boniface Verheyen, OSB (St. Benedict’s Abbey, Atchison, Kansas)', 'src': 'https://www.ccel.org/ccel/benedict/rule',
        'brackets': 'References in brackets are the translator’s.'}
EGERIA = {'ed': 'The Pilgrimage of Etheria, ed. and trans. M. L. McClure and C. L. Feltoe (London: SPCK, 1919); transcription by A. K. M. Adam',
          'src': 'https://ccel.org/ccel/mcclure/etheria', 'brackets': 'The beginning and the end of the only manuscript are lost; dots mark the gaps. Square brackets are the translators’. The translators call the author “Etheria”; most scholars now call her Egeria.'}

EUS_BOOKS = ['iii.vi', 'iii.vii', 'iii.viii', 'iii.ix', 'iii.x', 'iii.xi', 'iii.xii', 'iii.xiii', 'iii.xv', 'iii.xvi']
CONF_BOOKS = ['I_1', 'II_1'] + ['vi.' + r for r in ('III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X', 'XI', 'XII', 'XIII')]
ROMAN = ['I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X', 'XI', 'XII', 'XIII']

# id, author, title, cite, date, translator, source, file, div id, extra
WORKS = []
for i, d in enumerate(EUS_BOOKS):
    WORKS.append(('euseb-he%d' % (i + 1), 'Eusebius of Caesarea', 'Church History, Book %s' % ROMAN[i], 'Euseb. HE', 'c. 313–325 (the final edition)',
                  'Arthur Cushman McGiffert', NPNF201, 'npnf201.xml', d, {'book': i + 1, 'set': 'Church History'}))
for i, d in enumerate(CONF_BOOKS):
    WORKS.append(('aug-conf%d' % (i + 1), 'Augustine of Hippo', 'Confessions, Book %s' % ROMAN[i], 'Aug. Conf.', 'c. 397–400',
                  'J. G. Pilkington', NPNF101, 'npnf101.xml', d, {'book': i + 1, 'set': 'Confessions'}))
WORKS += [
 ('ath-inc', 'Athanasius of Alexandria', 'On the Incarnation of the Word', 'Ath. Inc.', 'c. 318 or c. 335 (debated)', 'Archibald Robertson', NPNF204, 'npnf204.xml', 'vii.ii', {'idnum': True, 'unit': 'section'}),
 ('ath-antony', 'Athanasius of Alexandria', 'Life of Antony', 'Ath. V. Ant.', 'c. 360, soon after Antony’s death in 356', 'H. Ellershaw', NPNF204, 'npnf204.xml', 'xvi.ii', {'unit': 'section', 'zero': 'Preface'}),
 ('tert-praescr', 'Tertullian', 'The Prescription against Heretics', 'Tert. Praescr.', 'c. 200', 'Peter Holmes', ANF03, 'anf03.xml', 'v.iii', {}),
 ('benedict-rule', 'Benedict of Nursia', 'The Rule of Benedict', 'RB', 'c. 530–560', 'Boniface Verheyen', RULE, 'rule.xml', None, {'zero': 'Prologue'}),
 ('egeria', 'Egeria', 'The Pilgrimage of Egeria', 'Itin. Eg.', 'c. 381–384', 'M. L. McClure and C. L. Feltoe', EGERIA, 'etheria.html', None, {}),
]

def arabic(n):
    n = (n or '').strip().rstrip('.')
    if re.fullmatch(r'[IVXLC]+', n): return str(roman(n))
    if re.fullmatch(r'\d+(\s*[,\-–]\s*\d+)+', n):
        p = re.split(r'\s*[,\-–]\s*', n); return p[0] + '–' + p[-1]
    if re.fullmatch(r'\d+', n): return n
    return ''

def heading(p):
    """A paragraph that only repeats the chapter heading: no text of its own outside spans/italics, and short."""
    txt = re.sub(r'\s+', ' ', ''.join(t for t in p.find_all(string=True) if not t.find_parent('note'))).strip()
    if not txt or re.fullmatch(r'[—–\-_ .]+', txt): return True
    own = ''.join(str(c) for c in p.children if isinstance(c, NavigableString)).strip()
    if not own and len(txt.split()) < 40: return True
    if re.match(r'^Chapter\s+[IVXLC]+\.\s*—', txt) or re.match(r'^§\s*\d+\.', txt): return True   # the chapter or section heading again
    return bool(re.match(r'^(Chapter|Book|Section)\s+[IVXLC\d]+\b', txt)) and len(txt.split()) < 40

def body(ch, d, sections):
    for el in d.find_all('p'):
        if el.find_parent('note') or heading(el): continue
        s = clean(render(el, ch['fn']))
        if not s: continue
        if sections:
            s = re.sub(r'^((?:<[^>]+>)*)(\d+)\.\s', lambda mm: mm.group(1) + '<b class="ft-sec" data-sec="%s">%s.</b> ' % (mm.group(2), mm.group(2)), s)
        ch['p'].append(s)

def divided(x, divid, extra):
    a = x.find('id="%s"' % divid); a = x.rfind('<div', 0, a)
    lvl = int(x[a + 4]); b = x.find('<div%d ' % lvl, a + 10)
    soup = BeautifulSoup(x[a:b if b > 0 else len(x)], 'html.parser')
    top = soup.find('div%d' % lvl)
    chs = []
    for i, d in enumerate(top.find_all('div%d' % (lvl + 1), recursive=False)):
        title = re.sub(r'\s+', ' ', html.unescape(d.get('title', ''))).strip()
        if re.match(r'(title page|introduction|prologue|elucidation)', title, re.I) and not extra.get('keep_prologue'): continue
        n = arabic(str(roman(d['id'].split('.')[-1].upper()))) if extra.get('idnum') else arabic(d.get('n'))
        if not n and title.lower().startswith('preface'): n = '0'
        if not n:
            m = re.match(r'Chapter ([IVXLC]+)\b', title)
            n = str(roman(m.group(1))) if m else str(len(chs) + 1)
        t = re.sub(r'^(Chapter|Section)\s+[IVXLC\d]+\.?\s*[—–-]*\s*', '', title).strip().rstrip('.')
        t = t.replace('--', '—')
        ch = {'n': n, 't': t, 'p': [], 'fn': []}
        body(ch, d, True)
        if ch['p']: chs.append(ch)
    return chs

def rule(x):
    soup = BeautifulSoup(x[x.find('<ThML.body'):], 'html.parser')
    chs = []
    for d in soup.find_all('div1'):
        title = re.sub(r'\s+', ' ', d.get('title', '')).strip()
        if title == 'Prologue': n, t = '0', 'Prologue'
        else:
            m = re.match(r'Chapter ([IVXLC]+)\.?\s*(.*)', title)
            if not m: continue
            n, t = str(roman(m.group(1))), m.group(2).strip().rstrip('.')
        ch = {'n': n, 't': t, 'p': [], 'fn': []}
        body(ch, d, False)
        if ch['p']: chs.append(ch)
    return chs

def egeria(raw):
    s = raw.decode('latin-1').replace('\xe3', '—')   # the transcription's dashes are byte 0xE3
    s = s[s.find('(Much is wanting.)') + len('(Much is wanting.)'):s.rfind('<P CLASS="TH">')]
    s = re.sub(r'<FONT[^>]*FACE="spionic[^>]*>(.*?)</FONT>', r'[Greek: \1]', s, flags=re.S | re.I)
    pages = re.split(r'<hr>\s*(?:<\d+>)?', s, flags=re.I)
    paras, notes = [], []          # paras: [heading or None, text]; notes: per page lists
    HEAD = re.compile(r"^[A-Z][A-Z ,.'\-()]{3,}$")
    for pg in pages:
        fpos = re.search(r'(?:^|\n)\s*<SUP>\d+</SUP>\s', pg)
        main, foot = (pg[:fpos.start()], pg[fpos.start():]) if fpos else (pg, '')
        pnotes = {}
        for m in re.finditer(r'<SUP>(\d+)</SUP>\s*(.*?)(?=<SUP>\d+</SUP>|\Z)', foot, re.S):
            t = re.sub(r'<BR>|<P>', ' ', m.group(2), flags=re.I)
            pnotes[m.group(1)] = re.sub(r'\s+', ' ', t).strip()
        blocks = re.split(r'<P>|<BR>\s*\n', main, flags=re.I)
        first = True
        for b in blocks:
            t = re.sub(r'<SUP>(\d+)</SUP>', lambda m: '\x01%s\x02' % m.group(1), b)
            t = re.sub(r'<(?!/?I>)[^>]+>', ' ', t, flags=re.I)
            t = re.sub(r'\s+', ' ', html.unescape(t)).strip()
            if not t: continue
            t = re.sub(r'\x01(\d+)\x02', lambda m: '\x01%s\x02' % pnotes.get(m.group(1), ''), t)
            if HEAD.match(t) and t.strip() not in ('VIII',):
                paras.append([t.title().replace("'S", "'s").replace(' Of ', ' of ').replace(' The ', ' the ').replace(' To ', ' to ').replace(' And ', ' and ').replace(' At ', ' at ').replace(' Into ', ' into '), None]); first = False; continue
            cont = first and paras and paras[-1][1] is not None and (t[:1].islower() or not re.search(r'[.?!:"”)\]]$', paras[-1][1]))
            if cont: paras[-1][1] = paras[-1][1] + ' ' + t
            else: paras.append([None, t])
            first = False
    chs, cur = [], None
    for h, t in paras:
        if h is not None:
            if cur is not None and not cur['p'] and cur['n'] != '0':   # two headings in a row: one chapter
                cur['t'] += '. ' + h.strip(); continue
            cur = {'n': str(len([c for c in chs if c['n'] != '0']) + 1), 't': h.strip(), 'p': [], 'fn': []}; chs.append(cur); continue
        if cur is None:
            cur = {'n': '0', 't': 'The beginning is lost', 'p': [], 'fn': []}; chs.append(cur)
        def fn(m):
            note = m.group(1)
            if not note: return ''
            cur['fn'].append(html.escape(note).replace('&lt;I&gt;', '<i>').replace('&lt;/I&gt;', '</i>').replace('&lt;i&gt;', '<i>').replace('&lt;/i&gt;', '</i>'))
            return '<sup data-fn="%d">%d</sup>' % (len(cur['fn']), len(cur['fn']))
        e = html.escape(t, quote=False).replace('&lt;I&gt;', '<i>').replace('&lt;/I&gt;', '</i>')
        e = re.sub('\x01([^\x02]*)\x02', fn, e)
        e = e.replace('--', '—')
        cur['p'].append(clean(e))
    for c in chs:
        c['t'] = re.sub(r'\. (the|in|to|of)\b', lambda m: '. ' + m.group(1).title(), c['t']).replace(' In the ', ' in the ')
        c['p'] = [p for p in c['p'] if re.sub(r'<[^>]+>', '', p).strip()]
    return [c for c in chs if c['p']]

def main():
    idxp = os.path.join(OUT, 'index.js')
    s = open(idxp, encoding='utf-8').read()
    cat = json.loads(s[s.index('(') + 1:s.rindex(')')])
    ids = [w[0] for w in WORKS]
    cat = [c for c in cat if c['id'] not in ids]
    cache = {}
    for wid, author, title, cite, date, tr, so, f, div, extra in WORKS:
        if f not in cache:
            p = os.path.join(SRC, f)
            cache[f] = open(p, 'rb').read() if f.endswith('.html') else open(p, encoding='utf-8').read()
        x = cache[f]
        chs = egeria(x) if wid == 'egeria' else rule(x) if wid == 'benedict-rule' else divided(x, div, extra)
        assert chs and all(c['p'] for c in chs), wid
        open(os.path.join(OUT, wid + '.js'), 'w', encoding='utf-8').write('__FT(' + json.dumps({'id': wid, 'ch': chs}, ensure_ascii=False, separators=(',', ':')) + ');\n')
        words = sum(len(re.sub(r'<[^>]+>', ' ', p).split()) for c in chs for p in c['p'])
        e = {'id': wid, 'author': author, 'title': title, 'cite': cite, 'date': date, 'ed': so['ed'], 'tr': tr, 'src': so['src'], 'brackets': so['brackets'],
             'chapters': [[c['n'], c['t'], 0] for c in chs], 'words': words}
        for k in ('book', 'set', 'unit', 'zero'):
            if k in extra: e[k] = extra[k]
        cat.append(e)
        print('%-14s %3d chapters %7d words' % (wid, len(chs), words))
    open(idxp, 'w', encoding='utf-8').write('__FTI(' + json.dumps(cat, ensure_ascii=False, indent=0) + ');\n')

if __name__ == '__main__':
    main()
