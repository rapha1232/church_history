"""Whole episodes in other languages (owner's decision, P2-12: "when a user changes the language, everything should
change"; episodes first).

    python3 tools/l10n_ep.py --en ID             print the English blocks of episode ID, as a file to translate
    python3 tools/l10n_ep.py                     build site/l10n/ep/<lang>/<id>.js from content/l10n/ep/<lang>/<id>.txt
    python3 tools/l10n_ep.py --check             fail if a translation is stale, has lost markup, or a built file is out of date

An episode is translated block by block. A block is a paragraph, heading, list item or caption (p, h3, h4, li,
figcaption, dt, dd; and table cells, captions and summaries, th, td, caption and summary, on a page whose article is marked data-l10n-cells; and h1 and h2 on one marked data-l10n-heads) that is not inside
another block, in document order, leaving out the parts that are not prose or
are translated elsewhere: the opening (title and summary come from content/l10n/<lang>.txt), the cast, the picture
strip, the notes, the sources and the "Up next" card. js/l10n.js picks the same blocks in the page.

content/l10n/ep/<lang>/<id>.txt:
    # any comment line
    @ <hash> [q] [b=<edition>]
    <the block's inner HTML in that language, on one or more lines>
    @ <hash> ...
A reference page's file may also give its title, the article's <h2>, in a block headed "@ title <hash>" (anywhere in
the file; it is not counted among the blocks).
<hash> is the first 8 hex digits of the SHA-1 of the English block, so a block whose English has changed shows as
stale. Flags: q = the block quotes a source that is not the Bible, in our own translation (the page offers the
English); b=<edition>:<BOOK.c.v>[,<BOOK.c.v>…] = the block quotes those verses of the Bible in that public-domain
edition (rv1909 for Spanish, lsg1910 for French, bpm for Portuguese, svd for Arabic). The check requires at least one
quotation in that block to be the edition's own words, and every quotation of four or more words to be too, unless
the block is also flagged q (then its other quotations are the non-Bible ones).

    python3 tools/l10n_ep.py --verses ED FILE REF…   keep these verses of edition ED, from an eBible VPL file (or, for
                                                     svd, from site/bible/arb when FILE is -)
The check also requires every block to keep the English block's markup: the same tags in the same order, with the
same links, ids, glossary terms, evidence badges and note numbers.
"""
import hashlib, html.parser, json, os, re, sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
SRC = os.path.join(ROOT, 'content', 'l10n', 'ep')
OUT = os.path.join(ROOT, 'site', 'l10n', 'ep')
LANGS = ['es', 'pt', 'fr', 'ar']
BLOCK = {'p', 'h3', 'h4', 'li', 'figcaption', 'dt', 'dd'}
CELLS = {'th', 'td', 'caption', 'summary'}   # blocks too on a page whose article is marked data-l10n-cells (its tables and summaries are translated)
SKIP = {'coldopen', 'cast', 'strip', 'notes', 'quick', 'upnext', 'l10n-skip'}   # l10n-skip: a part the page fills in by script
VOID = {'area', 'base', 'br', 'col', 'embed', 'hr', 'img', 'input', 'link', 'meta', 'source', 'track', 'wbr'}
# The public-domain Bible quoted in each language: name, and where its text comes from (an eBible.org VPL download,
# or the app's own copy). Only the verses the episodes quote are kept, in content/l10n/ep/bible/<edition>.txt.
BIBLES = {'rv1909': ('Reina-Valera 1909', 'ebible.org spaRV1909'), 'lsg1910': ('Louis Segond 1910', 'ebible.org fraLSG'),
          'bpm': ('Bíblia Portuguesa Mundial', 'ebible.org porbrbsl'), 'svd': ('Van Dyck', 'site/bible/arb')}
LANG_BIBLE = {'es': 'rv1909', 'fr': 'lsg1910', 'pt': 'bpm', 'ar': 'svd'}
KEEP = ('href', 'id', 'data-term', 'data-ev', 'data-img', 'data-person', 'data-place', 'data-sref', 'class')


