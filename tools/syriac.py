"""Builds site/bible/syriac.js for the Syriac primer (#ref-primer, roadmap P4-01): the 50 lexemes (dictionary words)
that occur most often in the Peshitta New Testament, each with how often it occurs and one verse that shows it, in
Syriac and in the King James Version (site/bible/kjv), and the Lord's Prayer (Matthew 6:9-13) word by word.

  python3 tools/syriac.py PATH/TO/syrnt   write site/bible/syriac.js from a checkout of github.com/ETCBC/syrnt
  python3 tools/syriac.py --say           add or refresh how to say the words in the shipped file (no dataset needed)
  python3 tools/syriac.py --check         check the shipped file against the app's KJV and itself
  python3 tools/syriac.py --fetch-audio   download the two Commons recordings (checked by SHA-1), make MP3 copies

The Syriac text and its lexemes come from the ETCBC/syrnt Text-Fabric dataset (MIT; the Peshitta text is in the public
domain; the lexical database is SEDRA by George A. Kiraz and James W. Bennett), read with the text-fabric package.
SEDRA gives no English glosses in that dataset, so, as in the Latin primer, there are no glosses: each word has the
shortest verse that contains it (ties broken by order in the New Testament) with the KJV beside it. The prefixes d-, w-,
b- and l-, written joined to the next word, are not lexemes of their own in SEDRA and are not counted. --check needs
neither the dataset nor text-fabric: it checks that every example form is in its verse, that every form in the Lord's
Prayer is a word of the verse, and that the English is the app's KJV text of that verse.
"""
import json, os, re, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + '/'
OUT = R + 'site/bible/syriac.js'
BOOKS = {'Matthew': 'MAT', 'Mark': 'MAR', 'Luke': 'LUK', 'John': 'JOH', 'Acts': 'ACT', 'Romans': 'ROM',
         '1_Corinthians': '1CO', '2_Corinthians': '2CO', 'Galatians': 'GAL', 'Ephesians': 'EPH', 'Philippians': 'PHI',
         'Colossians': 'COL', '1_Thessalonians': '1TH', '2_Thessalonians': '2TH', '1_Timothy': '1TI', '2_Timothy': '2TI',
         'Titus': 'TIT', 'Philemon': 'PHM', 'Hebrews': 'HEB', 'James': 'JAM', '1_Peter': '1PE', '2_Peter': '2PE',
         '1_John': '1JO', '2_John': '2JO', '3_John': '3JO', 'Jude': 'JUD', 'Revelation': 'REV'}


def kjv():
    out, names = {}, {}
    for line in open(R + 'site/bible/kjv/nt.js', encoding='utf-8'):
        m = re.match(r'^__BIB\((.*)\);$', line.strip())
        if not m: continue
        x = json.loads('[' + m.group(1) + ']')
        for c, vs in x[-1]:
            for v in vs: out[(x[-2], c, v[0])] = re.sub(r'<[^>]+>', '', v[1])
    t = open(R + 'site/bible/manifest.js', encoding='utf-8').read()
    m = json.loads(t[t.index('(') + 1:t.rindex(')')])
    for b in [e for e in m['eds'] if e['id'] == 'kjv'][0]['books']: names[b[0]] = b[2]
    return out, names


def build(path):
    from tf.fabric import Fabric
    api = Fabric(locations=os.path.join(path, 'tf/0.1'), silent=True).load('book chapter verse word lexeme', silent=True)
    F, L, T = api.F, api.L, api.T
    en, nm = kjv()
    verses = []                                     # (code, chapter, verse, [(form, lexeme)])
    for v in F.otype.s('verse'):
        b, c, n = T.sectionFromNode(v)
        verses.append((BOOKS[b], c, n, [(F.word.v(w), F.lexeme.v(w)) for w in L.d(v, otype='word')]))
    count, where = {}, {}
    for i, (b, c, n, ws) in enumerate(verses):
        for f, x in ws:
            count[x] = count.get(x, 0) + 1
            where.setdefault(x, [])
            if not where[x] or where[x][-1] != i: where[x].append(i)
    total = sum(count.values())
    words = []
    for x in sorted(count, key=lambda x: (-count[x], x))[:50]:
        i = min((i for i in where[x] if verses[i][:3] in en), key=lambda i: (len(' '.join(f for f, _ in verses[i][3])), i))
        b, c, n, ws = verses[i]
        words.append([x, count[x], [f for f, y in ws if y == x][0], ' '.join(f for f, _ in ws), '%s~%d~%d' % (b, c, n),
                      en[(b, c, n)], '%s %d:%d' % (nm[b], c, n)])
    prayer = [[n, [[f, x] for f, x in ws], en[(b, c, n)]] for b, c, n, ws in verses if b == 'MAT' and c == 6 and 9 <= n <= 13]
    return dump(say({'total': total, 'lexemes': len(count), 'words': words, 'prayer': prayer}))


