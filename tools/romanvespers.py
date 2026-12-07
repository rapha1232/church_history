"""Builds site/bible/romanvespers.js: Vespers of the Roman Breviary for each day of the week, for the Pray tab's Daily
Office (src/js/office.js, #ref-office~rh, the "Vespers" hour; roadmap P1-05), in the translation of John, Marquess of
Bute, The Roman Breviary (1879), vol. 1, pp. 146-171 ("Vespers, or Evensong"), which is in the public domain, with
Newman's translations of the hymns.

  python3 tools/romanvespers.py              writes site/bible/romanvespers.js
  python3 tools/romanvespers.py --check      fails if site/bible/romanvespers.js is out of date
  python3 tools/romanvespers.py --verify F   checks every text against the archive.org OCR of the volume saved as F
                                             (https://archive.org/details/romanbre01cath, the _djvu.txt file)

The Psalter gives Vespers for each day: five psalms under five antiphons (one "Alleluia" in Paschal time), the Chapter,
the hymn of the day, the Verse, the Magnificat with its antiphon, the Prayer and the end of the office; on weekdays of
Advent and Lent and on fast days the Preces, and the common Commemorations when they are said. The psalms are not
copied here: office.js reads them from the reader's Bible, in the Hebrew numbering the Bible uses, beside the Vulgate
number Bute gives. On Sunday the Magnificat antiphon, and on every day the Prayer, are proper to the day and not in
the Psalter; in Advent, Lent, Passiontide and Paschal time and on feasts the Chapter and hymn are proper too, and the
page says so rather than guess (office.js, rvSeason). The texts are Bute's, with the OCR's broken words and misread
letters corrected (each must match a stretch of the OCR at 90% or better, as in tools/littlehours.py); his square
brackets, which mark words not in the Hebrew, are kept; his footnotes, and the national commemorations they give, are
left out.
"""
import json, os, re, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from littlehours import opening, PATER, GLORIA

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))) + '/'
OUT = R + 'site/bible/romanvespers.js'
ALL3 = 'Alleluia, Alleluia, Alleluia.'

