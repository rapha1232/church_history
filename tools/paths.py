"""Builds src/pages/reference/ref-paths.html (Study paths, roadmap P2-05 and feature F-12) from the table PATHS below.

Usage:
  python3 tools/paths.py           write the page
  python3 tools/paths.py --check   fail if the page is out of date or any session fails the checks below

A path is a short course of sessions. Each session is one episode of the app, with what to read beside it: a Bible
passage, a text of the Fathers in the app's library (site/bible/texts) or a document in the reader, and the first checked
quotation of the episode itself, copied from the episode's own HTML. Each session ends with three recall questions.

Nothing here is new history. Every answer is a phrase quoted from the episode the session sends you to, and --check
confirms that each one appears in that episode word for word (tags, spacing and the shape of quotation marks ignored).
It also checks that every episode, Bible reference, text chapter and document exists.
"""
import glob, html, json, os, re, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + '/'
P = R + 'src/pages/reference/ref-paths.html'
e = lambda s: html.escape(s, quote=False)
a = lambda s: html.escape(s, quote=True)

# (episode, bible ref "BOOK~c~v" and its label, Fathers text (id, chapter), document id, [(question, answer)])
PATHS = [
 ('councils', 'The seven councils', 'From Nicaea in 325 to Nicaea II in 787: what each council was asked, what it decided, and who did not accept it.', [
  ('vi-1', ('JOH~1~1', 'John 1:1'), None, 'nicaea325', [
   ('Who called the council, and what part did he take in it?', 'Constantine convened the council, paid for travel, opened it in person and took part in debate.'),
   ('How many bishops came?', 'Between about 250 and 300 bishops, overwhelmingly from the Greek East; tradition later fixed the number at 318.'),
   ('What did Arius and his sympathisers hold about the Father?', 'only the Father is unbegotten and without beginning')]),
  ('vi-2', ('JOH~15~26', 'John 15:26'), None, 'nicene', [
   ('Which Western bishops attended?', 'No Western bishops and no Roman legates.'),
   ('What was the main theological question?', 'The divinity of the Holy Spirit'),
   ('What did canon 3 give Constantinople?', 'giving Constantinople second place in honour after Rome')]),
  ('vi-3', ('LUK~1~43', 'Luke 1:43'), None, 'cyril12', [
   ('What title for Mary did Nestorius object to, and what did he prefer?', "He objected to calling Mary Theotokos ('God-bearer'), preferring Christotokos ('Christ-bearer')"),
   ('Which Church rejected the council?', 'Rejected by the Church of the East.'),
   ('What does canon 7 forbid?', 'unlawful for any man to bring forward, or to write, or to compose a different')]),
  ('vi-4', ('JOH~1~14', 'John 1:14'), None, 'chalcedon', [
   ('Who directed the proceedings?', 'About 19 high imperial officials directed proceedings.'),
   ('Where was the council rejected?', 'Rejected by most of Egypt and much of Syria, and by Armenia (after 506/555).'),
   ('Which canon did Rome refuse?', 'Accepted by Rome, which rejected canon 28, and by the Greek Church.')]),
  ('vi-5', None, None, None, [
   ('What were the "Three Chapters"?', 'the person and works of Theodore, certain writings of Theodoret against Cyril, and a letter of Ibas to Mari the Persian'),
   ('What was the Western objection to condemning them?', 'condemning the dead was unprecedented'),
   ('How long did the schism in northern Italy last?', 'which lasted in Aquileia until about 698–700')]),
  ('vi-6', ('MAT~26~39', 'Matthew 26:39'), None, 'const3', [
   ('Who led the opposition to Monothelitism?', 'Opposition was led by Maximus the Confessor and by Rome.'),
   ('What was the Dyothelite starting point?', 'will is a property of nature'),
   ('Which pope did the council condemn?', 'Macarius of Antioch, and Pope Honorius')]),
  ('vi-7', ('COL~1~15', 'Colossians 1:15'), None, 'nicaea2', [
   ('Where does the honour paid to an image go?', 'the honour which is paid to the image passes on to that which the image represents'),
   ('What distinction did the iconophiles draw?', 'Veneration ( proskynēsis ) is distinct from worship ( latreia ), which is due to God alone.'),
   ('When were the icons finally restored?', 'The decisive restoration came on 11 March 843')]),
 ]),
 ('fathers', 'Meeting the Fathers', 'The first Christian writers after the apostles, read beside their own words in the library.', [
  ('iii-1', None, ('ign-smyrn', '8'), None, [
   ('What is the label "Apostolic Fathers"?', 'a seventeenth-century label for the earliest Christian writings outside the New Testament'),
   ('Why are the letters of Ignatius important for church order?', 'The first clear evidence of a single bishop with presbyters and deacons in each church'),
   ('What does "catholic" mean in Ignatius?', 'means "whole" or "universal", not yet a denominational name')]),
  ('iii-2', None, ('mart-pol', '9'), None, [
   ('What did Trajan tell Pliny?', 'Christians were not to be hunted out, and anonymous accusations were to be ignored.'),
   ('Why were Christians called "atheists"?', 'They refused to honour the gods on whom civic welfare depended'),
   ('What was new about the persecution under Decius?', 'The first empire-wide requirement for all inhabitants to sacrifice.')]),
  ('iii-3', None, ('justin-1apol', '67'), None, [
   ('Which charges did the apologists answer?', 'The apologists answered the charges of atheism, immorality and disloyalty.'),
   ('What did Justin mean by the "seed-bearing Word"?', 'whatever truth the philosophers had spoken came from the Logos who became incarnate in Christ'),
   ('Who is "the president" in Justin\'s account of Sunday?', 'the person who presides, as opposed to the reader')]),
  ('iii-5', None, ('iren-ah3', '3'), None, [
   ('What was the rule of faith?', 'a summary of belief in one God the Creator, in Christ incarnate for our salvation, and in the Holy Spirit'),
   ('How many Gospels did Irenaeus accept?', 'exactly four Gospels'),
   ('What is "recapitulation"?', 'Christ sums up and restores the whole of human history in himself')]),
  ('iii-6', None, ('tert-praescr', '20'), None, [
   ('Which Latin words did Tertullian coin or popularise?', 'trinitas , persona , substantia , sacramentum'),
   ('What was the Hexapla?', 'a six-column comparison of the Hebrew Old Testament and its Greek translations'),
   ('Which speculative answers did Origen explore?', 'the pre-existence of souls, and the possible final restoration of all things')]),
  ('iii-8', None, ('cyp-unity', '6'), None, [
   ('By when did almost every church have a single bishop?', 'By the late second century, almost every church known to us had a single bishop, with presbyters and deacons.'),
   ('What was the first of Cyprian\'s two crises?', 'how to readmit those who lapsed under Decius'),
   ('What did Cyprian say of those outside the Church?', 'He can no longer have God for his Father, who has not the Church for his mother')]),
  ('iv-7', None, ('ath-inc', '54'), None, [
   ('How often was Athanasius exiled?', 'He was exiled five times'),
   ('On what did his theological case rest?', 'His theological case rested on salvation.'),
   ('Which emperor favoured a non-Nicene settlement?', 'Constantius II, sole ruler from 350 to 361, favoured a broad, non-Nicene settlement.')]),
  ('iv-10', None, ('ath-antony', '1–2'), None, [
   ('What did Pachomius found?', 'Pachomius (c. 292–348) founded communal monasteries in Upper Egypt from the 320s'),
   ('Whose conversion did the Life of Antony help prompt?', "helped prompt Augustine's conversion"),
   ('What did Basil join to the ascetic life?', 'including care for the poor and sick')]),
 ]),
 ('eastwest', 'How East and West parted', 'Language, images, one word of the creed, two excommunications and a sack: the long separation, and the steps back since 1964.', [
  ('viii-1', None, None, None, [
   ('When did Latin become the Roman Church\'s language?', 'By the late fourth century, Latin was its liturgical and theological language.'),
   ('What could Leo the Great not do without translators?', "Leo the Great could not read Eutyches' dossier without translators"),
   ('Who were many popes of the "Byzantine papacy"?', 'Many popes of the late seventh and early eighth centuries were Greek- or Syriac-speaking')]),
  ('viii-3', None, None, 'nicaea2', [
   ('Where did John of Damascus write?', "He was a monk at Mar Saba near Jerusalem, writing in the caliphate, beyond the emperor's reach."),
   ('Who restored the icons, and when?', 'Empress Theodora restored the icons on 11 March 843.'),
   ('What did the Franks think Nicaea II required?', 'a Latin translation that appeared to require that images be given the same adoration')]),
  ('viii-5', ('JOH~15~26', 'John 15:26'), None, 'nicene', [
   ('Why does the Filioque matter so much?', 'This one word became the most persistent doctrinal issue between East and West.'),
   ('What did Augustine add about the Father?', 'who gives the Son the ability to breathe forth the Spirit'),
   ('How did Maximus the Confessor explain the Latin usage?', 'the Latins did not make the Son a cause of the Spirit')]),
  ('viii-6', None, None, None, [
   ('How quickly was Photius made patriarch?', 'ordained through all the clerical ranks in six days'),
   ('What did his Encyclical of 867 do for the first time?', 'for the first time officially, the Filioque as heresy'),
   ('What happened to Bulgaria after the council of 869–870?', "the emperor and the Eastern representatives assigned Bulgaria to Constantinople's jurisdiction")]),
  ('ix-2', None, None, None, [
   ('What did the legates do on 16 July 1054?', 'laid a bull of excommunication on the altar'),
   ('Why is the legates\' authority doubted?', 'Leo IX had died three months earlier.'),
   ('Whom did the two sentences condemn?', 'Both sentences were directed at persons , not at Churches.')]),
  ('ix-3', None, None, None, [
   ('What did the crusaders create at Antioch and Jerusalem?', 'For the first time there were rival patriarchs of the same see, one Latin and one Greek.'),
   ('When was Constantinople stormed?', 'the crusaders stormed the city on 12–13 April 1204'),
   ('How long did the Latin Empire last?', 'A Latin Empire ruled Constantinople until 1261')]),
  ('ix-5', None, None, None, [
   ('What was new about the meeting in Jerusalem in 1964?', 'the first meeting of a pope and an ecumenical patriarch since 1439'),
   ('What did the 1965 declaration do with the excommunications?', 'remove both from memory and from the midst of the Church'),
   ('Where do things stand now?', 'Formal full communion has not been restored.')]),
 ]),
 ('reformation', 'Reformation and Trent', 'Indulgences, Luther, Zwingli and Calvin, the English settlement, the disputes over justification, and the Catholic answer at Trent.', [
  ('xi-1', None, None, None, [
   ('What is an indulgence in Catholic theology?', 'a remission of the temporal punishment due to sins already forgiven'),
   ('What did Erasmus publish in 1516?', 'Erasmus published the first printed Greek New Testament (1516)'),
   ('What did Lorenzo Valla expose?', 'Lorenzo Valla exposed the Donation of Constantine (1440).')]),
  ('xi-2', ('ROM~1~17', 'Romans 1:17'), None, 'theses95', [
   ('What did Luther do on 31 October 1517?', 'On 31 October 1517 Luther sent his Disputation on the Power of Indulgences to Archbishop Albrecht.'),
   ('What does the first thesis say?', 'willed the whole life of the faithful to be one of repentance'),
   ('What did Luther say at Leipzig in 1519?', 'Luther said that popes and councils could err')]),
  ('xi-3', ('MAT~26~26', 'Matthew 26:26'), None, 'heidelberg', [
   ('How did Zwingli read "This is my body"?', '"is" in "This is my body" means "signifies"'),
   ('How far did Luther and Zwingli agree at Marburg?', 'Luther and Zwingli agreed on fourteen of fifteen articles but not on the Supper'),
   ('Of what two parts does wisdom consist, for Calvin?', 'the knowledge of God and of ourselves')]),
  ('xi-5', None, None, 'art39', [
   ('What did the Act of Supremacy do?', 'The Act of Supremacy (1534) made the king Supreme Head of the Church of England.'),
   ('Who introduced the Book of Common Prayer?', 'Archbishop Thomas Cranmer introduced the Book of Common Prayer'),
   ('What does Article XXI say of general councils?', 'may err, and sometimes have erred')]),
  ('xi-6', None, None, 'trent6', [
   ('Are the "solas" a sixteenth-century list?', 'The list as such is not a sixteenth-century formula.'),
   ('What does Trent reject in "faith alone"?', 'understood as excluding human cooperation and inner renewal'),
   ('Who signed the Joint Declaration of 1999?', 'signed by the Lutheran World Federation and the Catholic Church at Augsburg, 31 October 1999')]),
  ('xii-1', None, None, 'tridentine', [
   ('When did the council meet?', 'The Council of Trent met in three periods (1545–47, 1551–52, 1562–63)'),
   ('Why was it held at Trent?', "a compromise between the emperor's wish for a German venue and the pope's for an Italian one"),
   ('What reform came with Session 23?', 'Seminaries in every diocese')]),
 ]),
 ('rome', 'Rome and the other churches', 'Peter in Rome, the great sees, Constantinople\'s rise, and what "primacy" has meant to Catholics and Orthodox.', [
  ('vii-1', ('1PE~5~13', '1 Peter 5:13'), ('1clem', '5'), None, [
   ('Does the New Testament say Peter went to Rome?', 'No New Testament text explicitly says that Peter went to Rome.'),
   ('What did the excavations under St Peter\'s find?', "Excavations under St Peter's (1940s–1950s) found a modest shrine of about 160"),
   ('Is Peter\'s twenty-five-year episcopate documented early?', "The claim that Peter was Rome's first bishop and governed it for twenty-five years is a later tradition.")]),
  ('vii-2', None, None, 'nicaea325', [
   ('On what does Nicaea\'s canon 6 ground the great sees\' powers?', 'not in apostolic foundation or in civil rank'),
   ('What did the canons of Serdica allow Rome to do?', 'to order a retrial by neighbouring bishops'),
   ('What did the African bishops find when they checked the Eastern copies?', 'found no such canon')]),
  ('vii-3', None, None, None, [
   ('What was Byzantium before Constantine?', 'Byzantium was a modest suffragan see of Heraclea in Thrace'),
   ('On what is canon 3 of 381 based?', 'The justification is political.'),
   ('On what did Rome ground rank?', "Rome grounded rank in apostolic foundation, above all Peter's.")]),
  ('vii-4', ('MAT~16~18', 'Matthew 16:18'), None, None, [
   ('What did Leo the Great teach in his anniversary sermons?', 'Peter speaks and acts in his successor'),
   ('What two powers did Gelasius name?', 'the sacred authority of the pontiffs and the royal power'),
   ('When was Leo\'s authority recognised in the East?', 'In the East his authority was recognised chiefly when it supported Eastern orthodoxy')]),
  ('vii-5', None, None, None, [
   ('In what order were the five patriarchates listed?', 'Rome, Constantinople, Alexandria, Antioch and Jerusalem, in that order'),
   ('What image did Peter III of Antioch use?', 'compared the five patriarchs to the five senses of one body'),
   ('How do most historians see the Pentarchy?', 'an idealised, imperial theory rather than a working constitution')]),
  ('vii-6', ('JOH~21~15', 'John 21:15'), None, 'pastor', [
   ('Where was universal supremacy defined?', 'Defined as Catholic dogma at Vatican I'),
   ('Was Rome\'s primacy of honour disputed in the first millennium?', 'Universally acknowledged for Rome'),
   ('Which pope was condemned by a council?', 'Honorius was condemned (681)')]),
 ]),
]


