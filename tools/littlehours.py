"""Builds site/bible/littlehours.js: Prime, Terce, Sext and None of the Roman Breviary, for the Pray tab's Daily Office
(src/js/office.js, #ref-office~rh; roadmap P1-05), in the translation of John, Marquess of Bute, The Roman Breviary
(1879), vol. 1, pp. 114-145 ("Sunday at Prime", "Prime on week-days", "Terce / Sext / None throughout the week"),
which is in the public domain. Prime is the structure P below; its parts that change are chosen in office.js (lhPrime).

  python3 tools/littlehours.py              writes site/bible/littlehours.js
  python3 tools/littlehours.py --check      fails if site/bible/littlehours.js is out of date
  python3 tools/littlehours.py --verify F   checks every text against the archive.org OCR of the volume saved as F
                                            (https://archive.org/details/romanbre01cath, the _djvu.txt file)

Before the reform of 1911 the three Little Hours said the same psalms every day: Terce Psalm 118 (119) verses 33-80,
Sext 81-128 and None 129-176, with Newman's translations of the hymns. What changes is the antiphon and the Chapter
with its Short Responsory: the Psalter gives those for Sundays "through the year", for ordinary weekdays, and for
weekdays in Advent, Lent, Passiontide and Paschal time; office.js chooses by date, following Bute's rubrics. On other
Sundays, in Advent (the antiphon) and on feasts they are proper to the day and are not in this edition, and the
Prayer is always the collect of the day: the page says so rather than guess. The texts are Bute's, with the OCR's
broken words and misread letters corrected (each must match a stretch of the OCR at 90% or better, as in
tools/compline.py); his square brackets, which mark words not in the Hebrew, are kept; his footnotes are left out.
"""
import json, os, re, sys

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))) + '/'
OUT = R + 'site/bible/littlehours.js'
GLORIA = 'Glory be to the Father, and to the Son, and to the Holy Ghost. As it was in the beginning, is now, and ever shall be, world without end. Amen.'
PATER = 'Our Father, Who art in heaven, Hallowed be Thy Name. Thy kingdom come. Thy will be done on earth, as it is in heaven. Give us this day our daily bread. And forgive us our trespasses, as we forgive them that trespass against us. And lead us not into temptation; but deliver us from evil. Amen.'
AVE = 'Hail, Mary, full of grace; The Lord is with thee: blessed art thou among women, and blessed is the fruit of thy womb, Jesus. Holy Mary, Mother of God, pray for us sinners, now, and at the hour of our death. Amen.'
GLV = 'Glory be to the Father, and to the Son, and to the Holy Ghost.'


def opening(name):
    return [
        ['r', 'At the beginning of %s the Lord\'s Prayer and the Angelic Salutation are said inaudibly.' % name],
        ['t', '', PATER], ['t', '', AVE],
        ['r', 'Then is said aloud:'],
        ['t', 'Verse', 'Make haste, O God, to deliver me.'], ['t', 'Answer', 'Make haste to help me, O Lord.'],
        ['t', '', GLORIA],
        ['when', 'notsepta', [['t', '', 'Alleluia.']]],
        ['when', 'septua', [['r', 'From Septuagesima Sunday to Maundy Thursday instead of "Alleluia" is said:'],
                            ['t', '', 'Ceaseless praise to Thee be given, O Eternal King of heaven.']]],
    ]


# chapters: key -> [reference, chapter, [responsory (speaker, text)...], versicle, answer]; keys in office.js lhSeason:
# sun (Sundays through the year), week (ordinary weekdays), advent, lent, passion, pasch (weekdays of those seasons)
def resp(a, v, short, gl=True):
    """the Short Responsory: a, a; verse, the short answer; Glory be, a (no Glory be in Passiontide)"""
    out = [['', a], ['Answer', a], ['Verse', v], ['Answer', short]]
    return out + ([['Verse', GLV], ['Answer', a]] if gl else [['Answer', a]])