# each day (0 Sunday .. 6 Saturday): the five antiphons [as begun before the psalm, as said after it], the psalms
# [Vulgate number, the same in the Hebrew numbering for the Bible], the hymn (stanzas) and the Magnificat antiphon
D = [
    {'name': 'Sunday', 'title': 'The Lord\'s Day',
     'ant': [['The Lord said.', 'The Lord said unto my Lord: * Sit Thou at My right hand.'],
             ['All His commandments.', 'All His commandments are sure; they stand fast for ever and ever.'],
             ['In His commandments.', 'In His commandments he delighteth greatly.'],
             ['Blessed be the Name.', 'Blessed be the Name of the Lord for evermore.'],
             ['We that live.', 'We [that live] bless the Lord.']],
     'ps': [['109', '110'], ['110', '111'], ['111', '112'], ['112', '113'], ['113', '114; 115']],
     'hymn': ['Father of Lights, by Whom each day\nIs kindled out of night,\nWho, when the heavens were made, didst lay\nTheir rudiments in light;',
              'Thou, Who didst bind and blend in one\nThe glistening morn and evening pale,\nHear Thou our plaint, when light is gone,\nAnd lawlessness and strife prevail.',
              'Hear, lest the whelming weight of crime\nWreck us with life in view;\nLest thoughts and schemes of sense and time\nEarn us a sinner\'s due.',
              'So may we knock at Heaven\'s door,\nAnd strive the immortal prize to win,\nContinually and evermore\nGuarded without and pure within.',
              'Grant this, O Father, Only Son,\nAnd Spirit, God of grace,\nTo Whom all worship shall be done\nIn every time and place. Amen.'],
     'mag': None},
    {'name': 'Monday', 'title': 'The Second Day of the Week',
     'ant': [['The Lord hath inclined.', 'The Lord hath inclined His ear unto me.'],
             ['I believed.', 'I believed, therefore have I spoken.'],
             ['O praise.', 'O praise the Lord, all ye nations.'],
             ['I cried.', 'I cried, and He heard me.'],
             ['From whence cometh.', 'From whence cometh my help.']],
     'ps': [['114', '116:1-9'], ['115', '116:10-19'], ['116', '117'], ['119', '120'], ['120', '121']],
     'hymn': ['Lord of unbounded space,\nWho, lest the sky and main\nShould mix, and heaven should lose its place,\nDidst the rude waters chain;',
              'Parting the moist and rare,\nThat rills on earth might flow\nTo soothe the angry flame, whene\'er\nIt ravens from below;',
              'Pour on us of Thy grace\nThe everlasting spring;\nLest our frail steps renew the trace\nOf the ancient wandering.',
              'May faith in lustre grow,\nAnd rear her star in heaven,\nPaling all sparks of earth below\nUnquenched by damps of even.',
              'Grant it, O Father, Son,\nAnd Holy Spirit of grace,\nTo Whom be glory, Three in One,\nIn every time and place. Amen.'],
     'mag': 'My soul doth magnify the Lord, * for God hath regarded my lowliness.'},
    {'name': 'Tuesday', 'title': 'The Third Day of the Week',
     'ant': [['Let us go.', 'Let us go with gladness into the house of the Lord.'],
             ['O Thou That dwellest.', 'O Thou That dwellest in the heavens, have mercy upon us.'],
             ['Our help.', 'Our help is in the name of the Lord.'],
             ['Do good, O Lord.', 'Do good, O Lord, to the good, and to them that are upright in their hearts.'],
             ['We were like.', 'We were like them that come again from sickness.']],
     'ps': [['121', '122'], ['122', '123'], ['123', '124'], ['124', '125'], ['125', '126']],
     'hymn': ['All-bountiful Creator, Who,\nWhen Thou didst mould the world, didst drain\nThe waters from the mass, that so\nEarth might immovable remain;',
              'That its dull clods it might transmute\nTo golden flowers in vale or wood,\nTo juice of thirst-allaying fruit,\nAnd grateful herbage spread for food;',
              'Wash Thou our smarting wounds and hot,\nIn the cool freshness of Thy grace;\nTill tears start forth the past to blot,\nAnd cleanse and calm Thy holy place,',
              'Till we obey Thy full behest,\nShun the world\'s tainted touch and breath,\nJoy in what highest is and best,\nAnd gain a spell to baffle death.',
              'Grant it, O Father, Only Son,\nAnd Holy Spirit, God of grace,\nTo Whom all glory, Three in One,\nBe given in every time and place. Amen.'],
     'mag': 'Let my spirit rejoice * in God my Saviour.'},
    {'name': 'Wednesday', 'title': 'The Fourth Day of the Week',
     'ant': [['He shall not be ashamed.', 'He shall not be ashamed when he speaketh with his enemies in the gate.'],
             ['Blessed.', 'Blessed is every one that feareth the Lord.'],
             ['Many a time.', 'Many a time have they afflicted me from my youth up.'],
             ['Out of the depths.', 'Out of the depths have I cried unto Thee, O Lord.'],
             ['Let Israel hope.', 'Let Israel hope in the Lord.']],
     'ps': [['126', '127'], ['127', '128'], ['128', '129'], ['129', '130'], ['130', '131']],
     'hymn': ['O Lord, Who throned in the holy height,\nThrough plains of ether didst diffuse\nThe dazzling beams of light,\nIn soft transparent hues;',
              'Who didst, on the fourth day, in heaven,\nLight the fierce cresset of the sun,\nAnd the meek moon at even,\nAnd stars that wildly run;',
              'That they might mark and arbitrate\n\'Twixt alternating night and day,\nAnd tend the train sedate\nOf months upon their way;',
              'Clear, Lord, the brooding night within,\nAnd clean these hearts for Thy abode,\nUnlock the spell of sin,\nCrumble its giant load.',
              'Grant it, O Father, Only Son,\nAnd Holy Spirit, God of grace,\nTo Whom all praise be done\nIn every time and place. Amen.'],
     'mag': 'The Lord hath regarded * my lowliness, and He That is mighty hath done in me great things.'},
    {'name': 'Thursday', 'title': 'The Fifth Day of the Week',
     'ant': [['And all.', 'And all his meekness.'],
             ['Behold.', 'Behold, how good and how pleasant it is for brethren to dwell together in unity.'],
             ['Whatsoever.', 'Whatsoever the Lord pleased, that did He.'],
             ['For His mercy.', 'For His mercy endureth for ever.'],
             ['Sing us one of the songs.', 'Sing us one of the songs of Zion.']],
     'ps': [['131', '132'], ['132', '133'], ['134', '135'], ['135', '136'], ['136', '137']],
     'hymn': ['O God, Who hast given\nThe sea and the sky,\nTo fish and to bird\nFor a dwelling to keep,\nBoth sons of the waters,\nOne low and one high,\nAmbitious of heaven,\nOr sunk in the deep;',
              'Save, Lord, Thy servants,\nWhom Thou hast new made\nIn a laver of blood\nLest they trespass and die;\nLest pride should elate,\nOr sin should degrade,\nAnd they stumble on earth,\nOr be dizzied on high.',
              'To the Father and Son,\nAnd the Spirit be done,\nNow and always,\nGlory and praise. Amen.'],
     'mag': 'O God, * show strength with Thine arm: put down the mighty, and exalt them of low degree.'},
    {'name': 'Friday', 'title': 'The Sixth Day of the Week',
     'ant': [['Before the Angels.', 'Before the Angels will I sing praise unto Thee, O my God.'],
             ['O Lord.', 'O Lord, Thou hast searched me and known me.'],
             ['Preserve me.', 'Preserve me, O Lord, from the wicked man.'],
             ['Lord.', 'Lord, I cry unto Thee, hear me.'],
             ['O Lord, let my portion.', 'O Lord, let my portion be in the land of the living.']],
     'ps': [['137', '138'], ['138', '139'], ['139', '140'], ['140', '141'], ['141', '142']],
     'hymn': ['Whom all obey,—\nMaker of man! Who from Thy height\nBadest the dull earth bring to light\nAll creeping things, and the fierce might\nOf beasts of prey;—',
              'And the huge make\nOf wild or gentler animal,\nSpringing from nothing at Thy call,\nTo serve in their due time, and all\nFor sinners\' sake;',
              'Shield us from ill!\nCome it by passion\'s sudden stress,\nLurk in our mind\'s habitual dress,\nOr through our actions seek to press\nUpon our will.',
              'Vouchsafe the prize\nOf sacred joy\'s perpetual mood,\nAnd service-seeking gratitude,\nAnd love to quell each strife or feud,\nIf it arise.',
              'Grant it, O Lord!\nTo Whom, the Father, Only Son,\nAnd Holy Spirit, Three in One,\nIn heaven and earth all praise be done\nWith one accord. Amen.'],
     'mag': 'He hath put down the mighty, * that persecute His Saints: and hath exalted them of low degree, that confess His Christ.'},
    {'name': 'Saturday', 'title': 'The Sabbath',
     'ant': [['Blessed.', 'Blessed be the Lord my God.'],
             ['Every day.', 'Every day will I bless Thee, O Lord.'],
             ['While I live.', 'While I live will I praise the Lord.'],
             ['Let the praise of our God.', 'Let the praise of our God be pleasant.'],
             ['Praise the Lord.', 'Praise the Lord, O Jerusalem.']],
     'ps': [['143', '144'], ['144', '145'], ['145', '146'], ['146', '147:1-11'], ['147', '147:12-20']],
     'hymn': ['The red sun is gone,\nThou Light of the heart,\nBlessed Three, Holy One,\nTo Thy servants a sun\nEverlasting impart.',
              'There were Lauds in the morn,\nHere are Vespers at even:\nOh, may we adorn\nThy Temple new born\nWith our voices in Heaven.',
              'To the Father be praise,\nAnd praise to the Son,\nAnd the Spirit always,\nWhile the infinite days\nOf eternity run. Amen.'],
     'mag': 'God hath holpen His servant Israel: * as He spake to Abraham and to his seed, to exalt them of low degree for ever and ever.'},
]

