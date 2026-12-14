"""Builds site/bible/orientalhours.js: two offices of the Oriental Orthodox churches for the Pray tab's Daily Office
(src/js/office.js, #ref-office~ah and ~ag; roadmap P2-11).

  python3 tools/orientalhours.py              writes site/bible/orientalhours.js
  python3 tools/orientalhours.py --check      fails if site/bible/orientalhours.js is out of date
  python3 tools/orientalhours.py --verify F   checks every Armenian text against the archive.org OCR of Conybeare saved
                                              as F (https://archive.org/details/ritualearmenorum00cony, _djvu.txt)

The Armenian Hours (Zhamagirk): Terce, Sext and None, in the translation of F. C. Conybeare, Rituale Armenorum
(Oxford, 1905), Appendix I, "The Armenian Daily Offices", pp. 468-476, from the oldest manuscripts, with words he
supplied from the Jerusalem edition of 1889; it is in the public domain. The common texts the hours point back to
(the litany of § 4, "Remember, O Lord" § 69, "O God that dost good" § 70) are from the same appendix, pp. 448 and
463. The texts are Conybeare's, with the OCR's misread letters corrected and his footnote marks and brackets left out;
each must match a stretch of the OCR at 90% or better (as in tools/vespers.py). Where the scan cannot be read, the
text says "…" and each piece is checked on its own. The psalms are read from the reader's own Bible edition;
Conybeare numbers them as the Revised Version (the Hebrew numbering).

The Agpeya (the Coptic Book of Hours): no public-domain English Agpeya has been found (docs/product-audit/14), so
its own prayers (the Prayer of Thanksgiving, the litanies, the absolutions) are not given. What is given is the order
of each hour, which psalms and which Gospel it reads, as listed in The Agpeya (St Mark Coptic Orthodox Church, Jersey
City), "Psalms Index" and the Gospel headings, with the psalms and the Gospel in the reader's own Bible edition. The
Agpeya numbers the psalms as the Greek Septuagint; the Hebrew number is worked out here (HEB) and shown beside it.
"""
import json, os, re, sys

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))) + '/'
OUT = R + 'site/bible/orientalhours.js'

ARM_SRC = ('F. C. Conybeare, Rituale Armenorum (Oxford, 1905), Appendix I, “The Armenian Daily Offices”, pp. 448, 463 '
           'and 468–476, translated from the oldest manuscripts; in the public domain. The psalms are from your Bible edition.')
AG_SRC = ('The order of the hours, their psalms (numbered as in the Greek Septuagint) and Gospels as in The Agpeya '
          '(St Mark Coptic Orthodox Church, Jersey City); the psalms and the Gospels are from your Bible edition. '
          'The Agpeya’s own prayers are not given: no public-domain English translation has been found.')

# shared texts the hours point back to ("see above, § 4")
LITANY = [
    ['t', 'Deacon', 'For the angel of peace to be guardian of our souls, let us ask.'],
    ['t', 'Deacon', 'For the forgiveness and remission of our trespasses, let us ask.'],
    ['t', 'Deacon', 'For the great and powerful might of the holy cross, unto the succouring of our souls, let us ask.'],
    ['t', 'Deacon', 'And again in concord for our true and holy faith, let us pray to the Lord.'],
    ['t', 'Congregation', 'Lord, have mercy.'],
    ['t', 'Deacon', 'Our souls and one another let us commend to the Lord God almighty.'],
    ['t', 'Clerk', 'Unto thee, Lord, let us be commended.'],
    ['t', 'Deacon', 'Have mercy on us, Lord our God, according to thy great mercy. Let us say all with one accord, Lord, have mercy.'],
    ['t', 'Congregation', 'Lord, have mercy.'],
]
REMEMBER = ['t', 'Congregation', 'Remember, O Lord, thy ministers, our parents, our doctors, our brethren, our companions: them that feed us, them that have made vows: them that travel, them that procure us repose, labourers, confessors, penitents, captives, the sick, the oppressed: princes, malefactors, benefactors, foes, the hateful, and all who have laid commands on us through hope.']
GOODNESS = ['t', 'Priest', 'O God that dost good and art plenteous in mercy; through thy unforgetting knowledge and infinite love of mankind, remember all that have trusted in thee, and have mercy on all. Succour and save us from our several perils and trials; and account us worthy in thankfulness to praise Father and Son and holy Spirit, now and ever.']
EVERY_HOUR = 'In every hour my prayer is this: Cleanse me, O Lord, of my sins, and from the alien defend thy servants, O Lord, who lovest mankind.'
PATER = ['r', 'The hour closes with the Lord’s Prayer: Our Father, which art in heaven.']