H = {
    't': {
        'name': 'Terce', 'title': 'Terce, or the Third Hour', 'hour': 'The proper hour of Terce is 9 a.m.',
        'hymn': ['Come, Holy Ghost, Who ever One\nReignest with Father and with Son,\nIt is the hour, our souls possess\nWith Thy full flood of holiness.',
                 'Let flesh, and heart, and lips, and mind,\nSound forth our witness to mankind;\nAnd love light up our mortal frame\nTill others catch the living flame.',
                 'Now to the Father, to the Son,\nAnd to the Spirit, Three in One,\nBe praise, and thanks, and glory given,\nBy men on earth, by Saints in heaven.\nAmen.'],
        'pasch': 'Jesu, our Risen Lord, to Thee,\nTo Father, Spirit, One and Three,\nBe praise, and thanks, and glory given,\nBy men on earth, by Saints in heaven.\nAmen.',
        'lauds': 'Second',
        'ant': {'sun': 'Alleluia, Alleluia, Alleluia.', 'pasch': 'Alleluia, Alleluia, Alleluia, Alleluia.',
                'week': 'Make me to go in the path of Thy commandments, O Lord.',
                'lent': 'Behold now is the day of repentance, to redeem sin, and save the soul.',
                'passion': 'O Lord, Thou hast pleaded the cause of my soul. Thou hast redeemed my life, [O Lord my God.]'},
        'ps': [['118:33-48', [
            'Teach me, O Lord, the way of Thy statutes: * and I shall keep it unto the end.',
            'Give me understanding, and I shall keep Thy law: * yea, I shall observe it with my whole heart.',
            'Make me to go in the path of Thy commandments: * for therein do I delight.',
            'Incline my heart unto Thy testimonies, * and not to covetousness.',
            'Turn away mine eyes from beholding vanity: * quicken Thou me in Thy way.',
            'Stablish Thy word unto Thy servant, * who feareth Thee.',
            'Turn away my reproach, which I fear: * for Thy judgments are good.',
            'Behold, I have longed after Thy precepts: * quicken me in Thy righteousness.',
            'Let Thy mercy come also unto me, O Lord: * even Thy salvation, according to Thy word.',
            'So shall I have wherewith to answer him that reproacheth me: * for I trust in Thy word.',
            'And take not the word of truth utterly out of my mouth: * for I have hoped in Thy judgments.',
            'So shall I keep Thy law continually, * for ever and ever.',
            'And I will walk at liberty: * for I seek Thy precepts.',
            'I will speak of Thy testimonies also before kings: * and will not be ashamed.',
            'And I will delight myself in Thy commandments, * which I have loved.',
            'My hands also will I lift up unto Thy commandments, which I have loved: * and I will meditate in Thy statutes.']],
            ['118:49-64', [
            'Remember Thy word unto Thy servant, * upon which Thou hast caused me to hope.',
            'This is my comfort in my affliction: * for Thy word hath quickened me.',
            'The proud have behaved themselves very wickedly: * yet have I not declined from Thy law.',
            'I remembered Thy judgments of old, O Lord: * and have comforted myself.',
            'Horror hath taken hold upon me, * because of the wicked that forsake Thy law.',
            'Thy statutes have been my songs * in the house of my pilgrimage.',
            'I have remembered Thy name, O Lord, in the night, * and have kept Thy law.',
            'This I had, * because I kept Thy precepts.',
            'My portion, O Lord, * have I said, is that I should keep Thy words.',
            'I entreated Thy favour with my whole heart: * be merciful unto me according to Thy word.',
            'I thought on my ways, * and turned my feet unto Thy testimonies.',
            'I made haste, and delayed not * to keep Thy commandments.',
            'The bands of the wicked have compassed me about: * yet have I not forgotten Thy law.',
            'At midnight I will rise to give thanks unto Thee, * because of Thy righteous judgments.',
            'I am the companion of all them that fear Thee, * and of them that keep Thy precepts.',
            'The earth, O Lord, is full of Thy mercy: * teach me Thy statutes.']],
            ['118:65-80', [
            'Thou hast dealt well with Thy servant, O Lord, * according to Thy word.',
            'Teach me goodness, and judgment, and knowledge: * for I have believed Thy commandments.',
            'Before I was afflicted, I went astray: * therefore now I have kept Thy word.',
            'Thou art good, * and in Thy goodness teach me Thy statutes.',
            'The proud have dealt very wickedly with me: * but I will keep Thy precepts with my whole heart.',
            'Their heart is curdled as milk: * but I delight in Thy law.',
            'It is good for me that Thou hast afflicted me: * that I might learn Thy statutes.',
            'The law of Thy mouth is better unto me, * than thousands of gold and silver.',
            'Thy hands have made me and fashioned me: * give me understanding, that I may learn Thy commandments.',
            'They that fear Thee will be glad when they see me: * because I have hoped in Thy word.',
            'I know, O Lord, that Thy judgments are right, * and that Thou in faithfulness hast afflicted me.',
            'Let Thy merciful kindness be for my comfort, * according to Thy word unto Thy servant.',
            'Let Thy tender mercies come unto me, that I may live: * for Thy law is my delight.',
            'Let the proud be ashamed, for they dealt perversely with me without a cause: * but I will meditate in Thy precepts.',
            'Let those that fear Thee turn unto me, * and those that know Thy testimonies.',
            'Let my heart be undefiled in Thy statutes, * that I be not ashamed.']]],
        'cap': {
            'sun': ['1 John iv. 16', 'God is love: and he that dwelleth in love dwelleth in God, and God in him.',
                    resp('Incline my heart unto Thy testimonies, O God.', 'Turn away mine eyes from beholding vanity: quicken Thou me in Thy way.', 'Unto Thy testimonies, O God.'),
                    'I said, Lord, be merciful unto me.', 'Heal my soul, for I have sinned against Thee.'],
            'week': ['Jer. xvii. 14', 'Heal me, O Lord, and I shall be healed: save me, and I shall be saved: for Thou art my praise.',
                     resp('Heal my soul, for I have sinned against Thee.', 'I said, Lord, be merciful unto me.', 'For I have sinned against Thee.'),
                     'Be Thou my helper, neither leave me,', 'Nor forsake me, O God of my salvation.'],
            'advent': ['Jer. xxiii. 5', 'Behold, the days come, saith the Lord, that I will raise unto David a righteous branch: and a King shall reign in wisdom, and shall execute judgment and justice in the earth.',
                       resp('Come and save us, O Lord God of hosts.', 'Cause Thy face to shine, and we shall be saved.', 'O Lord God of hosts.'),
                       'The heathen shall fear Thy name, O Lord,', 'And all the kings of the earth Thy glory.'],
            'lent': ['Joel ii. 12, 13', 'Turn ye to Me with all your heart, with fasting, and with weeping, and with mourning. And rend your heart and not your garments, [saith the Lord Almighty.]',
                     resp('He hath delivered me from the snare of the fowler.', 'And from the noisome pestilence.', 'From the snare of the fowler.'),
                     'He shall cover thee with His wings.', 'And under His feathers shalt thou trust.'],
            'passion': ['Jer. xvii. 13', 'O Lord, all that forsake Thee shall be ashamed: they that depart from Thee shall be written in the earth: because they have forsaken the Lord, the fountain of living waters.',
                        resp('O God, deliver my soul from the sword.', 'And mine only one from the power of the dog.', 'My soul from the sword.', False),
                        'O Lord, save me from the lion\'s mouth.', 'And mine affliction from the horns of the unicorns.'],
            'pasch': ['Rom. vi. 9', 'Christ, being raised from the dead, dieth no more, death hath no more dominion over Him. For in that He died, He died unto sin once; but in that He liveth, He liveth unto God.',
                      resp('The Lord is risen from the grave, Alleluia, Alleluia.', 'Who hung for us upon the tree.', 'Alleluia, Alleluia.'),
                      'The Lord is risen indeed, Alleluia.', 'And hath appeared to Simon, Alleluia.'],
        },
    },
    's': {
        'name': 'Sext', 'title': 'Sext, or the Sixth Hour', 'hour': 'The proper hour for Sext is 12 noon.',
        'hymn': ['O God, Who canst not change nor fail,\nGuiding the hours, as they roll by,\nBrightening with beams the morning pale,\nAnd burning in the mid-day sky;',
                 'Quench Thou the fires of hate and strife,\nThe wasting fever of the heart;\nFrom perils guard our feeble life,\nAnd to our souls Thy peace impart.',
                 'Grant this, O Father, Only Son,\nAnd Holy Spirit, God of grace,\nTo Whom all glory, Three in One,\nBe given in every time and place.\nAmen.'],
        'pasch': 'To Thee, our Risen Lord, we cry,\nWith Father and with Holy Ghost,\nTo Whom be praise, here as on high,\nOn earth as \'mid the Angelic Host.\nAmen.',
        'lauds': 'Third',
        'ant': {'sun': 'Alleluia, Alleluia, Alleluia.', 'pasch': 'Alleluia, Alleluia, Alleluia, Alleluia.',
                'week': 'Hold Thou me up, O Lord, and I shall be safe.',
                'lent': 'Let us approve ourselves in much patience, in much fasting, by the armour of righteousness.',
                'passion': 'O My people, what have I done unto thee, and wherein have I wearied thee? Testify against Me.'},
        'ps': [['118:81-96', [
            'My soul fainteth for Thy salvation: * but I hope in Thy word.',
            'Mine eyes fail for Thy word, * saying: When wilt Thou comfort me?',
            'For I am become like a wineskin in time of frost: * yet do I not forget Thy statutes.',
            'How many are the days of Thy servant? * when wilt Thou execute judgment on them that persecute me?',
            'The wicked have spoken lies unto me, * which are not after Thy Law.',
            'All Thy commandments are faithful: * they persecute me wrongfully, help Thou me.',
            'They had almost consumed me upon earth: * but I forsook not Thy precepts.',
            'Quicken me after Thy lovingkindness: * so shall I keep the testimony of Thy mouth.',
            'For ever, O Lord, * Thy word is settled in heaven.',
            'Thy faithfulness is unto all generations: * Thou hast established the earth, and it abideth.',
            'The day continueth by Thine ordinance: * for all things serve Thee.',
            'Unless Thy law had been my delight, * then perchance I should have perished in mine affliction.',
            'I will never forget Thy precepts: * for with them Thou hast quickened me.',
            'I am Thine, save me: * for I have sought Thy precepts.',
            'The wicked have waited for me, to destroy me: * but I considered Thy testimonies.',
            'I have seen an end of all perfection: * but Thy commandment is exceeding broad.']],
            ['118:97-112', [
            'O how I love Thy law, [O Lord!] * it is my meditation all the day.',
            'Thou, through Thy commandments, hast made me wiser than mine enemies: * for they are ever with me.',
            'I have more understanding than all my teachers: * for Thy testimonies are my meditation.',
            'I understand more than the ancients, * because I keep Thy precepts.',
            'I have refrained my feet from every evil way; * that I might keep Thy word.',
            'I have not departed from Thy judgments: * for Thou hast taught me.',
            'How sweet are Thy words unto my taste! * yea, sweeter than honey to my mouth.',
            'Through Thy precepts I get understanding: * therefore I hate every false way.',
            'Thy word is a lamp unto my feet, * and a light unto my path.',
            'I have sworn, and am stedfastly purposed * to keep Thy righteous judgments.',
            'I am afflicted very much, O Lord: * quicken me according to Thy word.',
            'Accept, I beseech Thee, the free-will offerings of my mouth, O Lord: * and teach me Thy judgments.',
            'My soul is continually in my hand: * yet do I not forget Thy law.',
            'The wicked have laid a snare for me: * yet I erred not from Thy precepts.',
            'Thy testimonies have I taken as an heritage for ever: * for they are the rejoicing of my heart.',
            'I have inclined mine heart to perform Thy statutes alway, * because of the reward.']],
            ['118:113-128', [
            'I hate the unrighteous: * but Thy law do I love.',
            'Thou art my Helper and my Protector: * and in Thy word do I hope.',
            'Depart from me, ye evil-doers: * for I will keep the commandments of my God.',
            'Uphold me according to Thy word, and I shall live: * and let me not be ashamed of my hope.',
            'Hold Thou me up and I shall be safe: * and I will have respect unto Thy statutes continually.',
            'Thou hast trodden down all them that err from Thy statutes: * for their deceit is falsehood.',
            'I hold all the wicked of the earth as liars: * therefore I love Thy testimonies.',
            'Make Thou my flesh to tremble for fear of Thee: * for I am afraid of Thy judgments.',
            'I have done judgment and justice: * leave me not to mine oppressors.',
            'Be surety for Thy servant for good: * let not the proud oppress me.',
            'Mine eyes fail for Thy salvation, * and for the word of Thy righteousness.',
            'Deal with Thy servant according unto Thy mercy: * and teach me Thy statutes.',
            'I am Thy servant: * give me understanding, that I may know Thy testimonies.',
            'It is time for Thee, Lord, to work: * they have made void Thy law.',
            'Therefore I love Thy commandments * above gold and the topaz stone.',
            'Therefore did I turn to all Thy commandments: * I hate every false way.']]],
        'cap': {
            'sun': ['Gal. vi. 2', 'Bear ye one another\'s burdens, and so shall ye fulfil the law of Christ.',
                    resp('For ever, O Lord, Thy word is settled.', 'Thy faithfulness is unto all generations.', 'Thy word is settled.'),
                    'The Lord is my Shepherd, I shall not want.', 'He maketh me to lie down in green pastures.'],
            'week': ['Gal. vi. 2', 'Bear ye one another\'s burdens, and so shall ye fulfil the law of Christ.',
                     resp('I will bless the Lord at all times.', 'His praise shall continually be in my mouth.', 'At all times.'),
                     'The Lord is my Shepherd, I shall not want.', 'He maketh me to lie down in green pastures.'],
            'advent': ['Jerem. xxxiii. 16', 'In those days shall Judah be saved, and Israel shall dwell safely: and this is the name wherewith he shall be called, The Lord our Righteousness.',
                       resp('Show us Thy mercy, O Lord.', 'And grant us Thy salvation.', 'Thy mercy, O Lord.'),
                       'Remember us, O Lord, with the favour that Thou bearest unto Thy people.', 'O visit us with Thy salvation.'],
            'lent': ['Isa. lv. 7', 'Let the wicked forsake his way, and the unrighteous man his thoughts, and let him return unto the Lord, and He will have mercy upon him; and to our God, for He will abundantly pardon.',
                     resp('He shall cover thee with His wings.', 'And under His feathers shalt thou trust.', 'With His wings.'),
                     'His truth shall be thy shield.', 'Thou shalt not be afraid for the terror by night.'],
            'passion': ['Jerem. xvii. 18', 'Let them be confounded that persecute me, but let not me be confounded; let them be dismayed, but let not me be dismayed; bring upon them the day of evil, and destroy them with double destruction, [O Lord our God.]',
                        resp('O Lord, save me from the lion\'s mouth.', 'And mine affliction from the horns of the unicorns.', 'From the lion\'s mouth, O Lord, save me from the lion\'s mouth.', False),
                        'Make not my soul to perish with sinners, O God.', 'Nor my life with bloody men.'],
            'pasch': ['1 Cor. xv. 20', 'Now is Christ risen from the dead, the first-fruits of them that sleep; for since by man came death, by man came also the resurrection of the dead. For as in Adam all die, even so in Christ shall all be made alive.',
                      resp('The Lord is risen indeed, Alleluia, Alleluia.', 'And hath appeared to Simon.', 'Alleluia, Alleluia.'),
                      'The disciples were glad, Alleluia.', 'When they saw the Lord, Alleluia.'],
        },
    },
    'n': {
        'name': 'None', 'title': 'None, or the Ninth Hour', 'hour': 'The proper hour for None is 3 p.m., but in Choirs it varies.',
        'hymn': ['O God, Unchangeable and True,\nOf all the Light and Power,\nDispensing light in silence through\nEvery successive hour;',
                 'Lord, brighten our declining day,\nThat it may never wane,\nTill death, when all things round decay,\nBrings back the morn again.',
                 'This grace on Thy redeemed confer,\nFather, Co-equal Son,\nAnd Holy Ghost, the Comforter,\nEternal Three in One.\nAmen.'],
        'pasch': 'To Father, Son, and Paraclete,\nThe slain and Risen Son,\nBe praise and glory, as is meet,\nWhile endless ages run.\nAmen.',
        'lauds': 'Fifth',
        'ant': {'sun': 'Alleluia, Alleluia, Alleluia.', 'pasch': 'Alleluia, Alleluia, Alleluia, Alleluia.',
                'week': 'Look Thou upon me, O Lord, and be merciful unto me.',
                'lent': 'Let us approve ourselves in much patience, by the armour of righteousness, by the power of God.',
                'passion': 'Did not they reward me evil for good? for they digged a pit for my soul.'},
        'ps': [['118:129-144', [
            'Thy testimonies are wonderful: * therefore doth my soul keep them.',
            'The unfolding of Thy words giveth light: * yea, it giveth understanding unto the simple.',
            'I opened my mouth and panted: * for I longed for Thy commandments.',
            'Look Thou upon me, and be merciful unto me, * as Thou usest to do unto those that love Thy name.',
            'Order my steps in Thy word: * and let not any iniquity have dominion over me.',
            'Redeem me from the oppression of man: * and I will keep Thy precepts.',
            'Make Thy face to shine upon Thy servant: * and teach me Thy statutes.',
            'Rivers of waters run down mine eyes: * because they keep not Thy law.',
            'Righteous art Thou, O Lord; * and upright are Thy judgments.',
            'Thy testimonies that Thou hast commanded are righteous, * and very faithful.',
            'My zeal hath consumed me, * because mine enemies have forgotten Thy words.',
            'Thy word is tried to the uttermost: * and Thy servant loveth it.',
            'I am small and despised: * yet do I not forget Thy precepts.',
            'Thy righteousness is an everlasting righteousness: * and Thy law is the truth.',
            'Trouble and anguish have taken hold on me: * Thy commandments are my delight.',
            'The righteousness of Thy testimonies is everlasting: * give me understanding and I shall live.']],
            ['118:145-160', [
            'I cried with my whole heart, hear me, O Lord: * I will keep Thy statutes.',
            'I cried unto Thee, save me * and I shall keep Thy commandments.',
            'I prevented the dawning of the morning, and cried: * for I hoped in Thy word.',
            'Mine eyes prevent Thee early: * that I may meditate in Thy word.',
            'Hear my voice according unto Thy loving-kindness, O Lord: * and quicken me according to Thy judgment.',
            'The wicked draw nigh to persecute me: * but they are far from Thy law.',
            'Thou art near, O Lord: * and all Thy ways are truth.',
            'Concerning Thy testimonies I have known of old: * that from everlasting Thou hast founded them.',
            'Consider mine affliction, and deliver me: * for I do not forget Thy law.',
            'Give judgment concerning me, and deliver me: * quicken me on account of Thy word.',
            'Salvation is far from the wicked: * for they seek not Thy statutes.',
            'Great are Thy tender-mercies, O Lord: * quicken me according to Thy judgments.',
            'Many are my persecutors, and mine enemies: * yet do I not decline from Thy testimonies.',
            'I beheld the transgressors, and was grieved: * because they kept not Thy word.',
            'Consider how I love Thy precepts, O Lord: * quicken me according to Thy loving-kindness.',
            'Thy word is true from the beginning: * and every one of Thy righteous judgments endureth for ever.']],
            ['118:161-176', [
            'Princes have persecuted me without a cause: * but my heart standeth in awe of Thy word.',
            'I will rejoice at Thy word, * as one that findeth great spoil.',
            'I hate and abhor wickedness: * but Thy law do I love.',
            'Seven times a day do I praise Thee, * because of Thy righteous judgments.',
            'Great peace have they which love Thy law; * and nothing shall offend them.',
            'Lord, I hope for Thy salvation: * and I love Thy commandments.',
            'My soul hath kept Thy testimonies, * and loved them exceedingly.',
            'I have kept Thy precepts and Thy testimonies; * for all my ways are before Thee.',
            'Let my cry come near before Thee, O Lord: * give me understanding according to Thy word.',
            'Let my supplication come before Thee: * deliver me according to Thy word.',
            'My lips shall utter praise, * when Thou hast taught me Thy statutes.',
            'My tongue shall speak of Thy word: * for all Thy commandments are righteousness.',
            'Let Thine hand help me: * for I have chosen Thy precepts.',
            'I have longed for Thy salvation, O Lord: * and Thy law is my delight.',
            'My soul shall live, and it shall praise Thee: * and Thy judgments shall help me.',
            'I have gone astray like a lost sheep: * seek Thy servant; for I do not forget Thy commandments.']]],
        'cap': {
            'sun': ['1 Cor. vi. 20', 'For ye are bought with a great price. Glorify therefore, and bear God in your body.',
                    resp('I cried with my whole heart, hear me, O Lord.', 'I will keep Thy statutes.', 'Hear me, O Lord.'),
                    'Cleanse Thou me from secret faults, O Lord.', 'Keep back Thy servant also from the sins of others.'],
            'week': ['1 Cor. vi. 20', 'For ye are bought with a great price. Glorify God and bear Him in your body.',
                     resp('Redeem me, O Lord, and be merciful unto me.', 'For my foot standeth in uprightness.', 'And be merciful unto me.'),
                     'Cleanse Thou me from secret faults, O Lord.', 'Keep back Thy servant also from the sins of others.'],
            'advent': ['Isa. xiv. 1', 'Her time is near to come, and her days shall not be prolonged. For the Lord will have mercy on Jacob, and Israel shall be saved.',
                       resp('The Lord shall arise upon thee, O Jerusalem.', 'And His glory shall be seen upon thee.', 'Upon thee, O Jerusalem.'),
                       'Come, O Lord, and make no tarrying.', 'Pardon the sins of Thy people.'],
            'lent': ['Isa. lviii. 7', 'Deal thy bread to the hungry, and bring the poor that are cast out to thy house: when thou seest the naked, cover him, and hide not thyself from thine own flesh.',
                     resp('His truth shall be thy shield.', 'Thou shalt not be afraid for the terror by night.', 'Thy shield.'),
                     'God hath given His angels charge over thee.', 'To keep thee in all thy ways.'],
            'passion': ['Jer. xviii. 20', 'Remember that I stood before Thee, to speak good for them, and to turn away Thy wrath from them.',
                        resp('Make not my soul to perish with sinners, O God.', 'Nor my life with bloody men.', 'With sinners, O God.', False),
                        'Deliver me, O Lord, from the evil man.', 'Preserve me from the wicked man.'],
            'pasch': ['1 Pet. iii. 18', 'Christ hath once suffered for our sins, the Just for the unjust, that He might bring us to God, being put to death in the flesh, but quickened by the Spirit.',
                      resp('The disciples were glad, Alleluia, Alleluia.', 'When they saw the Lord.', 'Alleluia, Alleluia.'),
                      'Abide with us, Lord, Alleluia.', 'For it is toward evening, Alleluia.'],
        },
    },
}
# shared by the three hours (Bute's rubrics; "%s" is the hour's place in Lauds, or the next office)
C = {
    'hymnr': 'Then is said the following:',
    'paschr': 'In Paschal time it is said thus, altered in honour of the Resurrection:',
    'psr': 'Then follow the Psalms. They are all said under one Antiphon, and on Feasts, when Five Antiphons have been said at Lauds, the %s of these Five is the Antiphon at %s. Otherwise those given here are used.',
    'advr': 'In Advent the Antiphon is the %s Antiphon which has been said at Lauds, according to the Office of the Season.',
    'capr': 'Then follows the Chapter and the Short Responsory. When they are not given specially, one of the following is used. After the Chapter is always answered, "Thanks be to God."',
    'precesr': 'After the Short Responsory, if the Preces have been said at Lauds all kneel down and the following are said, but if the Preces have been omitted at Lauds then these are also omitted.',
    'preces': [
        ['t', '', 'Kyrie eleison.'], ['t', 'Answer', 'Christe eleison.'], ['t', '', 'Kyrie eleison.'],
        ['t', '', 'Our Father, (inaudibly,) Who art in heaven, Hallowed be Thy Name. Thy kingdom come. Thy will be done on earth, as it is in heaven. Give us this day our daily bread. And forgive us our trespasses, as we forgive them that trespass against us. (Aloud.)'],
        ['t', 'Verse', 'And lead us not into temptation.'], ['t', 'Answer', 'But deliver us from evil.'],
        ['t', 'Verse', 'Turn us again, O Lord God of hosts.'], ['t', 'Answer', 'And cause Thy face to shine, and we shall be saved.'],
        ['t', 'Verse', 'Arise, O Christ, and help us.'], ['t', 'Answer', 'And deliver us for Thy name\'s sake.'],
    ],
    'prayer': [
        ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
        ['t', '', 'Let us pray.'],
        ['r', 'Here is said the Prayer for the day, after which:'],
        ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
        ['t', 'Verse', 'Bless we the Lord.'], ['t', 'Answer', 'Thanks be to God.'],
    ],
    'endr': 'Otherwise the Office ends thus:',
    'end': [
        ['t', 'Verse', 'May the souls of the Faithful, through the mercy of God, rest in peace.'], ['t', 'Answer', 'Amen.'],
        ['r', 'Lastly, the Lord\'s Prayer is said inaudibly.'],
        ['t', '', PATER],
    ],
    'feasts': 'The above Office, appointed for all Sundays and Week-days throughout the year, is likewise said on all Feasts.',
}
# ---- Prime (pp. 114-128): one order of sections; ["when", key, items] parts are chosen in office.js (lhPrime):
# sun (the Sunday form: Sundays, and every day in Paschal time) / week (the weekday form); ps117 / ps92 (Sundays:
# Psalm 117, or Psalm 92 from Septuagesima to Easter); mon..fri (the weekday psalm; none on Saturday); creed (the
# Athanasian Creed); ant_sun, ant_pasch, ant_week, ant_lent, ant_passion, ant_advent (sends to Lauds), ant_proper;
# rp_base, rp_pasch (Low Sunday to Ascension), rp_asc (Ascension to Pentecost), rp_pent (the octave of Pentecost);
# l1..l5 (the Short Lesson of the season), lnone; septua / notsepta; paschal / notpaschal.
CREED_AP = 'I believe in God the Father Almighty, Maker of heaven and earth. And in Jesus Christ, His Only Son, our Lord; Who was conceived by the Holy Ghost, Born of the Virgin Mary, suffered under Pontius Pilate, was crucified, dead, and buried: He descended into hell: the third day He rose again from the dead: He ascended into heaven, and sitteth on the right hand of God the Father Almighty: from thence He shall come to judge the quick and the dead. I believe in the Holy Ghost, the holy Catholic Church, the Communion of Saints, the Forgiveness of sins, the Resurrection of the body, and the Life everlasting. Amen.'
PRECES_A = [  # both forms begin so
    ['t', '', 'Kyrie eleison.'], ['t', 'Answer', 'Christe eleison.'], ['t', '', 'Kyrie eleison.'],
    ['t', '', 'Our Father (inaudibly) Who art in Heaven, Hallowed be Thy Name. Thy kingdom come. Thy will be done on earth, as it is in heaven. Give us this day our daily bread. And forgive us our trespasses, as we forgive them that trespass against us. (Aloud.)'],
    ['t', 'Verse', 'And lead us not into temptation.'], ['t', 'Answer', 'But deliver us from evil.'],
    ['t', '', 'I believe (inaudibly) in God the Father Almighty, Maker of heaven and earth. And in Jesus Christ, His only Son, our Lord; Who was conceived by the Holy Ghost, born of the Virgin Mary, suffered under Pontius Pilate, was crucified, dead, and buried: He descended into hell: the third day He rose again from the dead: He ascended into heaven, and sitteth on the right hand of God the Father Almighty. From thence He shall come to judge the quick and the dead. I believe in the Holy Ghost, the Holy Catholic Church, the Communion of Saints, the forgiveness of sins. (Aloud.)'],
    ['t', 'Verse', 'The Resurrection of the body.'], ['t', 'Answer', 'And the Life everlasting.'],
    ['t', 'Verse', 'And unto Thee have I cried, O Lord.'], ['t', 'Answer', 'And in the morning shall my prayer prevent Thee.'],
    ['t', 'Verse', 'Let my mouth be filled with Thy praise.'], ['t', 'Answer', 'That I may sing of Thy glory, all the day long of Thy greatness.'],
    ['t', 'Verse', 'O Lord, hide Thy face from my sins.'], ['t', 'Answer', 'And blot out all mine iniquities.'],
    ['t', 'Verse', 'Create in me a clean heart, O God.'], ['t', 'Answer', 'And renew a right spirit within me.'],
    ['t', 'Verse', 'Cast me not away from Thy presence.'], ['t', 'Answer', 'And take not Thy holy Spirit from me.'],
    ['t', 'Verse', 'Restore unto me the joy of Thy salvation.'], ['t', 'Answer', 'And uphold me with Thy free spirit.'],
]
PRECES_W = [  # the longer form of weekdays goes on
    ['t', 'Verse', 'Deliver me, O Lord, from the evil man.'], ['t', 'Answer', 'And preserve me from the wicked man.'],
    ['t', 'Verse', 'Deliver me from mine enemies, O my God.'], ['t', 'Answer', 'And defend me from them that rise up against me.'],
    ['t', 'Verse', 'Deliver me from the workers of iniquity.'], ['t', 'Answer', 'And save me from bloody men.'],
    ['t', 'Verse', 'So will I sing unto Thy name for ever.'], ['t', 'Answer', 'That I may daily perform my vows.'],
    ['t', 'Verse', 'Answer us, O God of our salvation.'], ['t', 'Answer', 'Who art the confidence of all the ends of the earth, and of them that are afar off upon the sea.'],
    ['t', 'Verse', 'Make haste, O God, to deliver me.'], ['t', 'Answer', 'Make haste to help me, O Lord.'],
    ['t', 'Verse', 'Holy God, Holy Mighty, Holy Immortal.'], ['t', 'Answer', 'Have mercy on us.'],
    ['t', 'Verse', 'Bless the Lord, O my soul.'], ['t', 'Answer', 'And all that is within me, bless His holy Name.'],
    ['t', 'Verse', 'Bless the Lord, O my soul.'], ['t', 'Answer', 'And forget not all His benefits.'],
    ['t', 'Verse', 'Who forgiveth all thine iniquities.'], ['t', 'Answer', 'Who healeth all thy diseases.'],
    ['t', 'Verse', 'Who redeemeth thy life from destruction.'], ['t', 'Answer', 'Who crowneth thee with loving-kindness and tender mercies.'],
    ['t', 'Verse', 'Who satisfieth thy desire with good things.'], ['t', 'Answer', 'Thy youth is renewed like the eagle\'s.'],
]
CONFESS = [
    ['t', 'Verse', 'Our help is in the name of the Lord.'], ['t', 'Answer', 'Who made heaven and earth.'],
    ['t', 'The General Confession', 'I confess to God Almighty, to the Blessed Mary, always a Virgin, to the Blessed Michael the Archangel, to the Blessed John the Baptist, to the Holy Apostles Peter and Paul, and to all the Saints, that I have sinned exceedingly in thought, word, and deed, by my fault, by my fault, by my most grievous fault. Therefore I beseech the Blessed Mary, always a Virgin, the Blessed Michael the Archangel, the Blessed John the Baptist, the Holy Apostles Peter and Paul, and all the Saints, to pray to the Lord our God for me.'],
    ['t', 'The Absolution', 'Almighty God have mercy on us, forgive us our sins, and bring us to life everlasting.'], ['t', 'Answer', 'Amen.'],
    ['t', '', 'May the Almighty and merciful Lord grant us pardon, absolution, and remission of all our sins.'], ['t', 'Answer', 'Amen.'],
    ['r', 'Then the Office continues as follows:'],
    ['t', 'Verse', 'Vouchsafe, O Lord, this day.'], ['t', 'Answer', 'To keep us without sin.'],
    ['t', 'Verse', 'Have mercy upon us, O Lord.'], ['t', 'Answer', 'Have mercy upon us.'],
    ['t', 'Verse', 'O Lord, let Thy mercy lighten upon us.'], ['t', 'Answer', 'As our trust is in Thee.'],
]


