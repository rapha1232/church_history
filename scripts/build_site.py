"""Build site/index.html from the sources in src/.   python3 scripts/build_site.py [output path]

The page is one self-contained HTML file (it has to open from file:// in the Android app, where ES modules and
fetch() of local files do not work). It is assembled from src/ like this:

  src/index.html        the template: <head>, the order of every stylesheet and script, and the directives below
  src/partials/*.html   large static markup (header and navigation, overlays, the SVG map paths)
  src/pages/            one file per page (<article id="...">), listed in reading order in src/pages/order.txt
  src/css/*.css         stylesheets
  src/js/*.js           scripts (src/js/head/ runs in <head>, before the page is drawn)
  src/data/*.json       data published as window.__NAME__ (src/data/DATA.json -> window.__DATA__)

Directives in the template (each on its own, written as an HTML comment):

  <!--@include partials/x.html-->     the file, as is
  <!--@style css/a.css css/b.css-->    one <style> element with the files in that order
  <!--@script js/a.js-->               one <script> element with the files in that order
  <!--@data DATA IMG-->                <script>window.__DATA__={...};window.__IMG__={...};</script> (minified JSON;
                                       a large one as JSON.parse('...'), which starts faster)
  <!--@pages-->                        every page listed in src/pages/order.txt, in that order

Lazy pages: to make the app start faster, every episode and season page (LAZY_PAGE) is written as its <article> element with
its contents kept as text in <script type="text/x-page">; js/pages-lazy.js turns a page into HTML the first time it
is needed (when it is opened, searched or printed). HCC_EAGER=1 builds every page as plain HTML, for comparison.

Content-Security-Policy: with_csp(page) puts a <meta> policy after <meta charset> that lets only the page's own
inline scripts run (each by its SHA-256 hash) and scripts from the app's own files, so script smuggled in through a
shared file cannot run, and nothing is sent to another site. Inline event handlers (onclick="…") are therefore not
allowed in src/. A script that changes the page afterwards (build_pwa.py, prepare_assets.py) calls with_csp again.

A directive's file list may span several lines. Other comments in the template are notes for editors and are
left out of the built page (comments inside partials, pages, CSS and JS are kept).

Every file in src/css, src/js, src/data, src/partials and src/pages must be used exactly once, so nothing is
forgotten or included twice. The build is deterministic: the same sources always give the same page.
"""
import base64, hashlib, json, os, re, sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
SRC = os.path.join(ROOT, 'src')
OUT = os.path.join(ROOT, 'site', 'index.html')
# Lazy: episodes and season pages, and the heavy reference pages whose scripts set them up when they are shown (the
# router's renderLazy, onRoute hooks) or through HCCPages.when (roadmap P1-10). Other reference pages, hubs and the
# Bible stay plain HTML because their scripts build on them when the app starts. Before adding a page here, check that
# no script looks inside it at start; tests/lazy_pages.js compares every page with and without lazy pages.
LAZY_PAGE = re.compile(r'^(?:vol-[ivx]+|[ivx]+-(?:\d+|other|terms)|vol-p[34]|p[34]-[a-z]+)$')
LAZY_REF = {'ref-texts', 'ref-images', 'ref-people', 'ref-gallery', 'ref-register', 'ref-bib', 'ref-debates', 'bible-canon',
            'ref-heresies', 'ref-glossary', 'ref-succession', 'ref-docs', 'ref-rites', 'ref-buildings', 'ref-report',
            'ref-councils', 'ref-originals', 'ref-otd', 'ref-traditions'}
LAZY = os.environ.get('HCC_EAGER') != '1'


def lazy(html, pid):
    """An <article> with its contents as text, for js/pages-lazy.js"""
    if not LAZY or not (LAZY_PAGE.match(pid) or pid in LAZY_REF):
        return html
    a = html.index('>') + 1
    b = html.rindex('</article>')
    inner = html[a:b]
    if '<!--' in inner or '</script' in inner.lower():
        raise BuildError('page %s contains "<!--" or "</script", which cannot be kept as text' % pid)
    return html[:a] + '<script type="text/x-page">' + inner + '</script>' + html[b:]


class BuildError(Exception):
    pass