# ---- How to say it (owner's decision, P4-04: Syriac stays a content feature; where it is written, say how it sounds) --
# The pronunciation is the West Syriac one (o for the long a), as in the alphabet table and the Western recording.
# Lord's Prayer: Gareth Hughes's transliteration on Wikimedia Commons, "File:Aboun Dbashmayo - the Lord's Prayer in
# Syriac (ܐܒܘܢ ܕܒܫܡܝܐ).oga" (GFDL, relicensed CC BY-SA 3.0). His text differs from the Peshitta in three places; those
# words (marked 1) are given by the same rules from the vowel-pointed text on "File:Recording 1648798987707.ogg"
# (Florin Ciprian Bodin, CC BY 3.0), with the long a said o: ܨܒܝܢܟ (he has ܣ), ܘܠܐ (he has ܠܐ), ܦܨܢ (he has ܦܨܐ ܠܢ).
# The four words before the prayer (Matthew 6:9a, "After this manner therefore pray ye") are in neither, and have none.
PRAYER_SAY = {
    'ܐܒܘܢ': 'abun', 'ܕܒܫܡܝܐ': 'd-bašmayo', 'ܢܬܩܕܫ': 'nethqadaš', 'ܫܡܟ': 'šmokh', 'ܬܐܬܐ': 'tithe',
    'ܡܠܟܘܬܟ': 'malkuthokh', 'ܢܗܘܐ': 'nehwe', 'ܨܒܝܢܟ': 'ṣebyonokh|1', 'ܐܝܟܢܐ': 'aykano', 'ܐܦ': 'oph',
    'ܒܐܪܥܐ': 'bar`o', 'ܗܒ': 'hab', 'ܠܢ': 'lan', 'ܠܚܡܐ': 'laḥmo', 'ܕܣܘܢܩܢܢ': 'd-sunqonan', 'ܝܘܡܢܐ': 'yowmono',
    'ܘܫܒܘܩ': 'wašbuq', 'ܚܘܒܝܢ': 'ḥawbayn', 'ܕܐܦ': 'doph', 'ܚܢܢ': 'ḥnan', 'ܫܒܩܢ': 'šbaqan',
    'ܠܚܝܒܝܢ': 'l-ḥayobayn', 'ܘܠܐ': 'w-lo|1', 'ܬܥܠܢ': 'ta`lan', 'ܠܢܣܝܘܢܐ': 'l-nesyuno', 'ܐܠܐ': 'elo',
    'ܦܨܢ': 'paṣon|1', 'ܡܢ': 'men', 'ܒܝܫܐ': 'bišo', 'ܡܛܠ': 'meṭul', 'ܕܕܝܠܟ': 'd-dilokh', 'ܗܝ': 'hi',
    'ܡܠܟܘܬܐ': 'malkutho', 'ܘܚܝܠܐ': 'w-ḥaylo', 'ܘܬܫܒܘܚܬܐ': 'w-tešbuḥto', 'ܠܥܠܡ': 'l`olam', 'ܥܠܡܝܢ': '`olmin'}
AUDIO = [
    {'file': 'syriac-west.ogg', 'title': 'Abunbshmayo.ogg', 'who': 'PaddyMacConghaile', 'licence': 'CC0',
     'how': 'West Syriac, as on this page'},
    {'file': 'syriac-east.ogg', 'title': 'Recording 1648798987707.ogg', 'who': 'Florin Ciprian Bodin', 'licence': 'CC BY 3.0',
     'how': 'East Syriac'}]
