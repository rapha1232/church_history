/* Evening Prayer (roadmap P1-05): the Daily Evening Prayer of the Book of Common Prayer (1979, Rite Two) for any date,
   at #ref-office in the Pray tab. The fixed texts and the collects are in site/bible/office.js (made by tools/office.py
   from the 1979 book, which is in the public domain); the psalms and readings come from the Daily Office Lectionary in
   site/bible/lect.js and are shown in the reader's own Bible edition.
   Which collect: the collect of the Sunday (or Proper) is said on the weekdays that follow it; holy days, Ash
   Wednesday, the days of Holy Week and Easter Week and Ascension Day have their own. A holy day that falls on a
   Sunday gives way to the Sunday, except the feasts of our Lord (the Holy Name, the Presentation, the Transfiguration),
   and holy days in Holy Week and Easter Week are moved by the Prayer Book, so they are only mentioned here.
   Runs in the page (window.HCCOffice) and in node (tests/unit/office.test.js). */
(function(root){
"use strict";
var DOW = ["Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday"], MONS = ["Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"];
var MONTHS = ["January","February","March","April","May","June","July","August","September","October","November","December"];
var ORD = ["First","Second","Third","Fourth","Fifth","Sixth","Seventh","Eighth"];
function easter(y){ var a=y%19,b=Math.floor(y/100),c=y%100,d=Math.floor(b/4),e=b%4,f=Math.floor((b+8)/25),g=Math.floor((b-f+1)/3),h=(19*a+b-d-g+15)%30,i=Math.floor(c/4),k=c%4,l=(32+2*e+2*i-h-k)%7,m=Math.floor((a+11*h+22*l)/451),mo=Math.floor((h+l-7*m+114)/31),da=((h+l-7*m+114)%31)+1; return new Date(y, mo-1, da); }
function day0(d){ return new Date(d.getFullYear(), d.getMonth(), d.getDate()); }
function addD(d, n){ var x = day0(d); x.setDate(x.getDate() + n); return x; }
function dayDiff(a, b){ return Math.round((Date.UTC(b.getFullYear(), b.getMonth(), b.getDate()) - Date.UTC(a.getFullYear(), a.getMonth(), a.getDate())) / 864e5); }
function advent1(y){ var x = new Date(y, 11, 25), back = x.getDay() === 0 ? 7 : x.getDay(); return addD(x, -back - 21); }

/* where a date falls in the Prayer Book year */
function where(d){
  d = day0(d);
  var y = d.getFullYear(), a1 = advent1(y), start = d >= a1 ? y : y - 1, yr = ((start + 1) % 2 === 1) ? "y1" : "y2";
  var E = d < a1 ? easter(y) : easter(y + 1), by = d < a1 ? y : y + 1;
  var key = MONS[d.getMonth()] + " " + d.getDate(), dow = DOW[d.getDay()], week = null, dayKey = dow, proper = 0;
  var jan6 = new Date(by, 0, 6), ep1 = addD(jan6, 7 - jan6.getDay()), ash = addD(E, -46), lastEp = addD(E, -49), pent = addD(E, 49), trin = addD(E, 56);
  if(d >= a1 && !(d.getMonth() === 11 && d.getDate() >= 24)) week = "Week of " + (Math.floor(dayDiff(a1, d) / 7) + 1) + " Advent";
  else if((d.getMonth() === 11 && d.getDate() >= 24) || (d.getMonth() === 0 && d < ep1)){
    dayKey = key; week = d.getMonth() === 11 && d.getDate() === 24 ? "Week of 4 Advent" : d.getMonth() === 0 && d.getDate() >= 6 ? "The Epiphany and Following" : "Christmas Day and Following";
    if(d.getDay() === 0 && week === "Christmas Day and Following") dayKey = "Sunday";
  }
  else if(d < lastEp) week = "Week of " + (Math.floor(dayDiff(ep1, d) / 7) + 1) + " Epiphany";
  else if(d < ash) week = "Week of Last Epiphany";
  else if(d < addD(E, -42)) week = "Ash Wednesday and Following";
  else if(d < addD(E, -7)) week = "Week of " + (Math.floor(dayDiff(addD(E, -42), d) / 7) + 1) + " Lent";
  else if(d < E) week = "Holy Week";
  else if(d < addD(E, 7)) week = "Easter Week";
  else if(d < pent) week = "Week of " + (Math.floor(dayDiff(E, d) / 7) + 1) + " Easter";
  else if(+d === +pent) week = "Pentecost";
  else {
    /* Proper N: the week of the Sunday closest to 11 May + 7(N−1) */
    var may11 = new Date(d.getFullYear(), 4, 11), s0 = addD(may11, -may11.getDay()); if(may11.getDay() > 3) s0 = addD(s0, 7);
    proper = Math.max(1, Math.min(29, Math.round(dayDiff(s0, addD(d, -d.getDay())) / 7) + 1));
    week = "Proper " + proper;
    if(+d === +trin) week = "__trinity";
    if(+d === +addD(trin, -1)) week = "__trinityeve";
  }
  return {d: d, yr: yr, E: E, a1: a1, ep1: ep1, pent: pent, trin: trin, ash: ash, key: key, dow: dow, dayKey: dayKey, week: week, proper: proper};
}

/* the lectionary entry for a date (LECT is the object in site/bible/lect.js) */
function lookup(d, LECT){
  var w = where(d), week = w.week, list = (LECT && LECT[w.yr]) || [], hit = null;
  if(week === "__trinity" || week === "__trinityeve") hit = list.filter(function(x){ return /Trinity/.test(x.title || "") && x.day === (week === "__trinity" ? "Sunday" : "Saturday"); })[0];
  if(!hit) hit = list.filter(function(x){ return x.week === week && x.day === w.dayKey; })[0];
  if(!hit && w.dayKey !== w.dow) hit = list.filter(function(x){ return x.week === week && x.day === w.dow; })[0];
  var holy = ((LECT && LECT.hd) || []).filter(function(x){ return x.day === w.key; })[0] || null;
  return {yr: w.yr === "y1" ? "Year One" : "Year Two", week: week === "__trinity" ? "Trinity Sunday" : week === "__trinityeve" ? "Eve of Trinity Sunday" : week, hit: hit, holy: holy, date: w.d};
}

/* the holy days of the Prayer Book with their own collect, by date ("Nov 30"); national days are left out */
var LORD = {"Jan 1": 1, "Feb 2": 1, "Aug 6": 1};
function holyKey(C, d){
  var tail = " " + MONTHS[d.getMonth()] + " " + d.getDate();
  return Object.keys(C || {}).filter(function(k){ return k.slice(-tail.length) === tail && !/Independence|Thanksgiving/.test(k); })[0] || null;
}
function find(C, title){ return Object.keys(C || {}).filter(function(k){ return k.indexOf(title) === 0; })[0] || null; }

/* the title of the collect of the day, as it begins in the Prayer Book; {title, holy, moved} */
function collectFor(d, C){
  var w = where(d), x = w.d, t = null, m = x.getMonth(), n = x.getDate(), wk = w.week, num = +((wk || "").match(/\d+/) || [0])[0];
  var hk = holyKey(C, x), inHoly = wk === "Holy Week" || wk === "Easter Week" || +x === +addD(w.E, -46);
  if(hk && !inHoly && (x.getDay() !== 0 || LORD[w.key])) return {title: hk, holy: true};
  var moved = hk && inHoly ? hk : null, also = hk && !inHoly && x.getDay() === 0 ? hk : null;
  if(/Advent$/.test(wk || "")) t = ORD[num - 1] + " Sunday of Advent";
  else if(wk === "Christmas Day and Following"){
    /* the Sunday after Christmas (26 Dec to 1 Jan) and, in some years, a second Sunday (2 to 5 Jan) */
    var xmas = new Date(m === 0 ? x.getFullYear() - 1 : x.getFullYear(), 11, 25), s1 = addD(xmas, 7 - xmas.getDay()), s2 = addD(s1, 7);
    if(s2.getDate() > 5) s2 = null;
    t = +x === +xmas ? "The Nativity of Our Lord" : s2 && x >= s2 ? "Second Sunday after Christmas Day" : x >= s1 ? "First Sunday after Christmas Day" : "The Nativity of Our Lord";
  }
  else if(wk === "The Epiphany and Following") t = "The Epiphany";
  else if(/Epiphany$/.test(wk || "") && num) t = ORD[num - 1] + " Sunday after the Epiphany";
  else if(wk === "Week of Last Epiphany") t = "Last Sunday after the Epiphany";
  else if(wk === "Ash Wednesday and Following") t = "Ash Wednesday";
  else if(/Lent$/.test(wk || "")) t = ORD[num - 1] + " Sunday in Lent";
  else if(wk === "Holy Week") t = ["Sunday of the Passion", "Monday in Holy Week", "Tuesday in Holy Week", "Wednesday in Holy Week", "Maundy Thursday", "Good Friday", "Holy Saturday"][x.getDay()];
  else if(wk === "Easter Week") t = x.getDay() === 0 ? "Easter Day" : w.dow + " in Easter Week";
  else if(/Easter$/.test(wk || "")) t = (x >= addD(w.E, 39) && x < addD(w.E, 42)) ? "Ascension Day" : ORD[num - 1] + " Sunday of Easter";
  else if(wk === "Pentecost") t = "The Day of Pentecost";
  else if(wk === "__trinity") t = "First Sunday after Pentecost";
  else if(w.proper) t = "Proper " + w.proper + " ";
  return {title: find(C, t) || t, holy: false, moved: moved, also: also};
}
/* the second collect: the Prayer Book gives Sundays, Fridays and Saturdays their own; on other days the officiant
   chooses, and here each weekday keeps one so the week has variety */
var WEEKDAY = ["Sundays", "Peace", "Aid against Perils", "Protection", "the Presence of Christ", "Fridays", "Saturdays"];
function weekdayCollect(d){ return WEEKDAY[day0(d).getDay()]; }
function inLent(d){ var w = where(d); return w.d >= w.ash && w.d < w.E; }
function eastertide(d){ var w = where(d); return w.d >= w.E && w.d <= w.pent; }

var API = {where: where, lookup: lookup, collectFor: collectFor, weekdayCollect: weekdayCollect, inLent: inLent, eastertide: eastertide, easter: easter};
if(typeof module === "object" && module.exports){ module.exports = API; return; }
root.HCCOffice = API;

/* ---------------- the page ---------------- */
var doc = root.document, art = doc.getElementById("ref-office"); if(!art) return;
var mount = art.querySelector("#offMount"); if(!mount) return;
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function tr(s){ return root.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
function ymd(d){ return d.getFullYear() + "-" + ("0" + (d.getMonth() + 1)).slice(-2) + "-" + ("0" + d.getDate()).slice(-2); }
var OFF = null, LECT = null, cur = null;
root.__OFFICE = function(d){ OFF = d; };
function load(file, ready, cb){ if(ready()) return cb(true); var s = doc.createElement("script"); s.src = file; s.async = true; s.onload = function(){ cb(ready()); }; s.onerror = function(){ s.remove(); cb(false); }; doc.head.appendChild(s); }

/* text with line breaks; "V. " and "R. " lines are versicle and response; "*" marks the half-verse */
function lines(x){
  return String(x).split(/\n\n+/).map(function(par){
    return '<p>' + par.split("\n").map(function(l){
      var ind = /^\s+/.test(l), h = esc(l.trim()).replace(/ \*$/, ' <span class="of-star" aria-hidden="true">*</span>');
      if(/^V\.\s/.test(l)) h = '<span class="pr-vr" aria-label="' + esc(tr("Versicle")) + '">℣</span> ' + h.slice(3);
      else if(/^R\.\s/.test(l)) h = '<span class="pr-vr" aria-label="' + esc(tr("Response")) + '">℟</span> <b>' + h.slice(3) + '</b>';
      return ind ? '<span class="of-in">' + h + '</span>' : h;
    }).join("<br>") + '</p>';
  }).join("");
}
function short(t){ return String(t || "").replace(/\s+(Week of the |The )?Sunday closest to .*$/, "").replace(/\s+[A-Z][a-z]+ \d+$/, "").trim(); }
function part(title, body, sub){ return '<section class="of-part"><h3>' + esc(tr(title)) + (sub ? ' <small>' + esc(sub) + '</small>' : "") + '</h3>' + body + '</section>'; }
function rub(s){ return '<p class="of-rub">' + esc(tr(s)) + '</p>'; }

/* "Isa 1:1–9", "Gen 1:1–2:3", "Luke 1:39–48a(48b–56)", "1 Cor 10:14–17; 11:27–32", "Ps 119:1–24, 33" → pieces the
   Bible can load ({b, c, v, v2}); suggested lengthenings in brackets are left out */
function pieces(ref, book){
  var s = String(ref).replace(/\([^)]*\)/g, "").replace(/[\[\]]/g, "").replace(/[\u2013\u2014]/g, "-").replace(/(\d)[ab]\b/g, "$1").trim();
  if(book) s = book + " " + s;
  var B = root.HCCBible; if(!B || !B.ref) return [];
  var head = s.match(/^((?:[1-4]\s?)?[A-Za-z][A-Za-z. ]*?)\s+(?=\d)/); if(!head) return [];
  var bk = head[1], rest = s.slice(head[0].length), out = [], c = 0, code = null;
  rest.split(/\s*[;,]\s*/).forEach(function(seg){
    var m;
    if((m = seg.match(/^(\d+):(\d+)-(\d+):(\d+)$/))){ c = +m[3]; push(+m[1], +m[2], 999); push(+m[3], 1, +m[4]); }
    else if((m = seg.match(/^(\d+):(\d+)(?:-(\d+))?$/))){ c = +m[1]; push(c, +m[2], m[3] ? +m[3] : +m[2]); }
    else if((m = seg.match(/^(\d+)(?:-(\d+))?$/))){ if(c) push(c, +m[1], m[2] ? +m[2] : +m[1]); else push(+m[1], 1, 999); }
  });
  function push(ch, v, v2){ var r = B.ref(bk + " " + ch + ":" + v); if(r) out.push({b: r.b, c: r.c, v: v, v2: v2}); }
  return out;
}
function slot(id, ref, book){ return '<div class="of-text" data-ofref="' + esc(ref) + '"' + (book ? ' data-ofbook="' + book + '"' : "") + ' id="' + id + '"><div class="bib-load"><span></span><span></span><span></span></div></div>'; }
function fill(){
  [].forEach.call(mount.querySelectorAll("[data-ofref]"), function(el){
    var ps = pieces(el.dataset.ofref, el.dataset.ofbook), out = [], left = ps.length, first = ps[0];
    if(!left){ el.innerHTML = '<p class="vs-none">' + esc(tr("Open this reading in the Bible.")) + '</p>'; return; }
    ps.forEach(function(p, i){ HCCBible.text(p, function(t){ out[i] = t; if(--left) return;
      var txt = out.filter(Boolean).map(function(x){ return x.text.replace(/\[([^\]]{1,80})\]/g, "$1"); }).join(" ");
      el.innerHTML = txt ? '<p>' + esc(txt) + '</p><p class="of-ed">' + esc(out.filter(Boolean)[0].ed) + ' · <a href="#bible" data-ofgo="' + first.b + '~' + first.c + '~' + (first.v || 0) + '">' + esc(tr("Open in the Bible")) + '</a></p>'
        : '<p class="vs-none"><a href="#bible" data-ofgo="' + first.b + '~' + first.c + '~' + (first.v || 0) + '">' + esc(tr("Open this reading in the Bible")) + '</a></p>'; }); });
  });
}

function render(){
  if(!OFF || !LECT){ mount.innerHTML = '<div class="bib-load"><span></span><span></span><span></span></div>';
    load("bible/office.js", function(){ return !!OFF; }, function(ok){ if(!ok){ mount.innerHTML = '<p class="vs-none">' + esc(tr("The office could not be loaded. It needs the app’s Bible files; try again when you are online.")) + '</p>'; return; }
      if(root.HCCBible && HCCBible.lect) HCCBible.lect(function(L){ LECT = L; if(L) render(); else mount.innerHTML = '<p class="vs-none">' + esc(tr("The lectionary could not be loaded.")) + '</p>'; }); });
    return; }
  var d = cur || new Date(), E = OFF.ep, C = OFF.collects, o = lookup(d, LECT), cf = collectFor(d, C), w = where(d), dn = Math.floor(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 864e5);
  var x = o.hit || {}, holy = cf.holy && o.holy ? o.holy : null;
  var ps = holy && holy.psalms && holy.psalms.evening ? holy.psalms.evening : (x.psalms && x.psalms.evening) || [];
  var L = holy ? (holy.lessons && (holy.lessons.evening || holy.lessons)) : (x.lessons && (x.lessons.evening || x.lessons)) || {};
  var title = holy ? holy.title : x.title || "", alle = inLent(d) ? "" : " " + tr("Alleluia."), sent = E.sentences[dn % E.sentences.length];
  var h = '<div class="lc-nav of-nav"><button type="button" class="btn-sm" data-ofd="-1" aria-label="' + esc(tr("Previous day")) + '">←</button><label class="vh" for="ofDate">' + esc(tr("Date")) + '</label><input type="date" id="ofDate" value="' + ymd(d) + '"><button type="button" class="btn-sm" data-ofd="1" aria-label="' + esc(tr("Next day")) + '">→</button>' + (cur ? '<button type="button" class="btn-sm" data-ofd="0">' + esc(tr("Today")) + '</button>' : "") + '</div>';
  h += '<div class="lc-meta of-meta"><span>' + esc(d.toLocaleDateString(undefined, {weekday: "long", day: "numeric", month: "long", year: "numeric"})) + '</span><span>' + esc(o.yr) + '</span><span>' + esc(o.week || "") + '</span></div>' + (title ? '<p class="of-day">' + esc(title) + '</p>' : "");
  if(cf.moved) h += '<p class="of-note">' + esc(tr("The Prayer Book moves this year’s holy day out of this week:")) + ' ' + esc(short(cf.moved)) + '.</p>';
  if(cf.also) h += '<p class="of-note">' + esc(tr("Today is also")) + ' ' + esc(short(cf.also)) + esc(tr("; the Sunday comes first.")) + '</p>';
  h += part("Opening sentence", '<blockquote class="of-s"><p>' + esc(sent[0]) + '</p><cite>' + esc(sent[1]) + '</cite></blockquote>');
  h += '<details class="of-opt"><summary>' + esc(tr("Confession of sin (may be said)")) + '</summary>' + '<p>' + esc(E.confessionBid) + '</p>' + rub("Silence may be kept.") + lines(E.confession) + lines(E.absolution) + rub(E.absolutionNote) + '</details>';
  h += part("The Invitatory", lines(E.invitatory) + '<p>' + esc(E.gloria) + esc(alle) + '</p>' + '<h4>' + esc(tr("O Gracious Light")) + ' <small>Phos hilaron</small></h4>' + lines(E.phos));
  h += part(ps.length > 1 ? "The Psalms" : "The Psalm", ps.map(function(p, i){ var opt = /^\[/.test(p); return '<h4>' + esc(tr("Psalm")) + ' ' + esc(p.replace(/[\[\]]/g, "")) + (opt ? ' <small>' + esc(tr("may be added")) + '</small>' : "") + '</h4>' + slot("ofPs" + i, p, "Psalm"); }).join("") + '<p class="of-gl">' + esc(E.gloria) + '</p>');
  var keys = ["first", "second", "gospel"].filter(function(k){ return L[k]; }), cant = [["The Song of Mary", "Magnificat", E.magnificat, "Luke 1:46–55"], ["The Song of Simeon", "Nunc dimittis", E.nunc, "Luke 2:29–32"]];
  var les = rub(keys.length > 2 ? "The Prayer Book appoints three readings for the day; one or two are read at each office. If three are read here, the Gospel comes after the second canticle." : "One or two readings, as appointed.");
  keys.forEach(function(k, i){
    les += '<h4>' + esc(tr({first: "First reading", second: "Second reading", gospel: "The Gospel"}[k])) + ' · ' + esc(L[k]) + '</h4>' + slot("ofL" + i, L[k]) + '<p class="of-resp">' + esc(tr("The Word of the Lord.")) + ' <b>' + esc(tr("Thanks be to God.")) + '</b></p>';
    var c = cant[i]; if(c) les += '<h4>' + esc(tr(c[0])) + ' <small>' + esc(c[1]) + ' · ' + esc(c[3]) + '</small></h4>' + lines(E[i ? "nunc" : "magnificat"]) + '<p class="of-gl">' + esc(E.gloria) + '</p>';
  });
  h += part("The Lessons", les);
  h += part("The Apostles’ Creed", lines(E.creed));
  h += part("The Prayers", lines(E.salutation) + '<h4>' + esc(tr("The Lord’s Prayer")) + '</h4>' + lines(E.lordsPrayer) + '<h4>' + esc(tr("Suffrages")) + '</h4>' + lines(dn % 2 ? E.suffragesB : E.suffragesA));
  var cc = (C[cf.title] || [])[0], wk = weekdayCollect(d);
  h += part("The Collects", '<h4>' + esc(tr("The Collect of the Day")) + ' <small>' + esc(short(cf.title)) + '</small></h4>' + (cc ? '<p>' + esc(cc) + '</p>' : '<p class="vs-none">' + esc(tr("Not found for this day.")) + '</p>') +
    '<h4>' + esc(tr("A Collect for " + wk)) + '</h4><p>' + esc(E.weekday[wk]) + '</p><h4>' + esc(tr("A Prayer for Mission")) + '</h4><p>' + esc(E.mission[dn % E.mission.length]) + '</p>');
  h += '<details class="of-opt"><summary>' + esc(tr("The General Thanksgiving (may be said)")) + '</summary>' + lines(E.thanksgiving) + '</details>';
  var dis = eastertide(d) ? E.dismissal.replace("Lord.", "Lord. Alleluia, alleluia.").replace("God.", "God. Alleluia, alleluia.") : E.dismissal;
  h += part("The Dismissal", lines(dis) + '<p>' + esc(E.grace[0]) + ' <cite>' + esc(E.grace[1]) + '</cite></p>');
  h += '<p class="vs-cite">' + esc(tr("Daily Evening Prayer, Rite Two, from the Book of Common Prayer (1979), which is in the public domain. Psalms and readings from its Daily Office Lectionary, shown in the Bible edition you read, not the Prayer Book’s own psalter.")) + '</p>';
  mount.innerHTML = h; fill();
}
mount.addEventListener("click", function(e){
  var b = e.target.closest("[data-ofd]");
  if(b){ var n = +b.dataset.ofd; cur = n === 0 ? null : addD(cur || new Date(), n); render(); return; }
  var g = e.target.closest("[data-ofgo]"); if(g){ e.preventDefault(); var p = g.dataset.ofgo.split("~"); HCCBible.go(null, p[0], +p[1], +p[2] || 0); }
});
mount.addEventListener("change", function(e){ if(e.target.id === "ofDate" && e.target.value){ var p = e.target.value.split("-"); cur = new Date(+p[0], p[1] - 1, +p[2]); render(); } });
function route(){ if(/^#ref-office(~|$)/.test(location.hash)){ var m = location.hash.match(/~(\d{4})-(\d\d)-(\d\d)/); if(m) cur = new Date(+m[1], m[2] - 1, +m[3]); render(); } }
root.addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 60);
})(typeof window !== "undefined" ? window : this);
