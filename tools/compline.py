"""Builds site/bible/compline.js: Compline of the Roman Breviary, for the Pray tab's Daily Office (src/js/office.js,
#ref-office~rc; roadmap P1-05), in the translation of John, Marquess of Bute, The Roman Breviary (1879), vol. 1,
pp. 171-178 ("Compline throughout the week"), which is in the public domain.

  python3 tools/compline.py                writes site/bible/compline.js
  python3 tools/compline.py --check        fails if site/bible/compline.js is out of date
  python3 tools/compline.py --verify F     checks every text against the archive.org OCR of the volume saved as F
                                           (https://archive.org/details/romanbre01cath, the _djvu.txt file)

This is Compline as the Breviary of Trent had it before the reform of 1911: the same psalms every night (4, 30:1-6,
90 and 133 in the Latin numbering), with the hymn in Newman's translation. The texts are Bute's, with the OCR's
broken words and misread letters corrected (each must match a stretch of the OCR at 90% or better, as in
tools/liturgies.py); his square brackets, which mark words not in the Hebrew, are kept; his footnotes are left out.
What changes with the season (the alleluias of Paschal time, the Septuagesima verse, the anthem of the Blessed
Virgin) is chosen by date in src/js/office.js; the rubrics that say when are Bute's own, quoted with the texts.
"""
import json, os, re, sys

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))) + '/'
OUT = R + 'site/bible/compline.js'
GLORIA = 'Glory be to the Father, and to the Son, and to the Holy Ghost. As it was in the beginning, is now, and ever shall be, world without end. Amen.'

