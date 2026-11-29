"""What the churches teach (#ref-traditions): src/pages/reference/ref-traditions.html.

    python3 tools/traditions.py                  # rebuild the page from TOPICS below
    python3 tools/traditions.py --check          # fail if the page is out of date or a quotation is not in its source
    python3 tools/traditions.py --fetch DIR      # once: add the Orthodox Longer Catechism (1830), Luther's Small Catechism
                                                 # (1529) and the Baptist Confession of 1688 to the documents library,
                                                 # from Schaff's Creeds of Christendom (CCEL ThML files creeds2.xml and
                                                 # creeds3.xml in DIR; public domain)

Each topic sets out, tradition by tradition, a one-sentence summary written for this edition and one or two
quotations from that tradition's own documents in the library (content/docs.json, shown at #ref-texts). Every
quotation must appear word for word in its document, or the script stops: nothing is paraphrased into quotation
marks. Summaries describe what a church teaches; they are not judgements on whether it is true.
"""
import html, json, os, re, sys, unicodedata

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
DOCSP = os.path.join(ROOT, 'content', 'docs.json')
TEXTS = os.path.join(ROOT, 'src', 'pages', 'reference', 'ref-texts.html')
PAGE = os.path.join(ROOT, 'src', 'pages', 'reference', 'ref-traditions.html')

# ------------------------------------------------------------------ the documents added to the library
NEW_DOCS = [
 {'id': 'philaret', 'file': 'creeds2.xml', 'div': 'The Longer Catechism of the Orthodox, Catholic, Eastern Church.', 'stop': 'Old Catholic Union Creeds.',
  'title': 'The Longer Catechism of the Orthodox Church (Philaret)', 'date': '1830', 'fam': 'Orthodox', 'ctx': ['xiii-2'],
  'intro': 'The catechism of Metropolitan Philaret of Moscow, approved by the Holy Synod of the Russian Church in 1830. For a century it was the most widely used summary of Orthodox teaching: the Creed, prayer and the commandments, in 600 questions and answers.',
  'src': 'Translated by R. W. Blackmore (Aberdeen, 1845), in Schaff, Creeds of Christendom II; public domain.'},
 {'id': 'luthersmall', 'file': 'creeds3.xml', 'div': "Luther's Small Catechism. A.D. 1529.", 'stop': None,
  'title': 'Luther’s Small Catechism', 'date': '1529', 'fam': 'Lutheran', 'ctx': ['xi-2'],
  'intro': 'Luther’s catechism for households: the Ten Commandments, the Creed, the Lord’s Prayer, Baptism, Confession and the Sacrament of the Altar, each with “What does this mean?”. It is part of the Lutheran Book of Concord.',
  'src': 'English translation in Schaff, Creeds of Christendom III; public domain.'},
 {'id': 'baptist1688', 'file': 'creeds3.xml', 'div': 'The Baptist Confession of 1688, or The Philadelphia Confession.', 'stop': None,
  'title': 'The Baptist Confession of 1688 (Philadelphia Confession): its distinctive chapters', 'date': '1677 / 1688', 'fam': 'Baptist', 'ctx': ['xi-4'],
  'intro': 'The confession of the Particular (Calvinistic) Baptists of London, first printed in 1677 and reissued in 1688–89, later adopted by the Philadelphia Association. It follows the Westminster Confession closely; these are the chapters where it differs, on the Church, the civil magistrate and baptism, as Schaff prints them with his notes.',
  'src': 'Schaff, Creeds of Christendom III (selection by Howard Osgood); public domain.'},
]

def _txt(s):
    s = re.sub(r'<span lang="DE".*?</span>', ' ', s, flags=re.S)
    s = re.sub(r'<note.*?</note>', ' ', s, flags=re.S)
    s = re.sub(r'</?(span|i|b|em|cite|sc|sup|sub)(\s[^>]*)?>', '', s)
    s = re.sub(r'<[^>]+>', ' ', s)
    s = html.unescape(s)
    s = re.sub(r'\s+', ' ', s).strip()
    return re.sub(r'\s+([,.;:?!])', r'\1', s)

