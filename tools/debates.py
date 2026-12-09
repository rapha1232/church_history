"""Builds src/pages/reference/ref-debates.html (Debates and uncertainties: the dispute ledger of roadmap P2-04, feature
F-65) from the episodes, so that it cannot fall behind them.

  python3 tools/debates.py           write the page
  python3 tools/debates.py --check   fail if the page is out of date (an episode gained, lost or changed a label)

Every paragraph, list item, table cell or definition of the series (src/pages/seasons and src/pages/parts, in reading
order) that carries the evidence label "Contested" or "Uncertain" becomes one entry. Nothing is written here: the entry
is that passage as the episode gives it (as plain text, without the labels and note numbers), so both sides of a
debate stay together, and under it the notes the passage cites, copied from the episode. A passage that cites no note
says so and points to the episode, as the label's own pop-up does (js/councils.js).

It also writes the page's translations (content/l10n/ep/<lang>/ref-debates.txt) from the episodes' translations; see l10n().
"""
import html, os, re, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + '/'
P = R + 'src/pages/reference/ref-debates.html'
ORDER = R + 'src/pages/order.txt'
LABEL = re.compile(r'\s*<button type="button" class="ev (dis|unc)" data-ev="\1"[^>]*>[^<]*</button>')
OPEN = re.compile(r'<(dd|p|li|td)(?=[\s>])[^>]*>')
NAME = {'dis': 'Contested', 'unc': 'Uncertain'}
LEDE = ('Every passage in the series marked <b>Contested</b> or <b>Uncertain</b>, gathered in one place, as the chapter gives it, with the '
        'notes it cites. Tap a label anywhere in the text to see the same information in place.')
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
    h = ['<article id="ref-debates" data-l10n-cells data-title="Debates and uncertainties" data-vol="ref" data-kind="ref" data-topics="sources">'
         '<p class="eyebrow">Reference · How do we know?</p><h2>Debates and uncertainties</h2>'
         '<p class="lede">' + LEDE + '</p>'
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


# ---------- the page in other languages (whole-page translation, tools/l10n_ep.py) ----------
# Nothing is translated here either: each passage is the episode's own translated paragraph (content/l10n/ep/<lang>/<id>.txt),
# reduced to plain text in the same way, with its flags (q, b=); the chapter titles are the episode titles of
# content/l10n/<lang>.txt. The notes stay in English, as they do in the episodes. A passage whose paragraph is not
# translated (a table cell: the episodes' tables stay in English) is kept in English.
LANGS = ['es', 'pt', 'fr', 'ar']
HEAD = {'es': 'español · traducido del inglés con ayuda de IA', 'pt': 'português · traduzido do inglês com ajuda de IA',
        'fr': 'français · traduit de l’anglais avec l’aide de l’IA', 'ar': 'العربية · مترجم من الإنجليزية بمساعدة الذكاء الاصطناعي'}
WORDS = {
    'Reference · How do we know?': ['Referencia · ¿Cómo lo sabemos?', 'Referência · Como sabemos?', 'Référence · Comment le savons-nous ?', 'مرجع · كيف نعرف؟'],
    'Debates and uncertainties': ['Debates e incertidumbres', 'Debates e incertezas', 'Débats et incertitudes', 'النقاشات ومواضع عدم اليقين'],
    LEDE: ['Todos los pasajes de la serie marcados como <b>Discutido</b> o <b>Incierto</b>, reunidos en un solo lugar, tal como los da el capítulo, con las notas que citan (en inglés). Toque una etiqueta en cualquier parte del texto para ver la misma información en su sitio.',
           'Todas as passagens da série marcadas como <b>Contestado</b> ou <b>Incerto</b>, reunidas num só lugar, tal como o capítulo as apresenta, com as notas que citam (em inglês). Toque numa etiqueta em qualquer parte do texto para ver a mesma informação no próprio lugar.',
           'Tous les passages de la série marqués <b>Débattu</b> ou <b>Incertain</b>, réunis en un seul endroit, tels que le chapitre les donne, avec les notes qu’ils citent (en anglais). Touchez une étiquette n’importe où dans le texte pour voir les mêmes informations sur place.',
           'كل مقطع في السلسلة وُسم بـ<b>موضع خلاف</b> أو <b>غير مؤكَّد</b>، مجموعةً في مكان واحد كما يوردها الفصل، مع الحواشي التي تستشهد بها (بالإنجليزية). المس أي وسم في النص لترى المعلومات نفسها في موضعها.'],
    'Contested': ['Discutido', 'Contestado', 'Débattu', 'موضع خلاف'],
    'Uncertain': ['Incierto', 'Incerto', 'Incertain', 'غير مؤكَّد'],
    'See the chapter for the evidence discussed.': ['Véase el capítulo para las pruebas que se discuten.', 'Veja o capítulo para as provas discutidas.', 'Voir le chapitre pour les éléments discutés.', 'راجع الفصل للاطلاع على الأدلة التي يناقشها.'],
    'How do we know? Sources and debate': ['¿Cómo lo sabemos? Fuentes y debate', 'Como sabemos? Fontes e debate', 'Comment le savons-nous ? Sources et débat', 'كيف نعرف؟ المصادر والنقاش'],
}
COUNT = ['%d pasajes discutidos e inciertos en %d capítulos.', '%d passagens contestadas e incertas em %d capítulos.',
         '%d passages débattus et incertains dans %d chapitres.', 'عدد المقاطع الخلافية وغير المؤكدة: %d، في %d فصلًا.']


def l10n():
    """{lang: text of content/l10n/ep/<lang>/ref-debates.txt}, and the number of passages kept in English"""
    sys.path.insert(0, os.path.join(R, 'tools'))
    import l10n_ep as L, l10n as LL
    # each passage of each chapter: the episode block it comes from (its fingerprint), found by its plain text
    src, claims = {}, set()
    for line in open(ORDER, encoding='utf-8'):
        line = line.strip()
        if not line or line.startswith('#') or line.split('/')[0] not in ('seasons', 'parts'): continue
        c = chapter(R + 'src/pages/' + line)
        if not c or not c[3]: continue
        claims.update(body for ks, body, notes in c[3])
        try: blocks = L.english(c[0])
        except KeyError: continue
        for b in blocks:
            src.setdefault(text(LABEL.sub('', b)), (c[0], L.h(b)))
    eps = {lang: dict(LL.parse(lang)['seasons'], **LL.parse(lang)['episodes']) for lang in LANGS}   # chapters and the part pages
    tr = {}
    def episode(lang, eid):
        if (lang, eid) not in tr:
            p = os.path.join(L.SRC, lang, eid + '.txt')
            tr[lang, eid] = {t['h']: t for t in L.parse(p, [])} if os.path.exists(p) else {}
        return tr[lang, eid]
    out = {lang: ['# ref-debates · ' + HEAD[lang], '@ title ' + L.h(L.title('ref-debates')), WORDS['Debates and uncertainties'][i]] for i, lang in enumerate(LANGS)}
    english = 0
    for b in L.english('ref-debates'):
        x, k = b.strip(), L.h(b)
        m = re.match(r'<a href="#([^"]+)">(<small>[^<]*</small>)?(.*)</a>$', x)
        n = re.match(r'(\d+) contested and uncertain passages in (\d+) chapters\.$', x)
        here = src.get(html.unescape(x))
        for i, lang in enumerate(LANGS):
            flags = ''
            if x in WORDS: t = WORDS[x][i]
            elif n: t = COUNT[i] % (int(n.group(1)), int(n.group(2)))
            elif m: t = '<a href="#%s">%s%s</a>' % (m.group(1), m.group(2) or '', e(eps[lang][m.group(1)][0]))
            elif here and here[1] in episode(lang, here[0]):
                y = episode(lang, here[0])[here[1]]
                t = e(text(LABEL.sub('', y['html'])))
                flags = (' q' if y['q'] else '') + (' b=' + y['b'] if y['b'] else '')
            else:
                t = x   # a note (the notes stay in English), or a passage whose paragraph is not translated
                if i == 0 and html.unescape(x) in claims: english += 1
            out[lang] += ['@ ' + k + flags, t]
    return {lang: '\n'.join(v) + '\n' for lang, v in out.items()}, english


if __name__ == '__main__':
    out, n, c = build()
    if '--check' not in sys.argv: open(P, 'w', encoding='utf-8').write(out)   # the translations follow the page as written
    tr, english = l10n()
    TR = lambda lang: os.path.join(R, 'content', 'l10n', 'ep', lang, 'ref-debates.txt')
    if '--check' in sys.argv:
        if open(P, encoding='utf-8').read() != out:
            sys.exit('FAIL: ref-debates.html is out of date. Run python3 tools/debates.py and commit it.')
        for lang, t in tr.items():
            if not os.path.exists(TR(lang)) or open(TR(lang), encoding='utf-8').read() != t:
                sys.exit('FAIL: content/l10n/ep/%s/ref-debates.txt is out of date (an episode or its translation changed). Run python3 tools/debates.py and python3 tools/l10n_ep.py.' % lang)
        print('debates: %d contested and uncertain passages from %d chapters, copied from them; in %d languages, %d kept in English' % (n, c, len(tr), english))
    else:
        print('wrote', P, n, 'passages,', c, 'chapters')
        for lang, t in tr.items(): open(TR(lang), 'w', encoding='utf-8').write(t)
        print('wrote its translations,', english, 'passages kept in English')