# items: ["r", rubric] | ["t", speaker, text] | ["ps", latin number, hebrew number, [verse...]] | ["hy", [stanza...]]
# | ["when", key, [item...]]: shown only in that season (keys in office.js renderRC: paschal, notpaschal, septua,
# notsepta, eastertide (the Saturday after Easter to the Saturday after Pentecost), noteastertide)
S = [
    ['The Blessing', [
        ['r', 'At the beginning of Compline the Reader says:'],
        ['t', 'Reader', 'Sir, be pleased to give the blessing.'],
        ['t', 'Blessing', 'May the Almighty Lord grant us a quiet night and a perfect end.'],
        ['t', 'Answer', 'Amen.'],
    ]],
    ['The Short Lesson', [
        ['t', '1 Pet. v. 8', 'Brethren, be sober, be vigilant: because your adversary the devil as a roaring lion walketh about, seeking whom he may devour: whom resist, stedfast in the faith.'],
        ['t', '', 'But Thou, O Lord, have mercy upon us.'],
        ['t', 'Answer', 'Thanks be to God.'],
        ['t', 'Verse', 'Our help is in the name of the Lord.'],
        ['t', 'Answer', 'Who made heaven and earth.'],
    ]],
    ['The Confession', [
        ['r', 'Then the Lord\'s Prayer is said inaudibly.'],
        ['t', '', 'Our Father, Who art in heaven, Hallowed be Thy Name. Thy Kingdom come. Thy will be done on earth, as it is in heaven. Give us this day our daily bread. And forgive us our trespasses, as we forgive them that trespass against us. And lead us not into temptation, but deliver us from evil. Amen.'],
        ['r', 'After this is said the General Confession and Absolution.'],
        ['t', '', 'I confess to God Almighty, to the Blessed Mary, always a Virgin, to the Blessed Michael the Archangel, to the Blessed John the Baptist, to the Holy Apostles Peter and Paul, and to all the Saints, that I have sinned exceedingly in thought, word, and deed, by my fault, by my fault, by my most grievous fault. Therefore I beseech the Blessed Mary, always a Virgin, the Blessed Michael the Archangel, the Blessed John the Baptist, the Holy Apostles Peter and Paul, and all the Saints, to pray to the Lord our God for me.'],
        ['t', 'The Absolution', 'Almighty God have mercy on us, forgive us our sins, and bring us to life everlasting.'],
        ['t', 'Answer', 'Amen.'],
        ['t', '', 'May the almighty and merciful Lord grant us pardon, absolution, and remission of all our sins.'],
        ['t', 'Answer', 'Amen.'],
        ['t', 'Verse', 'Turn us, O God of our salvation.'],
        ['t', 'Answer', 'And cause Thine anger toward us to cease.'],
        ['t', 'Verse', 'Make haste, O God, to deliver me.'],
        ['t', 'Answer', 'Make haste to help me, O Lord.'],
        ['t', '', GLORIA],
        ['when', 'notsepta', [['t', '', 'Alleluia.']]],
        ['when', 'septua', [['r', 'From the Saturday before Septuagesima Sunday to Maundy Thursday, instead of "Alleluia" is said:'],
                            ['t', '', 'Ceaseless praise to Thee be given, O Eternal King of heaven.']]],
    ]],
    ['The Psalms', [
        ['r', 'Then follow the Psalms. They are all said under one Antiphon.'],
        ['when', 'notpaschal', [['t', 'Antiphon', 'Have mercy.']]],
        ['when', 'paschal', [['t', 'Antiphon in Paschal time', 'Alleluia.']]],
        ['ps', '4', '4', [
            'When I called, the God of my righteousness heard me: * Thou hast enlarged me when I was in distress:',
            'Have mercy upon me, * and hear my prayer.',
            'O ye sons of men, how long will ye be dull of heart? * Why will ye love vanity, and seek after leasing?',
            'But know that the Lord hath set apart for Himself him that is holy: * the Lord will hear when I call unto Him.',
            'Be ye angry and sin not: * what ye speak in your heart, repent upon your bed.',
            'Offer the sacrifices of righteousness, and put your trust in the Lord. * There be many that say: Who will show us any good?',
            'Lord, Thou hast set upon us the light of Thy countenance. * Thou hast put gladness in my heart,',
            'More than in the time that their corn, and wine, [and oil] * increased.',
            'I will both lay me down in peace, * and sleep,',
            'For Thou, Lord, only * makest me to dwell in safety.']],
        ['ps', '30', '31:1-6', [
            'In Thee, O Lord, do I put my trust, let me never be ashamed; * deliver me in Thy righteousness.',
            'Bow down Thine ear to me, * deliver me speedily.',
            'Be Thou to me a God, a Preserver, and an house of defence, * to save me.',
            'For Thou art my strength and my refuge, * and for Thy Name\'s sake Thou wilt lead me and nourish me.',
            'Thou wilt pull me out of the net, that they have laid privily for me, * for Thou art my Preserver.',
            'Into Thy hands I commend my spirit: * Thou hast redeemed me, O Lord God of truth!']],
        ['ps', '90', '91', [
            'He that dwelleth in the help of the Most High, * shall abide under the shadow of the God of heaven.',
            'He will say to the Lord: Thou art my refuge, and my fortress, * my God, in Him will I trust.',
            'For He shall deliver me from the snare of the fowler, * and from the noisome pestilence.',
            'He shall cover thee with His wings, * and under His feathers shalt thou trust:',
            'His truth shall be thy shield. * Thou shalt not be afraid for the terror by night;',
            'For the arrow that flieth by day, for the pestilence that walketh in darkness, * for the evil spirit that wasteth at noon-day.',
            'A thousand shall fall at thy side, and ten thousand at thy right hand: * but it shall not come nigh thee.',
            'Yea, with thine eyes shalt thou behold: * and see the reward of the wicked.',
            'Because Thou, O Lord, art my trust: * thou hast made the Most High thy refuge.',
            'There shall no evil befall thee, * neither shall any plague come nigh thy dwelling.',
            'For He hath given His Angels charge over thee, * to keep thee in all thy ways:',
            'They shall bear thee up in their hands, * lest haply thou dash thy foot against a stone.',
            'Thou shalt tread upon the adder and the cockatrice: * the lion also and the dragon shalt thou trample under feet.',
            'Because he hath set his trust upon Me, therefore will I deliver him: * I will defend him because he hath known My Name.',
            'He shall call upon Me, and I will answer him: * I am with him in trouble: I will deliver him and glorify him.',
            'With long life will I satisfy him: * and show him My salvation.']],
        ['ps', '133', '134', [
            'Behold [now,] bless ye the Lord, * all ye servants of the Lord.',
            'Which stand in the house of the Lord, * [even in the courts of the house of our God,]',
            'By night. Lift up your hands toward the sanctuary, * and bless the Lord.',
            'The Lord That made heaven and earth, * bless thee out of Zion!']],
        ['when', 'notpaschal', [['t', 'Antiphon', 'Have mercy upon me, O Lord, and hear my prayer.']]],
        ['when', 'paschal', [['t', 'Antiphon in Paschal time', 'Alleluia, Alleluia, Alleluia.']]],
    ]],
    ['The Hymn', [
        ['hy', ['Now that the day-light dies away,\nBy all Thy grace and love,\nThee, Maker of the world, we pray\nTo watch our bed above.',
                'Let dreams depart and phantoms fly,\nThe offspring of the night,\nKeep us, like shrines, beneath Thine eye,\nPure in our foes\' despite.']],
        ['when', 'notpaschal', [['hy', ['This grace on Thy redeemed confer,\nFather, Co-equal Son,\nAnd Holy Ghost, the Comforter,\nEternal Three in One.\nAmen.']]]],
        ['when', 'paschal', [['r', 'In Paschal time it is said thus, altered in honour of the Resurrection:'],
                             ['hy', ['To Father, Son, and Paraclete,\nThe slain and Risen Son,\nBe praise and glory, as is meet,\nWhile endless ages run.\nAmen.']]]],
        ['r', 'Newman\'s translation of Te lucis ante terminum, as in the Breviary.'],
    ]],
    ['The Chapter and Responsory', [
        ['t', 'Jer. xiv. 9', 'Yet Thou, O Lord, art in the midst of us, and Thy [holy] name is called upon us: leave us not, [O Lord our God.]'],
        ['t', 'Answer', 'Thanks be to God.'],
        ['when', 'noteastertide', [
            ['t', '', 'Into Thy hands, O Lord, I commend my spirit.'],
            ['t', 'Answer', 'Into Thy hands, O Lord, I commend my spirit.'],
            ['t', 'Verse', 'Thou hast redeemed us, O Lord God of truth.'],
            ['t', 'Answer', 'I commend my spirit.'],
            ['t', 'Verse', 'Glory be to the Father, and to the Son, and to the Holy Ghost.'],
            ['t', 'Answer', 'Into Thy hands, O Lord, I commend my spirit.'],
            ['t', 'Verse', 'Keep us, O Lord, as the apple of the eye.'],
            ['t', 'Answer', 'Hide us under the shadow of Thy wings.']]],
        ['when', 'eastertide', [
            ['r', 'From the Saturday after Easter inclusive to the Saturday after Pentecost exclusive, the above is said thus:'],
            ['t', '', 'Into Thy hands, O Lord, I commend my spirit. Alleluia, Alleluia.'],
            ['t', 'Answer', 'Into Thy hands, O Lord, I commend my spirit. Alleluia, Alleluia.'],
            ['t', 'Verse', 'Thou hast redeemed us, O Lord God of truth.'],
            ['t', 'Answer', 'Alleluia, Alleluia.'],
            ['t', 'Verse', 'Glory be to the Father, and to the Son, and to the Holy Ghost.'],
            ['t', 'Answer', 'Into Thy hands, O Lord, I commend my spirit. Alleluia, Alleluia.'],
            ['t', 'Verse', 'Keep us, O Lord, as the apple of the eye. Alleluia.'],
            ['t', 'Answer', 'Hide us under the shadow of Thy wings. Alleluia.']]],
    ]],
    ['The Song of Simeon', [
        ['t', 'Antiphon', 'O Lord, keep us.'],
        ['ps', 'Luke ii. 29', '', [
            'Lord, now lettest Thou Thy servant depart in peace, * according to Thy word:',
            'For mine eyes have seen * Thy Salvation,',
            'Which Thou hast prepared * before the face of all people;',
            'A Light to lighten the Gentiles, * and the glory of Thy people Israel.']],
        ['t', '', GLORIA],
        ['t', 'Antiphon', 'O Lord, keep us waking, guard us sleeping: that we may wake with Christ and rest in peace.'],
        ['when', 'paschal', [['t', '', 'Alleluia.']]],
    ]],
    ['The Preces', [
        ['r', 'Then follow these short prayers, called the Preces. They are omitted on Doubles and within Octaves. In Advent, Lent, and the Ember Days they are said kneeling.'],
        ['t', '', 'Kyrie eleison.'], ['t', 'Answer', 'Christe eleison.'], ['t', '', 'Kyrie eleison.'],
        ['t', '', 'Our Father, (inaudibly,) Who art in heaven, Hallowed be Thy Name. Thy kingdom come. Thy will be done on earth, as it is in heaven. Give us this day our daily bread. And forgive us our trespasses, as we forgive them that trespass against us. (Aloud)'],
        ['t', 'Verse', 'And lead us not into temptation.'], ['t', 'Answer', 'But deliver us from evil.'],
        ['t', '', 'I believe (inaudibly) in God the Father Almighty, Maker of heaven and earth. And in Jesus Christ, His Only Son, our Lord: Who was conceived by the Holy Ghost, born of the Virgin Mary, suffered under Pontius Pilate, was crucified, dead, and buried: He descended into hell: the third day He rose again from the dead: He ascended into heaven, and sitteth on the right hand of God the Father Almighty. From thence He shall come to judge the quick and the dead. I believe in the Holy Ghost, the Holy Catholic Church, the Communion of Saints, the Forgiveness of sins, (aloud)'],
        ['t', 'Verse', 'The Resurrection of the body.'], ['t', 'Answer', 'And the Life everlasting.'],
        ['t', 'Verse', 'Blessed art Thou, O Lord God of our fathers.'], ['t', 'Answer', 'And to be praised and glorified above all for ever.'],
        ['t', 'Verse', 'Bless we the Father, and the Son, and the Holy Ghost.'], ['t', 'Answer', 'Let us praise and exalt Him above all for ever.'],
        ['t', 'Verse', 'Blessed art Thou, O Lord, in the firmament of heaven.'], ['t', 'Answer', 'And to be praised, and glorified, and exalted above all for ever.'],
        ['t', 'Verse', 'May the Lord, the Almighty and merciful, bless and keep us.'], ['t', 'Answer', 'Amen.'],
        ['t', 'Verse', 'Vouchsafe, O Lord, this night.'], ['t', 'Answer', 'To keep us without sin.'],
        ['t', 'Verse', 'Have mercy upon us, O Lord.'], ['t', 'Answer', 'Have mercy upon us.'],
        ['t', 'Verse', 'O Lord, let Thy mercy lighten upon us.'], ['t', 'Answer', 'As our trust is in Thee.'],
    ]],
    ['The Prayer', [
        ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
        ['t', '', 'Let us pray.'],
        ['t', '', 'Visit, we beseech Thee, O Lord, this habitation, and drive far from it all snares of the enemy: let Thine holy Angels dwell herein, to keep us in peace, and may Thy blessing be always upon us. Through our Lord Jesus Christ Thy Son, Who liveth and reigneth with Thee, in the unity of the Holy Ghost, one God, world without end.'],
        ['t', 'Answer', 'Amen.'],
        ['t', 'Verse', 'Hear my prayer, O Lord.'], ['t', 'Answer', 'And let my cry come unto Thee.'],
        ['t', 'Verse', 'Bless we the Lord.'], ['t', 'Answer', 'Thanks be to God.'],
        ['t', 'The Blessing', 'May the Almighty and Merciful Lord, the Father, the Son, and the Holy Ghost, bless and keep us.'],
        ['t', 'Answer', 'Amen.'],
    ]],
]
# the anthem of the Blessed Virgin, by season (office.js chooses): [title, when (Bute's rubric), antiphon, verse, answer, prayer]
BVM = {
    'alma': ['Alma Redemptoris Mater', 'From the Vespers of the Saturday before Advent Sunday till those of Candlemas, both inclusive.',
             "Maiden! Mother of Him Who redeemed us, thou that abidest Heaven's open gate, and the Star of the Sea, come, succour the fallen! Fallen indeed we are, but fain would rise by thy succour. Thou that beyond nature's course, hast borne in time the Eternal; Thou that a Virgin before, in, and after that childbirth remainest, From the Archangel's lip the quickening message receiving, Mother of Jesus and us, turn thine eyes of mercy on sinners.",
             'The Angel of the Lord announced unto Mary.', 'And she conceived of the Holy Ghost.',
             'We beseech Thee, O Lord, pour Thy grace into our hearts; that, as we have known the Incarnation of Thy Son Jesus Christ by the message of an Angel, so by His Cross and Passion we may be brought to the glory of His Resurrection. Through the same Christ our Lord.'],
    'almax': ['Alma Redemptoris Mater', 'From the First Vespers of Christmas: the same anthem, with this verse, answer and prayer.',
              None, 'After thy delivery thou still remainest a Virgin undefiled.', 'Mother of God, pray for us.',
              'O God, Who, by the fruitful virginity of the Blessed Mary, hast given unto mankind the rewards of everlasting life; grant, we beseech Thee, that we may continually feel the might of her intercession; through whom we have worthily received the Author of our life, our Lord Jesus Christ Thy Son.'],
    'ave': ['Ave Regina caelorum', 'From the Compline of the 2d day of February inclusive to Maundy Thursday exclusive.',
            'Hail, O Mary, Queen of heaven,\nQueen of Angel worlds on high,\nHail, O Rod to Jesse given,\nBlessed Portal of the sky,\nHail, O Lady, bright and glorious,\nClothed in beauty, pure and true,\nVirgin! o\'er sin\'s stain victorious,\nSinners for thy succour sue.',
            'Holy Virgin, my praise by thee accepted be.', 'Give me strength against thine enemies.',
            'Most merciful God, grant, we beseech Thee, a succour unto the frailty of our nature, that as we keep ever alive the memory of the holy Mother of God, so by the help of her intercession we may be raised up from the bondage of our sins. Through the same Christ our Lord.'],
    'regina': ['Regina caeli', 'From the First Compline of Easter inclusive till the First Vespers of Trinity Sunday exclusive.',
               'Rejoice! rejoice! thou Queen of Heaven, Alleluia.\nFor He That thee for Son was given. Alleluia.\nAs He promised is arisen. Alleluia.\nMother, pray to Him for us, Alleluia.',
               'O Virgin Mary, be glad and rejoice. Alleluia.', 'For the Lord is risen indeed. Alleluia.',
               'O God, Who dost vouchsafe to gladden the whole world by the resurrection of Thy Son our Lord Jesus Christ; grant, we beseech Thee, that by the help of His Mother the Virgin Mary, we may finally attain unto the gladness of life everlasting. Through the same Christ our Lord.'],
    'salve': ['Salve Regina', 'From the First Vespers of Trinity Sunday inclusive till the Vespers of Saturday before Advent Sunday exclusive.',
              'Hail, O Queen, Mother of mercy! hail, our life, our sweetness, and our hope! To thee we cry, the banished sons of Eve. Toward thee we sigh, weeping and groaning in this vale of tears. Ah, then, thou our Advocate, turn on us those merciful eyes of thine! And, after this our exile, show to us Jesus, the blessed Fruit of thy womb. O most merciful, O most gracious, O most sweet Virgin Mary!',
              'Pray for us, holy Mother of God.', 'That we may be made worthy of the promises of Christ.',
              'O Almighty and everlasting God, Who, by the co-operation of the Holy Ghost, didst make ready both the body and soul of the glorious Virgin and Mother Mary worthily to become a meet dwelling for Thy Son; grant that as we rejoice in her memory, so by her pitiful intercession we may be delivered from the evils that continually hang over us, and finally from everlasting death. Through the same Christ our Lord.'],
}
AFTER = ['After each of these Antiphons is said this Blessing:', "God's most mighty strength alway\nBe His people's staff and stay."]
END = ['Lastly, whether Mattins be to follow immediately, or not, the Lord\'s Prayer, the Angelic Salutation, and the Apostles\' Creed are said inaudibly.',
       'Hail, Mary, full of grace; the Lord is with thee: blessed art thou among women, and blessed is the fruit of thy womb, Jesus. Holy Mary, Mother of God, pray for us sinners, now, and at the hour of our death. Amen.']
