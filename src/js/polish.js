(function(){
"use strict";
/* Polish (December 2026): the hubs dressed like a modern daily-prayer app (after Hallow and Ascension: their patterns,
   not their look). Only adds markup around what the hubs already draw; css/polish.css does the rest.
   - Today: the greeting comes first, above the story's hero.
   - Pray: its shortcuts become picture tiles.
   - Library: the Series gets a row of season covers; each group gets a cover picture; rows become grouped lists.
   - Phones: the search field folds into a button in the top bar until it is used.
   The pictures are the app's own (site/img, credited in Visual sources); they are decorative here (alt=""). */
var U = window.HCCUtil || {}, $ = U.$ || function(s, r){ return (r || document).querySelector(s); }, $$ = U.$$ || function(s, r){ return [].slice.call((r || document).querySelectorAll(s)); };
var esc = U.esc || function(s){ return String(s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); };
var IMG = window.__IMG__ || {}, EP = window.__EP__ || {}, SE = window.__SEASONS__ || [];
function T(x){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(x) : x; }
function src(k){ return IMG[k] && IMG[k].src || ""; }
function art(k, cls){ var s = src(k); return s ? '<img class="' + (cls || "pl-art") + '" src="' + esc(s) + '" alt="" loading="lazy" decoding="async">' : ""; }
window.HCCPolishArt = src;

/* ---------- Today: greeting first ---------- */
function hello(){
  var home = document.getElementById("home"), bb = home && $(".billboard", home); if(!bb) return;
  var h = $(".pl-hello", home);
  if(!h){ h = document.createElement("header"); h.className = "pl-hello"; bb.parentNode.insertBefore(h, bb); }
  var d = new Date(), hr = d.getHours();
  /* the resume chip sat on top of every hero slide; give it its own row under the hero */
  var r = document.getElementById("bbResume"); if(r && r.parentNode !== bb.parentNode) bb.parentNode.insertBefore(r, bb.nextSibling);
  h.innerHTML = '<p>' + esc(d.toLocaleDateString(undefined, {weekday: "long", day: "numeric", month: "long"})) + '</p><h2>' + esc(T(hr < 5 ? "Good night" : hr < 12 ? "Good morning" : hr < 18 ? "Good afternoon" : "Good evening")) + '</h2>';
}

/* ---------- Pray: picture tiles ---------- */
var PRAYART = {"ref-office": "i1be427aa1", "ref-rule": "ic9bdfaaf4", "ref-counter": "i4a3aaf7ef", "ref-examen": "i9f7647333", "ref-calendar": "i6b5c73800", "ref-otd": "i4ad462670"};
function prayTiles(){
  var nav = $("#prayers .pr-more"); if(!nav || nav.dataset.pl) return; nav.dataset.pl = "1"; nav.classList.add("pl-tiles");
  $$("a", nav).forEach(function(a){ var k = PRAYART[(a.getAttribute("href") || "").slice(1)]; a.innerHTML = art(k) + '<span>' + a.innerHTML + '</span>'; });
}

/* ---------- Library: covers and season row ---------- */
var LIBART = {"Who?": "i1acc8a938", "When?": "ib10328d5d", "Where?": "m359608290", "What do the churches teach?": "i1db3819e1",
  "Read the sources": "iea78a9984", "Worship and art": "i5114db7cc", "Bible companions": "id20767e6e"};
function libCovers(){
  var lib = document.getElementById("library"); if(!lib || !lib.classList.contains("active")) return;
  $$(".ed21-lsec", lib).forEach(function(s){
    if(s.dataset.pl) return; var h = $("h3", s); if(!h) return; s.dataset.pl = "1";
    var k = LIBART[h.dataset.en || h.textContent.trim()];
    if(!k){ for(var name in LIBART) if(T(name) === h.textContent.trim()) k = LIBART[name]; }
    if(k){ s.classList.add("pl-cover"); h.insertAdjacentHTML("beforebegin", '<div class="pl-ban">' + art(k) + '</div>'); }
    if($('a[href="#series"]', s)) seasons(s);
  });
}
function seasons(s){
  if($(".pl-rail", s) || !SE.length) return;
  var rail = document.createElement("div"); rail.className = "pl-rail"; rail.setAttribute("role", "list");
  rail.innerHTML = SE.map(function(x){
    var e = (x.e || []).map(function(id){ return EP[id]; }).filter(function(e){ return e && e.i && src(e.i); })[0];
    return '<a role="listitem" class="pl-season" href="#' + esc(x.id) + '">' + (e ? art(e.i) : "") + '<small>' + esc(x.l || "") + '</small><b>' + esc((window.HCCL10N && HCCL10N.season ? HCCL10N.season(x.id) : "") || x.t) + '</b></a>';
  }).join("");
  var h = $("h3", s); h.insertAdjacentElement("afterend", rail);
}

/* ---------- phones: search folds into a button ---------- */
function search(){
  var q = document.getElementById("q"); if(!q || q.dataset.pl) return; q.dataset.pl = "1";
  q.addEventListener("focus", function(){ document.body.classList.add("search-on"); });
}

function run(){ hello(); prayTiles(); libCovers(); search(); }
run(); setTimeout(run, 400); setTimeout(run, 1500);
addEventListener("hashchange", function(){ setTimeout(run, 120); setTimeout(run, 700); });
})();