def extract(dirpath, d):
    s = open(os.path.join(dirpath, d['file']), encoding='utf-8').read()
    i = s.index('title="' + d['div'])
    if d['stop']: j = s.index('title="' + d['stop'], i)
    else:
        lv = int(s[s.rindex('<div', 0, i) + 4]); m = re.compile(r'</?div[1-%d][ >]' % lv).search(s, i + 10); j = m.start() if m else len(s)
    seg = s[s.index('>', i) + 1:j]
    out = []
    for m in re.finditer(r'<(h[2-5])(?:\s[^>]*)?(?<!/)>(.*?)</\1>|<p(\s[^>]*)?(?<!/)>(.*?)</p>|<tr(?:\s[^>]*)?>(.*?)</tr>', seg, re.S):
        if m.group(1):
            t = _txt(m.group(2))
            if t and not t.startswith('III.') and not t.startswith('II.'): out.append({'h': t})
        elif m.group(4) is not None:
            attrs, t = m.group(3) or '', _txt(m.group(4))
            if not t: continue
            if t.startswith('[') or ('font-size:smaller' in attrs.replace(' ', '') and not re.match(r'\d+\.', t)): out.append({'n': t}); continue
            if 'text-align:center' in attrs.replace(' ', ''): out.append({'h': t}); continue
            q = re.match(r'(\d+)\. (.*)', t)
            if q and d['id'] == 'philaret' and 'Continue' not in attrs: out.append({'q': q.group(1), 'p': q.group(2)}); continue
            out.append({'p': t})
        else:
            tds = re.findall(r'<td[^>]*>(.*?)</td>', m.group(5), re.S)
            if tds:
                t = _txt(tds[-1])
                if t: out.append({'p': t})
    return out

def words(body): return sum(len(' '.join(str(v) for v in b.values()).split()) for b in body)

def doc_html(d):
    e = lambda s: html.escape(s, quote=True)
    body = []
    for b in d['body']:
        if 'h' in b: body.append('<h4>%s</h4>' % e(b['h']))
        elif 'n' in b: body.append('<p class="dnote">%s</p>' % e(b['n']))
        elif 'q' in b: body.append('<p class="dq"><b class="dl">Q. %s</b> %s</p>' % (b['q'], e(b['p'])))
        else: body.append('<p>%s</p>' % e(b['p']))
    return ('<details class="doctext" id="text-%(id)s" data-doc-id="%(id)s" data-fam="%(fam)s" data-title="%(title)s" data-date="%(date)s" data-words="%(words)d" data-ctx="%(ctx)s">'
            '<summary><span class="tt">%(title)s</span><span class="mt">%(date)s · %(words)d words</span><span class="fam">%(fam)s</span></summary>'
            '<div class="docintro"><p>%(intro)s</p><p class="src">Source: %(src)s</p></div>'
            '<div class="docacts"><button type="button" class="txtbtn" data-doc="%(id)s"><span>Open in reader</span></button><a class="txtbtn" href="#%(ctx)s"><span>Context</span></a></div>'
            '<div class="docbody dtext">%(body)s</div></details>') % dict(
        id=d['id'], fam=e(d['fam']), title=e(d['title']), date=e(d['date']), words=d['words'], ctx=d['ctx'][0], intro=e(d['intro']), src=e(d['src']), body=''.join(body))

def fetch(dirpath):
    docs = json.load(open(DOCSP, encoding='utf-8'))
    page = open(TEXTS, encoding='utf-8').read()
    for nd in NEW_DOCS:
        d = {k: v for k, v in nd.items() if k not in ('file', 'div', 'stop')}
        d['body'] = extract(dirpath, nd); d['words'] = words(d['body'])
        docs = [x for x in docs if x['id'] != d['id']] + [d]
        page = re.sub(r'<details class="doctext" id="text-%s".*?</details>' % d['id'], '', page, flags=re.S)
        last = page.rindex('</details>') + len('</details>')
        page = page[:last] + doc_html(d) + page[last:]
        print('%s: %d blocks, %d words' % (d['id'], len(d['body']), d['words']))
    open(DOCSP, 'w', encoding='utf-8').write(json.dumps(docs, ensure_ascii=False))
    open(TEXTS, 'w', encoding='utf-8').write(page)