SRC = ('Compline of the Roman Breviary, in the translation of John, Marquess of Bute, The Roman Breviary (1879), '
       'vol. 1, pp. 171–178, which is in the public domain; the hymns in Newman\'s translation. This is the Breviary '
       'of Trent as it was before the reform of 1911, with the same psalms every night.')
# rubric written for this edition, not quoted (the rest are Bute's)
OWN = {'Newman\'s translation of Te lucis ante terminum, as in the Breviary.',
       'From the First Vespers of Christmas: the same anthem, with this verse, answer and prayer.'}  # Bute's rubric is unreadable in the scan


def texts():
    def items(xs):
        for it in xs:
            if it[0] == 't': yield it[2]
            elif it[0] == 'r' and it[1] not in OWN: yield it[1]
            elif it[0] == 'ps': yield from (v.replace('*', '') for v in it[3])
            elif it[0] == 'hy': yield from it[1]
            elif it[0] == 'when': yield from items(it[2])
    for _, xs in S: yield from items(xs)
    for k, b in BVM.items():
        yield from (x for x in b[1:] if x and x not in OWN)
    yield from AFTER; yield from END


def verify(path):
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from liturgies import best, letters
    t = letters(re.sub(r'-\s*\n\s*', '', open(path, encoding='utf-8', errors='replace').read()))
    bad = n = 0
    for x in texts():
        n += 1
        q = letters(re.sub(r'\((?:inaudibly|aloud|Aloud),?\)', '', x))
        parts = [p for p in (q[i:i + 300] for i in range(0, len(q), 300)) if len(p) > 25] or [q]
        for p in parts:
            r = best(p, t)
            if r < .9 and len(p) >= 30:
                # a page break puts the footnotes in the middle of the text in the OCR: check the two pieces
                # (where the page breaks is not known: try each place, keeping both pieces at least 15 letters)
                r = max([min(best(p[:k], t), best(p[k:], t)) for k in range(15, len(p) - 14, 3)] or [r])
            if r < .9:
                bad += 1; print('NOT FOUND (%.2f): %s' % (r, x[:90])); break
    print('%d texts, %d not found' % (n, bad))
    return not bad


def build():
    return '__COMPLINE(' + json.dumps({'s': S, 'bvm': BVM, 'after': AFTER, 'end': END, 'src': SRC},
                                      ensure_ascii=False, separators=(',', ':')) + ');\n'


if __name__ == '__main__':
    if len(sys.argv) == 3 and sys.argv[1] == '--verify':
        sys.exit(0 if verify(sys.argv[2]) else 1)
    s = build()
    if '--check' in sys.argv:
        if not os.path.exists(OUT) or open(OUT, encoding='utf-8').read() != s:
            sys.exit('FAIL: site/bible/compline.js is out of date. Run python3 tools/compline.py and commit it.')
    else:
        open(OUT, 'w', encoding='utf-8').write(s)
        print('wrote %s (%d bytes)' % (OUT, len(s.encode('utf-8'))))
