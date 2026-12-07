"""Builds site/bible/romanlauds.js: Lauds of the Roman Breviary for each day of the week, for the Pray tab's Daily
Office (src/js/office.js, #ref-office~rh, the "Lauds" hour; roadmap P1-05), in the translation of John, Marquess of
Bute, The Roman Breviary (1879), vol. 1, pp. 84-113 ("Lauds, or the Morning Praises of God"), which is in the public
domain, with Newman's translations of the hymns.

  python3 tools/romanlauds.py              writes site/bible/romanlauds.js
  python3 tools/romanlauds.py --check      fails if site/bible/romanlauds.js is out of date
  python3 tools/romanlauds.py --verify F   checks every text against the archive.org OCR of the volume saved as F
                                           (https://archive.org/details/romanbre01cath, the _djvu.txt file)

Sunday Lauds (said also on feasts and every day of Paschal time) are Psalms 92, 99, 62 and 66, the Song of the Three
Holy Children and Psalms 148-150, under three antiphons through the year; the weekdays have Psalm 50, a psalm of the
day, Psalms 62 and 66, a canticle of the Old Testament and Psalms 148-150, under five. Then the Chapter, the hymn, the
Verse, the Benedictus with its antiphon, the Prayer, on weekdays of Advent and Lent the Preces, the common
Commemorations, and the anthem of the Blessed Virgin of the season. The psalms and the Old Testament canticles are not
copied here: office.js reads them from the reader's Bible (the psalms in the Hebrew numbering, with Bute's number
shown). The Song of the Three Holy Children is Bute's, as many Bibles lack it, and his Song of Moses (Deuteronomy 32)
is a cento that the Bible's chapter stands in for, which the page says. What is proper to the day or season and not
in the Psalter (the Sunday Benedictus antiphon, the Prayer, the Chapter, hymn and antiphons in the seasons that have
their own) the page names and does not give (office.js, rlSeason). The texts are Bute's, with the OCR's broken words
and misread letters corrected (each must match a stretch of the OCR at 90% or better, as in tools/littlehours.py);
his footnotes, and the national commemorations they give, are left out.
"""
import json, os, re, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from littlehours import PATER, GLORIA
from romanvespers import verify as _verify

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))) + '/'
OUT = R + 'site/bible/romanlauds.js'
NOGL = ['r', 'Here the Doxology, "Glory be to the Father, &c.," is not said.']
P62 = [['ps', '62', '63'], NOGL, ['ps', '66', '67']]
P148 = [['ps', '148, 149, 150', '148; 149; 150']]

BENEDICITE = [
    'O all ye works of the Lord, bless ye the Lord: * praise Him, and exalt Him above all for ever.',
    'O ye Angels of the Lord, bless ye the Lord: * O ye heavens, bless ye the Lord.',
    'O all ye waters that be above the heavens, bless ye the Lord: * O all ye powers of the Lord, bless ye the Lord.',
    'O ye Sun and Moon, bless ye the Lord: * O ye stars of heaven, bless ye the Lord.',
    'O ye showers and dew, bless ye the Lord: * O ye winds of God, bless ye the Lord.',
    'O ye fire and heat, bless ye the Lord: * O ye winter and summer, bless ye the Lord.',
    'O ye dews and rime, bless ye the Lord: * O ye frost and cold, bless ye the Lord.',
    'O ye ice and snow, bless ye the Lord: * O ye nights and days, bless ye the Lord.',
    'O ye light and darkness, bless ye the Lord: * O ye lightnings and clouds, bless ye the Lord.',
    'O let the earth bless the Lord: * let her praise and exalt Him above all for ever!',
    'O ye mountains and hills, bless ye the Lord: * O all ye green things upon the earth, bless ye the Lord.',
    'O ye wells, bless ye the Lord: * O ye seas and floods, bless ye the Lord.',
    'O ye whales, and all that move in the waters, bless ye the Lord: * O all ye fowls of the air, bless ye the Lord.',
    'O all ye beasts and cattle, bless ye the Lord: * O ye children of men, bless ye the Lord.',
    'O let Israel bless the Lord: * let him praise and exalt Him above all for ever!',
    'O ye Priests of the Lord, bless ye the Lord: * O ye servants of the Lord, bless ye the Lord.',
    'O ye spirits and souls of the righteous, bless ye the Lord: * O ye holy and humble men of heart, bless ye the Lord.',
    'O Ananias, Azarias, and Misael, bless ye the Lord: * praise and exalt Him above all for ever.',
    'Bless we the Father, and the Son, and the Holy Ghost: * let us praise and exalt Him above all for ever.',
    'Blessed art Thou, O Lord, in the firmament of heaven: * and to be praised, and glorified, and exalted above all for ever.',
]

