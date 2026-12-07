"""Builds site/bible/romanmattins.js: Mattins of the Roman Breviary for each day of the week, for the Pray tab's Daily
Office (src/js/office.js, #ref-office~rh, the "Mattins" hour; roadmap P1-05), in the translation of John, Marquess of
Bute, The Roman Breviary (1879), vol. 1, the Psalter, pp. 1-83 ("Mattins, or Morning Prayer"), with the Absolutions and
Blessings from the summary before it, which is in the public domain, with Newman's translations of the hymns.

  python3 tools/romanmattins.py              writes site/bible/romanmattins.js
  python3 tools/romanmattins.py --check      fails if site/bible/romanmattins.js is out of date
  python3 tools/romanmattins.py --verify F   checks every text against the archive.org OCR of the volume saved as F
                                             (https://archive.org/details/romanbre01cath, the _djvu.txt file)

Sunday Mattins have three Nocturns: Psalms 1-3, 6-14 under three antiphons, then three psalms in each of the other
two (15-17 and 18-20), each Nocturn with its Verse, Absolution, three Blessings and three Lessons, and the Te Deum
after the ninth. On weekdays one Nocturn of twelve psalms under six antiphons and three Lessons. Before them the
Invitatory with Psalm 94 (95), "O come, let us sing unto the Lord", which Bute gives in full and which is kept here,
as the Breviary's text of it differs from the Bible's; then the hymn. The psalms are not copied: office.js reads them
from the reader's Bible (in the Hebrew numbering, with Bute's number shown). The Lessons and Responsories are proper to
the day (Scripture of the season, or the saint) and are in the Proper of the Breviary, not the Psalter: the page names
them and does not give them, as it does for the other proper parts (office.js, mmSeason). The texts are Bute's, with
the OCR's broken words and misread letters corrected (each must match a stretch of the OCR at 90% or better, as in
tools/littlehours.py); his footnotes, the Common of Saints that follows each weekday, and the rubrics for saying the
first words of a psalm with its antiphon are left out.
"""
import json, os, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from littlehours import PATER, AVE, GLORIA, CREED_AP
from romanvespers import verify as _verify

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))) + '/'
OUT = R + 'site/bible/romanmattins.js'


def heb(v):
    """the Hebrew number of a Vulgate psalm of Mattins (1-108)"""
    v = int(v)
    return '9; 10' if v == 9 else str(v if v < 9 else v + 1)


def ps(*vs):
    return [['ps', str(v), heb(v)] for v in vs]


OPEN = [
    ['r', 'Before Mattins, and every other Hour, except Lauds and Compline, there is said inaudibly'],
    ['t', '', PATER], ['t', '', AVE],
    ['r', 'At the beginning of Mattins and Prime, and at the end of Compline, is then said inaudibly the Apostles\' Creed.'],
    ['t', '', CREED_AP],
    ['r', 'Then is said aloud:'],
    ['t', 'Verse', 'O Lord, open Thou my lips.'], ['t', 'Answer', 'And my mouth shall show forth Thy praise.'],
    ['t', 'Verse', 'Make haste, O God, to deliver me.'], ['t', 'Answer', 'Make haste to help me, O Lord.'],
    ['t', '', GLORIA],
    ['when', 'notsepta', [['t', '', 'Alleluia.']]],
    ['when', 'septua', [['r', 'From Septuagesima Sunday to Maundy Thursday instead of Alleluia is said:'],
                        ['t', '', 'Ceaseless praise to Thee be given, O Eternal King of heaven.']]],
]

# Psalm 94 as Bute gives it at Mattins; the Invitatory is said whole (w) or its second half (h) between the parts
VENITE = [
    'O come, let us sing unto the Lord, let us make a joyful noise to the God of our Salvation: let us come before His presence with thanksgiving, and make a joyful noise unto Him with psalms.',
    'For the Lord is a great God, and a great King above all gods: in His hand are the inmost depths of the earth; and the heights of the hills are His also.',
    'For the sea is His, and He made it: and His hands formed the dry land: O come, let us worship and fall down; let us kneel before the Lord our Maker. For He is the Lord our God; and we are the people of His pasture, and the sheep of His hand.',
    'To-day if ye will hear His voice, harden not your heart; as in "the Provocation," and as in the day of "Temptation" in the wilderness: when your fathers tempted Me, and proved Me, although they had seen My works.',
    'Forty years long was I grieved with that generation, and said, It is a people that do err in their heart, and they have not known My ways: unto whom I sware in My wrath that they should not enter into My rest.',
    GLORIA,
]
VENITE_R = ['w', 'h', 'w', 'h', 'w', 'h', 'w']  # after each part, and the whole once more at the end