# The 50 words: what Wiktionary gives for the word (its transliteration, or its IPA where it gives no transliteration,
# or its Western IPA where it gives one), then the West Syriac sound used here. Where Wiktionary gives no Western form,
# the long a (ā) is said o and the other long vowels are said short, as in the West Syriac tradition. A word is left
# out (None) when Wiktionary has no Classical Syriac entry for it, or has one only for another word written the same
# (ܠ and ܒ: the letters, not the prepositions; ܐܬܐ: "sign", not the verb "come"; ܚܝܐ: the noun "life", while the
# Peshitta's ܚܝܐ is as often the verb "live" and the adjective "living").
LEX_SAY = {
    'ܠ': None, 'ܗܘܐ': None, 'ܗܘ': ('hū', 'hu'), 'ܡܢ': ('men', 'men'), 'ܠܐ': ('lā', 'lo'),
    'ܐܡܪ': ('ʾemar', 'emar'), 'ܕܝܢ': ('den', 'den'), 'ܥܠ': None, 'ܐܢܐ': ('ʾĕnā', 'eno'), 'ܗܢܐ': ('[hɑnɑʔ]', 'hono'),
    'ܐܢܬ': ('ʾa[n]t, [ʔat]', 'at'), 'ܟܠ': None, 'ܐܠܗܐ': ('ʾalāhā', 'aloho'), 'ܟܕ': None,
    'ܝܫܘܥ': ('yešuʿ, Western [jeˈʃuʕ]', 'yešu`'), 'ܐܝܬ': ('ʾīṯ', 'ith'), 'ܓܝܪ': None, 'ܐܬܐ': None, 'ܐܝܢܐ': None,
    'ܒ': None, 'ܒܪܐ': ('brā', 'bro'), 'ܐܠܐ': ('ʾellā, Western [ˈʔe.lo]', 'elo'), 'ܐܦ': None, 'ܐܝܟ': ('ʾāḵ', 'okh'),
    'ܡܪܝܐ': ('māryā', 'moryo'), 'ܡܛܠ': None, 'ܚܕ': ('ḥad', 'ḥad'), 'ܚܙܐ': ('[ħ(ə)zɑ]', 'ḥzo'), 'ܥܡ': ('[ʕam]', '`am'),
    'ܐܢܫܐ': ('[ʾĕ]nāšā', 'nošo'), 'ܥܒܕ': None, 'ܝܕܥ': ('ʔīḏaʕ', 'idha`'), 'ܐܢ': None, 'ܠܘܬ': ('ləwāṯ', 'lwoth'),
    'ܡܫܝܚܐ': ("m'šīḥoʾ (Western)", 'mšiḥo'), 'ܩܡ': None, 'ܝܗܒ': ('/jəhab/ [jav]', 'yav'), 'ܫܡܥ': ('[ʃ(ə)maʕ]', 'šma`'),
    'ܡܕܡ': ('meddem', 'meddem'), 'ܪܘܚܐ': ('rūḥā, Western [ˈru.ħo]', 'ruḥo'), 'ܐܒܐ': ('ʾăḇā', 'avo'),
    'ܫܟܚ': ('[ʃkaħ]', 'škaḥ'), 'ܐܙܠ': None, 'ܣܓܝܐܐ': None, 'ܒܝܬܐ': ('baytā, Western [ˈbɑj.to]', 'bayto'),
    'ܚܝܐ': None, 'ܪܒܐ': ('rabbā', 'rabbo'), 'ܢܦܫܐ': ('nap̄šā', 'nafšo'), 'ܥܠܡܐ': ('ˁālmā', '`olmo'),
    'ܡܠܬܐ': ('melləṯā, Western [ˈmel.θo]', 'meltho')}
# Letters of each sound in a transliteration, for the check that it spells the Syriac word's consonants.
SOUND = {'b': 'ܒ', 'v': 'ܒ', 'g': 'ܓ', 'gh': 'ܓ', 'd': 'ܕ', 'dh': 'ܕ', 'h': 'ܗ', 'w': 'ܘ', 'z': 'ܙ', 'ḥ': 'ܚ',
         'ṭ': 'ܛ', 'y': 'ܝ', 'k': 'ܟ', 'kh': 'ܟ', 'l': 'ܠ', 'm': 'ܡ', 'n': 'ܢ', 's': 'ܣܨ', 'ṣ': 'ܨ', '`': 'ܥ',
         'p': 'ܦ', 'ph': 'ܦ', 'f': 'ܦ', 'q': 'ܩ', 'r': 'ܪ', 'š': 'ܫ', 't': 'ܬ', 'th': 'ܬ'}
VOWELS = 'aeiou'
# Syriac letters a transliteration may leave unwritten: alaph, he, waw and yudh as vowel letters; nun before a
# consonant (ʾantōn is said atton). Every other letter must be spelled.
SILENT = 'ܐܗܘܝܢ'


def units(tr):
    out, i = [], 0
    while i < len(tr):
        two = tr[i:i + 2]
        if two in ('gh', 'dh', 'kh', 'ph', 'th') : out.append(two); i += 2
        else: out.append(tr[i]); i += 1
    return out


