#!/usr/bin/env python3
"""Turn each episode page (src/pages/seasons/**) into JSON the native Android app draws with Compose.

    python3 scripts/build_native.py [out_dir]        # default: site/native/

The website keeps using the HTML; this is a second view of the same source, so content is written once.
Output: <out_dir>/pages/<id>.json, <out_dir>/pages.json (the list, in order) and <out_dir>/titles.json (every page's [title, lede]).

Page JSON: {id, title, vol, ep, period, min, topics, synopsis, blocks}. A block is {"t": kind, ...}:
  h {level, id, runs} · p {runs, kind?} · list {ordered, items: [[block]]} · quote {kind?, blocks}
  table {rows: [[runs]], head} · defs {items: [{term: runs, blocks}]} · box {kind, label?, blocks}
  hero {img, credit} · image {img, caption} · gallery {images} · cast {people: [{id, name}]} · map {places}
  notes {title, items: [{id, runs}]} · sources {bib: [{id, text}]} · docs {items: [{doc, runs}]} · upnext {id}
A run is {"text": ...} with marks when set: b, i, small, href, bib, fn, ev, gl, person, doc, tag.
Season strips and the season pages themselves are left out: the app draws them from data/SEASONS.json and EP.json.

The build fails on a tag it does not know, and if any word of an episode's text is missing from its JSON,
so nothing on a page can be silently dropped from the app.
"""
import collections, json, os, re, sys
from html import unescape as html_unescape
from html.parser import HTMLParser

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PAGES = os.path.join(ROOT, 'src', 'pages')
VOID = {'img', 'br', 'input', 'hr', 'source', 'wbr'}
INLINE = {'b', 'strong', 'em', 'i', 'cite', 'small', 'a', 'sup', 'sub', 'span', 'button', 'br', 'img', 'svg', 'output', 'input', 'abbr', 'code', 'q', 'time', 'mark'}
BLOCK = {'p', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'ul', 'ol', 'li', 'blockquote', 'figure', 'figcaption', 'div', 'section',
         'aside', 'header', 'footer', 'table', 'thead', 'tbody', 'tr', 'td', 'th', 'dl', 'dt', 'dd', 'details', 'summary'}
# derived from data or pure controls: the app draws these itself
SKIP_CLS = {'filterbar', 'tr-chips', 'hx-bar', 'hx-count', 'rt-head', 'sc-tabs', 'tr-nav', 'sstrip', 'smap-ctl', 'co-bars', 'co-act', 'co-bg', 'co-plate', 'un-act', 'co-kick', 'co-meta', 'co-title', 'pth-done', 'cm-chips', 'zoomhint'}


class El:
    def __init__(s, tag, attrs):
        s.tag, s.a, s.kids = tag, dict(attrs), []

    @property
    def cls(s):
        return (s.a.get('class') or '').split()

    def find(s, test):
        for k in s.kids:
            if isinstance(k, El):
                if test(k):
                    yield k
                yield from k.find(test)

    def text(s):
        return ''.join(k if isinstance(k, str) else k.text() for k in s.kids)


class Tree(HTMLParser):
    def __init__(s):
        super().__init__(convert_charrefs=True)
        s.root = El('#root', {}); s.stack = [s.root]

    def handle_starttag(s, tag, attrs):
        if tag in BLOCK and tag not in ('td', 'th', 'tr', 'li', 'dt', 'dd'):  # as in browsers, a block start ends an open <p>
            for i in range(len(s.stack) - 1, 0, -1):
                if s.stack[i].tag == 'p':
                    del s.stack[i:]; break
        e = El(tag, attrs); s.stack[-1].kids.append(e)
        if tag not in VOID:
            s.stack.append(e)

    def handle_endtag(s, tag):
        for i in range(len(s.stack) - 1, 0, -1):
            if s.stack[i].tag == tag:
                del s.stack[i:]; return

    def handle_data(s, d):
        s.stack[-1].kids.append(d)


def parse(html):
    t = Tree(); t.feed(html); t.close(); return t.root


