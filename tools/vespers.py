"""Builds site/bible/vespers.js: Great Vespers of the Byzantine rite, for the Pray tab's Daily Office (src/js/office.js,
#ref-office~bv; roadmap P1-05), from I. F. Hapgood, Service Book of the Holy Orthodox-Catholic Apostolic (Greco-Russian)
Church (Boston, 1906), pp. 1-15, which is in the public domain.

  python3 tools/vespers.py                 writes site/bible/vespers.js
  python3 tools/vespers.py --check         fails if site/bible/vespers.js is out of date
  python3 tools/vespers.py --verify F      checks every text against the archive.org OCR of the book saved as F
                                           (https://archive.org/details/servicebookofhol00orth, the _djvu.txt file)

The texts are Hapgood's, with the OCR's broken words and misread letters corrected (the check allows for those: each
text must match a stretch of the OCR at 90% or better, as in tools/liturgies.py). Only the fixed parts are here, as
a reader can follow them: the clergy's prayers said secretly, the Litiya and the blessing of loaves (feasts only) are
left out, and so are the changing hymns of the day (the stichera, the dogmatikon and troparion of the tone and of the
saint), which are in the Octoechos and the Menaion. The psalms are read from the reader's own Bible edition, as at
Morning and Evening Prayer; Hapgood numbers them as the Hebrew and the King James do.
"""
import json, os, re, sys

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))) + '/'
OUT = R + 'site/bible/vespers.js'
LHM = 'Lord, have mercy.'
DOX = 'to the Father, and to the Son, and to the Holy Spirit, now, and ever, and unto ages of ages.'

