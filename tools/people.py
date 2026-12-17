"""The people directory: people in src/data/X.json and the page src/pages/reference/ref-people.html.

    python3 tools/people.py          # add the people below, the relations, and rebuild the page
    python3 tools/people.py --check  # fail if the page or the data is out of date (used by tests/build_check.sh)

X.json "people" holds every person (name, dates, summary, image, main episode, the episodes they appear in, roles,
tradition). This script
  1. adds or updates the people in ADD (each with the words that find them in the episodes; their "ep" list is the
     episodes whose text names them),
  2. writes the relations in REL into each person's "rel": {"t": [learned from], "s": [succeeded], "o": [in conflict
     with]}. The reverse relations (taught, succeeded by) are worked out in the app,
  3. rebuilds ref-people.html from the data, in alphabetical order, with the relations on each card.
Every id in REL must exist and every main episode must exist, or the script stops.
"""
import glob, html, json, os, re, sys, unicodedata

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
XP = os.path.join(ROOT, 'src', 'data', 'X.json')
IMGP = os.path.join(ROOT, 'src', 'data', 'IMG.json')
PAGE = os.path.join(ROOT, 'src', 'pages', 'reference', 'ref-people.html')

def P(name, d, summ, link, b, dd, roles, trad, find, img='', only=None, ep=None, wk=None):
    return dict(name=name, d=d, sum=summ, img=img, link=link, b=b, dd=dd, roles=roles.split(), trad=trad, _find=find, _only=only, _ep=ep, **({'wk': wk} if wk else {}))

