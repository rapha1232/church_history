/* Today (the home page, #home or #today): the reader's day first, then the story.
   docs/product-audit/11-information-architecture.md §2 orders Today as:
     greeting and date → Continue → Today in the Church (season, feast, fast, readings) → Pray now →
     From the history (verse, on this day, quote) → shortcuts → the Series shelves → about this edition.
   The blocks are made by several scripts at different times; css/today.css puts them in that order (flex order on
   phones, grid order on wide screens). This script shows the one-time t("What moved") note (P1-08). */
(function(){
"use strict";
var U = HCCUtil, get = U.get, put = U.put;

/* one-time note for readers who knew the old tabs */
function whatMoved(){
  if(get("hcc.ia2", false)) return;
  if(!get("hcc.onb", false)){ put("hcc.ia2", true); return; }   /* new readers never saw the old tabs */
  put("hcc.ia2", true);
  if(!window.HCCToast) return;
  var t = function(x){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(x) : x; };
  HCCToast(t("The tabs have changed: Today, Bible, Pray, Library and You."), {action: t("What moved"), ms: 9000, run: function(){
    if(window.HCCAsk) HCCAsk({title: t("What moved"), text: t("Every page is still here, at the same address."), list: [
      t("Home is now Today: your day first, then the story."),
      t("The Series is the first shelf of Library."),
      t("Prayers have their own tab, Pray, with the calendar."),
      t("Studies, the notebook, plans, bookmarks and Settings are under You.")
    ], ok: t("Got it"), cancel: false}, function(){});
  }});
}
setTimeout(whatMoved, 1500);

/* Today's path (December 2026, after Hallow's "Daily"): three steps for the day, in order: the readings, the prayer
   for this hour, and the Church's history on this day. Each is ticked once opened; the ticks are for today only
   (hcc.path = {d: date, done: [...]}) and start again tomorrow. No streaks, as with The Church in a Year.
   Every step opens something already on Today, through the same functions its own card uses. */
var $ = U.$, esc = U.esc;
function T(x){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(x) : x; }
function today(){ return new Date().toDateString(); }
function done(){ var s = get("hcc.path", null); return s && s.d === today() && Array.isArray(s.done) ? s.done : []; }
function tick(k){ var d = done(); if(d.indexOf(k) < 0) d.push(k); put("hcc.path", {d: today(), done: d}); draw(); }
function steps(){
  var sh = $("#home .shelves"), out = [];
  out.push({k: "read", img: "i5fc7c1b9f", kind: T("Read"), title: T("Today’s readings"), sub: T("The lectionary of your tradition"),
    go: function(){ if(window.HCCReadings) HCCReadings.open(null); else location.hash = "bible"; }});
  var pr = window.HCCPrayers && HCCPrayers.now ? HCCPrayers.now() : null;
  if(pr) out.push({k: "pray", img: "ieb3fe8e66", kind: T("Pray"), title: pr.t, sub: T("A prayer for this hour"), go: function(){ HCCPrayers.open(pr.id); }});
  var a = sh && sh.querySelector('.otd a[href^="#"]:not([href="#ref-otd"])'), li = a && a.closest("li");
  var ep = a && (window.__EP__ || {})[a.getAttribute("href").slice(1)];
  out.push({k: "hist", img: ep && ep.i || "i4ad462670", kind: T("Remember"), title: li ? (li.querySelector("span") || li).textContent.replace(/[→\s]+$/, "").replace(/\s+/g, " ").trim() : T("On this day"), sub: T("On this day in the Church"),
    go: function(){ location.hash = a ? a.getAttribute("href").slice(1) : "ref-otd"; }});
  return out;
}
var box = null, list = [];
function draw(){
  var sh = $("#home .shelves"); if(!sh) return;
  if(!box){ box = document.createElement("section"); box.className = "tp-card"; box.setAttribute("aria-labelledby", "tpH");
    box.addEventListener("click", function(e){ var b = e.target.closest("[data-tp]"); if(!b) return; var st = list[+b.dataset.tp]; if(!st) return; tick(st.k); st.go(); }); }
  if(box.parentNode !== sh) sh.insertBefore(box, sh.firstChild);
  list = steps(); var d = done(), n = list.filter(function(x){ return d.indexOf(x.k) >= 0; }).length;
  box.innerHTML = '<div class="tp-h"><h3 id="tpH">' + esc(T("Today’s path")) + '</h3><span class="tp-n">' + (n === list.length ? esc(T("Done for today")) + ' ✓' : n + ' / ' + list.length) + '</span></div><ol class="tp-list">' +
    list.map(function(x, i){ var ok = d.indexOf(x.k) >= 0;
      return '<li><button type="button" class="tp-step' + (ok ? ' tp-ok' : '') + '" data-tp="' + i + '"><span class="tp-dot" aria-hidden="true">' + (window.HCCPolishArt && HCCPolishArt(x.img) ? '<img src="' + esc(HCCPolishArt(x.img)) + '" alt="" loading="lazy">' : '') + '<i>' + (ok ? '✓' : i + 1) + '</i></span><span class="tp-t"><small>' + esc(x.kind) + (ok ? ' · ' + esc(T("done")) : '') + '</small><b>' + esc(x.title) + '</b><span>' + esc(x.sub) + '</span></span></button></li>'; }).join("") + '</ol>';
}
/* the other cards are drawn at different moments, so draw again as they arrive */
setTimeout(draw, 700); setTimeout(draw, 2000);
addEventListener("hashchange", function(){ if(/^#(home|today)?$/.test(location.hash)) setTimeout(draw, 300); });
})();