def img_id(e):
    m = next(e.find(lambda x: x.tag == 'img'), None) if e.tag != 'img' else e
    src = (m.a.get('src') or '') if m else ''
    return e.a.get('data-img') or os.path.splitext(os.path.basename(src))[0]


# ---- inline ---------------------------------------------------------------------------------------------------

def runs(e, marks=None):
    out = []
    marks = marks or {}
    for i, k in enumerate(e.kids):
        if isinstance(k, str):
            out.append(dict(marks, text=k)); continue
        if i and k.tag == 'span' and isinstance(e.kids[i - 1], El) and e.kids[i - 1].tag == 'b':
            out.append(dict(marks, text=' '))   # a label and its text side by side in a CSS grid (ref-otd): keep a space between
        elif i and e.tag in ('summary', 'figcaption') and k.tag == 'span' and isinstance(e.kids[i - 1], El) and e.kids[i - 1].tag == 'span' and any(r.get('text', '').strip() for r in out):
            out.append(dict(marks, text=' · '))   # a summary laid out as columns (ref-heresies: date, name, subject)
        if k.tag == 'svg' or k.tag in ('input', 'output') or set(k.cls) & SKIP_CLS:
            continue
        if k.tag == 'span' and 'cv' in k.cls:   # a book in a canon list (bible-canon): its standing in words, as the page's colour
            out.append(dict(marks, text=k.text() + ('' if 'cv-Y' in k.cls else ' (%s)' % k.a.get('title', '').lower())))
            if any(isinstance(x, El) and 'cv' in x.cls for x in e.kids[i + 1:]): out.append(dict(marks, text=' ·'))
            continue
        if k.tag == 'span' and 'cn-reg' in k.cls:   # the region beside a canon list's name
            out.append(dict({x: y for x, y in marks.items() if x != 'b'}, text='· ' + k.text())); continue
        if k.tag == 'div' and 'caption' in k.cls:   # a note under a table cell's text (p3-matrix): its own small line
            out.append(dict(marks, text='\n')); out += runs(k, dict(marks, small=1)); continue
        if k.tag not in INLINE:
            raise ValueError('block <%s class="%s"> inside text' % (k.tag, ' '.join(k.cls)))
        m = dict(marks)
        if k.tag in ('b', 'strong'): m['b'] = 1
        elif k.tag in ('em', 'i', 'cite'): m['i'] = 1
        elif k.tag == 'small': m['small'] = 1
        elif k.tag == 'br': out.append(dict(marks, text='\n')); continue
        elif k.tag == 'img': continue
        elif k.tag == 'sup' and 'fn' in k.cls:
            a = next(k.find(lambda x: x.tag == 'a'))
            out.append({'text': k.text(), 'fn': a.a['href'].lstrip('#')}); continue
        elif k.tag == 'a':
            h = k.a.get('href', '')
            if 'bib' in k.cls: m['bib'] = h.lstrip('#').replace('bib-', '', 1)
            else: m['href'] = h
        elif k.tag == 'button':
            if 'ev' in k.cls: m['ev'] = k.a.get('data-ev')
            elif 'gl' in k.cls: m['gl'] = k.a.get('data-term')
            elif k.a.get('data-person'): m['person'] = k.a['data-person']
            elif k.a.get('data-doc'): m['doc'] = k.a['data-doc']
        elif k.tag == 'span' and k.cls and k.cls[0] in ('rt-r', 'lm-sp'): m['b'] = 1   # a row's rite, a liturgy's speaker (ref-rites)
        elif k.tag == 'span' and k.cls and k.cls[0] in ('stype', 'qreg', 'fin'):
            m['tag'] = ' '.join(k.cls)
        out.extend(runs(k, m))
    return out


