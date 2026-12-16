"""Ready-made studies (site/bible/studies.js), offered in Studies under "Ready-made studies".

    python3 tools/studies.py      (after tools/doctrines.py)

Ten balanced studies built only from texts in this app. As in tools/doctrines.py, every quotation of a Father or a
document must appear word for word in its source, or nothing is written. Bible items carry no quotation (the app
shows the verses in the reader's default edition). Items are placed on the side whose proponents chiefly cite them;
where the other side reads the same text differently, the note says so. Each study's overview states the question
and says how the items were chosen. An item may answer another (k= names an item, a= the one it answers): these
links draw the study's Threads view and argument map. They record which text is cited in reply to which, not who is right.
"""
import importlib.util, json, os, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
spec = importlib.util.spec_from_file_location('doctrines', os.path.join(ROOT, 'tools', 'doctrines.py'))
argv, sys.argv = sys.argv, [sys.argv[0]]
dmod = importlib.util.module_from_spec(spec); spec.loader.exec_module(dmod)  # also re-verifies the timeline
sys.argv = argv
CAT = dmod.CAT
BAD = []

def credit(w): return 'trans. %s; %s' % (CAT[w]['tr'], CAT[w]['ed'])
def K(it, k, a):
    # k names an item; a names the item it answers (written as "answers": the other item's id, for the Threads view and the argument map)
    if k: it['k'] = k
    if a: it['a'] = a
    return it
def V(b, c, v1, v2=None, note='', k=None, a=None): return K({'type': 'verse', 'b': b, 'c': c, 'v': v1, 'v2': v2 or v1, 'note': note}, k, a)
def F(w, n, author, date, q, note='', k=None, a=None):
    if q not in dmod.work_text(w, n): BAD.append('%s %s: %s' % (w, n, q[:70]))
    cite = CAT[w]['cite'] + (' greeting' if n == '0' else ' ' + n)
    return K({'type': 'father', 'author': author, 'work': cite, 'date': date, 'quote': q, 'ft': w + '~' + n, 'src': credit(w), 'note': note}, k, a)
def D(doc, q, note='', k=None, a=None):
    if q not in dmod.doc_text(doc): BAD.append('%s: %s' % (doc, q[:70]))
    return K({'type': 'doc', 'doc': doc, 'quote': q, 'note': note}, k, a)
def N(title, text, k=None, a=None): return K({'type': 'note', 'title': title, 'text': text, 'note': ''}, k, a)
KJV = {}
import re
for f in ('ot1.js', 'ot2.js', 'nt.js'):
    for m in re.finditer(r'__BIB\("kjv","(\w+)",(\[.*?\])\);', open(os.path.join(ROOT, 'site', 'bible', 'kjv', f), encoding='utf-8').read(), flags=re.S):
        KJV[m.group(1)] = {c: {x[0]: re.sub(r'<[^>]+>', '', str(x[1])) for x in vs} for c, vs in json.loads(m.group(2))}
def kjv_check(it):
    # a phrase quoted from the KJV in a verse note must be in the KJV text of that passage
    for q in re.findall(r'“([^”]+)” \(KJV\)', it.get('note', '')):
        t = ' '.join(KJV.get(it['b'], {}).get(it['c'], {}).get(v, '') for v in range(it['v'], it['v2'] + 1))
        if re.sub(r'\W+', ' ', q.lower()).strip() not in re.sub(r'\W+', ' ', t.lower()):
            BAD.append('KJV %s %d:%d: %s' % (it['b'], it['c'], it['v'], q))
HOW = 'Built from texts in this app; every quotation is checked word for word against its source. Items sit on the side whose advocates chiefly cite them; notes give the other reading where there is one. Add your own evidence and conclusion.'

