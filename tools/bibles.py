"""Add the public-domain Spanish, French and Portuguese Bibles to the Bible library, so that a reader who chooses
one of those languages reads the Bible in it.

Usage: python3 tools/bibles.py ED path/to/XXX_vpl.txt      (ED is rv1909, lsg1910 or bpm)

The texts are eBible.org's public-domain editions, downloaded as XXX_vpl.zip:
  rv1909   Reina-Valera 1909 (https://ebible.org/details.php?id=spaRV1909), the 66 books
  lsg1910  Louis Segond 1910 (https://ebible.org/details.php?id=fraLSG), the 66 books
  bpm      Bíblia Portuguesa Mundial (https://ebible.org/details.php?id=porbrbsl), with the deuterocanonical books
These are the same editions the translated episodes quote word for word (tools/l10n_ep.py, BIBLES).
This writes site/bible/ED/{ot1,ot2,nt}.js in the same format as the other editions and adds (or replaces) the
edition in src/data/BIBMAN.json, with the book names in the edition's language after the English ones, as
tools/arabic.py does for the Arabic Bible.
"""
import json, os, re, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + '/'
MAN = R + 'src/data/BIBMAN.json'

ORDER = ('GEN EXO LEV NUM DEU JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST ESG JOB PSA PRO ECC SOL ISA JER LAM EZE DAN DNG '
         'HOS JOE AMO OBA JON MIC NAH HAB ZEP HAG ZEC MAL TOB JDT WIS SIR BAR 1MA 2MA 3MA 4MA 1ES 4ES PRM PSX '
         'MAT MAR LUK JOH ACT ROM 1CO 2CO GAL EPH PHI COL 1TH 2TH 1TI 2TI TIT PHM HEB JAM 1PE 2PE 1JO 2JO 3JO JUD REV').split()

ES = 'Génesis Éxodo Levítico Números Deuteronomio Josué Jueces Rut 1_Samuel 2_Samuel 1_Reyes 2_Reyes 1_Crónicas 2_Crónicas Esdras Nehemías Ester - Job Salmos Proverbios Eclesiastés Cantares Isaías Jeremías Lamentaciones Ezequiel Daniel - Oseas Joel Amós Abdías Jonás Miqueas Nahúm Habacuc Sofonías Hageo Zacarías Malaquías - - - - - - - - - - - - - Mateo Marcos Lucas Juan Hechos Romanos 1_Corintios 2_Corintios Gálatas Efesios Filipenses Colosenses 1_Tesalonicenses 2_Tesalonicenses 1_Timoteo 2_Timoteo Tito Filemón Hebreos Santiago 1_Pedro 2_Pedro 1_Juan 2_Juan 3_Juan Judas Apocalipsis'
FR = 'Genèse Exode Lévitique Nombres Deutéronome Josué Juges Ruth 1_Samuel 2_Samuel 1_Rois 2_Rois 1_Chroniques 2_Chroniques Esdras Néhémie Esther - Job Psaumes Proverbes Ecclésiaste Cantique_des_cantiques Ésaïe Jérémie Lamentations Ézéchiel Daniel - Osée Joël Amos Abdias Jonas Michée Nahum Habacuc Sophonie Aggée Zacharie Malachie - - - - - - - - - - - - - Matthieu Marc Luc Jean Actes Romains 1_Corinthiens 2_Corinthiens Galates Éphésiens Philippiens Colossiens 1_Thessaloniciens 2_Thessaloniciens 1_Timothée 2_Timothée Tite Philémon Hébreux Jacques 1_Pierre 2_Pierre 1_Jean 2_Jean 3_Jean Jude Apocalypse'
PT = 'Gênesis Êxodo Levítico Números Deuteronômio Josué Juízes Rute 1_Samuel 2_Samuel 1_Reis 2_Reis 1_Crônicas 2_Crônicas Esdras Neemias Ester Ester_(grego) Jó Salmos Provérbios Eclesiastes Cântico_dos_Cânticos Isaías Jeremias Lamentações Ezequiel Daniel Daniel_(grego) Oseias Joel Amós Obadias Jonas Miqueias Naum Habacuque Sofonias Ageu Zacarias Malaquias Tobias Judite Sabedoria Eclesiástico Baruque 1_Macabeus 2_Macabeus 3_Macabeus 4_Macabeus 1_Esdras 2_Esdras Oração_de_Manassés Salmo_151 Mateus Marcos Lucas João Atos Romanos 1_Coríntios 2_Coríntios Gálatas Efésios Filipenses Colossenses 1_Tessalonicenses 2_Tessalonicenses 1_Timóteo 2_Timóteo Tito Filemom Hebreus Tiago 1_Pedro 2_Pedro 1_João 2_João 3_João Judas Apocalipse'