def prp(v):
    """the Short Responsory of Prime, with the verse that changes in Paschal time"""
    al = ' Alleluia, Alleluia.'
    return [['t', '', 'Christ, Thou Son of the Living God, have mercy on us.' + al], ['t', 'Answer', 'Christ, Thou Son of the Living God, have mercy on us.' + al],
            ['t', 'Verse', v], ['t', 'Answer', 'Alleluia, Alleluia.'], ['t', 'Verse', GLV],
            ['t', 'Answer', 'Christ, Thou Son of the Living God, have mercy on us.' + al],
            ['t', 'Verse', 'Arise, O Christ, and help us. Alleluia.'], ['t', 'Answer', 'And deliver us for Thy name\'s sake. Alleluia.']]


P = {
    'name': 'Prime', 'title': 'Prime, or the First Hour',
    's': [
        ['The Beginning', [
            ['r', 'Before Prime is said inaudibly the Lord\'s Prayer, the Angelic Salutation, and the Apostles\' Creed.'],
            ['t', '', PATER], ['t', '', AVE], ['t', '', CREED_AP],
            ['r', 'Then is said aloud:'],
            ['t', 'Verse', 'Make haste, O God, to deliver me.'], ['t', 'Answer', 'Make haste to help me, O Lord.'],
            ['t', '', GLORIA],
            ['when', 'notsepta', [['t', '', 'Alleluia.']]],
            ['when', 'septua', [['r', 'From Septuagesima Sunday to Maundy Thursday instead of "Alleluia" is said:'],
                                ['t', '', 'Ceaseless praise to Thee be given, O Eternal King of heaven.']]],
        ]],
        ['The Hymn', [
            ['r', 'Then is said the following:'],
            ['hy', ['The star of morn to night succeeds,\nWe therefore meekly pray,\nMay God, in all our words and deeds,\nKeep us from harm this day.',
                    'May He in love restrain us still\nFrom tones of strife and words of ill,\nAnd wrap around and close our eyes\nTo earth\'s absorbing vanities.',
                    'May wrath and thoughts that gender shame\nNe\'er in our breasts abide,\nAnd painful abstinences tame\nOf wanton flesh the pride;',
                    'So when the weary day is o\'er\nAnd night and stillness come once more,\nBlameless and clean from spot of earth\nWe may repeat with reverent mirth —']],
            ['when', 'notpaschal', [['hy', ['To God the Father glory be,\nAnd to His Only Son,\nAnd to the Spirit, One and Three,\nWhile endless ages run.\nAmen.']]]],
            ['when', 'paschal', [['r', 'In Paschal time it is said thus, altered in honour of the Resurrection:'],
                                 ['hy', ['To Father, Son, and Paraclete,\nThe slain and risen Son,\nBe praise and glory, as is meet,\nWhile endless ages run.\nAmen.']]]],
        ]],
        ['The Psalms', [
            ['r', 'Then follow the Psalms. They are all said under one Antiphon, and on Feasts, when Five Antiphons have been said at Lauds, the First of these Five is the Antiphon at Prime, otherwise that given here is used.'],
            ['when', 'ant_sun', [['t', 'Antiphon', 'Alleluia.']]],
            ['when', 'ant_pasch', [['t', 'Antiphon', 'Alleluia.']]],
            ['when', 'ant_week', [['t', 'Antiphon', 'Blessed are they that walk.']]],
            ['when', 'ant_lent', [['t', 'Antiphon in Lent', 'As I live.']]],
            ['when', 'ant_passion', [['t', 'Antiphon for Passiontide', 'Deliver me, O Lord.']]],
            ['when', 'ant_advent', [['r', 'In Advent the Antiphon is the First Antiphon which has been said at Lauds, according to the Office of the Season.']]],
            ['ps', '53', '54', [
                'Save me, O God, by Thy Name, * and judge me by Thy strength.',
                'Hear my prayer, O God: * give ear to the words of my mouth.',
                'For strangers are risen up against me, and oppressors seek after my soul: * and have not set God before them.',
                'Behold, God is my Helper: * and the Lord upholdeth my soul.',
                'Reward Thou evil unto mine enemies: * and cut them off in Thy truth.',
                'I will freely sacrifice unto Thee: * and praise Thy Name, O Lord, for it is good.',
                'For Thou hast delivered me out of all trouble: * and mine eye hath seen [his desire upon] mine enemies.']],
            ['when', 'ps117', [['r', 'The following Psalm, "O give thanks unto the Lord," is said only on Sundays, when the Office is of the Sunday, nor is it said from Easter to Pentecost, both inclusive.'],
                ['ps', '117', '118', [
                'O give thanks unto the Lord, for He is good: * for His mercy endureth for ever.',
                'Let Israel now say that [He is good: * for] His mercy endureth for ever.',
                'Let the house of Aaron now say, * that His mercy endureth for ever.',
                'Let them now that fear the Lord say, * that His mercy endureth for ever.',
                'I called upon the Lord in distress: * and the Lord heard me and set me at large.',
                'The Lord is on my side: * I will not fear: what can man do unto me?',
                'The Lord is on my side: * and I shall see [my desire upon] them that hate me.',
                'It is better to put confidence in the Lord, * than to put confidence in man.',
                'It is better to trust in the Lord, * than to trust in princes.',
                'All nations compassed me about: * but in the Name of the Lord! for I will destroy them.',
                'They compassed me about, yea, they compassed me about: * but in the Name of the Lord! for I will destroy them.',
                'They compassed me about like bees; they burnt out as the fire of thorns: * in the Name of the Lord! for I will destroy them.',
                'They thrust sore at me, that I might fall: * but the Lord helped me.',
                'The Lord is my strength and my song, * and is become my salvation.',
                'The voice of rejoicing and salvation * is in the tabernacles of the righteous: The right hand of the Lord hath done valiantly.',
                'The right hand of the Lord hath exalted me: * the right hand of the Lord hath done valiantly.',
                'I shall not die, but live, * and declare the works of the Lord.',
                'The Lord hath chastened me sore: * but He hath not given me over unto death.',
                'Open to me the gates of righteousness; I will go into them and praise the Lord. * This is the gate of the Lord, into which the righteous shall enter.',
                'I will praise Thee, for Thou hast heard me, * and art become my salvation.',
                'The stone which the builders refused * is become the headstone of the corner.',
                'This is the Lord\'s doing: * and it is marvellous in our eyes.',
                'This is the day which the Lord hath made: * let us rejoice and be glad in it.',
                'Save me now, O Lord! O Lord, send Thou prosperity. * Blessed be he that cometh in the Name of the Lord!',
                'We have blessed you out of the house of the Lord. * God is the Lord Which hath showed us light:',
                'Keep the solemn feast-day with leafy boughs, * even unto the horns of the Altar.',
                'Thou art my God, and I will praise Thee: * Thou art my God, and I will exalt Thee.',
                '[I will give thanks unto Thee, for Thou hast heard me, * and art become my salvation.]',
                'O give thanks unto the Lord, for He is good: * for His mercy endureth for ever.']]]],
            ['when', 'ps92', [['r', 'Moreover it is not said on or after Septuagesima Sunday till Easter, but then is substituted for it Psalm xcii., "The Lord reigneth."'],
                ['ps', '92', '93', [
                'The Lord reigneth, He is clothed with majesty: * the Lord is clothed with strength, wherewith He hath girded Himself.',
                'He hath established the world also, * that it cannot be moved.',
                'Thy throne is established of old: * Thou art from everlasting.',
                'The floods have lifted up, O Lord, * the floods have lifted up their voice —',
                'The floods lift up their waves. * — But Mightier than the noise of many waters —',
                'Than the mighty breakers of the sea — * is the Lord on high!',
                'Thy testimonies are very sure: * holiness becometh Thine house, O Lord, for ever!']]]],
            ['when', 'week', [['r', 'Psalm cxvii., "O give thanks unto the Lord," is not said. On Saturday it is simply omitted, and only the three Feast-Day Psalms (viz. liii. and the two first sections of cxviii.) are said, but on the other days of the week one of the Psalms following is put in its place.']]],
            ['when', 'mon', [['ps', '23', '24', [
                'The earth is the Lord\'s and the fulness thereof; * the world, and they that dwell therein.',
                'For He hath founded it upon the seas, * and established it upon the floods.',
                'Who shall ascend into the hill of the Lord? * or who shall stand in His holy place?',
                'He that hath clean hands and a pure heart, * who hath not lifted up his soul unto vanity, nor sworn deceitfully [unto his neighbour.]',
                'He shall receive a blessing from the Lord, * and mercy from the God of his salvation.',
                'This is the generation of them that seek Him, * that seek the face [of the God] of Jacob.',
                'Lift up your gates, O ye princes, and be ye lift up, ye everlasting doors! * and the King of glory shall come in.',
                'Who is this King of glory? * The Lord strong and mighty, the Lord mighty in battle.',
                'Lift up your gates, O ye princes, and be ye lift up, ye everlasting doors! * and the King of glory shall come in.',
                'Who is this King of glory? * The Lord of hosts, He is the King of glory.']]]],
            ['when', 'tue', [['ps', '24', '25', [
                'Unto Thee, O Lord, do I lift up my soul: * O my God, I trust in Thee, let me not be ashamed.',
                'Neither let mine enemies triumph over me: * for none that wait on Thee shall be ashamed:',
                'Let them be ashamed which transgress * without cause.',
                'Show me Thy ways, O Lord, * and teach me Thy paths.',
                'Lead me in Thy truth and teach me; * for Thou art the God of my salvation: and on Thee do I wait all the day.',
                'Remember, O Lord, Thy tender mercies, * and Thy lovingkindnesses, which have been ever of old.',
                'Remember not the sins of my youth, * nor my transgressions:',
                'According to Thy mercy remember Thou me, * for Thy goodness\' sake, O Lord.',
                'Good and upright is the Lord; * therefore will He teach sinners in the way.',
                'The meek will He guide in judgment: * the meek will He teach His way.',
                'All the paths of the Lord are mercy and truth, * unto such as keep His covenant and His testimonies.',
                'For Thy name\'s sake, O Lord, pardon mine iniquity; * for it is great.',
                'What man is he that feareth the Lord? * him shall He teach in the way that He shall choose.',
                'His soul shall dwell at ease: * and his seed shall inherit the earth.',
                'The Lord is a strong rock unto them that fear Him; * and His covenant shall be made known to them.',
                'Mine eyes are ever toward the Lord: * for He shall pluck my feet out of the net.',
                'Turn Thee unto me, and have mercy upon me, * for I am desolate and afflicted.',
                'The troubles of my heart are enlarged: * O bring me out of my distresses.',
                'Look upon mine affliction and my pain: * and forgive all my sins.',
                'Consider mine enemies, for they are many: * and they hate me with cruel hatred.',
                'O keep my soul, and deliver me: * let me not be ashamed, for I put my trust in Thee.',
                'The undefiled and the upright cleave to me: * for I wait on Thee.',
                'Redeem Israel, O God, * out of all his troubles!']]]],
            ['when', 'wed', [['ps', '25', '26', [
                'Judge me, O Lord, for I have walked in mine integrity: * I have trusted also in the Lord; I shall not slide.',
                'Examine me, O Lord, and prove me: * try my reins and my heart.',
                'For Thy loving-kindness is before mine eyes: * and I have walked in Thy truth.',
                'I have not sat with vain persons, * neither will I go in with wrong-doers.',
                'I have hated the congregation of evil doers: * and will not sit with the wicked.',
                'I will wash my hands in innocency, * and I will compass Thine Altar, O Lord.',
                'That I may hear the voice of thanksgiving, * and tell of all Thy wondrous works.',
                'Lord, I have loved the beauty of Thine house, * and the place where Thine honour dwelleth.',
                'Make not my soul to perish with sinners, [O God,] * nor my life with bloody men:',
                'In whose hands is mischief, * and their right hand is full of bribes.',
                'But as for me, I will walk in mine integrity: * redeem me, and be merciful unto me.',
                'My foot standeth in uprightness: * in the congregations will I bless Thee, O Lord.']]]],
            ['when', 'thu', [['ps', '22', '23', [
                'The Lord is my Shepherd, I shall not want. * He maketh me to lie down in green pastures:',
                'He leadeth me beside the still waters. * He restoreth my soul:',
                'He leadeth me in the paths of righteousness, * for His Name\'s sake.',
                'Yea, though I walk through the valley of the shadow of death, I will fear no evil: * for Thou art with me:',
                'Thy rod and Thy staff * they comfort me.',
                'Thou preparest a table before me, * in the presence of mine enemies:',
                'Thou anointest mine head with oil: * and mine overflowing cup, O how goodly is it!',
                'Surely Thy mercy shall follow me * all the days of my life:',
                'And I will dwell in the house of the Lord * for ever.']]]],
            ['when', 'fri', [['ps', '21', '22', [
                'My God, my God, [look upon me]: why hast Thou forsaken me? * the voice of mine offences keepeth Thy deliverance far from me.',
                'O my God, I cry in the daytime, and Thou hearest not: * and in the night season — and still it is not foolishness in me.',
                'But Thou dwellest in holiness, * O Thou Praise of Israel!',
                'Our fathers trusted in Thee: * they trusted, and Thou didst deliver them.',
                'They cried unto Thee, and were delivered: * they trusted in Thee, and were not confounded.',
                'But I am a worm and no man: * a reproach of men, and despised of the people.',
                'All they that see me laugh me to scorn: * they shoot out the lip, and shake their head:',
                'He trusted in the Lord, let Him rescue him: * let Him deliver him, seeing He delighteth in him.',
                'But Thou art He That took me out of the womb: * Thou art my hope from my mother\'s breasts.',
                'I was cast upon Thee from the womb: Thou art my God from my mother\'s belly. * Be not far from me:',
                'For trouble is near: * for there is none to help.',
                'Many bulls have compassed me: * strong bulls have beset me round.',
                'They gaped upon me with their mouths, * as a ravening and a roaring lion.',
                'I am poured out like water, * and all my bones are out of joint;',
                'My heart is like melting wax * in the midst of my bowels.',
                'My strength is dried up like a potsherd, and my tongue cleaveth to my jaws: * and Thou hast brought me into the dust of death.',
                'For [many] dogs have compassed me: * the assembly of the wicked have inclosed me.',
                'They pierced my hands and my feet: * they have told all my bones:',
                'They look and stare upon me. * They part my garments among them, and cast lots upon my vesture.',
                'But be not Thy strength far from me; O Lord, * haste Thee to help me.',
                'O God, deliver my soul from the sword: * mine only one from the power of the dog!',
                'Save me from the lion\'s mouth; * and mine affliction from the horns of the unicorns.',
                'I will declare Thy name unto my brethren: * in the midst of the congregation will I praise Thee.',
                'Ye that fear the Lord, praise Him: * all ye seed of Jacob, glorify Him;',
                'Let all the seed of Israel fear Him. * For He hath not despised nor abhorred the prayer of the poor;',
                'Neither hath He hid His face from me: * but when I cried unto Him, He heard [me.]',
                'My praise shall be of Thee in the great congregation: * I will pay my vows before them that fear Him.',
                'The poor shall eat and be satisfied, and they shall praise the Lord that seek Him: * their heart shall live for ever.',
                'All the ends of the earth * shall remember and turn unto the Lord:',
                'And all the kindreds of the nations * shall worship before Him.',
                'For the kingdom is the Lord\'s: * and He hath dominion among the nations.',
                'All they that be fat upon earth have eaten and worshipped: * all they that go down to the dust shall bow before Him:',
                'My soul also shall live unto Him; * and my seed shall serve Him:',
                'The generation to come shall tell it unto the Lord: * and [the heavens] shall declare His righteousness unto a people that shall be born, whom [the Lord] hath made.']]]],
            ['ps', '118:1-16', '119:1-16', [
                'Blessed are the undefiled in the way, * who walk in the law of the Lord.',
                'Blessed are they that keep His testimonies: * that seek Him with the whole heart.',
                'They also that do no iniquity, * they walk in His ways.',
                'Thou hast commanded us * to keep Thy precepts diligently.',
                'O that my ways were directed * to keep Thy statutes.',
                'Then shall I not be ashamed, * when I have respect unto all Thy commandments.',
                'I will praise Thee with uprightness of heart, * when I shall have learned Thy righteous judgments.',
                'I will keep Thy statutes: * O forsake me not utterly.',
                'Wherewithal shall a young man cleanse his way? * by taking heed unto Thy word.',
                'With my whole heart have I sought Thee: * O let me not wander from Thy commandments!',
                'Thy word have I hid in mine heart, * that I might not sin against Thee.',
                'Blessed art Thou, O Lord: * teach me Thy statutes!',
                'With my lips * have I declared all the judgments of Thy mouth.',
                'I have rejoiced in the way of Thy testimonies, * as much as in all riches.',
                'I will meditate in Thy precepts, * and have respect unto Thy ways.',
                'I will delight myself in Thy statutes: * I will not forget Thy word.']],
            ['ps', '118:17-32', '119:17-32', [
                'Deal bountifully with Thy servant, quicken me, * and I will keep Thy word.',
                'Open Thou mine eyes, * that I may behold wondrous things out of Thy law.',
                'I am a stranger in the earth: * hide not Thy commandments from me.',
                'My soul breaketh for the longing that it hath unto Thy judgments * at all times.',
                'Thou hast rebuked the proud: * they are cursed which do err from Thy commandments.',
                'Remove from me reproach and contempt: * for I have kept Thy testimonies.',
                'Princes did sit and speak against me: * but Thy servant did meditate in Thy statutes.',
                'Thy testimonies also are my delight, * and Thy precepts my counsellors.',
                'My soul cleaveth unto the dust: * quicken Thou me according to Thy word.',
                'I have declared my ways and Thou heardest me: * teach me Thy statutes.',
                'Make me to understand the way of Thy precepts: * so shall I talk of Thy wondrous works.',
                'My soul melteth for heaviness: * strengthen Thou me according unto Thy word.',
                'Remove from me the way of lying: * and grant me Thy law graciously.',
                'I have chosen the way of truth: * Thy judgments have I not forgotten.',
                'I have stuck unto Thy testimonies, O Lord: * put me not to shame!',
                'I have run the way of Thy commandments, * since Thou hast enlarged my heart.']],
            ['when', 'creed', [['r', 'The following Creed is only said on Sundays when the Office is of the Sunday, and on Trinity Sunday. The exceptions are Easter and Pentecost Sundays, when it is not said, because they are treated as Festivals.'],
                ['ps', 'The Creed of St. Athanasius', '', [
                'Whosoever will be saved, * before all things it is necessary that he hold the Catholic Faith.',
                'Which faith except every one do keep whole and undefiled, * without doubt he shall perish everlastingly.',
                'And the Catholic Faith is this, * that we worship One God in Trinity, and Trinity in Unity.',
                'Neither confounding the Persons, * nor dividing the Substance.',
                'For there is one Person of the Father, another of the Son, * and another of the Holy Ghost.',
                'But the Godhead of the Father, of the Son, and of the Holy Ghost is all One, * the Glory Equal, the Majesty Co-Eternal.',
                'Such as the Father is, such is the Son, * and such is the Holy Ghost.',
                'The Father Uncreate, the Son Uncreate, * and the Holy Ghost Uncreate.',
                'The Father Incomprehensible, the Son Incomprehensible, * and the Holy Ghost Incomprehensible.',
                'The Father Eternal, the Son Eternal, * and the Holy Ghost Eternal.',
                'And yet They are not Three Eternals, * but One Eternal.',
                'As also there are not Three Uncreated, nor Three Incomprehensibles, * but One Uncreated, and One Incomprehensible.',
                'So likewise the Father is Almighty, the Son Almighty, * and the Holy Ghost Almighty.',
                'And yet They are not Three Almighties, * but One Almighty.',
                'So the Father is God, the Son is God, * and the Holy Ghost is God.',
                'And yet They are not Three Gods, * but One God.',
                'So likewise the Father is Lord, the Son Lord, * and the Holy Ghost Lord.',
                'And yet not Three Lords, * but One Lord.',
                'For, like as we are compelled by the Christian verity to acknowledge every Person by Himself to be God and Lord, * so are we forbidden by the Catholic Religion to say, there be Three Gods or Three Lords.',
                'The Father is made of none, * neither created, nor begotten.',
                'The Son is of the Father alone: * not made, nor created, but Begotten.',
                'The Holy Ghost is of the Father, and of the Son: * neither made, nor created, nor begotten, but Proceeding.',
                'So there is One Father, not Three Fathers; One Son, not Three Sons; * One Holy Ghost, not Three Holy Ghosts.',
                'And in this Trinity None is afore or after Other, None is greater or less than Another; * but the whole Three Persons are Co-eternal together, and Co-equal.',
                'So that in all things, as is aforesaid, * the Unity in Trinity, and the Trinity in Unity is to be worshipped.',
                'He therefore that will be saved, * must thus think of the Trinity.',
                'Furthermore, it is necessary to everlasting salvation, * that he also believe rightly the Incarnation of our Lord Jesus Christ.',
                'For the right Faith is, that we believe and confess, * that our Lord Jesus Christ, the Son of God, is God and Man.',
                'God, of the Substance of the Father, Begotten before the worlds: * and Man, of the substance of His mother, born into the world.',
                'Perfect God, and Perfect Man, * of a reasonable Soul and human Flesh subsisting.',
                'Equal to the Father as touching his Godhead, * and inferior to the Father as touching His Manhood.',
                'Who, although He be God and Man, * yet He is not Two, but One Christ.',
                'One, not by conversion of the Godhead into flesh, * but by taking of the Manhood into God.',
                'One altogether, not by confusion of Substance, * but by Unity of Person.',
                'For as the reasonable soul and flesh is one man, * so God and Man is One Christ,',
                'Who suffered for our salvation, descended into hell, * rose again the third day from the dead.',
                'He ascended into heaven. He sitteth on the right hand of the Father, God Almighty, * from whence He shall come to judge the quick and the dead.',
                'At Whose coming all men shall rise again with their bodies, * and shall give account for their own works.',
                'And they that have done good shall go into life everlasting, * and they that have done evil into everlasting fire.',
                'This is the Catholic Faith, * which except a man believe faithfully and firmly, he cannot be saved.']],
                ['r', 'Here is said the Hymn, "Glory be to the Father, &c."']]],
            ['when', 'ant_sun', [['t', 'Antiphon', 'Alleluia, Alleluia, Alleluia.']]],
            ['when', 'ant_pasch', [['t', 'Antiphon', 'Alleluia, Alleluia, Alleluia.'], ['r', 'In Paschal time a fourth time, Alleluia.']]],
            ['when', 'ant_week', [['t', 'Antiphon', 'Blessed are they that walk in Thy law, O Lord.']]],
            ['when', 'ant_lent', [['t', 'Antiphon', 'As I live, saith the Lord, I have no pleasure in the death of the wicked, but rather that he turn from his way and live.']]],
            ['when', 'ant_passion', [['t', 'Antiphon', 'Deliver me, O Lord, and set me beside Thee: and any man\'s hand may fight against me.']]],
        ]],
        ['The Chapter and Responsory', [
            ['when', 'sun', [['t', 'Chapter (1 Tim. i. 17)', 'Unto the King Eternal, Immortal and Invisible, the only God, be honour and glory for ever and ever. Amen.']]],
            ['when', 'week', [['t', 'Chapter (Zech. viii. 19)', 'Love peace and truth, saith the Lord Almighty.']]],
            ['t', 'Answer', 'Thanks be to God.'],
            ['when', 'rp_base', [
                ['t', '', 'Christ, Thou Son of the Living God, have mercy on us.'], ['t', 'Answer', 'Christ, Thou Son of the Living God, have mercy on us.'],
                ['t', 'Verse', 'Thou, That sittest at the right hand of the Father.'], ['t', 'Answer', 'Have mercy on us.'],
                ['t', 'Verse', GLV], ['t', 'Answer', 'Christ, Thou Son of the Living God, have mercy on us.'],
                ['t', 'Verse', 'Arise, O Christ, and help us.'], ['t', 'Answer', 'And deliver us for Thy name\'s sake.'],
                ['r', 'This Responsory is occasionally altered, which alterations are given in their proper places.']]],
            ['when', 'rp_pasch', [['r', 'From Low Sunday inclusive till Ascension Day exclusive it is said thus:']] + prp('Thou That hast arisen from the dead.')],
            ['when', 'rp_asc', [['r', 'From Ascension Day inclusive till Pentecost exclusive it is the same, except that instead of "Thou That hast arisen from the dead" is said:']] + prp('Thou That hast gone up above the stars.')],
            ['when', 'rp_pent', [['r', 'During the Octave of Pentecost it is still the same except that this Verse is said thus:']] + prp('Thou That sittest at the right hand of the Father.')],
        ]],
        ['The Preces', [
            ['when', 'sun', [['r', 'After the Short Responsory follow these prayers called the Preces, except on Doubles and within Octaves, when they are omitted.']] + PRECES_A],
            ['when', 'week', [['r', 'If the Preces have not been said at Lauds, then the Preces are now said, as on Sunday; but if the Lauds Preces have been said, the following longer form is used, all kneeling:']] + PRECES_A + PRECES_W],
        ] + CONFESS],
        ['The Prayer', [
            ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
            ['t', '', 'Let us pray.'],
            ['t', '', 'O Lord God Almighty, Who hast safely brought us to the beginning of this day, defend us in the same with Thy mighty power: and grant that this day we fall into no sin, but that all our thoughts, words, and works may be ordered by Thy governance to do always that is righteous in Thy sight. Through our Lord Jesus Christ, Thy Son, Who liveth and reigneth with Thee, in the unity of the Holy Ghost, One God, world without end.'],
            ['t', 'Answer', 'Amen.'],
            ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
            ['t', 'Verse', 'Bless we the Lord.'], ['t', 'Answer', 'Thanks be to God.'],
        ]],
        ['The Office of the Chapter', [
            ['r', 'Then is read the Martyrology, if it be to be read. After which the Office proceeds thus:'],
            ['t', 'Verse', 'Precious in the sight of the Lord.'], ['t', 'Answer', 'Is the death of His Saints.'],
            ['t', '', 'May Holy Mary and all the Saints plead for us with the Lord, that we may worthily be holpen and delivered by Him Who liveth and reigneth for ever and ever.'],
            ['t', 'Answer', 'Amen.'],
            ['t', 'Verse', 'Make haste, O God, to deliver me.'], ['t', 'Answer', 'Make haste to help me, O Lord.'],
            ['t', 'Verse', 'Make haste, O God, to deliver me.'], ['t', 'Answer', 'Make haste to help me, O Lord.'],
            ['t', 'Verse', 'Make haste, O God, to deliver me.'], ['t', 'Answer', 'Make haste to help me, O Lord.'],
            ['t', '', GLORIA],
            ['t', '', 'Our Father, (inaudibly,) Who art in heaven, Hallowed be Thy Name. Thy kingdom come. Thy will be done on earth, as it is in heaven. Give us this day our daily bread. And forgive us our trespasses, as we forgive them that trespass against us. (Aloud.)'],
            ['t', 'Verse', 'And lead us not into temptation.'], ['t', 'Answer', 'But deliver us from evil.'],
            ['t', 'Verse', 'Look upon Thy servants, O Lord, and upon the works of Thine hands, and order the goings of their children.'],
            ['t', 'Answer', 'And let the beauty of the Lord our God be upon us, and establish Thou the work of our hands upon us, yea, the work of our hands, establish Thou it.'],
            ['t', 'Verse', GLV], ['t', 'Answer', 'As it was in the beginning, is now, and ever shall be, world without end. Amen.'],
            ['t', '', 'Let us pray.'],
            ['t', '', 'O Lord God, King of heaven and earth, may it please Thee this day to order and to hallow, to rule and to govern our hearts and our bodies, our thoughts, our words, and our works, according to Thy law and in the doing of Thy commandments, that we, being holpen of Thee, may here, and for ever and ever, worthily be saved and delivered by Thee, O Saviour of the world, Who livest and reignest for ever and ever.'],
            ['t', 'Answer', 'Amen.'],
            ['t', '', 'Sir, be pleased to give the blessing.'],
            ['t', 'The Blessing', 'The Lord Almighty order our days and deeds in His peace.'], ['t', 'Answer', 'Amen.'],
        ]],
        ['The Short Lesson', [
            ['r', 'Then is read the Short Lesson. On all Feasts, even Simples, and some other days, this is the same as the Chapter which is to be read at None. On other days one of the following is read, according to the Season of the year.'],
            ['when', 'l1', [['r', 'From the Octave of the Epiphany till the First Sunday in Lent, and from the Octave of Pentecost till Advent Sunday, all exclusive.'], ['t', '2 Thess. iii. 5', 'And the Lord direct your hearts into the love of God, and into the patience of Christ.']]],
            ['when', 'l2', [['r', 'From Advent Sunday inclusive till Christmas Eve exclusive.'], ['t', 'Isa. xxxiii. 2', 'O Lord, be gracious unto us: for we have waited for Thee: be Thou our arm every morning, our salvation also in the time of trouble.']]],
            ['when', 'l3', [['r', 'From the First Sunday in Lent inclusive till Passion Sunday exclusive.'], ['t', 'Isa. lv. 6', 'Seek ye the Lord, while He may be found: call ye upon Him while He is near.']]],
            ['when', 'l4', [['r', 'From Passion Sunday inclusive till Maundy Thursday exclusive.'], ['t', 'Isa. l. 6', 'I hid not my face from shame and spitting. The Lord God will help me, therefore also shall I not be confounded.']]],
            ['when', 'l5', [['r', 'From Easter Sunday inclusive till Ascension Day exclusive.'], ['t', 'Col. iii. 1', 'If ye be risen with Christ, seek those things which are above, where Christ sitteth at the right hand of God: set your affections on things above, not on things on the earth.']]],
            ['r', 'When the Reader has finished the Short Lesson, he says:'],
            ['t', '', 'But Thou, O Lord, have mercy upon us.'], ['t', 'Answer', 'Thanks be to God.'],
            ['t', 'Verse', 'Our help is in the name of the Lord.'], ['t', 'Answer', 'Who made heaven and earth.'],
            ['t', 'Verse', 'Bless ye.'], ['t', 'Answer', 'May God [bless us.]'],
            ['t', 'The Blessing', 'The Lord bless us, and keep us from all evil, and bring us to life everlasting; and may the souls of the Faithful, through the mercy of God, rest in peace.'],
            ['t', 'Answer', 'Amen.'],
            ['r', 'Lastly, unless some other Hour is to follow immediately, the Lord\'s Prayer is said inaudibly.'],
        ]],
    ],
    'feasts': 'The above Office appointed for Sundays, is also said on all Feasts whatsoever, even Simples, and every day in Paschal time.',
}

