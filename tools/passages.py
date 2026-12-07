"""How the churches read contested passages (roadmap P2-03, F-05): quotations for the verse sheet's Commentary panels.

    python3 tools/passages.py            # verify every quotation, add the new panels, write src/data/BIBX.json
    python3 tools/passages.py --check    # fail if a quotation is not in its document, or BIBX.json is out of date

The panels themselves (BIBX.json "trad": book, chapter, verses, title, a one-sentence reading per tradition, a note)
were written for this edition. This adds, for each tradition, one or two quotations from that tradition's own
documents in the library (content/docs.json, shown at #ref-texts), as tools/traditions.py does for "What the churches
teach". Every quotation must appear word for word in its document, or the script stops. Where a tradition's documents
in the library say nothing on a passage, it gets no quotation, and the panel says so: nothing is filled in.
Quotations for Philaret's catechism get their question number from the document itself.
"""
import json, os, re, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from traditions import norm_q, doc_text, DOCSP

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
BIBX = os.path.join(ROOT, 'src', 'data', 'BIBX.json')
C, O, P = 'Catholic', 'Orthodox', 'Protestant'
TRI = 'Profession of the Tridentine Faith, '
WC = 'Westminster Confession, '

# panels added by this script (the first 21 were written earlier, in BIBX.json itself)
NEW = [
 ['1JO', 5, 7, 8, 'Three that bear record in heaven',
  [[C, 'The words are in the Latin Vulgate. In 1897 Rome forbade Catholics to deny that they were authentic; in 1927 it allowed scholars to examine the question, and modern Catholic Bibles leave them out or give them in a note.'],
   [O, 'Philaret’s catechism cites them among the chief texts on the Trinity, as Bibles in Russian did; the Trinity does not rest on them, and Greek Bibles read the verse without them.'],
   [P, 'The King James Version printed them from the Textus Receptus. Most Protestant translations since the nineteenth century leave them out or put them in a note.']],
  'The words “in heaven, the Father, the Word, and the Holy Ghost: and these three are one” are in no Greek manuscript before the late Middle Ages; see “How the Greek texts differ here” under Original.'],
 ['HEB', 10, 10, 14, 'One sacrifice for sins for ever',
  [[C, 'The Mass does not repeat the cross: it makes present the one sacrifice of Christ, offered without blood, and is offered for the living and the dead.'],
   [O, 'The Divine Liturgy is the “bloodless sacrifice”, one with Christ’s offering of himself; it is offered for the living and the departed.'],
   [P, 'Christ was offered once for all and his sacrifice is never repeated or re-offered; the Supper remembers it. Lutherans and Anglicans speak of a sacrifice of praise and thanksgiving, not of a sacrifice for sins.']],
  'The 1982 Faith and Order text Baptism, Eucharist and Ministry (Lima) described the Eucharist as the memorial (anamnesis) of the one sacrifice, wording that many churches accepted.'],
 ['1CO', 11, 27, 29, 'Eating and drinking unworthily',
  [[C, 'Anyone conscious of grave sin should be absolved in confession before receiving communion; to receive in that state is to receive “unworthily”.'],
   [O, 'Communion is preceded by self-examination, confession, fasting and prayer; Paul’s warning is read in the prayers before communion.'],
   [P, 'Worthiness is faith in Christ’s promise, not moral achievement; self-examination is required, and the Reformed add that the unbelieving receive the sign but not Christ.']],
  'The verse is one reason churches keep communion for the baptised, and why many do not share communion with one another.'],
 ['ROM', 5, 12, 12, 'Sin came into the world through one man',
  [[C, 'All inherit from Adam a fallen state, original sin, which baptism takes away; human freedom is weakened but not destroyed.'],
   [O, 'All inherit from Adam mortality and a nature inclined to sin; most Orthodox theologians speak of inherited consequences rather than inherited guilt.'],
   [P, 'Original sin is a corruption of the whole nature, and the Reformed add that Adam’s guilt is imputed to all; without grace the will cannot turn to God.']],
  'Augustine read the Latin “in quo omnes peccaverunt” as “in whom (Adam) all sinned”; the Greek eph’ hō is usually translated “because all sinned”.'],
 ['JOH', 3, 5, 5, 'Born of water and the Spirit',
  [[C, 'Baptism is the ordinary means of the new birth and is necessary for salvation; someone who desires it but dies before receiving it can be saved by that desire.'],
   [O, 'Baptism by threefold immersion is the new birth of water and the Spirit; chrismation and communion follow at once, for infants as for adults.'],
   [P, 'Lutherans and Anglicans read the verse of baptism, through which God gives the new birth; many Reformed and most Baptists hold that the new birth is the Spirit’s work in faith, which baptism signs and seals or confesses.']],
  'Early Christian writers almost all read the verse of baptism; Calvin took the “water” as a figure of the Spirit who cleanses.'],
 ['JOH', 16, 13, 13, 'He will guide you into all truth',
  [[C, 'The Spirit keeps the Church from error in what it defines: the pope speaking ex cathedra, and the bishops with him in council, teach infallibly.'],
   [O, 'The Spirit guides the whole Church, which cannot fall away from the truth; councils received by the whole Church express that truth, and no single bishop is infallible by himself.'],
   [P, 'The promise was made to the apostles and is kept through the Scriptures they left; churches and councils can err and are to be judged by Scripture.']],
  'All three agree that the Spirit guides the Church; they differ on whether that guidance comes through a teaching office, through the reception of the whole Church, or through Scripture alone.'],
 ['MAR', 14, 22, 24, 'And they all drank of it',
  [[C, 'Christ is received whole under either kind; communion under the bread alone became the Western custom, and since the Second Vatican Council the cup is again often offered to the people.'],
   [O, 'Communion is always given in both kinds, the Body and the Blood together from a spoon, to infants as to adults.'],
   [P, 'The cup belongs to all the faithful by Christ’s command; giving it back to the people was one of the first changes of the Reformation.']],
  'The Council of Constance (1415) upheld communion under one kind for the laity; the Hussites of Bohemia made the chalice their emblem.'],
 ['MAT', 18, 18, 18, 'Whatsoever ye shall bind on earth',
  [[C, 'The Church’s power to bind and loose covers absolution and discipline, and also indulgences: remission of temporal punishment granted from the treasury of the Church.'],
   [O, 'The power is exercised by bishops and priests in confession and in discipline; the Orthodox Church has no system of indulgences.'],
   [P, 'The keys are the preaching of the Gospel and the discipline of the congregation; indulgences are rejected, and the Ninety-Five Theses began the Reformation by questioning them.']],
  'In Matthew 16:19 the keys are promised to Peter; here the same power to bind and loose is given to the disciples together.'],
 ['EPH', 2, 8, 9, 'By grace you have been saved through faith',
  [[C, 'Salvation is by grace, and nothing that comes before justification, faith or works, earns it; afterwards grace bears fruit in good works, which God rewards.'],
   [O, 'Salvation is God’s gift, received by faith; faith lives in love and good works, by which the believer grows in grace.'],
   [P, 'Salvation is by grace alone through faith alone; good works follow as its fruit and add nothing to it.']],
  'The traditions all read the verse with the next one: “we are his workmanship, created in Christ Jesus unto good works” (Ephesians 2:10).'],
]