MAGNIFICAT = [
    'My soul * doth magnify the Lord:',
    'And my spirit hath rejoiced * in God my Saviour.',
    'For He hath regarded the lowliness of His handmaiden: * for, behold, from henceforth all generations shall call me blessed.',
    'For He That is Mighty hath done to me great things: * and holy is His name.',
    'And His mercy is on them that fear Him, * from generation to generation.',
    'He hath showed strength with His arm: * He hath scattered the proud in the imagination of their heart.',
    'He hath put down the mighty from their seat, * and exalted them of low degree.',
    'He hath filled the hungry with good things, * and the rich He hath sent empty away.',
    'He hath holpen His servant Israel, * in remembrance of His mercy:',
    'As He spake to our fathers, * to Abraham, and to his seed for ever.',
]

C = {
    'psr': 'Then follow the Psalms. They are said under Five Antiphons, except in Paschal time when there is only one, and when these are not specially given, those given here are used.',
    'paschant': 'Alleluia.',
    'pasch3': ALL3,
    'capr': 'Then follows the Chapter. When a special one is not given, the following is used:',
    'cap': ['2 Cor. i. 3', 'Blessed be God, even the Father of our Lord Jesus Christ, the Father of mercies, and the God of all comfort, Who comforteth us in all our tribulation.'],
    'capa': 'This Answer is always made after the Chapter.',
    'hymnr': 'Then follows the Hymn. When a special one is not given, the following is used:',
    'vr': 'Then is said a Verse and Answer. If a special one is not given the following is used:',
    'v': ['Let my prayer, O Lord, be set forth.', 'As incense before Thee.'],
    'magr': 'Then is said the following Canticle from the Gospel. It has an Antiphon which is always special; and which is either begun or said through the first time before it, according as the Office is Double or not.',
    'magt': 'The Song of the Blessed Virgin Mary.',
    'mag': MAGNIFICAT,
    'glr': 'The Hymn, "Glory be to the Father, &c.," is said, and then the Antiphon repeated.',
    'prayer': [
        ['r', 'Then is said:'],
        ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
        ['t', '', 'Let us pray.'],
        ['r', 'Then follows the Prayer for the day, at the end of which is answered:'],
        ['t', 'Answer', 'Amen.'],
    ],
    'precesr': 'After the repetition of the Antiphon after the Song of the Blessed Virgin, on the Week-days of Advent and Lent, the Ember Days, and all Vigils which are Fasts, except Christmas Eve, and the Eve and Ember Days of Pentecost, all kneel down, and the following prayers, called the Preces, are said.',
    'preces': [
        ['t', '', 'Kyrie eleison.'], ['t', 'Answer', 'Christe eleison.'], ['t', '', 'Kyrie eleison.'],
        ['r', 'Then the Lord\'s Prayer is said aloud:'],
        ['t', '', 'Our Father, Who art in heaven, Hallowed be Thy Name. Thy kingdom come. Thy will be done on earth, as it is in heaven. Give us this day our daily bread. And forgive us our trespasses, as we forgive them that trespass against us. And lead us not into temptation.'],
        ['t', 'Answer', 'But deliver us from evil.'],
        ['t', 'Verse', 'I said: Lord, be merciful unto me.'], ['t', 'Answer', 'Heal my soul, for I have sinned against Thee.'],
        ['t', 'Verse', 'Return, O Lord, how long?'], ['t', 'Answer', 'And let it repent Thee concerning Thy servants.'],
        ['t', 'Verse', 'Let Thy mercy, O Lord, be upon us.'], ['t', 'Answer', 'According as we hope in Thee.'],
        ['t', 'Verse', 'Let Thy priests be clothed with righteousness.'], ['t', 'Answer', 'And let Thy Saints shout for joy.'],
        ['t', 'Verse', 'O Lord, save the King.'], ['t', 'Answer', 'And hear us in the day when we call upon Thee.'],
        ['t', 'Verse', 'O Lord, save Thy people, and bless Thine inheritance.'], ['t', 'Answer', 'And govern them, and lift them up for ever.'],
        ['t', 'Verse', 'Remember Thy congregation.'], ['t', 'Answer', 'Which Thou hast purchased of old.'],
        ['t', 'Verse', 'Peace be within thy walls.'], ['t', 'Answer', 'And prosperity within thy palaces.'],
        ['t', 'Verse', 'Let us pray for the Faithful departed.'], ['t', 'Answer', 'O Lord, grant them eternal rest, and let the everlasting light shine upon them.'],
        ['t', 'Verse', 'May they rest in peace.'], ['t', 'Answer', 'Amen.'],
        ['t', 'Verse', 'Let us pray for our absent brethren.'], ['t', 'Answer', 'O Thou my God, save Thy servants that trust in Thee.'],
        ['t', 'Verse', 'Let us pray for the sorrowful and the captive.'], ['t', 'Answer', 'Redeem them, O God of Israel, out of all their troubles.'],
        ['t', 'Verse', 'O Lord, send them help from the sanctuary.'], ['t', 'Answer', 'And strengthen them out of Zion.'],
        ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
        ['ps', '50', '51'],
        ['t', '', GLORIA],
        ['t', 'Verse', 'Turn us again, O Lord God of hosts.'], ['t', 'Answer', 'And cause Thy face to shine, and we shall be saved.'],
        ['t', 'Verse', 'Arise, O Christ, and help us.'], ['t', 'Answer', 'And deliver us for Thy Name\'s sake.'],
        ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
        ['t', '', 'Let us pray.'],
        ['r', 'Here follows the Prayer of the day.'],
    ],
    'commr': 'Afterwards are made any Commemorations necessary, by the Antiphon for the Song of the Blessed Virgin, the Verse and Answer after the Hymn, and the Prayer, (preceded by "Let us pray,") from the superseded Office which is to be commemorated. After which the following common Commemorations are made, if required, according to Chapter XXXV. of the general Rubrics.',
    'comm': [
        ['when', 'cross', [
            ['r', 'On week-days the following is said before the Commemoration of the Blessed Virgin Mary.'],
            ['h', 'Commemoration of the Cross'],
            ['t', 'Antiphon', 'Through Thy Cross\'s holy sign, Jesus, guard this soul of mine, from my ghostly enemy.'],
            ['t', 'Verse', 'Let all the earth worship Thee, and sing unto Thee.'], ['t', 'Answer', 'Let them sing praises to Thy name, O Lord.'],
            ['t', '', 'Let us pray.'],
            ['t', '', 'O Lord, we beseech Thee, keep us in continual peace, whom Thou hast vouchsafed to redeem by the tree of the Holy Cross.'],
        ]],
        ['h', 'I. Commemoration of the Blessed Virgin Mary'],
        ['r', 'This Commemoration is omitted if the Office of the day be of the Blessed Virgin, or if her Little Office is to be said.'],
        ['t', 'Antiphon', 'O Holy Mary, be thou an help to the helpless, a strength to the fearful, a comfort to the sorrowful; pray for the people, plead for the clergy, make intercession for all women vowed to God; may all that keep thine holy remembrance, feel the might of thine assistance.'],
        ['when', 'notcandle', [
            ['t', 'Verse', 'Pray for us, O holy Mother of God.'], ['t', 'Answer', 'That we may be made worthy of the promises of Christ.'],
            ['t', '', 'Let us pray.'],
            ['t', '', 'Grant, we beseech Thee, O Lord God, unto all Thy servants, that they may remain continually in the enjoyment of soundness both of mind and body, and by the glorious intercession of the Blessed Mary, always a Virgin, may be delivered from present sadness, and enter into the joy of Thine eternal gladness.'],
        ]],
        ['when', 'candle', [
            ['r', 'From the Octave of the Epiphany to Candlemas, the Antiphon is the same, but the rest is as follows:'],
            ['t', 'Verse', 'After thy delivery thou still remainest a Virgin undefiled.'], ['t', 'Answer', 'Mother of God, pray for us.'],
            ['t', '', 'Let us pray.'],
            ['t', '', 'O God, Who, by the fruitful virginity of the Blessed Mary, hast given unto mankind the rewards of everlasting life; grant, we beseech Thee, that we may continually feel the might of her intercession, through whom we have worthily received the Author of our life, our Lord Jesus Christ Thy Son.'],
        ]],
        ['h', 'II. Commemoration of St. Joseph, Patron of the Universal Church'],
        ['t', 'Antiphon', 'Behold a faithful and wise servant whom his Lord hath made ruler over His household.'],
        ['t', 'Verse', 'Glory and riches shall be in his house.'], ['t', 'Answer', 'And his righteousness endureth for ever.'],
        ['t', '', 'Let us pray.'],
        ['t', '', 'O God, Who, in Thine unspeakable foreknowledge, didst choose Thy blessed servant Joseph to be the husband of Thine Own most holy Mother; mercifully grant that now that he is in heaven with Thee, we who on earth do reverence him for our defender, may worthily be holpen by the succour of his prayers to Thee on our behalf.'],
        ['h', 'III. Commemoration of the Holy Apostles Peter and Paul'],
        ['t', 'Antiphon', 'Peter the Apostle and Paul the Teacher of the Gentiles have taught us Thy law, O Lord.'],
        ['t', 'Verse', 'Thou shalt make them princes over all the earth.'], ['t', 'Answer', 'They shall be mindful of Thy Name, [O Lord.]'],
        ['t', '', 'Let us pray.'],
        ['t', '', 'O God, Whose Right Hand caught the Blessed Peter when he walked upon the water, and began to sink, and thrice delivered his fellow-Apostle Paul from the deep of the sea, when he suffered shipwreck; graciously hear us, and grant, for the sake of them both, that we also may attain unto everlasting glory.'],
        ['h', 'IV.'],
        ['r', 'Here is made the Commemoration of the Titular of the Church, and of the local Patron.'],
        ['h', 'V. For Peace'],
        ['t', 'Antiphon', 'Give peace in our time, O Lord, because there is none other that fighteth for us, but only Thou, O our God.'],
        ['t', 'Verse', 'Peace be within thy walls.'], ['t', 'Answer', 'And prosperity within thy palaces.'],
        ['t', '', 'Let us pray.'],
        ['t', '', 'O God, from Whom all holy desires, all good counsels, and all just works do proceed; give unto Thy servants that peace which the world cannot give, that both our hearts may be set to obey Thy commandments, and also that by Thee we being defended from the fear of our enemies, may pass our time in rest and quietness. Through our Lord Jesus Christ, Thy Son, Who liveth and reigneth with Thee, in the unity of the Holy Ghost, one God, world without end.'],
        ['t', 'Answer', 'Amen.'],
    ],
    'crosspr': 'From the Monday after Low Sunday till Rogation Tuesday, instead of the five preceding Commemorations, is said the following:',
    'crossp': [
        ['h', 'Paschal Commemoration of the Cross'],
        ['t', 'Antiphon', 'Jesus, our triumphant Head,\nOn the Cross\'s transom dread\nThe Hands of power and mercy spread\nThat brake the prison of the dead. Alleluia.'],
        ['t', 'Verse', 'Say among the heathen — Alleluia.'], ['t', 'Answer', 'That the Lord reigneth from the tree — Alleluia.'],
        ['t', '', 'Let us pray.'],
        ['t', '', 'O God, Who didst send Thy Son to suffer death for us upon the Cross, that Thou mightest deliver us from the power of the enemy; grant unto us Thy servants to be made partakers of His Resurrection. Through the Same our Lord Jesus Christ Thy Son, Who liveth and reigneth with Thee in the unity of the Holy Ghost, one God, world without end.'],
        ['t', 'Answer', 'Amen.'],
    ],
    'end': [
        ['r', 'After the last Prayer is said:'],
        ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
        ['t', 'Verse', 'Bless we the Lord.'], ['t', 'Answer', 'Thanks be to God.'],
        ['r', 'Then is said in rather a low voice,'],
        ['t', '', 'May the souls of the Faithful, through the mercy of God, rest in peace.'], ['t', 'Answer', 'Amen.'],
        ['r', 'Then, unless Compline follow, the Lord\'s Prayer inaudibly:'],
        ['t', '', PATER],
    ],
    # Saturday: the Vespers of the Sunday that follows
    'satcapr': 'From Advent Sunday till the Octave of the Epiphany, and from Septuagesima Sunday till the Octave of Pentecost special Chapters are given. At other times the following is said:',
    'satcap': ['Rom. xi. 33', 'O the depth of the riches and wisdom and knowledge of God: how unsearchable are His judgments and His ways past finding out!'],
    'sathymnr': 'The following Hymn and Verse and Answer is used during the same seasons as the above Chapter, and likewise from Septuagesima to Lent.',
    'satv': ['Let the evening prayer ascend unto Thee, O Lord.', 'And let there descend upon us Thy mercy.'],
    'satmagr': 'The following Antiphon is said only from the Octave of the Epiphany till Septuagesima.',
    'satprayer': 'Prayer of the succeeding Sunday.',
    'feasts': 'The above Office, appointed for Sundays, is also, speaking in a general sense, used on all Feasts above the rank of Simples.',
    'weekr': 'All as on Sunday, except as otherwise given here.',
    'simple': 'If the Vespers of a Simple Feast be kept on a week-day, the Office is of the Feast from the Chapter inclusive.',
}

