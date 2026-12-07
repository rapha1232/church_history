"""The same moment in eight liturgies (roadmap P3-04): five moments of the eucharistic prayer and the dismissal, quoted
from public-domain translations and shown side by side in src/pages/reference/ref-rites.html (built by tools/rites.py).

  python3 tools/liturgies.py --verify DIR   checks every quotation against the source texts saved in DIR:
      anf07.txt         Ante-Nicene Fathers vol. 7 (1886), plain text from ccel.org (https://ccel.org/ccel/schaff/anf07.txt)
      hapgood.txt       Hapgood, Service Book of the Holy Orthodox-Catholic Apostolic Church (1906), archive.org OCR text
      missal1861.txt    The Roman Missal translated into the English language for the use of the laity (1861),
                        archive.org OCR text (https://archive.org/details/romanmissaltran00churgoog)
      brightman1896.txt Brightman, Liturgies Eastern and Western, vol. 1 (1896), archive.org OCR text
                        (https://archive.org/details/liturgieseastern01hammuoft); the Armenian liturgy is pp. 412-457
      bcp1662.txt       the 1662 Book of Common Prayer, Holy Communion, from http://www.eskimo.com/~lhowell/bcp1662/
                        (the page's text with tags removed)

The ANF and Prayer Book texts are clean transcriptions and every quotation must occur in them word for word (letters
only, case ignored). The 1861 Missal and Hapgood come from OCR of the printed books, with broken words and misread
letters; a quotation from them must match a stretch of the OCR text at 90% or better, and the differences are the
OCR's errors corrected (for example "doininations" for "dominations"). Spelling and capitals follow the books.

Nothing here is paraphrased: where a liturgy has no text at that moment, the cell says so instead of a quotation.
"""
import difflib, html, os, re, sys

e = lambda s: html.escape(s, quote=False)

# the liturgies, in column order: key, name, family, source line
L = [
    ('roman', 'Roman', 'The Roman Canon (Latin rite)',
     'The Roman Missal translated into the English language for the use of the laity (1861).'),
    ('byz', 'Byzantine', 'St John Chrysostom (Orthodox and Byzantine Catholic)',
     'I. F. Hapgood, Service Book of the Holy Orthodox-Catholic Apostolic Church (1906).'),
    ('james', 'St James', 'Jerusalem; the West Syriac family, to which the Maronite anaphoras belong',
     'Ante-Nicene Fathers, vol. 7 (1886).'),
    ('mark', 'St Mark', 'Alexandria; the Coptic Church prays it as the Anaphora of St Cyril',
     'Ante-Nicene Fathers, vol. 7 (1886).'),
    ('addai', 'Addai and Mari', 'East Syriac (Assyrian Church of the East, Chaldean Catholic)',
     'Ante-Nicene Fathers, vol. 7 (1886).'),
    ('arm', 'Armenian', 'The Divine Liturgy of the Armenian Apostolic Church (and the Armenian Catholic Church)',
     'F. E. Brightman, Liturgies Eastern and Western, vol. 1 (1896), pp. 412–457, translated from the Jerusalem edition of 1873.'),
    ('eth', 'Ethiopian', 'The Anaphora of the Apostles (Ethiopian and Eritrean Orthodox Tewahedo Churches)',
     'F. E. Brightman, Liturgies Eastern and Western, vol. 1 (1896), pp. 194–244, translated from British Museum manuscripts of 1670–1868.'),
    ('bcp', 'Anglican', 'Holy Communion, Book of Common Prayer (1662)',
     'The Book of Common Prayer (1662).'),
]
SRC = {'roman': 'missal1861.txt', 'byz': 'hapgood.txt', 'james': 'anf07.txt', 'mark': 'anf07.txt',
       'addai': 'anf07.txt', 'arm': 'brightman1896.txt', 'eth': 'brightman1896.txt', 'bcp': 'bcp1662.txt'}
OCR = {'missal1861.txt', 'hapgood.txt', 'brightman1896.txt'}
# where the scan itself is cut, the part the scan shows is checked instead (the rest is the word the book prints)
CUT = {'Go, you are dismissed,': 'Go, you are dismi'}  # 1861 Missal, Ordinary of the Mass (after p. xliv): the line runs off the scanned page