SRC = ('Prime, Terce, Sext and None of the Roman Breviary, in the translation of John, Marquess of Bute, The Roman Breviary '
       '(1879), vol. 1, pp. 114–145, which is in the public domain; the hymns in Newman\'s translation. This is the '
       'Breviary of Trent as it was before the reform of 1911, with the same psalms every day.')
# written for this edition, not quoted (the rest is Bute's): office.js shows these where the Breviary sends the reader
# to a part of the book that is not here
OWN = {'The proper hour of Terce is 9 a.m.'}  # Bute's footnote, shortened


def texts():
    def items(xs):
        for it in xs:
            if it[0] == 't': yield it[2]
            elif it[0] == 'r' and it[1] not in OWN: yield it[1]
            elif it[0] == 'when': yield from items(it[2])
    def pitems(xs):
        for it in xs:
            if it[0] == 'ps': yield from (v.replace('*', '') for v in it[3])
            elif it[0] == 'hy': yield from it[1]
            elif it[0] == 'when': yield from pitems(it[2])
            else: yield from items([it])
    for _, xs in P['s']: yield from pitems(xs)
    yield P['feasts']
    yield from items(opening('Terce'))
    for k, h in H.items():
        yield from h['hymn']; yield h['pasch']
        if h['hour'] not in OWN: yield h['hour']
        yield from h['ant'].values()
        for _, vs in h['ps']: yield from (v.replace('*', '') for v in vs)
        for c in h['cap'].values():
            yield c[1]; yield from (x[1] for x in c[2]); yield c[3]; yield c[4]
        yield C['psr'] % (h['lauds'], h['name'])
        yield C['advr'] % h['lauds']
    for k in ('hymnr', 'paschr', 'capr', 'endr', 'feasts'): yield C[k]
    yield from items(C['preces']); yield from items(C['prayer']); yield from items(C['end'])
    yield C['precesr']