JR, EC, CA, OR, PR = 'Jewish & Roman world', 'Early Church', 'Catholic', 'Orthodox', 'Protestant'
ADD = {
 # Season I: the world before Christianity
 'p-alexander-the-great': P('Alexander the Great', '356–323 BC · King of Macedon', 'His conquests spread the Greek language and culture across the East, the world in which the New Testament was written.', 'i-3', -356, -323, 'ruler', JR, ['Alexander the Great']),
 'p-pompey': P('Pompey', '106–48 BC · Roman general', 'Took Jerusalem in 63 BC and brought Judea under Roman power.', 'i-3', -106, -48, 'ruler', JR, ['Pompey']),
 'p-augustus': P('Augustus', '63 BC – AD 14 · First Roman emperor', 'Ruled the empire into which Jesus was born; Luke sets the birth of Jesus in his census.', 'i-5', -63, 14, 'ruler', JR, ['Augustus'], only=['i-']),
 'p-quirinius': P('Quirinius', 'd. AD 21 · Roman governor of Syria', 'His census of AD 6 is the best-known problem in dating the birth of Jesus.', 'i-6', None, 21, 'ruler', JR, ['Quirinius']),
 'p-mattathias': P('Mattathias', 'd. 166 BC · Priest of Modein', 'Began the Maccabean revolt against Antiochus IV; father of Judas Maccabeus.', 'i-3', None, -166, 'other', JR, ['Mattathias']),
 'p-david': P('David', 'c. 1000 BC · King of Israel', 'The shepherd-king of Israel’s memory; the Messiah was expected as his son.', 'i-1', None, None, 'ruler', JR, ['David'], only=['i-1']),
 'p-solomon': P('Solomon', '10th century BC · King of Israel', 'Built the First Temple in Jerusalem, according to the biblical account.', 'i-1', None, None, 'ruler', JR, ['Solomon'], only=['i-']),
 'p-ezra': P('Ezra', '5th century BC · Priest and scribe', 'Remembered for renewing the Law in Jerusalem after the exile.', 'i-2', None, None, 'other', JR, ['Ezra']),
 # Season II: Jesus and the apostolic age
 'p-mary-mother-of-jesus': P('Mary, mother of Jesus', '1st century · Mother of Jesus', 'Honoured as Theotokos, “God-bearer”, a title upheld at Ephesus in 431; the doctrines about her divide and unite the churches.', 'p4-f', None, None, 'other', EC, [], img='i37ce4c8f8', ep=['iv-11', 'vi-3', 'ix-6', 'p4-e', 'p4-f', 'p4-g']),
 'p-stephen-protomartyr': P('Stephen', 'd. c. 34 · Deacon, first martyr', 'Stoned in Jerusalem; the persecution after his death carried the gospel beyond Judea.', 'ii-4', None, 34, 'martyr', EC, [], ep=['ii-4']),
 'p-barnabas': P('Barnabas', '1st century · Apostle', 'Brought Paul to Antioch and travelled with him on the first mission journey.', 'ii-4', None, None, 'missionary', EC, ['Barnabas']),
 'p-luke-the-evangelist': P('Luke the Evangelist', '1st century · Evangelist', 'Traditional author of the Gospel of Luke and the Acts of the Apostles.', 'ii-9', None, None, 'theologian', EC, [], ep=['i-6', 'ii-1', 'ii-4', 'ii-9']),
 'p-mark-the-evangelist': P('Mark the Evangelist', '1st century · Evangelist', 'Traditional author of the earliest Gospel; claimed by the church of Alexandria as its founder.', 'ii-1', None, None, 'theologian', EC, [], img='i5fc7c1b9f', ep=['ii-1', 'ii-2', 'ix-4']),
 'p-titus-emperor': P('Titus', '39–81 · Roman general, emperor 79–81', 'Captured Jerusalem and destroyed its Temple in AD 70.', 'ii-7', 39, 81, 'ruler', JR, ['Titus'], img='ib9160e494', only=['ii-7', 'ii-8']),
 'p-herod-agrippa-i': P('Herod Agrippa I', 'c. 11 BC – AD 44 · King of Judea 41–44', 'Executed James son of Zebedee and imprisoned Peter (Acts 12).', 'ii-6', -11, 44, 'ruler', JR, ['Agrippa']),
 'p-simon-bar-kokhba': P('Simon bar Kokhba', 'd. 135 · Leader of the second Jewish revolt', 'His revolt (132–135) ended with Jerusalem refounded as a pagan colony, closed to Jews.', 'ii-7', None, 135, 'ruler', JR, ['Bar Kokhba'], img='ia3dfb328f'),
 'p-tacitus': P('Tacitus', 'c. 56 – c. 120 · Roman historian', 'His Annals describe Nero’s persecution and name “Christus”, executed under Pilate.', 'ii-1', 56, 120, 'other', JR, ['Tacitus'], img='id3ef5208e'),
 'p-papias': P('Papias of Hierapolis', 'c. 60 – c. 130 · Bishop of Hierapolis', 'The earliest witness to traditions about how Mark and Matthew wrote their Gospels.', 'ii-1', 60, 130, 'bishop', EC, ['Papias']),
 'p-melito-of-sardis': P('Melito of Sardis', 'd. c. 180 · Bishop of Sardis', 'His Easter homily, On the Pascha, is one of the oldest Christian sermons.', 'ii-7', None, 180, 'bishop theologian', EC, ['Melito']),
 'p-thomas-the-apostle': P('Thomas the Apostle', '1st century · Apostle', 'Honoured by the St Thomas Christians of India as the founder of their church.', 'xiii-7', None, None, 'missionary', EC, ['Thomas the Apostle', 'apostle Thomas', 'St Thomas', 'Saint Thomas', 'Thomas Christians']),
 # Season III: the Church before Constantine
 'p-tatian': P('Tatian', 'c. 120 – c. 180 · Apologist', 'Pupil of Justin; made the Diatessaron, a single harmony of the four Gospels read in Syriac churches for centuries.', 'iii-3', 120, 180, 'theologian', EC, ['Tatian']),
 'p-bardaisan': P('Bardaisan', '154–222 · Philosopher of Edessa', 'A Christian thinker at the court of Edessa who wrote in Syriac; later counted a heretic.', 'iii-10', 154, 222, 'theologian', EC, ['Bardaisan']),
 'p-abgar-v': P('Abgar V of Edessa', '1st century · King of Edessa', 'Legend says he wrote to Jesus; the story was told to explain how early Edessa became Christian.', 'iii-10', None, None, 'ruler', EC, ['Abgar'], img='i15ec50986'),
 'p-ephrem-the-syrian': P('Ephrem the Syrian', 'c. 306–373 · Deacon, poet and theologian', 'The greatest poet of Syriac Christianity: hymns, homilies and commentaries from Nisibis and Edessa.', 'iii-10', 306, 373, 'theologian', EC, ['Ephrem']),
 'p-aphrahat': P('Aphrahat', 'c. 270 – c. 345 · “The Persian Sage”', 'The earliest Syriac Father whose works survive: twenty-three Demonstrations, written inside the Persian Empire.', 'iii-9', 270, 345, 'theologian monk', EC, ['Aphrahat']),
 'p-sabellius': P('Sabellius', 'fl. c. 215 · Teacher in Rome', 'Taught that Father, Son and Spirit are three modes of one God; condemned as a modalist.', 'iii-7', 215, None, 'theologian heretic', EC, ['Sabellius']),
 'p-praxeas': P('Praxeas', 'fl. c. 200 · Teacher in Rome', 'Known only from Tertullian’s reply: “he put to flight the Paraclete and crucified the Father.”', 'iii-7', 200, None, 'theologian heretic', EC, ['Praxeas']),
 'p-callistus-i': P('Callistus I', 'd. 222 · Bishop of Rome c. 217–222', 'A former slave; Hippolytus attacked his leniency and his theology.', 'iii-7', None, 222, 'pope', EC, ['Callistus']),
 'p-celsus': P('Celsus', 'fl. c. 175 · Philosopher', 'Wrote the first known full attack on Christianity, preserved in Origen’s reply.', 'iii-6', 175, None, 'other', JR, ['Celsus']),
 'p-mani': P('Mani', '216–274 · Founder of Manichaeism', 'Prophet of a dualist religion born in Persia; Augustine followed it for nine years.', 'iii-10', 216, 274, 'other', JR, ['Mani']),
 'p-diocletian': P('Diocletian', 'c. 244–311 · Emperor 284–305', 'Reorganised the empire under four rulers and began the Great Persecution in 303.', 'iv-1', 244, 311, 'ruler', JR, ['Diocletian'], img='ib55df67f1'),
 # Season IV: the imperial Church
 'p-constantius-ii': P('Constantius II', '317–361 · Emperor 337–361', 'Son of Constantine; pressed the bishops toward a non-Nicene creed and exiled Athanasius.', 'iv-7', 317, 361, 'ruler', JR, ['Constantius']),
 'p-julian-the-apostate': P('Julian “the Apostate”', '331–363 · Emperor 361–363', 'The last pagan emperor; tried to restore the old cults and to weaken the Church.', 'iv-8', 331, 363, 'ruler', JR, ['Julian the Apostate', 'Emperor Julian', 'Julian (']),
 'p-valens': P('Valens', '328–378 · Eastern emperor 364–378', 'Backed the anti-Nicene party; killed by the Goths at Adrianople.', 'iv-9', 328, 378, 'ruler', JR, ['Valens']),
 'p-gratian-emperor': P('Gratian', '359–383 · Western emperor 367–383', 'Gave up the pagan title of pontifex maximus and joined Theodosius in favouring the Nicene faith.', 'iv-9', 359, 383, 'ruler', JR, ['Gratian'], img='ia53119c65', only=['iv-']),
 'p-ambrose-of-milan': P('Ambrose of Milan', 'c. 339–397 · Bishop of Milan', 'Baptised Augustine and made the emperor Theodosius do public penance.', 'iv-9', 339, 397, 'bishop theologian', EC, ['Ambrose']),
 'p-jerome': P('Jerome', 'c. 347–420 · Scholar and translator', 'Translated the Old Testament into Latin from the Hebrew; his work became the core of the Vulgate.', 'p4-k', 347, 420, 'theologian monk', EC, ['Jerome']),
 'p-john-chrysostom': P('John Chrysostom', 'c. 347–407 · Archbishop of Constantinople', 'The greatest preacher of the Greek Church; exiled after clashing with the court.', 'vii-3', 347, 407, 'bishop theologian', EC, ['Chrysostom']),
 'p-hilary-of-poitiers': P('Hilary of Poitiers', 'c. 310 – c. 367 · Bishop of Poitiers', 'Defended the Nicene faith in Gaul and wrote On the Trinity in exile.', 'iv-7', 310, 367, 'bishop theologian', EC, ['Hilary']),
 'p-martin-of-tours': P('Martin of Tours', 'c. 316–397 · Bishop of Tours', 'A soldier who became a monk and bishop; founded the first monasteries in Gaul.', 'iv-10', 316, 397, 'bishop monk', EC, ['Martin of Tours']),
 'p-donatus': P('Donatus', 'd. c. 355 · Bishop of Carthage', 'Led the North African church that would not accept bishops who had handed over the Scriptures in persecution.', 'iv-4', None, 355, 'bishop', EC, ['Donatus']),
 'p-macrina-the-younger': P('Macrina the Younger', 'c. 327–379 · Ascetic', 'Sister of Basil and Gregory of Nyssa; led a community of women and shaped her brothers’ monastic ideals.', 'iv-8', 327, 379, 'monk', EC, ['Macrina']),
 'p-theodosius-ii': P('Theodosius II', '401–450 · Eastern emperor 408–450', 'Called the Council of Ephesus (431) and upheld the council of 449 that Leo called a “robbery”.', 'iv-12', 401, 450, 'ruler', JR, ['Theodosius II']),
 'p-john-cassian': P('John Cassian', 'c. 360 – c. 435 · Monk', 'Brought the teaching of the Egyptian desert to Gaul; Benedict told his monks to read him.', 'iv-10', 360, 435, 'monk theologian', EC, ['Cassian']),
 'p-evagrius-ponticus': P('Evagrius Ponticus', '345–399 · Monk and writer', 'Desert teacher of prayer and of the eight evil thoughts, the source of the seven deadly sins.', 'iv-10', 345, 399, 'monk theologian', EC, ['Evagrius']),
 # Season V and XIII: the churches of the East
 'p-gregory-the-illuminator': P('Gregory the Illuminator', 'c. 257 – c. 331 · Apostle of Armenia', 'Baptised King Tiridates III, making Armenia the first kingdom to adopt Christianity.', 'iii-10', 257, 331, 'missionary bishop', EC, ['Gregory the Illuminator']),
 'p-frumentius': P('Frumentius', 'd. c. 383 · First bishop of Aksum', 'A Syrian captive who brought Christianity to the Ethiopian court; Athanasius consecrated him.', 'xiii-4', None, 383, 'missionary bishop', EC, ['Frumentius']),
 'p-ezana': P('Ezana', '4th century · King of Aksum', 'The first Christian king of Ethiopia: on his coins the cross replaces the crescent.', 'xiii-4', None, None, 'ruler', EC, ['Ezana']),
 'p-mesrop-mashtots': P('Mesrop Mashtots', 'c. 362–440 · Monk and scholar', 'Invented the Armenian alphabet and began the translation of the Bible into Armenian.', 'xiii-4', 362, 440, 'monk', EC, ['Mesrop']),
 'p-nino-of-georgia': P('Nino of Georgia', '4th century · “Equal to the apostles”', 'A woman whose witness converted the royal house of Kartli, in Georgia.', 'xiii-4', None, None, 'missionary', EC, ['Nino']),
 'p-olga-of-kiev': P('Olga of Kiev', 'c. 890–969 · Princess of Kiev', 'Baptised in Constantinople; grandmother of Vladimir, who made Rus’ Christian.', 'xiii-2', 890, 969, 'ruler', OR, ['Olga']),
 'p-sergius-of-radonezh': P('Sergius of Radonezh', 'c. 1314–1392 · Monk', 'Founded the Trinity Lavra near Moscow; the father of Russian monastic life.', 'xiii-2', 1314, 1392, 'monk', OR, ['Sergius of Radonezh'], img='i8ae62eaaa'),
 'p-cyril-lucaris': P('Cyril Lucaris', '1572–1638 · Patriarch of Constantinople', 'His confession leaning toward Calvinism was condemned by Orthodox synods after his death.', 'xiii-3', 1572, 1638, 'bishop theologian', OR, ['Lucaris']),
 'p-sharbel-makhlouf': P('Sharbel Makhlouf', '1828–1898 · Maronite monk', 'Hermit of Annaya in Lebanon, canonised in 1977.', 'xiii-5', 1828, 1898, 'monk', CA, ['Sharbel', 'Charbel']),
 'p-rafqa': P('Rafqa (Rebecca) al-Rayes', '1832–1914 · Maronite nun', 'Lebanese nun who bore years of blindness and pain; canonised in 2001.', 'xiii-5', 1832, 1914, 'monk', CA, ['Rafqa']),
 # Seasons VI–IX: councils, popes and emperors
 'p-gelasius-i': P('Gelasius I', 'd. 496 · Bishop of Rome 492–496', 'His letter on the “two powers”, priestly and royal, framed medieval thought on Church and state.', 'vii-4', None, 496, 'pope', EC, ['Gelasius'], img='ic753eca5e'),
 'p-hormisdas': P('Hormisdas', 'd. 523 · Bishop of Rome 514–523', 'His formula ended the Acacian schism with Constantinople in 519.', 'vii-4', None, 523, 'pope', EC, ['Hormisdas']),
 'p-agatho': P('Agatho', 'd. 681 · Bishop of Rome 678–681', 'His letter to the Sixth Council (680–681) shaped its teaching on the two wills of Christ.', 'vi-6', None, 681, 'pope', EC, ['Agatho']),
 'p-constantine-v': P('Constantine V', '718–775 · Emperor 741–775', 'The most determined of the iconoclast emperors; called the Council of Hieria in 754.', 'viii-3', 718, 775, 'ruler', EC, ['Constantine V']),
 'p-tarasius': P('Tarasius', 'd. 806 · Patriarch of Constantinople 784–806', 'Presided at the Second Council of Nicaea (787), which restored the icons.', 'vi-7', None, 806, 'bishop', EC, ['Tarasius']),
 'p-theodore-the-studite': P('Theodore the Studite', '759–826 · Abbot of Stoudios', 'Defender of the icons and reformer of Byzantine monastic life.', 'viii-3', 759, 826, 'monk theologian', EC, ['Theodore the Studite']),
 'p-pepin-the-short': P('Pepin the Short', 'c. 714–768 · King of the Franks', 'His gift of lands in Italy to the pope began the Papal States.', 'viii-2', 714, 768, 'ruler', CA, ['Pepin']),
 'p-henry-iv-emperor': P('Henry IV', '1050–1106 · King of Germany and emperor', 'Stood barefoot in the snow at Canossa (1077) in his struggle with Gregory VII.', 'x-1', 1050, 1106, 'ruler', CA, ['Henry IV'], img='i7b68de777', only=['x-']),
 'p-urban-ii': P('Urban II', 'c. 1035–1099 · Pope 1088–1099', 'Preached the First Crusade at Clermont in 1095.', 'ix-3', 1035, 1099, 'pope', CA, ['Urban II']),
 'p-alexios-i-komnenos': P('Alexios I Komnenos', '1057–1118 · Byzantine emperor 1081–1118', 'His appeal for help against the Turks set off the First Crusade.', 'ix-3', 1057, 1118, 'ruler', OR, ['Alexios']),
 'p-michael-viii-palaiologos': P('Michael VIII Palaiologos', '1224–1282 · Byzantine emperor 1259–1282', 'Retook Constantinople in 1261 and accepted union with Rome at Lyon in 1274.', 'ix-4', 1224, 1282, 'ruler', OR, ['Michael VIII']),
 'p-gennadios-scholarios': P('Gennadios Scholarios', 'c. 1400 – c. 1473 · Patriarch of Constantinople', 'Opposed the union of Florence and became the first patriarch under the Ottomans.', 'xiii-3', 1400, 1473, 'bishop theologian', OR, ['Gennadios', 'Scholarios'], img='i1b3a08af4'),
 # Season X: the medieval West
 'p-benedict-of-nursia': P('Benedict of Nursia', 'c. 480 – c. 547 · Monk', 'His Rule became the pattern of monastic life in the West.', 'x-2', 480, 547, 'monk', CA, ['Benedict of Nursia', 'Rule of Benedict', 'Rule of St Benedict', 'Rule of Saint Benedict'], img='ic9bdfaaf4'),
 'p-peter-abelard': P('Peter Abelard', '1079–1142 · Philosopher and theologian', 'Master of the Paris schools; his Sic et non set conflicting authorities side by side.', 'x-3', 1079, 1142, 'theologian', CA, ['Abelard']),
 'p-peter-lombard': P('Peter Lombard', 'c. 1096–1160 · Bishop of Paris', 'His Sentences was the standard textbook of theology for three centuries.', 'x-3', 1096, 1160, 'bishop theologian', CA, ['Lombard']),
 'p-gratian-canonist': P('Gratian', 'fl. c. 1140 · Canon lawyer', 'His Decretum brought the Church’s law into one book for the schools of Bologna.', 'x-5', 1140, None, 'theologian', CA, ['Gratian'], only=['x-']),
 'p-hildegard-of-bingen': P('Hildegard of Bingen', '1098–1179 · Abbess and visionary', 'Abbess, composer and writer of visions, letters and works on nature.', 'x-2', 1098, 1179, 'monk', CA, ['Hildegard'], img='iba4c1d0df'),
 'p-clare-of-assisi': P('Clare of Assisi', '1194–1253 · Founder of the Poor Clares', 'Follower of Francis; wrote the first rule for women by a woman.', 'x-2', 1194, 1253, 'monk', CA, ['Clare']),
 'p-bonaventure': P('Bonaventure', '1221–1274 · Franciscan theologian', 'Minister general of the Franciscans and master of theology at Paris.', 'x-3', 1221, 1274, 'theologian monk', CA, ['Bonaventure']),
 'p-william-of-ockham': P('William of Ockham', 'c. 1287–1347 · Franciscan philosopher', 'Logician of the “razor” who attacked the claims of the Avignon popes.', 'x-3', 1287, 1347, 'theologian monk', CA, ['Ockham']),
 'p-catherine-of-siena': P('Catherine of Siena', '1347–1380 · Mystic', 'Urged the pope to return from Avignon to Rome.', 'x-6', 1347, 1380, 'monk', CA, ['Catherine of Siena']),
 'p-julian-of-norwich': P('Julian of Norwich', 'c. 1343 – after 1416 · Anchoress', 'Her Revelations of Divine Love is the earliest surviving book in English known to be by a woman.', 'x-2', 1343, 1416, 'monk', CA, ['Julian of Norwich']),
 'p-urban-vi': P('Urban VI', 'c. 1318–1389 · Pope 1378–1389', 'His election, and the rival election that followed it, began the Great Western Schism.', 'x-6', 1318, 1389, 'pope', CA, ['Urban VI']),
 # Season XI: the Reformations
 'p-johann-tetzel': P('Johann Tetzel', 'c. 1465–1519 · Dominican preacher', 'His preaching of the indulgence provoked Luther’s Ninety-five Theses.', 'xi-1', 1465, 1519, 'monk', CA, ['Tetzel'], img='i2c0e97750'),
 'p-leo-x': P('Leo X', '1475–1521 · Pope 1513–1521', 'Condemned Luther in 1520 and excommunicated him in 1521.', 'xi-1', 1475, 1521, 'pope', CA, ['Leo X']),
 'p-charles-v': P('Charles V', '1500–1558 · Holy Roman Emperor 1519–1556', 'Heard Luther at Worms and fought the Protestant princes.', 'xi-1', 1500, 1558, 'ruler', CA, ['Charles V']),
 'p-heinrich-bullinger': P('Heinrich Bullinger', '1504–1575 · Reformer of Zurich', 'Zwingli’s successor and author of the Second Helvetic Confession.', 'xi-3', 1504, 1575, 'reformer', PR, ['Bullinger']),
 'p-conrad-grebel': P('Conrad Grebel', 'c. 1498–1526 · Anabaptist leader', 'Performed the first adult rebaptism at Zurich in January 1525.', 'xi-4', 1498, 1526, 'reformer', PR, ['Grebel']),
 'p-thomas-muntzer': P('Thomas Müntzer', 'c. 1489–1525 · Radical reformer', 'Preacher of the Peasants’ War, executed in 1525.', 'xi-4', 1489, 1525, 'reformer', PR, ['Müntzer']),
 'p-john-knox': P('John Knox', 'c. 1514–1572 · Scottish reformer', 'Led the Reformed church of Scotland after years with Calvin in Geneva.', 'xi-3', 1514, 1572, 'reformer', PR, ['Knox']),
 'p-jacobus-arminius': P('Jacobus Arminius', '1560–1609 · Dutch theologian', 'His challenge to the Reformed doctrine of predestination led to the Synod of Dort.', 'xi-3', 1560, 1609, 'theologian', PR, ['Arminius']),
 'p-william-tyndale': P('William Tyndale', 'c. 1494–1536 · Translator', 'Translated the New Testament from Greek into English; burned near Brussels.', 'xi-5', 1494, 1536, 'reformer martyr', PR, ['Tyndale']),
 'p-thomas-more': P('Thomas More', '1478–1535 · Lord Chancellor of England', 'Executed for refusing to accept Henry VIII as head of the Church.', 'xi-5', 1478, 1535, 'martyr', CA, ['Thomas More']),
 'p-elizabeth-i': P('Elizabeth I', '1533–1603 · Queen of England 1558–1603', 'Her settlement of 1559 fixed the shape of the Church of England.', 'xi-5', 1533, 1603, 'ruler', PR, ['Elizabeth'], img='iafcb5542d', only=['xi-']),
 # Season XII: the Catholic Reformation
 'p-paul-iii': P('Paul III', '1468–1549 · Pope 1534–1549', 'Approved the Jesuits and opened the Council of Trent.', 'xii-1', 1468, 1549, 'pope', CA, ['Paul III'], img='id4916dc53'),
 'p-pius-v': P('Pius V', '1504–1572 · Pope 1566–1572', 'Published the reformed Missal, Breviary and Catechism that carried out Trent.', 'xii-1', 1504, 1572, 'pope', CA, ['Pius V']),
 'p-charles-borromeo': P('Charles Borromeo', '1538–1584 · Archbishop of Milan', 'The model of the reforming bishop after Trent.', 'xii-1', 1538, 1584, 'bishop', CA, ['Borromeo']),
 'p-francis-xavier': P('Francis Xavier', '1506–1552 · Jesuit missionary', 'Founding companion of the Jesuits; missionary in India, the East Indies and Japan.', 'xii-4', 1506, 1552, 'missionary', CA, ['Xavier'], img='idba0ba6a8'),
 'p-philip-neri': P('Philip Neri', '1515–1595 · Founder of the Oratory', 'The cheerful “apostle of Rome”, priest to a city in renewal.', 'xii-2', 1515, 1595, 'monk', CA, ['Philip Neri']),
 'p-francis-de-sales': P('Francis de Sales', '1567–1622 · Bishop of Geneva', 'Spiritual writer of the Introduction to the Devout Life.', 'xii-2', 1567, 1622, 'bishop theologian', CA, ['Francis de Sales']),
 'p-robert-bellarmine': P('Robert Bellarmine', '1542–1621 · Jesuit cardinal', 'The leading Catholic controversialist; took part in the first Galileo affair.', 'xii-2', 1542, 1621, 'theologian', CA, ['Bellarmine']),
 # Season XIV: the modern world
 'p-baruch-spinoza': P('Baruch Spinoza', '1632–1677 · Philosopher', 'Pioneered the critical reading of the Bible as a historical book.', 'xiv-6', 1632, 1677, 'other', JR, ['Spinoza']),
 'p-philipp-jakob-spener': P('Philipp Jakob Spener', '1635–1705 · Lutheran pastor', 'Father of Pietism: his Pia desideria (1675) called for a religion of the heart.', 'xiv-3', 1635, 1705, 'theologian', PR, ['Spener']),
 'p-august-hermann-francke': P('August Hermann Francke', '1663–1727 · Pietist leader', 'Built the orphanage, schools and mission centre at Halle.', 'xiv-3', 1663, 1727, 'theologian', PR, ['Francke']),
 'p-nicolaus-zinzendorf': P('Nicolaus von Zinzendorf', '1700–1760 · Moravian leader', 'Sheltered the Moravian refugees at Herrnhut and sent missionaries across the world.', 'xiv-3', 1700, 1760, 'missionary', PR, ['Zinzendorf']),
 'p-jonathan-edwards': P('Jonathan Edwards', '1703–1758 · Theologian', 'Preacher and theologian of the Great Awakening in New England.', 'xiv-3', 1703, 1758, 'theologian', PR, ['Jonathan Edwards'], img='i4b9c28830'),
 'p-george-whitefield': P('George Whitefield', '1714–1770 · Evangelist', 'Open-air preacher of the Awakening on both sides of the Atlantic.', 'xiv-3', 1714, 1770, 'missionary', PR, ['Whitefield'], img='i8fbab03b5'),
 'p-charles-wesley': P('Charles Wesley', '1707–1788 · Hymn writer', 'Brother of John Wesley; wrote some six thousand hymns.', 'xiv-3', 1707, 1788, 'other', PR, ['Charles Wesley']),
 'p-voltaire': P('Voltaire', '1694–1778 · Writer', 'The Enlightenment’s sharpest critic of the churches.', 'xiv-2', 1694, 1778, 'other', JR, ['Voltaire'], img='ibf42571c2'),
 'p-immanuel-kant': P('Immanuel Kant', '1724–1804 · Philosopher', 'Set religion “within the bounds of reason alone”.', 'xiv-2', 1724, 1804, 'other', PR, ['Kant']),
 'p-william-carey': P('William Carey', '1761–1834 · Baptist missionary', 'Pioneer of the modern Protestant mission, in India.', 'xiv-4', 1761, 1834, 'missionary', PR, ['William Carey']),
 'p-david-livingstone': P('David Livingstone', '1813–1873 · Missionary and explorer', 'Scottish missionary in Africa and campaigner against the slave trade.', 'xiv-4', 1813, 1873, 'missionary', PR, ['Livingstone'], img='if271f7563'),
 'p-leo-xiii': P('Leo XIII', '1810–1903 · Pope 1878–1903', 'His Rerum novarum (1891) began modern Catholic social teaching.', 'xiv-7', 1810, 1903, 'pope', CA, ['Leo XIII']),
 'p-pius-x': P('Pius X', '1835–1914 · Pope 1903–1914', 'Condemned Modernism in 1907 and encouraged frequent communion.', 'xiv-6', 1835, 1914, 'pope', CA, ['Pius X']),
 # Season XV: the twentieth and twenty-first centuries
 'p-benedict-xv': P('Benedict XV', '1854–1922 · Pope 1914–1922', 'Pleaded for peace through the First World War.', 'xv-1', 1854, 1922, 'pope', CA, ['Benedict XV']),
 'p-tikhon-of-moscow': P('Tikhon of Moscow', '1865–1925 · Patriarch of Moscow 1917–1925', 'The first patriarch since Peter the Great; led the Russian Church into Soviet persecution.', 'xv-2', 1865, 1925, 'bishop', OR, ['Tikhon']),
 'p-charles-parham': P('Charles Parham', '1873–1929 · Holiness preacher', 'Taught that speaking in tongues is the sign of baptism in the Spirit.', 'xv-3', 1873, 1929, 'other', PR, ['Parham']),
 'p-billy-graham': P('Billy Graham', '1918–2018 · Evangelist', 'American evangelist who preached to more people in person than anyone before him.', 'xv-3', 1918, 2018, 'missionary', PR, ['Billy Graham']),
 'p-benedict-xvi': P('Benedict XVI', '1927–2022 · Pope 2005–2013', 'Theologian pope; the first to resign since the Middle Ages.', 'xv-5', 1927, 2022, 'pope theologian', CA, ['Benedict XVI']),
 'p-kirill-of-moscow': P('Kirill of Moscow', 'b. 1946 · Patriarch of Moscow from 2009', 'His support for the war against Ukraine divided world Orthodoxy.', 'xv-2', 1946, None, 'bishop', OR, ['Kirill']),
}