# moments: title, what happens, then per liturgy either a list of (speaker, words) lines or a string note (no text)
M = [
    ('Lift up your hearts', 'The dialogue that opens the eucharistic prayer, the same in substance in every rite since the third century.', {
        'roman': [('Priest', 'The Lord be with you.'), ('People', 'And with thy spirit.'), ('Priest', 'Lift up your hearts.'),
                  ('People', 'We have lifted them up to the Lord.'), ('Priest', 'Let us give thanks to the Lord our God.'),
                  ('People', 'It is meet and just.')],
        'byz': [('Priest', 'The grace of our Lord Jesus Christ, and the love of God, and the fellowship of the Holy Spirit, be with you all.'),
                ('Choir', 'And with thy spirit.'), ('Priest', 'Lift up your hearts.'), ('Choir', 'We lift them up unto the Lord.'),
                ('Priest', 'Let us give thanks unto the Lord.'),
                ('Choir', 'Meet and right is it that we should adore the Father, the Son, and the Holy Spirit, the Trinity, one in Essence and undivided.')],
        'james': [('Priest', 'The love of the Lord and Father, the grace of the Lord and Son, and the fellowship and the gift of the Holy Spirit, be with us all.'),
                  ('People', 'And with thy spirit.'), ('Priest', 'Let us lift up our minds and our hearts.'),
                  ('People', 'It is becoming and right.')],
        'mark': [('Priest', 'The Lord be with all.'), ('People', 'And with thy spirit.'), ('Priest', 'Let us lift up our hearts.'),
                 ('People', 'We lift them up to the Lord.'), ('Priest', 'Let us give thanks to the Lord.'), ('People', 'It is meet and right.')],
        'addai': [('Priest', 'Lift up your minds:'),
                  ('People', 'They are towards Thee, O God of Abraham, Isaac, and Israel, O glorious King.'),
                  ('Priest', 'The oblation is offered to God, the Lord of all.')],
        'arm': [('Priest', 'The grace, the love and the divine sanctifying power of the Father and the Son and the Holy Ghost be with you and with all'),
                ('Clerks', 'Amen and with thy spirit'), ('Deacon', 'The doors, the doors With all wisdom and caution Lift up your minds with divine fear'),
                ('Clerks', 'We lift them up unto thee, o Lord almighty'), ('Deacon', 'And give thanks unto the Lord with the whole heart'),
                ('Clerks', 'It is meet and right')],
        'eth': [('Priest', 'The Lord be with you all'), ('People', 'With thy spirit'), ('Priest', 'Give ye thanks unto our God'),
                ('People', 'It is right, it is meet'), ('Priest', 'Lift up your hearts'), ('People', 'We lift them up unto the Lord our God')],
        'bcp': [('Priest', 'Lift up your hearts.'), ('People', 'We lift them up unto the Lord.'),
                ('Priest', 'Let us give thanks unto our Lord God.'), ('People', 'It is meet and right so to do.')],
    }),
    ('Holy, holy, holy', 'The Sanctus: the song of the seraphim in Isaiah 6, joined in most rites by the Hosanna of Palm Sunday.', {
        'roman': [('', 'Holy, holy, holy, Lord God of Sabaoth. Heaven and earth are full of thy glory. Hosanna in the highest. Blessed is he that cometh in the name of the Lord, Hosanna in the highest.')],
        'byz': [('Choir', 'Holy, holy, holy, Lord of Sabaoth; heaven and earth are full of thy glory: Hosanna in the highest: Blessed is he that cometh in the Name of the Lord. Hosanna in the highest.')],
        'james': [('People', 'Holy, holy, holy, O Lord of Sabaoth, the heaven and the earth are full of Thy glory. Hosanna in the highest; blessed is He that cometh in the name of the Lord. Hosanna in the highest.')],
        'mark': [('Priest', 'Holy, holy, holy, Lord God of Sabaoth. Heaven and earth are full of Thy glory.')],
        'addai': [('', 'Holy, holy, holy, Lord God Almighty; full are the heavens and the earth of His glory.')],
        'arm': [('Clerks', 'Holy holy holy Lord God of hosts heaven and earth are full of thy glory Blessing in the highest Blessed art thou that didst come and comest in the name of the Lord Hosanna in the highest')],
        'eth': [('Priest', 'Holy holy holy Lord of Sabaoth: the heavens and the earth are wholly full of the holiness of thy glory'),
                ('Deacon', 'Answer ye'), ('People', 'Holy holy holy Lord of Sabaoth the heavens and the earth are wholly full of the holiness of thy glory')],
        'bcp': [('', 'Holy, holy, holy, Lord God of hosts, heaven and earth are full of thy glory: Glory be to thee, O Lord most High. Amen.')],
    }),
    ('This is my Body', 'The words of Christ over the bread at the Last Supper (Matthew 26, Mark 14, Luke 22, 1 Corinthians 11).', {
        'roman': [('Priest', 'Who the day before he suffered, took bread into his holy and venerable hands, and with his eyes lifted up towards heaven, giving thanks to thee, Almighty God, his Father; he blessed it, brake it, and gave it to his disciples saying: Take and eat ye all of this, For this is my body.')],
        'byz': [('Priest', 'Take, eat, this is my Body which is broken for you, for the remission of sins.')],
        'james': [('Priest', 'Take, eat: this is my body, broken for you, and given for remission of sins.')],
        'mark': [('Priest', 'Take, eat.'), ('Priest', 'For this is my body, which is broken for you, and divided for the remission of sins.')],
        'addai': 'This text has no words of institution: the prayer goes from the thanksgiving to the remembrance and the calling down of the Spirit.',
        'arm': [('Priest', 'Then taking the bread in his holy divine immortal immaculate and creative hands he blessed, gave thanks, brake it and gave it to his chosen and holy disciples sitting at meat with him saying'),
                ('Priest', 'Take eat: this is my body which is distributed for you and for many for the expiation and remission of sins'),
                ('Clerks', 'Amen')],
        'eth': ('The rubrics printed between the words (where the priest blesses, breaks and points to the bread) are left out, marked …',
                [('Priest', 'In the same night in which they betrayed him he took bread'), ('People', 'We believe that this is true: we believe'),
                 ('Priest', 'in his hands holy and blessed that were without spot: he looked up to heaven toward thee his Father … he gave thanks … he blessed … and brake and gave it to his disciples … and said unto them Take, eat: … this bread … is my body … which is broken for you for forgiveness of sin'),
                 ('People', 'Amen amen amen: we believe and confess: we praise thee, our Lord and our God. This is true: we believe')]),
        'bcp': [('Priest', 'Who, in the same night that he was betrayed, took Bread; and, when he had given thanks, he brake it, and gave it to his disciples, saying, Take, eat, this is my Body which is given for you: Do this in remembrance of me.')],
    }),
    ('Send thy Holy Spirit', 'The epiclesis: the prayer that the Spirit come upon the gifts, or upon the people and the gifts.', {
        'roman': ('The Roman Canon names no Spirit. Its nearest petition comes before the words of institution:',
                  [('Priest', 'Which oblation do thou, O God, vouchsafe in all respects, to bless, approve, ratify, and accept; that it may be made for us the body and blood of thy most beloved Son Jesus Christ our Lord.')]),
        'byz': [('Priest', 'Again we offer unto thee this reasonable and unbloody service. And we beseech and implore thee, and offer our supplications unto thee, that thou wilt send thy Holy Spirit upon us, and upon these Gifts here spread forth.'),
                ('Priest', 'Transmuting them by thy Holy Spirit.')],
        'james': [('Priest', 'This Thine all-holy Spirit, send down, O Lord, upon us, and upon these offered holy gifts;'),
                  ('Priest', 'That coming, by His holy and good and glorious appearing, He may sanctify this bread, and make it the holy body of Thy Christ.')],
        'mark': [('Priest', 'Send down upon us also and upon this bread and upon these chalices Thy Holy Spirit, that by His all-powerful and divine influence He may sanctify and consecrate them, and make this bread the body.')],
        'addai': [('Priest', 'And may Thy Holy Spirit come, O Lord, and rest upon this oblation of Thy servants which they offer, and bless and sanctify it;')],
        'arm': ('Said by the priest privately, and then over the bread, the cup, and both, each thrice:',
                [('Priest', 'We adore and we beseech and ask thee, o good God, send upon us and upon these gifts here set forth thy coeternal and consubstantial Holy Spirit'),
                 ('Priest', 'by whom blessing this bread thou wilt make it truly the body of our Lord and Saviour Jesus Christ'),
                 ('Priest', 'and blessing this cup thou wilt make it really the blood of our Lord and Saviour Jesus Christ'),
                 ('Priest', 'by whom blessing this bread and this wine thou wilt make them truly the body and blood of our Lord and Saviour Jesus Christ, changing them by thine Holy Spirit')]),
        'eth': [('Priest', 'We pray thee, Lord, and beseech thee that thou wouldest send the Holy Ghost and power upon this bread … and over this cup'),
                ('People', 'Amen: Lord have mercy upon us, Lord have mercy upon us, Lord be propitious unto us'),
                ('Priest', 'May he make it … the body and blood of our Lord and our Saviour Jesus Christ for ever and ever')],
        'bcp': ('The 1662 prayer has no epiclesis. In its place, before the words of institution:',
                [('Priest', 'Hear us, O merciful Father, we most humbly beseech thee; and grant that we receiving these thy creatures of bread and wine, according to thy Son our Saviour Jesus Christ\'s holy institution, in remembrance of his death and passion, may be partakers of his most blessed Body and Blood.')]),
    }),
    ('Go in peace', 'The dismissal, which in the West gave the whole service its name: missa, from “Ite, missa est”.', {
        'roman': [('Priest', 'The Lord be with you.'), ('People', 'And with thy spirit.'), ('Priest', 'Go, you are dismissed,'), ('', 'or: Let us bless the Lord.'),
                  ('People', 'Thanks be to God.')],
        'byz': [('Priest', 'Let us depart in peace.'), ('Choir', 'In the Name of the Lord.')],
        'james': [('Deacon', 'In the peace of Christ let us go on:'), ('People', 'In the name of the Lord. Sir, pronounce the blessing.')],
        'mark': [('Deacon', 'Depart in peace:'), ('People', 'In the name of the Lord.')],
        'addai': ('No spoken dismissal; the service ends with the final blessing:',
                  [('Priest', 'May our Lord Jesus Christ, to whom we have ministered, and whom we have seen and honoured in His renowned, holy, life-giving, and divine mysteries, Himself render us worthy of the splendid glory of His kingdom.')]),
        'arm': [('Priest', 'Be ye blessed with the grace of the Holy Ghost Go in peace and the Lord be with you all. Amen.')],
        'eth': [('Deacon', 'Depart in peace'), ('Priest', 'The Lord be with you all'), ('People', 'With thy spirit. Amen')],
        'bcp': [('Priest', 'The peace of God, which passeth all understanding, keep your hearts and minds in the knowledge and love of God, and of his Son Jesus Christ our Lord: and the blessing of God Almighty, the Father, the Son, and the Holy Ghost, be amongst you and remain with you always. Amen.')],
    }),
]


