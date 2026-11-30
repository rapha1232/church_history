(function(){
"use strict";
/* Content in the reader's language (built by tools/l10n.py into site/l10n/<lang>.js, loaded only when needed):
   - the glossary page and the glossary pop-ups in the episodes show the term and definition in that language;
   - the myths page shows each claim, verdict and explanation in that language;
   - every episode opens with its title and summary in that language, and the season pages' episode cards use them;
   - every season and part page opens with its title and introduction in that language.
   The episodes themselves stay in English: the summary says so. Switching back to English restores everything. */
var $ = function(s,r){ return (r||document).querySelector(s); };
var $$ = function(s,r){ return Array.prototype.slice.call((r||document).querySelectorAll(s)); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
var HAS = {es: 1, pt: 1, fr: 1, ar: 1};
var L = null, want = "", loaded = {};
var WORDS = {
  es: ["Resumen", "El episodio sigue en inglés.", "En español", "Introducción", "Los episodios están en inglés; cada uno empieza con un resumen en español."],
  pt: ["Resumo", "O episódio continua em inglês.", "Em português", "Introdução", "Os episódios estão em inglês; cada um começa com um resumo em português."],
  fr: ["Résumé", "L’épisode se poursuit en anglais.", "En français", "Introduction", "Les épisodes sont en anglais ; chacun commence par un résumé en français."],
  ar: ["ملخّص", "تتابع الحلقة باللغة الإنجليزية.", "بالعربية", "مقدمة", "الحلقات باللغة الإنجليزية، وتبدأ كل حلقة بملخّص بالعربية."]
};
function lang(){ return window.HCCSettings && HCCSettings.lang ? HCCSettings.lang() : "en"; }
window.__L10N = function(d){ loaded[d.lang] = d; if(d.lang === want){ L = d; apply(); } };
function load(){
  want = lang();
  if(!HAS[want]){ L = null; clear(); return; }
  if(loaded[want]){ L = loaded[want]; apply(); return; }
  var s = document.createElement("script"); s.src = "l10n/" + want + ".js"; s.async = true;
  s.onerror = function(){ s.remove(); };
  document.head.appendChild(s);
}
function cap(s){ return s.charAt(0).toUpperCase() + s.slice(1); }
function dir(){ return L && L.lang === "ar" ? ' dir="rtl"' : ""; }

/* ---------- glossary page ---------- */
function glossaryPage(){
  $$("#ref-glossary .gterm").forEach(function(g){
    var dt = $("dt", g), key = dt ? dt.textContent.trim().toLowerCase() : "", t = L.glossary[key], box = $(".l10n-g", g);
    if(!t){ if(box) box.remove(); return; }
    if(!box){ box = document.createElement("dd"); box.className = "l10n-g"; g.appendChild(box); }
    box.setAttribute("lang", L.lang); if(L.lang === "ar") box.setAttribute("dir", "rtl"); else box.removeAttribute("dir");
    box.innerHTML = '<b>' + esc(cap(t[0])) + '</b> ' + t[1];
  });
}
/* the pop-up in the episodes: router.js asks for this */
window.HCCL10N = {
  gloss: function(key){ var t = L && L.glossary[String(key).toLowerCase()]; return t ? '<div class="l10n-pop" lang="' + L.lang + '"' + dir() + '><b>' + esc(cap(t[0])) + '</b> ' + t[1] + '</div>' : ""; },
  ep: function(id){ return L && L.ep[id] ? L.ep[id] : null; },
  lang: function(){ return L ? L.lang : "en"; }
};

/* ---------- myths ---------- */
function myths(){
  $$("#ref-myths .myth").forEach(function(m, i){
    var t = L.myths[i], box = $(".l10n-m", m);
    if(!t){ if(box) box.remove(); return; }
    if(!box){ box = document.createElement("div"); box.className = "l10n-m"; m.appendChild(box); }
    box.setAttribute("lang", L.lang); if(L.lang === "ar") box.setAttribute("dir", "rtl"); else box.removeAttribute("dir");
    box.innerHTML = '<p class="l10n-k">' + esc(WORDS[L.lang][2]) + '</p><h4>' + esc(t[0]) + '</h4><p class="l10n-v">' + esc(t[1]) + '</p><p>' + t[2] + '</p>';
  });
}

/* ---------- episodes ---------- */
function episode(a){
  var id = a.id, t = L.ep[id], box = a.querySelector(":scope > .l10n-sum");
  if(!t){ if(box) box.remove(); return; }
  if(!box){
    box = document.createElement("aside"); box.className = "l10n-sum";
    var hero = a.querySelector(":scope > .coldopen, :scope > header"); if(hero) hero.insertAdjacentElement("afterend", box); else a.insertBefore(box, a.firstChild);
  }
  box.setAttribute("lang", L.lang); if(L.lang === "ar") box.setAttribute("dir", "rtl"); else box.removeAttribute("dir");
  box.innerHTML = '<p class="l10n-k">' + esc(WORDS[L.lang][0]) + '</p><h3>' + esc(t[0]) + '</h3><p>' + esc(t[1]) + '</p><p class="l10n-note">' + esc(WORDS[L.lang][1]) + '</p>';
}
/* ---------- season and part pages: their title and introduction ---------- */
function season(a){
  var t = L.se && L.se[a.id], box = a.querySelector(":scope > .l10n-sum");
  if(!t){ if(box) box.remove(); return; }
  if(!box){
    box = document.createElement("aside"); box.className = "l10n-sum";
    var hero = a.querySelector(":scope > .coldopen, :scope > .season, :scope > header"); if(hero) hero.insertAdjacentElement("afterend", box); else a.insertBefore(box, a.firstChild);
  }
  box.setAttribute("lang", L.lang); if(L.lang === "ar") box.setAttribute("dir", "rtl"); else box.removeAttribute("dir");
  box.innerHTML = '<p class="l10n-k">' + esc(WORDS[L.lang][3]) + '</p><h3>' + esc(t[0]) + '</h3><p>' + esc(t[1]) + '</p><p class="l10n-note">' + esc(WORDS[L.lang][4]) + '</p>';
}
var ORIG = typeof WeakMap === "function" ? new WeakMap() : null;
function cards(on){
  $$("a.ep[data-epid]").forEach(function(c){
    var syn = $(".epsyn", c), tt = $(".eptitle", c), t = on && L.ep[c.dataset.epid];
    if(syn && ORIG){ if(!ORIG.has(syn)) ORIG.set(syn, syn.textContent); syn.textContent = t ? t[1] : ORIG.get(syn); if(t) syn.setAttribute("lang", L.lang); else syn.removeAttribute("lang"); }
    var sub = tt && $(".l10n-t", c);
    if(t && tt){ if(!sub){ sub = document.createElement("span"); sub.className = "l10n-t"; tt.insertAdjacentElement("afterend", sub); } sub.textContent = t[0]; sub.setAttribute("lang", L.lang); }
    else if(sub) sub.remove();
  });
}
function apply(){
  if(!L) return;
  var a = $("main > article.active");
  if(a && a.id === "ref-glossary") glossaryPage();
  if(a && a.id === "ref-myths") myths();
  if(a && a.dataset.ep) episode(a);
  if(a && /^vol-/.test(a.id)) season(a);
  cards(true);
}
function clear(){ $$(".l10n-g, .l10n-m, .l10n-sum").forEach(function(x){ x.remove(); }); cards(false); }
addEventListener("hashchange", function(){ setTimeout(apply, 80); });
addEventListener("hcc:lang", function(){ clear(); load(); });
setTimeout(load, 400);
})();