# The Fathers of the Church: Apostolic, Greek, Latin, Syriac, Coptic, Armenian, Ethiopian and the desert. Dates and works as
# in the Oxford Dictionary of the Christian Church and Quasten's Patrology; feast days are in src/data/SAINTS.json.
OO = 'Oriental Orthodox'
ADD.update({
 # the Apostolic Fathers and the apologists
 'p-hermas': P('Hermas', 'fl. c. 140 · Author of The Shepherd', 'A Roman Christian whose visions on repentance after baptism were read in some churches almost as Scripture; the Muratorian fragment calls him a brother of Pope Pius I.', 'iii-1', None, None, 'theologian', EC, ['Hermas'], wk=['The Shepherd: Visions, Mandates and Similitudes']),
 'p-quadratus': P('Quadratus of Athens', 'fl. c. 125 · Apologist', 'Wrote the first known defence of the faith, presented to Hadrian; one sentence survives in Eusebius.', 'iii-3', None, None, 'theologian', EC, ['Quadratus'], wk=['Apology to Hadrian (a fragment in Eusebius)']),
 'p-aristides': P('Aristides of Athens', 'fl. c. 125–140 · Philosopher and apologist', 'His Apology contrasts the beliefs of barbarians, Greeks and Jews with the life of the Christians; it was rediscovered in Syriac in 1889.', 'iii-3', None, None, 'theologian', EC, ['Aristides'], wk=['Apology']),
 'p-athenagoras-of-athens': P('Athenagoras of Athens', 'fl. c. 177 · Philosopher and apologist', 'Answered the charges of atheism, cannibalism and incest in a plea addressed to Marcus Aurelius and Commodus.', 'iii-3', None, None, 'theologian', EC, ['Athenagoras of Athens'], wk=['A Plea for the Christians', 'On the Resurrection of the Dead']),
 'p-theophilus-of-antioch': P('Theophilus of Antioch', 'd. c. 185 · Bishop of Antioch', 'The first writer known to call God a Trinity (trias), in his three books to a pagan friend.', 'iii-3', None, 185, 'bishop theologian', EC, ['Theophilus of Antioch'], wk=['To Autolycus']),
 'p-hegesippus': P('Hegesippus', 'c. 110 – c. 180 · Chronicler', 'Travelled to Rome and drew up a list of its bishops to show the apostolic teaching handed on; his memoirs survive in Eusebius.', 'iii-5', 110, 180, 'theologian', EC, ['Hegesippus'], wk=['Memoirs (fragments in Eusebius)']),
 'p-minucius-felix': P('Minucius Felix', 'fl. c. 200 · Roman lawyer and apologist', 'His Octavius, a dialogue at Ostia between a Christian and a pagan, is the earliest Christian work in Latin prose by a Roman.', 'iii-3', None, None, 'theologian', EC, ['Minucius Felix'], wk=['Octavius']),
 'p-julius-africanus': P('Julius Africanus', 'c. 160 – c. 240 · Christian chronographer', 'Wrote the first Christian world chronicle and a letter to Origen doubting the story of Susanna.', 'iii-6', 160, 240, 'theologian', EC, ['Julius Africanus'], wk=['Chronographiai', 'Letter to Origen', 'Letter to Aristides']),
 # the third century
 'p-dionysius-of-alexandria': P('Dionysius of Alexandria', 'c. 200–265 · Bishop of Alexandria from 248', 'Origen’s pupil, “the Great”: he survived the persecutions of Decius and Valerian, and argued on style that John did not write Revelation.', 'iii-6', 200, 265, 'bishop theologian', EC, ['Dionysius of Alexandria'], wk=['On Promises', 'Letters (in Eusebius)']),
 'p-gregory-thaumaturgus': P('Gregory Thaumaturgus', 'c. 213 – c. 270 · Bishop of Neocaesarea', 'Origen’s pupil and the apostle of Pontus, “the Wonderworker”; the Cappadocians learned the faith from his disciples.', 'iii-6', 213, 270, 'bishop missionary', EC, ['Gregory Thaumaturgus', 'Gregory the Wonderworker'], wk=['Address of Thanksgiving to Origen', 'Exposition of the Faith', 'Canonical Letter', 'Metaphrase of Ecclesiastes']),
 'p-methodius-of-olympus': P('Methodius of Olympus', 'd. c. 311 · Bishop and martyr', 'Answered Origen on the resurrection of the body; his Symposium imitates Plato in praise of virginity.', 'iii-6', None, 311, 'bishop martyr theologian', EC, ['Methodius of Olympus'], wk=['Symposium (The Banquet of the Ten Virgins)', 'On the Resurrection', 'On Free Will']),
 'p-victorinus-of-pettau': P('Victorinus of Pettau', 'd. 304 · Bishop of Poetovio and martyr', 'The earliest Latin commentator on Scripture whose work survives; killed in the Great Persecution.', 'iv-1', None, 304, 'bishop martyr', EC, ['Victorinus of Pettau', 'Victorinus of Poetovio'], wk=['Commentary on the Apocalypse', 'On the Making of the World']),
 'p-peter-of-alexandria': P('Peter of Alexandria', 'd. 311 · Bishop of Alexandria from 300', 'Set the terms for readmitting the lapsed, and was beheaded at the end of the Great Persecution: “the seal of the martyrs”.', 'iv-1', None, 311, 'bishop martyr', EC, ['Peter of Alexandria'], wk=['Canonical Letter (on the lapsed)']),
 'p-arnobius-of-sicca': P('Arnobius of Sicca', 'd. c. 330 · Rhetor and apologist', 'A North African teacher of Lactantius who wrote seven books against the pagans soon after his conversion.', 'iv-1', None, 330, 'theologian', EC, ['Arnobius'], wk=['Against the Pagans']),
 # the fourth and fifth centuries: the Greek East
 'p-cyril-of-jerusalem': P('Cyril of Jerusalem', 'c. 313–386 · Bishop of Jerusalem from c. 350', 'His lectures to those preparing for baptism describe the faith and rites of the Holy City; exiled three times, he was at Constantinople in 381. A Doctor of the Church.', 'iv-7', 313, 386, 'bishop theologian', EC, ['Cyril of Jerusalem'], wk=['Catechetical Lectures', 'Mystagogical Catecheses (attribution debated)', 'Letter to Constantius']),
 'p-jacob-of-nisibis': P('Jacob of Nisibis', 'd. 338 · Bishop of Nisibis', 'Bishop at Nicaea in 325, teacher of Ephrem, and remembered for the defence of Nisibis against the Persians.', 'iii-10', None, 338, 'bishop', EC, ['Jacob of Nisibis']),
 'p-eustathius-of-antioch': P('Eustathius of Antioch', 'd. before 337 · Bishop of Antioch', 'A leader of the anti-Arian side at Nicaea, deposed about 327; his loyal followers kept a separate church in Antioch for decades.', 'iv-7', None, 337, 'bishop theologian', EC, ['Eustathius of Antioch'], wk=['On the Witch of Endor, against Origen']),
 'p-didymus-the-blind': P('Didymus the Blind', 'c. 313–398 · Teacher at Alexandria', 'Blind from childhood, he taught Scripture in Alexandria for half a century; Jerome and Rufinus heard him. Condemned with Origen in 553.', 'iv-8', 313, 398, 'theologian', EC, ['Didymus'], wk=['On the Holy Spirit', 'Commentaries on Zechariah and Genesis (found at Tura, 1941)']),
 'p-serapion-of-thmuis': P('Serapion of Thmuis', 'd. after 362 · Bishop of Thmuis', 'Monk and friend of Antony and Athanasius; a prayer book of the Egyptian church bears his name.', 'iv-7', None, 362, 'bishop monk', EC, ['Serapion of Thmuis'], wk=['Euchologion (Sacramentary)', 'Against the Manichees']),
 'p-epiphanius-of-salamis': P('Epiphanius of Salamis', 'c. 315–403 · Bishop of Salamis in Cyprus', 'A Palestinian monk whose “medicine chest” catalogues eighty heresies; a fierce opponent of Origen’s followers.', 'iv-9', 315, 403, 'bishop theologian', EC, ['Epiphanius of Salamis', 'Epiphanius'], wk=['Panarion', 'Ancoratus', 'On Weights and Measures']),
 'p-amphilochius-of-iconium': P('Amphilochius of Iconium', 'c. 340 – after 394 · Bishop of Iconium', 'Cousin of Gregory of Nazianzus and friend of Basil, who wrote On the Holy Spirit for him.', 'iv-8', 340, 394, 'bishop theologian', EC, ['Amphilochius'], wk=['Iambics to Seleucus (with a list of the canon)', 'Synodical Letter on the Holy Spirit']),
 'p-diodore-of-tarsus': P('Diodore of Tarsus', 'd. c. 390 · Bishop of Tarsus', 'Head of the Antiochene school of plain-sense exegesis and teacher of Chrysostom and Theodore of Mopsuestia.', 'iv-9', None, 390, 'bishop theologian', EC, ['Diodore'], wk=['Commentary on the Psalms (in part)']),
 'p-isidore-of-pelusium': P('Isidore of Pelusium', 'd. c. 450 · Monk', 'An Egyptian ascetic whose two thousand letters advise bishops, emperors and monks, Cyril of Alexandria among them.', 'iv-11', None, 450, 'monk', EC, ['Isidore of Pelusium'], wk=['Letters']),
 'p-proclus-of-constantinople': P('Proclus of Constantinople', 'd. 446 · Archbishop of Constantinople 434–446', 'His sermon on the Theotokos, preached before Nestorius in 428 or 429, opened the controversy that led to Ephesus.', 'iv-11', None, 446, 'bishop theologian', EC, ['Proclus of Constantinople'], wk=['Homily on the Theotokos', 'Tome to the Armenians']),
 'p-diadochus-of-photice': P('Diadochus of Photice', 'c. 400 – c. 486 · Bishop of Photice in Epirus', 'His hundred chapters on spiritual knowledge teach the prayer of the name of Jesus; they open the Philokalia’s fifth-century writers.', 'iv-12', 400, 486, 'bishop monk', EC, ['Diadochus'], wk=['On Spiritual Knowledge and Discrimination (One Hundred Chapters)', 'Sermon on the Ascension']),
 'p-pseudo-dionysius': P('Dionysius the Areopagite (Pseudo-)', 'c. 500 · Syrian mystical theologian', 'An unknown writer under the name of Paul’s Athenian convert (Acts 17:34), whose hierarchies and “negative theology” shaped East and West alike.', 'v-2', None, None, 'theologian', EC, ['Pseudo-Dionysius', 'Dionysius the Areopagite'], wk=['The Divine Names', 'The Mystical Theology', 'The Celestial Hierarchy', 'The Ecclesiastical Hierarchy', 'Letters']),
 'p-romanos-the-melodist': P('Romanos the Melodist', 'c. 490 – c. 556 · Hymnographer', 'A deacon from Emesa at Constantinople, the master of the kontakion, the sung verse sermon; his Christmas hymn is still sung.', 'vi-5', 490, 556, 'other', EC, ['Romanos'], wk=['Kontakia (On the Nativity, On Judas, On the Second Coming)']),
 'p-leontius-of-byzantium': P('Leontius of Byzantium', 'c. 485 – c. 543 · Monk and theologian', 'Defended Chalcedon with the philosophy of his day: Christ’s human nature exists “in” the Word (enhypostatos).', 'vi-5', 485, 543, 'monk theologian', EC, ['Leontius of Byzantium'], wk=['Against the Nestorians and Eutychians']),
 'p-john-climacus': P('John Climacus', 'c. 579 – c. 649 · Abbot of Sinai', 'His Ladder of thirty steps to God is read in Orthodox monasteries every Lent; the fourth Sunday of Lent is his.', 'iv-10', 579, 649, 'monk', EC, ['Climacus', 'Ladder of Divine Ascent'], wk=['The Ladder of Divine Ascent', 'To the Shepherd']),
 'p-sophronius-of-jerusalem': P('Sophronius of Jerusalem', 'c. 560–638 · Patriarch of Jerusalem from 634', 'A monk who opposed the Monothelete compromise and handed Jerusalem to the Caliph Umar in 637 or 638.', 'vi-6', 560, 638, 'bishop monk theologian', EC, ['Sophronius'], wk=['Synodical Letter', 'Life of Mary of Egypt', 'Christmas sermon (634)']),
 'p-andrew-of-crete': P('Andrew of Crete', 'c. 660–740 · Archbishop of Gortyna in Crete', 'Wrote the Great Canon of repentance, sung in the first week of Great Lent and on Thursday of the fifth week.', 'viii-3', 660, 740, 'bishop', EC, ['Andrew of Crete'], wk=['The Great Canon', 'Homilies on the feasts of the Theotokos']),
 'p-germanus-of-constantinople': P('Germanus I of Constantinople', 'c. 650 – c. 733 · Patriarch 715–730', 'Resigned rather than accept Leo III’s ban on icons; his commentary explains the Divine Liturgy for centuries of Byzantines.', 'viii-3', 650, 733, 'bishop theologian', EC, ['Germanus'], wk=['Ecclesiastical History and Mystical Contemplation (on the Liturgy)', 'Homilies on the Theotokos']),
 'p-symeon-the-new-theologian': P('Symeon the New Theologian', '949–1022 · Abbot of St Mamas, Constantinople', 'Taught that the vision of God’s uncreated light is for every Christian, not only the saints of old.', 'ix-1', 949, 1022, 'monk theologian', OR, ['Symeon the New Theologian'], wk=['Hymns of Divine Love', 'Catecheses', 'Theological and Ethical Discourses']),
 'p-theophylact-of-ohrid': P('Theophylact of Ohrid', 'c. 1050 – after 1107 · Archbishop of Ohrid', 'A Byzantine scholar sent to the Bulgarians, whose clear commentaries on the New Testament are still read; he counselled moderation over the Filioque.', 'ix-3', 1050, 1107, 'bishop theologian', OR, ['Theophylact'], wk=['Commentaries on the Gospels, Acts and Epistles', 'On the Errors of the Latins']),
 'p-nicholas-cabasilas': P('Nicholas Cabasilas', 'c. 1322 – c. 1392 · Lay theologian', 'A Byzantine layman who wrote that the sacraments are the life of Christ in us; a saint of the Orthodox Church since 1983.', 'ix-4', 1322, 1392, 'theologian', OR, ['Cabasilas'], wk=['The Life in Christ', 'Commentary on the Divine Liturgy']),
 # the desert
 'p-paul-of-thebes': P('Paul of Thebes', 'd. c. 341 · Hermit', 'Jerome’s “first hermit”, said to have lived ninety years in the Egyptian desert; Antony buried him.', 'iv-10', None, 341, 'monk', EC, ['Paul of Thebes', 'Paul the First Hermit']),
 'p-macarius-of-egypt': P('Macarius of Egypt', 'c. 300–391 · Desert father of Scetis', 'Macarius the Great, a founder of the monks of Scetis (Wadi el-Natrun); fifty spiritual homilies were long read under his name.', 'iv-10', 300, 391, 'monk', EC, ['Macarius the Great', 'Macarius of Egypt']),
 'p-syncletica': P('Syncletica of Alexandria', 'c. 270 – c. 350 · Desert mother', 'Gave her wealth away and lived in a tomb outside Alexandria; her sayings stand beside the fathers’ in the Apophthegmata.', 'iv-10', 270, 350, 'monk', EC, ['Syncletica']),
 'p-hilarion': P('Hilarion', 'c. 291–371 · Hermit', 'Antony’s disciple who brought the monastic life to Palestine, near Gaza; Jerome wrote his life.', 'iv-10', 291, 371, 'monk', EC, ['Hilarion']),
 'p-moses-the-black': P('Moses the Black', 'c. 330–405 · Monk of Scetis', 'A former robber who became a priest of Scetis, and was killed by raiders, refusing to defend himself.', 'iv-10', 330, 405, 'monk martyr', EC, ['Moses the Black', 'Moses the Ethiopian']),
 'p-arsenius-the-great': P('Arsenius the Great', 'c. 354 – c. 449 · Monk of Scetis', 'A Roman senator and tutor at the imperial court who fled to the desert: “Flee, be silent, pray.”', 'iv-10', 354, 449, 'monk', EC, ['Arsenius']),
 'p-poemen': P('Poemen', 'c. 340 – c. 450 · Desert father', 'Abba Poemen, “the shepherd”: more sayings of the desert are his than any other father’s.', 'iv-10', 340, 450, 'monk', EC, ['Poemen']),
 'p-mary-of-egypt': P('Mary of Egypt', 'c. 344 – c. 421 (trad.) · Penitent hermit', 'A woman of Alexandria who, by her Life, turned from her old life at the Holy Sepulchre and lived alone across the Jordan; Orthodox Christians keep the fifth Sunday of Lent for her.', 'iv-10', 344, 421, 'monk', EC, ['Mary of Egypt']),
 'p-simeon-stylites': P('Simeon Stylites', 'c. 390–459 · Pillar saint', 'Lived thirty-seven years on a pillar near Aleppo, preaching and judging disputes; pilgrims came from Britain to Persia.', 'iv-10', 390, 459, 'monk', EC, ['Simeon Stylites', 'Symeon the Stylite', 'Simeon the Stylite']),
 'p-dorotheus-of-gaza': P('Dorotheus of Gaza', 'c. 505 – c. 565 · Abbot near Gaza', 'His talks to his monks on humility and obedience are among the most read books of Orthodox spirituality.', 'iv-10', 505, 565, 'monk', EC, ['Dorotheus of Gaza'], wk=['Discourses and Sayings (Instructions)']),
 'p-john-moschus': P('John Moschus', 'c. 550–619 · Monk and traveller', 'Collected the stories of the monks of Palestine, Egypt and Sinai before the Persian and Arab conquests.', 'iv-10', 550, 619, 'monk', EC, ['Moschus'], wk=['The Spiritual Meadow']),
 # the Syriac, Coptic, Armenian and Ethiopian Fathers
 'p-narsai': P('Narsai', 'c. 399 – c. 502 · Head of the School of Nisibis', 'The great teacher of the Church of the East, “the Harp of the Spirit”, whose verse homilies shaped its theology and liturgy.', 'v-1', 399, 502, 'theologian', 'Church of the East', ['Narsai'], wk=['Metrical homilies (memre)', 'Liturgical homilies']),
 'p-isaac-of-nineveh': P('Isaac of Nineveh (Isaac the Syrian)', 'c. 613 – c. 700 · Bishop and hermit', 'A bishop of the Church of the East who returned to solitude; his homilies on prayer and God’s mercy, translated into Greek, are read in every Eastern church.', 'v-1', 613, 700, 'bishop monk', 'Church of the East', ['Isaac the Syrian', 'Isaac of Nineveh'], wk=['Ascetical Homilies (First and Second Parts)']),
 'p-jacob-of-serugh': P('Jacob of Serugh', 'c. 451–521 · Bishop of Batnan', '“The flute of the Holy Spirit”: more than seven hundred verse homilies in Syriac, sung in the Syriac Orthodox and Maronite churches.', 'xiii-5', 451, 521, 'bishop theologian', EC, ['Jacob of Serugh'], wk=['Metrical homilies (memre)', 'Letters']),
 'p-philoxenus-of-mabbug': P('Philoxenus of Mabbug', 'c. 440–523 · Bishop of Mabbug (Hierapolis)', 'A leading Syriac opponent of Chalcedon; he had the New Testament translated afresh from the Greek in 508.', 'v-2', 440, 523, 'bishop theologian', EC, ['Philoxenus'], wk=['Discourses on the Christian Life', 'The Philoxenian version of the New Testament']),
 'p-john-of-ephesus': P('John of Ephesus', 'c. 507 – c. 588 · Bishop and historian', 'A Syriac Orthodox bishop who converted thousands of pagans in Asia Minor for Justinian and wrote the history of his persecuted church.', 'v-2', 507, 588, 'bishop missionary', EC, ['John of Ephesus'], wk=['Ecclesiastical History', 'Lives of the Eastern Saints']),
 'p-shenoute-of-atripe': P('Shenoute of Atripe', 'c. 348 – c. 465 · Abbot of the White Monastery', 'Ruled thousands of monks and nuns near Sohag; the greatest writer in Coptic. He went with Cyril to Ephesus in 431.', 'iv-11', 348, 465, 'monk', EC, ['Shenoute'], wk=['Canons', 'Discourses']),
 'p-gregory-of-narek': P('Gregory of Narek', 'c. 951–1003 · Monk and poet', 'The Armenian Church’s great mystical poet; his Book of Lamentations is a prayer book in every Armenian home. A Doctor of the Church since 2015.', 'xiii-4', 951, 1003, 'monk theologian', OO, ['Narek'], wk=['Book of Lamentations (Narek)', 'Commentary on the Song of Songs', 'Odes (tagher)']),
 'p-yared': P('Yared', '505–571 · Ethiopian hymnographer', 'Gave the Ethiopian church its chant and its hymnal, the Deggwa, in the three modes it still sings.', 'xiii-4', 505, 571, 'other', OO, ['Yared'], wk=['Deggwa (the hymnary)', 'Me’eraf, Zimmare and Mewaset']),
 # the Latin West
 'p-marius-victorinus': P('Marius Victorinus', 'c. 290 – after 363 · Rhetor and theologian', 'A famous pagan teacher at Rome whose public conversion (Augustine, Confessions VIII) was a sensation; he wrote against the Arians in Neoplatonic terms.', 'iv-7', 290, 363, 'theologian', EC, ['Marius Victorinus'], wk=['Against Arius', 'Hymns on the Trinity', 'Commentaries on Paul']),
 'p-optatus-of-milevis': P('Optatus of Milevis', 'fl. c. 370 · Bishop of Milevis', 'The first Catholic answer to the Donatists, arguing from communion with the see of Peter.', 'iv-4', None, None, 'bishop theologian', EC, ['Optatus'], wk=['Against Parmenian the Donatist']),
 'p-rufinus-of-aquileia': P('Rufinus of Aquileia', 'c. 345–411 · Monk and translator', 'Jerome’s friend turned enemy, who translated Origen and Eusebius into Latin and continued Eusebius’ history.', 'iv-9', 345, 411, 'monk theologian', EC, ['Rufinus'], wk=['Ecclesiastical History (books 10–11)', 'Commentary on the Apostles’ Creed', 'Latin translations of Origen']),
 'p-prudentius': P('Prudentius', '348 – after 405 · Latin Christian poet', 'A Spanish official who gave up office to write Christian verse; his hymns are still sung, among them “Of the Father’s love begotten”.', 'iv-9', 348, 405, 'other', EC, ['Prudentius'], wk=['Cathemerinon', 'Psychomachia', 'Peristephanon']),
 'p-paulinus-of-nola': P('Paulinus of Nola', 'c. 354–431 · Bishop of Nola', 'A rich senator who gave away his fortune with his wife Therasia to serve the shrine of St Felix; friend of Augustine and Martin.', 'iv-10', 354, 431, 'bishop monk', EC, ['Paulinus of Nola'], wk=['Poems (Natalicia for St Felix)', 'Letters']),
 'p-vincent-of-lerins': P('Vincent of Lérins', 'd. before 450 · Monk of Lérins', 'Gave the classic test of tradition: what has been believed everywhere, always and by all.', 'iv-12', None, 450, 'monk theologian', EC, ['Vincent of Lérins', 'Vincent of Lerins'], wk=['Commonitorium (434)']),
 'p-prosper-of-aquitaine': P('Prosper of Aquitaine', 'c. 390 – c. 455 · Lay theologian', 'Augustine’s champion on grace, and the source of the rule that the law of prayer sets the law of belief.', 'iv-12', 390, 455, 'theologian', EC, ['Prosper of Aquitaine'], wk=['On the Call of All Nations', 'Chronicle', 'Sentences from Augustine']),
 'p-peter-chrysologus': P('Peter Chrysologus', 'c. 380–450 · Archbishop of Ravenna', '“Golden-worded” preacher of the imperial capital; he urged Eutyches to obey the Bishop of Rome. A Doctor of the Church.', 'iv-12', 380, 450, 'bishop theologian', EC, ['Chrysologus'], wk=['Sermons (some 180)', 'Letter to Eutyches (449)']),
 'p-patrick': P('Patrick', '5th century · Apostle of Ireland', 'A Briton carried off as a slave to Ireland, who returned as its bishop; his own Confession is the only sure source for his life.', 'iii-10', None, None, 'bishop missionary', EC, ['Patrick'], wk=['Confession', 'Letter to the Soldiers of Coroticus']),
 'p-fulgentius-of-ruspe': P('Fulgentius of Ruspe', 'c. 467–533 · Bishop of Ruspe', 'An African monk-bishop, twice exiled by the Arian Vandals, who restated Augustine on grace and the Trinity.', 'viii-1', 467, 533, 'bishop theologian', EC, ['Fulgentius'], wk=['On the Faith, to Peter', 'To Monimus']),
 'p-caesarius-of-arles': P('Caesarius of Arles', 'c. 470–542 · Bishop of Arles', 'Preached in plain Latin to the people of Gaul, presided over the Council of Orange (529), and wrote the first Western rule for nuns.', 'viii-1', 470, 542, 'bishop monk', EC, ['Caesarius of Arles'], wk=['Sermons', 'Rule for Nuns', 'Rule for Monks']),
 'p-boethius': P('Boethius', 'c. 477–524 · Roman statesman and philosopher', 'Translated Aristotle into Latin and wrote the Consolation of Philosophy in prison before Theodoric had him executed.', 'viii-1', 477, 524, 'theologian', EC, ['Boethius'], wk=['The Consolation of Philosophy', 'Theological Tractates (On the Trinity)']),
 'p-cassiodorus': P('Cassiodorus', 'c. 485 – c. 585 · Statesman and monk', 'Minister of the Gothic kings who founded Vivarium, a monastery of scholars and copyists that saved books for the Middle Ages.', 'viii-1', 485, 585, 'monk', EC, ['Cassiodorus'], wk=['Institutions of Divine and Secular Learning', 'Exposition of the Psalms', 'Variae']),
 'p-gregory-of-tours': P('Gregory of Tours', '538–594 · Bishop of Tours', 'The historian of the Franks, from Clovis’ baptism to his own day.', 'viii-2', 538, 594, 'bishop', EC, ['Gregory of Tours'], wk=['Ten Books of Histories (History of the Franks)', 'Books of Miracles']),
 'p-columbanus': P('Columbanus', 'c. 543–615 · Irish missionary abbot', 'Founded Luxeuil and Bobbio and carried Irish penance and the Irish Easter reckoning across Gaul to Italy.', 'viii-4', 543, 615, 'monk missionary', EC, ['Columbanus'], wk=['Monastic Rule', 'Penitential', 'Letters']),
 'p-isidore-of-seville': P('Isidore of Seville', 'c. 560–636 · Archbishop of Seville', 'The last of the Latin Fathers; his Etymologies gathered ancient learning into one encyclopaedia for the Middle Ages. A Doctor of the Church.', 'viii-1', 560, 636, 'bishop theologian', EC, ['Isidore of Seville'], wk=['Etymologies', 'On Ecclesiastical Offices', 'Sentences', 'History of the Goths']),
 'p-bede': P('Bede', '673–735 · Monk of Jarrow', '“The Venerable”: historian of the English church and master of the reckoning of Easter, who made dating from the birth of Christ (AD) common. A Doctor of the Church.', 'viii-4', 673, 735, 'monk theologian', EC, ['Bede'], wk=['Ecclesiastical History of the English People (731)', 'The Reckoning of Time', 'Commentaries on Scripture']),
 'p-alcuin-of-york': P('Alcuin of York', 'c. 735–804 · Scholar and abbot of Tours', 'Head of Charlemagne’s palace school, reviser of the Latin Bible and of the Western liturgy.', 'viii-2', 735, 804, 'monk theologian', EC, ['Alcuin'], wk=['Revision of the Vulgate', 'On the Faith of the Holy Trinity', 'Letters']),
 'p-rabanus-maurus': P('Rabanus Maurus', 'c. 780–856 · Archbishop of Mainz', 'Alcuin’s pupil, “the teacher of Germany”, who commented on nearly every book of the Bible.', 'viii-2', 780, 856, 'bishop theologian', EC, ['Rabanus', 'Hrabanus'], wk=['On the Education of Clergy', 'On the Nature of Things', 'In Praise of the Holy Cross', 'Veni Creator Spiritus (attributed)']),
})