Q = {
 'JOH.3.5': [(C, 'trent6', 'Trent, Decree on Justification, ch. 4', 'can not be effected, without the laver of regeneration, or the desire thereof'),
             (O, 'philaret', None, 'dies to the carnal life of sin, and is born again of the Holy Ghost to a life spiritual and holy'),
             (P, 'augsburg', 'Augsburg Confession, Art. IX', 'Of Baptism they teach that it is necessary to salvation, and that by Baptism the grace of God is offered'),
             (P, 'belgic', 'Belgic Confession, Art. XXXIV', 'Not that this is effected by the external water, but by the sprinkling of the precious blood of the Son of God')],
 'JOH.16.13': [(C, 'pastor', 'Pastor aeternus (1870), ch. 4', 'is possessed of that infallibility with which the divine Redeemer willed that his Church should be endowed for defining doctrine regarding faith'),
               (O, 'philaret', None, 'her Head is Jesus Christ, God and man in one person, full of grace and truth, who fills his body also, that is, the Church, with like grace and truth'),
               (P, 'art39', 'Thirty-Nine Articles, XXI', 'they may erre, and sometyme haue erred, euen in thinges parteynyng vnto God'),
               (P, 'westminster', WC + 'I.9', 'The infallible rule of interpretation of Scripture is the Scripture itself')],
 'MAR.14.22': [(C, 'tridentine', TRI + 'VII', 'under either kind alone Christ is received whole and entire, and a true sacrament'),
               (P, 'art39', 'Thirty-Nine Articles, XXX', 'The cuppe of the Lorde is not to be denyed to the laye people.'),
               (P, 'augsburg', 'Augsburg Confession, Abuses, Art. I', "Both kinds of the Sacrament in the Lord's Supper are given to the laity, because that this custom hath the commandment of the Lord")],
 'MAT.18.18': [(C, 'tridentine', TRI + 'IX', 'the power of indulgences was left by Christ in the Church, and that the use of them is most wholesome to Christian people'),
               (O, 'philaret', None, 'whatsoever ye shall loose on earth, shall be loosed in heaven. Matt. xviii. 18.'),
               (P, 'theses95', 'Ninety-Five Theses (1517), 26', 'The pope does well when he grants remission to souls [in purgatory], not by the power of the keys (which he does not possess), but by way of intercession.'),
               (P, 'westminster', WC + 'XXX.2', 'To these officers the keys of the kingdom of heaven are committed')],
 'EPH.2.8': [(C, 'trent6', 'Trent, Decree on Justification, ch. 8', 'we are therefore said to be justified freely, because that none of those things which precede justification—whether faith or works—merit the grace itself of justification'),
             (O, 'philaret', None, 'man, being ruined by sin, can not do really good works, unless he receive through faith in Jesus Christ spiritual strength, or grace from God'),
             (P, 'augsburg', 'Augsburg Confession, Art. IV', 'men can not be justified [obtain forgiveness of sins and righteousness] before God by their own powers, merits, or works')],
 'MAT.16.18': [(C, 'tridentine', TRI + 'X', 'I promise and swear true obedience to the Bishop of Rome, successor to St. Peter, Prince of the Apostles, and Vicar of Jesus Christ.'),
               (C, 'pastor', 'Pastor aeternus (1870), ch. 4', 'by the divine assistance promised to him in blessed Peter'),
               (O, 'philaret', None, 'having one Head, Christ, and one spirit of faith and grace'),
               (P, 'westminster', WC + 'XXV.6', 'There is no other head of the Church but the Lord Jesus Christ'),
               (P, 'belgic', 'Belgic Confession, Art. XXXI', 'Christ, the only universal Bishop, and the only Head of the Church')],
 'JOH.6.53': [(C, 'tridentine', TRI + 'VI', 'there is truly, really, and substantially, the body and blood, together with the soul and divinity of our Lord Jesus Christ'),
              (O, 'philaret', None, 'He is in the closest manner united to Jesus Christ himself, and, in him, is made partaker of everlasting life.'),
              (P, 'luthersmall', 'Luther’s Small Catechism, the Sacrament of the Altar', 'It is the true body and blood of our Lord Jesus Christ, under the bread and wine, given unto us Christians to eat and to drink'),
              (P, 'westminster', WC + 'XXIX.7', 'inwardly by faith, really and indeed, yet not carnally and corporally, but spiritually, receive and feed upon Christ crucified')],
 'ROM.3.28': [(C, 'trent6', 'Trent, Decree on Justification, ch. 8', 'faith is the beginning of human salvation, the foundation, and the root of all Justification'),
              (O, 'philaret', None, 'faith without love and good works is inactive and dead, and so can not lead to eternal life'),
              (P, 'augsburg', 'Augsburg Confession, Art. IV', "are justified freely [of grace] for Christ's sake through faith"),
              (P, 'art39', 'Thirty-Nine Articles, XI', 'that we are iustified by fayth onely, is a most wholesome doctrine, and very full of comfort')],
 'JAM.2.24': [(C, 'trent6', 'Trent, Decree on Justification, canon 9', 'If any one saith, that by faith alone the impious is justified, in such wise as to mean, that nothing else is required to cooperate'),
              (O, 'philaret', None, 'faith without love and good works is inactive and dead, and so can not lead to eternal life'),
              (P, 'augsburg', 'Augsburg Confession, Art. XII', 'Then should follow good works, which are fruits of repentance.')],
 '1TI.3.15': [(C, 'tridentine', TRI + 'III', 'to which it belongs to judge of the true sense and interpretation of the Scriptures'),
              (O, 'philaret', None, 'she is the sure repository of holy tradition, or, as St. Paul expresses it, The Church of the living God, the pillar and ground of the truth'),
              (P, 'westminster', WC + 'I.10', 'can be no other but the Holy Spirit speaking in the Scripture'),
              (P, 'belgic', 'Belgic Confession, Art. XXIX', 'if all things are managed according to the pure Word of God')],
 'MAT.26.26': [(C, 'tridentine', TRI + 'VI', 'there is made a change of the whole essence of the bread into the body, and of the whole essence of the wine into the blood; which change the Catholic Church calls transubstantiation'),
               (O, 'philaret', None, 'the bread and wine are changed, or transubstantiated, into the very Body of Christ, and into the very Blood of Christ'),
               (P, 'augsburg', 'Augsburg Confession, Art. X', 'the [true] body and blood of Christ are truly present'),
               (P, 'art39', 'Thirty-Nine Articles, XXVIII', 'The body of Christe is geuen, taken, and eaten in the Supper only after an heauenly and spirituall maner')],
 'JOH.20.22': [(C, 'trent6', 'Trent, Decree on Justification, ch. 14', 'Christ Jesus instituted the sacrament of Penance, when he said, Receive ye the Holy Ghost, whose sins you shall forgive, they are forgiven them, and whose sins you shall retain, they are retained.'),
               (O, 'philaret', None, 'And after his resurrection he actually gave them this power'),
               (P, 'augsburg', 'Augsburg Confession, Art. XI', 'private absolution be retained in the churches, though enumeration of all offenses be not necessary in confession'),
               (P, 'westminster', WC + 'XXX.2', 'they have power respectively to retain and remit sins, to shut that kingdom against the impenitent')],
 'LUK.1.28': [(C, 'ineffabilis', 'Ineffabilis Deus (1854)', 'by a singular grace and privilege of Almighty God, in view of the merits of Christ Jesus the Saviour of the human race, was preserved free from all stain of original sin'),
              (O, 'philaret', None, 'she is rightly called the Mother of God'),
              (P, 'augsburg', 'Augsburg Confession, Art. XXI', 'the Scripture teacheth not to invocate saints, or to ask help of saints')],
 'MAT.1.25': [(C, 'tridentine', TRI + 'IX', 'the perpetual Virgin the Mother of God'),
              (O, 'philaret', None, 'She remained and remains a virgin before the birth, during the birth, and after the birth of the Saviour; and therefore is called ever-virgin.')],
 '2MA.12.42': [(C, 'tridentine', TRI + 'VIII', 'the souls therein detained are helped by the suffrages of the faithful'),
               (O, 'philaret', None, 'they may be aided towards the attainment of a blessed resurrection by prayers offered in their behalf'),
               (O, 'philaret', None, 'Judas Maccabæus offered sacrifice for his men that had fallen.'),
               (P, 'westminster', WC + 'I.3', 'The books commonly called Apocrypha, not being of divine inspiration, are no part of the Canon of the Scripture')],
 '1CO.3.13': [(C, 'tridentine', TRI + 'VIII', 'I firmly hold that there is a purgatory'),
              (O, 'philaret', None, 'they may be aided towards the attainment of a blessed resurrection by prayers offered in their behalf'),
              (P, 'art39', 'Thirty-Nine Articles, XXII', 'The Romishe doctrine concernyng purgatorie, pardons, worshipping and adoration, as well of images, as of reliques, and also inuocation of Saintes, is a fonde thing, vainly inuented')],
 'JOH.15.26': [(C, 'nicene', 'Nicene Creed, as said in the West (the brackets mark the Latin addition)', 'who proceedeth from the Father [and the Son]'),
               (O, 'philaret', None, 'the Holy Ghost from all eternity proceeds from the Father.'),
               (P, 'westminster', WC + 'II.3', 'the Holy Ghost eternally proceeding from the Father and the Son'),
               (P, 'belgic', 'Belgic Confession, Art. XI', 'the Holy Ghost from eternity proceeds from the Father and Son')],
 '2TH.2.15': [(C, 'tridentine', TRI + 'II', 'I most steadfastly admit and embrace apostolic and ecclesiastic traditions'),
              (O, 'philaret', None, 'We must follow that tradition which agrees with the divine revelation and with holy Scripture'),
              (P, 'westminster', WC + 'I.6', 'unto which nothing at any time is to be added, whether by new revelations of the Spirit, or traditions of men')],
 '2TI.3.16': [(C, 'tridentine', TRI + 'III', 'I also admit the holy Scriptures, according to that sense which our holy mother Church'),
              (O, 'philaret', None, 'Certain books written by the Spirit of God through men sanctified by God, called Prophets and Apostles.'),
              (P, 'westminster', WC + 'I.2', 'All which are given by inspiration of God, to be the rule of faith and life.'),
              (P, 'art39', 'Thirty-Nine Articles, VI', 'Holy Scripture conteyneth all thinges necessarie to saluation')],
 'JAM.5.14': [(C, 'tridentine', TRI + 'IV', 'baptism, confirmation, the eucharist, penance, extreme unction, holy orders, and matrimony; and that they confer grace'),
              (O, 'philaret', None, "Unction with Oil is a Sacrament, in which, while the body is anointed with oil, God's grace is invoked on the sick, to heal him of spiritual and bodily infirmities."),
              (P, 'art39', 'Thirty-Nine Articles, XXV', 'Those fyue, commonly called Sacramentes, that is to say, Confirmation, Penaunce, Orders, Matrimonie, and extreme Vnction, are not to be compted, for Sacramentes of the gospel')],
 'ROM.9.15': [(C, 'trent6', 'Trent, Decree on Justification, ch. 12', 'except by special revelation, it can not be known whom God hath chosen unto himself'),
              (O, 'philaret', None, 'God has predestined to give to all men, and has actually given them preparatory grace, and means sufficient for the attainment of happiness.'),
              (P, 'westminster', WC + 'III.3', 'some men and angels are predestinated unto everlasting life, and others foreordained to everlasting death.'),
              (P, 'art39', 'Thirty-Nine Articles, XVII', 'Predestination to lyfe, is the euerlastyng purpose of God')],
 'MAT.19.9': [(C, 'tridentine', TRI + 'IV', 'holy orders, and matrimony; and that they confer grace'),
              (O, 'philaret', None, 'Matrimony is a Sacrament, in which, on the free promise of the man and woman before the priest and the Church to be true to each other'),
              (P, 'westminster', WC + 'XXIV.5', 'In the case of adultery after marriage, it is lawful for the innocent party to sue out a divorce, and after the divorce to marry another, as if the offending party were dead.')],
 '1TI.2.5': [(C, 'tridentine', TRI + 'VIII', 'the saints reigning with Christ are to be honored and invoked, and that they offer up prayers to God for us'),
             (O, 'philaret', None, 'call at the same time to their aid the saints who belong to the Church in heaven'),
             (P, 'augsburg', 'Augsburg Confession, Art. XXI', 'it propoundeth unto us one Christ the Mediator, Propitiatory, High-Priest, and Intercessor'),
             (P, 'belgic', 'Belgic Confession, Art. XXVI', 'through the only Mediator and Advocate, Jesus Christ the righteous')],
 'EXO.20.4': [(C, 'tridentine', TRI + 'IX', 'the images of Christ, and of the perpetual Virgin the Mother of God, and also of other saints, ought to be had and retained, and that due honor and veneration are to be given them'),
              (O, 'philaret', None, 'We are forbidden to bow down to graven images or idols, as to supposed deities, or as to likenesses of false gods.'),
              (O, 'nicaea2', 'Second Council of Nicaea (787), definition', 'the venerable and holy images, as well in painting and mosaic as of other fit materials, should be set forth in the holy churches of God'),
              (P, 'wsc', 'Westminster Shorter Catechism, Q. 51', 'The second commandment forbiddeth the worshiping of God by images, or any other way not appointed in his Word.')],
 'ISA.7.14': [(O, 'philaret', None, 'When the Prophet Isaiah foretold the birth of the Saviour Christ from a virgin'),
              (P, 'wsc', 'Westminster Shorter Catechism, Q. 22', 'being conceived by the power of the Holy Ghost, in the womb of the Virgin Mary, and born of her, yet without sin')],
 'GEN.3.15': [(O, 'philaret', None, 'God promised that the seed of the woman should bruise the serpents head.'),
              (O, 'philaret', None, 'Because he was born on earth without man, from the Most Holy Virgin Mary.'),
              (P, 'westminster', WC + 'VIII.6', "to be the seed of the woman which should bruise the serpent's head"),
              (P, 'belgic', 'Belgic Confession, Art. XVII', 'promising him that he would give his Son, who should be made of a woman, to bruise the head of the serpent')],
 '1JO.5.7': [(O, 'philaret', None, 'There are three that bear record in heaven—the Father, the Word, and the Holy Ghost; and these three are one. 1 John v. 7.')],
 'HEB.10.10': [(C, 'tridentine', TRI + 'VI', 'in the mass there is offered to God a true, proper, and propitiatory sacrifice for the living and the dead'),
               (O, 'philaret', None, 'the oblation of the bloodless sacrifice of the Body and Blood of Christ'),
               (P, 'westminster', WC + 'XXIX.2', 'only a commemoration of that one offering up of himself, by himself, upon the cross, once for all'),
               (P, 'heidelberg', 'Heidelberg Catechism, Q. 80', 'by the one sacrifice of Jesus Christ, which he himself has once accomplished on the cross')],
 '1CO.11.27': [(O, 'philaret', None, 'To examine his conscience before God, and to cleanse it from sin by penitence; for doing which he has helps in fasting and prayer.'),
               (P, 'luthersmall', 'Luther’s Small Catechism, the Sacrament of the Altar', "he is truly worthy and well prepared who has faith in these words: 'Given, and shed for you, for the remission of sins.'"),
               (P, 'wsc', 'Westminster Shorter Catechism, Q. 97', "that they examine themselves of their knowledge to discern the Lord's body, of their faith to feed upon him, of their repentance, love, and new obedience")],
 'ROM.5.12': [(C, 'trent6', 'Trent, Decree on Justification, ch. 1', 'all men had lost their innocence in the prevarication of Adam'),
              (C, 'trent6', 'Trent, Decree on Justification, canon 5', "If any one saith, that, since Adam's sin, the free-will of man is lost and extinguished"),
              (O, 'philaret', None, 'Because all have come of Adam since his infection by sin, and all sin themselves.'),
              (P, 'belgic', 'Belgic Confession, Art. XV', "through the disobedience of Adam, original sin is extended to all mankind; which is a corruption of the whole nature, and an hereditary disease"),
              (P, 'westminster', WC + 'VI.4', 'From this original corruption, whereby we are utterly indisposed, disabled, and made opposite to all good, and wholly inclined to all evil, do proceed all actual transgressions.')],
}