ABS = [
    'Graciously hear, O Lord Jesus Christ, the prayers of Thy servants, and have mercy upon us: Who livest and reignest with the Father, and the Holy Ghost, world without end.',
    'May His loving-kindness and mercy help us, Who liveth and reigneth with the Father, and the Holy Ghost, world without end.',
    'May the Almighty and merciful Lord loose us from the bonds of our sins.',
]
BLESS = [
    'May the Eternal Father bless us\nWith an everlasting blessing.',
    'May the Son the Sole-begotten\nMercifully bless and keep us.',
    'May the grace of God the Spirit\nAll our heart and mind enlighten.',
    'God the Father Omnipotent,\nBe to us merciful and clement.',
    'May Christ to all His people give,\nFor ever in His sight to live.',
    'May the Spirit\'s fire Divine\nIn our hearts enkindled shine.',
    'May the Gospel\'s holy lection\nBe our safety and protection.',
    'God\'s most mighty strength alway\nBe His people\'s staff and stay.',
    'May He that is the Angels\' King\nTo that high realm His people bring.',
]
BLESS_W = 'May His blessing be upon us\nWho doth live and reign for ever.'

TEDEUM = [
    'We praise Thee, O God: we acknowledge Thee to be the Lord.',
    'All the earth doth worship Thee, the Father everlasting.',
    'To Thee all Angels cry aloud, the heavens, and all the Powers therein.',
    'To Thee Cherubim and Seraphim continually do cry:',
    'Holy, Holy, Holy Lord God of Sabaoth.',
    'Heaven and earth are full of the majesty of Thy glory.',
    'The glorious company of the Apostles praise Thee:',
    'The goodly fellowship of the Prophets praise Thee:',
    'The white-robed army of Martyrs praise Thee:',
    'The holy Church throughout all the world doth acknowledge Thee:',
    'The Father of an infinite Majesty:',
    'Thine honourable, true and Only Son:',
    'Also the Holy Ghost, the Comforter.',
    'Thou art the King of glory, O Christ!',
    'Thou art the everlasting Son of the Father.',
    'When Thou tookest upon Thee to deliver man, Thou didst not abhor the Virgin\'s womb:',
    'When Thou hadst overcome the sharpness of death, Thou didst open the kingdom of heaven to all believers:',
    'Thou sittest at the right hand of God, in the glory of the Father:',
    'We believe that Thou shalt come to be our Judge:',
    'We therefore pray Thee, help Thy servants, whom Thou hast redeemed with Thy precious Blood.',
    'Make them to be numbered with Thy Saints in glory everlasting.',
    'O Lord, save Thy people, and bless Thine inheritance.',
    'Govern them, and lift them up for ever.',
    'Day by day we magnify Thee;',
    'And we worship Thy name, ever world without end.',
    'Vouchsafe, O Lord, this day, to keep us without sin.',
    'Have mercy upon us, O Lord, have mercy upon us.',
    'O Lord, let Thy mercy lighten upon us, as our trust is in Thee.',
    'O Lord, in Thee have I trusted: let me never be confounded.',
]