# the works of the Fathers already in the directory (shown on their cards and in the app)
WORKS = {
 'p-clement-of-rome': ['First Letter to the Corinthians'],
 'p-ignatius-of-antioch': ['Seven letters (Ephesians, Magnesians, Trallians, Romans, Philadelphians, Smyrnaeans, Polycarp)'],
 'p-polycarp-of-smyrna': ['Letter to the Philippians'],
 'p-papias': ['Expositions of the Sayings of the Lord (fragments)'],
 'p-justin-martyr': ['First and Second Apology', 'Dialogue with Trypho'],
 'p-melito-of-sardis': ['On the Pascha'],
 'p-tatian': ['Diatessaron', 'Address to the Greeks'],
 'p-irenaeus-of-lyons': ['Against Heresies', 'Demonstration of the Apostolic Preaching'],
 'p-clement-of-alexandria': ['Exhortation to the Greeks', 'The Instructor (Paedagogus)', 'Miscellanies (Stromata)', 'Who Is the Rich Man That Shall Be Saved?'],
 'p-tertullian': ['Apology', 'Prescription against Heretics', 'Against Marcion', 'Against Praxeas', 'On Baptism'],
 'p-hippolytus': ['Refutation of All Heresies', 'Commentary on Daniel', 'Apostolic Tradition (attribution debated)'],
 'p-origen': ['On First Principles', 'Against Celsus', 'Hexapla', 'Commentary on John', 'Homilies'],
 'p-cyprian-of-carthage': ['On the Unity of the Catholic Church', 'On the Lapsed', 'On the Lord’s Prayer', 'Letters'],
 'p-novatian': ['On the Trinity'],
 'p-lactantius': ['Divine Institutes', 'On the Deaths of the Persecutors'],
 'p-eusebius-of-caesarea': ['Ecclesiastical History', 'Life of Constantine', 'Preparation for the Gospel', 'Chronicle'],
 'p-athanasius': ['On the Incarnation', 'Against the Arians', 'Life of Antony', 'Festal Letter 39 (the canon, 367)'],
 'p-antony-of-egypt': ['Letters (seven)'],
 'p-pachomius': ['Rule'],
 'p-aphrahat': ['Demonstrations'],
 'p-ephrem-the-syrian': ['Hymns on Faith', 'Hymns on Paradise', 'Hymns on the Nativity', 'Commentary on the Diatessaron'],
 'p-hilary-of-poitiers': ['On the Trinity', 'On the Synods', 'Commentary on Matthew'],
 'p-basil-of-caesarea': ['On the Holy Spirit', 'Hexaemeron', 'The Longer and Shorter Rules', 'Against Eunomius', 'Divine Liturgy of St Basil'],
 'p-gregory-of-nazianzus': ['Five Theological Orations', 'Orations', 'Poems', 'Letters to Cledonius'],
 'p-gregory-of-nyssa': ['Great Catechism', 'Life of Moses', 'Against Eunomius', 'On the Making of Man', 'Homilies on the Song of Songs'],
 'p-macrina-the-younger': ['(her teaching in Gregory of Nyssa’s On the Soul and the Resurrection)'],
 'p-evagrius-ponticus': ['Praktikos', 'Chapters on Prayer', 'Gnostikos', 'Antirrhetikos'],
 'p-ambrose-of-milan': ['On the Duties of the Clergy', 'On the Mysteries', 'On the Sacraments', 'Hymns (Aeterne rerum conditor)'],
 'p-jerome': ['The Vulgate', 'On Illustrious Men', 'Letters', 'Commentaries on the Prophets'],
 'p-augustine-of-hippo': ['Confessions', 'The City of God', 'On the Trinity', 'On Christian Doctrine', 'Enchiridion', 'Expositions of the Psalms'],
 'p-john-chrysostom': ['On the Priesthood', 'Homilies on Matthew, John and Paul', 'Homilies on the Statues', 'Divine Liturgy of St John Chrysostom'],
 'p-john-cassian': ['Institutes', 'Conferences'],
 'p-cyril-of-alexandria': ['Twelve Anathemas', 'Second and Third Letters to Nestorius', 'That Christ Is One', 'Commentary on John'],
 'p-theodore-of-mopsuestia': ['Catechetical Homilies', 'Commentary on the Minor Prophets', 'Commentary on John'],
 'p-theodoret-of-cyrrhus': ['Ecclesiastical History', 'Eranistes', 'Religious History', 'Cure of the Greek Maladies'],
 'p-leo-i-the-great': ['Tome to Flavian (449)', 'Sermons', 'Letters'],
 'p-gregory-i-the-great': ['Pastoral Rule', 'Moralia on Job', 'Dialogues', 'Homilies on the Gospels'],
 'p-benedict-of-nursia': ['The Rule of St Benedict'],
 'p-maximus-the-confessor': ['Ambigua', 'Questions to Thalassius', 'Four Hundred Chapters on Love', 'Mystagogy', 'Dispute with Pyrrhus'],
 'p-john-of-damascus': ['The Fount of Knowledge (An Exact Exposition of the Orthodox Faith)', 'Three Treatises on the Divine Images', 'Canon of Pascha'],
 'p-theodore-the-studite': ['Refutations of the Iconoclasts', 'Catecheses', 'Letters'],
 'p-severus-of-antioch': ['Cathedral Homilies', 'Against the Impious Grammarian', 'Letters'],
 'p-gregory-palamas': ['Triads in Defence of the Holy Hesychasts', 'One Hundred and Fifty Chapters', 'Homilies'],
 'p-mesrop-mashtots': ['The Armenian alphabet (c. 405) and the Armenian Bible'],
}