def build(src=SRC):
    used = set()

    def read(rel):
        p = os.path.join(src, rel)
        if not os.path.isfile(p):
            raise BuildError('missing file: src/%s' % rel)
        if rel in used:
            raise BuildError('used twice: src/%s' % rel)
        used.add(rel)
        return open(p, encoding='utf-8', newline='').read()

    def data(name):
        o = json.loads(read('data/%s.json' % name))
        j = json.dumps(o, ensure_ascii=False, separators=(',', ':'))
        if len(j) < 10000:
            return 'window.__%s__=%s;' % (name, j)
        # a large object as a JSON string: browsers parse JSON.parse('...') faster than the same object literal
        # (about 0.4 s less at start-up at 4x CPU slowdown, roadmap P1-10). "</" and the line separators are escaped.
        lit = json.dumps(j, ensure_ascii=False).replace('</', '<\\/').replace('\u2028', '\\u2028').replace('\u2029', '\\u2029')
        return 'window.__%s__=JSON.parse(%s);' % (name, lit)

    def pages():
        order = read('pages/order.txt')
        out = []
        for line in order.splitlines():
            line = line.strip()
            if not line or line.startswith('#'):
                continue
            html = read('pages/' + line)
            pid = os.path.splitext(os.path.basename(line))[0]
            if not html.startswith('<article id="%s"' % pid):
                raise BuildError('src/pages/%s must start with <article id="%s"' % (line, pid))
            html = html if html.endswith('\n') else html + '\n'
            out.append(lazy(html, pid))
        return ''.join(out)

    def directive(m):
        kind, args = m.group(1), m.group(2).split()
        if kind == 'include':
            return ''.join(read(a) for a in args)
        if kind == 'style':
            return '<style>' + ''.join(read(a) for a in args) + '</style>'
        if kind == 'script':
            return '<script>' + ''.join(read(a) for a in args) + '</script>'
        if kind == 'data':
            return '<script>' + ''.join(data(a) for a in args) + '</script>'
        if kind == 'pages':
            return pages()
        raise BuildError('unknown directive: @%s' % kind)

    tpl = read('index.html')
    tpl = re.sub(r'[ \t]*<!--(?!@).*?-->[ \t]*\n?', '', tpl, flags=re.S)   # template comments are notes for editors
    page = re.sub(r'<!--@(\w+)\s*(.*?)-->', directive, tpl, flags=re.S)
    for script in re.findall(r'<script>(.*?)</script>', page, re.S):  # (page scripts are <script type="text/x-page">)
        if '</script' in script:
            raise BuildError('a script contains "</script": escape it as "<\\/script"')

    # every source file must be used
    unused = []
    for d in ('css', 'js', 'data', 'partials', 'pages'):
        for base, _, files in os.walk(os.path.join(src, d)):
            for f in files:
                rel = os.path.relpath(os.path.join(base, f), src).replace(os.sep, '/')
                if rel not in used:
                    unused.append(rel)
    if unused:
        raise BuildError('files in src/ that the template does not use:\n  ' + '\n  '.join(sorted(unused)))
    return page


FONTS = 'https://fonts.googleapis.com https://fonts.gstatic.com'
CSP = ("default-src 'self' file:; script-src 'self' file: %(hashes)s; style-src 'self' file: 'unsafe-inline' " + FONTS +
       "; font-src 'self' file: data: " + FONTS + "; img-src 'self' file: data: blob:; media-src 'self' file: blob:"
       "; connect-src 'self' file: data: blob:; frame-src 'self' file: blob: about:; worker-src 'self'"
       "; object-src 'none'; base-uri 'none'; form-action 'none'")


def with_csp(page):
    """The page with a Content-Security-Policy <meta> for its inline scripts as they are now."""
    page = re.sub(r'<meta http-equiv="Content-Security-Policy"[^>]*>', '', page)
    if re.search(r'<[a-z][^>]*\son[a-z]+="', page, re.I):
        raise BuildError('an inline event handler (on...="...") would be blocked by the Content-Security-Policy: '
                         + re.search(r'<[a-z][^>]*\son[a-z]+="[^"]{0,40}', page, re.I).group(0))
    hashes = sorted({"'sha256-%s'" % base64.b64encode(hashlib.sha256(x.encode('utf-8')).digest()).decode()
                     for x in re.findall(r'<script>(.*?)</script>', page, re.S)})
    meta = '<meta http-equiv="Content-Security-Policy" content="%s">' % (CSP % {'hashes': ' '.join(hashes)})
    return page.replace('<meta charset="utf-8">', '<meta charset="utf-8">' + meta, 1)


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else OUT
    try:
        page = with_csp(build())
    except BuildError as e:
        sys.exit('build_site: %s' % e)
    os.makedirs(os.path.dirname(os.path.abspath(out)), exist_ok=True)
    open(out, 'w', encoding='utf-8', newline='').write(page)
    print('built %s (%.1f MB)' % (os.path.relpath(out), len(page.encode('utf-8')) / 1e6))


if __name__ == '__main__':
    main()