def episode(id):
    f = glob.glob(R + 'src/pages/seasons/*/%s.html' % id)
    if not f: raise SystemExit('paths: no episode %s' % id)
    return open(f[0], encoding='utf-8').read()


def norm(t):
    """for comparison: no tags, no whitespace, one shape of quotation mark"""
    t = html.unescape(re.sub(r'<[^>]+>', ' ', t))
    t = t.replace('‘', "'").replace('’', "'").replace('“', '"').replace('”', '"')
    return re.sub(r'\s+', '', t)


def plain(src):
    src = re.sub(r'<header.*?</header>', '', src, flags=re.S)
    return re.sub(r'<(script|style|figure)[^>]*>.*?</\1>', '', src, flags=re.S)


def excerpt(src):
    """the episode's first checked quotation, as the episode prints it, without the register link"""
    m = re.search(r'<blockquote class="src"[^>]*>.*?</blockquote>', src, flags=re.S)
    if not m: return ''
    q = re.sub(r'\s*<a class="qreg[^"]*"[^>]*>.*?</a>', '', m.group(0))
    return re.sub(r'^<blockquote class="src"[^>]*>', '<blockquote class="src pth-x">', q)


def bsb():
    out = {}
    for f in ('ot1', 'ot2', 'nt'):
        for line in open(R + 'site/bible/bsb/%s.js' % f, encoding='utf-8'):
            m = re.match(r'^__BIB\((.*)\);$', line.strip())
            if m:
                x = json.loads('[' + m.group(1) + ']')
                out[x[-2]] = {(c, v) for c, vs in x[-1] for v, _ in vs}
    return out


