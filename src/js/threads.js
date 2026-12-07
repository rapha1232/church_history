/* Threads (roadmap P3-02, F-21), at #ref-threads in the Library: follow a person or a place through the whole history.
   Choose one, and every episode that names them is listed in the order of the series, with the paragraphs that
   mention them, so a life or a city can be read straight through. #ref-threads~<id> opens a thread directly.
   Which episodes: a person's "ep" list in data/X.json and a place's "ep" list in data/PLACES.json, both made at build
   time from the episode texts (tools/people.py, tools/places.py). The paragraphs are found here, in the episode text
   (lazy pages are read as text, without being drawn): the full name, or its most distinctive word. When no paragraph
   matches, the episode's own summary is shown and marked as such. */
(function(){
"use strict";
var $ = function(s,r){ return (r||document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
var X = (window.__X__ || {}).people || {}, PL = (window.__PLACES__ || {}).places || {}, EP = window.__EP__ || {}, ORDER = (window.__DATA__ || {}).order || [];
var art = document.getElementById("ref-threads"), mount = art && $("#thMount", art); if(!mount) return;
var POS = {}; ORDER.forEach(function(id, i){ POS[id] = i; });
function norm(s){ return String(s || "").toLowerCase().normalize("NFD").replace(/[̀-ͯ]/g, ""); }
/* every thread: people and places */
var ALL = Object.keys(X).map(function(id){ var p = X[id]; return {id: id, k: "p", n: p.name, d: p.d || "", s: p.sum || "", ep: p.ep || [], b: p.b}; })
  .concat(Object.keys(PL).map(function(id){ var p = PL[id]; return {id: "pl-" + id, pid: id, k: "pl", n: p.n, d: "Place", s: (p.t && p.t[0] && p.t[0][0]) || "", ep: (p.ep || []).map(function(e){ return e[0]; })}; }))
  .filter(function(x){ return x.ep.length; });
var BY = {}; ALL.forEach(function(x){ BY[x.id] = x; });
var STOP = {of: 1, the: 1, st: 1, "st.": 1, saint: 1, pope: 1, the_: 1, i: 1, ii: 1, iii: 1, iv: 1, v: 1, vi: 1, vii: 1, the__: 1, and: 1, de: 1, von: 1, van: 1, da: 1, la: 1, le: 1, al: 1, ibn: 1, bar: 1};
/* the words that find a name in a paragraph: the full name, and its most distinctive word */
function words(x){
  var n = x.n.replace(/\s*\(.*?\)\s*/g, " ").trim(), out = [n], parts = n.split(/[\s,]+/).filter(function(w){ return w && !STOP[w.toLowerCase()] && !/^[IVX]+$/.test(w); });
  /* never a first name alone ("Gregory", "John" would find the wrong people): the place after "of" (Gregory of Nyssa ->
     Nyssa), else the surname (Martin Luther -> Luther); a single name is the name itself */
  if(/ of /.test(n)) out.push(n.split(" of ").pop().trim());
  else if(parts.length) out.push(parts[parts.length - 1]);
  return out.filter(function(w, i, a){ return w.length > 3 && a.indexOf(w) === i; });
}
function pageHtml(id){ var a = document.getElementById(id); if(!a) return ""; var s = a.querySelector(':scope > script[type="text/x-page"]'); return s ? s.textContent : a.innerHTML; }
function paras(html){
  /* the narrative only: no notes section, citations, footnote markers or evidence buttons */
  var cutAt = html.search(/<section class="notes/); if(cutAt >= 0) html = html.slice(0, cutAt);   /* notes, sources and the verification register close every episode */
  html = html.replace(/<(cite|sup|button)\b[\s\S]*?<\/\1>/gi, "");
  var out = [], re = /<(p|li|figcaption|dd|td)\b[^>]*>([\s\S]*?)<\/\1>/gi, m;
  while((m = re.exec(html))){ var t = m[2].replace(/<[^>]+>/g, " ").replace(/&nbsp;/g, " ").replace(/&amp;/g, "&").replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, '"').replace(/&#x27;|&#39;/g, "'").replace(/\s+([,.;:])/g, "$1").replace(/\s+/g, " ").trim(); if(t.length > 40) out.push(t); }
  /* a list item holding a quotation also matches the quotation's paragraph: keep the larger one */
  return out.filter(function(t){ return !out.some(function(o){ return o !== t && o.length > t.length && o.indexOf(t) >= 0; }); });
}
function rx(w){ return new RegExp("\\b" + w.replace(/[.*+?^${}()|[\]\\]/g, "\\$&") + "\\b", "i"); }
/* up to two paragraphs that name the thread, tried with the full name first */
function found(x, ep){
  var P = paras(pageHtml(ep)), W = words(x);
  for(var i = 0; i < W.length; i++){ var r = rx(W[i]), hit = P.filter(function(t){ return r.test(t); }); if(hit.length) return {w: W[i], p: hit.slice(0, 2)}; }
  return null;
}
function cut(t, w){
  if(t.length <= 420) return t;
  var i = Math.max(0, t.search(rx(w)) - 150), s = t.slice(i, i + 420);
  return (i > 0 ? "…" + s.replace(/^\S*\s/, "") : s).replace(/\s\S*$/, "") + "…";
}
function mark(t, w){ return esc(t).replace(new RegExp("\\b(" + esc(w).replace(/[.*+?^${}()|[\]\\]/g, "\\$&") + ")\\b", "gi"), "<mark>$1</mark>"); }

/* Connections (F-61, the graph explorer): the people and places that share the most episodes with this thread, as a
   small graph around it and as a list. Only the episode lists already used for the thread; nothing is inferred. */
function links(x){
  var mine = {}; x.ep.forEach(function(e){ mine[e] = 1; });
  var L = ALL.filter(function(y){ return y !== x; }).map(function(y){ var n = 0; y.ep.forEach(function(e){ if(mine[e]) n++; }); return {y: y, n: n}; })
    .filter(function(o){ return o.n >= 2; }).sort(function(a, b){ return b.n - a.n || a.y.ep.length - b.y.ep.length || (a.y.n < b.y.n ? -1 : 1); });
  var P = L.filter(function(o){ return o.y.k === "p"; }).slice(0, 8), Q = L.filter(function(o){ return o.y.k === "pl"; }).slice(0, 4);
  return P.concat(Q).sort(function(a, b){ return b.n - a.n; });
}
function short(n){ n = n.replace(/\s*\(.*?\)\s*/g, " ").trim(); return n.length > 16 ? n.slice(0, 15).replace(/\s+\S*$/, "") + "…" : n; }
function graph(x, L){
  if(!L.length) return "";
  /* a tall ellipse, so that the names can sit outside it, beside their node, within the picture at phone width */
  var W = 640, H = 500, cx = W / 2, cy = H / 2, RX = 125, RY = 185, max = L[0].n, g = "";
  L.forEach(function(o, i){
    var a = -Math.PI / 2 + i * 2 * Math.PI / L.length, nx = cx + RX * Math.cos(a), ny = cy + RY * Math.sin(a);
    o.x = nx; o.yy = ny;
    g += '<line class="tg-e" x1="' + cx + '" y1="' + cy + '" x2="' + nx.toFixed(1) + '" y2="' + ny.toFixed(1) + '" stroke-width="' + (1 + 5 * o.n / max).toFixed(1) + '"/>';
  });
  L.forEach(function(o){
    var r = 7 + 7 * o.n / max, side = o.x > cx + 20 ? 1 : o.x < cx - 20 ? -1 : 0;
    var tx = side ? o.x + side * (r + 7) : o.x, ty = side ? o.yy + 7 : o.yy + (o.yy > cy ? r + 22 : -r - 9);
    g += '<a href="#ref-threads~' + esc(o.y.id) + '" class="tg-n tg-' + o.y.k + '"><title>' + esc(o.y.n + " · " + o.n + " episodes together") + '</title><circle cx="' + o.x.toFixed(1) + '" cy="' + o.yy.toFixed(1) + '" r="' + r.toFixed(1) + '"/>' +
      '<text x="' + tx.toFixed(1) + '" y="' + ty.toFixed(1) + '" text-anchor="' + (side > 0 ? "start" : side < 0 ? "end" : "middle") + '">' + esc(short(o.y.n)) + '</text></a>';
  });
  g += '<g class="tg-c tg-' + x.k + '"><circle cx="' + cx + '" cy="' + cy + '" r="22"/><text x="' + cx + '" y="' + (cy + 48) + '" text-anchor="middle">' + esc(short(x.n)) + '</text></g>';
  return '<figure class="th-g"><svg viewBox="0 0 ' + W + ' ' + H + '" role="group" aria-label="' + esc("Connections of " + x.n + ": the people and places that share the most episodes") + '">' + g + '</svg>' +
    '<figcaption>People (filled) and places (ringed) that appear in the most episodes with ' + esc(x.n) + '; the thicker the line, the more episodes they share. Tap one to follow it.</figcaption></figure>';
}

var cur = "";
function render(){
  var x = BY[cur];
  var h = '<label for="thQ" class="mm-l">Follow a person or a place</label><input type="search" id="thQ" autocomplete="off" placeholder="e.g. Athanasius, Alexandria, Luther" aria-controls="thList"><ul class="th-list" id="thList"></ul>';
  if(x){
    var eps = x.ep.filter(function(id){ return document.getElementById(id) && POS[id] != null; }).sort(function(a, b){ return POS[a] - POS[b]; });
    h += '<section class="th-th" aria-labelledby="thH"><p class="eyebrow">' + (x.k === "p" ? "Person" : "Place") + ' · ' + eps.length + ' episode' + (eps.length === 1 ? "" : "s") + '</p><h3 id="thH">' + esc(x.n) + '</h3>' +
      (x.k === "p" && x.d ? '<p class="th-d">' + esc(x.d) + '</p>' : "") + (x.s ? '<p class="th-s">' + esc(x.s) + '</p>' : "") +
      '<p class="th-more"><a href="' + (x.k === "p" ? "#ref-people~" + esc(x.id) : "#ref-places~" + esc(x.pid)) + '">' + (x.k === "p" ? "In the people directory" : "In the gazetteer") + '</a></p>' +
      (function(){ var L = links(x); return L.length ? '<details class="th-cx" open><summary>Connections</summary>' + graph(x, L) +
        '<ul class="th-cl">' + L.map(function(o){ return '<li><a href="#ref-threads~' + esc(o.y.id) + '">' + esc(o.y.n) + '</a> <span>' + (o.y.k === "p" ? "person" : "place") + ' · ' + o.n + ' episodes together</span></li>'; }).join("") + '</ul></details>' : ""; })() +
      '<ol class="th-tl">' + eps.map(function(id){
        var f = found(x, id), e = EP[id] || {}, a = document.getElementById(id);
        return '<li><p class="th-ep"><span>' + esc(e.g || "") + '</span> <a href="#' + esc(id) + '">' + esc(e.t || (a && a.dataset.title) || id) + '</a></p>' +
          (f ? f.p.map(function(t){ return '<p class="th-p">' + mark(cut(t, f.w), f.w) + '</p>'; }).join("") : (e.y ? '<p class="th-p th-sum"><span>Summary of the episode:</span> ' + esc(e.y) + '</p>' : "")) + '</li>';
      }).join("") + '</ol></section>';
  } else h += '<p class="mm-note">' + ALL.length + ' threads: the people of the history and the places on its maps. Choose one to read everything the history says about them, in order.</p>';
  mount.innerHTML = h; list("");
}
function list(q){
  var ul = $("#thList", mount); if(!ul) return;
  q = norm(q).trim();
  if(!q){ ul.innerHTML = ""; return; }
  var L = ALL.filter(function(x){ return norm(x.n).indexOf(q) >= 0; }).sort(function(a, b){ return (norm(a.n).indexOf(q) === 0 ? 0 : 1) - (norm(b.n).indexOf(q) === 0 ? 0 : 1) || b.ep.length - a.ep.length; }).slice(0, 12);
  ul.innerHTML = L.length ? L.map(function(x){ return '<li><a href="#ref-threads~' + esc(x.id) + '"><b>' + esc(x.n) + '</b><span>' + esc(x.k === "p" ? x.d : "Place") + ' · ' + x.ep.length + ' episode' + (x.ep.length === 1 ? "" : "s") + '</span></a></li>'; }).join("") : '<li class="mm-note">No person or place by that name.</li>';
}
mount.addEventListener("input", function(e){ if(e.target.id === "thQ") list(e.target.value); });
mount.addEventListener("keydown", function(e){ if(e.target.id === "thQ" && e.key === "Enter"){ var a = $("#thList a", mount); if(a){ e.preventDefault(); location.hash = a.getAttribute("href").slice(1); } } });
function route(){
  var h = decodeURIComponent(location.hash.slice(1)); if(h.split("~")[0] !== "ref-threads") return;
  var id = h.split("~")[1] || ""; if(id === cur && mount.innerHTML) return;
  cur = BY[id] ? id : ""; render();
  if(cur){ var t = $("#thH", mount); if(t) setTimeout(function(){ t.scrollIntoView({block: "start"}); scrollBy(0, -80); }, 50); }
}
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 80);
window.HCCThreads = {all: ALL, words: words, links: function(id){ return BY[id] ? links(BY[id]).map(function(o){ return [o.y.id, o.n]; }) : []; }};
})();