if __name__ == '__main__' and '--fetch' in sys.argv:
    fetch(sys.argv[sys.argv.index('--fetch') + 1]); sys.exit(0)

# ------------------------------------------------------------------ what the churches teach
TRAD = [('catholic', 'Catholic'), ('orthodox', 'Orthodox'), ('lutheran', 'Lutheran'), ('reformed', 'Reformed and Presbyterian'),
        ('anglican', 'Anglican'), ('baptist', 'Baptist'), ('methodist', 'Methodist')]
Q = lambda doc, where, q: (doc, where, q)
SAME_AS_WESTMINSTER = 'The Baptist Confession repeats the Westminster Confession here, changing only what Baptists hold differently.'
TOPICS = [
 {'id': 'authority', 'title': 'Scripture and tradition', 'q': 'Where does the Church’s teaching come from, and who interprets it?',
  'rows': {
   'catholic': ('Scripture and apostolic Tradition together, interpreted by the Church, which alone judges the true sense of Scripture.',
                [Q('tridentine', 'Profession of the Tridentine Faith, II–III', 'I most steadfastly admit and embrace apostolic and ecclesiastic traditions'),
                 Q('tridentine', 'Profession of the Tridentine Faith, III', 'to which it belongs to judge of the true sense and interpretation of the Scriptures')]),
   'orthodox': ('Holy Tradition, the faith handed down in the Church, of which Scripture is the written part; the Church is its sure keeper.',
                [Q('philaret', 'Longer Catechism, Q. 17', 'By the name holy tradition is meant the doctrine of the faith, the law of God, the sacraments, and the ritual as handed down by the true believers and worshipers of God by word and example from one to another, and from generation to generation.'),
                 Q('philaret', 'Longer Catechism, Q. 18', 'she is the sure repository of holy tradition')]),
   'lutheran': ('Scripture is the norm; church customs may differ from place to place, but unity needs agreement only in the Gospel and the sacraments.',
                [Q('augsburg', 'Augsburg Confession, Art. VII', 'it is sufficient to agree concerning the doctrine of the Gospel and the administration of the Sacraments')]),
   'reformed': ('Scripture alone, sufficient and supreme: nothing is to be added to it by new revelations or human traditions.',
                [Q('westminster', 'Westminster Confession, I.6', 'unto which nothing at any time is to be added, whether by new revelations of the Spirit, or traditions of men'),
                 Q('westminster', 'Westminster Confession, I.10', 'can be no other but the Holy Spirit speaking in the Scripture')]),
   'anglican': ('Scripture contains all things necessary to salvation; councils can err, and what they decree binds only if it is proved from Scripture.',
                [Q('art39', 'Thirty-Nine Articles, VI', 'Holy Scripture conteyneth all thinges necessarie to saluation'),
                 Q('art39', 'Thirty-Nine Articles, XXI', 'they may erre, and sometyme haue erred, euen in thinges parteynyng vnto God')]),
   'baptist': ('Scripture alone, as in the Westminster Confession.', [], SAME_AS_WESTMINSTER),
   'methodist': ('Wesley kept the Anglican article: Scripture contains all things necessary to salvation.',
                 [Q('methodist', 'Methodist Articles, V', 'The Holy Scriptures contain all things necessary to salvation')]),
  }},
 {'id': 'baptism', 'title': 'Baptism', 'q': 'What does baptism do, and whom should the Church baptise?',
  'rows': {
   'catholic': ('One of seven sacraments that give grace; baptism takes away sin and makes a Christian, and infants are baptised. It is never repeated.',
                [Q('tridentine', 'Profession of the Tridentine Faith, IV', 'baptism, confirmation, and ordination can not be reiterated without sacrilege')]),
   'orthodox': ('A sacrament of new birth, by threefold immersion; infants are baptised, as infants were circumcised, and are chrismated and given communion at once.',
                [Q('philaret', 'Longer Catechism, Q. 288', 'dies to the carnal life of sin, and is born again of the Holy Ghost to a life spiritual and holy'),
                 Q('philaret', 'Longer Catechism, Q. 293', 'Baptism in the New Testament takes the place of circumcision; consequently infants should also be baptized')]),
   'lutheran': ('Necessary to salvation: God’s grace is offered and given in it, and children are to be baptised.',
                [Q('luthersmall', 'Small Catechism, Baptism', 'It worketh forgiveness of sins, delivers from death and the devil, and gives everlasting salvation to all who believe'),
                 Q('augsburg', 'Augsburg Confession, Art. IX', 'children are to be baptized')]),
   'reformed': ('A sign and seal of the covenant of grace, to be given to believers and to the children of believers.',
                [Q('westminster', 'Westminster Confession, XXVIII.1', 'a sign and seal of the covenant of grace'),
                 Q('westminster', 'Westminster Confession, XXVIII.4', 'the infants of one or both believing parents are to be baptized')]),
   'anglican': ('A sign of regeneration by which those rightly baptised are grafted into the Church; infant baptism is retained.',
                [Q('art39', 'Thirty-Nine Articles, XXVII', 'they that receaue baptisme rightly, are grafted into the Church'),
                 Q('art39', 'Thirty-Nine Articles, XXVII', 'The baptisme of young children, is in any wyse to be retayned in the Churche')]),
   'baptist': ('An ordinance, not a means of grace in the sacramental sense: only for those who profess repentance and faith, and by immersion.',
                [Q('baptist1688', 'Baptist Confession, ch. XXIX.2', 'Those who do actually profess repentance towards God, faith in and obedience to our Lord Jesus, are the only proper subjects of this ordinance.'),
                 Q('baptist1688', 'Baptist Confession, ch. XXIX.4', 'Immersion, or dipping of the person in water, is necessary to the due administration of this ordinance.')]),
   'methodist': ('A sign of the new birth as well as of profession; young children are baptised.',
                 [Q('methodist', 'Methodist Articles, XVII', 'it is also a sign of regeneration, or the new birth. The baptism of young children is to be retained in the Church.')]),
  }},
 {'id': 'eucharist', 'title': 'The Eucharist', 'q': 'How is Christ present in the Lord’s Supper, and is it a sacrifice?',
  'rows': {
   'catholic': ('The bread and wine become the body and blood of Christ (transubstantiation); the Mass is a true sacrifice offered for the living and the dead.',
                [Q('tridentine', 'Profession of the Tridentine Faith, VI', 'there is made a change of the whole essence of the bread into the body, and of the whole essence of the wine into the blood; which change the Catholic Church calls transubstantiation'),
                 Q('tridentine', 'Profession of the Tridentine Faith, VI', 'a true, proper, and propitiatory sacrifice for the living and the dead')]),
   'orthodox': ('The bread and wine truly become the body and blood of Christ at the invocation of the Spirit; how this happens is left a mystery.',
                [Q('philaret', 'Longer Catechism, Q. 339', 'the bread and wine are changed, or transubstantiated, into the very Body of Christ, and into the very Blood of Christ'),
                 Q('philaret', 'Longer Catechism, Q. 340', 'for this none can understand but God')]),
   'lutheran': ('Christ’s true body and blood are present in, with and under the bread and wine, and given with forgiveness of sins; Lutherans reject transubstantiation and the sacrifice of the Mass.',
                [Q('luthersmall', 'Small Catechism, the Sacrament of the Altar', 'It is the true body and blood of our Lord Jesus Christ, under the bread and wine, given unto us Christians to eat and to drink'),
                 Q('augsburg', 'Augsburg Confession, Art. X', 'the [true] body and blood of Christ are truly present')]),
   'reformed': ('Christ is really but spiritually present to faith; believers feed on him by the Spirit. Transubstantiation is rejected.',
                [Q('westminster', 'Westminster Confession, XXIX.7', 'yet as really, but spiritually, present to the faith of believers in that ordinance'),
                 Q('westminster', 'Westminster Confession, XXIX.6', 'is repugnant, not to Scripture alone, but even to common-sense and reason')]),
   'anglican': ('The body of Christ is given and received in a heavenly and spiritual manner, by faith; transubstantiation is rejected.',
                [Q('art39', 'Thirty-Nine Articles, XXVIII', 'The body of Christe is geuen, taken, and eaten in the Supper only after an heauenly and spirituall maner'),
                 Q('art39', 'Thirty-Nine Articles, XXVIII', 'Transubstantiation (or the chaunge of the substaunce of bread and wine) in the Supper of the Lorde, can not be proued by holye writ')]),
   'baptist': ('An ordinance of Christ, kept in the Church to the end of the world; on the presence of Christ the Confession follows Westminster.',
                [Q('baptist1688', 'Baptist Confession, ch. XXVIII.1', 'Baptism and the Lord\'s Supper are ordinances of positive and sovereign institution, appointed by the Lord Jesus, the only Lawgiver, to be continued in his Church to the end of the world.')], SAME_AS_WESTMINSTER),
   'methodist': ('Wesley kept the Anglican rejection of transubstantiation.',
                 [Q('methodist', 'Methodist Articles, XVIII', 'can not be proved by Holy Writ, but is repugnant to the plain words of Scripture')]),
  }},
 {'id': 'justification', 'title': 'Justification', 'q': 'How is a sinner made right with God: by faith, by works, or by both?',
  'rows': {
   'catholic': ('By grace, received in faith; faith is the beginning, and justification renews the person inwardly, so that faith works through love. “Faith alone”, understood as excluding this, is rejected.',
                [Q('trent6', 'Trent, Decree on Justification, ch. 8', 'faith is the beginning of human salvation, the foundation, and the root of all Justification'),
                 Q('trent6', 'Trent, Decree on Justification, canon 9', 'If any one saith, that by faith alone the impious is justified, in such wise as to mean, that nothing else is required to cooperate')]),
   'orthodox': ('Salvation is by grace through faith, but a faith that lives in love and good works; justification is part of a life of being made holy.',
                [Q('philaret', 'Longer Catechism, Q. 482', 'faith without love and good works is inactive and dead, and so can not lead to eternal life')]),
   'lutheran': ('By grace alone, through faith alone, for Christ’s sake: God reckons faith as righteousness.',
                [Q('augsburg', 'Augsburg Confession, Art. IV', 'are justified freely [of grace] for Christ\'s sake through faith'),
                 Q('augsburg', 'Augsburg Confession, Art. IV', 'This faith doth God impute for righteousness before him.')]),
   'reformed': ('God pardons and accepts sinners by imputing Christ’s righteousness to them, received by faith alone.',
                [Q('westminster', 'Westminster Confession, XI.1', 'by imputing the obedience and satisfaction of Christ unto them, they receiving and resting on him and his righteousness by faith')]),
   'anglican': ('By faith only, for the merit of Christ and not for our own works.',
                [Q('art39', 'Thirty-Nine Articles, XI', 'that we are iustified by fayth onely, is a most wholesome doctrine, and very full of comfort')]),
   'baptist': ('By faith alone, as in the Westminster Confession.', [], SAME_AS_WESTMINSTER),
   'methodist': ('By faith only; Methodists add a strong stress on sanctification after it.',
                 [Q('methodist', 'Methodist Articles, IX', 'that we are justified by faith only is a most wholesome doctrine, and very full of comfort')]),
  }},
 {'id': 'mary', 'title': 'Mary and the saints', 'q': 'What is taught about the Virgin Mary, and may we ask the saints to pray for us?',
  'rows': {
   'catholic': ('Mary is Mother of God, ever-virgin and conceived without original sin (defined 1854); the saints are honoured and may be asked to pray for us.',
                [Q('ineffabilis', 'Ineffabilis Deus (1854)', 'was preserved free from all stain of original sin'),
                 Q('tridentine', 'Profession of the Tridentine Faith, VIII', 'the saints reigning with Christ are to be honored and invoked, and that they offer up prayers to God for us')]),
   'orthodox': ('Mary is Mother of God and ever-virgin; the Church on earth calls on the saints in heaven to pray with it. The Immaculate Conception is not taught.',
                [Q('philaret', 'Longer Catechism, Q. 186', 'She remained and remains a virgin before the birth, during the birth, and after the birth of the Saviour; and therefore is called ever-virgin.'),
                 Q('philaret', 'Longer Catechism, Q. 263', 'call at the same time to their aid the saints who belong to the Church in heaven')]),
   'lutheran': ('The saints are remembered as examples of faith, but Scripture does not teach that we should call on them: Christ is the one mediator.',
                [Q('augsburg', 'Augsburg Confession, Art. III', 'took unto him man\'s nature in the womb of the blessed Virgin Mary'),
                 Q('augsburg', 'Augsburg Confession, Art. XXI', 'the Scripture teacheth not to invocate saints, or to ask help of saints, because it propoundeth unto us one Christ the Mediator')]),
   'reformed': ('Christ was born of the Virgin Mary; worship and prayer belong to God alone, through Christ alone.',
                [Q('westminster', 'Westminster Confession, XXI.2', 'not to angels, saints, or any other creature')]),
   'anglican': ('Christ took his human nature from the Virgin; the invocation of saints is rejected in the Articles, though saints are kept in the calendar.',
                [Q('art39', 'Thirty-Nine Articles, II', 'toke man\'s nature in the wombe of the blessed Virgin, of her substaunce'),
                 Q('art39', 'Thirty-Nine Articles, XXII', 'inuocation of Saintes, is a fonde thing, vainly inuented')]),
   'baptist': ('As in the Westminster Confession.', [], SAME_AS_WESTMINSTER),
   'methodist': ('Wesley kept the Anglican articles here too.',
                 [Q('methodist', 'Methodist Articles, XIV', 'invocation of saints, is a fond thing, vainly invented')]),
  }},
 {'id': 'church', 'title': 'The Church and its authority', 'q': 'Who governs the Church, and what is the place of the pope?',
  'rows': {
   'catholic': ('The bishops in communion with the pope, successor of Peter, who holds a primacy of jurisdiction and, when he defines ex cathedra, infallibility.',
                [Q('pastor', 'First Vatican Council, Pastor aeternus (1870)', 'when he speaks ex cathedra'),
                 Q('tridentine', 'Profession of the Tridentine Faith, X', 'I promise and swear true obedience to the Bishop of Rome, successor to St. Peter')]),
   'orthodox': ('Christ alone is head of the Church; it is governed by bishops in councils, the ecumenical councils speaking for the whole Church.',
                [Q('philaret', 'Longer Catechism, Q. 259', 'The Church, being to abide through all generations of time, needs also an ever-abiding head; and such is Jesus Christ alone.'),
                 Q('philaret', 'Longer Catechism, Q. 71', 'the mean, by which the œcumenical Church utters her decisions, is an œcumenical Council')]),
   'lutheran': ('The Church is where the Gospel is purely preached and the sacraments rightly given; bishops are kept where they serve the Gospel.',
                [Q('augsburg', 'Augsburg Confession, Art. VII', 'the Church is the congregation of saints [the assembly of all believers], in which the Gospel is Rightly taught [purely preached] and the Sacraments rightly administered')]),
   'reformed': ('Christ is the only head; churches are governed by elders (presbyteries and synods). The Confession calls the pope Antichrist.',
                [Q('westminster', 'Westminster Confession, XXV.6', 'There is no other head of the Church but the Lord Jesus Christ')]),
   'anglican': ('Bishops in the historic succession, under the Crown in England; the pope has no jurisdiction there.',
                [Q('art39', 'Thirty-Nine Articles, XXXVII', 'The bishop of Rome hath no iurisdiction in this Realme of Englande.')]),
   'baptist': ('Each gathered congregation of professing believers has from Christ the authority it needs; it chooses its own pastors and deacons.',
                [Q('baptist1688', 'Baptist Confession, ch. XXVI.4', 'The Lord Jesus Christ is the head of the Church'),
                 Q('baptist1688', 'Baptist Confession, ch. XXVI.7', 'he hath given all that power and authority which is any way needful')]),
   'methodist': ('Connexional: conferences and (in America) bishops; the Articles take over the Anglican view of Scripture and councils.', []),
  }},
]
TRAD_NOTE = ('Oriental Orthodox churches, the Church of the East, Pentecostals and many others are not in this table: they have no confession '
             'of their own in the public-domain library this edition quotes. Their teaching is told in the episodes and in the Directory of Churches.')