STUDIES = [
 {'id': 'papacy', 'title': 'The primacy of Rome', 'blurb': 'Did Christ give Peter, and the church of Rome after him, authority over the other churches?',
  'sides': [['Cited for Roman primacy', [
     V('MAT', 16, 17, 19, k='rock', note='Read in Catholic tradition of Peter himself as the rock, with the keys. Others read the rock as Peter’s confession of faith or as Christ, and ask whether any role passes to successors.'),
     V('LUK', 22, 31, 32, 'Christ prays for Peter alone and charges him to strengthen his brothers.', k='strengthen'),
     V('JOH', 21, 15, 17, '“Feed my sheep”; others read it as restoring Peter after his three denials.'),
     F('1clem', '59', 'The church of Rome', 'c. 96', 'But if certain persons should be disobedient unto the words spoken by Him through us, let them understand that they will entangle themselves in no slight transgression and danger', 'Rome intervenes at Corinth. Others read this as brotherly counsel; the letter names no bishop of Rome.'),
     F('ign-rom', '0', 'Ignatius of Antioch', 'early 2nd century', 'even unto her that hath the presidency in the country of the region of the Romans', 'Others note that the same greeting speaks of “the presidency of love”.'),
     F('iren-ah3', '3', 'Irenaeus of Lyons', 'c. 180', 'For it is a matter of necessity that every Church should agree with this Church, on account of its pre-eminent authority', 'The Greek is lost; the Latin behind “agree with” and “pre-eminent authority” is read in different ways (see the translators’ note).'),
     D('unam', 'we declare, say, define and pronounce it to be altogether necessary for salvation for every human creature that he be subject to the Roman pontiff'),
     D('pastor', 'by virtue of his supreme Apostolic authority, he defines a doctrine regarding faith or morals to be held by the universal Church')]],
   ['Cited against Roman primacy', [
     V('GAL', 2, 11, 14, a='strengthen', note='Paul opposes Peter to his face at Antioch. Others answer that this corrects Peter’s conduct, not his teaching.'),
     V('1PE', 5, 1, 1, 'Peter calls himself a “fellow elder”.', a='rock'),
     V('ACT', 15, 13, 21, 'At the Jerusalem council James gives the decisive judgement. Others stress Peter’s speech earlier in the chapter (15:7–11).'),
     F('cyp-unity', '4', 'Cyprian of Carthage', '251', 'Assuredly the rest of the apostles were also the same as was Peter, endowed with a like partnership both of honour and power; but the beginning proceeds from unity.', 'The Received Text. The other version of this chapter, the Primacy Text, speaks of the primacy given to Peter and his chair; see the authenticity note in the reader. Both sides cite this chapter.'),
     D('art39', 'The bishop of Rome hath no iurisdiction in this Realme of Englande.'),
     D('westminster', 'There is no other head of the Church but the Lord Jesus Christ: nor can the Pope of Rome, in any sense be head thereof')]]]},
 {'id': 'eucharist', 'title': 'The Eucharist', 'blurb': 'Are the bread and wine of the Lord’s Supper Christ’s body and blood, and in what sense?',
  'sides': [['Cited for a real change or presence', [
     V('MAT', 26, 26, 28, '“This is my body … this is my blood.” Others read the words figuratively or of a spiritual presence.'),
     V('JOH', 6, 53, 56, k='jn6', note='Whether this discourse speaks of the Eucharist at all is itself debated.'),
     V('1CO', 11, 23, 29, 'Eating “unworthily” makes one guilty of the body and blood of the Lord.'),
     F('didache', '14', 'The Didache', 'late 1st or early 2nd century', 'that your sacrifice may be pure', 'Calls the Sunday breaking of bread a sacrifice; it does not say what the bread is.'),
     F('ign-smyrn', '6', 'Ignatius of Antioch', 'early 2nd century', 'because they allow not that the eucharist is the flesh of our Savior Jesus Christ, which flesh suffered for our sins', 'Said against teachers who denied that Christ had real flesh.'),
     F('justin-1apol', '66', 'Justin Martyr', 'c. 150–155', 'so likewise have we been taught that the food which is blessed by the prayer of His word, and from which our blood and flesh by transmutation are nourished, is the flesh and blood of that Jesus who was made flesh'),
     D('augsburg', 'the [true] body and blood of Christ are truly present [under the form of bread and wine], and are [there] communicated to those that eat in the Lord\'s Supper', 'Lutheran; it affirms presence without defining a change of substance.')]],
   ['Cited for a spiritual or symbolic reading', [
     V('JOH', 6, 63, 63, a='jn6', note='“It is the spirit that quickeneth; the flesh profiteth nothing” (KJV). Others read “the flesh” as human understanding, not Christ’s flesh.'),
     D('heidelberg', 'so also in the Lord\'s Supper the sacred bread does not become the body of Christ itself'),
     D('art39', 'The body of Christe is geuen, taken, and eaten in the Supper only after an heauenly and spirituall maner', 'Affirms that Christ’s body is truly given and received, but spiritually.'),
     D('westminster', 'yet as really, but spiritually, present to the faith of believers in that ordinance', 'Affirms a real but spiritual presence.')]]]},
 {'id': 'justification', 'title': 'Justification by faith', 'blurb': 'Are sinners justified before God by faith alone, apart from works?',
  'sides': [['Cited for faith alone', [
     V('ROM', 3, 28, 28, k='rom3', note='Others read “the deeds of the law” as the works of the Mosaic law, not all good works.'),
     V('GAL', 2, 16, 16),
     V('EPH', 2, 8, 9, '“For by grace are ye saved through faith” (KJV) and “Not of works” (KJV); verse 10 goes on to good works.'),
     F('1clem', '32', 'Clement of Rome', 'c. 96', 'are not justified through ourselves or through our own wisdom or understanding or piety or works which we wrought in holiness of heart, but through faith', 'The next chapter at once insists on good works (see the other side).'),
     D('augsburg', 'but are justified freely [of grace] for Christ\'s sake through faith'),
     D('heidelberg', 'Only by true faith in Jesus Christ'),
     D('art39', 'that we are iustified by fayth onely, is a most wholesome doctrine'),
     D('westminster', 'is the alone instrument of justification; yet is it not alone in the person justified', 'Saving faith is never alone: it “worketh by love”.')]],
   ['Cited against faith alone', [
     V('JAM', 2, 24, 24, a='rom3', note='“Not by faith only” (KJV). Others read James as speaking of a faith that shows itself in works, not of how one is first justified.'),
     V('GAL', 5, 6, 6, '“Faith which worketh by love” (KJV), cited by both sides.'),
     F('1clem', '33', 'Clement of Rome', 'c. 96', 'let us hasten with instancy and zeal to accomplish every good work'),
     D('trent6', 'If any one saith, that by faith alone the impious is justified', 'Canon 9 condemns the view that nothing else is required to cooperate in receiving justification.')]]]},
 {'id': 'scripture', 'title': 'Scripture and tradition', 'blurb': 'Is Scripture the only infallible rule of faith, or does the Church’s tradition carry authority alongside it?',
  'sides': [['Cited for Scripture alone as the rule', [
     V('2TI', 3, 15, 17, k='2ti3', note='Scripture makes the man of God “perfect, throughly furnished” (KJV). Others answer that this speaks of the Old Testament and does not say “alone”.'),
     V('ACT', 17, 11, 11, 'The Bereans test Paul’s preaching by the Scriptures.'),
     F('iren-ah3', '1', 'Irenaeus of Lyons', 'c. 180', 'handed down to us in the Scriptures, to be the ground and pillar of our faith'),
     D('art39', 'Holy Scripture conteyneth all thinges necessarie to saluation'),
     D('belgic', 'We believe that these Holy Scriptures fully contain the will of God'),
     D('westminster', 'is either expressly set down in Scripture, or by good and necessary consequence may be deduced from Scripture')]],
   ['Cited for tradition alongside Scripture', [
     V('2TH', 2, 15, 15, a='2ti3', note='“Hold the traditions which ye have been taught, whether by word, or our epistle” (KJV).'),
     V('1TI', 3, 15, 15, 'The Church as “the pillar and ground of the truth”.'),
     F('iren-ah3', '4', 'Irenaeus of Lyons', 'c. 180', 'Suppose there arise a dispute relative to some important question among us, should we not have recourse to the most ancient Churches with which the apostles held constant intercourse', 'Irenaeus appeals to the apostolic churches as well as to Scripture; both sides cite Book III.'),
     F('iren-ah3', '3', 'Irenaeus of Lyons', 'c. 180', 'to contemplate clearly the tradition of the apostles manifested throughout the whole world')]]]},
 {'id': 'canon', 'title': 'The deuterocanonical books', 'blurb': 'Are Tobit, Wisdom, Sirach, Maccabees and the other deuterocanonical books part of Scripture?',
  'sides': [['Cited for including them', [
     V('HEB', 1, 3, 3, '“Radiance” (ἀπαύγασμα) occurs only here and in Wisdom 7:26 in the whole Greek Bible. Others answer that an echo shows knowledge of a book, not that it was held to be Scripture.'),
     V('WIS', 7, 25, 26),
     V('HEB', 11, 35, 35, 'Alludes to the martyrs of 2 Maccabees 6–7.'),
     V('2MA', 7, 9, 14),
     V('JOH', 10, 22, 23, 'Jesus at the Feast of Dedication, whose origin 1 Maccabees 4 records.'),
     N('See also: The deuterocanon in the New Testament', 'All ten parallels with the evidence from the Greek: Library → Bible companions → The deuterocanon in the New Testament.')]],
   ['Cited for excluding them', [
     D('westminster', 'The books commonly called Apocrypha, not being of divine inspiration, are no part of the Canon of the Scripture'),
     D('art39', 'the Churche doth reade for example of lyfe and instruction of manners: but yet doth it not applie them to establishe any doctrene', 'The Church of England reads them, but not to establish doctrine; it cites Jerome for this.'),
     N('See also: the canon', 'Which churches count which books: Library → Bible companions → the canon page.')]]]},
 {'id': 'mary', 'title': 'Mary, ever-virgin and without sin', 'blurb': 'Did Mary remain a virgin all her life, and was she kept free from original sin?',
  'sides': [['Cited for her perpetual virginity and sinlessness', [
     V('LUK', 1, 28, 28, '“Full of grace” in the Douay–Rheims; “highly favoured” in most Protestant translations. The Greek word is the point of debate.', k='grace'),
     V('LUK', 1, 34, 34, 'Read by some as showing a resolve to remain a virgin; by others as surprise at a conception announced before the marriage.', k='how'),
     V('JOH', 19, 26, 27, 'From the cross Jesus entrusts his mother to the beloved disciple; some ask why, if she had other sons.', k='cross'),
     F('ign-eph', '19', 'Ignatius of Antioch', 'early 2nd century', 'the virginity of Mary and her child-bearing and likewise also the death of the Lord', 'Speaks of the virgin birth; it does not address the years after it.'),
     D('philaret', 'She remained and remains a virgin before the birth, during the birth, and after the birth of the Saviour', 'Orthodox.', k='ever'),
     D('ineffabilis', 'was preserved free from all stain of original sin', 'Catholic, defined in 1854.', k='ic')]],
   ['Cited against them', [
     V('MAT', 1, 25, 25, 'Joseph did not know her “till” she had brought forth her son. Others answer that “till” says nothing of what came after.', a='ever'),
     V('MAT', 13, 55, 56, 'The brothers and sisters of Jesus are named. Others read them as cousins or as children of Joseph by an earlier marriage.', a='cross'),
     V('ROM', 3, 23, 23, 'All have sinned. Catholic readers answer that Mary was redeemed by being kept from sin, not exempted from redemption.', a='ic'),
     V('LUK', 1, 47, 47, 'Mary calls God her Saviour.', a='ic'),
     N('What the confessions in this app say', 'None of the Reformation confessions in this app speaks of Mary’s perpetual virginity either way; they confess Christ born of the Virgin Mary. The Immaculate Conception is a defined dogma only in the Catholic Church.', a='grace')]]]},
 {'id': 'saints', 'title': 'The saints and holy images', 'blurb': 'May Christians ask the saints in heaven to pray for them, and honour icons and relics?',
  'sides': [['Cited for invoking the saints and honouring images', [
     V('REV', 5, 8, 8, 'The elders in heaven offer the prayers of the saints.', k='rev'),
     V('HEB', 12, 1, 1, 'A “cloud of witnesses” surrounds the Church.'),
     V('EXO', 25, 18, 20, 'God commands carved cherubim of gold over the ark; the Orthodox catechism cites this for icons.', k='cherub'),
     F('mart-pol', '18', 'The church of Smyrna', 'c. 155–160', 'we afterwards took up his bones which are more valuable than precious stones and finer than refined gold', 'The earliest account of Christians keeping a martyr’s relics and his day.'),
     D('nicaea2', 'so also the venerable and holy images', 'The seventh ecumenical council for the Orthodox and Catholics; not received by most Protestant churches.', k='n2'),
     D('philaret', 'it is not in the least contrary to this commandment to honor icons as sacred representations', 'Orthodox.', k='icons', a='ex20'),
     D('tridentine', 'that the saints reigning with Christ are to be honored and invoked, and that they offer up prayers to God for us', 'Catholic.', k='invoke')]],
   ['Cited against them', [
     V('EXO', 20, 4, 5, 'No graven image, no bowing down to it. Others answer that the commandment forbids idols, not every image (see Exodus 25).', k='ex20', a='cherub'),
     V('1TI', 2, 5, 5, 'One mediator between God and men.', a='rev'),
     D('augsburg', 'But the Scripture teacheth not to invocate saints, or to ask help of saints, because it propoundeth unto us one Christ the Mediator', 'Lutheran; it keeps the saints as examples to follow.', a='invoke'),
     D('heidelberg', 'invocation of saints or of other creatures', 'Reformed; listed under the first commandment.'),
     D('art39', 'worshipping and adoration, as well of images, as of reliques, and also inuocation of Saintes, is a fonde thing, vainly inuented', 'Anglican, Article XXII.', a='n2'),
     D('wsc', 'The second commandment forbiddeth the worshiping of God by images', 'Presbyterian.')]]]},
 {'id': 'purgatory', 'title': 'Purgatory and prayer for the dead', 'blurb': 'Are the faithful departed purified after death, and do the prayers of the living help them?',
  'sides': [['Cited for purgatory or prayer for the dead', [
     V('2MA', 12, 43, 46, 'Judas Maccabeus has an offering made for the dead. Its weight depends on the canon (see the study on the deuterocanonical books).', k='2ma'),
     V('1CO', 3, 13, 15, 'Saved, yet as through fire. Others read the fire as the testing of a teacher’s work on the last day.', k='fire'),
     V('MAT', 12, 32, 32, 'A sin not forgiven in the world to come, read by some as implying that others are.'),
     F('aug-conf9', '13', 'Augustine of Hippo', '397–400', 'only desired to have her name remembered at Thy altar', 'Augustine prays for his dead mother, Monica, and asks his readers to remember her.', k='monica'),
     D('tridentine', 'I firmly hold that there is a purgatory, and that the souls therein detained are helped by the suffrages of the faithful', 'Catholic.', k='trent'),
     D('philaret', 'prays for the living and the departed', 'Orthodox: the departed are prayed for at every Liturgy. The catechism does not speak of purgatory.')]],
   ['Cited against them', [
     V('HEB', 9, 27, 27, 'Death, then judgement.', a='2ma'),
     V('LUK', 23, 43, 43, 'The thief is promised paradise today.', a='fire'),
     D('westminster', 'Besides these two places for souls separated from their bodies, the Scripture acknowledgeth none', 'Presbyterian: heaven and hell only.', a='trent'),
     D('westminster', 'but not for the dead', 'On those for whom prayer is to be made.', a='monica'),
     D('art39', 'The Romishe doctrine concernyng purgatorie', 'Anglican, Article XXII. Anglicans differ on prayer for the dead, which the article does not name.')]]]},
 {'id': 'baptism', 'title': 'The baptism of infants', 'blurb': 'Should the children of believers be baptized, or only those who profess faith themselves?',
  'sides': [['Cited for baptizing infants', [
     V('ACT', 2, 38, 39, 'The promise is to you and to your children. Others read “children” as descendants who will also believe.', k='promise'),
     V('ACT', 16, 33, 33, 'The jailer is baptized with all his household; whether it held infants is not said.', k='house'),
     V('COL', 2, 11, 12, 'Baptism set beside circumcision, which was given to infants.', k='circ'),
     D('philaret', 'Baptism in the New Testament takes the place of circumcision; consequently infants should also be baptized', 'Orthodox.', a='mark'),
     D('augsburg', "that children are to be baptized, who by Baptism, being offered to God, are received into God's favor", 'Lutheran.'),
     D('heidelberg', 'Question 74. Are infants also to be baptized? Answer. Yes', 'Reformed.'),
     D('westminster', 'but also the infants of one or both believing parents are to be baptized', 'Presbyterian.', k='wcf'),
     D('methodist', 'The baptism of young children is to be retained in the Church.', 'Methodist.')]],
   ['Cited for baptizing believers only', [
     V('MAR', 16, 16, 16, 'Belief before baptism. The longer ending of Mark is not in the oldest Greek manuscripts (see the variant notes).', k='mark'),
     V('ACT', 2, 41, 41, 'Those who received the word were baptized.', a='promise'),
     V('ACT', 8, 12, 12, 'When they believed, they were baptized, both men and women.', a='house'),
     F('justin-1apol', '61', 'Justin Martyr', 'c. 150–155', 'As many as are persuaded and believe that what we teach and say is true, and undertake to be able to live accordingly', 'Describes the baptism of converts; it does not speak of their children.', a='circ'),
     D('baptist1688', 'Those who do actually profess repentance towards God, faith in and obedience to our Lord Jesus, are the only proper subjects of this ordinance', 'Baptist.', a='wcf')]]]},
 {'id': 'confession', 'title': 'Priests and the forgiveness of sins', 'blurb': 'Has Christ given ordained ministers authority to forgive sins in his name, in confession?',
  'sides': [['Cited for confession to a priest', [
     V('JOH', 20, 22, 23, 'Sins remitted and retained. Others read this as the authority to preach forgiveness, given to the whole Church.', k='jn20'),
     V('MAT', 18, 18, 18, 'Binding and loosing.'),
     V('JAM', 5, 14, 16, 'The elders are called to the sick; confess your faults one to another.'),
     D('philaret', 'on the outward declaration of pardon by the priest, inwardly loosed from his sins by Jesus Christ himself', 'Orthodox.', k='phil'),
     D('tridentine', 'there are truly and properly seven sacraments of the new law', 'Catholic: penance and holy orders among them.', k='seven'),
     D('augsburg', 'that private absolution be retained in the churches, though enumeration of all offenses be not necessary in confession', 'Lutheran: absolution is kept; listing every sin is not required.')]],
   ['Cited against it', [
     V('1PE', 2, 9, 9, 'All believers are a royal priesthood.', a='phil'),
     V('1TI', 2, 5, 5, 'One mediator between God and men.'),
     V('1JN', 1, 9, 9, 'If we confess our sins, God forgives them; no minister is named.', a='jn20'),
     D('art39', 'Those fyue, commonly called Sacramentes, that is to say, Confirmation, Penaunce, Orders, Matrimonie, and extreme Vnction, are not to be compted, for Sacramentes of the gospel', 'Anglican, Article XXV.', a='seven')]]]},
]