# corrections to people already in the data
FIX = {
 'p-valentinus': {'roles': ['theologian', 'heretic']},
 'p-babai-the-great': {'ep': ['v-1']},
 'p-shenouda-iii': {'trad': 'Oriental Orthodox'},
}

# relations: t = learned from, s = succeeded (in an office), o = in conflict with
REL = {
 'p-peter-simon-cephas': {'t': ['p-jesus-of-nazareth']},
 'p-james-the-brother-of-jesus': {'t': ['p-jesus-of-nazareth']},
 'p-paul-of-tarsus': {'o': ['p-peter-simon-cephas']},
 'p-judas-maccabeus': {'t': ['p-mattathias'], 'o': ['p-antiochus-iv-epiphanes']},
 'p-mattathias': {'o': ['p-antiochus-iv-epiphanes']},
 'p-irenaeus-of-lyons': {'t': ['p-polycarp-of-smyrna'], 'o': ['p-valentinus', 'p-marcion']},
 'p-tatian': {'t': ['p-justin-martyr']},
 'p-justin-martyr': {'o': ['p-marcion']},
 'p-origen': {'t': ['p-clement-of-alexandria'], 'o': ['p-celsus']},
 'p-tertullian': {'o': ['p-praxeas', 'p-marcion']},
 'p-hippolytus': {'o': ['p-callistus-i', 'p-sabellius']},
 'p-cyprian-of-carthage': {'t': ['p-tertullian'], 'o': ['p-novatian']},
 'p-galerius': {'s': ['p-diocletian']},
 'p-constantine-i': {'o': ['p-licinius']},
 'p-constantius-ii': {'s': ['p-constantine-i'], 'o': ['p-athanasius']},
 'p-arius': {'o': ['p-alexander-of-alexandria']},
 'p-athanasius': {'t': ['p-alexander-of-alexandria'], 's': ['p-alexander-of-alexandria'], 'o': ['p-arius', 'p-eusebius-of-nicomedia']},
 'p-hilary-of-poitiers': {'o': ['p-constantius-ii']},
 'p-frumentius': {'t': ['p-athanasius']},
 'p-gregory-of-nyssa': {'t': ['p-basil-of-caesarea', 'p-macrina-the-younger']},
 'p-basil-of-caesarea': {'t': ['p-macrina-the-younger']},
 'p-augustine-of-hippo': {'t': ['p-ambrose-of-milan']},
 'p-ambrose-of-milan': {'o': ['p-theodosius-i']},
 'p-jerome': {'t': ['p-gregory-of-nazianzus']},
 'p-john-cassian': {'t': ['p-evagrius-ponticus']},
 'p-theodosius-i': {'s': ['p-valens']},
 'p-marcian': {'s': ['p-theodosius-ii']},
 'p-nestorius': {'t': ['p-theodore-of-mopsuestia']},
 'p-cyril-of-alexandria': {'o': ['p-nestorius', 'p-john-of-antioch', 'p-theodoret-of-cyrrhus']},
 'p-celestine-i': {'o': ['p-nestorius']},
 'p-dioscorus': {'s': ['p-cyril-of-alexandria'], 'o': ['p-flavian']},
 'p-leo-i-the-great': {'o': ['p-eutyches', 'p-dioscorus']},
 'p-flavian': {'o': ['p-eutyches']},
 'p-severus-of-antioch': {'t': ['p-cyril-of-alexandria']},
 'p-maximus-the-confessor': {'o': ['p-sergius-i-of-constantinople']},
 'p-martin-i': {'t': ['p-maximus-the-confessor']},
 'p-john-of-damascus': {'o': ['p-constantine-v']},
 'p-theodore-the-studite': {'o': ['p-constantine-v']},
 'p-photius': {'o': ['p-nicholas-i']},
 'p-michael-cerularius': {'o': ['p-humbert-of-silva-candida', 'p-leo-ix']},
 'p-humbert-of-silva-candida': {'t': ['p-leo-ix']},
 'p-gregory-vii': {'o': ['p-henry-iv-emperor']},
 'p-bernard-of-clairvaux': {'o': ['p-peter-abelard']},
 'p-peter-lombard': {'t': ['p-peter-abelard']},
 'p-thomas-aquinas': {'t': ['p-augustine-of-hippo']},
 'p-clare-of-assisi': {'t': ['p-francis-of-assisi']},
 'p-jan-hus': {'t': ['p-john-wycliffe']},
 'p-mark-of-ephesus': {'o': ['p-bessarion']},
 'p-gennadios-scholarios': {'t': ['p-mark-of-ephesus'], 'o': ['p-bessarion']},
 'p-martin-luther': {'t': ['p-augustine-of-hippo'], 'o': ['p-johann-tetzel', 'p-leo-x', 'p-charles-v', 'p-erasmus-of-rotterdam', 'p-thomas-muntzer']},
 'p-philip-melanchthon': {'t': ['p-martin-luther', 'p-erasmus-of-rotterdam']},
 'p-huldrych-zwingli': {'t': ['p-erasmus-of-rotterdam'], 'o': ['p-martin-luther']},
 'p-heinrich-bullinger': {'s': ['p-huldrych-zwingli'], 't': ['p-huldrych-zwingli']},
 'p-conrad-grebel': {'t': ['p-huldrych-zwingli'], 'o': ['p-huldrych-zwingli']},
 'p-john-knox': {'t': ['p-john-calvin']},
 'p-jacobus-arminius': {'t': ['p-john-calvin']},
 'p-thomas-more': {'o': ['p-henry-viii']},
 'p-elizabeth-i': {'s': ['p-henry-viii']},
 'p-francis-xavier': {'t': ['p-ignatius-of-loyola']},
 'p-august-hermann-francke': {'t': ['p-philipp-jakob-spener']},
 'p-nicolaus-zinzendorf': {'t': ['p-august-hermann-francke']},
 'p-john-wesley': {'t': ['p-nicolaus-zinzendorf']},
 'p-charles-wesley': {'t': ['p-john-wesley']},
 'p-george-whitefield': {'t': ['p-john-wesley']},
 'p-william-j-seymour': {'t': ['p-charles-parham']},
 'p-pius-x': {'s': ['p-leo-xiii']},
 'p-benedict-xv': {'s': ['p-pius-x']},
 'p-john-xxiii': {'s': ['p-pius-xii']},
 'p-paul-vi': {'s': ['p-john-xxiii']},
 'p-benedict-xvi': {'s': ['p-john-paul-ii']},
 'p-francis': {'s': ['p-benedict-xvi']},
 'p-leo-xiv': {'s': ['p-francis']},
 'p-bartholomew-i': {'o': ['p-kirill-of-moscow']},
}