def tidy(rs):
    """join neighbours with the same marks, fold whitespace, trim the ends"""
    out = []
    for r in rs:
        r = dict(r, text=re.sub(r'[ \t\r\n]+', ' ', r['text']) if r['text'] != '\n' else '\n')
        if out and {k: v for k, v in out[-1].items() if k != 'text'} == {k: v for k, v in r.items() if k != 'text'} and 'fn' not in r:
            out[-1]['text'] += r['text']
        elif r['text']:
            out.append(r)
    if out: out[0]['text'] = out[0]['text'].lstrip()
    if out: out[-1]['text'] = out[-1]['text'].rstrip()
    return [r for r in out if r['text']]


# ---- blocks ---------------------------------------------------------------------------------------------------

def has_block(e):
    return any(isinstance(k, El) and k.tag in BLOCK for k in e.kids)


def blocks(e):
    """the children of e as blocks; loose text between blocks becomes a paragraph"""
    out, loose = [], El('p', {})
    def flush():
        r = tidy(runs(loose))
        if r: out.append({'t': 'p', 'runs': r})
        loose.kids.clear()
    for k in e.kids:
        if isinstance(k, El) and 'pth-done' in k.cls:             # a study path's "Session done" box (js/paths.js)
            flush(); out.append({'t': 'pthdone', 'id': next(k.find(lambda x: x.a.get('data-pth'))).a['data-pth']}); continue
        if isinstance(k, El) and 'tr-chips' in k.cls:             # which traditions are shown (js/traditions.js)
            flush(); out.append({'t': 'widget', 'name': 'trfilter'}); continue
        if isinstance(k, El) and k.tag in BLOCK:
            flush(); out.extend(block(k))
        else:
            loose.kids.append(k)
    flush()
    return out


# page scripts the app draws natively instead: element id -> widget name (Episode.kt's Widget())
WIDGETS = {'eaCalc': 'easter'}