SRC = ('Vespers of the Roman Breviary, in the translation of John, Marquess of Bute, The Roman Breviary (1879), vol. 1, '
       'pp. 146–171, which is in the public domain; the hymns in Newman\'s translation. This is the Breviary of Trent as it '
       'was before the reform of 1911. The psalms are read from your Bible.')
# written for this edition, not quoted: Bute gives the week-day rubrics day by day ("If the Vespers of a Simple Feast
# be kept on a Monday..."), and the Cross before the Blessed Virgin "when Suffrages are said"; shortened here
OWN = {C['simple'], 'On week-days the following is said before the Commemoration of the Blessed Virgin Mary.'}
# where the OCR lost letters, the reading checked against it (Bute's own wording earlier in the volume, "First is
# said in rather a low voice", shows what the gap held)
OCR = {'Then is said in rather a low voice,': 'Then id in rather a low voice,'}


def texts():
    def items(xs):
        for it in xs:
            if it[0] == 't': yield it[2]
            elif it[0] == 'r' and it[1] not in OWN: yield it[1]
            elif it[0] == 'when': yield from items(it[2])
    yield from items(opening('Vespers'))
    for d in D:
        for a, b in d['ant']: yield a; yield b
        yield from d['hymn']
        if d['mag']: yield d['mag'].replace('*', '')
    for k in ('psr', 'capr', 'capa', 'hymnr', 'vr', 'magr', 'magt', 'glr', 'precesr', 'commr', 'crosspr', 'satcapr', 'sathymnr',
              'satmagr', 'satprayer', 'feasts', 'weekr'):
        yield C[k]
    yield C['cap'][1]; yield C['satcap'][1]
    yield from C['v']; yield from C['satv']
    yield from (v.replace('*', '') for v in C['mag'])
    for k in ('prayer', 'preces', 'comm', 'crossp', 'end'): yield from items(C[k])