def norm(s): return unicodedata.normalize('NFD', s).encode('ascii', 'ignore').decode().lower()

def episodes():
    out = {}
    for f in sorted(glob.glob(os.path.join(ROOT, 'src', 'pages', 'seasons', '*', '*.html')) + glob.glob(os.path.join(ROOT, 'src', 'pages', 'parts', '*.html'))):
        i = os.path.basename(f)[:-5]
        if i.startswith('vol-'): continue
        t = open(f, encoding='utf-8').read()
        t = re.sub(r'<nav class="pager".*?</nav>|<aside class="upnext".*?</aside>', ' ', t, flags=re.S)
        out[i] = re.sub(r'\s+', ' ', html.unescape(re.sub(r'<[^>]+>', ' ', t)))
    return out

def order_key(eid):
    roman = {'i': 1, 'ii': 2, 'iii': 3, 'iv': 4, 'v': 5, 'vi': 6, 'vii': 7, 'viii': 8, 'ix': 9, 'x': 10, 'xi': 11, 'xii': 12, 'xiii': 13, 'xiv': 14, 'xv': 15}
    a, _, b = eid.partition('-')
    if a in roman: return (roman[a], int(b) if b.isdigit() else 99, b)
    return (20, 0, eid)

def build_data():
    X = json.load(open(XP, encoding='utf-8'))
    P0 = X['people']; EPS = episodes()
    for pid, p in ADD.items():
        p = dict(p)
        find, only, ep = p.pop('_find'), p.pop('_only'), p.pop('_ep')
        if ep is None:
            ep = []
            for e, t in EPS.items():
                if only and not any(e == o or (o.endswith('-') and e.startswith(o)) for o in only): continue
                if any(re.search(r'(?<![\w])' + re.escape(w) + (r'(?![\w])' if w[-1].isalnum() else ''), t) for w in find): ep.append(e)
        if p['link'] not in EPS: sys.exit('people.py: %s: no episode %s' % (pid, p['link']))
        if p['link'] not in ep: ep.append(p['link'])
        p['ep'] = sorted(set(ep), key=order_key)
        old = P0.get(pid, {})
        if old.get('rel'): p['rel'] = old['rel']
        P0[pid] = p
    for pid, f in FIX.items(): P0[pid].update(f)
    for pid, w in WORKS.items(): P0[pid]['wk'] = w
    for pid in P0: P0[pid].pop('rel', None)
    for pid, r in REL.items():
        r = {k: v for k, v in r.items() if v}
        if not r: continue
        if pid not in P0: sys.exit('people.py: REL names an unknown person %s' % pid)
        for k, ids in r.items():
            for i in ids:
                if i not in P0: sys.exit('people.py: %s: unknown person %s' % (pid, i))
        P0[pid]['rel'] = r
    return X