def block(e):
    c, cl = e.cls, set(e.cls)
    if cl & SKIP_CLS:
        return []
    if e.a.get('id') in WIDGETS:
        return [{'t': 'widget', 'name': WIDGETS[e.a['id']]}]
    if e.tag == 'figure' and 'fp' in cl:   # a floor plan (ref-buildings): its SVG shapes, drawn natively, then its key
        svg = next(e.find(lambda x: x.tag == 'svg'))
        shapes = []
        def walk(n, g):
            for k in n.kids:
                if not isinstance(k, El) or k.tag == 'title': continue
                if k.tag == 'g': walk(k, (k.cls or [g])[0]); continue
                shapes.append([k.tag, (k.cls or [g])[0], {a: v for a, v in k.a.items() if a in ('x', 'y', 'width', 'height', 'cx', 'cy', 'r', 'd', 'x1', 'y1', 'x2', 'y2')}, k.text().strip()])
        walk(svg, '')
        cap = next(e.find(lambda x: x.tag == 'figcaption'), None)
        return [{'t': 'plan', 'vb': [float(v) for v in (svg.a.get('viewBox') or svg.a['viewbox']).split()], 'shapes': shapes, 'label': next(svg.find(lambda x: x.tag == 'title')).text().strip()}] + (blocks(cap) if cap else [])
    if e.tag in ('h1', 'h2', 'h3', 'h4', 'h5', 'h6'):
        b = {'t': 'h', 'level': int(e.tag[1]), 'runs': tidy(runs(e))}
        if e.a.get('id'): b['id'] = e.a['id']
        return [b]
    if e.tag == 'p' or (e.tag in ('figcaption', 'summary', 'dt', 'td', 'th', 'footer') and not has_block(e)):
        r = tidy(runs(e))
        if not r: return []
        b = {'t': 'p', 'runs': r}
        if c: b['kind'] = c[0]
        elif e.tag == 'footer': b['kind'] = 'caption'   # a quotation's source
        return [b]
    if e.tag in ('ul', 'ol'):
        return [{'t': 'list', 'ordered': e.tag == 'ol', 'items': [blocks(li) for li in e.kids if isinstance(li, El) and li.tag == 'li']}]
    if e.tag == 'blockquote':
        b = {'t': 'quote', 'blocks': blocks(e)}
        if c[1:]: b['kind'] = c[1]
        return [b]
    if e.tag == 'table':
        rows = list(e.find(lambda x: x.tag == 'tr'))
        cap = next(e.find(lambda x: x.tag == 'caption'), None)
        return ([{'t': 'p', 'kind': 'caption', 'runs': tidy(runs(cap))}] if cap else []) + [{'t': 'table', 'head': any(x.tag == 'th' for x in rows[0].kids if isinstance(x, El)) if rows else False,
                 'rows': [[[{'text': '%s (%s)' % (td.a['title'], td.text().strip())}] if td.tag == 'th' and td.a.get('title') else tidy(runs(td)) for td in tr.kids if isinstance(td, El)] for tr in rows]}]   # an abbreviated header spells out its title
    if e.tag == 'dl':
        items = []
        for k in e.kids:
            if not isinstance(k, El): continue
            if k.tag == 'dt': items.append({'term': tidy(runs(k)), 'blocks': []})
            elif k.tag == 'dd': items[-1]['blocks'] += blocks(k)
        return [{'t': 'defs', 'items': items}]
    if e.tag == 'header' and 'coldopen' in cl:
        enl = next(e.find(lambda x: 'co-enl' in x.cls), None)
        b = {'t': 'hero', 'img': img_id(enl or e)}
        if enl: b['credit'] = tidy(runs(enl))
        return [b]
    if 'cast' in cl:
        return [{'t': 'cast', 'people': [{'id': x.a['data-person'], 'name': next(x.find(lambda y: y.tag == 'b')).text()} for x in e.find(lambda x: x.a.get('data-person'))]}]
    if 'strip' in cl:
        return [{'t': 'gallery', 'images': [x.a['data-img'] for x in e.find(lambda x: 'tile' in x.cls)]}]
    if 'sbreak' in cl or (e.tag == 'figure' and 'hero' in cl):   # a picture with its caption and credit
        cap = next(e.find(lambda x: x.tag == 'figcaption'), None)
        media = next(e.find(lambda x: 'sb-media' in x.cls or x.a.get('data-img')), e)
        return [{'t': 'image', 'img': img_id(media), 'caption': tidy(runs(cap)) if cap else []}]
    if 'emap' in cl:
        return [{'t': 'map', 'places': [t.text() for t in e.find(lambda x: x.tag == 'title')]}]
    if 'notes' in cl:
        h = next(e.find(lambda x: x.tag == 'h3'), None)
        return [{'t': 'notes', 'title': h.text() if h else '', 'items': [{'id': li.a['id'], 'runs': tidy(runs(next(li.find(lambda x: 'nt' in x.cls))))}
                                         for li in e.find(lambda x: x.tag == 'li')]}]
    if 'quick' in cl:
        return [{'t': 'sources', 'bib': [{'id': a.a['href'].lstrip('#').replace('bib-', '', 1), 'text': a.text()} for a in e.find(lambda x: 'bib' in x.cls)]}]
    if 'upnext' in cl:
        return [{'t': 'upnext', 'id': e.a.get('data-next')}]
    if cl & {'docstrip', 'afterq'}:
        return [{'t': 'docs', 'items': [{'doc': x.a['data-doc'], 'runs': tidy(runs(x))} for x in e.find(lambda x: x.a.get('data-doc'))]}]
    if e.tag in ('div', 'section', 'aside', 'figure', 'details', 'header', 'thead', 'tbody', 'li', 'dd', 'td', 'th', 'figcaption', 'summary'):
        inner = blocks(e)
        if not c and e.tag in ('div', 'thead', 'tbody'):
            return inner                                     # a plain wrapper
        b = {'t': 'box', 'kind': c[0] if c else e.tag, 'blocks': inner}
        if e.a.get('aria-label'): b['label'] = e.a['aria-label']
        if e.tag == 'details': b['kind'] = 'details:' + b['kind']
        if e.a.get('id'): b['id'] = e.a['id']    # a text in ref-texts or a section of a reference page, opened from elsewhere (ref-texts~doc, ref-succession~rome)
        d = {k[5:]: v for k, v in e.a.items() if k in ('data-th', 'data-era', 'data-live', 'data-trad')}
        if 'pth' in c:                                       # "n of m sessions done": the path's sessions, counted in the app
            ids = [x.a['data-pth'] for x in e.find(lambda x: x.a.get('data-pth'))]
            inner = [dict(x, t='pthprog', ids=ids) if x.get('kind') == 'pth-prog' else x for x in inner]; b['blocks'] = inner
        if d: b['data'] = d                                  # the heresy filters (js/explore.js)
        return [b]
    raise ValueError('unknown <%s class="%s">' % (e.tag, ' '.join(c)))


