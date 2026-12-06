"""Builds src/pages/reference/ref-rites.html (One rite, many names) from the table G below, followed by the same moment
in seven liturgies (tools/liturgies.py).   python3 tools/rites.py   (--check: fail if the page is out of date)"""
import html, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from liturgies import section as moments
e=lambda s: html.escape(s, quote=False)
R=['Roman','Byzantine','Maronite','Anglican']
G=[
('The Eucharist',[
 ('The service itself','The Mass (Latin Missa, from the dismissal “Ite, missa est”).','The Divine Liturgy (Greek Theia Leitourgia, “the people’s work”).','The Holy Qurbono (Syriac, “offering”; Arabic Quddas).','Holy Communion, the Eucharist or the Lord’s Supper.'),
 ('The great prayer of thanksgiving','The Eucharistic Prayer; the oldest is the Roman Canon.','The Anaphora (“offering up”) of St John Chrysostom, or of St Basil on certain days.','The Anaphora; the Maronite missal has several, among them the ancient Sharrar (Third Anaphora of St Peter).','The Prayer of Consecration (1662); several Eucharistic Prayers in modern books.'),
 ('Calling down the Holy Spirit','The epiclesis, placed before the words of institution in the modern prayers.','The epiclesis, after the words of institution: for the Orthodox the climax of the consecration.','The epiclesis, after the words of institution, as in the other Syriac anaphoras.','No explicit epiclesis in 1662; modern prayers include one.'),
 ('Preparing the bread and wine','The Preparation of the Gifts (the Offertory).','The Proskomedia, before the Liturgy, then carried in at the Great Entrance.','The preparation of the offerings at the beginning of the Qurbono.','The Offertory.'),
 ('The bread','Unleavened hosts.','Leavened loaves (prosphora); the central square, the Lamb, is cut out at the Proskomedia.','Unleavened bread, adopted under Latin influence.','Either: the 1662 rubric allows ordinary bread; wafers are also common.'),
 ('The greeting of peace','The Sign of Peace, after the Lord’s Prayer.','The Kiss of Peace, before the Creed: “Let us love one another…”.','The Peace, passed from the altar to the people before the anaphora.','The Peace, before the Offertory in modern rites.'),
]),
('Books',[
 ('The priest’s book','The Missal.','The Hieratikon (Slavonic Sluzhebnik).','The Qurbono, the book of the Offering.','The Book of Common Prayer; in England also Common Worship.'),
 ('Daily prayer','The Liturgy of the Hours (the Breviary).','The Horologion, with the Octoechos, the Menaion and the Triodion for the changing parts.','The Shhimo for weekdays and the Fenqitho for feasts.','Morning and Evening Prayer (Mattins and Evensong), in the Prayer Book.'),
 ('The readings','The Lectionary.','The Apostolos (epistles) and the Gospel book, kept on the altar.','The Lectionary of the Maronite year.','The Lectionary.'),
]),
('The church building',[
 ('Around the altar','The sanctuary (in older churches, the chancel).','The holy place behind the iconostasis, called “the altar”.','The raised sanctuary, open to the nave.','The chancel and sanctuary.'),
 ('Between sanctuary and nave','Altar rails, or nothing; medieval churches had a rood screen.','The iconostasis, a wall of icons with three doors; the central Royal Doors.','No iconostasis; a curtain was once drawn at certain moments.','Communion rails and, in older churches, a chancel or rood screen.'),
 ('The altar','The altar, holding a relic of a saint.','The Holy Table, with the antimension, a cloth signed by the bishop with a relic sewn in.','The altar.','The Holy Table or altar.'),
 ('Where the Sacrament is kept','The tabernacle.','The artophorion, on the Holy Table.','The tabernacle.','An aumbry or tabernacle, where the Sacrament is reserved.'),
]),
('Vestments',[
 ('The long white tunic','The alb.','The sticharion.','The kutino.','The alb, or the surplice over a cassock.'),
 ('The priest’s stole','The stole, crossed or hanging.','The epitrachelion, worn round the neck and joined in front.','The hamnikho.','The stole, or the black preaching scarf.'),
 ('The outer vestment','The chasuble.','The phelonion.','The phayno, a cape open in front.','The chasuble, where it is worn; otherwise surplice and scarf.'),
]),
('Clergy',[
 ('The head of the church','The Pope, Bishop of Rome.','Patriarchs and the heads of autocephalous churches; Constantinople first in honour.','The Patriarch of Antioch and All the East, in communion with Rome.','The Archbishop of Canterbury, first among equals in the Anglican Communion.'),
 ('How a priest is addressed','Father.','Father (Greek Pater, Arabic Abouna).','Abouna (“our father”); a parish priest is a Khouri.','Father, Reverend, Vicar or Rector, according to custom.'),
 ('Married priests','Priests are celibate, with exceptions (married convert clergy, Eastern Catholics).','Married men may be ordained priests; bishops are chosen from monks.','Married men may be ordained priests; bishops are celibate.','Clergy may marry, before or after ordination.'),
]),
('Sacraments',[
 ('What they are called','The seven sacraments.','The Holy Mysteries.','The Mysteries (Syriac roze).','Two “sacraments of the Gospel”, baptism and the Supper, and five rites “commonly called sacraments”.'),
 ('The anointing after baptism','Confirmation, usually years later, by a bishop.','Chrismation, by the priest, immediately after baptism.','Chrismation, given with baptism.','Confirmation, by a bishop, in youth or as an adult.'),
 ('First Communion','Around the age of seven.','At baptism, as infants.','Around the age of reason, following the Latin custom.','Traditionally after confirmation; many churches now admit children before.'),
 ('Confession','The sacrament of Penance (Reconciliation).','The mystery of Repentance, often before an icon, with the priest beside the penitent.','Penance.','The Reconciliation of a Penitent: “all may, none must, some should”.'),
 ('Anointing the sick','The Anointing of the Sick (formerly Extreme Unction).','Holy Unction, also given to all on Holy Wednesday.','The Anointing of the Sick.','Prayer and anointing in the Ministry to the Sick.'),
]),
('The year',[
 ('The year begins','The First Sunday of Advent.','1 September, the Indiction.','The Sunday of the Consecration of the Church, in late October or early November.','Advent Sunday.'),
 ('Lent begins','Ash Wednesday.','Clean Monday, seven weeks before Pascha.','Ash Monday.','Ash Wednesday.'),
 ('6 January','Epiphany: the Magi.','Theophany: the Baptism of Christ, with the Great Blessing of the Waters.','Denho (“the rising”): the Baptism of Christ.','The Epiphany.'),
 ('15 August','The Assumption of Mary.','The Dormition (“falling asleep”) of the Theotokos.','The Assumption.','The Blessed Virgin Mary.'),
 ('The language of worship','Latin, and since 1965 the language of each people.','Greek, Church Slavonic, Arabic, Romanian, Georgian and others.','Syriac (a dialect of Aramaic) with Arabic, and now other languages.','English, and the language of each province.'),
]),
]
rows=[]
for g,items in G:
    rows.append('<section class="rt-g"><h3>%s</h3>'%e(g))
    for it in items:
        rows.append('<div class="rt-row"><h4 class="rt-c">%s</h4>%s</div>'%(e(it[0]),''.join('<p class="rt-v" data-rite="%s"><span class="rt-r">%s</span> %s</p>'%(R[i].lower(),R[i],e(v)) for i,v in enumerate(it[1:]))))
    rows.append('</section>')