# the Verse after the psalms: [advent, lent, passion, pasch] for each Sunday Nocturn; the weekdays take those of
# the first (Monday, Thursday), second (Tuesday, Friday) or third Nocturn (Wednesday, Saturday) with their own for the year
VS = [
    {'advent': ['Out of Zion, the Perfection of beauty.', 'Our God shall come manifestly.'],
     'year': ['I have remembered Thy name, O Lord, in the night.', 'And have kept Thy law.'],
     'lent': ['He hath delivered me from the snare of the fowler.', 'And from the noisome pestilence.'],
     'passion': ['O God, deliver my soul from the sword.', 'And my darling from the power of the dog.'],
     'pasch': ['The Lord is risen from the grave, Alleluia.', 'Who hung for us upon the tree, Alleluia.']},
    {'advent': ['Send forth the Lamb, O Lord, the ruler of the land.', 'From the "Rock" of the wilderness unto the mount of the daughter of Zion.'],
     'year': ['For Thou lightest my candle, O Lord.', 'My God, enlighten my darkness.'],
     'lent': ['He shall cover thee with His wings.', 'And under His feathers shalt thou trust.'],
     'passion': ['O Lord, save me from the lion\'s mouth.', 'And mine affliction from the horns of the unicorns.'],
     'pasch': ['The Lord is risen indeed. Alleluia.', 'And hath appeared unto Simon, Alleluia.']},
    {'advent': ['The Lord cometh out of His holy place.', 'He will come and save His people.'],
     'year': ['Be Thou exalted, O Lord, in Thine own strength.', 'We will sing and praise Thy power.'],
     'lent': ['His truth shall be thy shield.', 'Thou shalt not be afraid for the terror by night.'],
     'passion': ['Take not away my soul with sinners, O God!', 'Nor my life with bloody men.'],
     'pasch': ['The disciples were glad, Alleluia.', 'When they saw the Lord, Alleluia.']},
]

SUN = {
    'bless2': 'May the Son the Sole-begotten\nMercifully bless and help us.',  # so at Sunday Mattins; "keep" in the summary
    'inv': 'Let us worship the Lord, for * He is our Maker.',
    'invr': 'The Invitatory here given is said from the Octave of the Epiphany to Septuagesima Sunday, and from the Octave of Pentecost to Advent Sunday.',
    'hymnr': 'The following Hymn is then said, from the Octave of the Epiphany to the First Sunday in Lent, and from the first Sunday of October to Advent.',
    'hymn': ['To-day the Blessed Three in One\nBegan the earth and skies;\nTo-day a Conqueror, God the Son,\nDid from the grave arise;\nWe too will wake, and, in despite\nOf sloth and languor, all unite,\nAs Psalmists bid, through the dim night\nWaiting with wistful eyes.',
             'So may He hear, and heed each vow,\nAnd prayer to Him addrest;\nAnd grant an instant cleansing now,\nA future glorious rest.\nSo may He plentifully shower,\nOn all who hymn His love and power,\nIn this most still and sacred hour,\nHis sweetest gifts and best.',
             'Father of purity and light!\nThy presence if we win,\n\'Twill shield us from the deeds of night\nThe burning darts of sin;\nLest aught defiled or dissolute\nRelax our bodies or imbrute,\nAnd fires eternal be the fruit\nOf fire now lit within.',
             'Fix in our hearts, Redeemer dear,\nThe ever-gushing spring\nOf grace to cleanse, of life to cheer\nSouls sick and sorrowing.\nThee, bounteous Father, we entreat,\nAnd only Son, awful and sweet,\nAnd life-creating Paraclete,\nThe Everlasting King.\nAmen.'],
    'summerr': 'Instead of the foregoing the following Hymn is said from the Octave of Pentecost to the first Sunday of October.',
    'summer': ['Let us arise and watch by night,\nAnd meditate always;\nAnd chant as in our Maker\'s sight,\nUnited hymns of praise.',
               'So singing with the saints in bliss,\nWith them we may attain\nLife everlasting after this,\nAnd heaven for earthly pain.',
               'Grant this, O Father, Only Son,\nAnd Spirit, God of grace,\nTo whom all worship shall be done\nIn every time and place.\nAmen.'],
    'n': [
        {'name': 'First Nocturn, or Watch of the Night',
         'ps': [ps(1, 2, 3, 6), ps(7, 8, 9, 10), ps(11, 12, 13, 14)],
         'advent': [['Behold, there cometh the King.', 'Behold, there cometh the King, even the Most High, with great power, to save the nations. Alleluia.'],
                    ['Strengthen ye.', 'Strengthen ye the weak hands: be strong; say: Behold, our God will come, and save us. Alleluia.'],
                    ['Rejoice, all ye.', 'Rejoice, all ye, and be glad: for, behold, the Lord will come with vengeance. He will bring a recompense: He will come and save us.']],
         'year': [['Serve the Lord.', 'Serve the Lord with fear, and rejoice with trembling before Him.'],
                  ['God is a righteous judge.', 'God is a righteous judge, strong, and patient: wherefore is He provoked every day?'],
                  ['Thou.', 'Thou shalt keep us, O Lord, and preserve us.']],
         'pasch': ['Alleluia.', 'Alleluia. The stone was rolled away. Alleluia, from the door of the sepulchre. Alleluia, alleluia.']},
        {'name': 'Second Nocturn, or Watch of the Night',
         'ps': [ps(15), ps(16), ps(17)],
         'advent': [['Rejoice greatly.', 'Rejoice greatly, O daughter of Jerusalem: behold, thy King cometh unto thee, O Zion; fear not, for thy salvation cometh quickly.'],
                    ['Christ our King.', 'Christ our King cometh, Whom John preached, saying: Behold the Lamb That should come!'],
                    ['Behold, I come.', 'Behold, I come quickly, saith the Lord, and My reward is with Me, to give every man according as his work shall be.']],
         'year': [['Thou hast no need.', 'Thou hast no need of my goods, in Thee do I put my trust, preserve me, O Lord.'],
                  ['By the words.', 'By the words of Thy lips I have kept me to strait paths.'],
                  ['I love Thee.', 'I love Thee, O Lord, my strength.']],
         'pasch': ['Alleluia.', 'Alleluia. Woman, whom seekest thou? Alleluia. The Living among the dead? Alleluia. Alleluia.']},
        {'name': 'Third Nocturn, or Watch of the Night',
         'ps': [ps(18), ps(19), ps(20)],
         'advent': [['The Angel Gabriel.', 'The Angel Gabriel spake unto Mary, saying: Hail, thou that art full of grace, the Lord is with thee: blessed art thou among women.'],
                    ['Mary said.', 'Mary said: What manner of salutation is this? My soul is troubled. Shall I bear the King? And will He not break the seal of my virginity?'],
                    ['The King.', 'The King, even the Most High, cometh; therefore let the hearts of men be purified to go forth to meet Him, for, behold, He will come and will not tarry.']],
         'year': [['There is no speech.', 'There is no speech nor language where their voice is not heard.'],
                  ['The Lord.', 'The Lord hear thee in the day of trouble.'],
                  ['The king.', 'The king shall joy in Thy strength, O Lord.']],
         'pasch': ['Alleluia.', 'Alleluia, Weep not, Mary, Alleluia: the Lord is risen. Alleluia, Alleluia.']},
    ],
}

