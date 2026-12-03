"""Every folder and file in site/bible/ is named in LICENSES.md, so no dataset ships without its licence.
Run from the repository root:  python3 tests/licenses.py"""
import os, sys
text = open('LICENSES.md', encoding='utf-8').read()
missing = []
for n in sorted(os.listdir('site/bible')):
    p = 'site/bible/' + n + ('/' if os.path.isdir('site/bible/' + n) else '')
    if '`' + p not in text: missing.append(p)
for p in ('site/img/',):
    if '`' + p not in text: missing.append(p)
if missing:
    print('FAIL: not listed in LICENSES.md: ' + ', '.join(missing)); sys.exit(1)
print('ok   every dataset in site/bible/ is listed in LICENSES.md')
