"""Parse a Maronite eparchy desk calendar (pdftotext -layout) into days: principal celebration, readings, memorials."""
import re, sys, json, datetime
WD = ['Sunday','Monday','Tuesday','Wednesday','Thursday','Friday','Saturday']
BOOK = r"(?:[1-3] ?)?(?:Gen|Ex|Exod|Lev|Num|Deut|Dt|Josh|Jos|Judg|Ruth|Sam|Kgs|Kings|Chr|Ezra|Neh|Tob|Jdt|Est|Esth|Job|Ps|Prv|Prov|Eccl|Qoh|Song|Wis|Sir|Is|Isa|Jer|Lam|Bar|Ez|Ezek|Dan|Dn|Hos|Joel|Jl|Am|Amos|Ob|Obad|Jon|Mic|Na|Nah|Hab|Zeph|Hag|Zech|Mal|Mac|Macc|Mt|Mk|Lk|Jn|Acts|Rom|Cor|Gal|Eph|Phil|Col|Thes|Thess|Tim|Ti|Tit|Phlm|Heb|Jas|Pet|Jude|Rev|John|Peter)\.?"
REF = re.compile(r'^(?:or )?' + BOOK + r' ?:? ?\d+ ?[:,–\-]')
HOLIDAYS = re.compile(r"New Year's Day|Martin Luther King|Presidents' Day|Memorial Day|Juneteenth|Independence Day|Labor Day|Columbus Day|Veterans Day|Thanksgiving|Christmas Day|Mother's Day|Father's Day|Canada Day|Victoria Day|Remembrance Day|Family Day|Civic Holiday|Boxing Day|Good Friday|Easter Monday|Thanksgiving Day|National Day")
MONTHS = 'January|February|March|April|May|June|July|August|September|October|November|December'
def segs(line): return [(m.start(), m.group(0)) for m in re.finditer(r'\S+(?: \S+)*', line)]
def parse(path, start):
    raw = open(path, encoding='utf-8').read()
    # some printings repeat a page: keep the first copy of each
    pages, seen, keep = re.split(r'(?=MARONITE LITURGICAL CYCLE)', raw), set(), []
    for pg in pages:
        k = re.sub(r'\s+', ' ', pg.replace('EPARCHY OF ST. MARON', '')).strip()
        if len(k) > 200 and k in seen: continue
        seen.add(k); keep.append(pg)
    lines = ''.join(keep).split('\n')
    i0 = next(i for i, l in enumerate(lines) if ('LITURGICAL CYCLE' in l or 'EPARCHY OF' in l) and i > 5)
    days, cur, date, season, pre = [], None, start - datetime.timedelta(days=1), '', {'title': [], 'alt': [], 'L': [], 'R': []}
    stage = 'pre'   # 'pre': collecting title/readings before the weekday line; 'post': after the date number
    for l in lines[i0:]:
        if re.match(r'^\s*\d{4} Calendar', l): break
        if 'LITURGICAL CYCLE' in l or 'EPARCHY OF' in l: continue
        if re.match(r'^\s*(%s)\b[^\n]{0,30}\d{4}\s*$' % MONTHS, l): continue
        if re.match(r'^\s*(%s)\s*$' % MONTHS, l): continue
        s = segs(l)
        if not s: continue
        # a new day's title in the left margin, after a finished day, starts the next day
        first = s[0]
        is_wd = first[0] < 20 and first[1] in WD
        is_num = first[0] < 20 and first[1].isdigit() and len(s) <= 3
        if is_wd:
            date += datetime.timedelta(days=1)
            if WD[(date.weekday() + 1) % 7] != first[1] and len(days) > 350: days_end = True; break
            if WD[(date.weekday() + 1) % 7] != first[1]: raise SystemExit('weekday mismatch at %s %s' % (date, first[1]))
            cur = {'d': date.isoformat(), 'season': season, 'title': pre['title'], 'alt': pre['alt'], 'readings': pre['L'], 'altr': pre['R']}
            days.append(cur); pre = {'title': [], 'alt': [], 'L': [], 'R': []}; stage = 'post'
            rest = s[1:]
        elif is_num and stage == 'post' and cur is not None:
            if int(first[1]) != date.day and len(days) > 350: days.pop(); break
            if int(first[1]) != date.day: raise SystemExit('day mismatch %s vs %s' % (date, first[1]))
            rest = s[1:]
        else:
            rest = s
        for c, t in rest:
            if HOLIDAYS.search(t) and c < 30: continue
            if t.startswith('Season of'):
                season = t
                if cur is not None and stage == 'pre': pass
                continue
            isref = bool(REF.match(t))
            if stage == 'post' and not isref and c < 20:
                stage = 'pre'           # a left-margin title: the next day begins
            if stage == 'post':
                (cur['readings'] if c < 58 else cur['altr']).append(t) if isref else cur['alt'].append(t)
            else:
                if isref: pre['L' if c < 58 else 'R'].append(t)
                elif c < 30: pre['title'].append(t)
                else: pre['alt'].append(t)
    for d in days:
        d['title'] = ' '.join(d['title']).strip(); d['alt'] = ' / '.join(d['alt'])
    return days
if __name__ == '__main__':
    d = parse(sys.argv[1], datetime.date.fromisoformat(sys.argv[2]))
    json.dump(d, open(sys.argv[3], 'w'), ensure_ascii=False, indent=0)
    print(len(d), d[0]['d'], d[-1]['d'])
