"""Builds src/pages/reference/ref-debates.html (Debates and uncertainties: the dispute ledger of roadmap P2-04, feature
F-65) from the episodes, so that it cannot fall behind them.

  python3 tools/debates.py           write the page
  python3 tools/debates.py --check   fail if the page is out of date (an episode gained, lost or changed a label)

Every paragraph, list item, table cell or definition of the series (src/pages/seasons and src/pages/parts, in reading
order) that carries the evidence label "Contested" or "Uncertain" becomes one entry. Nothing is written here: the entry
is that passage as the episode gives it (as plain text, without the labels and note numbers), so both sides of a
debate stay together, and under it the notes the passage cites, copied from the episode. A passage that cites no note
says so and points to the episode, as the label's own pop-up does (js/councils.js).
"""
import html, os, re, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + '/'
P = R + 'src/pages/reference/ref-debates.html'
ORDER = R + 'src/pages/order.txt'
LABEL = re.compile(r'\s*<button type="button" class="ev (dis|unc)" data-ev="\1"[^>]*>[^<]*</button>')
OPEN = re.compile(r'<(dd|p|li|td)(?=[\s>])[^>]*>')
NAME = {'dis': 'Contested', 'unc': 'Uncertain'}
e = lambda s: html.escape(s, quote=True)


def text(h):
    h = re.sub(r'<sup class="fn">.*?</sup>', '', h, flags=re.S)
    return re.sub(r'\s+', ' ', html.unescape(re.sub(r'<[^>]+>', ' ', h))).strip().replace(' ,', ',').replace(' .', '.')


def block(src, pos):
    """the innermost dd, p, li or td that holds the label at pos"""
    best = None
    for m in OPEN.finditer(src, 0, pos):
        close = src.find('</%s>' % m.group(1), m.end())
        if close > pos and (best is None or m.start() > best[0]): best = (m.start(), m.end(), close)
    return best


def chapter(path):
    src = open(path, encoding='utf-8').read()
    art = re.search(r'<article id="([^"]+)" data-title="([^"]*)"[^>]*?(?:data-ep="([^"]*)")?[^>]*>', src)
    if not art: return None
    items = {}
    for m in LABEL.finditer(src):
        b = block(src, m.start())
        if not b: continue
        it = items.setdefault(b[0], {'k': [], 'b': b})
        if m.group(1) not in it['k']: it['k'].append(m.group(1))
    out = []
    for at in sorted(items):
        it = items[at]; b = it['b']; inner = src[b[1]:b[2]]
        notes = []
        for n in re.findall(r'href="#(fn-[^"]+)"', inner):
            x = re.search(r'<li id="%s"><span class="nt">(.*?)</span>' % re.escape(n), src, flags=re.S)
            if x and text(x.group(1)) not in notes: notes.append(text(x.group(1)))
        out.append((it['k'], text(LABEL.sub('', inner)), notes))
    return art.group(1), html.unescape(art.group(2)), art.group(3) or '', out


def build():
    chs = []
    for line in open(ORDER, encoding='utf-8'):
        line = line.strip()
        if line and not line.startswith('#') and line.split('/')[0] in ('seasons', 'parts'):
            c = chapter(R + 'src/pages/' + line)
            if c and c[3]: chs.append(c)
    n = sum(len(c[3]) for c in chs)
    h = ['<article id="ref-debates" data-title="Debates and uncertainties" data-vol="ref" data-kind="ref" data-topics="sources">'
         '<p class="eyebrow">Reference · How do we know?</p><h2>Debates and uncertainties</h2>'
         '<p class="lede">Every passage in the series marked <b>Contested</b> or <b>Uncertain</b>, gathered in one place, as the chapter gives it, with the '
         'notes it cites. Tap a label anywhere in the text to see the same information in place.</p>'
         '<p class="cmp-note">%d contested and uncertain passages in %d chapters.</p>' % (n, len(chs))]
    for id, title, ep, items in chs:
        h.append('<section class="db-ep"><h3><a href="#%s">%s%s</a></h3>' % (id, '<small>%s</small>' % e(ep) if ep else '', e(title)))
        for ks, body, notes in items:
            h.append('<div class="db-it %s">' % ' '.join('k-' + k for k in ks) + ''.join('<p class="db-tag">%s</p>' % NAME[k] for k in ks) +
                     '<p class="db-claim">%s</p>' % e(body) +
                     ('<details><summary>How do we know? Sources and debate</summary><ul>%s</ul></details>' % ''.join('<li>%s</li>' % e(x) for x in notes)
                      if notes else '<p class="db-none">See the chapter for the evidence discussed.</p>') + '</div>')
        h.append('</section>')
    h.append('</article>')
    return ''.join(h) + '\n', n, len(chs)


if __name__ == '__main__':
    out, n, c = build()
    if '--check' in sys.argv:
        if open(P, encoding='utf-8').read() != out:
            sys.exit('FAIL: ref-debates.html is out of date. Run python3 tools/debates.py and commit it.')
        print('debates: %d contested and uncertain passages from %d chapters, copied from them' % (n, c))
    else:
        open(P, 'w', encoding='utf-8').write(out); print('wrote', P, n, 'passages,', c, 'chapters')
