"""The gazetteer of places (#ref-places): src/data/PLACES.json, built from the data the app already has.

    python3 tools/places.py          # rebuild src/data/PLACES.json
    python3 tools/places.py --check  # fail if it is out of date (used by tests/build_check.sh)

Places are those of the atlas (DATA.json "maps": name, coordinates, description, position on the atlas map), the
cities of "How Christianity spread" (SPREAD.json) and the places of the councils (X3.json). For each place the script
collects, by its name and the other names in ALIASES:
  ep   the episodes whose text names it, with the number of mentions (most first)
  sp   the events of "How Christianity spread" there: [year, text, episode]
  co   the councils held there (ids in X3.json "councils")
  pe   the people whose description names it (a bishop "of Alexandria", a monk "at Cluny"…)
  tl   the entries of the master chronology that name it: [label, text, episode]
  od   the "On this day" entries that name it: [month, day, year, text, episode]
  im   the pictures whose title or description names it (ids in IMG.json)
"""
import glob, html, json, os, re, sys, unicodedata

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
D = lambda n: json.load(open(os.path.join(ROOT, 'src', 'data', n + '.json'), encoding='utf-8'))
OUT = os.path.join(ROOT, 'src', 'data', 'PLACES.json')

# atlas names to merge into one place, and the other names a place goes by in the text
MERGE = {'Rome (Vatican)': 'Rome', 'Ohrid & Preslav': None, 'Kiev': 'Kyiv', 'Bkerke / Qadisha': 'Qadisha and Bkerke',
         'Khanbaliq (Beijing)': 'Khanbaliq (Beijing)', 'Rus’': None}
ALIASES = {
 'Rome': ['Roman church', 'church of Rome', 'Church of Rome', 'Vatican'], 'Constantinople': ['Byzantium', 'Istanbul'], 'Kyiv': ['Kiev'],
 'Lyon': ['Lyons'], 'Vagharshapat (Etchmiadzin)': ['Etchmiadzin', 'Echmiadzin', 'Vagharshapat'], 'Seleucia-Ctesiphon': ['Seleucia', 'Ctesiphon'],
 "Chang'an (Xi'an)": ["Chang'an", 'Chang’an', "Xi'an", 'Xi’an'], 'Khanbaliq (Beijing)': ['Khanbaliq', 'Beijing', 'Peking'],
 'Kodungallur (Kerala)': ['Kodungallur', 'Cranganore', 'Muziris', 'Kerala'], 'Mylapore (Chennai)': ['Mylapore', 'Chennai', 'Madras'],
 'Scetis (Wadi al-Natrun)': ['Scetis', 'Wadi al-Natrun', 'Wadi Natrun'], 'Qadisha and Bkerke': ['Qadisha', 'Bkerke'], 'Caesarea (Cappadocia)': ['Caesarea in Cappadocia'],
 'Caesarea Maritima': ['Caesarea Maritima'], 'Rev-Ardashir (Fars)': ['Rev-Ardashir', 'Rewardashir'], 'Turfan (Bulayïq)': ['Turfan', 'Bulayïq'],
 'Mount Sinai': ['Sinai', 'Saint Catherine', 'St Catherine'], 'Mount Athos': ['Athos'], 'Nag Hammadi': ['Nag Hammadi'], 'Tabennese': ['Tabennisi', 'Tabennese'],
 'Iona': ['Iona'], 'Mtskheta': ['Mtskheta'], 'Dvin': ['Dvin'], 'Edessa': ['Edessa', 'Urfa'], 'Nisibis': ['Nisibis', 'Nusaybin'],
 'Kolymbari, Crete': ['Crete', 'Kolymbari'], 'Iași': ['Iași', 'Iasi', 'Jassy'], 'Dort': ['Dort', 'Dordrecht'], 'Thessalonica': ['Thessaloniki', 'Salonica'],
 'Smyrna': ['Izmir'], 'Antioch': ['Antakya'], 'Aksum': ['Axum'], 'Goa': ['Goa'],
}
# names that also mean something else: only the word with a capital, and never these phrases
AVOID = {'Rome': [r'Rome\s+and\s+Constantinople\s+(?=Rome)'], 'Trent': [], 'Worms': [], 'Constance': [r'Constance\s+of\s+'], 'Toledo': []}
SPREAD_CITIES = {'Iona', 'Najran', 'Puteoli', 'Kongo'}   # places in SPREAD.json that are not in the atlas but are towns or kingdoms with a site
REGIONS = ['Europe', 'Constantinople, Asia Minor and the Caucasus', 'The Holy Land, Syria and Mesopotamia', 'Africa', 'Asia', 'The Americas']

def region(lat, lon):
    if lon < -30: return 5
    if lon > 60: return 4
    if (lat < 37.5 and -20 < lon <= 34.3 and not (lat > 35.0 and lon > 11)) or (lat < 18 and lon < 52): return 3
    if 26 <= lon <= 50 and 36.5 <= lat <= 43.5: return 1
    if lon > 34.3 and lat < 37.5: return 2
    return 0