def era(b, dd):
    y = b if b is not None else (dd if dd is not None else 0)
    return 'ancient' if y < 100 else 'early' if y < 500 else 'medieval' if y < 1500 else 'reform' if y < 1800 else 'modern'

def esc(s): return html.escape(s, quote=True)

def card(pid, p, P, IMG, rev):
    im = IMG.get(p.get('img') or '')
    if im:
        ph = '<button class="ph-wrap pp" style="background:%s" type="button" data-img="%s" aria-label="Portrait of %s"><img src="%s" alt="%s" width="%d" height="%d" decoding="async" loading="lazy"></button>' % (
            im.get('c', '#666'), p['img'], esc(p['name']), im['src'], esc(im.get('alt') or im.get('t', '')), im.get('iw', 900), im.get('ih', 900))
    else:
        ini = ''.join(w[0] for w in re.sub(r'[“”(),.]', '', p['name']).split() if w[0].isupper())[:2]
        ph = '<div class="ph-wrap pp pp-mono" aria-hidden="true"><span>%s</span></div>' % esc(ini)
    rel = p.get('rel', {}); rows = []
    def names(ids): return ', '.join('<button type="button" class="prel" data-person="%s">%s</button>' % (i, esc(P[i]['name'])) for i in ids)
    for label, ids in (('Learned from', rel.get('t', [])), ('Taught', rev['t'].get(pid, [])), ('Succeeded', rel.get('s', [])), ('Succeeded by', rev['s'].get(pid, [])),
                       ('In conflict with', sorted(set(rel.get('o', []) + rev['o'].get(pid, [])), key=lambda i: norm(P[i]['name'])))):
        if ids: rows.append('<span><i>%s</i> %s</span>' % (label, names(ids)))
    rl = '<div class="prels">%s</div>' % ''.join(rows) if rows else ''
    if p.get('wk'): rl = '<div class="prels"><span><i>Works</i> %s</span></div>' % esc('; '.join(p['wk'])) + rl
    return ('<div class="person" id="%s" data-era="%s" data-roles="%s" data-trad="%s">%s<div class="pbody"><h4>%s</h4><div class="d">%s</div><div>%s <a class="go" href="#%s" aria-label="Read more">→</a></div>%s</div></div>'
            % (pid, era(p.get('b'), p.get('dd')), ' '.join(p['roles']), esc(p['trad']), ph, esc(p['name']), esc(p['d']), esc(p['sum']), p['link'], rl))