def philaret_q(doc, q):
    """the number of the catechism question whose answer holds the quotation"""
    last = None
    for b in doc['body']:
        t = ' '.join(str(v) for v in b.values()) if isinstance(b, dict) else str(b)
        m = re.match(r'^(\d{1,3}) \S.*\?\s*\S?$', t.strip())
        if m: last = int(m.group(1))
        if norm_q(q) in norm_q(t): return last
    return None


def build():
    docs = {d['id']: d for d in json.load(open(DOCSP, encoding='utf-8'))}
    bx = json.load(open(BIBX, encoding='utf-8'))
    trad = [t for t in bx['trad'] if not any(t[0] == n[0] and t[1] == n[1] and t[2] == n[2] for n in NEW)] + NEW
    keys = {'%s.%d.%d' % (t[0], t[1], t[2]) for t in trad}
    texts, out = {}, {}
    for k, qs in Q.items():
        if k not in keys: sys.exit('passages.py: no panel for %s' % k)
        rows = []
        for label, doc, where, q in qs:
            if doc not in docs: sys.exit('passages.py: no document %s' % doc)
            texts.setdefault(doc, doc_text(docs[doc]))
            if norm_q(q) not in texts[doc]: sys.exit('passages.py: %s / %s: quotation not found in %s:\n  %s' % (k, label, doc, q))
            if doc == 'philaret':
                n = philaret_q(docs[doc], q)
                if not n: sys.exit('passages.py: %s: no question number for %s' % (k, q))
                where = 'Longer Catechism (Philaret), Q. %d' % n
            rows.append([label, doc, where, q])
        out[k] = rows
    for k in keys:
        if k not in out: sys.exit('passages.py: the panel %s has no quotations' % k)
    # the year and title of each quoted document, for the passage's reading through time (bible-extras.js, P4-02):
    # the first year in the document's date ("1561, revised 1619" -> 1561)
    ty = {}
    for rows in out.values():
        for _, doc, _, _ in rows:
            y = re.search(r'\d{3,4}', docs[doc]['date'])
            if not y: sys.exit('passages.py: no year in the date of %s' % doc)
            ty[doc] = [int(y.group(0)), docs[doc]['title']]
    bx['trad'], bx['tq'], bx['ty'] = trad, out, dict(sorted(ty.items()))
    return bx


if __name__ == '__main__':
    bx = build()
    s = json.dumps(bx, ensure_ascii=False, separators=(',', ':'))
    cur = open(BIBX, encoding='utf-8').read()
    if '--check' in sys.argv:
        if json.loads(cur) != bx: sys.exit('passages.py: src/data/BIBX.json is out of date; run python3 tools/passages.py')
    else:
        old = json.loads(cur)
        if old != bx:
            open(BIBX, 'w', encoding='utf-8').write(s if cur.lstrip().startswith('{"') and '\n' not in cur.strip() else json.dumps(bx, ensure_ascii=False, indent=1))
        n = sum(len(v) for v in bx['tq'].values())
        print('panels %d, quotations %d, traditions quoted per panel: %s' % (len(bx['trad']), n,
              sorted({len({r[0] for r in v}) for v in bx['tq'].values()})))