# an item: ["r", rubric] | ["t", speaker, text] | ["ps", reference, incipit]
ARM = [
    {'k': 't', 'name': 'Terce', 'title': 'The third hour',
     'about': 'Public prayer appointed for the third hour, which is performed in honour of the descent of the Spirit of God, and in reference to the first mother’s tasting of the fruit and of the emancipation by Christ.',
     's': [
        ['The beginning', [
            ['t', '', 'Blessed art thou, holy Spirit, true God, Amen.'],
            ['ps', 'Psalm 51', 'Have mercy upon me, O God, according to thy great mercy.']]],
        ['The hymn', [
            ['t', '', 'We praise thee, Father without beginning, being of beings created out of nothing; with thy hands thou tookest matter from the dust and fashionedst man in thine image. His head was humbled and brought down to his feet, because he forgot thy commandment. Once more together with the prodigal we say: Father, I have sinned against thee before heaven.'],
            ['t', '', 'To the beings of heaven wast thou inscrutable, yet to men made visible. Thou didst put on the image engendered of dust, thou the unchangeable image of the Father. At the third hour thou mountedst the cross for the sake of Adam, the protoplast. Together with the robber, thy companion on the cross, account us worthy of the garden.'],
            ['t', '', 'King of kings, spirit of grace abundantly shed abroad; unto them that were met together in the upper chamber, to the apostles twelve, thou didst appear in tongues of fire, and settle in their hearts. Hearken to us who are met together in thy name; come down also on us in this third hour.'],
            ['t', '', EVERY_HOUR],
            ['t', '', 'And again for peace, let us pray. Praise and glory to Father, etc.']]],
        ['The proclamation and prayers', [
            ['r', 'Of John Mandakuni:'],
            ['t', 'Deacon', 'Let us all with one accord give thanks unto God who loveth mankind; and to Jesus Christ our Saviour, who freed the races of men from the condemnation of the curse; and who took away the sins of the world in this hour through his holy cross. And he freely bestowed the gift of the holy Spirit upon the blessed apostles. Let us ask in faith that we may all be made partakers of those mighty and divine benefits, through the prayers and intercession of all saints, here and in all the world.'],
            ['t', 'Deacon', 'To the end that having led according to his will in this world an innocent life of true godliness, we may receive the lot and portion of our heritage together with all his saints, to wit the dwelling-place eternal of the heavenly tents. Which was promised to his beloved ones by Jesus Christ, very God. Almighty Lord, quicken and have mercy. That we may spend this hour and the forthcoming day in peace, let us ask in faith of the Lord.'],
            ['lit'],
            ['r', 'Prayer:'],
            ['t', 'Priest', 'Thou who reposest on a throne of cherubim in majesty ineffable, and dost ever survey and visit thy creatures; who also in this hour pouredst out on thy blessed disciples the grace of thy holy Spirit: do thou, Lord, from this present hour forth, and always until the close of this life, mould and unite us in all diligence and ardour of good works. And make us worthy to become sharers of thy promised blessings, our Lord and Saviour Jesus Christ; who art praised with Father and holy Spirit, now and ever.'],
            ['t', 'Priest', 'Peace with all. Let us adore.'],
            ['t', 'Priest', 'Thou who wast before all the ages the Word God, sharer of the Father’s being, and fellow-worker in creation with the holy Spirit; who, whereas the protoplast transgressed thy commandment by tasting of the fruit, didst by the sign of thy all-victorious cross in this hour subdue his offence, and translate him unto life; and nailedst our iniquities to that cross, and promisedst life incorruptible and renewal of life to them that had hope in thee: account us also worthy, O our Lord and Saviour Jesus Christ, to participate in the same, who art praised with Father and with holy Spirit, now and ever.'],
            ['t', 'Psalm', 'Lord God blessed, blessed is the Lord continually. May we be guided by God our Saviour. God our God maketh alive, and he shall save us. Lord God blessed, blessed is the Lord continually, God our Saviour shall lead us.']]],
        ['For wayfarers', [
            ['r', 'Proclamation:'],
            ['t', 'Deacon', 'Let us ask in faith of the Lord, in behalf of wayfarers, of our fathers and brothers, of all who voyage by sea or land; to the end that the Lord our God may guide and lead them; and defend them in peace, and bring them severally home to their abodes. For he verily is our leader of life and hope of salvation; who prospers and advances his servants in peace to attain to the haven of salvation. Almighty Lord our God, quicken and have mercy.'],
            ['r', 'Prayer:'],
            ['t', 'Priest', 'Guide and lead us, O Lord our God; and teach us to walk in the paths of righteousness. Guard and defend in peace our lives and our steps. According to thy good pleasure bring to a timely issue the courses pursued by thy servants, whether in the spirit or the flesh, along thy spotless road unto eternal life.'],
            ['t', 'Priest', 'Through the grace of thy only-begotten Son, our Lord and Saviour Jesus Christ; who is become our guide to life and hope of our salvation; with whom art thou praised, Father almighty, together with thy quickening and emancipating holy Spirit, now and ever.'],
            REMEMBER, GOODNESS]],
        ['The psalms and the end', [
            ['ps', 'Psalm 23', 'The Lord shall be my shepherd.'],
            ['ps', 'Psalm 143:8-12', 'Show thou me the way.'],
            ['r', 'Proclamation:'],
            ['t', 'Deacon', 'Let us with thanksgiving pray to the goodness of God, and ask for mercy of the holy Spirit. That he may turn away from us the wrathful punishment of our transgressions, through his loving-kindness. Almighty Lord our God, quicken and have mercy.'],
            ['r', 'Prayer:'],
            ['t', 'Priest', 'Through thy peace, Spirit holy, very God, which passeth all understanding and counsel, comfort the souls of thy servants, and accept our prayers. Turn away from us the wrathful punishment of our transgressions through thy loving-kindness. Indulge and hear us. Pardon and remit our sins. Account us worthy in all thankfulness to glorify thee with Father and with Son only-begotten. Now and ever.'],
            PATER]]]},
    {'k': 's', 'name': 'Sext', 'title': 'The sixth hour',
     'about': 'Public prayer appointed for the sixth hour, which is held in honour of God the Father, and also of the passion and crucifixion of the Son of God.',
     's': [
        ['The beginning', [
            ['t', '', 'Praised be the Father holy, very God, Amen.'],
            ['ps', 'Psalm 51', 'Have mercy on me, O God.']]],
        ['The hymn', [
            ['r', 'Hymn of the sixth hour:'],
            ['t', '', 'The light of the Sun was darkened at the sixth hour of Friday, and showed that the creative light eclipsed the created light. The day-shadows hid thee hanging naked on the cross, as with a veil. Scatter and drive afar from us the heavy weight of the returning midday demon.'],
            ['t', '', 'May the heavy weight, the war which the evil ghoul in this hour wages upon us, lurking in our souls, be dispersed by the emblem of thy holy cross. May the splendour of thy truth avert from us and dispel the bolt fallen from heaven; and enkindle us with thy light.'],
            ['t', '', 'In this midday hour of daylight amiable to the eyes of our flesh, let us not be assailed and wounded by the shafts of furtive foes out of the darkness which is in secret. May the armies of angels be encamped around us, who forming one chorus with ourselves do glorify thee together with the Father.'],
            ['t', '', 'In every hour is this my prayer: From my sins cleanse me, and from the alien defend thy servants, O Lord, who lovest mankind.'],
            ['t', '', 'And again for peace, let us pray to the Lord. Praise and glory to Father and Son and holy Spirit, now and ever and to eternity of eternities, Amen.']]],
        ['The proclamation and prayers', [
            ['r', 'Proclamation of John Mandakuni:'],
            ['t', 'Deacon', 'With sober mind and diligent understanding, let us stand with one accord in prayer before our Lord and Saviour Jesus Christ. With faith let us ask of him for the angel of peace to guard and watch over our souls: that he may come and encamp around us; and keep us secure from all the fiery shafts of Satan, who hovers by day along his darkling paths; and from the scandal of the demon at noonday. Therefrom may he diligently preserve us, through the prayers and intercession of all the saints. And may God, who loveth mankind, vouchsafe to us to abide in a sober and virtuous life, unto the salvation of our souls; to the honour and glory of his quickening name.'],
            ['t', 'Deacon', 'May we receive the hope of communion in the manifesting of the only-begotten Son of God; that the body of our humility may be associated with his image and assume the likeness of the body of his glory. Forasmuch as this was promised to his loved ones by Jesus Christ our Lord, very God.'],
            ['lit'],
            ['r', 'Prayer:'],
            ['t', 'Priest', 'Put on us, O Lord our God, the armour of righteousness, that we may be strong and vanquish and overcome the assaults of Satan. Quench all his fiery shafts. May we be made secure in all his darkling paths from the scandal of the demon of the noonday hour. Sobered and chastened by fair and lovely daylight, may we stand fast in virtue for the salvation of our souls; to the honour and glory of thy holy Trinity, Amen.'],
            ['t', 'Priest', 'Peace with all.'],
            ['t', 'Priest', 'Ramparted by thy heavenly peace, guard and keep our souls, O Lord of hosts. Because thou art God of peace, and none other beside thyself do we know. And we invoke thy almighty name for the succouring of ourselves. Look upon and regard our adoration; and teach us to work the righteousness of truth, and thankfully to glorify Father and Son and holy Spirit, now and ever.'],
            ['t', 'Psalm', 'Lord, remember not our past sins. Let thy mercy come quickly unto us, for we are impoverished overmuch. Help us, O Lord our Saviour, for the glory of thy name. Lord, deliver us, and pardon our sins for thy name’s sake.']]],
        ['For the sick', [
            ['r', 'Proclamation:'],
            ['t', 'Deacon', 'For the sick and for all who are in trouble, let us pray to our Saviour Christ, to have mercy on us according to his great mercy; and to heal the ills and diseases of the souls and bodies of his servants. And having brought all unto perfect health, may he bring us in due time unto the life everlasting and painless. May he that was sent from the Father for the healing of mankind, the only-begotten Son of God, our Lord and Saviour Jesus Christ, quicken and have mercy.'],
            ['t', 'Thrice', 'Lord, have mercy.'],
            ['r', 'Prayer:'],
            ['t', 'Priest', 'Assuage the pains, and heal the infirmities of thy people, O Lord our God. Vouchsafe to all perfect health through the sign of thy all-conquering cross: whereby thou hast taken away the weakness of mankind, and condemned the enemy of our life and salvation.'],
            ['t', 'Priest', 'Thou art our life and salvation, beneficent God and plenteous of mercy; who alone art able to remit sin, and heal and relieve us of pain and sickness. To thee are manifest our wants and needs. Giver of all good things, dispense thy plenteous mercy and show it upon thy creatures, according to their several needs; by whom continually is glorified and lauded thy all-holy Trinity, now and ever, etc.'],
            REMEMBER]],
        ['The psalms and the end', [
            ['ps', 'Psalm 41', 'Blessed is he that considereth…'],
            ['ps', 'Psalm 91', 'He that dwelleth in the succour of the most High shall rest.'],
            ['t', 'Deacon', 'Let us ask in faith of the Father for the pardon and remission of our sins, that he may deliver us from sorrows and distress. May the descent upon us of the mercy and compassion of the Lord God almighty quicken us and have mercy.'],
            ['t', 'Priest', 'Father of mercies and God of all consolations, who consolest us in all our troubles, hear even now the voice of our … and accept our prayers. Avert from us the wrathful punishment of our transgressions through thy loving-kindness. Indulge and hear us. Pardon, and remit our sins. Account us worthy thankfully to glorify thee, with Father and with holy Spirit, now and ever.'],
            PATER]]]},
    {'k': 'n', 'name': 'None', 'title': 'The ninth hour',
     'about': 'Public prayer appointed for the ninth hour and held in honour of the Son of God, and also of his death and of the surrender of the rational spirit.',
     's': [
        ['The beginning', [
            ['t', '', 'Blessed be thy holy Son, very God, Amen.'],
            ['ps', 'Psalm 51', 'Have mercy upon me, O God.']]],
        ['The hymn', [
            ['r', 'Hymn of the ninth hour:'],
            ['t', '', 'The day star shared thy suffering; and for three hours the light was darkened, and regained its splendour in the ninth hour, in token that death’s shadow was ended. A torch of light effulgent, thou deliveredst up thy Spirit unto the Father. Direct us, thy fellow-wayfarers, to heaven through thy Spirit.'],
            ['t', '', 'The underworld trembled and shook, and released the enchained spirits. Rocks by thy rock were riven, and from their tombs the dead arose. Earth’s elements tottered, and the world’s pillars quaked and shuddered. Flocking to thee, let us humbly pray to be ranked with the just.'],
            ['t', '', 'Show forth thy wonders in this hour, and even now have mercy upon us. Our corrupt nature was made whole by thee; vouchsafe also that we become immune from pain and woe. In return for thy quickening death, quicken us, beneficent Lord; thee we beseech, as did the thief. Remember us in the dreadful day.'],
            ['t', '', 'In every hour is this my prayer: Cleanse me of my sins, O Lord; and defend thy servants from the alien, O Lord, who lovest mankind.'],
            ['t', '', 'And again for peace, let us pray. Praise and glory…']]],
        ['The proclamation and prayers', [
            ['r', 'Of John Mandakuni:'],
            ['t', 'Deacon', 'With holy heart and firm faith, let us stand with one accord in prayer before our Lord and Saviour, Jesus Christ; remembering his signal and immeasurable acts of grace: his endurance of the cross whereby he gave us life: the shedding of his blood whereby he gave us freedom. And much more beside, that was like unto all this, he bore in this hour for sake of us sinners.'],
            ['t', 'Deacon', 'And let us, bearing in mind all this, cleanse from sin our thoughts and words and works. Let us perfect the holiness of ourselves through fear of God. Let us not delay to confess our sins to him, and ask for remission of the same; lest we perish unrepentant, and be eternally lost. But while we have time still in our hand, let us do good in this life; having as an example of how to live all saints and triumphant champions, as many as from the beginning were pleasing to the Lord and Saviour of all.'],
            ['t', 'Deacon', 'Through whose prayers and intercession, may God, who loveth mankind, vouchsafe to us ever to ponder and perform that which pleases him and is expedient for us. And may we be made to share in his inestimable gifts, which were promised to his loved ones by Jesus Christ our Lord, very God. Quicken us and have mercy. Let us ask of the Lord to pass this hour and the impending night in peace.'],
            ['lit'],
            ['r', 'Prayer:'],
            ['t', 'Priest', 'Lord of hosts, who by thy voluntary death in this hour madest us to live who were before dead in our sins; and nailedst the seal and instrument of our condemnation to the cross; and graciously gavest to mankind freedom from the service of corruption, unto the freedom of glory, through shedding of thy holy blood.'],
            ['t', 'Priest', 'Accept even now our prayers; and prosper and advance us in right faith and virtuous life to abide in this world. That we may be made worthy, together with all thy saints, of the joys that are eternal and heavenly; and may thankfully glorify thee, with Father and holy Spirit, now and ever.'],
            ['t', 'Priest', 'Peace with all. Let us adore.'],
            ['t', 'Priest', 'God of much mercy, establisher of peace, confirm our souls in thy peace, wherein thou holdest according to their several orders all thy creatures, controlling them by thy right governance. Forasmuch as this is truly thy will, that we abide in peaceful and spiritual love towards one another, and await with sober and wakeful mind the manifesting of the mighty God, and of our Saviour Jesus Christ; may we be made worthy to meet and rencounter him in the air. May we stand with cheerful countenance on thy right hand, with saints and with lovers of thy holy name. And may we inherit the kingdom prepared from the beginning of the world for thy saints. And together with them let us thankfully magnify thee, with Father and all-holy Spirit, now and ever.'],
            ['t', 'Psalm', 'O Lord, forsake us not utterly, because of thy holy name. Break not thy covenants, and take not thy mercy from us. For Abraham’s sake, thy beloved one; Isaac’s, thy servant; and Israel’s, thy holy one. O Lord, forsake us not, etc.']]],
        ['The supplication', [
            ['r', 'Proclamation:'],
            ['t', 'Deacon', 'Let us beseech our Saviour Christ, the giver of life, who by his voluntary crucifixion saved his creatures, and by the shedding of his blood vouchsafed remission to those who put their trust in him. Almighty Lord our God, quicken and have mercy.'],
            ['t', 'Priest', 'We fall down before thee, O God, beneficent and plenteous of mercy; we beseech thee with all our hearts and entreat of thee for compassion, as thou didst promise to thy servants, saying: Whatsoever ye shall ask for in faith, in the Son’s name of the Father, shall be given unto you.'],
            ['t', 'Priest', 'Show thy favour even now to them who have faith in thee, and fulfil as may be expedient for us our petitions; for in thee have we found refuge. And with thine abundant mercy comfort us in this life; and be our guide to bring us home into thy ineffable kingdom of heaven. Unto the glory and honour of thy all-holy Trinity, now and ever.'],
            REMEMBER, GOODNESS]],
        ['For the departed', [
            ['ps', 'Psalm 116', 'I loved that the Lord should hear the voice of my prayer.'],
            ['ps', 'Psalm 117', 'Bless the Lord, all ye nations.'],
            ['t', '', 'On the souls that are at rest, Christ our God, bestow repose and show forth thy mercy. And to us sinners vouchsafe remission of our trespasses.'],
            ['t', 'Deacon', 'For the souls that are at rest let us pray to our Saviour Christ, that he may set them in array with the just ones. And may he quicken us with the grace of his mercy. O almighty Lord, our God, quicken and have mercy.'],
            ['t', 'Thrice', 'Lord, have mercy.'],
            ['t', 'Priest', 'Christ, Son of God, who cherishest not anger, but art good and compassionate, have pity out of thy creative love on the souls of thy servants that are gone to their rest. Remember them in the day of thy great advent in thy kingdom. Account them worthy of mercy, of pardon and remission of sin. Set them in array, and make them to shine with thy saints in the rank of the right hand. For thou art Lord and maker of all, … of quick and of dead. And to thee is due glory, rule and honour.'],
            ['r', 'Our Father, which art in heaven.'],
            ['t', '', 'Blessed be our Lord and Saviour Jesus Christ. Amen.'],
            ['t', 'Priest', 'May God who loveth mankind accept our psalmody and prayers, and vouchsafe to us remission of our sins and trespasses. May he deliver us from evil and defend us from sin. And to him be glory for ever and ever, Amen.']]]]},
]

