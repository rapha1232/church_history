/* The Daily Office (roadmap P1-05): Morning Prayer, Evening Prayer (both Rite Two) and Compline from the Book of Common
   Prayer (1979) for any date, at #ref-office in the Pray tab (#ref-office~mp, ~ep, ~cp choose the office; ~rh is Mattins, Lauds, Prime, Terce, Sext, None and Vespers and ~rc is Compline of the Roman Breviary, from site/bible/romanmattins.js, site/bible/romanlauds.js, site/bible/littlehours.js, site/bible/romanvespers.js and site/bible/compline.js; ~bv is Great Vespers of the Byzantine rite, from site/bible/vespers.js). The fixed texts and the collects are in site/bible/office.js (made by tools/office.py
   from the 1979 book, which is in the public domain); the psalms and readings come from the Daily Office Lectionary in
   site/bible/lect.js and are shown in the reader's own Bible edition.
   Which collect: the collect of the Sunday (or Proper) is said on the weekdays that follow it; holy days, Ash
   Wednesday, the days of Holy Week and Easter Week and Ascension Day have their own. A holy day that falls on a
   Sunday gives way to the Sunday, except the feasts of our Lord (the Holy Name, the Presentation, the Transfiguration),
   and holy days in Holy Week and Easter Week are moved by the Prayer Book, so they are only mentioned here.
   Runs in the page (window.HCCOffice) and in node (tests/unit/office.test.js). */
