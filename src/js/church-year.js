/* The church year in the reader's tradition (roadmap P1-06): the season, the fast, and a short explanation of each,
   shown on Today. Runs in the page (window.HCCChurchYear) and in node (tests/unit/church-year.test.js).

   Traditions with their own rules here:
     western    Catholic, Anglican, Protestant (and "not chosen"): Western Easter; Advent, Christmas, Lent, Easter season.
     maronite   Western Easter; Great Lent from Ash Monday (the Monday seven weeks before Easter).
     byzantine  Orthodox (Byzantine rite): Orthodox Pascha; the Nativity Fast, Triodion, Great Lent, Pentecostarion,
                the Apostles' and Dormition fasts, Wednesdays and Fridays, and the fast-free weeks. Fixed feasts are
                given on the Revised Julian ("new") calendar, with the Julian dates noted.
     coptic     Orthodox Pascha; Jonah's fast, the 55-day Great Lent, the Apostles', Virgin Mary's and Nativity fasts.
   Ethiopian, Armenian and Syriac readers get the season by their Easter, and are told that their church's fasting
   rules are not included yet, rather than being given rules that are not theirs. */
(function(root){
"use strict";
function westernEaster(y){ var a = y % 19, b = Math.floor(y / 100), c = y % 100, d = Math.floor(b / 4), e = b % 4, f = Math.floor((b + 8) / 25), g = Math.floor((b - f + 1) / 3),
  h = (19 * a + b - d - g + 15) % 30, i = Math.floor(c / 4), k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7, m = Math.floor((a + 11 * h + 22 * l) / 451), mo = Math.floor((h + l - 7 * m + 114) / 31), da = ((h + l - 7 * m + 114) % 31) + 1;
  return new Date(y, mo - 1, da); }
function orthodoxEaster(y){ var a = y % 4, b = y % 7, c = y % 19, d = (19 * c + 15) % 30, e = (2 * a + 4 * b - d + 34) % 7, mo = Math.floor((d + e + 114) / 31), da = ((d + e + 114) % 31) + 1;
  var j = new Date(y, mo - 1, da); j.setDate(j.getDate() + (Math.floor(y / 100) - Math.floor(y / 400) - 2)); return j; }   /* Julian date to Gregorian */
function day0(d){ return new Date(d.getFullYear(), d.getMonth(), d.getDate()); }
function add(d, n){ var x = day0(d); x.setDate(x.getDate() + n); return x; }
function diff(a, b){ return Math.round((day0(a) - day0(b)) / 864e5); }
function md(d){ return (d.getMonth() + 1) * 100 + d.getDate(); }
function adventSunday(y){ var xmas = new Date(y, 11, 25), back = xmas.getDay() || 7; return add(xmas, -back - 21); }
function inMD(d, from, to){ var x = md(d); return from <= to ? x >= from && x <= to : x >= from || x <= to; }

var FAMILY = {catholic: "western", anglican: "western", protestant: "western", exploring: "western", "": "western",
  maronite: "maronite", orthodox: "byzantine", coptic: "coptic", ethiopian: "oriental", armenian: "oriental", syriac: "oriental"};

/* explanations, in plain words */
var EX = {
  advent: "Advent is the four weeks of preparation before Christmas: for the coming of Christ at Bethlehem and at the end of time. The Western year begins here.",
  christmas: "Christmas is a season, not a day: the twelve days from the Nativity to the eve of the Epiphany.",
  epiphany: "After the Epiphany (6 January) the Western churches read of Christ made known: the Magi, his baptism and his first signs.",
  ordinary: "The longest part of the Western year, between the great seasons, when the Sunday readings follow the public life and teaching of Jesus in order.",
  lent: "Lent is the forty days of fasting, prayer and almsgiving before Easter, following Christ's forty days in the wilderness. In the West it begins on Ash Wednesday.",
  holyweek: "Holy Week runs from Palm Sunday, Christ's entry into Jerusalem, through the Last Supper and the crucifixion to the vigil of the resurrection.",
  easter: "The fifty days from Easter to Pentecost are kept as one feast of the resurrection, ending with the coming of the Holy Spirit.",
  maroLent: "Maronites begin Great Lent on Ash Monday, two days before the Latin Ash Wednesday, and keep it for seven weeks before Easter.",
  nativityFast: "The Nativity Fast prepares for Christmas for forty days, as Advent does in the West: abstaining from meat and dairy, with fish allowed on many days.",
  triodion: "The Triodion is the run of Sundays that prepares for Great Lent: the Publican and the Pharisee, the Prodigal Son, the Last Judgement (Meatfare) and Forgiveness Sunday (Cheesefare).",
  cheesefare: "Cheesefare week is the last week before Great Lent: meat is already set aside, while dairy, eggs and fish are still eaten.",
  greatLent: "Great Lent begins on Clean Monday and lasts forty days before Lazarus Saturday and Holy Week. The traditional fast sets aside meat, dairy, eggs and fish, with wine and oil allowed on weekends.",
  holyweekE: "Holy and Great Week, from Palm Sunday to Holy Saturday, follows Christ's last days in Jerusalem; the strictest fast of the year, kept as each person's strength allows.",
  pentecostarion: "The Pentecostarion is the paschal season from Pascha to the Sunday of All Saints, a week after Pentecost. Bright Week, the first, is free of fasting.",
  apostles: "The Apostles' Fast runs from the Monday after All Saints to the feast of Saints Peter and Paul on 29 June; its length depends on the date of Pascha.",
  dormition: "The Dormition Fast, 1 to 14 August, prepares for the feast of the falling asleep of the Mother of God on 15 August.",
  afterPentecostE: "Outside the great fasts, Orthodox Christians traditionally fast on Wednesdays and Fridays: Wednesday for the betrayal of Christ, Friday for the crucifixion.",
  wedfri: "Wednesday and Friday are fast days for Orthodox Christians through most of the year.",
  fastFree: "This is a fast-free week: no fasting even on Wednesday and Friday.",
  copticLent: "The Coptic Great Lent lasts fifty-five days: a week of preparation, the forty days of Christ's fast, and Holy Week (Pascha Week). The fast is vegan, and many keep it until a set hour each day.",
  jonah: "The Fast of Nineveh (Jonah's Fast) is three days, two weeks before Great Lent, recalling the repentance of Nineveh at Jonah's preaching.",
  copticApostles: "The Apostles' Fast runs from the day after Pentecost to the feast of Saints Peter and Paul on 12 July (5 Abib).",
  copticVirgin: "The Fast of the Virgin Mary, 7 to 21 August, prepares for the feast of her Assumption on 22 August (16 Mesori).",
  copticNativity: "The Coptic Nativity Fast lasts forty-three days, from 25 November to the eve of Christmas on 7 January (29 Kiahk).",
  copticFifty: "The fifty days from Pascha to Pentecost are a time of joy with no fasting, not even on Wednesday and Friday.",
  orientalNote: "Your church's own fasting rules are not included yet, so only the season is shown, reckoned from its date of Easter."
};

/* season and fasts for date d (a Date) in tradition t (the Settings value: catholic, orthodox, coptic…) */
function on(d, t){
  d = day0(d || new Date());
  var fam = FAMILY[t || ""] || "western", y = d.getFullYear();
  var eastern = fam === "byzantine" || fam === "coptic" || t === "ethiopian" || t === "syriac";
  var E = eastern ? orthodoxEaster(y) : westernEaster(y), n = diff(d, E), out = {family: fam, easter: E, season: "", key: "", fast: "", fastKey: "", note: ""};
  function S(name, key){ out.season = name; out.key = key; }
  function F(name, key){ out.fast = name; out.fastKey = key; }

  if(fam === "western" || fam === "maronite" || fam === "oriental"){
    var A = adventSunday(y), lentStart = fam === "maronite" ? -48 : -46;
    if(d >= A && md(d) <= 1224) S("Advent", "advent");
    else if(md(d) >= 1225 || md(d) <= 105) S("Christmas", "christmas");
    else if(n >= -7 && n < 0) S("Holy Week", "holyweek");
    else if(n >= lentStart && n < -7) S(fam === "maronite" ? "Great Lent" : "Lent", fam === "maronite" ? "maroLent" : "lent");
    else if(n >= 0 && n <= 49) S(n === 49 ? "Pentecost" : "Easter season", "easter");
    else if(n < lentStart) S(t === "catholic" ? "Ordinary Time" : "After the Epiphany", t === "catholic" ? "ordinary" : "epiphany");
    else S(t === "catholic" ? "Ordinary Time" : "After Pentecost", "ordinary");
    if(t === "catholic"){
      if(n === -46 || n === -2) F("Fast and abstinence", "lent");
      else if(n > -46 && n < -2 && d.getDay() === 5) F("Abstinence from meat", "lent");
    }
    if(fam === "oriental") out.note = EX.orientalNote;
    return fill(out);
  }

  if(fam === "byzantine"){
    var x = md(d), allSaints = add(E, 56), petrPaul = new Date(y, 5, 29);
    if(n >= 1 && n <= 6){ S("Bright Week", "pentecostarion"); F("Fast-free", "fastFree"); }
    else if(n === 0) S("Pascha", "pentecostarion");
    else if(n > 6 && n <= 56){ S(n === 49 ? "Pentecost" : "Pentecostarion", "pentecostarion"); if(n >= 50 && n <= 56) F("Fast-free week", "fastFree"); }
    else if(n >= -7 && n < 0) { S(n === -8 ? "Lazarus Saturday" : "Holy Week", "holyweekE"); F("Strict fast", "holyweekE"); }
    else if(n === -8) S("Lazarus Saturday", "greatLent");
    else if(n >= -48 && n < -8){ S("Great Lent", "greatLent"); F("Lenten fast", "greatLent"); }
    else if(n >= -55 && n < -48){ S("Cheesefare week", "cheesefare"); F("No meat", "cheesefare"); }
    else if(n >= -70 && n < -55){ S("Triodion", "triodion"); if(n >= -69 && n <= -63) F("Fast-free week", "fastFree"); }
    else if(d > allSaints && d < petrPaul){ S("Apostles' Fast", "apostles"); F("Apostles' Fast", "apostles"); }
    else if(inMD(d, 801, 814)){ S("Dormition Fast", "dormition"); F("Dormition Fast", "dormition"); }
    else if(inMD(d, 1115, 1224)){ S("Nativity Fast", "nativityFast"); F("Nativity Fast", "nativityFast"); out.note = "On the Julian (old) calendar the Nativity Fast runs from 28 November to 6 January."; }
    else if(inMD(d, 1225, 104)){ S("Christmastide", "christmas"); F("Fast-free", "fastFree"); }
    else S(n > 56 ? "After Pentecost" : "Season of Theophany", "afterPentecostE");
    if(!out.fast && (d.getDay() === 3 || d.getDay() === 5) && md(d) !== 106) F("Wednesday and Friday fast", "wedfri");
    if(md(d) === 105) F("Strict fast (eve of Theophany)", "wedfri");
    return fill(out);
  }

  /* Coptic */
  var cx = md(d), pent = add(E, 49), apEnd = new Date(y, 6, 11);
  if(n >= -7 && n < 0){ S("Pascha Week", "copticLent"); F("Great Lent (Pascha Week)", "copticLent"); }
  else if(n >= -55 && n < -7){ S("Great Lent", "copticLent"); F("Great Lent", "copticLent"); }
  else if(n >= -69 && n <= -67){ S("Fast of Nineveh", "jonah"); F("Fast of Nineveh", "jonah"); }
  else if(n >= 0 && n <= 49){ S(n === 49 ? "Pentecost" : "The Holy Fifty Days", "copticFifty"); F("No fasting", "copticFifty"); }
  else if(d > pent && d <= apEnd){ S("Apostles' Fast", "copticApostles"); F("Apostles' Fast", "copticApostles"); }
  else if(inMD(d, 807, 821)){ S("Fast of the Virgin Mary", "copticVirgin"); F("Fast of the Virgin Mary", "copticVirgin"); }
  else if(inMD(d, 1125, 106)){ S("Nativity Fast", "copticNativity"); F("Nativity Fast", "copticNativity"); }
  else S("The year", "");
  if(!out.fast && (d.getDay() === 3 || d.getDay() === 5)) F("Wednesday and Friday fast", "wedfri");
  return fill(out);
}
function fill(o){ o.seasonText = EX[o.key] || ""; o.fastText = o.fastKey && o.fastKey !== o.key ? EX[o.fastKey] || "" : ""; return o; }

/* The liturgical colour (P1-07, the --season token): the common Western sequence (Roman Catholic and Anglican) for
   Western and Maronite readers: violet in Advent and Lent, white from Christmas to the Epiphany, on Maundy Thursday and through Eastertide,
   red on Palm Sunday, Good Friday and Pentecost, green in the rest of the year. Churches vary (blue in Advent, red
   through Holy Week, rose on two Sundays), and Eastern churches have no fixed sequence, so for them it is "". */
function colour(d, t){
  var fam = FAMILY[t || ""] || "western"; if(fam !== "western" && fam !== "maronite") return "";
  d = day0(d); var y = d.getFullYear(), a1 = adventSunday(y), E = westernEaster(y), n = diff(d, E), m = md(d);
  if(d >= a1 && m <= 1224) return "violet";
  if(m >= 1225 || m <= 106) return "white";
  if(n === -7 || n === -2 || n === 49) return "red";
  if(n === -3) return "white";                                   /* Maundy Thursday */
  if(n >= -46 && n < 0) return "violet";
  if(n >= 0 && n < 49) return "white";
  return "green";
}
var API = {on: on, colour: colour, westernEaster: westernEaster, orthodoxEaster: orthodoxEaster, adventSunday: adventSunday, family: function(t){ return FAMILY[t || ""] || "western"; }};
if(typeof module === "object" && module.exports){ module.exports = API; return; }
root.HCCChurchYear = API;

/* ---------- on Today ---------- */
var doc = root.document; if(!doc) return;
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function trad(){ try{ return JSON.parse(localStorage.getItem("hcc.trad") || '""') || ""; }catch(e){ return ""; } }
function tr(s){ return root.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
var NAMES = {western: "", maronite: "Maronite", byzantine: "Orthodox", coptic: "Coptic"};
function card(){
  var t = trad(), o = on(new Date(), t), who = NAMES[o.family] || (t ? t.charAt(0).toUpperCase() + t.slice(1) : "");
  var col = t ? colour(new Date(), t) : "";
  var h = '<p class="shelf-h">' + esc(tr("The church year")) + (who ? ' · ' + esc(tr(who)) : "") + '</p><h3>' + esc(tr(o.season)) + '</h3>' +
    (col ? '<p class="cy-col"><span class="badge badge-season"><i aria-hidden="true"></i>' + esc(tr("Liturgical colour")) + ': ' + esc(tr(col.charAt(0).toUpperCase() + col.slice(1))) + '</span></p>' : "");
  if(o.fast) h += '<p class="cy-fast"><b>' + esc(tr(o.fast)) + '</b></p>';
  var ex = [o.seasonText, o.fastText, o.note].filter(Boolean);
  if(ex.length) h += '<details class="cy-ex"><summary>' + esc(tr("Explain")) + '</summary>' + ex.map(function(x){ return '<p>' + esc(tr(x)) + '</p>'; }).join("") + '<p><a href="#ref-calendar">' + esc(tr("The calendar")) + '</a>' + (o.family !== "coptic" ? ' · <a href="#ref-easter">' + esc(tr("Why Easter dates differ")) + '</a>' : "") + '</p></details>';
  if(!t) h += '<p class="cy-set"><a href="#ref-settings">' + esc(tr("Choose your tradition")) + '</a> ' + esc(tr("to see its seasons and fasts.")) + '</p>';
  return h;
}
function mount(){
  var sh = doc.querySelector("#home .shelves"); if(!sh) return;
  var b = sh.querySelector(".cy-card");
  if(!b){ b = doc.createElement("section"); b.className = "cy-card"; b.setAttribute("aria-label", tr("The church year")); sh.insertBefore(b, sh.firstChild); }
  b.innerHTML = card();
}
/* the --season token follows the reader's tradition; off when no tradition is chosen (css/today.css) */
function season(){ var t = trad(), c = t ? colour(new Date(), t) : ""; if(c) doc.documentElement.setAttribute("data-season", c); else doc.documentElement.removeAttribute("data-season"); }
season(); root.addEventListener("hcc:trad", season);
mount(); setTimeout(mount, 500); setTimeout(mount, 1500);
root.addEventListener("hcc:trad", mount);
root.addEventListener("hashchange", function(){ if(/^#(home|today)?$/.test(location.hash)) setTimeout(mount, 60); });
})(typeof window !== "undefined" ? window : this);