def spells(tr, form):
    """True if the consonants of tr, in order, are the letters of form, allowing for the letters in SILENT."""
    cons = [u for u in units(tr.replace('-', '')) if u not in VOWELS]
    letters = [c for c in form if 'ܐ' <= c <= 'ܬ']
    def go(i, j):
        if i == len(cons): return all(c in SILENT for c in letters[j:])
        if j == len(letters): return False
        if letters[j] in SOUND.get(cons[i], '') and go(i + 1, j + 1): return True
        if i and cons[i] == cons[i - 1] and go(i + 1, j): return True        # a doubled consonant, written once
        return letters[j] in SILENT and go(i, j + 1)
    return go(0, 0)


def english(tr):
    """A sound-spelling for English readers: syllables joined by hyphens, a prefix joined with an apostrophe. A single
    consonant between vowels starts the next syllable; of two or more, the last does."""
    def c(x, last=False): return 'ff' if last and x in ('ph', 'f') else SAY_C.get(x, x)
    out = []
    for part in tr.split('-'):
        u = units(part)
        nuc = [k for k, x in enumerate(u) if x in VOWELS and not (k and u[k - 1] in VOWELS)]
        if not nuc: out.append(''.join(c(x) for x in u)); continue
        res, onset = [], u[:nuc[0]]
        for n, k in enumerate(nuc):
            end = nuc[n + 1] if n + 1 < len(nuc) else len(u)
            v = ''.join(x for x in u[k:end] if x in VOWELS)
            cons = [x for x in u[k + 1:end] if x not in VOWELS]
            coda = cons[:-1] if n + 1 < len(nuc) else cons
            res.append(''.join(c(x) for x in onset) + say_v(v, bool(coda)) +
                       ''.join(c(x, n + 1 == len(nuc) and m + 1 == len(coda)) for m, x in enumerate(coda)))
            onset = cons[-1:]
        out.append('-'.join(res))
    return "'".join(out)


SAY_C = {'š': 'sh', 'ḥ': 'h', 'ṭ': 't', 'ṣ': 's', 'q': 'k', '`': "'", 'ph': 'f'}


def say_v(v, closed):
    if v in ('ay', 'ai'): return 'ai'
    if v in ('aw', 'ow'): return 'ow'
    return {'a': 'a' if closed else 'ah', 'e': 'e' if closed else 'eh', 'i': 'i' if closed else 'ee',
            'o': 'o' if closed else 'oh', 'u': 'oo'}.get(v, v)


def say(d):
    """Add how to say it: words get [..., Wiktionary's form, West sound, English sound-spelling] ('' where there is
    none); prayer words get [form, lexeme, transliteration, English sound-spelling, 1 if given by rule]; and the
    recordings."""
    for w in d['words']:
        x = LEX_SAY.get(w[0])
        w[7:] = [x[0], x[1], english(x[1])] if x else ['', '', '']
    for v in d['prayer']:
        for w in v[1]:
            t, _, rule = (PRAYER_SAY.get(w[0]) or '').partition('|')
            if v[0] == 9 and v[1].index(w) < 4: t, rule = '', ''       # "After this manner therefore pray ye"
            w[2:] = [t, english(t) if t else '', 1 if rule else 0]
    d['audio'] = [{'src': [a['file'], a['file'][:-4] + '.mp3'], 'how': a['how'], 'who': a['who'], 'licence': a['licence'],
                   'title': a['title']} for a in AUDIO
                  if os.path.isfile(R + 'site/bible/audio/' + a['file'])]   # a recording ships only once its file is here
    return d


def fetch_audio():
    """Download the recordings from Wikimedia Commons, check each against the size and SHA-1 Commons gives and that
    it is Ogg, then make the MP3 copy with ffmpeg. Commons refuses requests from some networks (HTTP 429); run it
    from another one, then run --say and --check."""
    import hashlib, subprocess, urllib.parse, urllib.request
    ua = {'User-Agent': 'church-history-app/1.0 (build script)'}
    os.makedirs(R + 'site/bible/audio', exist_ok=True)
    for a in AUDIO:
        q = 'https://commons.wikimedia.org/w/api.php?' + urllib.parse.urlencode(
            {'action': 'query', 'titles': 'File:' + a['title'], 'prop': 'imageinfo', 'iiprop': 'url|size|sha1', 'format': 'json'})
        info = list(json.load(urllib.request.urlopen(urllib.request.Request(q, headers=ua)))['query']['pages'].values())[0]['imageinfo'][0]
        b = urllib.request.urlopen(urllib.request.Request(info['url'].split('?')[0], headers=ua)).read()
        if len(b) != info['size'] or hashlib.sha1(b).hexdigest() != info['sha1'] or b[:4] != b'OggS':
            sys.exit('FAIL: %s is not the file on Commons' % a['title'])
        f = R + 'site/bible/audio/' + a['file']
        open(f, 'wb').write(b)
        subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', f, '-b:a', '64k', f[:-4] + '.mp3'], check=True)
        print('fetched', a['title'], '->', a['file'], 'and', a['file'][:-4] + '.mp3')