# a section is [title, [item...]]; an item is ["r", rubric] | ["t", speaker, text] | ["ps", psalm, title]
# | ["lit", [petition...], response] | ["pk", {weekday: [prokeimenon, [verse...]]}]
S = [
    ['The beginning', [
        ['t', 'Deacon', 'Arise, Master, give the blessing.'],
        ['t', 'Priest', 'Glory to the Holy, Consubstantial, Life-giving and Undivided Trinity always, now, and ever, and unto ages of ages.'],
        ['t', 'Choir', 'Amen.'],
        ['t', 'Priest', 'O come, let us worship God our King. O come, let us worship and fall down before Christ, our King and our God. O come, let us worship and fall down before the Very Christ, our King and our God. O come, let us worship and fall down before him.'],
        ['r', 'From Easter until Ascension Day, in place of, O come, let us worship, shall be sung:'],
        ['t', '', 'Christ is risen from the dead, trampling down Death by death, and upon those in the tomb bestowing life.'],
    ]],
    ['The Psalm of the evening', [
        ['r', 'Then shall be said or sung Psalm civ.; and the Priest, preceded by the Deacon bearing a taper, shall cense the whole temple.'],
        ['ps', '104', 'Bless the Lord, O my soul'],
    ]],
    ['The Great Litany', [
        ['lit', [
            'In peace let us pray to the Lord.',
            'For the peace that is from above, and for the salvation of our souls:',
            "For the peace of the whole world; for the welfare of God's holy Churches, and for the union of them all:",
            'For this holy Temple, and for those who with faith, devoutness, and in the fear of God have entered therein:',
            'For this city, for this holy Temple, and for every city and land, and for those who with faith dwell therein:',
            'For healthful seasons; for abundance of the fruits of the earth, and for peaceful times:',
            'For those who travel by sea or by land; for the sick and the suffering; for those who are in captivity, and for their salvation:',
            'That he will deliver us from all tribulation, wrath, peril and necessity:',
            'Succour us, save us, have mercy upon us, and keep us, O God, by thy grace:',
        ], LHM],
        ['r', 'Petitions for the bishop, the clergy and the authorities of the land are also made here.'],
        ['t', 'Deacon', 'Calling to remembrance our most holy, undefiled, most blessed and glorious Lady, the Birth-giver of God and ever-virgin Mary, with all the Saints, let us commend ourselves, and each other, and all our life unto Christ our God.'],
        ['t', 'Choir', 'To thee, O Lord.'],
        ['t', 'Priest', 'For unto thee are due all glory, honour and worship, ' + DOX],
        ['t', 'Choir', 'Amen.'],
    ]],
    ['Blessed is the man', [
        ['r', 'Then shall be said or sung several verses from the First Selection of the Psalms.'],
        ['t', '', 'Blessed is the man that hath not walked in the counsel of the ungodly. Alleluia, alleluia, alleluia.'],
        ['t', '', 'For the Lord knoweth the way of the righteous, and the way of the ungodly shall perish. Alleluia.'],
        ['t', '', 'Serve the Lord with fear, and rejoice unto him with reverence. Alleluia.'],
        ['t', '', 'Blessed are all they that put their trust in him. Alleluia.'],
        ['t', '', 'Arise, O Lord: Save me, O my God. Alleluia.'],
        ['t', '', 'Glory to the Father, and to the Son, and to the Holy Spirit, now, and ever, and unto ages of ages. Amen. Alleluia, alleluia, alleluia. Glory to thee, O Lord.'],
    ]],
    ['The Little Litany', [
        ['lit', ['Again, yet again, in peace let us pray to the Lord.',
                 'Succour us, save us, have mercy upon us, and keep us, O God, by thy grace.'], LHM],
        ['t', 'Deacon', 'Calling to remembrance our most holy, undefiled, most blessed and glorious Lady, the Birth-giver of God and ever-virgin Mary, with all the Saints, let us commend ourselves, and each other, and all our life unto Christ our God.'],
        ['t', 'Choir', 'To thee, O Lord.'],
        ['t', 'Priest', 'For thine is the majesty, and thine are the kingdom and the power and the glory, of the Father, and of the Son, and of the Holy Spirit, now, and ever, and unto ages of ages.'],
        ['t', 'Choir', 'Amen.'],
    ]],
    ['Lord, I have cried', [
        ['r', 'And here shall be sung immediately, Lord, I have cried unto thee, with its Verses, as appointed. And in the mean time the Deacon censeth the Sanctuary and all the Temple.'],
        ['t', '', 'Lord, I have cried unto thee, hear me. Hear me, O Lord. Lord, I have cried unto thee, hear me: receive the voice of my prayer when I call upon thee. Hear me, O Lord. Let my prayer be set forth in thy sight as incense, and let the lifting up of my hands be an evening sacrifice.'],
        ['ps', '141', 'Lord, I have cried'], ['ps', '142', 'I cried unto the Lord'], ['ps', '130', 'Out of the depths'], ['ps', '117', 'O praise the Lord, all ye nations'],
        ['r', 'Between the last verses the Canticles (stichera) of the day are sung in the proper Tone; they are not given here. The Glory is followed by the hymn to the Birth-giver of God (the Dogmatikon) of the Tone.'],
    ]],
    ['The Entrance', [
        ['t', 'Deacon', 'Bless, Master, the Holy Entrance.'],
        ['t', 'Priest', 'Blessed is the Entrance of thy Holy Ones, now, and ever, and unto ages of ages.'],
        ['t', 'Deacon', 'Wisdom, O believers!'],
        ['r', 'Then shall be sung the Hymn (Tropar) composed by Sophronius, Patriarch of Jerusalem.'],
        ['t', 'Choir', 'O gladsome radiance of the holy glory of the Father immortal, heavenly, holy, blessed, Jesus Christ! In that we now are come unto the setting of the sun, and behold the light of even, we hymn thee, Father, Son, and Holy Spirit, God. For meet is it that at all times thou shouldest be magnified by voices propitious, O Son of God, who bestowest life. For which cause all the world doth glorify thee.'],
    ]],
    ['The Prokeimenon', [
        ['t', 'Deacon', 'Let us attend. Wisdom!'],
        ['t', 'Priest', 'Peace be unto all.'],
        ['t', 'Reader', 'And to thy spirit.'],
        ['t', 'Deacon', 'Wisdom! Let us attend.'],
        ['pk', {
            'Sunday': ['Behold now, praise the Lord, all ye servants of the Lord.', ['Ye that stand in the temple of the Lord, even in the courts of the house of our God.'], 'Tone VIII'],
            'Monday': ['When I call upon the Lord, he will hear me.', ['Hear me when I call, O God of my righteousness.'], 'Tone IV'],
            'Tuesday': ['Thy mercy, O Lord, shall follow me all the days of my life.', ['The Lord is my shepherd, therefore can I lack nothing: he hath led me in a green pasture.'], 'Tone I'],
            'Wednesday': ["Save me, O God, for thy Name's sake, and judge me in thy strength.", ['Hear my prayer, O God, and hearken unto the words of my mouth.'], 'Tone V'],
            'Thursday': ['My help cometh even from the Lord, who hath made heaven and earth.', ['I will lift up mine eyes unto the hills, from whence cometh my help.'], 'Tone VI'],
            'Friday': ['Thou art my defence, O God, and thy goodness preventeth me.', ['Deliver me from mine enemies, O God, and save me from them that rise up against me.'], 'Tone VII'],
            'Saturday': ['The Lord is King, and hath put on glorious apparel.', ['The Lord hath put on his apparel, and hath girded himself with strength.',
                         'For he hath made the round world so sure that it shall not be moved.', 'Holiness becometh thy house, O Lord, forever.'], 'Tone VI'],
        }],
        ['r', 'Here, on certain Feasts and appointed days only, are read the Parables (the Old Testament readings).'],
    ]],
    ['The Augmented Litany', [
        ['t', 'Deacon', 'Let us say, with all our soul and with all our mind let us say.'],
        ['lit', ['O Lord Almighty, the God of our fathers, we beseech thee, hearken and have mercy.',
                 'Have mercy upon us, O God, according to thy great mercy, we beseech thee: hearken, and have mercy.',
                 'Furthermore we pray for the blessed and ever-memorable founders of this holy Temple; and for all our devout fathers and brethren, Orthodox believers, departed this life before us, who here and in all the world lie asleep in the Lord.',
                 'Furthermore we pray for mercy, life, peace, health, salvation, forgiveness and remission of sins for the servants of God, our brethren of this holy Temple.',
                 'Furthermore we pray for those who bear fruit and do good works in this holy and all-honourable Temple; for those who labour in its service; for the singers; and for the people here present, who await in firm hope thy great and rich mercies.'], LHM],
        ['r', 'Petitions for the bishop and the authorities of the land are also made here.'],
        ['t', 'Priest', 'For thou art a merciful God, who lovest mankind, and unto thee we ascribe glory, ' + DOX],
        ['t', 'Choir', 'Amen.'],
    ]],
    ['Vouchsafe, O Lord', [
        ['t', 'Reader', 'Vouchsafe, O Lord, to keep us this night without sin. Blessed art thou, O Lord, the God of our fathers, and praised and glorified is thy name forever. Amen. Let thy mercy be upon us, O Lord, even as we have set our hope on thee. Blessed art thou, O Lord; teach me thy statutes. Blessed art thou, O Master; make me to understand thy commandments. Blessed art thou, O Holy One; enlighten me with thy precepts. Thy mercy, O Lord, endureth forever: O despise not the works of thy hands. To thee belongeth worship, to thee belongeth praise, to thee belongeth glory, to the Father, and to the Son, and to the Holy Spirit, now, and ever, unto ages of ages. Amen.'],
    ]],
    ['The Litany of the evening', [
        ['t', 'Deacon', 'Let us complete our evening prayer unto the Lord.'],
        ['t', 'Choir', LHM],
        ['t', 'Deacon', 'Succour us, save us, be merciful unto us, and keep us, O God, by thy grace.'],
        ['t', 'Choir', LHM],
        ['lit', ['An evening all-perfect, holy, peaceful and sinless, let us beseech of the Lord:',
                 'An Angel of Peace, the faithful guide and guardian both of our souls and bodies:',
                 'The pardon and remission of our sins and transgressions:',
                 'All things which are profitable to our souls and bodies, and peace to the world:',
                 'That we may pass the residue of our life in peace and penitence:',
                 'A Christian ending to our life, painless, blameless, peaceful; and a good defence before the dread Judgment Seat of Christ:'], 'Grant it, O Lord.'],
        ['t', 'Deacon', 'Calling to remembrance our most holy, undefiled, most blessed and glorious Lady, the Birth-giver of God and ever-virgin Mary, with all the Saints, let us commend ourselves, and each other, and all our life unto Christ our God.'],
        ['t', 'Choir', 'To thee, O Lord.'],
        ['t', 'Priest', 'For thou art a gracious God, and lovest mankind, and unto thee we ascribe glory, ' + DOX],
        ['t', 'Choir', 'Amen.'],
        ['t', 'Priest', 'Peace be with you all.'],
        ['t', 'Choir', 'And with thy spirit.'],
        ['t', 'Deacon', 'Let us bow our heads unto the Lord.'],
        ['t', 'Choir', 'To thee, O Lord.'],
        ['t', 'Priest', 'Blessed and glorified be the majesty of thy kingdom, of the Father, and of the Son, and of the Holy Spirit, now, and ever, and unto ages of ages.'],
        ['t', 'Choir', 'Amen.'],
        ['r', 'Then the Selected Verses (aposticha) of the day are sung, and the Song of St. Simeon followeth.'],
    ]],
    ['The Song of St. Simeon', [
        ['t', 'Choir', 'Lord, now lettest thou thy servant depart in peace, according to thy word. For mine eyes have seen thy salvation, which thou hast prepared before the face of all people. To be a light to lighten the Gentiles, and to be the glory of thy people Israel.'],
        ['t', 'Reader', 'O Holy God, Holy Mighty, Holy Immortal One, have mercy upon us. (Thrice.)'],
        ['t', '', 'Glory to the Father, and to the Son, and to the Holy Spirit, now, and ever, and unto ages of ages. Amen.'],
        ['t', '', 'O all-holy Trinity, have mercy upon us. O Lord, wash away our sins. O Master, pardon our transgressions. O Holy One, visit and heal our infirmities, for thy Name\'s sake.'],
        ['t', '', 'Lord, have mercy. (Thrice.)'],
        ['t', '', 'Glory to the Father, and to the Son, and to the Holy Spirit, now, and ever, and unto ages of ages. Amen.'],
        ['t', '', 'Our Father, who art in heaven, Hallowed be thy Name. Thy kingdom come. Thy will be done on earth, As it is in heaven. Give us this day our daily bread. And forgive us our trespasses, As we forgive those who trespass against us. And lead us not into temptation; But deliver us from the Evil One:'],
        ['t', 'Priest', 'For thine is the kingdom, and the power, and the glory, of the Father, and of the Son, and of the Holy Spirit, now, and ever, and unto ages of ages.'],
        ['t', 'Choir', 'Amen.'],
        ['r', 'Then shall be sung the Hymn (troparion) of the Feast, or of the day; at the Vigil:'],
        ['t', 'Choir', 'Hail, O Virgin Birth-giver of the Lord! Mary full of grace, the Lord is with thee. Blessed art thou among women, and blessed is the fruit of thy womb. For thou hast borne the Saviour of our souls.'],
    ]],
    ['The Dismissal', [
        ['t', 'Deacon', 'Wisdom.'],
        ['t', 'Choir', 'Bless, Master.'],
        ['t', 'Priest', 'The Existing is blessed, even Christ our God, always, now, and ever, and unto ages of ages.'],
        ['t', 'Choir', 'Amen. Establish, O Lord, the Holy Orthodox Faith, and Orthodox Christians, unto ages of ages.'],
        ['t', 'Priest', 'Save us, O most pure Birth-giver of God.'],
        ['t', 'Choir', 'More honourable than the Cherubim, and beyond compare more glorious than the Seraphim, thou who without defilement barest God the Word, true Birth-giver of God, we magnify thee.'],
        ['t', 'Priest', 'Glory to thee, O Christ our God, our sure hope; glory to thee.'],
        ['t', 'Choir', 'Glory to the Father, and to the Son, and to the Holy Spirit, now, and ever, and unto ages of ages. Amen. Lord, have mercy. Bless, Master.'],
        ['t', 'Priest', 'May Christ, our true God, through the prayers of his most-holy Mother; of Saint N. (the saint of the day); and of all the Saints, have mercy upon us and save us, in that he is gracious and loveth mankind.'],
    ]],
]
SRC = ('Great Vespers from I. F. Hapgood, Service Book of the Holy Orthodox-Catholic Apostolic (Greco-Russian) Church '
       '(Boston, 1906), pp. 1–15, which is in the public domain. The fixed parts only, without the prayers the priest says '
       'secretly; the psalms in the Bible edition you read.')

