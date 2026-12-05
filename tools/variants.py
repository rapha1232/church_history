"""Build site/bible/var/nt.js: the differences between the two main printed Greek New Testaments that change the
translation, verse by verse (roadmap P3-08, textual-variant notes).

  python3 tools/variants.py path/to/STEPBible-Data

The source is STEPBible's Translators Amalgamated Greek New Testament (TAGNT, Tyndale House Cambridge, CC BY 4.0;
https://github.com/STEPBible/STEPBible-Data, "Translators Amalgamated OT+NT/TAGNT *.txt"), the same data as the
app's Greek text. Each word there says which editions have it: N = the "Ancient" text of Nestle-Aland (NA27/28, read
by most modern Bibles), K = the "Traditional" text (the Textus Receptus, Scrivener 1894, behind the KJV), O = other
editions. Upper case marks a difference that changes the translation; lower case a minor one (spelling, word order),
which is left out here.

Which edition has a word is read from TAGNT's list of editions for it (NA28, TR), not from the type letters alone:
the type says whether the difference changes the translation. For each verse this keeps:
  k  words in the Textus Receptus but not in NA28
  n  words in NA28 but not in the Textus Receptus
  s  words that differ: the NA28 word and the Traditional word given in its place (types N(K)...)
  b  1 if NA28 prints the verse in double brackets [[ ]] (Mark 16:9-20, Luke 22:43-44, John 7:53-8:11 and others):
     in its text, but judged by its editors not to be part of the original
each as [Greek, transliteration, English gloss] (s: [NA Greek, translit, gloss, TR Greek, translit, gloss]).
Nothing is reworded: the Greek, transliterations and glosses are TAGNT's.
"""
import glob, json, os, re, sys, unicodedata

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))) + '/'
S2B = dict(zip('Mat Mrk Luk Jhn Act Rom 1Co 2Co Gal Eph Php Col 1Th 2Th 1Ti 2Ti Tit Phm Heb Jas 1Pe 2Pe 1Jn 2Jn 3Jn Jud Rev'.split(),
               'MAT MAR LUK JOH ACT ROM 1CO 2CO GAL EPH PHI COL 1TH 2TH 1TI 2TI TIT PHM HEB JAM 1PE 2PE 1JO 2JO 3JO JUD REV'.split()))


def word(cell):
    """'ἀπέλθῃ.¶ (apelthē)' -> ('ἀπέλθῃ', 'apelthē')"""
    m = re.match(r'^(\S+)\s+\(([^)]*)\)', cell.strip())
    g, t = (m.group(1), m.group(2)) if m else (cell.strip(), '')
    return re.sub(r'[.,;·:¶()\[\]⸀-⸏\u0387\u037e]+', '', g), t


def gloss(s):
    return re.sub(r'[<>\[\]]', '', s).strip().rstrip('.,;:')


def main(src):
    out, counts, brk = {}, {'k': 0, 'n': 0, 's': 0, 'b': 0}, False
    for f in sorted(glob.glob(os.path.join(src, 'Translators Amalgamated OT+NT', 'TAGNT*.txt'))):
        for line in open(f, encoding='utf-8'):
            p = unicodedata.normalize('NFC', line).rstrip('\n').split('\t')
            m = re.match(r'^([1-3]?[A-Z][a-z]{1,2})\.(\d+)\.(\d+)(?:\{[^}]*\})?#\d+=(\S+)$', p[0]) if p else None
            if not m or m.group(1) not in S2B or len(p) < 6: continue
            ty = m.group(4)
            main_ = re.sub(r'\([^)]*\)', '', ty)               # the type letters outside brackets
            alt = ''.join(re.findall(r'\(([^)]*)\)', ty))      # editions that have the word differently
            eds = {e.split('«')[0].strip() for e in p[5].split('+')}
            na, tr = 'NA28' in eds, 'TR' in eds
            key = '%s.%s.%s' % (S2B[m.group(1)], m.group(2), m.group(3))
            # Nestle-Aland prints some passages in double brackets [[ ]]: in its text, but judged not to be original
            opened = '[[' in p[1]
            if opened: brk = True
            inb = brk
            if ']]' in p[1]: brk = False
            if inb and na:
                out.setdefault(key, {})['b'] = 1; counts['b'] += 1
            if not any(ch.isupper() for ch in main_): continue    # lower case: too minor to change a translation
            g, t = word(p[1])
            en = gloss(p[2])
            if tr and not na: kind = 'k'
            elif na and not tr and 'K' not in alt: kind = 'n'
            elif na and 'K' in alt: kind = 's'
            else: continue
            v = out.setdefault(key, {})
            if kind == 's':
                # "βληθῇ (T=blēthē) may be cast - G0906=V-APS-3S in: TR«3+Byz«3"
                mm = re.match(r'^(\S+)\s+\(T=([^)]*)\)\s+(.*?)\s+-\s+G\d', (p[6] if len(p) > 6 else '').strip())
                if not mm: continue
                v.setdefault('s', []).append([g, t, en, re.sub(r'[.,;·:¶\u0387\u037e\[\]]+', '', mm.group(1)), mm.group(2), gloss(mm.group(3))])
            else:
                v.setdefault(kind, []).append([g, t, en])
            counts[kind] += 1
    js = '__VAR(' + json.dumps(out, ensure_ascii=False, separators=(',', ':')) + ');\n'
    os.makedirs(R + 'site/bible/var', exist_ok=True)
    open(R + 'site/bible/var/nt.js', 'w', encoding='utf-8').write(js)
    print('verses', len(out), 'words', counts, 'bytes', len(js.encode()))


if __name__ == '__main__':
    main(sys.argv[1])