# the Agpeya: [key, name, time, theme (ours, from the Agpeya's introduction), psalms (Septuagint numbers), Gospel]
AG = [
    ['p', 'Prime', 'The first hour, at 6 in the morning', 'The light of the world, the Resurrection and the creation.',
     [1, 2, 3, 4, 5, 6, 8, 11, 12, 14, 15, 18, 24, 26, 62, 66, 69, 112, 142], 'John 1:1-17'],
    ['t', 'Terce', 'The third hour, at 9 in the morning', 'Christ’s trial before Pilate, and the coming of the Holy Spirit at Pentecost.',
     [19, 22, 23, 25, 28, 29, 33, 40, 42, 44, 45, 46], 'John 14:26-15:4'],
    ['s', 'Sext', 'The sixth hour, at noon', 'The Crucifixion.',
     [53, 56, 60, 62, 66, 69, 83, 84, 85, 86, 90, 92], 'Matthew 5:1-16'],
    ['n', 'None', 'The ninth hour, at 3 in the afternoon', 'The death of Christ on the cross.',
     [95, 96, 97, 98, 99, 100, 109, 110, 111, 112, 114, 115], 'Luke 9:10-17'],
    ['v', 'Vespers', 'The eleventh hour, at sunset', 'The taking down of Christ from the cross; the labourers of the eleventh hour.',
     [116, 117, 119, 120, 121, 122, 123, 124, 125, 126, 127, 128], 'Luke 4:38-41'],
    ['c', 'Compline', 'The twelfth hour, before sleep', 'The burial of Christ, and the end of life.',
     [129, 130, 131, 132, 133, 136, 137, 140, 141, 145, 146, 147], 'Luke 2:25-32'],
]
AG_ORDER = ('Each hour begins with the Lord’s Prayer, the Prayer of Thanksgiving and Psalm 50 (51 in the Hebrew numbering). '
            'Then come the psalms of the hour and its Gospel, the hour’s litanies (troparia), “Lord, have mercy” forty-one times, '
            '“Holy, holy, holy”, the Lord’s Prayer, the absolution and the closing prayer.')


