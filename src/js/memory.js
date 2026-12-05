/* Learn by heart and recall (roadmap P2-08, F-40 and F-41), at #ref-memory in the You tab.
   - Learn by heart: Bible verses (from the reader's Bible bookmarks, or any reference typed in) and short prayers and the
     creed. Practise with the first letter of each word, with gaps to fill, or from memory, then say how well it went.
   - Recall: questions made from the app's own data, never written at run time: "When did this happen?" from the timeline
     (data/DATA.json timeline, each event belongs to an episode, which the answer links to) and "Which term is this?"
     from the glossary. Timeline questions come from the episodes the reader has opened (hcc.seen); with fewer than
     four, from the whole timeline.
   Both use one spaced-repetition schedule (SM-2, simplified, below). There are no streaks, scores or badges.
   Saved as hcc.memory ({items: [{id, k: "v", b, c, v, v2} | {id, k: "p", p: prayer id}, with the card fields]}) and
   hcc.recall ({c: {key: card}}); both go into backups with the other hcc.* keys.
   The schedule runs in node too (tests/unit/memory.test.js). */
(function(root){
"use strict";

/* ---------- the schedule: a card is {n: successful reviews in a row, i: interval in days, e: ease, d: day due} ---------- */
function day(t){ var d = t ? new Date(t) : new Date(); return Math.floor(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 864e5); }
/* q: 0 again, 3 hard, 4 good, 5 easy */
function grade(card, q, today){
  var c = {n: card && card.n || 0, i: card && card.i || 0, e: card && card.e || 2.5};
  if(q < 3){ c.n = 0; c.i = 1; }
  else {
    c.n += 1;
    c.i = c.n === 1 ? 1 : c.n === 2 ? (q === 5 ? 4 : 3) : Math.max(c.i + 1, Math.round(c.i * c.e * (q === 3 ? 0.8 : q === 5 ? 1.3 : 1)));
  }
  c.e = Math.max(1.3, Math.round((c.e + 0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)) * 100) / 100);
  c.d = today + c.i;
  return c;
}
function due(card, today){ return !card || card.d == null || card.d <= today; }
/* first letters: "In the beginning, God" -> "I t b, G"; keeps punctuation so the shape of the text stays */
var L = "A-Za-z\u00C0-\u024F\u0370-\u03FF\u1F00-\u1FFF\u0400-\u04FF\u0590-\u05FF\u0600-\u06FF";
var WORD = new RegExp("^([^" + L + "]*)([" + L + "])[" + L + "'\u2019-]*(.*)$");
function letters(text){ return String(text).split(/(\s+)/).map(function(w){ var m = w.match(WORD); return m ? m[1] + m[2] + m[3] : w; }).join(""); }
var API = {grade: grade, due: due, day: day, letters: letters};
if(typeof module === "object" && module.exports){ module.exports = API; return; }
root.HCCMemory = API;

/* ======================================================================= the page */
var doc = root.document, art = doc.getElementById("ref-memory"), mount = art && doc.getElementById("memMount"); if(!mount) return;
var $ = function(s,r){ return (r||doc).querySelector(s); }, $$ = function(s,r){ return Array.prototype.slice.call((r||doc).querySelectorAll(s)); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function get(k,d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function put(k,v){ try{ localStorage.setItem(k, JSON.stringify(v)); }catch(e){} }
function toast(m){ if(root.HCCToast) root.HCCToast(m); }
var PRAY = ["our-father", "apostles-creed", "jesus-prayer", "glory-be", "hail-mary", "trisagion", "kyrie"];
var M = {items: []}, R = {c: {}};
function load(){ M = get("hcc.memory", null) || {}; if(!Array.isArray(M.items)) M.items = []; R = get("hcc.recall", null) || {}; if(!R.c || typeof R.c !== "object") R.c = {}; }
function saveM(){ put("hcc.memory", M); } function saveR(){ put("hcc.recall", R); }
function B(){ return root.HCCBible || null; } function P(){ return root.HCCPrayers || null; }
function title(it){ if(it.k === "p"){ var p = P() && P().get(it.p); return p ? p.t : it.p; } var b = B(); return b && b.label ? b.label(it.b, it.c, it.v, it.v2) : it.b + " " + it.c + ":" + it.v; }
function itemId(it){ return it.k === "p" ? "p:" + it.p : "v:" + it.b + "." + it.c + "." + it.v + (it.v2 && it.v2 !== it.v ? "-" + it.v2 : ""); }
function has(id){ return M.items.some(function(x){ return x.id === id; }); }
function add(it){ it.id = itemId(it); if(has(it.id)){ toast("Already in your list"); return false; } it.d = day(); M.items.push(it); saveM(); return true; }
function when(d){ var n = d - day(); return n <= 0 ? "Due today" : n === 1 ? "Due tomorrow" : "Due in " + n + " days"; }
/* the reader's bookmarked verses (hcc.bnotes: "JOH.3.16": {k: true}) */
function bookmarks(){ var N = get("hcc.bnotes", {}) || {}; return Object.keys(N).filter(function(k){ return N[k] && N[k].k; }).map(function(k){ var p = k.split("."); return {k: "v", b: p[0], c: +p[1], v: +p[2]}; }).filter(function(it){ return it.c && it.v && !has(itemId(it)); }).slice(0, 20); }

/* ---------- recall questions, from data the app already has ---------- */
var D = root.__DATA__ || {};
function hash(s){ var h = 0; for(var i = 0; i < s.length; i++){ h = (h * 31 + s.charCodeAt(i)) | 0; } return (h >>> 0).toString(36); }
function shuffle(a){ for(var i = a.length - 1; i > 0; i--){ var j = Math.floor(Math.random() * (i + 1)), x = a[i]; a[i] = a[j]; a[j] = x; } return a; }
function tlCards(){
  var T = D.timeline || [], seen = get("hcc.seen", {}) || {};
  var mine = T.filter(function(e){ return e[4] && seen[e[4]] && doc.getElementById(e[4]); });
  var all = mine.length >= 4 ? mine : T.filter(function(e){ return e[4] && doc.getElementById(e[4]); });
  return {fromSeen: mine.length >= 4, list: all.map(function(e){ return {key: "tl:" + hash(e[0] + e[2]), kind: "tl", e: e}; })};
}
function glCards(){ var G = D.glossary || {}; return Object.keys(G).map(function(t){ return {key: "gl:" + t, kind: "gl", t: t, def: [].concat(G[t])[0]}; }).filter(function(c){ return typeof c.def === "string" && c.def.length > 20; }); }
function deck(kind){ return kind === "gl" ? glCards() : tlCards().list; }
function pickRecall(kind, n){
  var today = day(), L = deck(kind);
  var dueOld = L.filter(function(c){ var s = R.c[c.key]; return s && due(s, today); }), fresh = shuffle(L.filter(function(c){ return !R.c[c.key]; }));
  return shuffle(dueOld).concat(fresh).slice(0, n);
}
function options(c){
  if(c.kind === "tl"){
    var T = D.timeline || [], y = c.e[0], seen = {}; seen[c.e[1]] = 1;
    var near = shuffle(T.filter(function(e){ return Math.abs(e[0] - y) >= 15 && Math.abs(e[0] - y) <= 400; }).map(function(e){ return e[1]; }));
    var far = shuffle(T.map(function(e){ return e[1]; }));
    var out = [c.e[1]]; near.concat(far).forEach(function(l){ if(out.length < 4 && !seen[l]){ seen[l] = 1; out.push(l); } });
    return shuffle(out);
  }
  var ts = shuffle(glCards().map(function(x){ return x.t; }).filter(function(t){ return t !== c.t; })).slice(0, 3);
  return shuffle([c.t].concat(ts));
}
function masked(c){ var w = c.t.replace(/[.*+?^${}()|[\]\\]/g, "\\$&").replace(/s$/, ""); return c.def.replace(new RegExp("\\b" + w + "\\w*", "gi"), "____"); }

/* ---------- the page ---------- */
function render(){
  load();
  var today = day(), nDue = M.items.filter(function(it){ return due(it, today); }).length, bm = bookmarks(), tl = tlCards();
  var h = '<section class="mm-sec" aria-labelledby="mmLearnH"><h3 id="mmLearnH">Learn by heart</h3>';
  if(M.items.length){
    h += '<div class="mm-top"><button type="button" class="btn-sm pri" data-mm="learn"' + (nDue ? "" : " disabled") + '>' + (nDue ? "Practise now (" + nDue + ")" : "Nothing due today") + '</button></div>' +
      '<ul class="mm-list">' + M.items.slice().sort(function(a, b){ return (a.d || 0) - (b.d || 0); }).map(function(it){ var nm = title(it);
        return '<li><div><b>' + esc(nm) + '</b><small>' + esc(when(it.d || today)) + '</small></div><button type="button" class="btn-sm" data-mmx="' + esc(it.id) + '" aria-label="' + esc("Remove: " + nm) + '">✕</button></li>'; }).join("") + '</ul>';
  } else h += '<p class="mm-note">Choose verses and prayers to learn. Each comes back when it is due: soon at first, then less often as you remember it.</p>';
  h += '<div class="mm-add"><label for="mmRef" class="mm-l">Add a verse or passage</label><div class="mm-row"><input type="text" id="mmRef" autocomplete="off" placeholder="e.g. Psalm 23:1-4"><button type="button" class="btn-sm" data-mm="ref">Add</button></div>';
  if(bm.length) h += '<p class="mm-l">From your Bible bookmarks</p><div class="mm-chips">' + bm.map(function(it){ return '<button type="button" class="chip" data-mmv="' + esc(it.b + "." + it.c + "." + it.v) + '">+ ' + esc(title(it)) + '</button>'; }).join("") + '</div>';
  var pr = PRAY.filter(function(id){ return P() && P().get(id) && !has("p:" + id); });
  if(pr.length) h += '<p class="mm-l">Prayers and the creed</p><div class="mm-chips">' + pr.map(function(id){ return '<button type="button" class="chip" data-mmp="' + id + '">+ ' + esc(P().get(id).t) + '</button>'; }).join("") + '</div>';
  h += '</div></section>';
  var nt = tl.list.filter(function(c){ var s = R.c[c.key]; return s && due(s, today); }).length, ng = glCards().filter(function(c){ var s = R.c[c.key]; return s && due(s, today); }).length;
  h += '<section class="mm-sec" aria-labelledby="mmRecH"><h3 id="mmRecH">Recall</h3><p class="mm-note">' +
    (tl.fromSeen ? "Questions on the episodes you have opened." : "Questions on the whole history. Once you have opened a few episodes, the questions come from those.") +
    ' Each answer links to the episode where it is told.</p><div class="mm-top"><button type="button" class="btn-sm pri" data-mm="tl">When did it happen? (10)' + (nt ? " · " + nt + " due" : "") + '</button>' +
    '<button type="button" class="btn-sm" data-mm="gl">Which term? (10)' + (ng ? " · " + ng + " due" : "") + '</button></div></section>' +
    '<p class="bd-cite">There are no scores, streaks or badges. Everything stays on this device and goes into your backups.</p>';
  mount.innerHTML = h;
}

/* ---------- practising: a full-screen overlay ---------- */
var ov = null, Q = [], at = 0, sess = "", mode = "", shown = false, picked = null;
function open(kind){
  load(); var today = day();
  if(kind === "learn") Q = M.items.filter(function(it){ return due(it, today); }).sort(function(a, b){ return (a.d || 0) - (b.d || 0); });
  else Q = pickRecall(kind, 10);
  if(!Q.length){ toast("Nothing to practise"); return; }
  sess = kind; at = 0;
  if(!ov){ ov = doc.createElement("div"); ov.className = "pr-slow mm-pray"; ov.setAttribute("role", "dialog"); ov.setAttribute("aria-modal", "true"); ov.setAttribute("aria-labelledby", "mmH"); doc.body.appendChild(ov);
    ov.addEventListener("click", click); doc.addEventListener("keydown", function(e){ if(ov && !ov.hidden && e.key === "Escape"){ e.preventDefault(); close(); } }); }
  ov.hidden = false; doc.body.classList.add("pr-slow-on"); start();
}
function close(){ if(ov && !ov.hidden){ ov.hidden = true; doc.body.classList.remove("pr-slow-on"); render(); var b = $('[data-mm="' + sess + '"]', mount); if(b) b.focus(); } }
function start(){ shown = false; picked = null; var it = Q[at]; mode = sess === "learn" ? (!it.n ? "letters" : it.n < 3 ? "gaps" : "memory") : ""; draw(); }
function next(){ at++; if(at >= Q.length){ close(); toast(sess === "learn" ? "That is all for today." : "Done."); return; } start(); }
function textOf(it, cb){
  if(it.k === "p"){ var p = P() && P().get(it.p); return cb(p ? String(p.x || "").replace(/[\[\]]/g, "") : "", p ? p.src || "" : ""); }
  var b = B(); if(!b || !b.text) return cb("", ""); b.text({b: it.b, c: it.c, v: it.v, v2: it.v2 || it.v}, function(r){ cb(r ? r.text.replace(/\[([^\]]{1,80})\]/g, "$1") : "", r ? r.ed : ""); });
}
function gaps(text){ var i = 0; return esc(text).split(/(\s+)/).map(function(w){ if(/^\s+$/.test(w) || !w) return w; i++; return i % 3 === 0 && w.replace(/\W/g, "").length > 2 ? '<button type="button" class="mm-gap" data-mmgap="1" aria-label="Show the word">' + w.replace(/[^\s]/g, "\u2002").slice(0, 6) + '<span hidden>' + w + '</span></button>' : w; }).join(""); }
function draw(){
  var it = Q[at], head = "", body = "", foot = "";
  if(sess === "learn"){
    head = '<p class="eyebrow">Learn by heart · ' + (at + 1) + ' of ' + Q.length + '</p><h2 id="mmH">' + esc(title(it)) + '</h2>' +
      '<div class="chips mm-modes" role="group" aria-label="How to practise">' + [["letters", "First letters"], ["gaps", "Gaps"], ["memory", "From memory"]].map(function(m){ return '<button type="button" class="chip" data-mmm="' + m[0] + '" aria-pressed="' + (mode === m[0]) + '">' + m[1] + '</button>'; }).join("") + '</div>';
    body = '<div class="mm-text" aria-live="polite"><div class="bib-load"><span></span><span></span><span></span></div></div>';
    foot = shown ? '<p class="mm-ask">How well did you know it?</p><div class="mm-grade">' + [[0, "Again"], [3, "Hard"], [4, "Good"], [5, "Easy"]].map(function(g){ return '<button type="button" class="btn-sm' + (g[0] === 4 ? " pri" : "") + '" data-mmg="' + g[0] + '">' + g[1] + '</button>'; }).join("") + '</div>'
      : '<p><button type="button" class="btn-sm pri" data-mm="show">Show the text</button></p>';
  } else {
    var c = Q[at], opts = c.opts || (c.opts = options(c));
    head = '<p class="eyebrow">' + (c.kind === "tl" ? "When did it happen?" : "Which term?") + ' · ' + (at + 1) + ' of ' + Q.length + '</p><h2 id="mmH" class="mm-q">' + esc(c.kind === "tl" ? c.e[2] : masked(c)) + '</h2>';
    var right = c.kind === "tl" ? c.e[1] : c.t;
    body = '<div class="mm-opts" role="group" aria-label="Answers">' + opts.map(function(o){ var cls = picked == null ? "" : o === right ? " ok" : o === picked ? " no" : "";
      return '<button type="button" class="mm-opt' + cls + '" data-mmo="' + esc(o) + '"' + (picked != null ? " disabled" : "") + '>' + esc(o) + '</button>'; }).join("") + '</div>';
    if(picked != null){
      var a = c.kind === "tl" ? doc.getElementById(c.e[4]) : null;
      foot = '<p class="mm-res" role="status">' + (picked === right ? "Right." : "The answer is " + esc(right) + ".") + '</p>' +
        (a ? '<p class="mm-src">Told in <a href="#' + esc(c.e[4]) + '" data-mm="x">' + esc(a.dataset.title || c.e[4]) + '</a></p>' : c.kind === "gl" ? '<p class="mm-src">From the <a href="#ref-glossary" data-mm="x">Glossary</a></p>' : "") +
        '<p><button type="button" class="btn-sm pri" data-mm="next">' + (at === Q.length - 1 ? "Finish" : "Next") + '</button></p>';
    }
  }
  ov.innerHTML = '<div class="pr-sin">' + head + body + foot + '</div><div class="pr-snav"><button type="button" class="btn-sm" data-mm="x">Close</button></div>';
  if(sess === "learn"){
    var x = $(".mm-text", ov), mine = it;
    textOf(it, function(t, src){ if(Q[at] !== mine || !x) return;
      if(!t){ x.innerHTML = '<p>This text could not be loaded.</p>'; return; }
      var view = shown || mode === "full" ? esc(t) : mode === "letters" ? esc(letters(t)) : mode === "gaps" ? gaps(t) : '<span class="mm-hid">Say it from memory, then show the text.</span>';
      x.innerHTML = '<p class="mm-body' + (mode === "letters" && !shown ? " mm-let" : "") + '">' + view + '</p>' + (src ? '<p class="pr-ed">' + esc(src) + '</p>' : ""); });
  }
  var f = $(picked != null ? '[data-mm="next"]' : shown ? '[data-mmg="4"]' : sess === "learn" ? '[data-mm="show"]' : ".mm-opt", ov); if(f) f.focus({preventScroll: true});
}
function click(e){
  var b = e.target.closest("button, a"); if(!b) return;
  if(b.dataset.mm === "x"){ close(); return; }
  if(b.dataset.mm === "show"){ shown = true; draw(); return; }
  if(b.dataset.mm === "next"){ next(); return; }
  if(b.dataset.mmm){ mode = b.dataset.mmm; shown = false; draw(); return; }
  if(b.dataset.mmgap){ var s = b.querySelector("span"); if(s){ b.outerHTML = '<span class="mm-shown">' + s.innerHTML + '</span>'; } return; }
  if(b.dataset.mmg != null){ var it = Q[at], g = grade(it, +b.dataset.mmg, day()); it.n = g.n; it.i = g.i; it.e = g.e; it.d = g.d;
    var m = M.items.filter(function(x){ return x.id === it.id; })[0]; if(m){ m.n = g.n; m.i = g.i; m.e = g.e; m.d = g.d; saveM(); } next(); return; }
  if(b.dataset.mmo != null){ var c = Q[at], right = c.kind === "tl" ? c.e[1] : c.t; picked = b.dataset.mmo; R.c[c.key] = grade(R.c[c.key], picked === right ? 4 : 0, day()); saveR(); draw(); }
}

mount.addEventListener("click", function(e){
  var b = e.target.closest("button"); if(!b) return;
  if(b.dataset.mmx){ var id = b.dataset.mmx, k = -1; M.items.forEach(function(x, i){ if(x.id === id) k = i; }); if(k < 0) return; var gone = M.items.splice(k, 1)[0]; saveM(); render();
    if(root.HCCToast) root.HCCToast("Removed", {action: "Undo", run: function(){ load(); M.items.splice(k, 0, gone); saveM(); render(); }}); return; }
  if(b.dataset.mmv){ var p = b.dataset.mmv.split("."); if(add({k: "v", b: p[0], c: +p[1], v: +p[2]})) render(); return; }
  if(b.dataset.mmp){ if(add({k: "p", p: b.dataset.mmp})) render(); return; }
  if(b.dataset.mm === "ref") return addRef();
  if(b.dataset.mm) open(b.dataset.mm);
});
mount.addEventListener("keydown", function(e){ if(e.target.id === "mmRef" && e.key === "Enter"){ e.preventDefault(); addRef(); } });
function addRef(){
  var q = $("#mmRef", mount), r = B() && B().ref ? B().ref(q.value) : null;
  if(!r || !r.v){ toast("Type a reference with a verse, such as John 3:16 or Psalm 23:1-4"); q.focus(); return; }
  if((r.v2 || r.v) - r.v > 30){ toast("Choose at most 30 verses"); return; }
  if(add({k: "v", b: r.b, c: r.c, v: r.v, v2: r.v2 && r.v2 !== r.v ? r.v2 : undefined})){ render(); toast("Added " + r.label); }
}
function route(){ if(location.hash === "#ref-memory") render(); else close(); }
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 80);
})(typeof window !== "undefined" ? window : this);