def dump(d): return '__SYRIAC(' + json.dumps(d, ensure_ascii=False, separators=(',', ':')) + ');\n'


def check():
    t = open(OUT, encoding='utf-8').read()
    d = json.loads(t[t.index('(') + 1:t.rindex(')')])
    en, _ = kjv()
    bad = []
    if len(d['words']) != 50: bad.append('%d words, not 50' % len(d['words']))
    syr = re.compile(r'^[ܐ-ݏ܀-܏]+$')
    for x, n, f, v, ref, e, label in (w[:7] for w in d['words']):
        b, c, vn = ref.split('~')
        if not syr.match(x) or not syr.match(f): bad.append('not Syriac: ' + x)
        if f not in v.split(' '): bad.append('%s: %s is not in %s' % (x, f, ref))
        if en.get((b, int(c), int(vn))) != e: bad.append('%s: the English of %s is not the KJV text' % (x, ref))
    if [v[0] for v in d['prayer']] != [9, 10, 11, 12, 13]: bad.append('the Lord\'s Prayer is not Matthew 6:9-13')
    for n, ws, e in d['prayer']:
        if en.get(('MAT', 6, n)) != e: bad.append('Matthew 6:%d is not the KJV text' % n)
        if not all(syr.match(w[0]) and syr.match(w[1]) for w in ws): bad.append('Matthew 6:%d: not Syriac' % n)
    for w in d['words']:
        x = LEX_SAY.get(w[0], 'missing')
        if x == 'missing': bad.append('%s has no entry in LEX_SAY' % w[0])
        elif x and not spells(x[1], w[0]): bad.append('%s: "%s" does not spell it' % (w[0], x[1]))
        if w[7:] != ([x[0], x[1], english(x[1])] if x and x != 'missing' else ['', '', '']): bad.append('%s: the sound-spelling is stale; run --say' % w[0])
    for n, ws, e in d['prayer']:
        for i, w in enumerate(ws):
            if n == 9 and i < 4:
                if w[2]: bad.append('Matthew 6:9: %s is before the prayer and has no source' % w[0])
                continue
            t = (PRAYER_SAY.get(w[0]) or '').split('|')[0]
            if not t: bad.append('Matthew 6:%d: %s has no sound-spelling' % (n, w[0]))
            elif not spells(t, w[0]): bad.append('Matthew 6:%d: "%s" does not spell %s' % (n, t, w[0]))
            elif w[2:4] != [t, english(t)]: bad.append('Matthew 6:%d: %s is stale; run --say' % (n, w[0]))
    for a in d.get('audio', []):
        for f in a['src']:
            if not os.path.isfile(R + 'site/bible/audio/' + f): bad.append('missing recording site/bible/audio/' + f)
    if bad: sys.exit('FAIL: site/bible/syriac.js:\n  ' + '\n  '.join(bad))
    print('syriac: the 50 most frequent Peshitta lexemes, each form in its verse, the English the app\'s KJV; '
          '%d of 50 words and every word of the prayer with a sound-spelling that spells the Syriac; %d recordings'
          % (sum(1 for w in d['words'] if w[8]), len(d.get('audio', []))))


if __name__ == '__main__':
    if '--check' in sys.argv: check()
    elif '--fetch-audio' in sys.argv: fetch_audio()
    elif '--say' in sys.argv:                       # update how to say it in the shipped file, without the dataset
        t = open(OUT, encoding='utf-8').read(); d = json.loads(t[t.index('(') + 1:t.rindex(')')])
        for v in d['prayer']: v[1] = [w[:2] for w in v[1]]
        for w in d['words']: del w[7:]
        open(OUT, 'w', encoding='utf-8').write(dump(say(d))); print('updated', OUT)
    elif len(sys.argv) == 2:
        s = build(sys.argv[1]); open(OUT, 'w', encoding='utf-8').write(s); print('wrote', OUT, len(s), 'bytes')
    else: sys.exit(__doc__)