def norm(s): return unicodedata.normalize('NFD', s).encode('ascii', 'ignore').decode().lower()
def slug(s): return re.sub(r'[^a-z0-9]+', '-', norm(re.sub(r'\s*\(.*\)', '', s))).strip('-')
def plain(h): return re.sub(r'\s+', ' ', html.unescape(re.sub(r'<[^>]+>', ' ', h or ''))).strip()

def episodes():
    out = {}
    for f in sorted(glob.glob(os.path.join(ROOT, 'src', 'pages', 'seasons', '*', '*.html')) + glob.glob(os.path.join(ROOT, 'src', 'pages', 'parts', '*.html'))):
        i = os.path.basename(f)[:-5]
        if i.startswith('vol-'): continue
        t = open(f, encoding='utf-8').read()
        t = re.sub(r'<nav class="pager".*?</nav>|<aside class="upnext".*?</aside>|<(?:div|section) class="(?:fns|footnotes|sources)[^"]*".*', ' ', t, flags=re.S)
        out[i] = plain(t)
    return out

def matcher(name):
    words = [re.sub(r'\s*\(.*\)', '', name)] + ALIASES.get(name, [])
    words = sorted(set(w for w in words if w), key=len, reverse=True)
    return re.compile(r'(?<![\w’\'-])(?:%s)(?![\w’-])' % '|'.join(re.escape(w) for w in words))

def build():
    data = D('DATA'); X = D('X'); X2 = D('X2'); X3 = D('X3'); SP = D('SPREAD'); IMG = D('IMG')
    places = {}
    for mk, m in data['maps'].items():
        for p in m['places']:
            n = MERGE.get(p['n'], p['n'])
            if n is None: continue
            e = places.setdefault(n, {'n': n, 'lat': p['lat'], 'lon': p['lon'], 'notes': [], 'map': None})
            e['notes'].append([plain(p['t']), p.get('s', '')])
            if not e['map']: e['map'] = [mk, round(p['x'], 1), round(p['y'], 1)]
    for r in SP:
        if r[1] in SPREAD_CITIES and r[1] not in places:
            places[r[1]] = {'n': r[1], 'lat': r[2], 'lon': r[3], 'notes': [], 'map': None}
    eps = episodes()
    order = list(X['order']) if isinstance(X.get('order'), list) else list(eps)
    rank = {e: i for i, e in enumerate(order)}
    out = {}
    for n, p in sorted(places.items(), key=lambda kv: norm(kv[0])):
        rx = matcher(n)
        ep = sorted(((e, len(rx.findall(t))) for e, t in eps.items()), key=lambda x: (-x[1], rank.get(x[0], 999)))
        ep = [[e, c] for e, c in ep if c]
        sp = [[r[0], r[4], r[5]] for r in SP if r[1] == n or (n == 'Kyiv' and r[1] == 'Rus’')]
        co = [cid for cid, c in X3['councils'].items() if rx.search(c['pl'])]
        pe = sorted([pid for pid, q in X['people'].items() if rx.search(q.get('d', '') + ' · ' + q.get('sum', ''))], key=lambda i: (X['people'][i].get('b') or X['people'][i].get('dd') or 0))
        tl = [[r[1], plain(r[2]), r[4] if len(r) > 4 else ''] for r in data['timeline'] if rx.search(plain(r[2]))]
        od = [[r[0], r[1], r[2], plain(r[3]), r[4]] for r in X2['otd'] if rx.search(plain(r[3]))]
        im = [k for k, v in IMG.items() if v.get('cat') != 'maps' and rx.search(v.get('t', '') + ' ' + v.get('d', ''))][:12]
        if not (ep or sp or co or pe or p['notes']): continue
        e = {'n': n, 'lat': p['lat'], 'lon': p['lon'], 'r': region(p['lat'], p['lon'])}
        if p['notes']: e['t'] = p['notes']
        if p['map']: e['map'] = p['map']
        for k, v in (('ep', ep), ('sp', sp), ('co', co), ('pe', pe), ('tl', tl), ('od', od), ('im', im)):
            if v: e[k] = v
        if ALIASES.get(n): e['aka'] = [a for a in ALIASES[n] if a != re.sub(r'\s*\(.*\)', '', n)]
        out[slug(n)] = e
    return {'regions': REGIONS, 'places': out}

def main():
    s = json.dumps(build(), ensure_ascii=False, indent=1) + '\n'
    if '--check' in sys.argv:
        if not os.path.exists(OUT) or open(OUT, encoding='utf-8').read() != s:
            sys.exit('places.py: src/data/PLACES.json is out of date; run python3 tools/places.py')
        return
    open(OUT, 'w', encoding='utf-8').write(s)
    d = json.loads(s)['places']
    print('%d places; %d with episodes' % (len(d), sum(1 for p in d.values() if p.get('ep'))))

if __name__ == '__main__':
    main()
