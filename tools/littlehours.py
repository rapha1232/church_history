"""Builds site/bible/littlehours.js: Terce, Sext and None of the Roman Breviary, for the Pray tab's Daily Office
(src/js/office.js, #ref-office~rh; roadmap P1-05), in the translation of John, Marquess of Bute, The Roman Breviary
(1879), vol. 1, pp. 129-145 ("Terce / Sext / None throughout the week"), which is in the public domain.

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
SRC = ('Terce, Sext and None of the Roman Breviary, in the translation of John, Marquess of Bute, The Roman Breviary '
       '(1879), vol. 1, pp. 129–145, which is in the public domain; the hymns in Newman\'s translation. This is the '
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
    return '__HOURS(' + json.dumps({'h': H, 'c': C, 'open': {k: opening(h['name']) for k, h in H.items()}, 'src': SRC},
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
