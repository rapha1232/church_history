(function(){
"use strict";
/* Content in the reader's language (built by tools/l10n.py into site/l10n/<lang>.js, loaded only when needed):
   - the glossary page and the glossary pop-ups in the episodes show the term and definition in that language;
   - the myths page shows each claim, verdict and explanation in that language;
   - every episode opens with its title and summary in that language, and the season pages' episode cards use them;
   - every season and part page opens with its title and introduction in that language.
   - an episode translated whole (tools/l10n_ep.py, site/l10n/ep/<lang>/<id>.js) shows every paragraph in that language;
     the others stay in English, and the summary says so. Switching back to English restores everything. */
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
/* a whole episode in the reader's language: [note under the summary, the button that shows the English, its label when
   the English is shown, "Bible:"] */
var EPW = {
  es: ["Este episodio se ha traducido del inglés con ayuda de IA. Las citas bíblicas son de una Biblia de dominio público; las demás citas son traducción nuestra: pulse «EN» para ver el original en inglés.", "EN", "Volver a la traducción", "Biblia:", "Esta página se ha traducido del inglés con ayuda de IA."],
  pt: ["Este episódio foi traduzido do inglês com ajuda de IA. As citações bíblicas são de uma Bíblia em domínio público; as outras citações são tradução nossa: toque em «EN» para ver o original em inglês.", "EN", "Voltar à tradução", "Bíblia:", "Esta página foi traduzida do inglês com ajuda de IA."],
  fr: ["Cet épisode a été traduit de l’anglais avec l’aide de l’IA. Les citations bibliques viennent d’une Bible du domaine public ; les autres citations sont notre traduction : touchez « EN » pour voir l’original anglais.", "EN", "Revenir à la traduction", "Bible :", "Cette page a été traduite de l’anglais avec l’aide de l’IA."],
  ar: ["تُرجمت هذه الحلقة من الإنجليزية بمساعدة الذكاء الاصطناعي. الاقتباسات من الكتاب المقدس مأخوذة من ترجمة في الملك العام؛ أما الاقتباسات الأخرى فهي من ترجمتنا: اضغط «EN» لترى الأصل الإنجليزي.", "EN", "العودة إلى الترجمة", "الكتاب المقدس:", "تُرجمت هذه الصفحة من الإنجليزية بمساعدة الذكاء الاصطناعي."]
};
function lang(){ return window.HCCSettings && HCCSettings.lang ? HCCSettings.lang() : "en"; }
/* hcc:l10n tells pages drawn by script (places) that the reader's language data is ready, or gone, so they can redraw */
function told(){ try{ dispatchEvent(new Event("hcc:l10n")); }catch(e){} }
window.__L10N = function(d){ loaded[d.lang] = d; if(d.lang === want){ L = d; apply(); told(); } };
function load(){
  want = lang();
  if(!HAS[want]){ var had = !!L; L = null; clear(); if(had) told(); return; }
  if(loaded[want]){ L = loaded[want]; apply(); told(); return; }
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
  votd: function(){ return L && L.votd || null; },   /* the verses of the day in the language's public-domain Bible: {ed, v: [[reference, text]]} */
  prayers: function(){ return L && L.prx || {}; },   /* our translations of the prayers: {id: [title, source, note, text]} */
  quotes: function(){ return L && L.qx || []; },   /* our translations of the quotes of the day, in their order: [text, author, work, chapter] or 0 */
  saints: function(){ return L && L.sx || null; },   /* our translations of the calendar's names and notes: {English: translation} */
  places: function(){ return L && L.plx || null; },   /* our translations of the places page: {English: translation} */
  councils: function(){ return L && L.cox || null; },   /* our translations of the councils (data/X3.json): {English: translation} */
  words: function(){ return L ? EPW[L.lang] : null; },   /* [note, "EN", "Back to the translation", "Bible:", page note] */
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

/* ---------- the people directory: each card's dates and role, its summary, and the relation labels and names ---------- */
var REL = {
  es: {"Learned from": "Aprendió de", "Taught": "Enseñó a", "Succeeded": "Sucedió a", "Succeeded by": "Le sucedió", "In conflict with": "En conflicto con", "Read more": "Leer más", "Life & times →": "Vida y época →", "Life & times": "Vida y época"},
  pt: {"Learned from": "Aprendeu com", "Taught": "Ensinou", "Succeeded": "Sucedeu a", "Succeeded by": "Sucedido por", "In conflict with": "Em conflito com", "Read more": "Ler mais", "Life & times →": "Vida e época →", "Life & times": "Vida e época"},
  fr: {"Learned from": "Maîtres :", "Taught": "A enseigné à", "Succeeded": "A succédé à", "Succeeded by": "A eu pour successeur", "In conflict with": "En conflit avec", "Read more": "Lire la suite", "Life & times →": "Vie et époque →", "Life & times": "Vie et époque"},
  ar: {"Learned from": "تتلمذ على", "Taught": "علّم", "Succeeded": "خلف", "Succeeded by": "خلفه", "In conflict with": "في خلاف مع", "Read more": "اقرأ المزيد", "Life & times →": "الحياة والعصر ←", "Life & times": "الحياة والعصر"}
};
function swap(el, html, on, lang){
  if(!el) return;
  if(!ORIG.has(el)) ORIG.set(el, el.innerHTML);
  el.innerHTML = on ? html : ORIG.get(el);
  if(on){ el.setAttribute("lang", lang); if(lang === "ar") el.setAttribute("dir", "rtl"); else el.removeAttribute("dir"); }
  else { el.removeAttribute("lang"); el.removeAttribute("dir"); }
}
/* for other scripts that show a person (the life-and-times sheet): the translation, or null in English */
window.HCCL10nPeople = {
  get: function(id){ var t = L && L.pe && L.pe[id]; return t ? {name: t[0], d: t[1], sum: t[2], lang: L.lang} : null; },
  word: function(en){ return L && REL[L.lang] && REL[L.lang][en] || en; },
  day: function(en){ return L && L.otd && L.otd[en] || en; },   /* an on-this-day event, in the reader's language */
  lang: function(){ return L && L.pe ? L.lang : ""; }
};
/* the cards translated so far: going back to English touches only these, and leaves no mark on the page
   (tests/lazy_pages.js compares the English page built with and without lazy pages) */
var PDONE = [], PTXT = typeof WeakMap === "function" ? new WeakMap() : null;
function penglish(el){ return PTXT && PTXT.has(el) ? PTXT.get(el) : el.textContent; }
function ptext(el, text, on){
  if(!el || !PTXT) return;
  if(on){ if(!PTXT.has(el)) PTXT.set(el, el.textContent); el.textContent = text; }
  else if(PTXT.has(el)) el.textContent = PTXT.get(el);
}
function peoplePage(on){
  var pe = on && L && L.pe, lang = on && L ? L.lang : "en";
  if(on && !pe) return;
  var cards = on ? $$("#ref-people .person") : PDONE.splice(0);
  cards.forEach(function(c){
    var t = pe && pe[c.id], body = $(".pbody", c); if(!body) return;
    if(on && !t) return;
    if(on && PDONE.indexOf(c) < 0) PDONE.push(c);
    var d = $(":scope > .d", body), sm = d && d.nextElementSibling, go = sm && $("a.go", sm);
    swap(d, t ? esc(t[1]) : "", !!t, lang);
    if(sm){ var a = go ? go.outerHTML : ""; swap(sm, t ? esc(t[2]) + " " + a : "", !!t, lang); go = $("a.go", sm); if(go) go.setAttribute("aria-label", t ? REL[lang]["Read more"] : "Read more"); }
    var lb = $(".lifebtn", body); if(lb) ptext(lb, on ? REL[lang][penglish(lb)] || penglish(lb) : "", on);
    $$(".prels > span", body).forEach(function(r){
      var i = $("i", r); if(!i) return;
      ptext(i, on ? REL[lang][penglish(i)] || penglish(i) : "", on);
      $$(".prel", r).forEach(function(b){ var u = pe && pe[b.dataset.person]; ptext(b, u ? u[0] : penglish(b), on); });
      Array.prototype.forEach.call(r.childNodes, function(n){ if(n.nodeType === 3 && /^[,،] $/.test(n.nodeValue)) n.nodeValue = lang === "ar" ? "، " : ", "; });
    });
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
  box.innerHTML = '<p class="l10n-k">' + esc(WORDS[L.lang][0]) + '</p><h3>' + esc(t[0]) + '</h3><p>' + esc(t[1]) + '</p><p class="l10n-note">' + esc(a.dataset.l10n === L.lang ? EPW[L.lang][0] : WORDS[L.lang][1]) + '</p>';
}
/* ---------- whole episodes (tools/l10n_ep.py): the same blocks, in document order, as the build picks ---------- */
var EPL = {}, EPWAIT = {}, BLK = "p, h3, h4, li, figcaption, dt, dd", NOT = ".coldopen, .cast, .strip, .notes, .quick, .upnext, .l10n-sum, .dv-further, .l10n-skip";
/* a page marked data-l10n-cells also has its table cells translated, as blocks of their own (tools/l10n_ep.py) */
function blocks(a){ var k = a.hasAttribute("data-l10n-cells") ? BLK + ", th, td, caption, summary" : BLK; if(a.hasAttribute("data-l10n-heads")) k += ", h1, h2"; return $$(k, a).filter(function(b){ return !b.closest(NOT) && !(b.parentElement && b.parentElement.closest(k)); }); }
window.__L10NEP = function(d){ var k = d.lang + "/" + d.id; EPL[k] = d; (EPWAIT[k] || []).forEach(function(f){ f(d); }); EPWAIT[k] = []; };
function epLoad(lang, id, cb){
  var k = lang + "/" + id; if(EPL[k]) return cb(EPL[k]); (EPWAIT[k] = EPWAIT[k] || []).push(cb); if(EPWAIT[k].length > 1) return;
  var s = document.createElement("script"); s.src = "l10n/ep/" + lang + "/" + id + ".js"; s.async = true; s.onerror = function(){ s.remove(); EPWAIT[k] = []; }; document.head.appendChild(s);
}
function whole(a){
  if(!L.epx || L.epx.indexOf(a.id) < 0 || a.dataset.l10n === L.lang) return;
  var lang = L.lang;
  epLoad(lang, a.id, function(d){
    if(!L || L.lang !== lang || !a.isConnected) return;
    var B = blocks(a); if(B.length !== d.n) return;            /* the page has changed under the translation: leave it in English */
    B.forEach(function(b, i){
      if(d.b[i] === "") return;   /* an empty block, such as a count the page fills in itself */
      if(!ORIG.has(b)) ORIG.set(b, b.innerHTML);
      var en = '<button type="button" class="l10n-en" data-l10nen="' + i + '" aria-pressed="false" lang="en">' + EPW[lang][1] + '</button>';
      b.innerHTML = d.b[i] + (d.q.indexOf(i) >= 0 ? " " + en : "") + bibNote(d, i, lang);
      b.setAttribute("lang", lang); if(lang === "ar") b.setAttribute("dir", "rtl"); else b.removeAttribute("dir");
    });
    var h2 = d.t && a.querySelector(":scope > h2");   /* a reference page's title, where its file gives one */
    if(h2){ if(!ORIG.has(h2)) ORIG.set(h2, h2.innerHTML); h2.innerHTML = d.t; h2.setAttribute("lang", lang); if(lang === "ar") h2.setAttribute("dir", "rtl"); else h2.removeAttribute("dir"); }
    a.dataset.l10n = lang;
    var note = $(":scope > .l10n-sum .l10n-note", a);
    if(!note && !a.dataset.ep){   /* a reference page translated whole: say so at the top, as an episode does */
      var box = document.createElement("aside"); box.className = "l10n-sum"; box.setAttribute("lang", lang); if(lang === "ar") box.setAttribute("dir", "rtl");
      box.innerHTML = '<p class="l10n-note"></p>'; note = box.firstChild;
      var hero = a.querySelector(":scope > .coldopen, :scope > header, :scope > h2"); if(hero) hero.insertAdjacentElement("afterend", box); else a.insertBefore(box, a.firstChild);
    }
    if(note) note.textContent = EPW[lang][a.dataset.ep ? 0 : 4];
  });
}
function bibNote(d, i, lang){ return d.bib[i] ? ' <small class="l10n-bib">' + esc(EPW[lang][3] + " " + d.bib[i]) + '</small>' : ""; }   /* which public-domain Bible the quotation is from */
function unwhole(){
  $$("article[data-l10n]").forEach(function(a){
    blocks(a).concat($$(":scope > h2", a)).forEach(function(b){ if(ORIG.has(b)){ b.innerHTML = ORIG.get(b); b.removeAttribute("lang"); b.removeAttribute("dir"); } });
    delete a.dataset.l10n;
  });
}
document.addEventListener("click", function(e){
  var t = e.target.closest("[data-l10nen]"); if(!t) return;
  var b = t.parentElement, a = b.closest("article"), d = L && a && EPL[L.lang + "/" + a.id], i = +t.dataset.l10nen; if(!d) return;
  var on = t.getAttribute("aria-pressed") !== "true";
  b.innerHTML = (on ? ORIG.get(b) : d.b[i]) + ' <button type="button" class="l10n-en" data-l10nen="' + i + '" aria-pressed="' + on + '" lang="' + (on ? L.lang : "en") + '">' + (on ? esc(EPW[L.lang][2]) : "EN") + '</button>' + (on ? "" : bibNote(d, i, L.lang));
  b.setAttribute("lang", on ? "en" : L.lang); if(L.lang === "ar" && !on) b.setAttribute("dir", "rtl"); else b.removeAttribute("dir");
  var f = $("[data-l10nen]", b); if(f) f.focus();
});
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
    if(tt && ORIG){ if(!ORIG.has(tt)) ORIG.set(tt, tt.textContent); tt.textContent = t ? t[0] : ORIG.get(tt); if(t) tt.setAttribute("lang", L.lang); else tt.removeAttribute("lang"); }   /* the title itself, in the reader's language */
  });
}
/* ---------- the home page's parts drawn from the seasons (its prose is translated whole, content/l10n/ep/<lang>/home.txt):
   the billboard, its index, the season posters and the volume rail take each season's translated title and introduction;
   dates and labels come from the interface's dictionary (js/strings-more.js) ---------- */
function tr(en, o){ var x = window.HCCSettings && HCCSettings.t ? HCCSettings.t(en) : en; return x.replace(/\{(\w+)\}/g, function(m, k){ return o && o[k] != null ? o[k] : m; }); }
function put(el, text, on, html){
  if(!el || !ORIG) return;
  if(!ORIG.has(el)) ORIG.set(el, el.innerHTML);
  if(on && text != null){ if(html) el.innerHTML = text; else el.textContent = text; el.setAttribute("lang", L.lang); }
  else { el.innerHTML = ORIG.get(el); el.removeAttribute("lang"); }
}
function en0(el){ return ORIG && ORIG.has(el) ? ORIG.get(el) : el.innerHTML; }   /* the English, as first drawn */
function kick(en){   /* "Season 3", "Part IV", "Volume II" */
  var m = /^(Season|Part|Volume) (\w+)$/.exec(en); return m ? tr(m[1] + " {n}", {n: m[2]}) : tr(en);
}
function meta(en){   /* "c. 100–313 · 11 episodes" */
  return en.split(" · ").map(function(x){ var m = /^(\d+) episodes?$/.exec(x); return m ? tr("{n} episodes", {n: m[1]}) : tr(x); }).join(" · ");
}
function homePage(on){
  var h = $("#home"); if(!h || !ORIG) return;
  var se = on && L && L.se;
  var br = $(".bb-brand > span", h); if(br) put(br, on ? tr(en0(br)) : null, on);   /* the tagline; the app's name stays */
  $$(".bb-s", h).forEach(function(sl){
    var a = $('a[href^="#vol-"]', sl), t = se && a && se[a.getAttribute("href").slice(1)];
    $$(".co-kick span", sl).forEach(function(x){ put(x, on ? kick(en0(x)) : null, on); });
    var ti = $(".co-title", sl); if(ti) put(ti, t ? t[0].split(" ").map(function(w, i){ return '<span class="w"><span style="--i:' + i + '">' + esc(w) + '</span></span>'; }).join(" ") : null, !!t, true);
    var sy = $(".co-syn", sl);
    if(sy){ var n = en0(sy).replace(/<[^>]+>/g, "").length, x = t ? t[1].replace(/<[^>]+>/g, "") : "";
      if(x.length > n){ x = x.slice(0, n); x = x.slice(0, x.lastIndexOf(" ")) + "…"; }   /* as long as the English, cut at a word */
      put(sy, t ? x : null, !!t); }
    var pl = $(".btn-play span", sl); if(pl) put(pl, on ? tr("Play {e}", {e: en0(pl).replace(/^Play /, "")}) : null, on);
  });
  $$(".bb-dots button", h).forEach(function(d){   /* the index beside the billboard (js/home-nav.js) */
    var sl = $$(".bb-s", h)[+d.dataset.k], a = sl && $('a[href^="#vol-"]', sl), t = se && a && se[a.getAttribute("href").slice(1)];
    put($(".hn-dl > span", d), t ? t[0] : null, !!t);
    var sm = $(".hn-dl small", d); if(sm) put(sm, on ? tr(en0(sm)) : null, on);
  });
  $$("a.poster[data-season]", h).forEach(function(p){
    var t = se && se[p.dataset.season];
    put($(".pt", p), t ? t[0] : null, !!t);
    var pk = $(".pk", p); if(pk) put(pk, on ? kick(en0(pk)) : null, on);
    var pm = $(".pm", p); if(pm) put(pm, on ? meta(en0(pm)) : null, on);
  });
  $$("a.era-card", h).forEach(function(c){
    var t = se && se[c.getAttribute("href").slice(1)], v = $(".ec > span", c);
    put($(".ec > b", c), t ? t[0] : null, !!t);
    if(v) put(v, on ? kick(en0(v)) : null, on);
  });
}
function apply(){
  if(!L) return;
  var a = $("main > article.active");
  if(a && a.id === "ref-glossary") glossaryPage();
  if(a && a.id === "ref-myths") myths();
  if(a && a.id === "ref-people"){ if(window.HCCPages && HCCPages.when) HCCPages.when("ref-people", function(){ if(L) peoplePage(true); }); else peoplePage(true); }
  if(a && a.dataset.ep) episode(a);
  if(a) whole(a);   /* only pages with a whole translation (L.epx): episodes, Part III/IV, and the prose reference pages */
  if(a && /^vol-/.test(a.id)) season(a);
  cards(true); homePage(true);
}
function clear(){ unwhole(); peoplePage(false); $$(".l10n-g, .l10n-m, .l10n-sum").forEach(function(x){ x.remove(); }); cards(false); homePage(false); }
addEventListener("hashchange", function(){ setTimeout(apply, 80); });
addEventListener("hcc:lang", function(){ clear(); load(); });
setTimeout(load, 400);
})();