def norm_q(s):
    s = unicodedata.normalize('NFC', s).replace('’', "'").replace('‘', "'").replace('“', '"').replace('”', '"')
    return re.sub(r'\s+', ' ', s).strip()

def doc_text(d):
    return norm_q(' '.join(' '.join(str(v) for v in b.values()) if isinstance(b, dict) else str(b) for b in d['body']))

def build_page():
    docs = {d['id']: d for d in json.load(open(DOCSP, encoding='utf-8'))}
    texts = {}
    e = lambda s: html.escape(s, quote=False)
    sec = []
    for tp in TOPICS:
        rows = []
        for key, label in TRAD:
            r = tp['rows'][key]; summ, quotes = r[0], r[1]; note = r[2] if len(r) > 2 else ''
            qs = []
            for doc, where, q in quotes:
                if doc not in docs: sys.exit('traditions.py: no document %s' % doc)
                texts.setdefault(doc, doc_text(docs[doc]))
                if norm_q(q) not in texts[doc]: sys.exit('traditions.py: %s / %s: quotation not found in %s:\n  %s' % (tp['id'], key, doc, q))
                qs.append('<blockquote class="tr-q"><p>“%s”</p><footer><button type="button" class="txtbtn sm" data-doc="%s">%s</button></footer></blockquote>' % (e(q), doc, e(where)))
            if note: qs.append('<p class="tr-note">%s <button type="button" class="txtbtn sm" data-doc="westminster">Westminster Confession</button></p>' % e(note))
            rows.append('<div class="tr-row" data-trad="%s"><h4 class="tr-t">%s</h4><div class="tr-b"><p class="tr-s">%s</p>%s</div></div>' % (key, label, e(summ), ''.join(qs)))
        sec.append('<section class="tr-topic" id="tr-%s"><h3>%s</h3><p class="tr-ask">%s</p>%s</section>' % (tp['id'], e(tp['title']), e(tp['q']), ''.join(rows)))
    nav = '<nav class="tr-nav" aria-label="Topics">%s</nav>' % ''.join('<a href="#tr-%s">%s</a>' % (t['id'], e(t['title'])) for t in TOPICS)
    chips = '<div class="tr-chips" role="group" aria-label="Traditions shown">%s</div>' % ''.join('<button type="button" class="chip" data-trf="%s" aria-pressed="true">%s</button>' % (k, l.split(' ')[0]) for k, l in TRAD)
    return ('<article id="ref-traditions" data-title="What the churches teach" data-vol="ref" data-kind="ref" data-topics="doctrine,comparison" class="wide">'
            '<p class="eyebrow">Reference</p><h2>What the churches teach</h2>'
            '<p class="lede">Six questions that divide and unite Christians, answered by each tradition in the words of its own confession or catechism. '
            'The summaries describe what each church teaches; they do not judge it. Every quotation is word for word from a document you can open in the library.</p>'
            + chips + nav + ''.join(sec) + '<p class="tr-foot">%s <a href="#ref-churches">Directory of Churches</a> · <a href="#ref-texts">Creeds and confessions</a> · <a href="#ref-doctrines">How doctrines developed</a></p></article>\n' % e(TRAD_NOTE))

if __name__ == '__main__':
    page = build_page()
    if '--check' in sys.argv:
        if not os.path.exists(PAGE) or open(PAGE, encoding='utf-8').read() != page: sys.exit('traditions.py: ref-traditions.html is out of date; run python3 tools/traditions.py')
    else:
        open(PAGE, 'w', encoding='utf-8').write(page); print('wrote %s' % os.path.relpath(PAGE, ROOT))