WHYMN = [
    None,
    ['Sleep has refreshed our limbs, we spring\nFrom off our bed, and rise;\nLord, on Thy suppliants while they sing,\nLook with a Father\'s eyes.',
     'Be Thou the first on every tongue,\nThe first in every heart;\nThat all our doings all day long,\nHoliest! from Thee may start.',
     'Cleanse Thou the gloom, and bid the light\nIts healing beams renew;\nThe sins, which have crept in with night,\nWith night shall vanish too.',
     'Our bosoms, Lord, unburthen Thou,\nLet nothing there offend;\nThat those who hymn Thy praises now\nMay hymn them to the end.'],
    ['O God from God, and Light from Light,\nWho art Thyself the day,\nOur chants shall break the clouds of night;\nBe with us while we pray.',
     'Chase Thou the gloom that haunts the mind,\nThe thronging shades of hell,\nThe sloth and drowsiness that bind\nThe senses with a spell.',
     'Lord, to their sins indulgent be,\nWho, in this hour forlorn,\nBy faith in what they do not see,\nWith songs prevent the morn.'],
    ['Who madest all and dost control,\nLord, with Thy touch divine,\nCast out the slumbers of the soul,\nThe rest that is not Thine.',
     'Look down, Eternal Holiness,\nAnd wash the sins away,\nOf those, who, rising to confess,\nOutstrip the lingering day.',
     'Our hearts and hands by night, O Lord,\nWe lift them in our need;\nAs holy Psalmists give the word,\nAnd holy Paul the deed.',
     'Each sin to Thee of years gone by,\nEach hidden stain lies bare;\nWe shrink not from Thine awful eye,\nBut pray that Thou wouldst spare.'],
    ['All tender lights, all hues divine,\nThe night has swept away;\nShine on us, Lord, and we shall shine\nBright in an inward day.',
     'The spots of guilt, sin\'s wages base,\nSearcher of hearts, we own;\nWash us and robe us in Thy grace,\nWho didst for sins atone.',
     'The sluggard soul, that bears their mark,\nShrinks in its silent lair,\nOr gropes amid its chambers dark\nFor Thee, Who art not there.',
     'Redeemer! send Thy piercing rays,\nThat we may bear to be\nSet in the light of Thy pure gaze,\nAnd yet rejoice in Thee.'],
    ['May the dread Three in One, Who sways\nAll with His sovereign might,\nAccept from us this hymn of praise,\nHis watchers in the night.',
     'For in the night, when all is still,\nWe spurn our bed and rise,\nTo find the balm for ghostly ill,\nHis bounteous hand supplies.',
     'If e\'er by night our envious foe\nWith guilt our souls would stain,\nMay the deep streams of mercy flow,\nAnd make us white again;',
     'That so with bodies braced and bright,\nAnd hearts awake within,\nAll fresh and keen may burn our light,\nUndimmed, unsoiled by sin.',
     'Shine on Thine own, Redeemer sweet!\nThy radiance increate\nThrough the long day shall keep our feet,\nIn their pure morning state.'],
    ['Father of mercies infinite,\nRuling all things that be,\nWho, shrouded in the depth and height,\nArt One, and yet art Three;',
     'Accept our chants, accept our tears,\nA mingled stream we pour;\nSuch stream the laden bosom cheers,\nTo taste Thy sweetness more.',
     'Purge Thou with fire the o\'ercharged mind,\nIts sores and wounds profound;\nAnd with the watcher\'s girdle bind\nThe limbs which sloth has bound.',
     'That they who with their chants by night\nBefore Thy presence come,\nAll may be fill\'d with strength and light\nFrom their eternal home.'],
]
DOX = 'Grant this, O Father, Only Son,\nAnd Spirit, God of grace,\nTo whom all worship shall be done\nIn every time and place.\nAmen.'

