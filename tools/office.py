"""Build site/bible/office.js: the collects and the text of Evening Prayer (Rite Two) from the Book of Common Prayer
(1979), which is in the public domain, for the Pray tab's Evening Prayer (src/js/office.js, roadmap P1-05).

  python3 tools/office.py            downloads the collects from bcponline.org and writes site/bible/office.js
  python3 tools/office.py S.html H.html   the same from saved copies of the seasons and holy days pages

Morning Prayer (Rite Two, pp. 75-102) and Compline (pp. 127-135) are in tools/office_texts.json, taken from the same
transcription (https://www.bcponline.org/DailyOffice/mp2.html and compline.html); the Morning Prayer canticles are
numbered as in the book (8-21), and the table of suggested canticles (p. 144) is applied in src/js/office.js.

The collects come from the Online Book of Common Prayer (https://www.bcponline.org/Collects/seasonsc.html), a faithful
transcription of the 1979 book. The fixed texts of the office (below, ORDINARY) are copied from its Evening Prayer,
Rite Two (pages 115-126 of the book: https://www.bcponline.org/DailyOffice/ep2.html). The psalms and readings of the day
are not here: they come from the Daily Office Lectionary already in site/bible/lect.js and are shown in the reader's
own Bible edition.
"""
import html, json, os, re, sys, urllib.request

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))) + '/'
URL = 'https://www.bcponline.org/Collects/seasonsc.html'
HD = 'https://www.bcponline.org/Collects/holydaysc.html'


def clean(p):
    p = re.sub(r'<br\s*/?>\s*', ' ', p)
    p = re.sub(r'<[^>]+>', '', p)
    return re.sub(r'\s+', ' ', html.unescape(p)).strip()


def collects(src):
    """{title: [collect, ...]} in book order; rubrics and proper prefaces are left out."""
    out, cur, buf = {}, None, ''
    for attrs, raw in re.findall(r'<p([^>]*)>(.*?)</p>', src, re.S):
        if 'foot' in attrs:
            continue                                   # running heads and page numbers
        if '<strong>' in raw:
            cur, buf = clean(raw), ''
            out[cur] = []
            continue
        if cur is None or (re.match(r'\s*<em>', raw) and 'Amen' not in raw):
            continue
        c = clean(raw)
        if buf:                                        # a collect that runs over a page break
            c = buf + ' ' + c
            buf = ''
        if c.endswith('Amen.') and len(c) > 80:
            out[cur].append(c)
        elif len(c) > 120 and not c.endswith('.'):
            buf = c
    return out