def build_page(X):
    P = X['people']; IMG = json.load(open(IMGP, encoding='utf-8'))
    rev = {'t': {}, 's': {}, 'o': {}}
    for pid, p in P.items():
        for k in 't', 's', 'o':
            for i in p.get('rel', {}).get(k, []): rev[k].setdefault(i, []).append(pid)
    s = open(PAGE, encoding='utf-8').read()
    a = s.index('<div class="dir"'); a = s.index('>', a) + 1
    body = ''.join(card(pid, p, P, IMG, rev) for pid, p in sorted(P.items(), key=lambda kv: norm(kv[1]['name'])))
    s = s[:a] + body + '</div></article>\n'
    s = re.sub(r'(<h2>People directory</h2><p>)[^<]*(</p>)', lambda m: m.group(1) + '%d figures from all fifteen seasons, with dates, who taught, succeeded and opposed whom, and a link to the chapter where they matter most. Dates of birth are often approximate.' % len(P) + m.group(2), s)
    return s

def main():
    X = build_data(); page = build_page(X)
    xs = json.dumps(X, ensure_ascii=False, indent=1) + '\n'
    if '--check' in sys.argv:
        if open(XP, encoding='utf-8').read() != xs or open(PAGE, encoding='utf-8').read() != page:
            sys.exit('people.py: src/data/X.json or ref-people.html is out of date; run python3 tools/people.py')
        return
    open(XP, 'w', encoding='utf-8').write(xs); open(PAGE, 'w', encoding='utf-8').write(page)
    print('%d people' % len(X['people']))

if __name__ == '__main__':
    main()
