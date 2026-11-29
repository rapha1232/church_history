"""The Maronite lectionary and calendar (site/bible/maro.js): the celebration, season and readings of every day.

    python3 tools/maronite.py <folder>

The folder holds the text (pdftotext -layout) of the Maronite liturgical calendars of the Eparchy of Saint Maron of
Brooklyn (USA) and the Eparchy of Saint Maron of Canada (taken from the calendar of the Patriarchal Liturgical
Commission in Lebanon), which print each day's principal celebration, readings and
optional memorials:
    cal2023.txt    Eparchial Desk Calendar 2023 (Brooklyn)
    cal2024.txt    Eparchial Desk Calendar 2024 (Brooklyn), 31 Dec 2023 – 4 Jan 2025
    cal2025ca.txt  Liturgical Calendar 2024–2025 (Canada), 27 Oct 2024 – 1 Nov 2025
    cal2026.txt    Eparchial Desk Calendar 2026 (Brooklyn), 28 Dec 2025 – 2 Jan 2027
    cal2027.txt    Eparchial Desk Calendar 2027 (Brooklyn), from 27 Dec 2026
The newest edition wins where two overlap.
Reading references are facts and are cited as such; the calendars themselves are not copied.

The days the calendars cover are kept exactly. For any other year (here up to 2040) the day is worked out from the
rules of the Maronite year, which the four calendars bear out (the script prints how many of their days the rules
reproduce):
  - the year begins with the Sunday of the Consecration of the Church, the first Sunday of November, then the
    Renewal of the Church; the six Sundays of the Announcements count back from Christmas (the Genealogy is the
    Sunday before 25 December), so in a short year the Renewal gives way to the Announcement to Zechariah;
  - All Saints (1 November) gives way to the Consecration when it falls on a Sunday, and where 14 September is a
    weekday the Sunday before it keeps the Celebration of the Exaltation of the Holy Cross (as the American
    eparchies do);
  - 25 December to 5 January follow the date; the Sunday between 29 December and 4 January (not 1 January) is the
    Finding of the Lord in the Temple;
  - the Sundays after Epiphany count from the first Sunday after 6 January, until the Sunday of the Priests, ten
    weeks before Easter; from there everything counts from Easter (the Righteous and Just, the Faithful Departed,
    Lent from the Sunday of Cana, the Resurrection, Pentecost) until the Exaltation of the Cross on 14 September;
  - the Sundays after the Holy Cross count from the first Sunday after 14 September; the Sunday before the
    Consecration is Christ the King;
  - the great fixed feasts keep their dates and take the place of the season's readings.
Where the rules need a Sunday the calendars never had (a 5th Sunday after Epiphany, an 18th of Pentecost), the day
keeps its name but is left without readings rather than guessed.
"""
import collections, datetime, json, os, re, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from maronite_parse import parse

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
OUT = os.path.join(ROOT, 'site', 'bible', 'maro.js')
D, TD = datetime.date, datetime.timedelta
FILES = [('cal2027.txt', '2026-12-27'), ('cal2026.txt', '2025-12-28'), ('cal2024.txt', '2023-12-31'), ('cal2023.txt', '2023-01-01'), ('cal2025ca.txt', '2024-10-27')]   # earlier files win
YEARS = range(2023, 2041)
MAJOR = {'0101', '0106', '0202', '0209', '0319', '0325', '0629', '0806', '0815', '0914', '1101', '1225'}
SEASONS = ['Season of the Church', 'Season of the Glorious Birth of Our Lord', 'Season of the Glorious Epiphany', 'Season of Great Lent',
           'Week of the Passion', 'Season of the Glorious Resurrection', 'Season of Glorious Pentecost', 'Season of the Holy Cross']