def texts():
    t = open(R + 'site/bible/texts/index.js', encoding='utf-8').read()
    return {w['id']: (w, {c[0] for c in w['chapters']}) for w in json.loads(t[t.index('(') + 1:t.rindex(')')])}


def check():
    bad, n = [], 0
    bib, tx = bsb(), texts()
    docs = set(re.findall(r'data-doc="([^"]+)"', ''.join(open(f, encoding='utf-8').read() for f in glob.glob(R + 'src/pages/**/*.html', recursive=True))))
    for pid, _, _, ss in PATHS:
        for ep, bref, ft, doc, qs in ss:
            body = norm(plain(episode(ep)))
            if len(qs) != 3: bad.append('%s: %d questions, not 3' % (ep, len(qs)))
            for q, ans in qs:
                n += 1
                if norm(ans) not in body: bad.append('%s: answer not in the episode: %s' % (ep, ans))
            if bref:
                b, c, v = bref[0].split('~')
                if (int(c), int(v)) not in bib.get(b, ()): bad.append('%s: no verse %s' % (ep, bref[0]))
            if ft and (ft[0] not in tx or ft[1] not in tx[ft[0]][1]): bad.append('%s: no text %s ch. %s' % (ep, ft[0], ft[1]))
            if doc and doc not in docs: bad.append('%s: no document %s' % (ep, doc))
    if bad:
        print('paths: %d problems:\n  ' % len(bad) + '\n  '.join(bad)); sys.exit(1)
    return n