# each church in its own words: the confessions and catechisms in this app (content/docs.json), added to the side whose
# church professes them, so that no side is argued only from Scripture and the Fathers while the other has its confession
EXTRA = {
 ('scripture', 1): [
     D('tridentine', 'I most steadfastly admit and embrace apostolic and ecclesiastic traditions, and all other observances and constitutions of the same Church.', 'The Catholic profession of faith of 1564.'),
     D('tridentine', 'I also admit the holy Scriptures, according to that sense which our holy mother Church has held and does hold, to which it belongs to judge of the true sense and interpretation of the Scriptures', 'Scripture is received; its interpretation belongs to the Church.'),
     D('philaret', 'How is divine revelation spread among men and preserved in the true Church? By two channels—holy tradition and holy Scripture.', 'The Orthodox catechism sets tradition beside Scripture, with the Church as their keeper.')],
 ('eucharist', 0): [
     D('tridentine', 'in the most holy sacrament of the eucharist there is truly, really, and substantially, the body and blood, together with the soul and divinity of our Lord Jesus Christ'),
     D('philaret', 'the bread truly, really, and substantially becomes the very true Body of the Lord, and the wine the very Blood of the Lord', 'The same answer says the word transubstantiation does not define how the change happens.'),
     D('luthersmall', 'It is the true body and blood of our Lord Jesus Christ, under the bread and wine, given unto us Christians to eat and to drink', 'Lutherans confess a real presence but reject transubstantiation.')],
 ('justification', 1): [
     D('philaret', 'Why must a life according to faith, and good works, be inseparable from this faith? Because, as the Word of God testifies, Faith without works is dead.', 'The Orthodox catechism: faith and works together. Lutherans and the Reformed also say true faith bears works, but deny that works justify.')],
 ('canon', 1): [
     D('philaret', 'Why is there no notice taken in this enumeration of the books of the Old Testament of the book of the Wisdom of the son of Sirach, and of certain others? Because they do not exist in the Hebrew.', 'The catechism follows Athanasius: the books are read in church but left out of this list. Orthodox churches read them in worship and their status is not settled one way.')],
 ('confession', 0): [
     D('luthersmall', 'But to the confessor we should confess those sins only which we know and feel in our hearts.', 'Lutherans keep private confession and absolution, without requiring every sin to be named.')],
 ('confession', 1): [
     D('westminster', 'As every man is bound to make private confession of his sins to God, praying for the pardon thereof, upon which, and the forsaking of them, he shall find mercy')],
}
for s_ in STUDIES:
    for si, (lab, items) in enumerate(s_['sides']): items.extend(EXTRA.pop((s_['id'], si), []))