def easter(y):
    a = y % 19; b = y // 100; c = y % 100; d = b // 4; e = b % 4; f = (b + 8) // 25; g = (b - f + 1) // 3
    h = (19 * a + b - d - g + 15) % 30; i = c // 4; k = c % 4; l = (32 + 2 * e + 2 * i - h - k) % 7; m = (a + 11 * h + 22 * l) // 451
    return D(y, (h + l - 7 * m + 114) // 31, ((h + l - 7 * m + 114) % 31) + 1)
def nearest_sunday(d): w = (d.weekday() + 1) % 7; return d - TD(w) if w <= 3 else d + TD(7 - w)
def first_sunday_after(d): return d + TD(7 - (d.weekday() + 1) % 7)
def cons(y): return first_sunday_after(D(y, 10, 31))         # the first Sunday of November
def zech(y): return first_sunday_after(D(y, 12, 17)) - TD(35)  # the Announcement to Zechariah, five weeks before the Genealogy
def ordinal(n): return '%d%s' % (n, 'th' if 10 < n % 100 < 14 else {1: 'st', 2: 'nd', 3: 'rd'}.get(n % 10, 'th'))

def key(d):
    y = d.year; E = easter(y); C = cons(y); S1 = first_sunday_after(D(y, 9, 14))
    md = d.strftime('%m%d')
    if md >= '1225' or md <= '0105':
        if d.weekday() == 6 and ('1229' <= md or md <= '0104') and md != '0101': return 'FIND'
        return 'D' + md
    if md == '0106': return 'D0106'
    J1 = first_sunday_after(D(y, 1, 6))
    if d < J1: return 'D' + md
    if d < E - TD(70): return 'J%d' % (d - J1).days
    if md < '0914': return 'E%d' % (d - E).days
    if d < S1: return 'D' + md
    if d < C - TD(7): return 'X%d' % (d - S1).days
    if d < C: return 'K%d' % (d - (C - TD(7))).days
    if d < zech(y): return 'C%d' % (d - C).days
    return 'Z%d' % (d - zech(y)).days

def season(d):
    y = d.year; E = easter(y); C = cons(y); md = d.strftime('%m%d')
    if d >= C:
        return 0 if d < zech(y) else 1
    if md <= '0105': return 1
    if d < E - TD(49): return 2
    if d < E - TD(7): return 3
    if d < E: return 4
    if d < E + TD(49): return 5
    if md < '0914': return 6
    return 7

def norm_ref(r):
    r = re.sub(r'\s*:\s*', ':', r.strip()); r = re.sub(r'\s*[-–]\s*', '–', r); r = re.sub(r'\s*,\s*', ', ', r)
    r = re.sub(r'\s+', ' ', r)
    return re.sub(r'^(Jude|2 Jn|3 Jn|Phlm|Obad) ?:', r'\1 1:', r)   # books of one chapter
def clean_title(t):
    t = re.sub(r'\s*\(Holy Day of Obligation\)', '', t); t = t.replace(' (actual feast)', ''); t = re.sub(r'\s+', ' ', t).strip()
    return t

def main():
    src = sys.argv[1] if len(sys.argv) > 1 else '.'
    days = {}
    for f, start in FILES:
        for x in parse(os.path.join(src, f), D.fromisoformat(start)):
            if x['d'] in days: continue
            refs = []
            for r in x['readings']:
                r = norm_ref(r)
                if r not in refs: refs.append(r)
            alt = re.sub(r'\s*/\s*', ' · ', x['alt'])
            alt = re.sub(r'(^|· )(January|February|March|April|May|June|July|August|September|October|November|December|Beginning of the Liturgical Year|\d(st|nd|rd|th) Week of [A-Za-z ]+)( ·|$)', r'\1', alt).strip(' ·')
            days[x['d']] = {'t': clean_title(x['title']), 'r': refs, 'a': alt}
    # tables: by key (season days, leaving out feasts and transferred celebrations) and by date (fixed feasts, memorials)
    bykey, bydate = collections.defaultdict(list), collections.defaultdict(list)
    for ds in sorted(days, reverse=True):            # newest first
        d = D.fromisoformat(ds); x = days[ds]; md = d.strftime('%m%d')
        bydate[md].append(x)
        if md in MAJOR or x['t'].startswith('Celebration of') or not x['r']: continue
        bykey[key(d)].append(x)
    exalt = next((x for ds, x in sorted(days.items(), reverse=True) if x['t'].startswith('Celebration of the Exaltation')), None)
    def rule(d):
        md = d.strftime('%m%d'); sun = d.weekday() == 6
        if sun and '0908' <= md <= '0913' and exalt: return exalt
        if md in MAJOR and bydate.get(md) and not (md == '1101' and sun): return bydate[md][0]
        return (bykey.get(key(d)) or [None])[0]
    def name(d):                                     # a Sunday no calendar had: its name only
        k = key(d); n = int(k[1:]) if k[1:].isdigit() else -1
        if d.weekday() != 6 or n < 0: return None
        if k[0] == 'J': return '%s Sunday after Epiphany' % ordinal(n // 7 + 1)
        if k[0] == 'E' and n >= 56: return '%s Sunday of Pentecost' % ordinal(n // 7 - 7)
        if k[0] == 'X': return '%s Sunday after Holy Cross' % ordinal(n // 7 + 1)
        return None
    # validation: how many calendar days do the rules give back exactly?
    ok = bad = 0
    for ds, x in days.items():
        d = D.fromisoformat(ds); md = d.strftime('%m%d')
        p = rule(d)
        if p and p['r'] == x['r']: ok += 1
        else: bad += 1
    print('calendar days: %d; the rules give back the readings of %d (%.1f%%)' % (len(days), ok, 100.0 * ok / len(days)))
    # entries
    entries, eidx = [], {}
    def ent(t, r):
        k = json.dumps([t, r], ensure_ascii=False)
        if k not in eidx: eidx[k] = len(entries); entries.append([t, r])
        return eidx[k]
    alts, aidx = [''], {'': 0}
    def alt(a):
        if a not in aidx: aidx[a] = len(alts); alts.append(a)
        return aidx[a]
    years, missing = {}, 0
    for y in YEARS:
        row = []
        d = D(y, 1, 1)
        while d.year == y:
            ds = d.isoformat(); md = d.strftime('%m%d')
            if ds in days:
                x = days[ds]; r = x['r'] or ((rule(d) or {}).get('r') or [])   # a calendar that printed no readings
                e = ent(x['t'], r); a = alt(x['a']); exact = 1
            else:
                exact = 0
                x = rule(d)
                if x: e = ent(x['t'], x['r'])
                elif name(d): e = ent(name(d), []); missing += 1
                else: e = -1; missing += 1
                a = alt(bydate[md][0]['a']) if bydate.get(md) else 0
            row.append([e, season(d), a, exact])
            d += TD(1)
        years[str(y)] = row
    print('years %d–%d; %d days without readings in the data' % (YEARS[0], YEARS[-1], missing))
    data = {'src': 'Maronite liturgical calendars of the Eparchy of Saint Maron of Brooklyn (2023, 2024, 2026, 2027) and of the Eparchy of Saint Maron of Canada (2024–2025); other years worked out from the rules of the Maronite year.',
            'seasons': SEASONS, 'e': entries, 'a': alts, 'y': {k: [c for v in row for c in v] for k, row in years.items()}}
    open(OUT, 'w', encoding='utf-8').write('__MARO(' + json.dumps(data, ensure_ascii=False, separators=(',', ':')) + ');\n')
    print('wrote %s (%d entries, %d memorial lists, %.0f KB)' % (os.path.relpath(OUT, ROOT), len(entries), len(alts), os.path.getsize(OUT) / 1024))

if __name__ == '__main__':
    main()