# Evening Prayer, Rite Two (BCP 1979, pp. 115-126). Lines are separated by "\n"; "V. " and "R. " mark versicle and response.
ORDINARY = {
    "sentences": [
        ["If I say, “Surely the darkness will cover me, and the light around me turn to night,” darkness is not dark to you, O Lord; the night is as bright as the day; darkness and light to you are both alike.", "Psalm 139:10, 11"],
        ["Jesus said, “I am the light of the world; whoever follows me will not walk in darkness, but will have the light of life.”", "John 8:12"]
    ],
    "confessionBid": "Let us confess our sins against God and our neighbor.",
    "confession": "Most merciful God,\nwe confess that we have sinned against you\nin thought, word, and deed,\nby what we have done,\nand by what we have left undone.\nWe have not loved you with our whole heart;\nwe have not loved our neighbors as ourselves.\nWe are truly sorry and we humbly repent.\nFor the sake of your Son Jesus Christ,\nhave mercy on us and forgive us;\nthat we may delight in your will,\nand walk in your ways,\nto the glory of your Name. Amen.",
    "absolution": "Almighty God have mercy on us, forgive us all our sins through our Lord Jesus Christ, strengthen us in all goodness, and by the power of the Holy Spirit keep us in eternal life. Amen.",
    "absolutionNote": "Said by a priest as “you” and “your”; anyone else says “us” and “our”, as here.",
    "invitatory": "V. O God, make speed to save us.\nR. O Lord, make haste to help us.",
    "gloria": "Glory to the Father, and to the Son, and to the Holy Spirit: as it was in the beginning, is now, and will be for ever. Amen.",
    "phos": "O gracious light,\npure brightness of the everliving Father in heaven,\nO Jesus Christ, holy and blessed!\n\nNow as we come to the setting of the sun,\nand our eyes behold the vesper light,\nwe sing your praises, O God: Father, Son, and Holy Spirit.\n\nYou are worthy at all times to be praised by happy voices,\nO Son of God, O Giver of Life,\nand to be glorified through all the worlds.",
    "magnificat": "My soul proclaims the greatness of the Lord,\nmy spirit rejoices in God my Savior; *\n  for he has looked with favor on his lowly servant.\nFrom this day all generations will call me blessed: *\n  the Almighty has done great things for me,\n  and holy is his Name.\nHe has mercy on those who fear him *\n  in every generation.\nHe has shown the strength of his arm, *\n  he has scattered the proud in their conceit.\nHe has cast down the mighty from their thrones, *\n  and has lifted up the lowly.\nHe has filled the hungry with good things, *\n  and the rich he has sent away empty.\nHe has come to the help of his servant Israel, *\n  for he has remembered his promise of mercy,\nThe promise he made to our fathers, *\n  to Abraham and his children for ever.",
    "nunc": "Lord, you now have set your servant free *\n  to go in peace as you have promised;\nFor these eyes of mine have seen the Savior, *\n  whom you have prepared for all the world to see:\nA Light to enlighten the nations, *\n  and the glory of your people Israel.",
    "creed": "I believe in God, the Father almighty,\n  creator of heaven and earth;\nI believe in Jesus Christ, his only Son, our Lord.\n  He was conceived by the power of the Holy Spirit\n    and born of the Virgin Mary.\n  He suffered under Pontius Pilate,\n    was crucified, died, and was buried.\n  He descended to the dead.\n  On the third day he rose again.\n  He ascended into heaven,\n    and is seated at the right hand of the Father.\n  He will come again to judge the living and the dead.\nI believe in the Holy Spirit,\n  the holy catholic Church,\n  the communion of saints,\n  the forgiveness of sins,\n  the resurrection of the body,\n  and the life everlasting. Amen.",
    "salutation": "V. The Lord be with you.\nR. And also with you.\nV. Let us pray.",
    "lordsPrayer": "Our Father, who art in heaven,\n  hallowed be thy Name,\n  thy kingdom come,\n  thy will be done,\n    on earth as it is in heaven.\nGive us this day our daily bread.\nAnd forgive us our trespasses,\n  as we forgive those\n    who trespass against us.\nAnd lead us not into temptation,\n  but deliver us from evil.\nFor thine is the kingdom,\n  and the power, and the glory,\n  for ever and ever. Amen.",
    "suffragesA": "V. Show us your mercy, O Lord;\nR. And grant us your salvation.\nV. Clothe your ministers with righteousness;\nR. Let your people sing with joy.\nV. Give peace, O Lord, in all the world;\nR. For only in you can we live in safety.\nV. Lord, keep this nation under your care;\nR. And guide us in the way of justice and truth.\nV. Let your way be known upon earth;\nR. Your saving health among all nations.\nV. Let not the needy, O Lord, be forgotten;\nR. Nor the hope of the poor be taken away.\nV. Create in us clean hearts, O God;\nR. And sustain us with your Holy Spirit.",
    "suffragesB": "That this evening may be holy, good, and peaceful,\nR. We entreat you, O Lord.\n\nThat your holy angels may lead us in paths of peace and goodwill,\nR. We entreat you, O Lord.\n\nThat we may be pardoned and forgiven for our sins and offenses,\nR. We entreat you, O Lord.\n\nThat there may be peace to your Church and to the whole world,\nR. We entreat you, O Lord.\n\nThat we may depart this life in your faith and fear, and not be condemned before the great judgment seat of Christ,\nR. We entreat you, O Lord.\n\nThat we may be bound together by your Holy Spirit in the communion of all your saints, entrusting one another and all our life to Christ,\nR. We entreat you, O Lord.",
    "weekday": {
        "Sundays": "Lord God, whose Son our Savior Jesus Christ triumphed over the powers of death and prepared for us our place in the new Jerusalem: Grant that we, who have this day given thanks for his resurrection, may praise you in that City of which he is the light, and where he lives and reigns for ever and ever. Amen.",
        "Fridays": "Lord Jesus Christ, by your death you took away the sting of death: Grant to us your servants so to follow in faith where you have led the way, that we may at length fall asleep peacefully in you and wake up in your likeness; for your tender mercies’ sake. Amen.",
        "Saturdays": "O God, the source of eternal light: Shed forth your unending day upon us who watch for you, that our lips may praise you, our lives may bless you, and our worship on the morrow give you glory; through Jesus Christ our Lord. Amen.",
        "Peace": "Most holy God, the source of all good desires, all right judgments, and all just works: Give to us, your servants, that peace which the world cannot give, so that our minds may be fixed on the doing of your will, and that we, being delivered from the fear of all enemies, may live in peace and quietness; through the mercies of Christ Jesus our Savior. Amen.",
        "Aid against Perils": "Be our light in the darkness, O Lord, and in your great mercy defend us from all perils and dangers of this night; for the love of your only Son, our Savior Jesus Christ. Amen.",
        "Protection": "O God, the life of all who live, the light of the faithful, the strength of those who labor, and the repose of the dead: We thank you for the blessings of the day that is past, and humbly ask for your protection through the coming night. Bring us in safety to the morning hours; through him who died and rose again for us, your Son our Savior Jesus Christ. Amen.",
        "the Presence of Christ": "Lord Jesus, stay with us, for evening is at hand and the day is past; be our companion in the way, kindle our hearts, and awaken hope, that we may know you as you are revealed in Scripture and the breaking of bread. Grant this for the sake of your love. Amen."
    },
    "mission": [
        "O God and Father of all, whom the whole heavens adore: Let the whole earth also worship you, all nations obey you, all tongues confess and bless you, and men and women everywhere love you and serve you in peace; through Jesus Christ our Lord. Amen.",
        "Keep watch, dear Lord, with those who work, or watch, or weep this night, and give your angels charge over those who sleep. Tend the sick, Lord Christ; give rest to the weary, bless the dying, soothe the suffering, pity the afflicted, shield the joyous; and all for your love’s sake. Amen.",
        "O God, you manifest in your servants the signs of your presence: Send forth upon us the spirit of love, that in companionship with one another your abounding grace may increase among us; through Jesus Christ our Lord. Amen."
    ],
    "thanksgiving": "Almighty God, Father of all mercies,\nwe your unworthy servants give you humble thanks\nfor all your goodness and loving-kindness\nto us and to all whom you have made.\nWe bless you for our creation, preservation,\nand all the blessings of this life;\nbut above all for your immeasurable love\nin the redemption of the world by our Lord Jesus Christ;\nfor the means of grace, and for the hope of glory.\nAnd, we pray, give us such an awareness of your mercies,\nthat with truly thankful hearts we may show forth your praise,\nnot only with our lips, but in our lives,\nby giving up our selves to your service,\nand by walking before you\nin holiness and righteousness all our days;\nthrough Jesus Christ our Lord,\nto whom, with you and the Holy Spirit,\nbe honor and glory throughout all ages. Amen.",
    "dismissal": "V. Let us bless the Lord.\nR. Thanks be to God.",
    "grace": ["The grace of our Lord Jesus Christ, and the love of God, and the fellowship of the Holy Spirit, be with us all evermore. Amen.", "2 Corinthians 13:14"]
}