BENEDICTUS = [
    'Blessed be the Lord God of Israel, * for He hath visited and redeemed His people.',
    'And hath raised up an horn of salvation for us, * in the house of His servant David:',
    'As He spake by the mouth of His holy Prophets, * which have been since the world began:',
    'That we should be saved from our enemies, * and from the hand of all that hate us:',
    'To perform the mercy promised to our fathers, * and to remember His holy covenant:',
    'The oath which He sware to our father Abraham, * that He would grant unto us,',
    'That we, being delivered out of the hand of our enemies, * might serve Him without fear,',
    'In holiness and righteousness before Him * all the days of our life.',
    'And thou, child, shalt be called the Prophet of the Highest: * for thou shalt go before the face of the Lord to prepare His ways:',
    'To give knowledge of salvation unto His people, * by the remission of their sins;',
    'Through the tender mercy of our God, * whereby the dayspring from on high hath visited us.',
    'To give light to them that sit in darkness, and in the shadow of death, * to guide our feet into the way of peace.',
]

# Sunday: three antiphons through the year, each [begun, in full]; "pasch" the Paschal ones. Its psalmody is also said on
# every day of Paschal time.
SUN = {
    'ant': [['Alleluia.', 'Alleluia, Alleluia.'],
            ['The king commanded.', 'The king commanded, and the Three Children were cast into the furnace, fearing not the flame of the fire, but saying: Blessed be God!'],
            ['Alleluia.', 'Alleluia, Alleluia, Alleluia.']],
    'pasch': [['Alleluia.', 'Alleluia, Alleluia, Alleluia; Alleluia, Alleluia, Alleluia; Alleluia, Alleluia, Alleluia.'],
              ['He That delivered.', 'He That delivered the Three Children from the burning fiery furnace, even Christ, is risen from the grave. Alleluia.'],
              ['Alleluia.', 'Alleluia, Alleluia, Alleluia.']],
    'ps': [[['ps', '92', '93'], ['ps', '99', '100']] + P62,
           [['bute', 'The Song of the Three Holy Children.', 'Dan. iii. 57', BENEDICITE],
            ['r', 'Here the Doxology, "Glory be to the Father, &c.," is not said, nor "Amen" answered. But the other Canticles are treated like ordinary Psalms.']],
           P148],
    'cap': ['Apoc. vii. 12', 'Blessing, and glory, and wisdom, and thanksgiving, and honour, and power, and might be unto our God for ever and ever. Amen.'],
    'hymn': ['Framer of the earth and sky,\nRuler of the day and night,\nWith a glad variety,\nTempering all, and making light;',
             'Gleams upon our dark path flinging,\nCutting short each night begun,\nHark! for chanticleer is singing,\nHark! he chides the lingering sun.',
             'And the morning star replies,\nAnd lets loose the imprison\'d day;\nAnd the godless bandit flies\nFrom his haunt, and from his prey.',
             'Shrill it sounds, the storm relenting\nSoothes the weary seaman\'s ears;\nOnce it wrought a great repenting,\nIn that flood of Peter\'s tears.',
             'Rouse we; let the blithsome cry\nOf that bird our hearts awaken;\nChide the slumberers as they lie,\nAnd arrest the sin-o\'ertaken.',
             'Hope and health are in his strain,\nTo the fearful and the ailing;\nMurder sheathes his blade profane,\nFaith revives when faith was failing.',
             'Jesu, Master! when we sin,\nTurn on us Thy healing Face;\nIt will melt the offence within\nInto penitential grace:',
             'Beam on our bewildered mind,\nTill its dreamy shadows flee;\nStones cry out where Thou hast shined,\nJesu! musical with Thee.',
             'To the Father and the Son,\nAnd the Spirit, Who in heaven\nEver witness, Three and One\nPraise on earth be ever given. Amen.'],
    'summer': ['Paler have grown the shades of night,\nAnd nearer draws the day,\nCheckering the sky with streaks of light,\nSince we began to pray:',
               'To pray for mercy when we sin,\nFor cleansing and release,\nFor ghostly safety, and within\nFor everlasting peace.',
               'Praise to the Father, as is meet,\nPraise to the Only Son,\nPraise to the Holy Paraclete,\nWhile endless ages run. Amen.'],
    'v': ['The Lord reigneth, He is clothed with majesty.', 'The Lord is clothed with strength, and hath girded Himself with power.'],
}

