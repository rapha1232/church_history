/* Prayer beads (roadmap P2-06, F-32), at #ref-counter in the Pray tab: the Rosary, with the mysteries of the day, and a
   prayer-rope counter for the Jesus Prayer (33, 50 or 100 knots). Tap anywhere on the bead area, press Space or the
   right arrow to move on; a short vibration marks each bead where the device has one. It works offline and keeps no
   record of what was prayed: no history, no streaks. Only the choices (mysteries, knots, vibration) are kept, as
   hcc.beads. The prayer texts come from data/PRAYERS.json through HCCPrayers; Scripture for each mystery is shown in
   the reader's default edition. */
(function(){
"use strict";
var $ = function(s,r){ return (r||document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
function get(k,d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function put(k,v){ try{ localStorage.setItem(k, JSON.stringify(v)); }catch(e){} }
var KEY = "hcc.beads", O = get(KEY, {}) || {};
if([33, 50, 100].indexOf(O.n) < 0) O.n = 33;
if(O.vib !== false) O.vib = true;
function save(){ put(KEY, {set: O.set || "", n: O.n, vib: O.vib, rp: O.rp || ""}); }

/* The four sets of mysteries, with the passage read for each. The Assumption and the Coronation are not narrated in
   Scripture; they are marked as tradition. Days: Rosarium Virginis Mariae (John Paul II, 2002) §38. */
var SETS = {
  joyful: {t: "The Joyful Mysteries", d: "Monday and Saturday", m: [["The Annunciation", "Luke 1:26-38"], ["The Visitation", "Luke 1:39-56"], ["The Nativity", "Luke 2:1-20"], ["The Presentation in the Temple", "Luke 2:22-38"], ["The Finding in the Temple", "Luke 2:41-52"]]},
  luminous: {t: "The Luminous Mysteries", d: "Thursday", m: [["The Baptism in the Jordan", "Matthew 3:13-17"], ["The Wedding at Cana", "John 2:1-11"], ["The Proclamation of the Kingdom", "Mark 1:14-15"], ["The Transfiguration", "Matthew 17:1-8"], ["The Institution of the Eucharist", "Matthew 26:26-29"]]},
  sorrowful: {t: "The Sorrowful Mysteries", d: "Tuesday and Friday", m: [["The Agony in the Garden", "Matthew 26:36-46"], ["The Scourging at the Pillar", "John 19:1"], ["The Crowning with Thorns", "Matthew 27:27-31"], ["The Carrying of the Cross", "Luke 23:26-32"], ["The Crucifixion", "Luke 23:33-46"]]},
  glorious: {t: "The Glorious Mysteries", d: "Wednesday and Sunday", m: [["The Resurrection", "Matthew 28:1-10"], ["The Ascension", "Acts 1:6-11"], ["The Descent of the Holy Spirit", "Acts 2:1-13"], ["The Assumption of Mary", ""], ["The Coronation of Mary", ""]]}
};
var ORDER = ["joyful", "luminous", "sorrowful", "glorious"];
var BYDAY = ["glorious", "joyful", "sorrowful", "glorious", "luminous", "sorrowful", "joyful"];   /* Sunday … Saturday */
function today(){ return BYDAY[new Date().getDay()]; }
/* the prayers a prayer rope can carry (ids in data/PRAYERS.json) */
var ROPE = ["jesus-prayer", "kyrie"];
var CROSS = "In the name of the Father, and of the Son, and of the Holy Spirit. Amen.";

function P(){ return window.HCCPrayers || null; }
function ptext(id){ var p = P() && P().get(id); return p ? p : null; }

/* the Rosary as a list of steps: {k: kind, id: prayer id, i: bead in a run, of: beads in the run, dec: decade 1–5} */
function rosary(set){
  var S = [{k: "cross"}, {k: "p", id: "apostles-creed"}, {k: "p", id: "our-father"}], i, d;
  for(i = 1; i <= 3; i++) S.push({k: "p", id: "hail-mary", i: i, of: 3});
  S.push({k: "p", id: "glory-be"});
  for(d = 1; d <= 5; d++){
    S.push({k: "myst", set: set, dec: d}); S.push({k: "p", id: "our-father", dec: d});
    for(i = 1; i <= 10; i++) S.push({k: "p", id: "hail-mary", i: i, of: 10, dec: d});
    S.push({k: "p", id: "glory-be", dec: d});
  }
  S.push({k: "p", id: "salve-regina"}); S.push({k: "cross"});
  return S;
}

var art = document.getElementById("ref-counter"), mount = art && $("#beadMount", art);
function render(){
  if(!mount) return;
  var set = O.set && SETS[O.set] ? O.set : today(), rp = ROPE.indexOf(O.rp) >= 0 ? O.rp : ROPE[0];
  var h = '<section class="bd-sec" aria-labelledby="bdRosH"><h3 id="bdRosH">' + esc(t("The Rosary")) + '</h3>' +
    '<p class="bd-note">' + esc(t("Five decades, each a mystery from the life of Christ and of Mary, with the passage to read before it.")) + '</p>' +
    '<div class="chips bd-sets" role="group" aria-label="' + esc(t("Mysteries")) + '">' + ORDER.map(function(k){
      return '<button type="button" class="chip" data-bdset="' + k + '" aria-pressed="' + (k === set) + '">' + esc(t(SETS[k].t.replace(/^The /, ""))) + (k === today() ? ' · ' + esc(t("today")) : "") + '</button>'; }).join("") + '</div>' +
    '<ol class="bd-myst">' + SETS[set].m.map(function(m){ return '<li><b>' + esc(t(m[0])) + '</b><small>' + esc(m[1] ? m[1].replace("-", "–") : t("Tradition, not narrated in Scripture")) + '</small></li>'; }).join("") + '</ol>' +
    '<p class="bd-day">' + esc(t("Prayed on")) + ' ' + esc(t(SETS[set].d)) + '.</p>' +
    '<p><button type="button" class="btn-sm pri" data-bd="rosary">' + esc(t("Pray the Rosary")) + '</button></p></section>' +
    '<section class="bd-sec" aria-labelledby="bdRopeH"><h3 id="bdRopeH">' + esc(t("Prayer rope")) + '</h3>' +
    '<p class="bd-note">' + esc(t("The Jesus Prayer, said once for each knot. Tap anywhere to count.")) + '</p>' +
    '<div class="bd-row"><span class="bd-lab" id="bdNL">' + esc(t("Knots")) + '</span><div class="chips" role="group" aria-labelledby="bdNL">' + [33, 50, 100].map(function(n){
      return '<button type="button" class="chip" data-bdn="' + n + '" aria-pressed="' + (n === O.n) + '">' + n + '</button>'; }).join("") + '</div></div>' +
    '<div class="bd-row"><span class="bd-lab" id="bdPL">' + esc(t("Prayer")) + '</span><div class="chips" role="group" aria-labelledby="bdPL">' + ROPE.map(function(id){
      var p = ptext(id); return p ? '<button type="button" class="chip" data-bdrp="' + id + '" aria-pressed="' + (id === rp) + '">' + esc(p.t.replace(/^The /, "")) + '</button>' : ""; }).join("") + '</div></div>' +
    '<p><button type="button" class="btn-sm pri" data-bd="rope">' + esc(t("Start counting")) + '</button></p></section>' +
    '<label class="bd-vib"><input type="checkbox" id="bdVib"' + (O.vib ? " checked" : "") + '> ' + esc(t("Vibrate on each bead (where the device can)")) + '</label>' +
    '<p class="bd-cite">' + esc(t("Nothing is recorded: there is no count of days and no history. The days for each set of mysteries follow Rosarium Virginis Mariae (2002), which added the Luminous Mysteries.")) + '</p>';
  mount.innerHTML = h;
}

/* ---------- praying: a full-screen overlay; the whole bead area is one large button ---------- */
var ov = null, S = [], at = 0, mode = "", count = 0;
function buzz(ms){ if(O.vib && navigator.vibrate) try{ navigator.vibrate(ms); }catch(e){} }
function open(m){
  mode = m;
  if(!ov){ ov = document.createElement("div"); ov.className = "pr-slow bd-pray"; ov.setAttribute("role", "dialog"); ov.setAttribute("aria-modal", "true"); ov.setAttribute("aria-labelledby", "bdPrH"); document.body.appendChild(ov);
    ov.addEventListener("click", function(e){ var b = e.target.closest("[data-bdg]"); if(!b) return; var a = b.dataset.bdg; if(a === "x") close(); else if(a === "again"){ count = 0; draw(); } else step(+a); });
    document.addEventListener("keydown", function(e){ if(!ov || ov.hidden) return;
      if(e.key === "Escape"){ e.preventDefault(); close(); }
      else if(e.key === "ArrowRight" || (e.key === " " && !e.target.closest("button"))){ e.preventDefault(); step(1); }
      else if(e.key === "ArrowLeft"){ e.preventDefault(); step(-1); } }); }
  if(m === "rosary"){ S = rosary(O.set && SETS[O.set] ? O.set : today()); at = 0; } else count = 0;
  ov.hidden = false; document.body.classList.add("pr-slow-on"); draw();
}
function close(){ if(ov && !ov.hidden){ ov.hidden = true; document.body.classList.remove("pr-slow-on"); var b = mount && $('[data-bd="' + mode + '"]', mount); if(b) b.focus(); } }
function step(d){
  if(mode === "rope"){
    if(count >= O.n && d > 0) return;
    count = Math.max(0, count + d); if(d > 0) buzz(count === O.n ? [40, 80, 40] : 12); draw(); return;
  }
  var n = at + d; if(n < 0) return;
  if(n >= S.length){ close(); if(window.HCCToast) HCCToast(t("Amen.")); return; }
  at = n; if(d > 0) buzz(S[at].i ? 12 : 30); draw();
}
function beads(cur, of){ var h = ""; for(var i = 1; i <= of; i++) h += '<span class="bd-b' + (i < cur ? " done" : i === cur ? " now" : "") + '"></span>'; return '<div class="bd-beads" aria-hidden="true">' + h + '</div>'; }
function draw(){
  var head, body = "", meta = "", bar = "", last = false;
  if(mode === "rope"){
    var p = ptext(ROPE.indexOf(O.rp) >= 0 ? O.rp : ROPE[0]), done = count >= O.n;
    head = p ? p.t : t("Prayer rope");
    body = '<p class="bd-big">' + esc(p ? p.x : "") + '</p>';
    meta = '<p class="bd-count" aria-live="polite"><b>' + count + '</b> / ' + O.n + '</p>' + (done ? '<p class="bd-done">' + esc(t("Amen. The rope is finished.")) + '</p>' : "");
    bar = '<div class="bd-bar" aria-hidden="true"><span style="width:' + (100 * count / O.n).toFixed(1) + '%"></span></div>';
    ov.innerHTML = '<div class="pr-sin"><p class="eyebrow">' + esc(t("Prayer rope")) + ' · ' + O.n + ' ' + esc(t("knots")) + '</p><h2 id="bdPrH">' + esc(head) + '</h2>' + bar + meta +
      '<button type="button" class="bd-tap" data-bdg="1"' + (done ? " disabled" : "") + ' aria-label="' + esc(t("Count one")) + '">' + body + '</button></div>' +
      '<div class="pr-snav"><button type="button" class="btn-sm" data-bdg="-1"' + (count ? "" : " disabled") + ' aria-label="' + esc(t("Take one back")) + '">−1</button><button type="button" class="btn-sm" data-bdg="x">' + esc(t("Close")) + '</button>' +
      (done ? '<button type="button" class="btn-sm pri" data-bdg="again">' + esc(t("Again")) + '</button>' : '<button type="button" class="btn-sm pri" data-bdg="1">+1</button>') + '</div>';
    var f = $(done ? '[data-bdg="again"]' : ".bd-tap", ov); if(f) f.focus({preventScroll: true});
    return;
  }
  var s = S[at], set = SETS[(O.set && SETS[O.set]) ? O.set : today()];
  last = at === S.length - 1;
  if(s.k === "cross"){ head = t("The Sign of the Cross"); body = '<p>' + esc(t(CROSS)) + '</p>'; }
  else if(s.k === "myst"){ var m = set.m[s.dec - 1]; head = m[0]; body = '<p class="bd-ref">' + esc(m[1] ? m[1].replace("-", "–") : t("Tradition, not narrated in Scripture")) + '</p><div class="bd-read">' + (m[1] ? '<div class="bib-load"><span></span><span></span><span></span></div>' : "") + '</div>'; }
  else { var p2 = ptext(s.id); head = p2 ? p2.t : s.id; body = '<p class="bd-big">' + esc(p2 ? p2.x : "") + '</p>'; }
  if(s.dec) meta = '<p class="bd-dec">' + esc(t("Decade")) + ' ' + s.dec + ' ' + esc(t("of")) + ' 5 · ' + esc(t(set.m[s.dec - 1][0])) + '</p>';
  if(s.of) meta += beads(s.i, s.of) + '<p class="bd-count" aria-live="polite"><b>' + s.i + '</b> / ' + s.of + '</p>';
  ov.innerHTML = '<div class="pr-sin"><p class="eyebrow">' + esc(t(set.t)) + ' · ' + (at + 1) + ' ' + esc(t("of")) + ' ' + S.length + '</p><h2 id="bdPrH">' + esc(t(head)) + '</h2>' + meta +
    '<button type="button" class="bd-tap" data-bdg="1" aria-label="' + esc(t(last ? "Amen" : "Next bead")) + '">' + body + '</button></div>' +
    '<div class="pr-snav"><button type="button" class="btn-sm" data-bdg="-1"' + (at ? "" : " disabled") + ' aria-label="' + esc(t("Previous")) + '">←</button><button type="button" class="btn-sm" data-bdg="x">' + esc(t("Close")) + '</button><button type="button" class="btn-sm pri" data-bdg="1">' + esc(t(last ? "Amen" : "Next")) + '</button></div>';
  if(s.k === "myst" && set.m[s.dec - 1][1]){
    var B = window.HCCBible, r = B && B.ref && B.ref(set.m[s.dec - 1][1]), x = $(".bd-read", ov), mine = at;
    if(r && B.text) B.text(r, function(o){ if(at === mine && x) x.innerHTML = o ? '<p>' + esc(o.text.replace(/\[([^\]]{1,80})\]/g, "$1")) + '</p><p class="pr-ed">' + esc(o.label) + ' · ' + esc(o.ed) + '</p>' : ""; });
    else if(x) x.innerHTML = "";
  }
  var f2 = $(".bd-tap", ov); if(f2) f2.focus({preventScroll: true});
}

if(mount){
  mount.addEventListener("click", function(e){
    var b = e.target.closest("[data-bdset],[data-bdn],[data-bdrp],[data-bd]"); if(!b) return;
    if(b.dataset.bdset){ O.set = b.dataset.bdset === today() ? "" : b.dataset.bdset; save(); render(); $('[data-bdset="' + b.dataset.bdset + '"]', mount).focus(); return; }
    if(b.dataset.bdn){ O.n = +b.dataset.bdn; save(); render(); $('[data-bdn="' + O.n + '"]', mount).focus(); return; }
    if(b.dataset.bdrp){ O.rp = b.dataset.bdrp; save(); render(); $('[data-bdrp="' + O.rp + '"]', mount).focus(); return; }
    open(b.dataset.bd);
  });
  mount.addEventListener("change", function(e){ if(e.target.id === "bdVib"){ O.vib = e.target.checked; save(); } });
}
function route(){ if(location.hash === "#ref-counter") render(); else close(); }
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 80);
window.HCCBeads = {rosary: rosary, today: today, sets: SETS};
})();