def main():
    src = sys.argv[1] if len(sys.argv) > 1 else None
    hd = sys.argv[2] if len(sys.argv) > 2 else HD
    if src:
        page = open(src, encoding='utf-8', errors='replace').read()
    else:
        page = urllib.request.urlopen(URL, timeout=60).read().decode('utf-8', 'replace')
    c = collects(page)
    if hd:
        c.update(collects(open(hd, encoding='utf-8', errors='replace').read() if os.path.exists(hd) else urllib.request.urlopen(HD, timeout=60).read().decode('utf-8', 'replace')))
    n = sum(1 for v in c.values() if v)
    if n < 100:
        sys.exit('only %d collects found; the page may have changed' % n)
    # Morning Prayer (Rite Two) and Compline: extracted from bcponline.org's DailyOffice/mp2.html and compline.html
    # into office_texts.json (the canticles 8-21, invitatory psalms, antiphons, sentences, collects and prayers)
    T = json.load(open(R + 'tools/office_texts.json', encoding='utf-8'))
    data = {'collects': c, 'ep': ORDINARY, 'mp': T['mp'], 'cp': T['cp'], 'src': 'The Book of Common Prayer (1979), public domain; text from bcponline.org'}
    out = R + 'site/bible/office.js'
    s = '__OFFICE(' + json.dumps(data, ensure_ascii=False, separators=(',', ':')) + ');\n'
    open(out, 'w', encoding='utf-8').write(s)
    print('wrote %s: %d collects, %d bytes' % (out, n, len(s.encode())))


if __name__ == '__main__':
    main()