# Reference pages whose text is written in the page itself (not built by a script), translated the same way.
PROSE = {'intro/method.html', 'reference/ref-register.html', 'reference/ref-texts.html', 'reference/ref-threads.html', 'reference/ref-tools.html', 'reference/ref-zoom.html', 'bible/bible-maps.html', 'reference/ref-spread.html', 'reference/ref-examen.html', 'reference/ref-counter.html', 'reference/ref-rule.html', 'reference/ref-office.html', 'reference/ref-tree.html', 'reference/ref-journal.html', 'reference/ref-memory.html', 'reference/ref-notebook.html', 'reference/ref-primer.html', 'reference/ref-hubs.html', 'reference/ref-writers.html', 'reference/ref-churches.html', 'reference/ref-docs.html', 'reference/ref-myths.html', 'reference/ref-councilmap.html', 'reference/ref-places.html', 'reference/ref-calendar.html', 'bible/bible.html', 'intro/home.html', 'reference/ref-debates.html', 'reference/ref-otd.html', 'reference/ref-easter.html', 'reference/ref-controversies.html', 'reference/ref-charter.html', 'reference/ref-councils.html', 'reference/ref-buildings.html', 'reference/ref-icons.html', 'bible/bible-canon.html', 'reference/ref-traditions.html', 'reference/ref-heresies.html', 'reference/ref-maronite.html', 'reference/ref-report.html', 'reference/ref-succession.html', 'reference/ref-originals.html', 'reference/ref-rites.html', 'reference/ref-paths.html', 'bible/bible-arcs.html', 'reference/ref-gallery.html', 'reference/ref-images.html', 'reference/ref-bib.html', 'reference/ref-people.html'}


def pages():
    out = {}
    for line in open(os.path.join(ROOT, 'src', 'pages', 'order.txt'), encoding='utf-8'):
        p = line.strip()
        if (p.startswith('seasons/') or p.startswith('parts/p') or p in PROSE) and not os.path.basename(p).startswith('vol-'):
            out[os.path.basename(p)[:-5]] = os.path.join(ROOT, 'src', 'pages', p)
    return out


class Blocks(html.parser.HTMLParser):
    def __init__(self, src):
        super().__init__(convert_charrefs=False)
        self.src, self.lines, n = src, [], 0
        for line in src.split('\n'): self.lines.append(n); n += len(line) + 1
        self.stack, self.out, self.block = [], [], BLOCK

    def at(self): l, c = self.getpos(); return self.lines[l - 1] + c

    def handle_starttag(self, tag, attrs):
        if tag in VOID: return
        cls = set((dict(attrs).get('class') or '').split())
        if tag == 'article' and 'data-l10n-cells' in dict(attrs): self.block = BLOCK | CELLS
        if tag == 'article' and 'data-l10n-heads' in dict(attrs): self.block = self.block | {'h1', 'h2'}   # headings below the title are blocks too (the home page)
        skip = any(s[2] for s in self.stack) or bool(cls & SKIP)
        inside = any(s[0] in self.block for s in self.stack)
        self.stack.append((tag, self.at() + len(self.get_starttag_text()), skip, tag in self.block and not skip and not inside))

    def handle_endtag(self, tag):
        if tag in VOID: return
        while self.stack:
            t, start, _, block = self.stack.pop()
            if block: self.out.append((start, self.src[start:self.at()]))
            if t == tag: break


def english(eid):
    p = Blocks(open(pages()[eid], encoding='utf-8').read()); p.feed(p.src)
    return order(p)


def title(eid):
    """the page's own title, the article's first <h2>, or '' (episodes take theirs from content/l10n/<lang>.txt)"""
    m = re.search(r'<article[^>]*>\s*(?:<p class="eyebrow">.*?</p>\s*)?<h2>(.*?)</h2>', open(pages()[eid], encoding='utf-8').read(), re.S)
    return m.group(1).strip() if m else ''


def order(p):
    # blocks are recorded when they close; put them back in document order by where each starts
    return [b for _, b in sorted(p.out)]


def h(b): return hashlib.sha1(b.strip().encode('utf-8')).hexdigest()[:8]


def skeleton(b):
    out = []
    for m in re.finditer(r'<(/?)([a-z0-9]+)([^>]*)>', b):
        attrs = dict(re.findall(r'([a-z-]+)="([^"]*)"', m.group(3)))
        out.append((m.group(1), m.group(2)) + tuple((k, attrs[k]) for k in KEEP if k in attrs))
    return out


def parse(path, head=None):
    blocks, cur = [], None
    for n, line in enumerate(open(path, encoding='utf-8'), 1):
        line = line.rstrip('\n')
        if line.startswith('@ '):
            f = line[2:].split()
            if f[0] == 'title' and head is not None:   # the page title: kept aside, not a block
                cur = {'h': f[1] if len(f) > 1 else '', 'lines': [], 'n': n}; head.append(cur); continue
            cur = {'h': f[0], 'q': 'q' in f[1:], 'b': next((x[2:] for x in f[1:] if x.startswith('b=')), ''), 'lines': [], 'n': n}
            blocks.append(cur)
        elif line.startswith('#') and cur is None: continue
        elif cur is not None: cur['lines'].append(line)
    for b in blocks + (head or []): b['html'] = '\n'.join(b['lines']).strip()
    return blocks