def names(s):
    return {b: n.replace('_', ' ') for b, n in zip(ORDER, s.split()) if n != '-'}


EDS = {
    'rv1909': {'name': 'Reina-Valera 1909', 'short': 'RV1909', 'trad': 'Spanish', 'year': '1909', 'lang': 'es', 'names': names(ES),
               'src': 'Reina-Valera 1909 (eBible.org, public domain)',
               'note': 'Santa Biblia: the Reina-Valera Bible in its 1909 revision, the public-domain Spanish Bible, with the 66-book '
                       'canon. For the deuterocanonical books use the Douay–Rheims, the Vulgate or the Portuguese edition.'},
    'lsg1910': {'name': 'Louis Segond 1910', 'short': 'LSG', 'trad': 'French', 'year': '1910', 'lang': 'fr', 'names': names(FR),
                'src': 'Louis Segond 1910 (eBible.org, public domain)',
                'note': 'La Sainte Bible: the translation by Louis Segond in its 1910 revision, the public-domain French Bible, with '
                        'the 66-book canon. For the deuterocanonical books use the Douay–Rheims, the Vulgate or the Portuguese edition.'},
    'bpm': {'name': 'Bíblia Portuguesa Mundial', 'short': 'BPM', 'trad': 'Portuguese', 'year': '2018', 'lang': 'pt', 'names': names(PT),
            'src': 'Bíblia Portuguesa Mundial (eBible.org, public domain)',
            'note': 'A Bíblia Sagrada: a modern Portuguese translation (Brazilian usage) dedicated to the public domain, with the '
                    'deuterocanonical books. eBible.org calls it a draft still under revision.'},
}


def parse(path):
    books = {}
    for line in open(path, encoding='utf-8'):
        m = re.match(r'^(\w{3}) (\d+):(\d+) (.*)$', line.rstrip('\n'))
        if not m: continue
        b, c, v, t = m.group(1), int(m.group(2)), int(m.group(3)), m.group(4).replace('\xa0', ' ').strip()
        if t: books.setdefault(b, {}).setdefault(c, []).append([v, t])
    return books


def main(ed, path):
    E = EDS[ed]
    data = parse(path)
    man = json.load(open(MAN, encoding='utf-8'))
    ref = {}
    for e in man['eds']:                       # the English name and section of each book, from the editions that have it
        for b in e['books']:
            ref.setdefault(b[0], (b[2], b[4]))
    unknown = [b for b in data if b not in ORDER or b not in ref]
    assert not unknown, 'books with no English name or section: %s' % unknown
    kjv = next(e for e in man['eds'] if e['id'] == 'kjv')
    missing = [b[0] for b in kjv['books'] if b[0] not in data]
    assert not missing, 'books missing from the source: %s' % missing
    out = R + 'site/bible/' + ed + '/'
    files, books = {}, []
    for code in ORDER:
        if code not in data: continue
        chs, (en, sec) = data[code], ref[code]
        files.setdefault(man['sgrp'][man['grp'].get(code, 'dc')], []).append(
            '__BIB("%s","%s",%s);' % (ed, code, json.dumps([[c, chs[c]] for c in sorted(chs)], ensure_ascii=False, separators=(',', ':'))))
        books.append([code, ed, '%s (%s)' % (en, E['names'][code]) if E['names'].get(code, en) != en else en, max(chs), sec])
    os.makedirs(out, exist_ok=True)
    for f, parts in files.items():
        open(out + f + '.js', 'w', encoding='utf-8').write('\n'.join(parts) + '\n')
    entry = {'id': ed, 'name': E['name'], 'short': E['short'], 'trad': E['trad'], 'year': E['year'], 'lang': E['lang'],
             'books': books, 'note': E['note']}
    man['eds'] = [e for e in man['eds'] if e['id'] != ed] + [entry]
    man['src'][ed] = E['src']
    json.dump(man, open(MAN, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    open(MAN, 'a').write('\n')
    print('%s: %d books, %d verses' % (ed, len(books), sum(len(v) for b in data.values() for v in b.values())))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
