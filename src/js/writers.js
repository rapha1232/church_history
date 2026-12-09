(function(){
"use strict";
/* The Church Fathers (#ref-writers, #ref-writers~<writer>): data/FATHERS.json, built by tools/fathers_index.py from the
   Fathers' commentary on the Bible (bible/fath/), the people directory and the early Christian texts library. */
var A = document.getElementById("ref-writers"), F = window.__FATHERS__; if(!A || !F) return;
var $ = function(s, r){ return (r || document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
var M = $("#wrMount", A), W = F.writers, BY = {}, P = (window.__X__ || {}).people || {}, IMG = window.__IMG__ || {}, EP = window.__EP__ || {};
W.forEach(function(w){ BY[w.id] = w; });
var ERAS = [[0, 199, "The first two centuries"], [200, 299, "The third century"], [300, 399, "The fourth century"], [400, 499, "The fifth century"], [500, 9998, "Later writers, and the medieval catena"], [9999, 99999, "Undated"]];
var DC = {TOB: "Tobit", JDT: "Judith", WIS: "Wisdom", SIR: "Sirach", BAR: "Baruch", "1MA": "1 Maccabees", "2MA": "2 Maccabees", SUS: "Susanna", BEL: "Bel and the Dragon"};
function bk(b){ if(DC[b]) return DC[b]; var X = window.HCCBibleX; try{ var n = X ? X.shortName(X.st.ed || "kjv", b) : b; return n && n !== b ? n : b; }catch(e){ return b; } }
function dates(w){ return w.d[0] ? (w.d[1] === "w" ? "wrote " : "") + w.d[0] : ""; }
function num(n){ return n.toLocaleString("en"); }
/* the page's own wording in the reader's language (js/strings-more.js); names, titles and counts are filled in after */
function tr(en, o){ var x = window.HCCSettings && HCCSettings.t ? HCCSettings.t(en) : en; return x.replace(/\{(\w+)\}/g, function(m, k){ return o && o[k] != null ? o[k] : m; }); }

function list(){
  var h = '<p class="wr-how">'+esc(tr("Counts are the excerpts gathered for the Bible reader’s “Fathers on a passage”, from public-domain translations. Writers known mostly through Thomas Aquinas’ {ca} (a chain of quotations on the Gospels) are included with it.")).replace("{ca}", "<i>Catena Aurea</i>")+'</p>';
  var T = window.HCCL10nPeople;
  ERAS.forEach(function(e){
    var ws = W.filter(function(w){ return w.y >= e[0] && w.y <= e[1]; }); if(!ws.length) return;
    h += '<section class="wr-era"><h3 class="ed21-h">'+esc(tr(e[2]))+'</h3><ul class="ed21-rows">' + ws.map(function(w){
      var p = w.p && P[w.p], t = p && T && T.get(w.p), lg = t ? ' lang="'+t.lang+'"'+(t.lang === "ar" ? ' dir="rtl"' : '') : '';
      return '<li><a href="#ref-writers~'+w.id+'"'+lg+'><b>'+esc(t ? t.name : w.n)+'</b><span>'+esc((t ? t.d : p ? p.d : dates(w))+' · '+tr("{n} excerpts on the Bible", {n: num(w.c)})+(w.tx ? ' · '+tr(w.tx.length === 1 ? "a work to read in full" : "works to read in full") : ""))+'</span></a></li>';
    }).join("") + '</ul></section>';
  });
  M.innerHTML = h;
}

function bars(w){
  var max = Math.max.apply(null, w.bk.map(function(x){ return x[1]; })), top = w.bk.slice().sort(function(a, b){ return b[1] - a[1]; }).slice(0, 12);
  top.sort(function(a, b){ return F.books.indexOf(a[0]) - F.books.indexOf(b[0]); });
  return '<ul class="wr-bars">' + top.map(function(x){ return '<li><button type="button" data-wrgo="'+esc(x[0])+'~1" title="'+esc(tr("Open {b} 1 with {w}", {b: bk(x[0]), w: w.n}))+'"><span class="wr-b">'+esc(bk(x[0]))+'</span><span class="wr-bar"><i style="width:'+Math.max(2, Math.round(x[1] / max * 100))+'%"></i></span><span class="wr-c">'+num(x[1])+'</span></button></li>'; }).join("") + '</ul>' +
    (w.bk.length > 12 ? '<p class="wr-note">'+esc(tr("And {n} other books: {list}.", {n: w.bk.length - 12, list: w.bk.filter(function(x){ return top.indexOf(x) < 0; }).map(function(x){ return bk(x[0]); }).join(", ")}))+'</p>' : "");
}
function show(id){
  var w = BY[id]; if(!w){ list(); return; }
  var p = w.p && P[w.p], im = p && p.img && IMG[p.img];
  var T = window.HCCL10nPeople, t = p && T && T.get(w.p), lg = t ? ' lang="'+t.lang+'"'+(t.lang === "ar" ? ' dir="rtl"' : '') : '';   /* the person in the reader's language (js/l10n.js) */
  var h = '<a class="st-back" href="#ref-writers">'+esc(tr("← All writers"))+'</a><header class="wr-head">' + (im ? '<button type="button" class="wr-ph" data-img="'+esc(p.img)+'" aria-label="'+esc(im.t)+'"><img src="'+esc(im.src)+'" alt="" decoding="async"></button>' : "") +
    '<div><h3 class="wr-title"'+lg+'>'+esc(t ? t.name : p ? p.name : w.n)+'</h3><p class="wr-d"'+lg+'>'+esc(t ? t.d : p ? p.d : dates(w))+'</p>' + (p ? '<p'+lg+'>'+esc(t ? t.sum : p.sum)+'</p><p class="wr-acts"><button type="button" class="btn-sm" data-person="'+esc(w.p)+'">'+esc(tr("Who they learned from and taught"))+'</button>'+(p.link ? '<a class="btn-sm" href="#'+esc(p.link)+'">'+esc(tr("Read: {t}", {t: (window.HCCL10N && HCCL10N.ep(p.link) || [])[0] || (EP[p.link] ? EP[p.link].t : tr("the episode"))}))+'</a>' : "")+'</p>' : "") + '</div></header>';
  if(w.tx) h += '<section class="gd-sec"><h4>'+esc(tr("Read in full"))+'</h4><ul class="ed21-rows" id="wrTx">' + w.tx.map(function(t){ return '<li><a href="#ref-fathers~'+esc(t)+'"><b>'+esc(t)+'</b></a></li>'; }).join("") + '</ul></section>';
  h += '<section class="gd-sec"><h4>'+esc(tr("On the Bible"))+'</h4><p>'+esc(tr(w.bk.length === 1 ? "{n} excerpts on 1 book. Choose a book or a chapter to read them in the Bible, with {w} selected." : "{n} excerpts on {b} books. Choose a book or a chapter to read them in the Bible, with {w} selected.", {n: num(w.c), b: w.bk.length, w: t ? t.name : w.n}))+'</p>' + bars(w) +
    '<h5 class="wr-h5">'+esc(tr("The chapters {w} comments on most", {w: t ? t.name : w.n}))+'</h5><p class="wr-chs">' + w.ch.map(function(c){ return '<button type="button" class="chip" data-wrgo="'+esc(c[0])+'~'+c[1]+'">'+esc(bk(c[0]))+' '+c[1]+' <span>'+c[2]+'</span></button>'; }).join("") + '</p>' +
    '<h5 class="wr-h5">'+esc(tr("Most quoted works"))+'</h5><ol class="wr-wk">' + w.wk.map(function(x){ return '<li>'+esc(x[0])+' <span>'+num(x[1])+'</span></li>'; }).join("") + '</ol></section>';
  M.innerHTML = h;
  /* the titles of their works in the texts library */
  if(w.tx && window.HCCTexts) HCCTexts.catalog(function(cat){
    var ul = $("#wrTx", M); if(!ul) return; var by = {}, seen = {}; cat.forEach(function(c){ by[c.id] = c; });
    ul.innerHTML = w.tx.map(function(t){ var c = by[t]; if(!c) return ""; if(c.set){ if(seen[c.set]) return ""; seen[c.set] = 1; return '<li><a href="#ref-fathers~'+esc(t)+'"><b>'+esc(c.set)+'</b><span>'+esc(c.date)+' · '+w.tx.filter(function(x){ return by[x] && by[x].set === c.set; }).length+' '+esc(tr("books · trans. {tr}", {tr: c.tr}))+'</span></a></li>'; }
      return '<li><a href="#ref-fathers~'+esc(t)+'"><b>'+esc(c.title)+'</b><span>'+esc(c.date)+' · '+esc(tr("trans. {tr}", {tr: c.tr}))+'</span></a></li>'; }).join("");
  });
}
A.addEventListener("click", function(e){
  var b = e.target.closest("[data-wrgo]"); if(!b) return;
  var q = b.dataset.wrgo.split("~"), w = BY[(decodeURIComponent(location.hash).split("~")[1] || "")], X = window.HCCBibleX;
  if(!X || !w) return;
  X.st.fq = bk(q[0]) + " " + q[1]; X.st.fa = w.n; X.save(); X.tool("fathers");
});
function route(){
  if(location.hash.indexOf("#ref-writers") !== 0) return;
  var k = decodeURIComponent(location.hash.slice(1)).split("~")[1];
  if(k && BY[k]){ show(k); window.scrollTo(0, 0); } else list();
}
addEventListener("hashchange", function(){ setTimeout(route, 20); }); setTimeout(route, 60);
addEventListener("hcc:l10n", function(){ if(location.hash.indexOf("#ref-writers") !== 0) return; var k = decodeURIComponent(location.hash.slice(1)).split("~")[1]; if(k && BY[k]) show(k); else list(); });   /* names and wording in the reader's language */   /* the writer's name in the reader's language */
/* the people directory and the texts can link here: HCCWriters.of("p-augustine-of-hippo") → "augustine-of-hippo" */
window.HCCWriters = {of: function(pid){ for(var i = 0; i < W.length; i++) if(W[i].p === pid) return W[i].id; return null; }};
})();
