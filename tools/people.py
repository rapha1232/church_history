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

def P(name, d, summ, link, b, dd, roles, trad, find, img='', only=None, ep=None):
    return dict(name=name, d=d, sum=summ, img=img, link=link, b=b, dd=dd, roles=roles.split(), trad=trad, _find=find, _only=only, _ep=ep)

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

# corrections to people already in the data
FIX = {
 'p-valentinus': {'roles': ['theologian', 'heretic']},
 'p-babai-the-great': {'ep': ['v-1']},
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