# the weekdays (1 Monday .. 6 Saturday): five antiphons [begun, in full], the psalmody under each, the hymn and the
# Benedictus antiphon
W = [None,
     {'name': 'Monday', 'title': 'The Second Day of the Week',
      'ant': [['Have mercy.', 'Have mercy upon me, O God.'], ['Consider.', 'Consider my supplication, O Lord.'],
              ['O God, Thou art my God.', 'O God, Thou art my God, early will I seek Thee.'],
              ['Thine anger is turned away.', 'Thine anger is turned away, and Thou comfortedst me.'],
              ['Praise ye.', 'Praise ye the Lord from the heavens.']],
      'ps': [[['ps', '50', '51']], [['ps', '5', '5']], P62, [['cant', 'The Song of Isaias the Prophet.', 'Isaiah 12:1-6']], P148],
      'hymn': ['Of the Father Effluence bright,\nOut of Light evolving light,\nLight from Light, unfailing Ray,\nDay creative of the day.',
               'Truest Sun, upon us stream\nWith Thy calm perpetual beam,\nIn the Spirit\'s still sunshine\nMaking sense and thought divine.',
               'Seek we too the Father\'s face,\nFather of almighty grace,\nAnd of majesty excelling,\nWho can purge our tainted dwelling;',
               'Who can aid us, who can break\nTeeth of envious foes, and make\nHours of loss and pain succeed,\nGuiding safe each duteous deed.',
               'And, infusing self-control,\nFragrant chastity of soul,\nFaith\'s keen flame to soar on high,\nIncorrupt simplicity.',
               'Christ Himself for food be given,\nFaith become the cup of heaven,\nOut of which the joy is quaff\'d\nOf the Spirit\'s sobering draught.',
               'With that joy replenished\nMorn shall glow with modest red,\nNoon with beaming face be bright,\nEve be soft without twilight.',
               'It has dawned:—upon our way,\nFather, in Thy Word, this day,\nIn Thy Father, Word Divine,\nFrom Thy cloudy pillar shine.',
               'To the Father and the Son,\nAnd the Spirit, Three and One,\nAs of old, and as in heaven,\nNow and here be glory given. Amen.'],
      'ben': 'Blessed * be the Lord God of Israel.'},
     {'name': 'Tuesday', 'title': 'The Third Day of the Week',
      'ant': [['O Lord.', 'O Lord, blot out my transgressions.'], ['The health.', 'The health of countenance, and my God.'],
              ['Early.', 'Early will I seek Thee, O God.'], ['Save us.', 'Save us all the days of our life, O Lord.'],
              ['Praise ye the Lord.', 'Praise ye the Lord from the heavens, all His Angels.']],
      'ps': [[['ps', '50', '51']], [['ps', '42', '43']], P62, [['cant', 'The Song of Hezekiah, King of Judah.', 'Isaiah 38:10-20']], P148],
      'hymn': ['Day\'s herald bird\nAt length is heard,\nTelling its morning torch is lit,\nAnd small and still\nChrist\'s accents thrill\nWithin the heart, rekindling it.',
               'Away, He cries,\nWith languid eyes,\nAnd sickly slumbers profitless!\nI am at hand,\nAs watchers stand,\nIn awe, and truth, and holiness.',
               'He will appear,\nThe hearts to cheer\nOf suppliants pale and abstinent;\nWho cannot sleep\nBecause they weep\nWith holy grief and violent.',
               'Keep us awake,\nThe fetters break,\nJesu! which night has forged for us;\nYea, melt the night\nTo sinless light,\nTill all is bright and glorious.',
               'To Father, Son,\nAnd Spirit, One,\nTo the Most Holy Trinity,\nAll praise be given\nIn earth and heaven,\nNow, as of old, and endlessly. Amen.'],
      'ben': 'The Lord hath raised up * an horn of salvation for us, in the house of His servant David.'},
     {'name': 'Wednesday', 'title': 'The Fourth Day of the Week',
      'ant': [['Wash me.', 'Wash me throughly from mine iniquity, O Lord.'], ['Praise becometh Thee.', 'Praise becometh Thee, O God, in Zion.'],
              ['O my God.', 'O my God, my lips shall praise Thee while I live.'], ['The Lord shall judge.', 'The Lord shall judge the ends of the earth.'],
              ['Praise God.', 'Praise God, ye heavens of heavens.']],
      'ps': [[['ps', '50', '51']], [['ps', '64', '65']], P62, [['cant', 'The Song of Hannah.', '1 Samuel 2:1-10']], P148],
      'hymn': ['Haunting gloom and flitting shades,\nGhastly shapes, away!\nChrist is rising, and pervades\nHighest Heaven with day.',
               'He with His bright spear the night\nDazzles and pursues;\nEarth wakes up, and glows with light\nOf a thousand hues.',
               'Thee, O Christ, and Thee alone,\nWith a single mind,\nWe with chant and plaint would own;\nTo Thy flock be kind.',
               'Much it needs Thy light divine,\nSpot and stain to clean;\nLight of Angels, on us shine\nWith Thy face serene.',
               'To the Father, and the Son,\nAnd the Holy Ghost,\nHere be glory, as is done\nBy the angelic host. Amen.'],
      'ben': 'O Lord, save us * from the hand of all that hate us.'},
     {'name': 'Thursday', 'title': 'The Fifth Day of the Week',
      'ant': [['Against Thee, Thee only.', 'Against Thee, Thee only, have I sinned, have mercy upon me, O Lord!'], ['Lord.', 'Lord, Thou hast been our refuge.'],
              ['I meditate.', 'I meditate upon Thee in the night watches.'], ['Let us sing.', 'Let us sing gloriously unto the Lord.'],
              ['Praise God.', 'Praise God in His Sanctuary.']],
      'ps': [[['ps', '50', '51']], [['ps', '89', '90']], P62, [['cant', 'The Song of Moses.', 'Exodus 15:1-19']], P148],
      'hymn': ['See, the golden dawn is glowing,\nWhile the paly shades are going,\nWhich have led us far and long,\nIn a labyrinth of wrong.',
               'May it bring us peace serene;\nMay it cleanse, as it is clean;\nPlain and clear our words be spoke,\nAnd our thoughts without a cloak;',
               'So the day\'s account shall stand,\nGuileless tongue and holy hand,\nSteadfast eyes and unbeguiled,\n"Flesh as of a little child."',
               'There is One Who from above\nWatches how the still hours move\nOf our day of service done,\nFrom the dawn to setting sun.',
               'To the Father, and the Son,\nAnd the Spirit, Three and One,\nAs of old, and as in Heaven,\nNow and here be glory given. Amen.'],
      'ben': 'Let us serve the Lord * in holiness, and He will deliver us from our enemies.'},
     {'name': 'Friday', 'title': 'The Sixth Day of the Week',
      'ant': [['Uphold my heart.', 'Uphold my heart with Thy free spirit, O God.'], ['In Thy faithfulness.', 'In Thy faithfulness, answer me, O Lord.'],
              ['O Lord.', 'O Lord, cause Thy face to shine upon us.'], ['O Lord, I have heard.', 'O Lord, I have heard Thy speech, and was afraid.'],
              ['Praise God.', 'Praise God with the timbrel and dance.']],
      'ps': [[['ps', '50', '51']], [['ps', '142', '143']], P62, [['cant', 'The Song of Habakkuk the Prophet.', 'Habakkuk 3:2-19']], P148],
      'hymn': ['Glory of the eternal Heaven,\nBlessed Hope to mortals given,\nOf the Almighty Only Son,\nAnd the Virgin\'s Holy One;',
               'Raise us, Lord, and we shall rise\nIn a sober mood,\nAnd a zeal which glorifies\nThee from gratitude.',
               'Now the day-star keenly glancing,\nTells us of the sun\'s advancing;\nWhile the unhealthy shades decline,\nRise within us, Light Divine!',
               'Rise, and, risen, go not hence,\nStay and make us bright,\nStreaming through each cleansed sense,\nOn the outward night.',
               'Then the root of faith shall spread\nIn the heart new fashioned;\nGladsome hope shall spring above,\nAnd shall bear the fruit of love.',
               'To the Father, and the Son,\nAnd the Holy Ghost,\nHere be glory, as is done\nBy the Angelic host. Amen.'],
      'ben': 'Through the tender mercy of our God * the day-spring from on high hath visited us.'},
     {'name': 'Saturday', 'title': 'The Sabbath',
      'ant': [['Do good.', 'Do good, O Lord, in Thy good pleasure.'], ['It is a good thing.', 'It is a good thing to give thanks unto the Lord.'],
              ['Let all the ends.', 'Let all the ends of the earth fear the Lord.'], ['Ascribe ye greatness.', 'Ascribe ye greatness unto our God.'],
              ['Praise God.', 'Praise God upon the loud cymbals.']],
      'ps': [[['ps', '50', '51']], [['ps', '91', '92']], P62, [['cant', 'The Song of Moses.', 'Deuteronomy 32:1-43', 'deut']], P148],
      'hymn': ['The dawn is sprinkled o\'er the sky,\nThe day steals softly on;\nIts darts are scattered far and nigh,\nAnd all that fraudful is, shall fly\nBefore the brightening sun;',
               'Spectres of ill, that stalk at will,\nAnd forms of guilt that fright,\nAnd hideous sin, that ventures in\nUnder the cloak of night.',
               'And of our crimes the tale complete,\nWhich bows us in Thy sight,\nUp to the latest, they shall fleet,\nOut-told by our full numbers sweet,\nAnd melted by the light.',
               'To Father, Son, and Spirit, One,\nWhom we adore and love,\nBe given all praise, now and always,\nHere as in Heaven above. Amen.'],
      'ben': 'Give light, O Lord, * unto them that sit in darkness, and guide our feet into the way of peace, O Thou God of Israel!'},
     ]