(function(root){
"use strict";
var U = typeof HCCUtil !== "undefined" ? HCCUtil : require("./util.js"), esc = U.esc, tr = U.t, day0 = U.day0, dayDiff = U.dayDiff, ymd = U.ymd;
var DOW = ["Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday"], MONS = ["Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"];
var MONTHS = ["January","February","March","April","May","June","July","August","September","October","November","December"];
var ORD = ["First","Second","Third","Fourth","Fifth","Sixth","Seventh","Eighth"];
function easter(y){ var a=y%19,b=Math.floor(y/100),c=y%100,d=Math.floor(b/4),e=b%4,f=Math.floor((b+8)/25),g=Math.floor((b-f+1)/3),h=(19*a+b-d-g+15)%30,i=Math.floor(c/4),k=c%4,l=(32+2*e+2*i-h-k)%7,m=Math.floor((a+11*h+22*l)/451),mo=Math.floor((h+l-7*m+114)/31),da=((h+l-7*m+114)%31)+1; return new Date(y, mo-1, da); }
function addD(d, n){ var x = day0(d); x.setDate(x.getDate() + n); return x; }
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
  return Object.keys(C || {}).filter(function(k){ return k.slice(-tail.length) === tail && !/Independence|Thanksgiving|^Proper/.test(k); })[0] || null;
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

/* ---- Morning Prayer ----
   The table of suggested canticles at Morning Prayer (BCP p. 144), with the Rite Two numbers (8-21) where the table
   offers a Rite One canticle "or" a Rite Two one: [after the Old Testament reading, after the New Testament reading].
   On feasts of our Lord and other major feasts: 16 and 21. */
function mpCanticles(d, feast){
  if(feast) return [16, 21];
  var w = where(d), dow = w.d.getDay(), adv = /Advent$/.test(w.week || ""), lent = inLent(d);
  var T = [[16, 21], [9, 19], [13, 18], [11, 16], [8, 20], [10, 18], [12, 19]][dow].slice();
  if(dow === 0){ if(adv) T = [11, 16]; else if(lent) T = [14, 16]; else if(eastertide(d)) T[0] = 8; }
  if((dow === 3 || dow === 5) && lent) T[0] = 14;
  if(dow === 4 && (adv || lent)) T[1] = 19;
  return T;
}
/* what kind of holy day the collect of the day belongs to: feasts of the Incarnation, of our Lord shown forth
   (the Transfiguration, Holy Cross), or a saint's day; "" otherwise */
var INCARN = {"Jan 1": 1, "Feb 2": 1, "Mar 25": 1}, SHOWN = {"Aug 6": 1, "Sep 14": 1};
function holyKind(d, C){ var w = where(d), cf = collectFor(d, C); if(!cf.holy) return ""; return INCARN[w.key] ? "incarnation" : SHOWN[w.key] ? "shown" : "saint"; }
/* which group of opening sentences (BCP pp. 75-78) */
function mpSeason(d, kind){
  var w = where(d), wk = w.week || "";
  if(kind === "saint") return "All Saints and other Major Saints’ Days";
  if(wk === "__trinity") return "Trinity Sunday";
  if(/Advent$/.test(wk)) return "Advent";
  if(wk === "Christmas Day and Following") return "Christmas";
  if(wk === "The Epiphany and Following" || /Epiphany$/.test(wk)) return "Epiphany";
  if(wk === "Holy Week") return "Holy Week";
  if(inLent(d)) return "Lent";
  if(eastertide(d)) return "Easter Season";
  return "At any Time";
}
/* which antiphon for the invitatory psalm (BCP pp. 80-81), as its place in the book's list: 0 Advent, 1 the Twelve Days
   of Christmas, 2 Epiphany to the Baptism of Christ (and the Transfiguration and Holy Cross), 3 Lent, 4 Easter Day to
   the Ascension, 5 Ascension to Pentecost, 6 Pentecost, 7 Trinity Sunday, 8-10 other days (the book gives three; they
   take turns here), 11 feasts of the Incarnation, 12 saints' days */
function mpAntiphon(d, kind){
  var w = where(d), x = w.d, wk = w.week || "", m = x.getMonth(), n = x.getDate(), dn = Math.floor(Date.UTC(x.getFullYear(), m, n) / 864e5);
  if(kind === "shown") return 2;
  if(kind === "incarnation") return 11;
  if(kind === "saint") return 12;
  if((m === 11 && n >= 25) || (m === 0 && n <= 5)) return 1;
  if(/Advent$/.test(wk)) return 0;
  if(m === 0 && n >= 6 && x <= w.ep1) return 2;
  if(inLent(d)) return 3;
  if(+x === +w.pent) return 6;
  if(wk === "__trinity") return 7;
  if(x >= w.E && x < addD(w.E, 39)) return 4;
  if(x >= addD(w.E, 39) && x < w.pent) return 5;
  return 8 + dn % 3;
}
/* the collects after the collect of the day: Sundays, Fridays and Saturdays have their own; on other days the book
   leaves the choice, and here the other four take turns through the week */
var MPWEEK = ["Sundays", "the Renewal of Life", "Peace", "Grace", "Guidance", "Fridays", "Saturdays"];
function mpWeekdayCollect(d){ return MPWEEK[day0(d).getDay()]; }

/* Compline of the Roman Breviary (Bute, 1879; site/bible/compline.js, made by tools/compline.py): the same psalms every
   night; the seasons, as Bute's rubrics give them, change the alleluias, the responsory and the anthem of the Virgin */
function rcSeason(d){
  d = day0(d); var y = d.getFullYear(), E = easter(y), a1 = advent1(y), t = +d, at = function(n){ return +addD(E, n); };
  var feb2 = +new Date(y, 1, 2), dec24 = +new Date(y, 11, 24), satAdv = +addD(a1, -1);
  var bvm = t >= satAdv || t < feb2 ? (t >= dec24 || t < feb2 ? "almax" : "alma") : t < at(-3) ? "ave" : t < at(-1) ? "" : t < at(55) ? "regina" : "salve";
  return {paschal: t >= at(-1) && t < at(55), septua: t >= at(-64) && t < at(-1), eastertide: t >= at(6) && t < at(55), holy: t >= at(-3) && t < at(6), bvm: bvm};
}

/* Terce, Sext and None (Bute's Breviary, site/bible/littlehours.js): which antiphon and Chapter the Psalter gives for a
   date, following Bute's rubrics. ant/cap: "sun" (Sundays through the year: from the second Sunday after the Epiphany
   to Septuagesima, and from the third Sunday after Pentecost to Advent), "week", "advent", "lent", "passion", "pasch"
   (weekdays of those seasons), or "" when they are proper to the day and not in the Psalter; ant "advent" means the
   Psalter sends the reader to Lauds of the season. resp: on the Sundays of Septuagesima the Sunday responsory is still
   said (the Chapter is proper). holy: Maundy Thursday to the Saturday after Easter, when the hours are proper. */
function lhSeason(d){
  d = day0(d); var y = d.getFullYear(), E = easter(y), a1 = advent1(y), t = +d, at = function(n){ return +addD(E, n); };
  var ep1 = new Date(y, 0, 7); while(ep1.getDay() !== 0) ep1 = addD(ep1, 1);
  var sun = d.getDay() === 0, holy = t >= at(-3) && t < at(7), pasch = t >= at(7) && t < at(56), r = {ant: "", cap: "", resp: false, holy: holy, paschal: t >= at(0) && t < at(56), septua: t >= at(-63) && t < at(-2)};
  if(holy) return r;
  if(sun){
    if((t >= +addD(ep1, 7) && t < at(-63)) || (t >= at(70) && t < +a1)){ r.ant = r.cap = "sun"; }
    else if(t >= at(-63) && t < at(-42)) r.resp = true;
    else if(pasch) r.ant = "pasch";
    return r;
  }
  r.ant = r.cap = pasch ? "pasch" : t >= at(-14) && t < at(-3) ? "passion" : t >= at(-46) && t < at(-14) ? "lent" : t >= +a1 && t < +new Date(y, 11, 25) ? "advent" : "week";
  return r;
}

/* Vespers (Bute's Breviary, site/bible/romanvespers.js): what the Psalter gives for a date. cap/hymn: the Chapter and
   hymn of the Psalter are said from the Octave of the Epiphany to Septuagesima and from the Octave of Pentecost to
   Advent (the hymn also from Septuagesima to Lent), but not in the octave of Corpus Christi; on Saturday, whose Vespers are the first of the Sunday, the
   Chapter is special from the Saturday before Septuagesima and before Advent. mag: the weekday Magnificat antiphon is
   the Psalter's in those same weeks (Saturday's only from the Octave of the Epiphany to Septuagesima). paschal: one
   antiphon, Alleluia. preces: weekdays of Advent and Lent. cross: weekdays out of Paschal time and Advent, when the
   common Commemorations begin with the Cross; crossp: the Paschal Commemoration of the Cross (the Monday after Low
   Sunday to Rogation Tuesday); candle: from the Octave of the Epiphany to Candlemas. holy: Maundy Thursday to the
   Saturday after Easter, when the hours are proper. */
function rvSeason(d){
  d = day0(d); var y = d.getFullYear(), E = easter(y), a1 = advent1(y), t = +d, at = function(n){ return +addD(E, n); }, dow = d.getDay(), sat = dow === 6;
  var ep = +new Date(y, 0, 14), cc = t >= at(59) && t < at(68), year = t >= ep && t < at(-63) || t >= at(57) && t < +a1 && !cc;
  var satYear = t >= ep && t < at(-64) || t >= at(57) && t < +addD(a1, -1) && !cc;
  var septua = t >= at(-63) && t < at(-46), advent = t >= +a1 && t < +new Date(y, 11, 25), lent = t >= at(-46) && t < at(-3);
  var r = {holy: t >= at(-3) && t < at(7), paschal: t >= at(7) && t < at(56), septua: t >= at(-63) && t < at(-2)};
  r.notpaschal = !r.paschal; r.notsepta = !r.septua;
  r.cap = sat ? satYear : year;
  r.hymn = r.cap || (sat ? t >= at(-64) && t < at(-50) : septua);
  r.mag = sat ? t >= ep && t < at(-64) : dow > 0 && year;
  r.preces = dow > 0 && dow < 6 && (advent || lent);
  r.crossp = t >= at(8) && t <= at(37);
  r.cross = dow > 0 && dow < 6 && !r.paschal && !advent;
  r.notcross = !r.crossp;
  r.candle = t >= ep && t < +new Date(y, 1, 2); r.notcandle = !r.candle;
  return r;
}

/* Lauds (Bute's Breviary, site/bible/romanlauds.js): what the Psalter gives for a date. sunPs: the Sunday psalmody (on
   Sundays, and every day of Paschal time). On Sundays: ant, the three antiphons of the Psalter (from the Sunday after
   the Octave of the Epiphany to Septuagesima and from the Octave of Pentecost to Advent), cap (from the second Sunday
   after the Epiphany to Septuagesima and from the third Sunday after Pentecost to Advent), hymn (from the Octave of the
   Epiphany to the First Sunday in Lent and from the Octave of Pentecost to Advent; summer, the second hymn, until the
   first Sunday of October); lent: the Sundays from Septuagesima to Palm Sunday. On weekdays: ant (out of Paschal time),
   cap, hymn and the Verse (from the Octave of the Epiphany to the First Sunday in Lent and from the Octave of Pentecost to
   Advent), ben, the Benedictus antiphon (the same weeks, until Ash Wednesday). None in the octave of Corpus Christi.
   preces, cross, crossp (the Monday after Low Sunday to the Eve of the Ascension), candle, and bvm, the anthem of the
   Blessed Virgin at the end, by Bute's seasons. holy: Maundy Thursday to the Saturday after Easter. */
function rlSeason(d){
  d = day0(d); var y = d.getFullYear(), E = easter(y), a1 = advent1(y), t = +d, at = function(n){ return +addD(E, n); }, dow = d.getDay(), sun = dow === 0;
  var ep = +new Date(y, 0, 14), cc = t >= at(59) && t < at(68), advent = t >= +a1 && t < +new Date(y, 11, 25), lent = t >= at(-46) && t < at(-3);
  var oct = new Date(y, 9, 1); while(oct.getDay() !== 0) oct = addD(oct, 1);
  var r = {holy: t >= at(-3) && t < at(7), paschal: t >= at(7) && t < at(56), septua: t >= at(-63) && t < at(-2)};
  r.notsepta = !r.septua; r.sunPs = sun || r.paschal;
  var hymn = !cc && (t >= ep && t < at(-42) || t >= at(57) && t < +a1);
  if(sun){
    r.ant = r.v = !cc && (t >= ep && t < at(-63) || t >= at(57) && t < +a1);
    r.cap = !cc && (t >= ep && t < at(-63) || t >= at(70) && t < +a1);
    r.hymn = hymn; r.summer = hymn && t >= at(57) && t < +oct; r.ben = false;
    r.lent = t >= at(-63) && t <= at(-7);
  } else {
    r.ant = !r.paschal; r.cap = r.hymn = r.v = hymn;
    r.ben = !cc && (t >= ep && t < at(-46) || t >= at(57) && t < +a1);
  }
  r.preces = !sun && (advent || lent);
  r.cross = !sun && !r.paschal && !advent;
  r.crossp = t >= at(8) && t <= at(38);
  r.candle = t >= ep && t < +new Date(y, 1, 2); r.notcandle = !r.candle;
  var feb2 = +new Date(y, 1, 2);
  r.bvm = t >= +a1 || t <= feb2 ? "alma" : t < at(-3) ? "ave" : t < at(0) ? "" : t <= at(55) ? "regina" : "salve";
  r.almax = r.bvm === "alma" && (t >= +new Date(y, 11, 25) || t <= feb2);
  return r;
}

/* Mattins (Bute's Breviary, site/bible/romanmattins.js): what the Psalter gives for a date. inv and hymn: on Sundays
   the Invitatory from the Octave of the Epiphany to Septuagesima and from the Octave of Pentecost to Advent, the hymn
   to the First Sunday in Lent and again from the Octave of Pentecost (summer, the second hymn, until the first Sunday of
   October); on weekdays both from the Octave of the Epiphany till Passion Sunday and from the Octave of Pentecost to
   Advent, as Bute's rubric gives it. None in the octave of Corpus Christi. ant: the Sunday antiphons of Advent, of
   Paschal time (one to each Nocturn) or of the rest of the year. vk: which Verse after the psalms (advent, lent,
   passion, pasch or year). te: the Te Deum after the last Lesson (Sundays out of Advent and Septuagesima to Easter;
   every day of Paschal time but Rogation Monday). holy: Maundy Thursday to the Saturday after Easter. */
function mmSeason(d){
  d = day0(d); var y = d.getFullYear(), E = easter(y), a1 = advent1(y), t = +d, at = function(n){ return +addD(E, n); }, sun = d.getDay() === 0;
  var ep = +new Date(y, 0, 14), cc = t >= at(59) && t < at(68), advent = t >= +a1 && t < +new Date(y, 11, 25);
  var oct = new Date(y, 9, 1); while(oct.getDay() !== 0) oct = addD(oct, 1);
  var r = {holy: t >= at(-3) && t < at(7), paschal: t >= at(7) && t < at(56), septua: t >= at(-63) && t < at(-2)};
  r.notsepta = !r.septua;
  var lent = t >= at(-46) && t < at(-14), passion = t >= at(-14) && t < at(-3);
  r.vk = advent ? "advent" : r.paschal ? "pasch" : passion ? "passion" : lent ? "lent" : "year";
  if(sun){
    r.inv = !cc && (t >= ep && t < at(-63) || t >= at(57) && t < +a1);
    r.hymn = !cc && (t >= ep && t < at(-42) || t >= at(57) && t < +a1); r.summer = r.hymn && t >= at(57) && t < +oct;
    r.ant = advent ? "advent" : r.paschal ? "pasch" : "year";
    r.te = !advent && !(t >= at(-63) && t < at(0));
  } else {
    r.inv = r.hymn = !cc && (t >= ep && t < at(-14) || t >= at(57) && t < +a1);
    r.ant = r.paschal ? "pasch" : "year";
    r.te = r.paschal && t !== at(36);
  }
  return r;
}

/* Prime: which parts of Bute's Prime are said on a date (the keys of the "when" items in site/bible/littlehours.js).
   The Sunday form is for Sundays and every day of Paschal time; on weekdays Psalm 117 gives way to the psalm of the
   day (none on Saturday) and the Preces take the longer form. */
function lhPrime(d){
  d = day0(d); var y = d.getFullYear(), E = easter(y), a1 = advent1(y), t = +d, at = function(n){ return +addD(E, n); }, z = lhSeason(d), dow = d.getDay();
  var pasch = t >= at(0) && t < at(56), sun = dow === 0 || pasch, o = {sun: sun, week: !sun, paschal: pasch, notpaschal: !pasch, septua: z.septua, notsepta: !z.septua, holy: z.holy};
  if(dow === 0 && !pasch){ if(t >= at(-63) && t < at(0)) o.ps92 = true; else o.ps117 = true; }
  if(!sun && dow < 6) o[["", "mon", "tue", "wed", "thu", "fri"][dow]] = true;
  o.creed = dow === 0 && t !== at(0) && t !== at(49);
  var ak = pasch ? "pasch" : dow === 0 ? (z.ant === "sun" ? "sun" : "") : z.ant;
  o["ant_" + (ak || "proper")] = true;
  o["rp_" + (t >= at(7) && t < at(39) ? "pasch" : t >= at(39) && t < at(49) ? "asc" : t >= at(49) && t < at(56) ? "pent" : "base")] = true;
  var oct = +new Date(y, 0, 13), l = t > oct && t < at(-42) || t > at(56) && t < +a1 ? "l1" : t >= +a1 && t < +new Date(y, 11, 24) ? "l2" : t >= at(-42) && t < at(-14) ? "l3" : t >= at(-14) && t < at(-3) ? "l4" : t >= at(0) && t < at(39) ? "l5" : "lnone";
  o[l] = true;
  return o;
}

var API = {where: where, lookup: lookup, collectFor: collectFor, weekdayCollect: weekdayCollect, inLent: inLent, eastertide: eastertide, easter: easter,
  mpCanticles: mpCanticles, mpSeason: mpSeason, mpAntiphon: mpAntiphon, holyKind: holyKind, mpWeekdayCollect: mpWeekdayCollect, rcSeason: rcSeason, lhSeason: lhSeason, lhPrime: lhPrime, rvSeason: rvSeason, rlSeason: rlSeason, mmSeason: mmSeason};
if(typeof module === "object" && module.exports){ module.exports = API; return; }
root.HCCOffice = API;

/* ---------------- the page ---------------- */
var doc = root.document, art = doc.getElementById("ref-office"); if(!art) return;
var mount = art.querySelector("#offMount"); if(!mount) return;
var OFF = null, LECT = null, cur = null, kind = null;
/* the office for the time of day, unless the reader chose one */
function nowKind(){ var h = new Date().getHours(); return h < 12 ? "mp" : h < 20 ? "ep" : "cp"; }
var KINDS = [["mp", "Morning Prayer"], ["ep", "Evening Prayer"], ["cp", "Compline"], ["rh", "Roman Day Hours"], ["rc", "Roman Compline"], ["bv", "Byzantine Vespers"], ["ah", "Armenian Hours"], ["ag", "Agpeya"]];
/* the Armenian Hours and the Agpeya (site/bible/orientalhours.js, made by tools/orientalhours.py; roadmap P2-11) */
var OH = null, ohHour = null; root.__ORIENTAL = function(d){ OH = d; };
var VSP = null, RCP = null, LH = null, RV = null, RL = null, MM = null, lhHour = null; root.__RVESP = function(d){ RV = d; }; root.__RMATT = function(d){ MM = d; }; root.__RLAUDS = function(d){ RL = d; }; root.__VESPERS = function(d){ VSP = d; }; root.__COMPLINE = function(d){ RCP = d; }; root.__HOURS = function(d){ LH = d; };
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

/* the date controls and the day's place in the year, shared by Morning and Evening Prayer */
function head(d, o, title, cf){
  var h = '<div class="lc-nav of-nav"><button type="button" class="btn-sm" data-ofd="-1" aria-label="' + esc(tr("Previous day")) + '">←</button><label class="vh" for="ofDate">' + esc(tr("Date")) + '</label><input type="date" id="ofDate" value="' + ymd(d) + '"><button type="button" class="btn-sm" data-ofd="1" aria-label="' + esc(tr("Next day")) + '">→</button>' + (cur ? '<button type="button" class="btn-sm" data-ofd="0">' + esc(tr("Today")) + '</button>' : "") + '</div>';
  if(o) h += '<div class="lc-meta of-meta"><span>' + esc(d.toLocaleDateString(undefined, {weekday: "long", day: "numeric", month: "long", year: "numeric"})) + '</span><span>' + esc(o.yr) + '</span><span>' + esc(o.week || "") + '</span></div>' + (title ? '<p class="of-day">' + esc(title) + '</p>' : "");
  if(cf && cf.moved) h += '<p class="of-note">' + esc(tr("The Prayer Book moves this year’s holy day out of this week:")) + ' ' + esc(short(cf.moved)) + '.</p>';
  if(cf && cf.also) h += '<p class="of-note">' + esc(tr("Today is also")) + ' ' + esc(short(cf.also)) + esc(tr("; the Sunday comes first.")) + '</p>';
  return h;
}
function sentence(s){ return '<blockquote class="of-s">' + (/\n/.test(s[0]) ? lines(s[0]) : '<p>' + esc(s[0]) + '</p>') + (s[1] ? '<cite>' + esc(s[1]) + '</cite>' : "") + '</blockquote>'; }
function canticle(n, gl){
  var c = OFF.mp.canticles[n]; if(!c) return "";
  var body = c.text.split("\n").map(function(l){ return /^## /.test(l) ? "\u0000" + l.slice(3) : l; }).join("\n");
  var parts = body.split(/\n?\u0000/).map(function(p, i){ if(!i) return p ? lines(p) : ""; var nl = p.indexOf("\n"); return '<h5 class="of-sub">' + esc(p.slice(0, nl)) + '</h5>' + lines(p.slice(nl + 1)); }).join("");
  return '<h4>' + esc(tr(c.name)) + ' <small>' + esc(c.latin) + (c.cite ? ' · ' + esc(c.cite) : "") + ' · ' + esc(tr("Canticle")) + ' ' + n + '</small></h4>' + (c.note ? rub(c.note) : "") + parts + (c.gloria ? '<p class="of-gl">' + esc(gl) + '</p>' : "");
}

/* Daily Morning Prayer, Rite Two (BCP pp. 75-102) */
function renderMP(d, tabs, o, cf, x, holy, dn){
  var E = OFF.ep, P = OFF.mp, C = OFF.collects, hk = holyKind(d, C), east = eastertide(d), w = where(d);
  var ps = holy && holy.psalms && holy.psalms.morning ? holy.psalms.morning : (x.psalms && x.psalms.morning) || [];
  var L = holy ? (holy.lessons && (holy.lessons.morning || holy.lessons)) : (x.lessons && (x.lessons.morning || x.lessons)) || {};
  var title = holy ? holy.title : x.title || "", alle = inLent(d) ? "" : " " + tr("Alleluia."), ss = P.sentences[mpSeason(d, hk)] || P.sentences["At any Time"];
  var h = tabs + head(d, o, title, cf);
  h += part("Opening sentence", sentence(ss[dn % ss.length]));
  h += '<details class="of-opt"><summary>' + esc(tr("Confession of sin (may be said)")) + '</summary><p>' + esc(dn % 2 ? E.confessionBid : P.bid) + '</p>' + rub("Silence may be kept.") + lines(E.confession) + lines(E.absolution) + rub(E.absolutionNote) + '</details>';
  var an = P.antiphons[mpAntiphon(d, hk)] || ["", ""], at = an[1].replace(/\[Alleluia\.\]\s*/g, east ? "Alleluia. " : "").trim();
  var inv = lines(P.opening) + '<p>' + esc(E.gloria) + esc(alle) + '</p>';
  if(w.week === "Easter Week") inv += '<h4>' + esc(tr("Christ our Passover")) + ' <small>Pascha nostrum · ' + esc(P.paschaCite) + '</small></h4>' + rub("In Easter Week this is said in place of an invitatory psalm.") + lines(P.pascha);
  else {
    inv += '<p class="of-ant"><b>' + esc(at) + '</b></p><h4>' + esc(tr("Venite")) + ' <small>' + esc(tr("Psalm")) + ' 95:1–7</small></h4>' + lines(P.venite) + '<p class="of-ant"><b>' + esc(at) + '</b></p>';
    inv += '<details class="of-opt"><summary>' + esc(tr("Or the Jubilate (Psalm 100)")) + '</summary>' + lines(P.jubilate) + '</details>';
    if(east) inv += '<details class="of-opt"><summary>' + esc(tr("Or Christ our Passover (until Pentecost)")) + '</summary>' + lines(P.pascha) + '</details>';
  }
  h += part("The Invitatory", inv);
  h += part(ps.length > 1 ? "The Psalms" : "The Psalm", ps.map(function(p, i){ var opt = /^\[/.test(p); return '<h4>' + esc(tr("Psalm")) + ' ' + esc(p.replace(/[\[\]]/g, "")) + (opt ? ' <small>' + esc(tr("may be added")) + '</small>' : "") + '</h4>' + slot("ofPs" + i, p, "Psalm"); }).join("") + '<p class="of-gl">' + esc(E.gloria) + '</p>');
  var keys = ["first", "second", "gospel"].filter(function(q){ return L[q]; }), ct = mpCanticles(d, cf.holy);
  var les = rub(keys.length > 2 ? "The Prayer Book appoints three readings for the day; one or two are read at each office. If three are read here, the Gospel comes after the second canticle." : "One or two readings, as appointed.");
  keys.forEach(function(q, i){
    les += '<h4>' + esc(tr({first: "First reading", second: "Second reading", gospel: "The Gospel"}[q])) + ' · ' + esc(L[q]) + '</h4>' + slot("ofL" + i, L[q]) + '<p class="of-resp">' + esc(tr("The Word of the Lord.")) + ' <b>' + esc(tr("Thanks be to God.")) + '</b></p>';
    if(i < 2) les += canticle(ct[i], E.gloria);
  });
  h += part("The Lessons", les);
  h += part("The Apostles’ Creed", lines(E.creed));
  h += part("The Prayers", lines(E.salutation) + '<h4>' + esc(tr("The Lord’s Prayer")) + '</h4>' + lines(E.lordsPrayer) + '<h4>' + esc(tr("Suffrages")) + '</h4>' + lines(dn % 2 ? P.suffragesB : E.suffragesA));
  var cc = (C[cf.title] || [])[0], wk = mpWeekdayCollect(d);
  h += part("The Collects", '<h4>' + esc(tr("The Collect of the Day")) + ' <small>' + esc(short(cf.title)) + '</small></h4>' + (cc ? '<p>' + esc(cc) + '</p>' : '<p class="vs-none">' + esc(tr("Not found for this day.")) + '</p>') +
    '<h4>' + esc(tr("A Collect for " + wk)) + '</h4><p>' + esc(P.collects[wk]) + '</p><h4>' + esc(tr("A Prayer for Mission")) + '</h4><p>' + esc(P.mission[dn % P.mission.length]) + '</p>');
  h += '<details class="of-opt"><summary>' + esc(tr("The General Thanksgiving (may be said)")) + '</summary>' + lines(E.thanksgiving) + '</details>';
  h += '<details class="of-opt"><summary>' + esc(tr("A Prayer of St. Chrysostom (may be said)")) + '</summary><p>' + esc(P.chrysostom) + '</p></details>';
  var dis = east ? E.dismissal.replace("Lord.", "Lord. Alleluia, alleluia.").replace("God.", "God. Alleluia, alleluia.") : E.dismissal, cl = P.closing[dn % P.closing.length];
  h += part("The Dismissal", lines(dis) + '<p>' + esc(cl[0]) + ' <cite>' + esc(cl[1]) + '</cite></p>');
  h += '<p class="vs-cite">' + esc(tr("Daily Morning Prayer, Rite Two, from the Book of Common Prayer (1979), which is in the public domain. Canticles as suggested in its table (p. 144). Psalms and readings from its Daily Office Lectionary, shown in the Bible edition you read, not the Prayer Book’s own psalter.")) + '</p>';
  mount.innerHTML = h; fill();
}

/* An Order for Compline (BCP pp. 127-135): the same every night, except the alleluias (none in Lent; added to the
   antiphon in Eastertide) and the collect for Saturdays. Its psalms, readings and collects take turns by date. */
function renderCP(d, tabs, dn){
  var E = OFF.ep, P = OFF.cp, east = eastertide(d), lent = inLent(d), sat = day0(d).getDay() === 6;
  var h = tabs + head(d, null, "", null);
  h += '<p class="of-day">' + esc(tr("An Order for Compline")) + '</p>';
  h += part("Opening", '<p>' + esc(P.opening) + '</p>' + lines(P.help));
  h += '<details class="of-opt"><summary>' + esc(tr("Confession of sin (may be said)")) + '</summary><p>' + esc(P.confessionBid) + '</p>' + rub("Silence may be kept.") + lines(P.confession) + '<p>' + esc(P.absolution) + '</p></details>';
  h += part("The Invitatory", lines(E.invitatory) + '<p>' + esc(E.gloria) + (lent ? "" : " " + esc(tr("Alleluia."))) + '</p>');
  var pi = dn % P.psalms.length, psalm = function(p){ return '<h4>' + esc(tr("Psalm")) + ' ' + esc(p[0]) + ' <small>' + esc(p[1]) + '</small></h4>' + p[2].map(function(v){ return '<div class="of-v"><span class="of-vn" aria-hidden="true">' + v[0] + '</span>' + lines(v[1]) + '</div>'; }).join(""); };
  h += part("The Psalm", psalm(P.psalms[pi]) + '<p class="of-gl">' + esc(E.gloria) + '</p>' +
    '<details class="of-opt"><summary>' + esc(tr("The other psalms of Compline")) + '</summary>' + P.psalms.filter(function(p, i){ return i !== pi; }).map(psalm).join("") + '</details>');
  var r = P.readings[dn % P.readings.length];
  h += part("The Reading", '<p>' + esc(r[0]) + ' <cite>' + esc(r[1]) + '</cite></p><p class="of-resp"><b>' + esc(tr("Thanks be to God.")) + '</b></p>' + rub("A hymn suitable for the evening may be sung."));
  h += part("The Prayers", lines(P.responsory) + lines(P.kyrie) + '<h4>' + esc(tr("The Lord’s Prayer")) + '</h4>' + lines(P.lordsPrayer) + lines(P.hear) +
    '<h4>' + esc(tr("The Collect")) + '</h4><p>' + esc(P.collects[dn % P.collects.length]) + '</p>' + (sat ? '<h4>' + esc(tr("A Collect for Saturdays")) + '</h4><p>' + esc(P.saturday) + '</p>' : "") +
    '<p>' + esc(P.prayers[dn % P.prayers.length]) + '</p>' + rub("Silence may be kept, and free intercessions and thanksgivings may be offered."));
  var ant = P.antiphon + (east ? " " + tr("Alleluia, alleluia, alleluia.") : "");
  h += part("The Song of Simeon", '<p class="of-ant"><b>' + esc(ant) + '</b></p>' + lines(E.nunc) + '<p class="of-gl">' + esc(E.gloria) + '</p><p class="of-ant"><b>' + esc(ant) + '</b></p>');
  h += part("The Dismissal", lines(E.dismissal) + '<p>' + esc(P.blessing) + '</p>');
  h += '<p class="vs-cite">' + esc(tr("An Order for Compline from the Book of Common Prayer (1979), which is in the public domain, with the Prayer Book’s own psalter.")) + '</p>';
  mount.innerHTML = h;
}

/* Great Vespers of the Byzantine rite (Hapgood, 1906; site/bible/vespers.js, made by tools/vespers.py): its fixed parts,
   the same every evening except the prokeimenon of the weekday; the psalms in the reader's Bible edition */
function renderBV(d, tabs){
  if(!VSP){ mount.innerHTML = tabs + '<div class="bib-load"><span></span><span></span><span></span></div>';
    load("bible/vespers.js", function(){ return !!VSP; }, function(ok){ if(ok) render(); else mount.innerHTML = tabs + '<p class="vs-none">' + esc(tr("The office could not be loaded. It needs the app’s Bible files; try again when you are online.")) + '</p>'; });
    return; }
  var dow = DOW[day0(d).getDay()], n = 0;
  function say(sp, t){ return '<p class="bv-t">' + (sp ? '<span class="bv-sp">' + esc(tr(sp)) + '.</span> ' : "") + esc(t) + '</p>'; }
  function pk(x, day){ return '<h4>' + esc(tr("Prokeimenon")) + ' <small>' + esc(tr(day + " evening")) + ' · ' + esc(x[2]) + '</small></h4>' + say("Choir", x[0]) + x[1].map(function(v){ return say("Verse", v); }).join(""); }
  var h = tabs + head(d, null, "", null) + '<p class="of-day">' + esc(tr("Great Vespers")) + '</p>' + rub("The Byzantine evening office, as the Orthodox and the Byzantine Catholic churches pray it: its fixed parts. The hymns that change with the day and the tone are in the Octoechos and the Menaion and are not given here.");
  VSP.s.forEach(function(sec){
    h += part(sec[0], sec[1].map(function(it){
      if(it[0] === "r") return rub(it[1]);
      if(it[0] === "t") return say(it[1], it[2]);
      if(it[0] === "ps") return '<h4>' + esc(tr("Psalm")) + ' ' + esc(it[1]) + ' <small>' + esc(it[2]) + '</small></h4>' + slot("bvPs" + (n++), it[1], "Psalm");
      if(it[0] === "lit") return '<ul class="bv-lit">' + it[1].map(function(x){ return '<li>' + esc(x) + ' <b>' + esc(it[2]) + '</b></li>'; }).join("") + '</ul>';
      if(it[0] === "pk") return pk(it[1][dow], dow) + '<details class="of-opt"><summary>' + esc(tr("The prokeimena of the other evenings")) + '</summary>' + DOW.filter(function(x){ return x !== dow; }).map(function(x){ return pk(it[1][x], x); }).join("") + '</details>';
      return "";
    }).join(""));
  });
  h += '<p class="vs-cite">' + esc(VSP.src) + '</p>';
  mount.innerHTML = h; fill();
}

function renderRC(d, tabs){
  if(!RCP){ mount.innerHTML = tabs + '<div class="bib-load"><span></span><span></span><span></span></div>';
    load("bible/compline.js", function(){ return !!RCP; }, function(ok){ if(ok) render(); else mount.innerHTML = tabs + '<p class="vs-none">' + esc(tr("The office could not be loaded. It needs the app’s Bible files; try again when you are online.")) + '</p>'; });
    return; }
  var z = rcSeason(d), on = {paschal: z.paschal, notpaschal: !z.paschal, septua: z.septua, notsepta: !z.septua, eastertide: z.eastertide, noteastertide: !z.eastertide};
  function say(sp, t){ return '<p class="bv-t">' + (sp ? '<span class="bv-sp">' + esc(tr(sp)) + (/\d$/.test(sp) ? "" : ".") + '</span> ' : "") + esc(t).replace(/\n/g, "<br>") + '</p>'; }
  function star(v){ return esc(v).replace(/ \* /g, ' <span class="of-star" aria-hidden="true">*</span> ').replace(/ \*$/, ' <span class="of-star" aria-hidden="true">*</span>'); }
  function items(xs){ return xs.map(function(it){
    if(it[0] === "r") return rub(it[1]);
    if(it[0] === "t") return say(it[1], it[2]);
    if(it[0] === "ps") return '<h4>' + (/^\d/.test(it[1]) ? esc(tr("Psalm")) + ' ' + esc(it[1]) + (it[2] && it[2] !== it[1] ? ' <small>' + esc(tr("Psalm")) + ' ' + esc(it[2]) + ' ' + esc(tr("in the Hebrew numbering")) + '</small>' : "") : esc(it[1])) + '</h4>' + it[3].map(function(v){ return '<p class="rc-v">' + star(v) + '</p>'; }).join("");
    if(it[0] === "hy") return it[1].map(function(st){ return '<p class="rc-hy">' + esc(st).replace(/\n/g, "<br>") + '</p>'; }).join("");
    if(it[0] === "when") return on[it[1]] ? items(it[2]) : "";
    return "";
  }).join(""); }
  var h = tabs + head(d, null, "", null) + '<p class="of-day">' + esc(tr("Compline of the Roman Breviary")) + '</p>';
  if(z.holy) h += '<p class="of-note">' + esc(tr("From Maundy Thursday to the Saturday after Easter the Breviary changes Compline; those changes are not given here.")) + '</p>';
  RCP.s.forEach(function(sec){
    var body = items(sec[1]);
    if(sec[0] === "The Preces") h += '<details class="of-opt"><summary>' + esc(tr("The Preces (omitted on Doubles and within Octaves)")) + '</summary>' + body + '</details>';
    else h += part(sec[0], body);
  });
  var b = RCP.bvm[z.bvm], a = z.bvm === "almax" ? RCP.bvm.alma : b;
  h += part("The Anthem of the Blessed Virgin", b ? '<h4>' + esc(b[0]) + '</h4>' + rub(a[1]) + say("Antiphon", a[2]) + (z.bvm === "almax" ? rub(b[1]) : "") + say("Verse", b[3]) + say("Answer", b[4]) + say("", tr("Let us pray.")) + say("", b[5]) + say("Answer", "Amen.") + rub(RCP.after[0]) + say("", RCP.after[1]) + say("Answer", "Amen.")
    : '<p class="vs-none">' + esc(tr("Between Maundy Thursday and Easter the Breviary gives no anthem here.")) + '</p>');
  h += '<details class="of-opt"><summary>' + esc(tr("The end of the office")) + '</summary>' + rub(RCP.end[0]) + say("", RCP.end[1]) + '</details>';
  h += '<p class="vs-cite">' + esc(RCP.src) + '</p>';
  mount.innerHTML = h;
}

/* Terce, Sext or None for the date: the fixed parts, with the antiphon and Chapter the Psalter gives for the season */
function renderRH(d, tabs){
  if(!LH){ mount.innerHTML = tabs + '<div class="bib-load"><span></span><span></span><span></span></div>';
    load("bible/littlehours.js", function(){ return !!LH; }, function(ok){ if(ok) render(); else mount.innerHTML = tabs + '<p class="vs-none">' + esc(tr("The office could not be loaded. It needs the app’s Bible files; try again when you are online.")) + '</p>'; });
    return; }
  var hr = new Date().getHours(), k = lhHour || (hr < 4 ? "m" : hr < 7 ? "l" : hr < 9 ? "p" : hr < 12 ? "t" : hr < 15 ? "s" : hr < 17 ? "n" : "v"), H = LH.h[k], C = LH.c, z = lhSeason(d);
  var on = {paschal: z.paschal, notpaschal: !z.paschal, septua: z.septua, notsepta: !z.septua};
  function say(sp, t){ return '<p class="bv-t">' + (sp ? '<span class="bv-sp">' + esc(tr(sp)) + '.</span> ' : "") + esc(t).replace(/\n/g, "<br>") + '</p>'; }
  function star(v){ return esc(v).replace(/ \* /g, ' <span class="of-star" aria-hidden="true">*</span> '); }
  function items(xs){ return xs.map(function(it){
    if(it[0] === "r") return rub(it[1]);
    if(it[0] === "t") return say(it[1], it[2]);
    if(it[0] === "when") return on[it[1]] ? items(it[2]) : "";
    return "";
  }).join(""); }
  var seg = '<div class="st-view lh-hour" role="radiogroup" aria-label="' + esc(tr("Hour")) + '">' + ["m", "l", "p", "t", "s", "n", "v"].map(function(x){ return '<button type="button" role="radio" data-lhh="' + x + '" aria-checked="' + (x === k) + '">' + esc(tr(x === "p" ? LH.p.name : x === "v" ? "Vespers" : x === "l" ? "Lauds" : x === "m" ? "Mattins" : LH.h[x].name)) + '</button>'; }).join("") + '</div>';
  if(k === "p") return renderPrime(d, tabs + head(d, null, "", null) + seg, say, star);
  if(k === "v") return renderRV(d, tabs, tabs + head(d, null, "", null) + seg, say, star);
  if(k === "l") return renderRL(d, tabs + head(d, null, "", null) + seg, say, star);
  if(k === "m") return renderMM(d, tabs + head(d, null, "", null) + seg, say, star);
  var h = tabs + head(d, null, "", null) + seg + '<p class="of-day">' + esc(tr(H.title)) + '</p>';
  if(z.holy) h += '<p class="of-note">' + esc(tr("From Maundy Thursday to the Saturday after Easter the Breviary has proper hours; they are not given here.")) + '</p>';
  h += part("The Beginning", items(LH.open[k]));
  var hy = H.hymn.slice(0, -1).concat(z.paschal ? [] : [H.hymn[H.hymn.length - 1]]);
  h += part("The Hymn", rub(C.hymnr) + hy.map(function(st){ return '<p class="rc-hy">' + esc(st).replace(/\n/g, "<br>") + '</p>'; }).join("") +
    (z.paschal ? rub(C.paschr) + '<p class="rc-hy">' + esc(H.pasch).replace(/\n/g, "<br>") + '</p>' : ""));
  var ant = z.ant && z.ant !== "advent" ? H.ant[z.ant] : "";
  var antH = ant ? say(z.ant === "pasch" ? "Antiphon in Paschal time" : "Antiphon", ant) : z.ant === "advent" ? rub(C.advr.replace("%s", H.lauds)) : '<p class="of-note">' + esc(tr("Today the antiphon is proper to the day (from Lauds); it is not in the Psalter and not given here.")) + '</p>';
  h += part("The Psalms", rub(C.psr.replace("%s", H.lauds).replace("%s", H.name)) + antH +
    H.ps.map(function(p){ return '<h4>' + esc(tr("Psalm")) + ' ' + esc(p[0]) + ' <small>' + esc(tr("Psalm")) + ' ' + esc(p[0].replace(/^118/, "119")) + ' ' + esc(tr("in the Hebrew numbering")) + '</small></h4>' + p[1].map(function(v){ return '<p class="rc-v">' + star(v) + '</p>'; }).join(""); }).join("") +
    (ant ? say("Antiphon", ant) : ""));
  var c = z.cap ? H.cap[z.cap] : null, cb = "";
  if(c) cb = rub(C.capr) + '<h4>' + esc(tr("Chapter")) + ' <small>' + esc(c[0]) + '</small></h4>' + say("", c[1]) + say("Answer", "Thanks be to God.") + '<h4>' + esc(tr("Short Responsory")) + '</h4>' + c[2].map(function(x){ return say(x[0], x[1]); }).join("") + say("Verse", c[3]) + say("Answer", c[4]);
  else { cb = '<p class="of-note">' + esc(tr("Today the Chapter is proper to the day; it is not in the Psalter and not given here.")) + '</p>';
    if(z.resp){ var s0 = H.cap.sun; cb += '<p class="of-note">' + esc(tr("On the Sundays from Septuagesima to the First Sunday in Lent the Sunday responsory is still said:")) + '</p>' + '<h4>' + esc(tr("Short Responsory")) + '</h4>' + s0[2].map(function(x){ return say(x[0], x[1]); }).join("") + say("Verse", s0[3]) + say("Answer", s0[4]); } }
  h += part("The Chapter", cb);
  h += '<details class="of-opt"><summary>' + esc(tr("The Preces (when they were said at Lauds)")) + '</summary>' + rub(C.precesr) + items(C.preces) + '</details>';
  h += part("The Prayer", items(C.prayer) + '<p class="of-note">' + esc(tr("The Prayer for the day is the collect of the Sunday or feast, from the Proper of the Breviary; it is not given here.")) + '</p>');
  h += '<details class="of-opt"><summary>' + esc(tr("The end of the office")) + '</summary>' + rub(C.endr) + items(C.end) + '</details>';
  h += '<p class="vs-cite">' + esc(LH.src) + ' ' + esc(C.feasts) + '</p>';
  mount.innerHTML = h;
}

/* Mattins for the date, from the Psalter of Bute's Breviary: the psalms from the reader's Bible; the Lessons and
   Responsories, proper to the day, are named and not given */
function renderMM(d, top, say, star){
  if(!MM){ mount.innerHTML = top + '<div class="bib-load"><span></span><span></span><span></span></div>';
    load("bible/romanmattins.js", function(){ return !!MM; }, function(ok){ if(ok) render(); else mount.innerHTML = top + '<p class="vs-none">' + esc(tr("The office could not be loaded. It needs the app’s Bible files; try again when you are online.")) + '</p>'; });
    return; }
  var z = mmSeason(d), dow = day0(d).getDay(), S = MM.sun, Wd = MM.w[dow], C = MM.c, n = 0;
  var ORD = ["First", "Second", "Third", "Fourth", "Fifth", "Sixth", "Seventh", "Eighth", "Ninth"];
  function none(s){ return '<p class="of-note">' + esc(tr(s)) + '</p>'; }
  function items(xs){ return xs.map(function(it){
    if(it[0] === "r") return rub(it[1]);
    if(it[0] === "t") return say(it[1], it[2]);
    if(it[0] === "ps") return '<h4>' + esc(tr("Psalm")) + ' ' + esc(it[1]) + (it[1] === it[2] ? "" : ' <small>' + esc(tr("Psalm")) + ' ' + esc(it[2].replace(/; /g, " and ")) + ' ' + esc(tr("in the Hebrew numbering")) + '</small>') + '</h4>' + slot("mmPs" + (n++), it[2], "Psalm");
    if(it[0] === "when") return z[it[1]] ? items(it[2]) : "";
    return "";
  }).join(""); }
  function hymn(st){ return st.map(function(x){ return '<p class="rc-hy">' + esc(x).replace(/\n/g, "<br>") + '</p>'; }).join(""); }
  /* the Absolution, and three Blessings each with its Lesson and Responsory (the Te Deum in place of the last when z.te) */
  function lessons(ab, bl, first, last){
    var h = rub(C.paterr) + items(C.pater) + rub(C.absr) + say("", MM.abs[ab]) + say("Answer", "Amen.");
    bl.forEach(function(b, i){
      var o = ORD[first + i];
      h += rub(C.readr) + say("", C.jube) + '<h4>' + esc(tr(o + " Blessing")) + '</h4>' + say("", b) + say("Answer", "Amen.") +
        rub(C.lessr.replace("%s", o)) + say("", C.tuautem) + say("Answer", C.deo) +
        (i < 2 ? rub(C.respr.replace("%s", o)) : last && z.te ? "" : rub(C.resp3.replace("%s", o)));
    });
    return h + none("The Lessons and Responsories are proper to the day, from Scripture, the Fathers or the life of the saint, and are in the Proper of the Breviary; they are not given here.");
  }
  function verse(k, own){ var v = z.vk === "year" ? own || MM.vs[k].year : MM.vs[k][z.vk]; return rub(C.vr) + say("Verse", v[0]) + say("Answer", v[1]); }
  var h = top + '<p class="of-day">' + esc(tr((dow ? Wd.name : "Sunday") + " at Mattins")) + '</p>';
  if(z.holy) h += none("From Maundy Thursday to the Saturday after Easter the Breviary has proper hours; they are not given here.");
  if(dow > 0) h += rub(C.week);
  h += part("The Beginning", items(MM.open));
  var inv = dow ? Wd.inv : S.inv, half = inv.split("* ")[1], full = inv.replace("* ", "");
  h += part("The Invitatory", (z.inv ? rub(dow ? (Wd.invr || C.invpr) : S.invr) + say("Invitatory", full) + say("Repetition", full)
      : none("Today the Invitatory is proper to the season or the day; it is not in the Psalter and not given here. It is said with this Psalm in the same way.")) +
    '<h4>' + esc(tr("Psalm")) + ' 94 <small>' + esc(tr("Psalm")) + ' 95 ' + esc(tr("in the Hebrew numbering")) + '</small></h4>' +
    MM.venite.map(function(v, i){ return '<p class="rc-v">' + esc(v) + '</p>' + (z.inv ? say("", MM.vr[i] === "w" ? full : half) : ""); }).join("") + (z.inv ? say("", full) : ""));
  var hy = dow ? Wd.hymn : z.summer ? S.summer : S.hymn;
  h += part("The Hymn", z.hymn ? rub(dow ? C.whymnr : z.summer ? S.summerr : S.hymnr) + hymn(hy) : none("Today the hymn is proper to the season or the day; it is not in the Psalter and not given here."));
  if(dow === 0){
    S.n.forEach(function(N, k){
      var ants = z.ant === "pasch" ? null : N[z.ant], body = z.ant === "pasch" ? rub(C.paschr) + say("Antiphon", N.pasch[0]) : "";
      body += N.ps.map(function(g, i){ return (ants ? say("Antiphon", ants[i][0]) : "") + items(g) + (ants ? say("Antiphon", ants[i][1]) : ""); }).join("");
      if(z.ant === "pasch") body += say("Antiphon", N.pasch[1]);
      if(k === 0) body += rub(C.glr);
      body += verse(k) + lessons(k, k ? MM.bless.slice(3 * k, 3 * k + 3) : [MM.bless[0], S.bless2, MM.bless[2]], 3 * k, k === 2);
      h += part(N.name, body);
    });
  } else {
    var set = (dow - 1) % 3, bl = set === 2 ? [C.blessw, MM.bless[7], MM.bless[8]] : MM.bless.slice(3 * set, 3 * set + 3), pa = z.ant === "pasch";
    var body = rub(C.one) + (pa ? rub(C.paschr) + say("Antiphon", C.wpasch[0]) : "") +
      Wd.ps.map(function(g, i){ return (pa ? "" : say("Antiphon", Wd.ant[i][0])) + items(g) + (pa ? "" : say("Antiphon", Wd.ant[i][1])); }).join("") +
      (pa ? say("Antiphon", C.wpasch[1]) : "") + verse(set, z.vk === "year" ? Wd.v : null) + rub(C.threer) + lessons(set, bl, 0, true);
    h += part("The Nocturn", body);
  }
  h += part("We praise Thee, O God", rub(C.tedeumr) + (z.te ? MM.te.map(function(x){ return '<p class="rc-v">' + esc(x) + '</p>'; }).join("") : none(dow ? "Today the third Lesson is followed by its Responsory, and the Te Deum is not said." : "Today the ninth Lesson is followed by its Responsory, and the Te Deum is not said.")));
  h += '<details class="of-opt"><summary>' + esc(tr("When Mattins are said apart from Lauds")) + '</summary>' + rub(C.endr) + items(C.end) + '</details>';
  h += '<p class="vs-cite">' + esc(MM.src) + ' ' + esc(C.feasts) + '</p>';
  mount.innerHTML = h; fill();
}

/* Lauds for the date, from the Psalter of Bute's Breviary: the psalms and Old Testament canticles from the reader's Bible */
function renderRL(d, top, say, star){
  if(!RL){ mount.innerHTML = top + '<div class="bib-load"><span></span><span></span><span></span></div>';
    load("bible/romanlauds.js", function(){ return !!RL; }, function(ok){ if(ok) render(); else mount.innerHTML = top + '<p class="vs-none">' + esc(tr("The office could not be loaded. It needs the app’s Bible files; try again when you are online.")) + '</p>'; });
    return; }
  var z = rlSeason(d), dow = day0(d).getDay(), S = RL.sun, Wd = RL.w[dow], C = RL.c, n = 0;
  function none(s){ return '<p class="of-note">' + esc(tr(s)) + '</p>'; }
  function items(xs){ return xs.map(function(it){
    if(it[0] === "r") return rub(it[1]);
    if(it[0] === "t") return say(it[1], it[2]);
    if(it[0] === "h") return '<h4>' + esc(tr(it[1])) + '</h4>';
    if(it[0] === "ps") return '<h4>' + esc(tr(/,/.test(it[1]) ? "Psalms" : "Psalm")) + ' ' + esc(it[1].replace(/, (\d+)$/, " and $1")) + (it[1] === it[2].replace(/; /g, ", ") ? "" : ' <small>' + esc(tr("Psalm")) + ' ' + esc(it[2].replace(/; /g, " and ")) + ' ' + esc(tr("in the Hebrew numbering")) + '</small>') + '</h4>' + slot("rlPs" + (n++), it[2], "Psalm");
    if(it[0] === "cant") return '<h4>' + esc(tr(it[1].replace(/\.$/, ""))) + ' <small>' + esc(it[2]) + '</small></h4>' + (it[3] === "deut" ? none("Bute gives this Song as a selection from Deuteronomy 32, with a verse of chapter 31; the whole passage is read here from your Bible.") : "") + slot("rlPs" + (n++), it[2]);
    if(it[0] === "bute") return '<h4>' + esc(tr(it[1].replace(/\.$/, ""))) + ' <small>' + esc(it[2]) + '</small></h4>' + it[3].map(function(v){ return '<p class="rc-v">' + star(v) + '</p>'; }).join("");
    if(it[0] === "when") return z[it[1]] ? items(it[2]) : "";
    return "";
  }).join(""); }
  var sunPs = z.sunPs, groups = sunPs ? S.ps : Wd.ps, ants = sunPs ? (z.paschal && dow > 0 ? S.pasch : z.ant ? S.ant : null) : z.ant ? Wd.ant : null;
  var h = top + '<p class="of-day">' + esc(tr((dow ? Wd.name : "Sunday") + " at Lauds")) + '</p>';
  if(z.holy) h += none("From Maundy Thursday to the Saturday after Easter the Breviary has proper hours; they are not given here.");
  if(dow > 0) h += rub(z.paschal ? C.feasts : C.weekr);
  h += part("The Beginning", items(C.open));
  h += part("The Psalms", rub(C.psr) + (sunPs && !ants ? none(dow === 0 && z.lent ? "On the Sundays from Septuagesima to Palm Sunday the antiphons, and the order of the psalms, are given in the Proper of the Season, which is not in this edition; the Psalter's Sunday psalms are shown." : "Today the antiphons are proper to the season or the day; they are not in the Psalter and not given here.") : "") +
    groups.map(function(g, i){ var a = ants && ants[i]; return (a ? say("Antiphon", a[0]) : "") + items(g) + (a ? say("Antiphon", a[1]) : ""); }).join(""));
  var cap = dow ? C.wcap : S.cap;
  h += part("The Chapter", z.cap ? rub(dow ? C.wcapr : C.capr) + '<h4>' + esc(tr("Chapter")) + ' <small>' + esc(cap[0]) + '</small></h4>' + say("", cap[1]) + say("Answer", "Thanks be to God.") + rub(C.capa)
    : none("Today the Chapter is proper to the season or the day; it is not in the Psalter and not given here."));
  var hy = dow ? Wd.hymn : z.summer ? S.summer : S.hymn, v = dow ? C.wv : S.v;
  h += part("The Hymn", (z.hymn ? (dow ? "" : rub(C.hymnr) + (z.summer ? rub(C.summerr) : "")) + hy.map(function(st){ return '<p class="rc-hy">' + esc(st).replace(/\n/g, "<br>") + '</p>'; }).join("") : none("Today the hymn is proper to the season or the day; it is not in the Psalter and not given here.")) +
    (z.v ? (dow ? "" : rub(C.vr)) + say("Verse", v[0]) + say("Answer", v[1]) : none("Today the Verse is proper to the season or the day; it is not given here.")));
  var ba = dow && z.ben ? Wd.ben : "";
  h += part("The Song of Zacharias", rub(C.benr) + (ba ? say("Antiphon", ba) : none(dow ? "Today the antiphon at the Benedictus is proper to the season or the day; it is not given here." : "On Sunday the antiphon at the Benedictus is proper to the day; it is not in the Psalter and not given here.")) +
    '<h4>' + esc(tr("Benedictus")) + ' <small>' + esc(tr(C.bent.replace(/\.$/, ""))) + ' Luke i. 68</small></h4>' + C.ben.map(function(x){ return '<p class="rc-v">' + star(x) + '</p>'; }).join("") + rub(C.glr) + (ba ? say("Antiphon", ba) : ""));
  h += part("The Prayer", items(C.prayer) + none("The Prayer for the day is the collect of the Sunday or feast, from the Proper of the Breviary; it is not given here."));
  if(dow > 0) h += '<details class="of-opt"' + (z.preces ? " open" : "") + '><summary>' + esc(tr("The Preces (weekdays of Advent and Lent, Ember Days and fasting vigils)")) + '</summary>' + rub(C.precesr) + items(C.preces) + '</details>';
  h += '<details class="of-opt"><summary>' + esc(tr("The common Commemorations (when they are said)")) + '</summary>' + rub(C.commr) + (z.crossp ? rub(C.crosspr) + items(C.crossp) : items(C.comm)) + '</details>';
  var B = RL.bvm, an = z.bvm ? '<h4>' + esc(tr("Anthem of the Blessed Virgin")) + '</h4>' + rub(B.name[z.bvm]) + items(B[z.bvm]) + (z.bvm === "alma" ? items(z.almax ? B.almax : B.almaw) : "") + items(C.bless) : "";
  h += part("The End", items(C.end) + an);
  h += '<p class="vs-cite">' + esc(RL.src) + ' ' + esc(C.feasts) + '</p>';
  mount.innerHTML = h; fill();
}

/* Vespers for the date, from the Psalter of Bute's Breviary: the day's psalms read from the reader's Bible */
function renderRV(d, tabs, top, say, star){
  if(!RV){ mount.innerHTML = top + '<div class="bib-load"><span></span><span></span><span></span></div>';
    load("bible/romanvespers.js", function(){ return !!RV; }, function(ok){ if(ok) render(); else mount.innerHTML = top + '<p class="vs-none">' + esc(tr("The office could not be loaded. It needs the app’s Bible files; try again when you are online.")) + '</p>'; });
    return; }
  var z = rvSeason(d), dow = day0(d).getDay(), D = RV.d[dow], C = RV.c, sat = dow === 6, n = 0;
  function items(xs){ return xs.map(function(it){
    if(it[0] === "r") return rub(it[1]);
    if(it[0] === "t") return say(it[1], it[2]);
    if(it[0] === "h") return '<h4>' + esc(tr(it[1])) + '</h4>';
    if(it[0] === "ps") return psalm(it[1], it[2]);
    if(it[0] === "when") return z[it[1]] ? items(it[2]) : "";
    return "";
  }).join(""); }
  function psalm(v, heb){ return '<h4>' + esc(tr("Psalm")) + ' ' + esc(v) + ' <small>' + esc(tr("Psalm")) + ' ' + esc(heb.replace(/; /g, " and ")) + ' ' + esc(tr("in the Hebrew numbering")) + '</small></h4>' + slot("rvPs" + (n++), heb, "Psalm"); }
  function none(s){ return '<p class="of-note">' + esc(tr(s)) + '</p>'; }
  var h = top + '<p class="of-day">' + esc(tr(D.name + " at Vespers")) + '</p>';
  if(z.holy) h += none("From Maundy Thursday to the Saturday after Easter the Breviary has proper hours; they are not given here.");
  if(sat) h += none("Saturday Vespers are the first Vespers of the Sunday that follows.");
  if(dow > 0) h += rub(C.weekr);
  h += part("The Beginning", items(RV.open));
  h += part("The Psalms", rub(C.psr) + (z.paschal ? say("Antiphon for Paschal time", C.paschant) : "") +
    D.ps.map(function(p, i){ var a = D.ant[i]; return (z.paschal ? "" : say("Antiphon", a[0])) + psalm(p[0], p[1]) + (z.paschal ? "" : say("Antiphon", a[1])); }).join("") +
    (z.paschal ? say("Antiphon", C.pasch3) : "") +
    (dow === 0 ? none("On the Sundays of Advent and on feasts the antiphons are proper to the day; they are not in the Psalter and not given here.") : ""));
  var cap = sat ? C.satcap : C.cap;
  h += part("The Chapter", z.cap ? rub(sat ? C.satcapr : C.capr) + '<h4>' + esc(tr("Chapter")) + ' <small>' + esc(cap[0]) + '</small></h4>' + say("", cap[1]) + say("Answer", "Thanks be to God.") + rub(C.capa)
    : none("Today the Chapter is proper to the season or the day; it is not in the Psalter and not given here."));
  var v = sat ? C.satv : C.v;
  h += part("The Hymn", z.hymn ? rub(sat ? C.sathymnr : C.hymnr) + D.hymn.map(function(st){ return '<p class="rc-hy">' + esc(st).replace(/\n/g, "<br>") + '</p>'; }).join("") + rub(C.vr) + say("Verse", v[0]) + say("Answer", v[1])
    : none("Today the hymn and its Verse are proper to the season or the day; they are not in the Psalter and not given here."));
  var ma = z.mag && D.mag ? D.mag : "";
  h += part("The Song of the Blessed Virgin", rub(C.magr) + (ma ? say("Antiphon", ma) : none(dow === 0 ? "On Sunday the antiphon at the Magnificat is proper to the day; it is not in the Psalter and not given here." : "Today the antiphon at the Magnificat is proper to the season or the day; it is not given here.")) +
    '<h4>' + esc(tr("Magnificat")) + ' <small>' + esc(tr(C.magt)) + ' Luke i. 46</small></h4>' + C.mag.map(function(x){ return '<p class="rc-v">' + star(x) + '</p>'; }).join("") + rub(C.glr) + (ma ? say("Antiphon", ma) : ""));
  h += '<details class="of-opt"' + (z.preces ? " open" : "") + '><summary>' + esc(tr("The Preces (weekdays of Advent and Lent, Ember Days and fasting vigils)")) + '</summary>' + rub(C.precesr) + items(C.preces) + '</details>';
  h += part("The Prayer", items(C.prayer) + none(sat ? C.satprayer : "The Prayer for the day is the collect of the Sunday or feast, from the Proper of the Breviary; it is not given here."));
  h += '<details class="of-opt"><summary>' + esc(tr("The common Commemorations (when they are said)")) + '</summary>' + rub(C.commr) +
    (z.crossp ? rub(C.crosspr) + items(C.crossp) : items(C.comm)) + '</details>';
  h += part("The End", items(C.end));
  h += '<p class="vs-cite">' + esc(RV.src) + ' ' + esc(C.feasts) + (dow > 0 && dow < 6 ? ' ' + esc(C.simple) : "") + '</p>';
  mount.innerHTML = h; fill();
}

function renderPrime(d, top, say, star){
  var P = LH.p, on = lhPrime(d);
  function items(xs){ return xs.map(function(it){
    if(it[0] === "r") return rub(it[1]);
    if(it[0] === "t") return say(it[1], it[2]);
    if(it[0] === "ps") return '<h4>' + (/^\d/.test(it[1]) ? esc(tr("Psalm")) + ' ' + esc(it[1]) + ' <small>' + esc(tr("Psalm")) + ' ' + esc(it[2]) + ' ' + esc(tr("in the Hebrew numbering")) + '</small>' : esc(it[1])) + '</h4>' + it[3].map(function(v){ return '<p class="rc-v">' + star(v) + '</p>'; }).join("");
    if(it[0] === "hy") return it[1].map(function(st){ return '<p class="rc-hy">' + esc(st).replace(/\n/g, "<br>") + '</p>'; }).join("");
    if(it[0] === "when") return on[it[1]] ? items(it[2]) : "";
    return "";
  }).join(""); }
  var h = top + '<p class="of-day">' + esc(tr(P.title)) + '</p>';
  if(on.holy) h += '<p class="of-note">' + esc(tr("From Maundy Thursday to the Saturday after Easter the Breviary has proper hours; they are not given here.")) + '</p>';
  P.s.forEach(function(sec){
    var body = items(sec[1]);
    if(sec[0] === "The Psalms" && on.ant_proper) body = body.replace(/(<\/p>)/, '$1<p class="of-note">' + esc(tr("Today the antiphon is proper to the day (from Lauds); it is not in the Psalter and not given here.")) + '</p>');
    if(sec[0] === "The Short Lesson" && on.lnone) body = body.replace(/(<\/p>)/, '$1<p class="of-note">' + esc(tr("At this time of year the Short Lesson is proper to the day; it is not in the Psalter and not given here.")) + '</p>');
    if(sec[0] === "The Preces") h += '<details class="of-opt"><summary>' + esc(tr(on.sun ? "The Preces (omitted on Doubles and within Octaves)" : "The Preces (the longer weekday form)")) + '</summary>' + body + '</details>';
    else h += part(sec[0], body);
  });
  h += '<p class="vs-cite">' + esc(LH.src) + ' ' + esc(P.feasts) + '</p>';
  mount.innerHTML = h;
}

function renderOH(d, tabs, k0){
  if(!OH){ mount.innerHTML = tabs + '<div class="bib-load"><span></span><span></span><span></span></div>';
    load("bible/orientalhours.js", function(){ return !!OH; }, function(ok){ if(ok) render(); else mount.innerHTML = tabs + '<p class="vs-none">' + esc(tr("The office could not be loaded. It needs the app’s Bible files; try again when you are online.")) + '</p>'; });
    return; }
  var arm = k0 === "ah", L = arm ? OH.arm : OH.ag, hr = new Date().getHours(), n = 0;
  /* the hour nearest the time of day, unless the reader chose one */
  var auto = arm ? (hr < 12 ? "t" : hr < 15 ? "s" : "n") : (hr < 8 ? "p" : hr < 11 ? "t" : hr < 14 ? "s" : hr < 17 ? "n" : hr < 20 ? "v" : "c");
  var H = L.filter(function(x){ return x.k === ohHour; })[0] || L.filter(function(x){ return x.k === auto; })[0];
  function say(sp, t){ return '<p class="bv-t">' + (sp ? '<span class="bv-sp">' + esc(tr(sp)) + (sp === "Thrice" ? ":" : ".") + '</span> ' : "") + esc(t) + '</p>'; }
  var h = tabs + head(d, null, "", null) + '<div class="st-view lh-hour" role="radiogroup" aria-label="' + esc(tr("Hour")) + '">' + L.map(function(x){ return '<button type="button" role="radio" data-ohh="' + x.k + '" aria-checked="' + (x === H) + '">' + esc(tr(x.name)) + '</button>'; }).join("") + '</div>';
  if(arm){
    h += '<p class="of-day">' + esc(tr("The Armenian Hours")) + ' · ' + esc(tr(H.title)) + '</p>' + rub("The daily prayer of the Armenian Apostolic Church, from its Book of Hours (Zhamagirk), in the oldest manuscripts. The three day hours are given here; the night office, Matins, Prime, Vespers and the hours of Peace and of Rest are not.") + '<p class="of-s"><i>' + esc(H.about) + '</i></p>';
    H.s.forEach(function(sec){
      h += part(sec[0], sec[1].map(function(it){
        if(it[0] === "r") return rub(it[1]);
        if(it[0] === "t") return say(it[1], it[2]);
        if(it[0] === "ps") return '<h4>' + esc(it[1].replace(/^Psalm/, tr("Psalm"))) + ' <small>' + esc(it[2]) + '</small></h4>' + slot("ohPs" + (n++), it[1]);
        if(it[0] === "lit") return OH.lit.map(function(x){ return say(x[1], x[2]); }).join("");
        return "";
      }).join(""));
    });
    h += '<p class="vs-cite">' + esc(OH.armSrc) + '</p>';
  } else {
    h += '<p class="of-day">' + esc(tr("The Agpeya")) + ' · ' + esc(tr(H.name)) + '</p>' + '<p class="of-s">' + esc(tr(H.time)) + '. ' + esc(tr(H.theme)) + '</p>' +
      '<p class="of-note">' + esc(tr("The Coptic Book of Hours. Its own prayers are not given here, for want of a public-domain English translation; the psalms and the Gospel of each hour are, from your Bible edition.")) + '</p>' + rub(OH.agOrder);
    h += part("The beginning", rub("The Lord’s Prayer and the Prayer of Thanksgiving, then:") + '<h4>' + esc(tr("Psalm")) + ' 50 <small>Psalm 51</small></h4>' + slot("ohPs" + (n++), "Psalm 51"));
    h += part("The psalms of the hour", rub("The Agpeya numbers the psalms as the Greek Septuagint; your Bible may number them one higher.") + H.ps.map(function(p){ return '<h4>' + esc(tr("Psalm")) + ' ' + p[0] + ' <small>' + esc(p[1]) + '</small></h4>' + slot("ohPs" + (n++), p[1]); }).join(""));
    h += part("The Gospel", '<h4>' + esc(H.gospel) + '</h4>' + slot("ohG", H.gospel));
    h += '<p class="vs-cite">' + esc(OH.agSrc) + '</p>';
  }
  mount.innerHTML = h; fill();
}

function render(){
  var k0 = kind || nowKind();
  if(k0 === "ah" || k0 === "ag") return renderOH(cur || new Date(), '<div class="st-view of-kind" role="radiogroup" aria-label="' + esc(tr("Office")) + '">' + KINDS.map(function(q){ return '<button type="button" role="radio" data-ofk="' + q[0] + '" aria-checked="' + (q[0] === k0) + '">' + esc(tr(q[1])) + '</button>'; }).join("") + '</div>', k0);
  if(k0 === "rh"){ var dR = cur || new Date(); return renderRH(dR, '<div class="st-view of-kind" role="radiogroup" aria-label="' + esc(tr("Office")) + '">' + KINDS.map(function(q){ return '<button type="button" role="radio" data-ofk="' + q[0] + '" aria-checked="' + (q[0] === k0) + '">' + esc(tr(q[1])) + '</button>'; }).join("") + '</div>'); }
  if(k0 === "bv" || k0 === "rc"){ var dB = cur || new Date(), tB = '<div class="st-view of-kind" role="radiogroup" aria-label="' + esc(tr("Office")) + '">' + KINDS.map(function(q){ return '<button type="button" role="radio" data-ofk="' + q[0] + '" aria-checked="' + (q[0] === k0) + '">' + esc(tr(q[1])) + '</button>'; }).join("") + '</div>'; return k0 === "bv" ? renderBV(dB, tB) : renderRC(dB, tB); }
  if(!OFF || !LECT){ mount.innerHTML = '<div class="bib-load"><span></span><span></span><span></span></div>';
    load("bible/office.js", function(){ return !!OFF; }, function(ok){ if(!ok){ mount.innerHTML = '<p class="vs-none">' + esc(tr("The office could not be loaded. It needs the app’s Bible files; try again when you are online.")) + '</p>'; return; }
      if(root.HCCBible && HCCBible.lect) HCCBible.lect(function(L){ LECT = L; if(L) render(); else mount.innerHTML = '<p class="vs-none">' + esc(tr("The lectionary could not be loaded.")) + '</p>'; }); });
    return; }
  var d = cur || new Date(), k = kind || nowKind(), E = OFF.ep, C = OFF.collects, o = lookup(d, LECT), cf = collectFor(d, C), w = where(d), dn = Math.floor(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 864e5);
  var x = o.hit || {}, holy = cf.holy && o.holy ? o.holy : null;
  var tabs = '<div class="st-view of-kind" role="radiogroup" aria-label="' + esc(tr("Office")) + '">' + KINDS.map(function(q){ return '<button type="button" role="radio" data-ofk="' + q[0] + '" aria-checked="' + (q[0] === k) + '">' + esc(tr(q[1])) + '</button>'; }).join("") + '</div>';
  if(k === "mp" && OFF.mp) return renderMP(d, tabs, o, cf, x, holy, dn);
  if(k === "cp" && OFF.cp) return renderCP(d, tabs, dn);
  var ps = holy && holy.psalms && holy.psalms.evening ? holy.psalms.evening : (x.psalms && x.psalms.evening) || [];
  var L = holy ? (holy.lessons && (holy.lessons.evening || holy.lessons)) : (x.lessons && (x.lessons.evening || x.lessons)) || {};
  var title = holy ? holy.title : x.title || "", alle = inLent(d) ? "" : " " + tr("Alleluia."), sent = E.sentences[dn % E.sentences.length];
  var h = tabs + head(d, o, title, cf);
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
  var oh = e.target.closest("[data-ohh]"); if(oh){ ohHour = oh.dataset.ohh; render(); var g0 = mount.querySelector('[data-ohh="' + ohHour + '"]'); if(g0) g0.focus(); return; }
  var hb = e.target.closest("[data-lhh]"); if(hb){ lhHour = hb.dataset.lhh; render(); var g = mount.querySelector('[data-lhh="' + lhHour + '"]'); if(g) g.focus(); return; }
  var kb = e.target.closest("[data-ofk]"); if(kb){ kind = kb.dataset.ofk; try{ history.replaceState(null, "", "#ref-office~" + kind); }catch(err){} render(); var f = mount.querySelector('[data-ofk="' + kind + '"]'); if(f) f.focus(); return; }
  var b = e.target.closest("[data-ofd]");
  if(b){ var n = +b.dataset.ofd; cur = n === 0 ? null : addD(cur || new Date(), n); render(); return; }
  var g = e.target.closest("[data-ofgo]"); if(g){ e.preventDefault(); var p = g.dataset.ofgo.split("~"); HCCBible.go(null, p[0], +p[1], +p[2] || 0); }
});
mount.addEventListener("change", function(e){ if(e.target.id === "ofDate" && e.target.value){ var p = e.target.value.split("-"); cur = new Date(+p[0], p[1] - 1, +p[2]); render(); } });
function route(){ if(/^#ref-office(~|$)/.test(location.hash)){ var m = location.hash.match(/~(\d{4})-(\d\d)-(\d\d)/), q = location.hash.match(/~(mp|ep|cp|rh|rc|bv|ah|ag)\b/); if(m) cur = new Date(+m[1], m[2] - 1, +m[3]); if(q) kind = q[1]; render(); } }
root.addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 60);
})(typeof window !== "undefined" ? window : this);