def heb(n):
    """a Septuagint psalm number as a Hebrew (King James) reference"""
    if n <= 8 or n >= 148: return 'Psalm %d' % n
    if n == 9: return 'Psalm 9-10'
    if n <= 112: return 'Psalm %d' % (n + 1)
    if n == 113: return 'Psalm 114-115'
    if n == 114: return 'Psalm 116:1-9'
    if n == 115: return 'Psalm 116:10-19'
    if n <= 145: return 'Psalm %d' % (n + 1)
    return 'Psalm 147:1-11' if n == 146 else 'Psalm 147:12-20'


def agpeya():
    return [{'k': k, 'name': nm, 'time': tm, 'theme': th, 'ps': [[n, heb(n)] for n in ps], 'gospel': g} for k, nm, tm, th, ps, g in AG]


def texts():
    """every quoted Armenian text, for --verify"""
    for it in [REMEMBER, GOODNESS] + LITANY:
        yield it[2]
    for h in ARM:
        yield h['about']
        for _, items in h['s']:
            for it in items:
                if it[0] == 't' and it[2] != 'Lord, have mercy.': yield it[2]


def clause(c, t, best, letters):
    """a clause, or (when a page break falls inside it) its two halves"""
    r = best(letters(c), t)
    if r >= .9: return r
    w = c.split(); h = len(w) // 2
    return min(best(letters(' '.join(w[:h])), t), best(letters(' '.join(w[h:])), t)) if h >= 2 else r