L10N_BLK = {'p', 'h3', 'h4', 'li', 'figcaption', 'dt', 'dd'}
L10N_NOT = {'coldopen', 'cast', 'strip', 'notes', 'quick', 'upnext', 'l10n-sum', 'dv-further', 'l10n-skip'}


def translate(art, d):
    """put a whole-episode translation (site/l10n/ep/<lang>/<id>.js) into the tree, block for block, as js/l10n.js whole() does"""
    k = set(L10N_BLK)
    if 'data-l10n-cells' in art.a: k |= {'th', 'td', 'caption', 'summary'}
    if 'data-l10n-heads' in art.a: k |= {'h1', 'h2'}
    got = []
    def walk(e):
        for c in e.kids:
            if not isinstance(c, El) or set(c.cls) & L10N_NOT: continue
            if c.tag in k: got.append(c)
            else: walk(c)
    walk(art)
    if len(got) != d['n']: return False   # the page changed under the translation: keep it in English
    for e, t in zip(got, d['b']):
        if t: e.kids = parse(t).kids
    if d.get('t'):
        h2 = next((c for c in art.kids if isinstance(c, El) and c.tag == 'h2'), None)
        if h2: h2.kids = parse(d['t']).kids
    return True


def page(html, tr=None):
    art = next(parse(html).find(lambda x: x.tag == 'article'))
    if tr is not None and not translate(art, tr): return None
    a = art.a
    syn = next(art.find(lambda x: 'co-syn' in x.cls), None)
    return {'id': a['id'], 'title': a.get('data-title', ''), 'vol': a.get('data-vol', ''), 'ep': a.get('data-ep', ''),
            'period': a.get('data-period', ''), 'min': int(a.get('data-min') or 0),
            'topics': [t for t in a.get('data-topics', '').split(',') if t],
            'synopsis': syn.text().strip() if syn else '', 'blocks': [b for b in blocks(art) if not (b['t'] == 'p' and b.get('kind') == 'co-syn')]}


# ---- the check: every word of the page's own text is in the JSON -------------------------------------------------

def words_html(e):
    """words a reader sees in the page, without what the app draws from data (season strip, controls, labels)"""
    out = []
    for k in e.kids:
        if isinstance(k, str): out.append(k)
        elif k.tag not in ('svg', 'title', 'script') and k.a.get('id') not in WIDGETS and not (set(k.cls) & (SKIP_CLS | {'co-enl', 'upnext', 'cast', 'strip', 'emap', 'quick', 'co-syn'})) \
                and not (k.tag == 'a' and k.a.get('href', '').startswith('#fnr-')):
            out.append(words_html(k))
    return ' '.join(out)


def words_json(o):
    if isinstance(o, dict):
        return ' '.join(words_json(v) for k, v in o.items() if k in ('text', 'title', 'runs', 'blocks', 'items', 'rows', 'term', 'credit', 'caption'))
    if isinstance(o, list):
        return ' '.join(words_json(v) for v in o)
    return o if isinstance(o, str) else ''


def check(pid, art, data):
    want = collections.Counter(re.findall(r'\w+', words_html(art)))
    have = collections.Counter(re.findall(r'\w+', words_json(data['blocks'])))
    lost = want - have
    if lost:
        raise ValueError('%s: words missing from the JSON: %s' % (pid, ' '.join(sorted(lost)[:20])))