def parts(cell):
    """(note, lines) for a cell: lines is [] when the liturgy has no text at this moment"""
    if isinstance(cell, str):
        return cell, []
    if isinstance(cell, tuple):
        return cell
    return None, cell


def letters(s):
    return re.sub(r'[^a-z]', '', s.lower())


def section():
    out = ['<section class="rt-g lm" id="rt-moments"><h3>The same moment in eight liturgies</h3>',
           '<p class="lm-intro">Five moments of the Eucharist in the words of eight liturgies, each quoted from an old public-domain '
           'English translation. The Roman, Byzantine and Anglican texts are those of their churches today in older English; '
           'St James, St Mark and Addai and Mari are the ancient anaphoras behind the Maronite and Syriac, the Coptic, and the '
           'Assyrian and Chaldean liturgies, in the translation of the Ante-Nicene Fathers. The Armenian is the liturgy of that church today, '
           'and the Ethiopian is the Anaphora of the Apostles, the usual anaphora of the Ethiopian and Eritrean churches, both '
           'in Brightman\'s literal translations of 1896, which print the people\'s parts with little punctuation.</p>']
    for title, what, cells in M:
        out.append('<div class="lm-m"><h4 class="rt-c">%s</h4><p class="lm-what">%s</p><div class="lm-grid">' % (e(title), e(what)))
        for key, name, fam, _ in L:
            note, lines = parts(cells[key])
            body = ''
            if note:
                body += '<p class="lm-note">%s</p>' % e(note)
            if lines:
                body += '<blockquote class="lm-q">%s</blockquote>' % ''.join(
                    '<p>%s%s</p>' % ('<span class="lm-sp">%s.</span> ' % e(sp) if sp else '', e(w)) for sp, w in lines)
            out.append('<div class="lm-c" data-rite="%s"><p class="lm-r">%s <span>%s</span></p>%s</div>' % (key, e(name), e(fam), body))
        out.append('</div></div>')
    out.append('<p class="lm-src">Sources: %s Speakers are given as the books give them. '
               'Spelling and capitals follow each book.</p></section>' % e(' '.join(
                   '%s: %s' % (n, s) for k, n, _, s in L if k in ('roman', 'byz', 'arm', 'eth', 'bcp')) + ' St James, St Mark, Addai and Mari: '
                   'Ante-Nicene Fathers, vol. 7 (1886).'))
    return ''.join(out)