if EXTRA: sys.exit('studies: EXTRA names an unknown study or side: %r' % list(EXTRA))
for s_ in STUDIES:
    for lab, items in s_['sides']:
        for it in items:
            if it['type'] == 'verse': kjv_check(it)
if BAD:
    for b in BAD: print('NOT FOUND', b)
    sys.exit('studies: %d quotation(s) not found word for word; nothing written' % len(BAD))
out = []
for s in STUDIES:
    ids = {it['k']: '%s-%d-%d' % (s['id'], si, i) for si, (lab, items) in enumerate(s['sides']) for i, it in enumerate(items) if 'k' in it}
    for lab, items in s['sides']:
        for it in items:
            if 'a' in it and it['a'] not in ids: sys.exit('studies: %s answers an unknown item %r' % (s['id'], it['a']))
    def done(it, si, i):
        o = {k: v for k, v in it.items() if k not in ('k', 'a')}
        o['id'] = '%s-%d-%d' % (s['id'], si, i)
        if 'a' in it: o['answers'] = ids[it['a']]
        return o
    sides = [{'label': lab, 'items': [done(it, si, i) for i, it in enumerate(items)]} for si, (lab, items) in enumerate(s['sides'])]
    out.append({'id': s['id'], 'title': s['title'], 'blurb': s['blurb'], 'study': {'title': s['title'], 'overview': s['blurb'] + '\n\n' + HOW, 'sides': sides}})
open(os.path.join(ROOT, 'site', 'bible', 'studies.js'), 'w', encoding='utf-8').write('__STUDIES(' + json.dumps(out, ensure_ascii=False, separators=(',', ':')) + ');\n')
print('studies: %d studies, %d items, every quotation found in its source' % (len(out), sum(len(sd['items']) for s in out for sd in s['study']['sides'])))