def build():
    tx = texts()
    h = ['<article id="ref-paths" data-title="Study paths" data-vol="ref" data-kind="ref" data-topics="councils,fathers,east-west,reformation,papacy">',
         '<p class="eyebrow">Reference · Study</p><h2>Study paths</h2>',
         '<p class="lede">Five short courses through the series. Each session is one episode, with a passage of Scripture, a text of the Fathers or a document to read beside it, and three questions to see what stayed with you. Every answer is quoted from the episode itself.</p>',
         '<nav class="tr-nav" aria-label="Paths">' + ''.join('<a href="#pth-%s">%s</a>' % (p[0], e(p[1])) for p in PATHS) + '</nav>']
    for pid, title, blurb, ss in PATHS:
        h.append('<section class="pth" id="pth-%s" data-path="%s"><h3>%s</h3><p class="pth-b">%s</p><p class="pth-prog" aria-live="polite">%d sessions</p><ol class="pth-s">' % (pid, pid, e(title), e(blurb), len(ss)))
        for i, (ep, bref, ft, doc, qs) in enumerate(ss):
            src = episode(ep)
            t = html.unescape(re.search(r'data-title="([^"]*)"', src).group(1))
            h.append('<li><details class="pth-d"><summary><span class="pth-t">%s</span></summary><div class="pth-in">' % e(t))
            read = ['<a class="btn-sm" href="#%s">Watch or read the episode</a>' % ep]
            if bref: read.append('<button type="button" class="sref" data-sref="%s">%s</button>' % (a(bref[0]), e(bref[1])))
            if ft:
                w = tx[ft[0]][0]
                read.append('<a href="#ref-fathers~%s~%s">%s, %s %s</a>' % (a(ft[0]), a(ft[1]), e(w['author']), e(w['cite']), e(ft[1])))
            if doc: read.append('<button type="button" class="btn-sm" data-doc="%s">Read the document</button>' % a(doc))
            h.append('<p class="pth-read">' + ' '.join(read) + '</p>')
            x = excerpt(src)
            if x: h.append('<p class="pth-h">From the sources</p>' + x)
            h.append('<p class="pth-h">Recall</p><ol class="pth-q">')
            for q, ans in qs:
                h.append('<li><details><summary>%s</summary><p>“%s” <a href="#%s">From the episode</a></p></details></li>' % (e(q), e(ans), ep))
            h.append('</ol><label class="pth-done"><input type="checkbox" data-pth="%s~%s"> Session done</label></div></details></li>' % (pid, ep))
        h.append('</ol></section>')
    h.append('<p class="pth-note">Your progress is kept on this device only, under “hcc.paths”, and goes into backups with your other data.</p></article>')
    return '\n'.join(h) + '\n'


if __name__ == '__main__':
    n = check()
    out = build()
    if '--check' in sys.argv:
        if not os.path.exists(P) or open(P, encoding='utf-8').read() != out: sys.exit('FAIL: ref-paths.html is out of date. Run python3 tools/paths.py and commit it.')
        print('paths: %d paths, %d sessions, %d answers found word for word in their episodes' % (len(PATHS), sum(len(p[3]) for p in PATHS), n))
    else:
        open(P, 'w', encoding='utf-8').write(out); print('wrote', P, '(%d answers checked)' % n)