# The book prints the choir's answer to each litany petition as a sign after the first: Lord, have mercy (given in
# full after the first petition) and, in the litany of the evening, Grant it, O Lord (as its Liturgy prints it in full
# for the same petitions, in the Liturgy of St John Chrysostom).
# what is not quoted from the book (rubrics written for this edition, and the litany response that the book prints
# as a sign): checked only for the texts
OWN = {'Petitions for the bishop, the clergy and the authorities of the land are also made here.',
       'Petitions for the bishop and the authorities of the land are also made here.',
       'Between the last verses the Canticles (stichera) of the day are sung in the proper Tone; they are not given here. The Glory is followed by the hymn to the Birth-giver of God (the Dogmatikon) of the Tone.',
       'Here, on certain Feasts and appointed days only, are read the Parables (the Old Testament readings).',
       'Then the Selected Verses (aposticha) of the day are sung, and the Song of St. Simeon followeth.',
       'Then shall be sung the Hymn (troparion) of the Feast, or of the day; at the Vigil:'}


def texts():
    """every quoted text, for --verify"""
    for _, items in S:
        for it in items:
            if it[0] == 't': yield it[2]
            elif it[0] == 'r' and it[1] not in OWN: yield it[1]
            elif it[0] == 'lit': yield from it[1]
            elif it[0] == 'pk':
                for p, vs, _ in it[1].values(): yield p; yield from vs