# reference and study pages that are plain text: the app draws these too; the rest stay in the web view
TEXT_PAGES = ['parts/p3-profiles.html', 'parts/p3-matrix.html'] + ['parts/p4-%s.html' % x for x in 'efghijk'] + ['reference/ref-%s.html' % x for x in (
    'bib', 'charter', 'churches', 'controversies', 'councils', 'debates', 'docs', 'easter', 'icons', 'images', 'maronite', 'myths', 'originals', 'otd',
    'register', 'report', 'succession', 'heresies', 'rites', 'traditions', 'buildings', 'paths', 'texts')] + ['bible/bible-canon.html', 'intro/method.html']


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, 'site', 'native')
    os.makedirs(os.path.join(out, 'pages'), exist_ok=True)
    every = [l.strip() for l in open(os.path.join(PAGES, 'order.txt'), encoding='utf-8') if l.strip() and not l.startswith('#')]
    # every page's title, for links and bookmarks to pages that open in the web view
    titles = {}
    for rel in every:
        src = open(os.path.join(PAGES, rel), encoding='utf-8').read()
        m = re.search(r'<article id="([^"]+)"[^>]*?data-title="([^"]*)"', src[:2000])
        lede = re.search(r'<p class="lede">(.*?)</p>', src, re.S)
        if m: titles[m.group(1)] = [html_unescape(m.group(2)), re.sub(r'\s+', ' ', html_unescape(re.sub(r'<[^>]+>', '', lede.group(1)))).strip() if lede else '']
    with open(os.path.join(out, 'titles.json'), 'w', encoding='utf-8') as f:
        json.dump(titles, f, ensure_ascii=False, separators=(',', ':'))
    order = [l for l in every if l.startswith('seasons/')] + TEXT_PAGES
    listed = []
    for rel in order:
        html = open(os.path.join(PAGES, rel), encoding='utf-8').read()
        art = next(parse(html).find(lambda x: x.tag == 'article'))
        if not art.a.get('data-ep') and rel not in TEXT_PAGES:
            continue                                         # a season page: the app draws it from data
        try:
            data = page(html); check(data['id'], art, data)
        except (ValueError, StopIteration, KeyError) as ex:
            sys.exit('FAIL: %s: %s (teach scripts/build_native.py this markup)' % (rel, ex))
        with open(os.path.join(out, 'pages', data['id'] + '.json'), 'w', encoding='utf-8') as f:
            json.dump(data, f, ensure_ascii=False, separators=(',', ':'))
        if rel not in TEXT_PAGES: listed.append({k: data[k] for k in ('id', 'title', 'vol', 'ep', 'period', 'min', 'synopsis')})
    # each language: the pages translated whole, in pages/<lang>/ (the app falls back to English for the rest)
    l10n = os.path.join(ROOT, 'site', 'l10n', 'ep')
    for lang in sorted(os.listdir(l10n)) if os.path.isdir(l10n) else []:
        n = 0; os.makedirs(os.path.join(out, 'pages', lang), exist_ok=True)
        for rel in order:
            html = open(os.path.join(PAGES, rel), encoding='utf-8').read()
            pid = re.search(r'<article id="([^"]+)"', html).group(1)
            f = os.path.join(l10n, lang, pid + '.js')
            if not os.path.exists(f): continue
            t = open(f, encoding='utf-8').read()
            data = page(html, json.loads(t[t.index('(') + 1:t.rindex(')')]))
            if data is None: continue
            with open(os.path.join(out, 'pages', lang, pid + '.json'), 'w', encoding='utf-8') as fo:
                json.dump(data, fo, ensure_ascii=False, separators=(',', ':')); n += 1
        print('native %s: %d pages translated' % (lang, n))
    with open(os.path.join(out, 'pages.json'), 'w', encoding='utf-8') as f:
        json.dump(listed, f, ensure_ascii=False, separators=(',', ':'))
    print('native: %d episodes, %d text pages -> %s' % (len(listed), len(TEXT_PAGES), os.path.relpath(out, ROOT)))


if __name__ == '__main__':
    main()
