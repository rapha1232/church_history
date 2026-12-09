/* The Church in a Year (roadmap P1-04): a 365-day path through the series, each day paired with a Bible chapter, a
   psalm and a prayer. Shown on Today and at the top of Reading plans.
   - Episodes: the 122 episodes in series order, spread evenly over the year (an episode spans about three days).
   - Bible: the New Testament (260 chapters) on days 1–260, then Genesis, Proverbs, Ruth, Jonah, Micah, Malachi,
     Habakkuk and Haggai (105 chapters) on days 261–365; a psalm every day, the Psalter about two and a half times.
   - Prayer: one prayer from the Pray tab for each day, in a fixed order.
   - No streak and no dates: "today" is the first day you have not marked read, so a missed day costs nothing.
   Progress is saved as hcc.year ({done: [day numbers]}) and so goes into backups with the other hcc.* keys. */
(function(){
"use strict";
var $ = function(s,r){ return (r||document).querySelector(s); };
function get(k,d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function put(k,v){ try{ localStorage.setItem(k, JSON.stringify(v)); }catch(e){} }
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
var D = window.__DATA__ || {}, EP = window.__EP__ || {};
var DAYS = 365, KEY = "hcc.year";

var BOOKS = [["MAT","Matthew",28],["MAR","Mark",16],["LUK","Luke",24],["JOH","John",21],["ACT","Acts",28],["ROM","Romans",16],["1CO","1 Corinthians",16],["2CO","2 Corinthians",13],
  ["GAL","Galatians",6],["EPH","Ephesians",6],["PHI","Philippians",4],["COL","Colossians",4],["1TH","1 Thessalonians",5],["2TH","2 Thessalonians",3],["1TI","1 Timothy",6],["2TI","2 Timothy",4],
  ["TIT","Titus",3],["PHM","Philemon",1],["HEB","Hebrews",13],["JAM","James",5],["1PE","1 Peter",5],["2PE","2 Peter",3],["1JO","1 John",5],["2JO","2 John",1],["3JO","3 John",1],["JUD","Jude",1],["REV","Revelation",22],
  ["GEN","Genesis",50],["PRO","Proverbs",31],["RUT","Ruth",4],["JON","Jonah",4],["MIC","Micah",7],["MAL","Malachi",4],["HAB","Habakkuk",3],["HAG","Haggai",2]];
var CH = []; BOOKS.forEach(function(b){ for(var c = 1; c <= b[2]; c++) CH.push([b[0], b[1], c]); });   /* 365 chapters */
var EPS = (D.order || []).filter(function(id){ return EP[id]; });
function prayers(){ var P = window.HCCPrayers; return P && P.list ? P.list.filter(function(p){ return p.x; }) : []; }

function day(n){
  var ch = CH[(n - 1) % CH.length], ps = ((n - 1) % 150) + 1, ep = EPS.length ? EPS[Math.min(EPS.length - 1, Math.floor((n - 1) * EPS.length / DAYS))] : null;
  var pr = prayers(), p = pr.length ? pr[(n - 1) * 7 % pr.length] : null;   /* step 7 so neighbouring days differ in kind */
  var first = !ep || n === 1 || day.epOf(n - 1) !== ep;
  return {n: n, ep: ep, epNew: first, ch: ch, ps: ps, pr: p};
}
day.epOf = function(n){ return EPS.length ? EPS[Math.min(EPS.length - 1, Math.floor((n - 1) * EPS.length / DAYS))] : null; };

function state(){ var s = get(KEY, null); if(!s || !Array.isArray(s.done)) s = {done: []}; s.done = s.done.filter(function(x){ return x >= 1 && x <= DAYS; }); return s; }
function current(s){ for(var i = 1; i <= DAYS; i++) if(s.done.indexOf(i) < 0) return i; return DAYS; }
var view = 0;   /* the day being looked at; 0 = the reader's current day */

function card(where){
  var s = state(), cur = current(s), n = view || cur, d = day(n), isDone = s.done.indexOf(n) >= 0, started = s.done.length > 0 || get(KEY, null);
  var e = d.ep ? EP[d.ep] : null;
  var h = '<p class="shelf-h">' + esc(t("The Church in a Year")) + ' · ' + esc(t("Day")) + ' ' + n + ' ' + esc(t("of")) + ' ' + DAYS + '</p>';
  if(!started && where === "today") h += '<p class="yr-intro">' + esc(t("A year through the whole story, one short episode at a time, with a Bible chapter, a psalm and a prayer each day. No streaks: skip a day and pick up where you left off.")) + '</p>';
  h += '<ul class="yr-items">' +
    (e ? '<li><span class="yr-k">' + esc(t(d.epNew ? "Episode" : "Episode, continued")) + '</span><span class="yr-v"><a href="#' + esc(d.ep) + '">' + esc((window.HCCL10N && HCCL10N.ep(d.ep) || [e.t])[0]) + '</a> <small>' + esc(e.g) + ' · ' + (e.m || 3) + ' min</small></span></li>' : "") +
    '<li><span class="yr-k">' + esc(t("Bible")) + '</span><span class="yr-v"><a href="#bible" data-yrb="' + d.ch[0] + '~' + d.ch[2] + '">' + esc(d.ch[1]) + ' ' + d.ch[2] + '</a> · <a href="#bible" data-yrb="PSA~' + d.ps + '">' + esc(t("Psalm")) + ' ' + d.ps + '</a></span></li>' +
    (d.pr ? '<li><span class="yr-k">' + esc(t("Prayer")) + '</span><span class="yr-v"><a href="#prayers" data-yrp="' + esc(d.pr.id) + '">' + esc(d.pr.t) + '</a></span></li>' : "") + '</ul>';
  h += '<div class="yr-act"><button type="button" class="btn-sm' + (isDone ? '' : ' pri') + '" data-yrdone="' + n + '" aria-pressed="' + isDone + '">' + esc(t(isDone ? "Read ✓" : started ? "Mark as read" : "Start: mark day 1 as read")) + '</button>' +
    '<span class="yr-nav"><button type="button" class="btn-sm" data-yrgo="-1" aria-label="' + esc(t("Previous day")) + '"' + (n <= 1 ? " disabled" : "") + '>‹</button>' +
    (view && view !== cur ? '<button type="button" class="btn-sm" data-yrgo="0">' + esc(t("Today")) + '</button>' : "") +
    '<button type="button" class="btn-sm" data-yrgo="1" aria-label="' + esc(t("Next day")) + '"' + (n >= DAYS ? " disabled" : "") + '>›</button></span></div>';
  h += '<p class="yr-prog"><span class="plan-p" style="--pp:' + Math.round(s.done.length / DAYS * 100) + '%"><i></i></span>' + s.done.length + ' ' + esc(t("of")) + ' ' + DAYS + ' ' + esc(t("days read")) + '</p>';
  return h;
}
function paint(){
  [].forEach.call(document.querySelectorAll(".yr-card"), function(b){ b.innerHTML = card(b.dataset.where); });
}
function mount(){
  var sh = $("#home .shelves");
  if(sh && !$(".yr-card", sh)){ var b = document.createElement("section"); b.className = "yr-card"; b.dataset.where = "today"; b.setAttribute("aria-label", t("The Church in a Year")); sh.appendChild(b); }
  var pl = $("#ref-plans #plans");
  if(pl && !$("#ref-plans .yr-card")){ var c = document.createElement("section"); c.className = "yr-card yr-big"; c.dataset.where = "plans"; c.setAttribute("aria-label", t("The Church in a Year")); pl.parentNode.insertBefore(c, pl); }
  paint();
}
addEventListener("hcc:lang", paint); addEventListener("hcc:l10n", paint);   /* labels and episode titles follow the language */
document.addEventListener("click", function(e){
  var b = e.target.closest("[data-yrb]");
  if(b){ e.preventDefault(); var p = b.dataset.yrb.split("~"); if(window.HCCBible && HCCBible.go) HCCBible.go(null, p[0], +p[1]); else location.hash = "bible"; return; }
  var pr = e.target.closest("[data-yrp]"); if(pr){ e.preventDefault(); if(window.HCCPrayers) HCCPrayers.open(pr.dataset.yrp); return; }
  var dn = e.target.closest("[data-yrdone]");
  if(dn){ var s = state(), n = +dn.dataset.yrdone, i = s.done.indexOf(n);
    if(i >= 0) s.done.splice(i, 1); else s.done.push(n);
    s.done.sort(function(a, b){ return a - b; }); put(KEY, s);
    if(i < 0 && (!view || view === n)) view = 0;   /* move on to the next unread day */
    paint(); if(window.HCCToast && i < 0) HCCToast(t("Day") + " " + n + " " + t("read")); return; }
  var g = e.target.closest("[data-yrgo]");
  if(g){ var cur = current(state()), d = +g.dataset.yrgo; view = d === 0 ? 0 : Math.max(1, Math.min(DAYS, (view || cur) + d)); if(view === cur) view = 0; paint(); }
});
mount(); setTimeout(mount, 400); setTimeout(mount, 1500);
addEventListener("hashchange", function(){ setTimeout(mount, 60); });
window.HCCYear = {day: day, days: DAYS, chapters: CH, state: state, current: function(){ return current(state()); }};
})();