def verses(ed):
    p, out = os.path.join(SRC, 'bible', ed + '.txt'), {}
    if os.path.exists(p):
        for line in open(p, encoding='utf-8'):
            if ' | ' in line: k, v = line.rstrip('\n').split(' | ', 1); out[k] = v
    return out


def norm(t):
    t = re.sub('[\u064b-\u065f\u0670\u0640]', '', t.lower()).replace('ٱ', 'ا')    # Arabic vowel marks and tatweel
    return re.sub(r'\s+', ' ', re.sub(r'[^\w\s]', ' ', t)).strip()


QUOTE = re.compile(r'"([^"]+)"|“([^”]+)”|«\s*([^»]+?)\s*»|‘([^’]+)’')


def bible_ok(html_, ed, refs, other=False):
    text = re.sub(r'<[^>]+>', '', html_).replace('&quot;', '"')
    have = verses(ed); missing = [r for r in refs if r not in have]
    if missing: return 'no text kept for %s in %s' % (', '.join(missing), ed)
    src = norm(' '.join(have[r] for r in refs))
    qs = [next(g for g in m.groups() if g) for m in QUOTE.finditer(text)]
    hits = [q for q in qs if norm(q) and norm(q) in src]
    bad = [q for q in qs if len(norm(q).split()) >= 4 and norm(q) not in src]
    if bad and not other: return 'quotes words that are not in %s %s: %s' % (BIBLES[ed][0], ', '.join(refs), bad[0])
    if not hits: return 'has no quotation from %s %s' % (BIBLES[ed][0], ', '.join(refs))
    return ''


# Scripts no translation is written in (Cyrillic, Greek, Hebrew, CJK): a letter from one of these that the
# English block lacks is a slip of the keyboard or of the model, such as a Cyrillic а inside an Arabic word.
FOREIGN = re.compile('[Ͱ-ϿЀ-ӿ֐-׿぀-ヿ一-鿿]')


def plain(b): return re.sub(r'\s+', ' ', re.sub(r'<[^>]+>', '', b)).strip()


def build(lang, eid):
    path = os.path.join(SRC, lang, eid + '.txt')
    head = []
    en, tr, bad = english(eid), parse(path, head), []
    if head:
        t, e = head[0], title(eid)
        if len(head) > 1: bad.append('line %d: a second title' % head[1]['n'])
        if not e: bad.append('line %d: the page has no <h2> title' % t['n'])
        elif t['h'] != h(e): bad.append('line %d: the title is stale: the English title is now %s' % (t['n'], h(e)))
        elif not t['html'] or skeleton(t['html']) != skeleton(e): bad.append('line %d: the title is empty or does not keep the English markup' % t['n'])
    if len(tr) != len(en): bad.append('%d blocks, the English has %d' % (len(tr), len(en)))
    for i, (e, t) in enumerate(zip(en, tr)):
        where = 'line %d (block %d)' % (t['n'], i + 1)
        if t['h'] != h(e): bad.append('%s is stale or out of order: the English block is now %s' % (where, h(e)))
        if not t['html'] and e.strip(): bad.append('%s is empty' % where)   # an empty English block (filled in by script) stays empty
        if skeleton(t['html']) != skeleton(e): bad.append('%s does not keep the English markup' % where)
        stray = set(FOREIGN.findall(t['html'])) - set(FOREIGN.findall(e))
        if stray: bad.append('%s has letters from another script that the English lacks: %s' % (where, ' '.join(sorted(stray))))
        a, b = len(plain(e)), len(plain(t['html']))
        if a >= 120 and not 0.35 <= b / a <= 2.2:
            bad.append('%s is %d characters for %d of English: is it the translation of this block?' % (where, b, a))
        if t['b']:
            ed, _, refs = t['b'].partition(':')
            if ed != LANG_BIBLE[lang]: bad.append('%s: the Bible quoted in %s is %s, not %s' % (where, lang, LANG_BIBLE[lang], ed))
            else:
                why = bible_ok(t['html'], ed, [r.replace('.', ' ', 1).replace('.', ':') for r in refs.split(',')], t['q'])
                if why: bad.append('%s %s' % (where, why))
    if bad: sys.exit('l10n_ep: content/l10n/ep/%s/%s.txt:\n  %s' % (lang, eid, '\n  '.join(bad)))
    d = {'lang': lang, 'id': eid, 'n': len(en), 'b': [t['html'] for t in tr],
         'q': [i for i, t in enumerate(tr) if t['q']], 'bib': {str(i): BIBLES[t['b'].split(':')[0]][0] for i, t in enumerate(tr) if t['b']}}
    if head: d['t'] = head[0]['html']
    return '__L10NEP(' + json.dumps(d, ensure_ascii=False, separators=(',', ':')) + ');\n'