ANTHEMS = {
    'alma': [['t', 'Antiphon', 'Maiden, Mother of Him Who redeemed us, thou that remainest Heaven\'s open gate, and the Star of the Sea, come, succour the fallen! Fallen indeed we are, but fain would rise by thy succour. Thou that beyond nature\'s course, hast borne in time the Eternal; Thou that a Virgin before, in, and after that childbirth abidest. From the Archangel\'s lips the quickening message receiving, Mother of Jesus and ours, turn thine eyes of mercy on sinners.']],
    'almaw': [['t', 'Verse', 'The Angel of the Lord announced unto Mary.'], ['t', 'Answer', 'And she conceived of the Holy Ghost.'], ['t', '', 'Let us pray.'],
              ['t', '', 'We beseech Thee, O Lord, pour Thy grace into our hearts; that, as we have known the Incarnation of Thy Son Jesus Christ by the message of an Angel, so by His Passion and Cross we may be brought into the glory of the Resurrection. Through the same Christ our Lord.'],
              ['t', 'Answer', 'Amen.']],
    'almax': [['r', 'In and after the First Vespers of Christmas Day the Verse and Answer and Prayer are as follows:'],
              ['t', 'Verse', 'After thy delivery thou still remainest a Virgin undefiled.'], ['t', 'Answer', 'Mother of God, pray for us.'], ['t', '', 'Let us pray.'],
              ['t', '', 'O God, Who, by the fruitful virginity of the Blessed Mary, hast given unto mankind the rewards of everlasting life; grant, we beseech Thee, that we may continually feel the might of her intercession; through whom we have worthily received the Author of our life, our Lord Jesus Christ Thy Son.'],
              ['t', 'Answer', 'Amen.']],
    'ave': [['t', 'Antiphon', 'Hail, O Mary, Queen of heaven,\nQueen of Angel worlds on high,\nHail, O Rod to Jesse given,\nBlessed Portal of the sky,\nHail, O Lady, bright and glorious,\nClothed in beauty, pure and true,\nVirgin! o\'er sin\'s stain victorious,\nSinners for thy succour sue.'],
            ['t', 'Verse', 'Holy Virgin, my praise by thee accepted be.'], ['t', 'Answer', 'Give me strength against thine enemies.'], ['t', '', 'Let us pray.'],
            ['t', '', 'Most merciful God, grant, we beseech Thee, a succour unto the frailty of our nature, that as we keep ever alive the memory of the holy Mother of God, so by the help of her intercession we may be raised up from the bondage of our sins. Through the same Christ our Lord.'],
            ['t', 'Answer', 'Amen.']],
    'regina': [['t', 'Antiphon', 'Rejoice! rejoice! thou Queen of Heaven, Alleluia.\nFor He That thee for Son was given, Alleluia.\nAs He promised is arisen, Alleluia.\nMother, pray to Him for us. Alleluia.'],
               ['t', 'Verse', 'O Virgin Mary, be glad and rejoice. Alleluia.'], ['t', 'Answer', 'For the Lord is risen indeed, Alleluia.'], ['t', '', 'Let us pray.'],
               ['t', '', 'O God, Who dost vouchsafe to gladden the whole world by the resurrection of Thy Son our Lord Jesus Christ; grant, we beseech Thee, that by the help of His Mother the Virgin Mary, we may finally attain unto the gladness of life everlasting. Through the same Christ our Lord.'],
               ['t', 'Answer', 'Amen.']],
    'salve': [['t', 'Antiphon', 'Hail, O Queen, Mother of mercy! hail, our life, our sweetness, and our hope! To thee we cry, the banished sons of Eve. Toward thee we sigh, weeping and groaning in this vale of tears. Ah, then, thou our Advocate, turn on us those merciful eyes of thine! And, after this our exile, show to us Jesus, the blessed Fruit of thy womb. O most merciful, O most gracious, O most sweet Virgin Mary!'],
              ['t', 'Verse', 'Pray for us, O holy Mother of God.'], ['t', 'Answer', 'That we may be made worthy of the promises of Christ.'], ['t', '', 'Let us pray.'],
              ['t', '', 'O Almighty and everlasting God, Who, by the co-operation of the Holy Ghost, didst make ready both the body and soul of the glorious Virgin and Mother Mary worthily to become a meet dwelling for Thy Son; grant that as we rejoice in her memory, so by her pitiful intercession we may be delivered from the evils that continually hang over us, and finally from everlasting death. Through the same Christ our Lord.'],
              ['t', 'Answer', 'Amen.']],
    'name': {'alma': 'From the First Sunday in Advent to Candlemas, both inclusive.', 'ave': 'From Candlemas to Maundy Thursday, both exclusive.',
             'regina': 'From Easter Sunday till the Saturday after Pentecost, both inclusive.', 'salve': 'From Trinity Sunday till the Saturday before Advent Sunday, both inclusive.'},
}