def verify(path):
    from liturgies import best, letters
    t = letters(re.sub(r'-\s*\n\s*', '', open(path, encoding='utf-8', errors='replace').read()))
    bad = n = 0
    seen = set()
    for x in texts():
        if x in seen: continue
        seen.add(x); n += 1
        q = letters(OCR.get(x, x))
        parts = [p for p in (q[i:i + 300] for i in range(0, len(q), 300)) if len(p) > 25] or [q]
        for p in parts:
            r = best(p, t)
            if r < .9 and len(p) >= 30:
                r = max([min(best(p[:k], t), best(p[k:], t)) for k in range(15, len(p) - 14, 3)] or [r])
            if r < .9 and p is parts[0]:
                r = max(r, best(p[3:], t))  # a drop capital the OCR misread
            if r < .9:
                bad += 1; print('NOT FOUND (%.2f): %s' % (r, x[:90])); break
    print('%d texts, %d not found' % (n, bad))
    return not bad


def build():
    return '__RVESP(' + json.dumps({'d': D, 'c': C, 'open': opening('Vespers'), 'src': SRC},
                                   ensure_ascii=False, separators=(',', ':')) + ');\n'


if __name__ == '__main__':
    if len(sys.argv) == 3 and sys.argv[1] == '--verify':
        sys.exit(0 if verify(sys.argv[2]) else 1)
    s = build()
    if '--check' in sys.argv:
        if not os.path.exists(OUT) or open(OUT, encoding='utf-8').read() != s:
            sys.exit('FAIL: site/bible/romanvespers.js is out of date. Run python3 tools/romanvespers.py and commit it.')
        print('romanvespers: Vespers for the seven days of the week, from Bute\'s Breviary')
    else:
        open(OUT, 'w', encoding='utf-8').write(s)
        print('wrote %s (%d bytes)' % (OUT, len(s.encode('utf-8'))))