def done(lang):
    d = os.path.join(SRC, lang)
    return sorted(f[:-4] for f in os.listdir(d) if f.endswith('.txt')) if os.path.isdir(d) else []


def main():
    if '--verses' in sys.argv:
        i = sys.argv.index('--verses'); ed, f, refs = sys.argv[i + 1], sys.argv[i + 2], sys.argv[i + 3:]
        have = verses(ed)
        if ed == 'svd':
            for part in ('ot1', 'ot2', 'nt'):
                for line in open(os.path.join(ROOT, 'site', 'bible', 'arb', part + '.js'), encoding='utf-8'):
                    m = re.match(r'^__BIB\((.*)\);$', line.strip())
                    if not m: continue
                    x = json.loads('[' + m.group(1) + ']')
                    for c, vs in x[-1]:
                        for v in vs:
                            k = '%s %d:%d' % (x[-2], c, v[0])
                            if k in refs: have[k] = re.sub(r'<[^>]+>', '', v[1])
        else:
            for line in open(f, encoding='utf-8'):
                k = ' '.join(line.split(' ')[:2])
                if k in refs: have[k] = line.rstrip('\n').split(' ', 2)[2]
        miss = [r for r in refs if r not in have]
        if miss: sys.exit('l10n_ep: not found in %s: %s' % (ed, miss))
        os.makedirs(os.path.join(SRC, 'bible'), exist_ok=True)
        with open(os.path.join(SRC, 'bible', ed + '.txt'), 'w', encoding='utf-8') as o:
            o.write('# %s (%s), public domain: the verses quoted in the translated episodes, the verses of the day and the prayers from the Bible, made by tools/l10n_ep.py --verses\n' % BIBLES[ed])
            for k in sorted(have): o.write('%s | %s\n' % (k, have[k]))
        print('kept', len(have), 'verses of', ed); return
    if '--en' in sys.argv:
        eid = sys.argv[sys.argv.index('--en') + 1]
        print('# %s: the English blocks, to translate. Keep every tag and attribute; translate the text and aria-label.' % eid)
        if title(eid) and any(pages()[eid].endswith(x) for x in PROSE):   # a reference page: its title too
            print('@ title ' + h(title(eid))); print(title(eid))
        for b in english(eid): print('@ ' + h(b)); print(b.strip())
        return
    check, ok = '--check' in sys.argv, 0
    for lang in LANGS:
        want = {}
        for eid in [e for e in done(lang)]:
            if eid not in pages(): sys.exit('l10n_ep: content/l10n/ep/%s/%s.txt: no such episode' % (lang, eid))
            want[eid] = build(lang, eid)
        have = set(f[:-3] for f in os.listdir(os.path.join(OUT, lang)) if f.endswith('.js')) if os.path.isdir(os.path.join(OUT, lang)) else set()
        if check:
            if have - set(want): sys.exit('l10n_ep: site/l10n/ep/%s has %s with no source' % (lang, sorted(have - set(want))))
            for eid, js in want.items():
                p = os.path.join(OUT, lang, eid + '.js')
                if not os.path.exists(p) or open(p, encoding='utf-8').read() != js: sys.exit('l10n_ep: site/l10n/ep/%s/%s.js is out of date; run python3 tools/l10n_ep.py' % (lang, eid))
        else:
            os.makedirs(os.path.join(OUT, lang), exist_ok=True)
            for eid in have - set(want): os.remove(os.path.join(OUT, lang, eid + '.js'))
            for eid, js in want.items(): open(os.path.join(OUT, lang, eid + '.js'), 'w', encoding='utf-8').write(js)
        ok += len(want)
    print('l10n_ep: %d translated episodes, each block current and keeping its markup' % ok)
    if not check:   # the list of translated episodes ('epx') lives in site/l10n/<lang>.js: rebuild it too
        import subprocess; subprocess.run([sys.executable, os.path.join(ROOT, 'tools', 'l10n.py')], check=True, stdout=subprocess.DEVNULL)


if __name__ == '__main__':
    main()