head='<div class="rt-head" aria-hidden="true"><span></span>%s</div>'%''.join('<span>%s</span>'%r for r in R)
nav='<nav class="tr-nav" aria-label="Sections">%s<a href="#rt-moments">Seven liturgies</a></nav>'%''.join('<a href="#rt-%d">%s</a>'%(i,e(g)) for i,(g,_) in enumerate(G))
out=('<article id="ref-rites" data-title="One rite, many names" data-vol="ref" data-kind="ref" data-topics="liturgy,east-west,maronite" class="wide">'
 '<p class="eyebrow">Reference · Worship</p><h2>One rite, many names</h2>'
 '<p class="lede">The same parts of worship and church life as four traditions name them: the Roman Catholic, the Byzantine (Orthodox and Byzantine Catholic), the Maronite and the Anglican. The names differ more than the things; where the things differ too, the entry says how.</p>'
 + nav + '<div class="rt-t">' + head + ''.join(rows).replace('<section class="rt-g">','<section class="rt-g" id="rt-X">',) + '</div>' + moments() +
 '<p class="tr-foot">Practice varies within each tradition, between countries and over time; the entries give the common usage of the main books. See also <a href="#ref-buildings">Church buildings and the liturgy</a>, <a href="#ref-calendar">Saints and feasts</a> and the <a href="#ref-glossary">Glossary</a>.</p></article>\n')
i=0
while 'id="rt-X"' in out:
    out=out.replace('id="rt-X"','id="rt-%d"'%i,1); i+=1
P=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','src','pages','reference','ref-rites.html')
if '--check' in sys.argv:
    if open(P).read()!=out: sys.exit('FAIL: ref-rites.html is out of date. Run python3 tools/rites.py and commit it.')
else: open(P,'w').write(out)
