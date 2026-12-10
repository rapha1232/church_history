(function(){
"use strict";
/* Saints and feasts (#ref-calendar) and the saint of the day on the home page. Data: data/SAINTS.json.
   Fixed feasts: [month, day, name, traditions, note, link]. Movable: [base, offset, name, traditions, note, link]
   where base is W (Western Easter), E (Orthodox Pascha), SUN ("month-nth-weekday": nth Sunday of a month), ADV (Advent Sunday)
   or NEAR ("month-day": the Sunday nearest that date). Coptic and Ethiopian feasts (alex): [month 1-13, day, name, traditions, note,
   link, "J" = kept on its Julian date] in the Alexandrian calendar, turned into civil dates for each year. */
var S = window.__SAINTS__, X = (window.__X__ || {}).people || {};
var $ = function(s,r){return (r||document).querySelector(s)};
var $$ = function(s,r){return Array.prototype.slice.call((r||document).querySelectorAll(s))};
function esc(s){ return String(s==null?"":s).replace(/[&<>"]/g,function(c){return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]}); }
function get(k,d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function put(k,v){ try{ localStorage.setItem(k, JSON.stringify(v)); }catch(e){} }
if(!S) return;
/* the reader's language: names and notes from content/l10n/saints (through HCCL10N.saints), dates by Intl */
function tr(x){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(x) : x; }
function sx(x){ var m = window.HCCL10N && HCCL10N.saints ? HCCL10N.saints() : null; return x && m && m[x] || x; }
function noteOf(r){ var n = r.note ? sx(r.note) : ""; return r.nat ? (n ? n + " " : "") + "(" + r.nat + ")" : n; }
function loc(){ var l = window.HCCSettings && HCCSettings.lang ? HCCSettings.lang() : "en"; return {es: "es", pt: "pt-PT", fr: "fr", ar: "ar-LB-u-nu-latn"}[l] || ""; }
function mon(i, long){ var l = loc(); if(!l) return long ? MON[i] : MON[i].slice(0, 3); try{ return new Date(2001, i, 1).toLocaleDateString(l, {month: long ? "long" : "short"}); }catch(e){ return MON[i]; } }
function trn(k){ return [tr(TR[k][0]), tr(TR[k][1])]; }
var MON = ["January","February","March","April","May","June","July","August","September","October","November","December"];
var TR = {R:["Roman","Roman Catholic"], B:["Byzantine","Orthodox and Byzantine Catholic"], M:["Maronite","Maronite"], A:["Anglican","Church of England"],
  C:["Coptic","Coptic Orthodox"], T:["Ethiopian","Ethiopian and Eritrean Orthodox Tewahedo"], H:["Armenian","Armenian Apostolic"]};
var HASH = {roman: "R", byzantine: "B", maronite: "M", anglican: "A", coptic: "C", ethiopian: "T", armenian: "H"};
var DEF = {catholic:"R", orthodox:"B", anglican:"A", maronite:"M", coptic:"C", ethiopian:"T", armenian:"H"}[get("hcc.trad","")] || "";
var st = get("hcc.cal", {t: DEF, y: 0});

/* ---------- dates ---------- */
function westernEaster(y){ // anonymous Gregorian algorithm
  var a = y%19, b = Math.floor(y/100), c = y%100, d = Math.floor(b/4), e = b%4, f = Math.floor((b+8)/25), g = Math.floor((b-f+1)/3),
      h = (19*a+b-d-g+15)%30, i = Math.floor(c/4), k = c%4, l = (32+2*e+2*i-h-k)%7, m = Math.floor((a+11*h+22*l)/451),
      mo = Math.floor((h+l-7*m+114)/31), da = ((h+l-7*m+114)%31)+1;
  return new Date(y, mo-1, da);
}
function julianShift(y){ return Math.floor(y/100) - Math.floor(y/400) - 2; } // days the Julian calendar lags (13 in 1900–2099)
function orthodoxEaster(y){ // Meeus' Julian algorithm, converted to the civil (Gregorian) date
  var a = y%4, b = y%7, c = y%19, d = (19*c+15)%30, e = (2*a+4*b-d+34)%7, mo = Math.floor((d+e+114)/31), da = ((d+e+114)%31)+1;
  return new Date(y, mo-1, da + julianShift(y));
}
function addDays(dt, n){ return new Date(dt.getFullYear(), dt.getMonth(), dt.getDate()+n); }
function nthSunday(y, m, n){ var d = new Date(y, m-1, 1); d = addDays(d, (7 - d.getDay()) % 7); return addDays(d, 7*(n-1)); }
function nearSunday(y, m, d){ var t = new Date(y, m-1, d), w = t.getDay(); return addDays(t, w <= 3 ? -w : 7 - w); }
/* the Alexandrian (Coptic and Ethiopian) calendar: twelve months of 30 days and a short thirteenth; the year begins on
   29 August of the Julian calendar (30 August before a Julian leap year) */
var CMON = ["Thout","Paopi","Hathor","Koiak","Tobi","Meshir","Paremhat","Parmouti","Pashons","Paoni","Epip","Mesori","Nasie"];
var EMON = ["Meskerem","Tikimt","Hidar","Tahsas","Tir","Yekatit","Megabit","Miyazya","Ginbot","Sene","Hamle","Nehase","Pagume"];
function alexStart(g){ return new Date(g, 7, ((g + 1) % 4 === 0 ? 30 : 29) + julianShift(g)); }
function alexOn(y){
  var out = [];
  [y - 1, y].forEach(function(g){
    var st0 = alexStart(g), late = (g + 1) % 4 === 0;
    (S.alex || []).forEach(function(r){
      var d = addDays(st0, (r[0] - 1) * 30 + r[1] - 1 - (r[6] === "J" && late ? 1 : 0));
      if(d.getFullYear() !== y) return;
      var nat = (r[3].indexOf("C") >= 0 ? CMON[r[0]-1] + " " + r[1] : "") + (r[3] === "CT" ? " / " : "") + (r[3].indexOf("T") >= 0 ? EMON[r[0]-1] + " " + r[1] : "");
      out.push({d: d, n: r[2], t: r[3], note: r[4] || "", nat: nat, link: r[5] || ""});   /* the note is translated, the Coptic/Ethiopian date added after it */
    });
  });
  return out;
}
function adventSunday(y){ var xmas = new Date(y, 11, 25), back = xmas.getDay() || 7; return addDays(xmas, -back - 21); }
function movable(y){
  var W = westernEaster(y), E = orthodoxEaster(y), A = adventSunday(y);
  return S.movable.map(function(r){
    var d = r[0] === "W" ? addDays(W, r[1]) : r[0] === "E" ? addDays(E, r[1]) : r[0] === "ADV" ? addDays(A, r[1]) :
            r[0] === "NEAR" ? (function(p){ p = p.split("-").map(Number); return nearSunday(y, p[0], p[1]); })(r[1]) :
            (function(p){ p = p.split("-").map(Number); return nthSunday(y, p[0], p[1]); })(r[1]);
    return {d: d, n: r[2], t: r[3], note: r[4], link: r[5] || ""};
  }).sort(function(a, b){ return a.d - b.d; });
}
function fmt(d, wd){ var l = loc(); if(l) try{ return d.toLocaleDateString(l, wd ? {weekday: "short", day: "numeric", month: "short"} : {day: "numeric", month: "short"}); }catch(e){}
  return (wd ? ["Sun","Mon","Tue","Wed","Thu","Fri","Sat"][d.getDay()] + " " : "") + d.getDate() + " " + MON[d.getMonth()].slice(0, 3); }
function same(a, b){ return a.getMonth() === b.getMonth() && a.getDate() === b.getDate(); }

/* ---------- links ---------- */
function href(link){ if(!link) return ""; if(link.indexOf("p-") === 0) return X[link] ? "#" + X[link].link : ""; return "#" + link; }
function tags(t){ return t.split("").map(function(c){ return '<span class="cal-tag t-'+c+'" title="'+esc(trn(c)[1])+'">'+esc(trn(c)[0])+'</span>'; }).join(""); }
function row(dateLabel, r){
  var h = href(r.link), old = r.t.indexOf("B") >= 0 && r.d && r.fixed ? addDays(r.d, julianShift(r.d.getFullYear())) : null;
  return '<li class="cal-row'+(r.today ? " today" : "")+'"><b class="cal-d">'+esc(dateLabel)+'</b><div><p class="cal-n">'+(h ? '<a href="'+h+'">'+esc(sx(r.n))+'</a>' : esc(sx(r.n)))+'</p>' +
    (r.note || r.nat ? '<p class="cal-note">'+esc(noteOf(r))+'</p>' : "") + '<p class="cal-tags">'+tags(r.t)+(old ? '<span class="cal-old">'+esc(tr("Old Calendar:"))+' '+esc(fmt(old))+'</span>' : "")+'</p></div></li>';
}
function pass(t){ return !st.t || t.indexOf(st.t) >= 0; }
function fixedOn(d){ return S.fixed.filter(function(r){ return r[0] === d.getMonth()+1 && r[1] === d.getDate(); }).map(function(r){ return {d: new Date(d.getFullYear(), r[0]-1, r[1]), n: r[2], t: r[3], note: r[4], link: r[5], fixed: 1}; }); }
function on(d){ var y = d.getFullYear(); return fixedOn(d).concat(alexOn(y).filter(function(m){ return same(m.d, d); }), movable(y).filter(function(m){ return same(m.d, d); })); }

/* ---------- the page ---------- */
var mount = $("#calMount");
function render(){
  if(!mount) return;
  var now = new Date(), y = st.y || now.getFullYear(), today = on(now).filter(function(r){ return pass(r.t); });
  var h = '<div class="cal-bar" role="group" aria-label="Tradition"><button type="button" class="chip" data-ct="" aria-pressed="'+(!st.t)+'">'+esc(tr("All traditions"))+'</button>' +
    Object.keys(TR).map(function(k){ return '<button type="button" class="chip" data-ct="'+k+'" aria-pressed="'+(st.t === k)+'">'+esc(trn(k)[0])+'</button>'; }).join("") + '</div>';
  h += '<section class="cal-today" aria-label="Today"><p class="shelf-h"><span>'+esc(tr("Today"))+'</span> · '+esc(fmt(now, true))+'</p>' + (today.length ? '<ul class="cal-list">' + today.map(function(r){ r.today = 1; return row(fmt(r.d), r); }).join("") + '</ul>' :
    '<p class="cal-empty">'+esc(st.t ? tr("No commemoration from this list today in this calendar:") + " " + trn(st.t)[0] + "." : tr("No commemoration from this list today."))+' ' + nextLabel(now) + '</p>') + '</section>';
  var mv = movable(y).filter(function(r){ return pass(r.t); });
  h += '<section class="cal-mv"><div class="cal-mvh"><h3>'+esc(tr("Movable feasts"))+'</h3><label class="cal-y">'+esc(tr("Year"))+' <input type="number" id="calY" min="1583" max="4099" value="'+y+'" inputmode="numeric"></label></div>' +
    '<p class="cal-sum">'+esc(tr("Easter"))+' '+esc(fmt(westernEaster(y)))+' · '+esc(tr("Orthodox Pascha"))+' '+esc(fmt(orthodoxEaster(y)))+(same(westernEaster(y), orthodoxEaster(y)) ? " ("+esc(tr("the same day this year"))+")" : "")+' · <a href="#ref-easter~'+y+'">'+esc(tr("Why the dates differ"))+'</a></p>' +
    '<ul class="cal-list">' + mv.map(function(r){ return row(fmt(r.d, true), r); }).join("") + '</ul></section>';
  if(st.t === "M") h += '<section class="cal-mv cal-maro" id="calMaro" aria-busy="true"><div class="cal-mvh"><h3>'+esc(tr("The Maronite year"))+' '+y+'</h3></div><p class="cal-empty">…</p></section>';
  h += '<nav class="cal-months" aria-label="Months">' + MON.map(function(m, i){ return '<a href="#ref-calendar~m'+(i+1)+'" data-cm="'+(i+1)+'">'+esc(mon(i))+'</a>'; }).join("") + '</nav>';
  MON.forEach(function(m, i){
    var rows = S.fixed.filter(function(r){ return r[0] === i+1 && pass(r[3]); }).map(function(r){ return {d: new Date(y, r[0]-1, r[1]), n: r[2], t: r[3], note: r[4], link: r[5], fixed: 1}; })
      .concat(alexOn(y).filter(function(r){ return r.d.getMonth() === i && pass(r.t); })).sort(function(a, b){ return a.d - b.d; });
    h += '<section class="cal-m" id="calM'+(i+1)+'"><h3>'+esc(mon(i, true).replace(/^./, function(c){ return c.toUpperCase(); }))+'</h3>' + (rows.length ? '<ul class="cal-list">' + rows.map(function(r){
      r.today = same(r.d, now) && y === now.getFullYear(); return row(fmt(r.d), r);
    }).join("") + '</ul>' : '<p class="cal-empty">'+esc(tr("Nothing listed for this tradition."))+'</p>') + '</section>';
  });
  h += '<p class="cal-cite">'+esc(sx(S.note))+'</p>';
  mount.innerHTML = h;
  if(st.t === "M") maroYear(y);
}
/* the Maronite seasons and Sundays of the year (bible/maro.js, through HCCReadings) */
function maroYear(y){
  var box = $("#calMaro"); if(!box || !window.HCCReadings || !HCCReadings.maroYear) return;
  HCCReadings.maroYear(y, function(days, src){
    box = $("#calMaro"); if(!box) return; box.removeAttribute("aria-busy");
    if(!days){ $(".cal-empty", box).textContent = tr("The Maronite calendar data covers 2023 to 2040."); return; }
    var now = new Date(), seasons = [], suns = [];
    var BIG = {"1-1":1, "1-6":1, "2-2":1, "2-9":1, "3-19":1, "3-25":1, "6-29":1, "8-6":1, "8-15":1, "9-14":1, "11-1":1, "12-25":1};
    days.forEach(function(x, i){ if(!i || x.season !== days[i - 1].season) seasons.push(x); if(x.d.getDay() === 0 || BIG[(x.d.getMonth() + 1) + "-" + x.d.getDate()] || /^(The )?Ascension/.test(x.t)) suns.push(x); });
    function refs(x){ return x.r.length ? '<p class="cal-note cal-mr">' + x.r.map(function(r){ var m = r.replace(/^or /, "").match(/^((?:[1-4] )?[A-Za-z]+\.? ?\d+)(?:[:.](\d+))?/), p = m && window.HCCBible && HCCBible.ref(m[1] + (m[2] ? ":" + m[2] : "")); return p ? '<button type="button" class="ch-ref" data-chref="'+p.b+'~'+p.c+'~'+(p.v || 1)+'">'+esc(r)+'</button>' : esc(r); }).join(" · ") + '</p>' : ""; }
    box.innerHTML = '<div class="cal-mvh"><h3>'+esc(tr("The Maronite year"))+' '+y+'</h3></div>' +
      '<p class="cal-sum">'+esc(tr("Seasons"))+': '+seasons.map(function(x){ return esc(window.HCCReadings && HCCReadings.lx && HCCReadings.lx(x.season) !== x.season ? HCCReadings.lx(x.season) : x.season.replace(/^Season of (the )?/, "").replace(/^Week of the /, "")) + ' ' + esc(fmt(x.d)); }).join(" · ")+'</p>' +
      '<ul class="cal-list cal-msun">' + suns.map(function(x){ var td = same(x.d, now) && y === now.getFullYear();
        return '<li class="cal-row'+(td ? " today" : "")+'"><b class="cal-d">'+esc(fmt(x.d, true))+'</b><div><p class="cal-n"><button type="button" class="ch-sunb" data-msun="'+x.d.getTime()+'">'+esc(x.t ? (HCCReadings.lx ? HCCReadings.lx(x.t) : x.t) : "—")+'</button></p>'+refs(x)+'</div></li>'; }).join("") + '</ul>' +
      '<p class="cal-cite">'+esc(src)+' <a href="#ref-maronite">'+esc(tr("The Maronite liturgy"))+'</a></p>';
  });
}
function nextLabel(now){
  for(var i = 1; i < 30; i++){ var d = addDays(now, i), r = on(d).filter(function(x){ return pass(x.t); }); if(r.length) return esc(tr("Next:"))+' <b>'+esc(sx(r[0].n))+'</b>, '+esc(fmt(d, true))+'.'; }
  return "";
}
if(mount){
  mount.addEventListener("click", function(e){
    var b = e.target.closest("[data-ct]"); if(b){ st.t = b.dataset.ct; put("hcc.cal", st); render(); return; }
    var ms = e.target.closest("[data-msun]"); if(ms && window.HCCReadings){ HCCReadings.open(new Date(+ms.dataset.msun), "maro"); return; }
    var m = e.target.closest("[data-cm]"); if(m){ e.preventDefault(); var s = $("#calM"+m.dataset.cm); if(s) s.scrollIntoView({block: "start"}); }
  });
  mount.addEventListener("change", function(e){ if(e.target.id === "calY"){ var v = +e.target.value; if(v >= 1583 && v <= 4099){ st.y = v === new Date().getFullYear() ? 0 : v; put("hcc.cal", st); render(); } } });
}
var drawn = false;
function route(){
  if(location.hash.indexOf("#ref-calendar") !== 0) return;
  var m = location.hash.match(/~(roman|byzantine|maronite|anglican|coptic|ethiopian|armenian)$/), t = m ? HASH[m[1]] : null;
  if(t && t !== st.t){ st.t = t; put("hcc.cal", st); drawn = false; }
  if(!drawn){ drawn = true; render(); }
  if(t === "M") setTimeout(function(){ var b = $("#calMaro"); if(b){ b.scrollIntoView({block: "start"}); scrollBy(0, -70); } }, 400);
}
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 60);
/* Settings → Your tradition: the calendar follows at once */
addEventListener("hcc:trad", function(){ st.t = {catholic:"R", orthodox:"B", anglican:"A", maronite:"M", coptic:"C", ethiopian:"T", armenian:"H"}[get("hcc.trad","")] || ""; put("hcc.cal", st); try{ render(); }catch(e){} });

/* ---------- home: today in the Church's year ----------
   Each commemoration links to the episode or person it belongs to, and to the passage of Scripture read for it
   (SAINTS.json "bib"); the first passage is quoted in the reader's default edition. */
var EP = window.__EP__ || {}, IMGS = window.__IMG__ || {}, BIB = S.bib || {};
function bibRef(r){ var s = BIB[r.n]; if(!s || !window.HCCBible) return null; var m = s.match(/^([1-3A-Z]{3}) (\d+):(\d+)(?:-(\d+))?$/); return m ? {b: m[1], c: +m[2], v: +m[3], v2: m[4] ? +m[4] : +m[3]} : null; }
function epTitle(link){ if(!link) return ""; var lt = window.HCCL10N && HCCL10N.ep(link); if(lt) return lt[0]; if(EP[link]) return EP[link].g + " · " + EP[link].t; var a = document.getElementById(link); return a && a.dataset ? (a.dataset.title || "") : ""; }
/* a person card in the reader's language, where people.js has it */
function pp(id, p){ var q = window.HCCL10nPeople && HCCL10nPeople.get ? HCCL10nPeople.get(id) : null; return {name: q && q.name || p.name, sum: q && q.sum || p.sum}; }
function homeItem(r, first){
  var p = r.link && r.link.indexOf("p-") === 0 ? X[r.link] : null, h = href(r.link), ref = bibRef(r);
  var ep = p ? p.link : r.link, et = epTitle(ep), im = p && IMGS[p.img];
  return '<li class="ch-it">' + (im ? '<button type="button" class="ch-ph" data-person="'+esc(r.link)+'" aria-label="'+esc(pp(r.link, p).name)+'"><img src="'+esc(im.src)+'" alt="" loading="lazy" decoding="async"></button>' : "") +
    '<div><p class="ch-n">'+(h ? '<a href="'+h+'">'+esc(sx(r.n))+'</a>' : esc(sx(r.n)))+' '+tags(r.t)+'</p>' +
    ((p && p.sum) || r.note || r.nat ? '<p class="ch-note">'+esc(p && p.sum ? pp(r.link, p).sum : noteOf(r))+'</p>' : "") +
    '<p class="ch-go">' + (et ? '<a href="#'+esc(ep)+'">'+esc(tr("Read"))+': '+esc(et)+'</a>' : "") +
      (ref ? '<button type="button" class="ch-ref" data-chref="'+ref.b+'~'+ref.c+'~'+ref.v+'">'+esc(HCCBible.label(ref.b, ref.c, ref.v, ref.v2))+'</button>' : "") + '</p>' +
    (first && ref ? '<blockquote class="ch-q" data-chq="1" hidden></blockquote>' : "") + '</div></li>';
}
function mountHome(){
  var sh = $(".shelves"); if(!sh) return;
  var old = $(".cal-home", sh), now = new Date(), key = now.toDateString() + "|" + st.t + "|" + loc() + "|" + (window.HCCL10N ? HCCL10N.lang() : "") + "|" + (window.HCCReadings ? HCCReadings.trad() : "");
  if(old && old.dataset.k === key){ var o0 = $(".otd", sh); if(o0 && o0.nextSibling !== old) sh.insertBefore(old, o0.nextSibling); return; }
  var list = on(now), mine = list.filter(function(r){ return pass(r.t); });
  if(mine.length) list = mine;
  list.sort(function(a, b){ return (BIB[b.n] ? 1 : 0) + (b.link ? 1 : 0) - (BIB[a.n] ? 1 : 0) - (a.link ? 1 : 0); });
  var box = old || document.createElement("section"); box.className = "cal-home"; box.dataset.k = key; box.setAttribute("aria-label", tr("Today in the Church’s year"));
  box.innerHTML = '<p class="shelf-h">'+esc(tr("Today in the Church’s year"))+' · '+esc(fmt(now, true))+'</p>' +
    (list.length ? '<ul class="ch-list">' + list.slice(0, 3).map(function(r, i){ return homeItem(r, i === 0); }).join("") + '</ul>' : '<p class="cal-empty">'+nextLabel(now)+'</p>') +
    '<div class="ch-sun" hidden></div><div class="ch-acts"><button type="button" class="btn-sm" data-chtoday="1">'+esc(tr("Today’s readings"))+'</button><a class="btn-sm" href="#ref-calendar">'+esc(tr("Saints and feasts"))+'</a></div>';
  /* just after "On this day"; if that is not drawn yet, first, and moved after it once it is */
  var o = $(".otd", sh);
  if(!old) sh.insertBefore(box, o ? o.nextSibling : sh.firstChild); else if(o && o.nextSibling !== box) sh.insertBefore(box, o.nextSibling);
  var sun = $(".ch-sun", box);
  if(sun && window.HCCReadings) HCCReadings.sunday(function(x, d, t){
    if(!x || !x.t) return;
    var lab = d.toDateString() === now.toDateString() ? tr("Today") : fmt(d, true);
    sun.innerHTML = '<p class="ch-sh">'+esc(tr("This Sunday’s readings"))+' · '+esc(lab)+' · <span>'+esc(HCCReadings.name(t))+'</span></p><p class="ch-n"><button type="button" class="ch-sunb" data-chsun="'+d.getTime()+'">'+esc(x.t)+'</button></p>'+
      (x.r.length ? '<p class="ch-go">'+x.r.map(function(r){ var m = r.match(/^((?:[1-4] )?[A-Za-z]+\.? ?\d+)(?:[:.](\d+))?/), p = m && HCCBible.ref(m[1] + (m[2] ? ":" + m[2] : "")); return p ? '<button type="button" class="ch-ref" data-chref="'+p.b+'~'+p.c+'~'+(p.v || 1)+'">'+esc(r)+'</button>' : '<span class="ch-ref">'+esc(r)+'</span>'; }).join("")+'</p>' : "");
    sun.hidden = false;
  });
  var q = $("[data-chq]", box), first = list[0] && bibRef(list[0]);
  if(q && first) HCCBible.text(first, function(t){ if(!t) return; var tx = t.text.replace(/\[([^\]]{1,80})\]/g, "$1"); q.textContent = "“" + (tx.length > 320 ? tx.slice(0, 320).replace(/\s\S*$/, "") + "…" : tx) + "” " + t.label + " (" + t.ed + ")"; q.hidden = false; });
}
document.addEventListener("click", function(e){
  var b = e.target.closest("[data-chref]"); if(b){ var p = b.dataset.chref.split("~"); HCCBible.go(null, p[0], +p[1], +p[2]); return; }
  if(e.target.closest("[data-chtoday]") && window.HCCBibleX){ if(window.HCCReadings) HCCReadings.open(null); else HCCBibleX.tool("today"); }
  var sb = e.target.closest("[data-chsun]"); if(sb && window.HCCReadings) HCCReadings.open(new Date(+sb.dataset.chsun));
});
mountHome(); setTimeout(mountHome, 700);
addEventListener("hashchange", function(){ setTimeout(mountHome, 90); });
/* #ref-calendar~m3 opens at March */
function toMonth(){ var m = location.hash.match(/^#ref-calendar~m(\d+)/); if(m) setTimeout(function(){ var s = $("#calM" + m[1]); if(s){ s.scrollIntoView({block: "start"}); scrollBy(0, -70); } }, 120); }
addEventListener("hashchange", function(){ setTimeout(toMonth, 60); }); setTimeout(toMonth, 200);
/* the language changes, or its data arrives: draw again */
["hcc:lang", "hcc:l10n"].forEach(function(ev){ addEventListener(ev, function(){ if(drawn && location.hash.indexOf("#ref-calendar") === 0) try{ render(); }catch(e){} else drawn = false; try{ mountHome(); }catch(e){} }); });
window.HCCCalendar = {easter: westernEaster, pascha: orthodoxEaster, on: on};
})();