W = {
    1: {'name': 'Monday', 'title': 'The Second Day of the Week', 'inv': 'O come, * let us sing unto the Lord.',
        'invr': 'When this Invitatory is used the Psalm begins with the words, "Let us make a joyful noise."',
        'ant': [['The Lord is the defence.', 'The Lord is the defence of my life.'], ['Worship.', 'Worship the Lord in His holy courts.'],
                ['Deliver me.', 'Deliver me in Thy righteousness.'], ['Praise is comely.', 'Praise is comely for the upright.'],
                ['Fight against them.', 'Fight against them that fight against me.'], ['Show.', 'Show thy way unto the Lord.']],
        'ps': [ps(26, 27), ps(28, 29), ps(30, 31), ps(32, 33), ps(34, 35), ps(36, 37)],
        'v': ['Thy mercy, O Lord, is in the heavens.', 'And Thy faithfulness reacheth unto the clouds.']},
    2: {'name': 'Tuesday', 'title': 'The Third Day of the Week', 'inv': 'Let us make a joyful noise to * the God of our salvation.',
        'ant': [['That I sin not.', 'That I sin not with my tongue.'], ['Heal.', 'Heal my soul, O Lord, for I have sinned against Thee.'],
                ['My heart.', 'My heart is overflowing with a good matter.'], ['Our help.', 'Our help in trouble.'],
                ['Great is the Lord.', 'Great is the Lord, and greatly to be praised.'], ['The God of gods.', 'The God of gods, even the Lord, hath spoken.']],
        'ps': [ps(38, 39), ps(40, 41), ps(43, 44), ps(45, 46), ps(47, 48), ps(49, 51)],
        'v': ['Offer unto God the sacrifice of praise.', 'And pay thy vows unto the Most High.']},
    3: {'name': 'Wednesday', 'title': 'The Fourth Day of the Week', 'inv': 'In Thy hand, O Lord, * are the inmost depths of the earth.',
        'ant': [['God bringeth back.', 'God bringeth back the captivity of His people.'], ['For my soul.', 'For my soul trusteth in Thee.'],
                ['Judge uprightly.', 'Judge uprightly, O ye sons of men.'], ['Give us.', 'Give us help from trouble, O Lord.'],
                ['Doth not my soul.', 'Doth not my soul wait upon God?'], ['O bless our God.', 'O bless our God, ye people.']],
        'ps': [ps(52, 54), ps(55, 56), ps(57, 58), ps(59, 60), ps(61, 63), ps(65, 67)],
        'v': ['O God, I have declared my life unto Thee.', 'Thou hast put my tears in Thy sight.']},
    4: {'name': 'Thursday', 'title': 'The Fifth Day of the Week', 'inv': 'It is the Lord That hath made us: * O come, let us worship Him.',
        'ant': [['Make haste.', 'Make haste, O Lord God, to deliver me.'], ['Be Thou my God.', 'Be Thou my God, my Protector.'],
                ['Thou hast redeemed the rod.', 'Thou hast redeemed the rod of Thine inheritance.'], ['And we will call.', 'And we will call upon Thy name, O Lord.'],
                ['Thou art the God.', 'Thou art the God That doest wonders.'], ['Be merciful.', 'Be merciful unto our sins, O Lord.']],
        'ps': [ps(68, 69), ps(70, 71), ps(72, 73), ps(74, 75), ps(76, 77), ps(78, 79)],
        'v': ['My lips shall be fain when I sing unto Thee.', 'And my soul, which Thou hast redeemed.']},
    5: {'name': 'Friday', 'title': 'The Sixth Day of the Week', 'inv': 'Let us worship the Lord, for * He is our Maker.',
        'ant': [['Sing aloud.', 'Sing aloud unto God our strength.'], ['Thou alone.', 'Thou alone art the Most High over all the earth.'],
                ['Lord.', 'Lord, Thou hast been favourable unto Thy land.'], ['Her foundation.', 'Her foundation is in the holy mountains.'],
                ['Blessed.', 'Blessed be the Lord for evermore.'], ['Sing.', 'Sing unto the Lord, and bless His name.']],
        'ps': [ps(80, 81), ps(82, 83), ps(84, 85), ps(86, 87), ps(88, 93), ps(95, 96)],
        'v': ['Let my prayer come before Thee, O Lord.', 'Incline Thine ear unto my cry.']},
    6: {'name': 'Saturday', 'title': 'The Sabbath', 'inv': 'O come, let us worship * the Lord our God.',
        'ant': [['For the Lord.', 'For the Lord hath done marvellous things.'], ['Make a joyful noise.', 'Make a joyful noise unto God, all ye lands.'],
                ['O God.', 'O God, let my cry come unto Thee.'], ['Bless the Lord.', 'Bless the Lord, O my soul!'],
                ['Visit us.', 'Visit us with Thy salvation, O Lord.'], ['I will greatly praise.', 'I will greatly praise the Lord with my mouth.']],
        'ps': [ps(97, 98), ps(99, 100), ps(101, 102), ps(103, 104), ps(105, 106), ps(107, 108)],
        'v': ['Hear my prayer, O Lord.', 'And let my cry come unto Thee.']},
}
for k in W: W[k]['hymn'] = WHYMN[k] + [DOX]