def verify(path):
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from liturgies import best, letters
    t = letters(re.sub(r'-\s*\n\s*', '', open(path, encoding='utf-8', errors='replace').read()))
    bad = n = 0
    for x in texts():
        n += 1
        q = letters(re.sub(r'\((Thrice)\.\)', '', x))
        # long texts are checked in pieces of about 300 letters: the OCR of the two-column pages interleaves them
        parts = [q[i:i + 300] for i in range(0, len(q), 300)]
        parts = [p for p in parts if len(p) > 25] or [q]
        for p in parts:
            r = best(p, t)
            if r < .9:
                bad += 1; print('NOT FOUND (%.2f): %s' % (r, x[:90])); break
    print('%d texts, %d not found' % (n, bad))
    return not bad


def build():
    return '__VESPERS(' + json.dumps({'s': S, 'src': SRC}, ensure_ascii=False, separators=(',', ':')) + ');\n'


if __name__ == '__main__':
    if len(sys.argv) == 3 and sys.argv[1] == '--verify':
        sys.exit(0 if verify(sys.argv[2]) else 1)
    s = build()
    if '--check' in sys.argv:
        if not os.path.exists(OUT) or open(OUT, encoding='utf-8').read() != s:
            sys.exit('FAIL: site/bible/vespers.js is out of date. Run python3 tools/vespers.py and commit it.')
    else:
        open(OUT, 'w', encoding='utf-8').write(s)
        print('wrote %s (%d bytes)' % (OUT, len(s.encode('utf-8'))))