C = {
    'open': [['t', 'Verse', 'Make haste, O God, to deliver me.'], ['t', 'Answer', 'Make haste to help me, O Lord.'], ['t', '', GLORIA],
             ['when', 'notsepta', [['t', '', 'Alleluia.']]],
             ['when', 'septua', [['r', 'From Septuagesima Sunday to Maundy Thursday instead of "Alleluia" is said:'],
                                 ['t', '', 'Ceaseless praise to Thee be given, O Eternal King of Heaven.']]]],
    'psr': 'Then follow at once the Psalms and Antiphons. From the First Sunday in Advent till the Sunday after the Octave of the Epiphany, and from Septuagesima Sunday till the Octave of Pentecost, (and also on all Feasts,) Five Antiphons are given, which are then said in the places here marked. During the rest of the year only Three Antiphons are said, which are given here.',
    'weekr': 'All as on Sunday, except as otherwise given here.',
    'feasts': 'The above Office, appointed for Sunday, is also said on all Feasts whatsoever, even Simples, and every day in Paschal time.',
    'capr': 'Then follows the Chapter. From the First Sunday in Advent to the Second Sunday after the Epiphany, and from Septuagesima Sunday to the Third Sunday after Pentecost, as also on all Feasts, a special Chapter is given. On the remaining Sundays the Chapter is that given here.',
    'capa': 'This answer is always made after the Chapter.',
    'wcapr': 'From Advent Sunday till the Octave of the Epiphany and from the First Sunday in Lent till the Octave of Pentecost special Chapters are given. At other times the following is said on all week-days observed as such.',
    'wcap': ['Rom. xiii. 12', 'The night is far spent, the day is at hand: let us therefore cast off the works of darkness, and let us put on the armour of light: let us walk honestly as in the day.'],
    'hymnr': 'Then follows the Hymn. From the First Sunday in Advent till the Octave of the Epiphany and from the First Sunday in Lent till the Octave of Pentecost, as also on all Feasts, a special Hymn is given. On the remaining Sundays the Hymn given here is said, except between the Octave of Pentecost and the First Sunday of October.',
    'summerr': 'The following Hymn is said from the Octave of Pentecost till the First Sunday of October.',
    'vr': 'Then is said a Verse and Answer. In Advent and from Septuagesima Sunday till the end of Paschal time, as also on all Feasts, a special Verse and Answer are given.',
    'wv': ['Thou hast satisfied us early with Thy mercy.', 'We rejoice and are glad.'],
    'benr': 'Then is said the following Song from the Gospel. It has an Antiphon, which is always special, and which is either begun or said through the first time before it, according as the Office is Double or not.',
    'bent': 'The Song of Zacharias.',
    'ben': BENEDICTUS,
    'glr': 'The Doxology, "Glory be to the Father, &c.," is said, and then the Antiphon repeated.',
    'prayer': [['r', 'Then is said:'], ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
               ['t', '', 'Let us pray.'], ['r', 'Then follows the Prayer for the day.']],
    'precesr': 'After the repetition of the Antiphon after the Song of Zacharias, on the week-days of Advent and Lent, the Ember Days, and all Vigils which are fasts, except Christmas Eve and the Eve and Ember Days of Pentecost, all kneel down, and the following prayers called the Preces are said,',
    'preces': [
        ['t', '', 'Kyrie eleison.'], ['t', 'Answer', 'Christe eleison.'], ['t', '', 'Kyrie eleison.'],
        ['r', 'Then the Lord\'s Prayer is said aloud.'],
        ['t', '', 'Our Father, Who art in heaven, Hallowed be Thy Name. Thy Kingdom come. Thy will be done on earth, as it is in heaven. Give us this day our daily bread. And forgive us our trespasses, as we forgive them that trespass against us. And lead us not into temptation;'],
        ['t', 'Answer', 'But deliver us from evil.'],
        ['t', 'Verse', 'I said: Lord, be merciful unto me.'], ['t', 'Answer', 'Heal my soul, for I have sinned against Thee.'],
        ['t', 'Verse', 'Return, O Lord, how long?'], ['t', 'Answer', 'And let it repent Thee concerning Thy servants.'],
        ['t', 'Verse', 'Let Thy mercy, O Lord, be upon us.'], ['t', 'Answer', 'According as we hope in Thee.'],
        ['t', 'Verse', 'Let Thy priests be clothed with righteousness.'], ['t', 'Answer', 'And let Thy saints shout for joy.'],
        ['t', 'Verse', 'O Lord, save the King.'], ['t', 'Answer', 'And hear us in the day when we call upon Thee.'],
        ['t', 'Verse', 'O Lord, save Thy people, and bless Thine inheritance.'], ['t', 'Answer', 'And govern them, and lift them up for ever.'],
        ['t', 'Verse', 'Remember Thy congregation.'], ['t', 'Answer', 'Which Thou hast purchased of old.'],
        ['t', 'Verse', 'Peace be within thy walls.'], ['t', 'Answer', 'And prosperity within thy palaces.'],
        ['t', 'Verse', 'Let us pray for the faithful departed.'], ['t', 'Answer', 'O Lord, grant them eternal rest, and let the everlasting light shine upon them!'],
        ['t', 'Verse', 'May they rest in peace.'], ['t', 'Answer', 'Amen.'],
        ['t', 'Verse', 'Let us pray for our absent brethren.'], ['t', 'Answer', 'O Thou my God, save Thy servants that trust in Thee.'],
        ['t', 'Verse', 'Let us pray for the sorrowful and the captives.'], ['t', 'Answer', 'Redeem them, O God of Israel, out of all their troubles.'],
        ['t', 'Verse', 'O Lord, send them help from the sanctuary.'], ['t', 'Answer', 'And strengthen them out of Zion.'],
        ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
        ['ps', '129', '130'],
        ['t', 'Verse', 'Turn us again, O Lord God of hosts!'], ['t', 'Answer', 'And cause Thy face to shine, and we shall be saved.'],
        ['t', 'Verse', 'Arise, O Christ, and help us.'], ['t', 'Answer', 'And deliver us for Thy name\'s sake.'],
        ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
        ['t', '', 'Let us pray.'],
        ['r', 'Then follows the Prayer of the Day.'],
    ],
    'commr': 'Afterwards are made any Commemorations necessary, by the Antiphon for the Song of Zacharias, the Verse and Answer after the Hymn, and the Prayer, (preceded by "Let us pray,") from the superseded Office which is to be commemorated. After which the following Common Commemorations are made, if required, according to Chapter XXXV. of the general Rubrics.',
    'comm': [
        ['when', 'cross', [
            ['r', 'On week-days the following is said before the Commemoration of the Blessed Virgin Mary.'],
            ['h', 'Commemoration of the Cross'],
            ['t', 'Antiphon', 'Through Thy Cross\'s holy sign, Jesus, guard this soul of mine, from my ghostly enemy.'],
            ['t', 'Verse', 'Let all the earth worship Thee, and sing unto Thee.'], ['t', 'Answer', 'Let them sing praises to Thy name, O Lord!'],
            ['t', '', 'Let us pray.'],
            ['t', '', 'O Lord, we beseech Thee, keep us in continual peace, whom Thou hast vouchsafed to redeem by the tree of the Holy Cross.'],
        ]],
        ['h', 'I. Commemoration of the Blessed Virgin Mary'],
        ['r', 'This Commemoration is omitted if the Office of the day be of the Blessed Virgin, or if her Little Office is to be said.'],
        ['t', 'Antiphon', 'O Holy Mary, be thou an help to the helpless, a strength to the fearful, a comfort to the sorrowful; pray for the people, plead for the clergy, make intercession for all women vowed to God; may all that keep thine holy remembrance, feel the might of thine assistance.'],
        ['when', 'notcandle', [
            ['t', 'Verse', 'Pray for us, O holy Mother of God.'], ['t', 'Answer', 'That we may be made worthy of the promises of Christ.'],
            ['t', '', 'Let us pray.'],
            ['t', '', 'Grant, we beseech Thee, O Lord God, unto all Thy servants, that they may remain continually in the enjoyment of soundness both of mind and body, and by the glorious intercession of the Blessed Mary, always a Virgin, may be delivered from present sadness, and enter into the joy of Thine Eternal gladness.'],
        ]],
        ['when', 'candle', [
            ['r', 'From the Octave of the Epiphany to Candlemas, the Antiphon is the same, but the rest is as follows:'],
            ['t', 'Verse', 'After thy delivery thou still remainest a Virgin undefiled.'], ['t', 'Answer', 'Mother of God, pray for us.'],
            ['t', '', 'Let us pray.'],
            ['t', '', 'O God, Who, by the fruitful virginity of the Blessed Mary, hast given unto mankind the rewards of everlasting life; grant, we beseech Thee, that we may continually feel the might of her intercession, through whom we have worthily received the Author of our life, our Lord Jesus Christ Thy Son.'],
        ]],
        ['h', 'II. Commemoration of St. Joseph, Patron of the Universal Church'],
        ['t', 'Antiphon', 'Jesus Himself began to be about thirty years of age, being (as was supposed) the son of Joseph.'],
        ['t', 'Verse', 'The mouth of the righteous speaketh wisdom.'], ['t', 'Answer', 'And his tongue talketh judgment.'],
        ['t', '', 'Let us pray.'],
        ['t', '', 'O God, Who, in Thine unspeakable fore-knowledge, didst choose Thy blessed servant Joseph to be the husband of Thine Own most holy Mother; mercifully grant that now that he is in heaven with Thee, we who on earth do reverence him for our defender, may worthily be holpen by the succour of his prayers to Thee on our behalf.'],
        ['h', 'III. Commemoration of the Holy Apostles, Peter and Paul'],
        ['t', 'Antiphon', 'These are glorious princes over all the earth, they loved one another in their lives, and in their death they were not divided.'],
        ['t', 'Verse', 'Their sound is gone out through all the earth.'], ['t', 'Answer', 'And their words to the ends of the world.'],
        ['t', '', 'Let us pray.'],
        ['t', '', 'O God, Whose Right Hand caught the Blessed Peter when he walked upon the water, and began to sink, and thrice delivered his fellow-Apostle Paul from the deep of the sea, when he suffered shipwreck; graciously hear us, and grant, for the sake of them both, that we also may attain unto everlasting glory.'],
        ['h', 'IV.'],
        ['r', 'Here except in the cases before mentioned, is made the Commemoration of the Titular of the Church, and of the local Patron.'],
        ['h', 'V. For Peace'],
        ['t', 'Antiphon', 'Give peace in our time, O Lord, because there is none other that fighteth for us, but only Thou, O our God.'],
        ['t', 'Verse', 'Peace be within thy walls.'], ['t', 'Answer', 'And prosperity within thy palaces.'],
        ['t', '', 'Let us pray.'],
        ['t', '', 'O God, from Whom all holy desires, all good counsels, and all just works do proceed; give unto Thy servants that peace which the world cannot give, that both our hearts may be set to obey Thy commandments, and also that by Thee we being defended from the fear of our enemies, may pass our time in rest and quietness. Through our Lord Jesus Christ, Thy Son, Who liveth and reigneth with Thee, in the unity of the Holy Ghost, one God, world without end.'],
        ['t', 'Answer', 'Amen.'],
    ],
    'crosspr': 'From the Monday after Low Sunday till the Eve of the Ascension, instead of the five preceding Commemorations, is said the following:',
    'crossp': [
        ['h', 'Paschal Commemoration of the Cross'],
        ['t', 'Antiphon', 'He That was crucified is risen from the dead, and hath redeemed us. Alleluia, Alleluia.'],
        ['t', 'Verse', 'Say among the heathen — Alleluia.'], ['t', 'Answer', 'That the Lord reigneth from the tree — Alleluia.'],
        ['t', '', 'Let us pray.'],
        ['t', '', 'O God, Who didst send Thy Son to suffer death for us upon the Cross, that Thou mightest deliver us from the power of the enemy; grant unto us Thy servants to be made partakers of His Resurrection. Through the Same our Lord Jesus Christ Thy Son, Who liveth and reigneth with Thee in the unity of the Holy Ghost, one God, world without end.'],
        ['t', 'Answer', 'Amen.'],
    ],
    'end': [
        ['r', 'After the last Prayer is said:'],
        ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
        ['t', 'Verse', 'Bless we the Lord.'], ['t', 'Answer', 'Thanks be to God.'],
        ['r', 'If Prime, or any other Office, as of the Dead, or the Little Office of the Blessed Virgin Mary, is to follow immediately, it is begun here, and what follows is not said till the end of the whole service. Otherwise the Office ends thus:'],
        ['r', 'First is said in rather a low voice:'],
        ['t', '', 'May the souls of the Faithful through the mercy of God rest in peace.'], ['t', 'Answer', 'Amen.'],
        ['r', 'Then the Lord\'s Prayer inaudibly:'],
        ['t', '', PATER],
        ['r', 'Then aloud:'],
        ['t', 'Verse', 'The Lord give us His peace.'], ['t', 'Answer', 'And life everlasting. Amen.'],
        ['r', 'Then follows one of these Four Antiphons of the Blessed Virgin Mary, according to the season of the year.'],
    ],
    'bless': [['r', 'After each of these Antiphons is said this Blessing:'],
              ['t', '', 'God\'s most mighty strength alway\nBe His people\'s staff and stay.'], ['t', 'Answer', 'Amen.']],
}