def verify(path):
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from liturgies import best, letters
    t = letters(re.sub(r'-\s*\n\s*', '', open(path, encoding='utf-8', errors='replace').read()))
    bad = n = 0
    for x in texts():
        n += 1
        # checked a sentence at a time: in the OCR a page's footnotes and running head can fall inside a paragraph
        for piece in x.split('…'):
            for p0 in re.split(r'(?<=[.;:])\s+', piece):
                p = letters(p0)
                if len(p) <= 12: continue
                r = best(p, t)
                if r < .9:   # a footnote can cut a sentence: then each clause must be found
                    r = min([clause(c, t, best, letters) for c in re.split(r'[,;]\s+', p0) if len(letters(c)) > 12] or [r])
                if r < .9:
                    bad += 1; print('NOT FOUND (%.2f): %s' % (r, piece[:90])); break
    print('%d texts, %d not found' % (n, bad))
    return not bad


def build():
    return '__ORIENTAL(' + json.dumps({'arm': ARM, 'lit': LITANY, 'armSrc': ARM_SRC, 'ag': agpeya(), 'agOrder': AG_ORDER, 'agSrc': AG_SRC},
                                       ensure_ascii=False, separators=(',', ':')) + ');\n'


if __name__ == '__main__':
    if len(sys.argv) == 3 and sys.argv[1] == '--verify':
        sys.exit(0 if verify(sys.argv[2]) else 1)
    s = build()
    if '--check' in sys.argv:
        if not os.path.exists(OUT) or open(OUT, encoding='utf-8').read() != s:
            sys.exit('FAIL: site/bible/orientalhours.js is out of date. Run python3 tools/orientalhours.py and commit it.')
    else:
        open(OUT, 'w', encoding='utf-8').write(s)
        print('wrote %s (%d bytes)' % (OUT, len(s.encode('utf-8'))))