C = {
    'invpr': 'Then is said Psalm xciv. with the Invitatory.',
    'whymnr': 'The following Hymn is said from the Octave of the Epiphany till Passion Sunday, and from the Octave of Pentecost to Advent. The Hymns for the other seasons are given in the proper office of the Seasons.',
    'week': 'All as on Sunday, except as otherwise given here.',
    'one': 'Only one Nocturn is said.',
    'paschr': 'In Paschal time there is only one Antiphon to the whole Nocturn.',
    'wpasch': ['Alleluia.', 'Alleluia, Alleluia, Alleluia.'],
    'glr': 'This Doxology is said at the end of every Psalm unless special directions are given to the contrary.',
    'vr': 'Then is said a Verse and Answer.',
    'paterr': 'Then is said the Lord\'s Prayer.',
    'pater': [['t', '', 'Our Father, (inaudibly,) Who art in heaven, Hallowed be Thy Name. Thy kingdom come. Thy will be done on earth, as it is in heaven. Give us this day our daily bread, and forgive us our trespasses, as we forgive them that trespass against us. (Aloud.)'],
              ['t', 'Verse', 'And lead us not into temptation.'], ['t', 'Answer', 'But deliver us from evil.']],
    'absr': 'Then this Absolution:',
    'jube': 'Sir, be pleased to give the blessing.',
    'readr': 'Then the reader says:',
    'lessr': 'Then is read the %s Lesson, and at the end the reader says:',
    'tuautem': 'But Thou, O Lord, have mercy upon us.',
    'deo': 'Thanks be to God.',
    'respr': 'Then is said the %s Responsory, after which the reader says:',
    'resp3': 'Then is said the %s Responsory.',
    'threer': 'On this and all other days, when three Lessons are read, the Blessings are said as ordered in the general Summary of Blessings at the beginning of the book.',
    'blessw': BLESS_W,
    'tedeumr': 'Then is said a Ninth Responsory, unless this Hymn, "We praise Thee, O God," be substituted for it. The Hymn "We praise Thee, O God," is said in this place on every Sunday and Feast-day in the year (except the Feast of the Holy Innocents if it fall on a Week-day) from Easter to Advent and from Christmas to Septuagesima. In Advent and from Septuagesima to Easter it is not said on Sunday, but only on Feast-days. From Easter to Pentecost it is said on every day whatsoever, except only Rogation Monday.',
    'endr': 'Mattins and Lauds are usually, though not necessarily, said together. When Mattins are said alone, the reciter need only say the Lord\'s Prayer after the Hymn, "We praise Thee, O God," or the Ninth Responsory. However, many persons conclude thus:',
    'end': [['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'], ['t', '', 'Let us pray.'],
            ['r', 'Then the Prayer for the day; then'],
            ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
            ['t', 'Verse', 'Bless we the Lord.'], ['t', 'Answer', 'Thanks be to God.'],
            ['t', 'Verse', 'May the souls of the faithful, through the mercy of God, rest in peace.'], ['t', 'Answer', 'Amen.'],
            ['r', 'Then the Lord\'s Prayer.']],
    'feasts': 'On feasts, and in the seasons with an office of their own, the Invitatory, hymn, antiphons, Verses, Lessons and Responsories are proper and are found in the Proper or Common of the Breviary, which is not in this edition.',
}