def verify(path):
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from liturgies import best, letters
    t = letters(re.sub(r'-\s*\n\s*', '', open(path, encoding='utf-8', errors='replace').read()))
    bad = n = 0
    seen = set()
    for x in texts():
        if x in seen: continue
        seen.add(x); n += 1
        q = letters(re.sub(r'\((?:inaudibly|aloud|Aloud),?\.?\)', '', x))
        parts = [p for p in (q[i:i + 300] for i in range(0, len(q), 300)) if len(p) > 25] or [q]
        for p in parts:
            r = best(p, t)
            if r < .9 and len(p) >= 30:
                r = max([min(best(p[:k], t), best(p[k:], t)) for k in range(15, len(p) - 14, 3)] or [r])
            if r < .9 and p is parts[0]:
                r = max(r, best(p[3:], t))  # a drop capital the OCR misread ("POE ever" for "FOR ever")
            if r < .9:
                bad += 1; print('NOT FOUND (%.2f): %s' % (r, x[:90])); break
    print('%d texts, %d not found' % (n, bad))
    return not bad


def build():
    return '__HOURS(' + json.dumps({'h': H, 'p': P, 'c': C, 'open': {k: opening(h['name']) for k, h in H.items()}, 'src': SRC},
                                   ensure_ascii=False, separators=(',', ':')) + ');\n'


if __name__ == '__main__':
    if len(sys.argv) == 3 and sys.argv[1] == '--verify':
        sys.exit(0 if verify(sys.argv[2]) else 1)
    s = build()
    if '--check' in sys.argv:
        if not os.path.exists(OUT) or open(OUT, encoding='utf-8').read() != s:
            sys.exit('FAIL: site/bible/littlehours.js is out of date. Run python3 tools/littlehours.py and commit it.')
    else:
        open(OUT, 'w', encoding='utf-8').write(s)
        print('wrote %s (%d bytes)' % (OUT, len(s.encode('utf-8'))))