SRC = ('Lauds of the Roman Breviary, in the translation of John, Marquess of Bute, The Roman Breviary (1879), vol. 1, '
       'pp. 84–113, which is in the public domain; the hymns in Newman\'s translation. This is the Breviary of Trent as it '
       'was before the reform of 1911. The psalms and the canticles of the Old Testament are read from your Bible.')
OWN = {'On week-days the following is said before the Commemoration of the Blessed Virgin Mary.'}
# where the OCR lost a word, the reading checked against it: the scan of Tuesday's third antiphon leaves a gap between
# "will I" and "Thee" which Psalm 62:2 ("early will I seek Thee"), whose antiphon it is, fills
OCR = {'Early will I seek Thee, O God.': 'Early will I Thee, O God.'}


def texts():
    def items(xs):
        for it in xs:
            if it[0] == 't': yield it[2]
            elif it[0] == 'r' and it[1] not in OWN: yield it[1]
            elif it[0] == 'when': yield from items(it[2])
            elif it[0] == 'bute': yield it[1]; yield from (v.replace('*', '') for v in it[3])
            elif it[0] == 'cant': yield it[1]
    yield from items(C['open'])
    for a, b in SUN['ant'] + SUN['pasch']: yield a; yield b
    for g in SUN['ps']: yield from items(g)
    yield SUN['cap'][1]; yield from SUN['hymn']; yield from SUN['summer']; yield from SUN['v']
    for d in W[1:]:
        for a, b in d['ant']: yield a; yield b
        for g in d['ps']: yield from items(g)
        yield from d['hymn']; yield d['ben'].replace('*', '')
    for k in ('psr', 'weekr', 'feasts', 'capr', 'capa', 'wcapr', 'hymnr', 'summerr', 'vr', 'benr', 'bent', 'glr', 'precesr', 'commr', 'crosspr'):
        yield C[k]
    yield C['wcap'][1]; yield from C['wv']
    yield from (v.replace('*', '') for v in C['ben'])
    for k in ('open', 'prayer', 'preces', 'comm', 'crossp', 'end', 'bless'): yield from items(C[k])
    for k in ('alma', 'almaw', 'almax', 'ave', 'regina', 'salve'): yield from items(ANTHEMS[k])
    yield from ANTHEMS['name'].values()


def build():
    return '__RLAUDS(' + json.dumps({'sun': SUN, 'w': W, 'c': C, 'bvm': ANTHEMS, 'src': SRC},
                                    ensure_ascii=False, separators=(',', ':')) + ');\n'


if __name__ == '__main__':
    if len(sys.argv) == 3 and sys.argv[1] == '--verify':
        import romanvespers
        romanvespers.texts, romanvespers.OCR = texts, OCR
        sys.exit(0 if _verify(sys.argv[2]) else 1)
    s = build()
    if '--check' in sys.argv:
        if not os.path.exists(OUT) or open(OUT, encoding='utf-8').read() != s:
            sys.exit('FAIL: site/bible/romanlauds.js is out of date. Run python3 tools/romanlauds.py and commit it.')
        print('romanlauds: Lauds for the seven days of the week, from Bute\'s Breviary')
    else:
        open(OUT, 'w', encoding='utf-8').write(s)
        print('wrote %s (%d bytes)' % (OUT, len(s.encode('utf-8'))))