def best(q, text):
    """the best match ratio of q against any stretch of text the same length (both letters only)"""
    n = len(q)
    if q in text:
        return 1.0
    seed, top = q[:12], 0.0
    starts = [m.start() for m in re.finditer(re.escape(seed), text)] or []
    for k in range(0, len(q) - 12, 12):
        starts += [max(0, m.start() - k) for m in re.finditer(re.escape(q[k:k + 12]), text)]
    for s in set(starts):
        for d in (-6, 0, 6):
            w = text[max(0, s + d):max(0, s + d) + n]
            top = max(top, difflib.SequenceMatcher(None, q, w, autojunk=False).ratio())
    return top


def verify(d):
    txt = {}
    for f in set(SRC.values()):
        p = os.path.join(d, f)
        if not os.path.exists(p):
            sys.exit('missing %s' % p)
        t = open(p, encoding='utf-8', errors='replace').read()
        t = re.sub(r'\(\s*[a-e]\s*\)', '', t) if f == 'bcp1662.txt' else t  # the Prayer Book's marginal (a)-(e) to the manual acts
        txt[f] = letters(re.sub(r'-\s*\n\s*', '', t))
    bad = n = 0
    for title, _, cells in M:
        for key, *_ in L:
            for sp, w in parts(cells[key])[1]:
                f = SRC[key]; n += 1
                # "…" marks words of the book left out (rubrics printed inside the text): each piece is checked
                qs = [letters(x) for x in CUT.get(w, w).split('…') if letters(x)]
                q = qs[0] if len(qs) == 1 else ''
                if len(qs) > 1:
                    need = 0.9 if f in OCR else 1.0
                    r = min(best(x, txt[f]) for x in qs)
                    if r < need:
                        bad += 1; print('NOT FOUND %s / %s (%.2f): %s' % (title, key, r, w[:70]))
                    continue
                r = best(q, txt[f])
                if r < 1 and f == 'bcp1662.txt' and q[1:] in txt[f]:
                    r = 1.0  # the web page sets the first letter of a paragraph as a drop capital image
                need = 0.9 if f in OCR else 1.0
                if r < need and f in OCR and len(q) >= 30:
                    # a page break puts the running head in the middle of the text in the OCR: check the two pieces
                    r = max([min(best(q[:k], txt[f]), best(q[k:], txt[f])) for k in range(15, len(q) - 14, 3)] or [r])
                if r < need:
                    bad += 1
                    print('NOT FOUND %s / %s (%.2f): %s' % (title, key, r, w[:70]))
    print('%d quotations, %d not found' % (n, bad))
    return bad == 0


if __name__ == '__main__':
    if len(sys.argv) == 3 and sys.argv[1] == '--verify':
        sys.exit(0 if verify(sys.argv[2]) else 1)
    print(section())