SRC = ('Mattins of the Roman Breviary, in the translation of John, Marquess of Bute, The Roman Breviary (Edinburgh and London: '
       'William Blackwood and Sons, 1879), vol. 1, the Psalter (archive.org romanbre01cath); hymns in J. H. Newman\'s translation. '
       'Public domain. The psalms are read from your Bible.')
OWN = {C['feasts'], C['lessr'], C['respr'], C['resp3'], C['readr']}
OCR = {'The Third Day of the Week': 'The Thied Day of the Week'}  # the OCR misreads the capitals


def texts():
    out = [x[2] if x[0] == 't' else x[1] for x in OPEN if x[0] in 'rt']
    out += VENITE[:-1]
    out += ABS + BLESS + [BLESS_W] + TEDEUM
    for v in VS:
        for k in v: out += v[k]
    out += [SUN['bless2'], SUN['inv'].replace('* ', ''), SUN['invr'], SUN['hymnr'], SUN['summerr']] + SUN['hymn'] + SUN['summer']
    for n in SUN['n']:
        for k in ('advent', 'year'):
            for a in n[k]: out += a
        out += n['pasch']
    for w in W.values():
        out += [w['inv'].replace('* ', ''), w['title']] + w.get('invr', '').split('\n')[:1] + w['hymn'][:-1] + w['v']
        for a in w['ant']: out += a
    out += [DOX] + [v for k, v in C.items() if isinstance(v, str)]
    out += [x[2] for x in C['pater'] + C['end'] if x[0] == 't'] + [x[1] for x in C['end'] if x[0] == 'r']
    return [x for x in out if x and x not in OWN and len(x) > 12]


def build():
    return '__RMATT(' + json.dumps({'open': OPEN, 'venite': VENITE, 'vr': VENITE_R, 'abs': ABS, 'bless': BLESS, 'te': TEDEUM,
                                    'vs': VS, 'sun': SUN, 'w': W, 'c': C, 'src': SRC},
                                   ensure_ascii=False, separators=(',', ':')) + ');\n'


if __name__ == '__main__':
    if len(sys.argv) == 3 and sys.argv[1] == '--verify':
        import romanvespers
        romanvespers.texts, romanvespers.OCR = texts, OCR
        sys.exit(0 if _verify(sys.argv[2]) else 1)
    s = build()
    if '--check' in sys.argv:
        if not os.path.exists(OUT) or open(OUT, encoding='utf-8').read() != s:
            sys.exit('FAIL: site/bible/romanmattins.js is out of date. Run python3 tools/romanmattins.py and commit it.')
        print('romanmattins: Mattins for the seven days of the week, from Bute\'s Breviary')
    else:
        open(OUT, 'w', encoding='utf-8').write(s)
        print('wrote %s (%d bytes)' % (OUT, len(s.encode('utf-8'))))
