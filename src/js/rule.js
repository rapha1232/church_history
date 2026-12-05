/* My rule of prayer (roadmap P1-05, T-45), at #ref-rule in the Pray tab: the reader chooses what they pray and in what
   order (prayers from the Pray tab or their own, Evening Prayer, the psalm of the day, a time of silence), moves items
   up and down, prays through the list one item at a time, and can copy or download it as text.
   Saved as hcc.prayers.rule ({items: [{k: "p", id} | {k: "office"} | {k: "psalm"} | {k: "silence", m: minutes}]}), so
   it goes into backups with the other prayer data. */
(function(){
"use strict";
var $ = function(s,r){ return (r||document).querySelector(s); };
function get(k,d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function put(k,v){ try{ localStorage.setItem(k, JSON.stringify(v)); }catch(e){} }
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
function toast(m, o){ if(window.HCCToast) HCCToast(m, o); }
var KEY = "hcc.prayers.rule", MAX = 30;
function load(){ var r = get(KEY, null); if(!r || !Array.isArray(r.items)) r = {items: []}; r.items = r.items.filter(valid).slice(0, MAX); return r; }
function valid(it){ return it && (it.k === "p" ? !!it.id : it.k === "office" || it.k === "psalm" || (it.k === "silence" && it.m > 0)); }
var R = load();
function save(){ put(KEY, R); }
function P(){ return window.HCCPrayers || null; }
function dayNo(){ var d = new Date(); return Math.floor(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 864e5); }
function psalmToday(){ return (dayNo() % 150) + 1; }
function label(it){
  if(it.k === "p"){ var p = P() && P().get(it.id); return p ? p.t : t("A prayer that is no longer here"); }
  if(it.k === "office") return t("Evening Prayer");
  if(it.k === "psalm") return t("The psalm of the day") + " (" + t("Psalm") + " " + psalmToday() + ")";
  return t("Silence") + " · " + it.m + " " + t("min");
}
function kind(it){ return it.k === "p" ? ((P() && P().get(it.id) || {}).src || "") : it.k === "office" ? t("Book of Common Prayer (1979)") : it.k === "psalm" ? t("Through the Psalter, one a day") : t("A quiet pause"); }
function same(a, b){ return a.k === b.k && (a.k !== "p" || a.id === b.id) && (a.k !== "silence" || a.m === b.m); }

/* add from anywhere (the Add to my rule button on a prayer) */
function add(it){
  if(!valid(it)) return;
  if(it.k !== "silence" && R.items.some(function(x){ return same(x, it); })){ toast(t("Already in your rule"), {action: "View", run: function(){ location.hash = "ref-rule"; }}); return; }
  if(R.items.length >= MAX){ toast(t("Your rule is full (30 items).")); return; }
  R.items.push(it); save(); render(); toast(t("Added to your rule"), {action: "View", run: function(){ location.hash = "ref-rule"; }});
}

var art = document.getElementById("ref-rule"), mount = art && $("#ruleMount", art);
function render(){
  if(!mount) return;
  var n = R.items.length, h = "";
  if(!n) h += '<div class="rl-empty"><p>' + esc(t("Your rule is empty. Add the prayers you want to pray each day, in the order you want to pray them: from the list below, or with “Add to my rule” on any prayer in the Pray tab.")) + '</p></div>';
  else h += '<div class="rl-top"><button type="button" class="btn-sm pri" data-rl="pray">' + esc(t("Pray my rule")) + '</button><span class="rl-n">' + n + ' ' + esc(t(n === 1 ? "item" : "items")) + '</span></div>' +
    '<ol class="rl-list">' + R.items.map(function(it, i){
      var nm = label(it);
      return '<li class="rl-it"><div class="rl-tx"><b>' + esc(nm) + '</b><small>' + esc(kind(it)) + '</small></div><div class="rl-ac">' +
        '<button type="button" class="btn-sm" data-rlmv="' + i + '~-1" aria-label="' + esc(t("Move up") + ": " + nm) + '"' + (i ? "" : " disabled") + '>↑</button>' +
        '<button type="button" class="btn-sm" data-rlmv="' + i + '~1" aria-label="' + esc(t("Move down") + ": " + nm) + '"' + (i < n - 1 ? "" : " disabled") + '>↓</button>' +
        '<button type="button" class="btn-sm" data-rlx="' + i + '" aria-label="' + esc(t("Remove") + ": " + nm) + '">✕</button></div></li>';
    }).join("") + '</ol><div class="rl-out"><button type="button" class="btn-sm" data-rl="copy">' + esc(t("Copy as text")) + '</button><button type="button" class="btn-sm" data-rl="file">' + esc(t("Download as text")) + '</button></div>';
  h += '<section class="rl-add" aria-labelledby="rlAddH"><h3 id="rlAddH">' + esc(t("Add to your rule")) + '</h3>' +
    '<div class="rl-quick"><button type="button" class="btn-sm" data-rladd="office">+ ' + esc(t("Evening Prayer")) + '</button><button type="button" class="btn-sm" data-rladd="psalm">+ ' + esc(t("The psalm of the day")) + '</button>' +
    '<button type="button" class="btn-sm" data-rladd="silence~2">+ ' + esc(t("Silence, 2 min")) + '</button><button type="button" class="btn-sm" data-rladd="silence~5">+ ' + esc(t("Silence, 5 min")) + '</button></div>' +
    '<label for="rlQ" class="rl-ql">' + esc(t("Find a prayer")) + '</label><input type="search" id="rlQ" autocomplete="off" placeholder="' + esc(t("e.g. evening, peace, Saint Patrick")) + '"><ul class="rl-found" id="rlFound"></ul></section>';
  mount.innerHTML = h; found("");
}
function norm(s){ return String(s || "").toLowerCase().normalize("NFD").replace(/[̀-ͯ]/g, ""); }
function found(q){
  var ul = mount && $("#rlFound", mount), Pr = P(); if(!ul || !Pr) return;
  q = norm(q).trim();
  var L = Pr.list.filter(function(p){ return !q || norm(p.t + " " + (p.src || "") + " " + (p.th || []).join(" ")).indexOf(q) >= 0; }).slice(0, q ? 12 : 6);
  ul.innerHTML = L.length ? L.map(function(p){ var on = R.items.some(function(x){ return x.k === "p" && x.id === p.id; });
    return '<li><span>' + esc(p.t) + '</span><button type="button" class="btn-sm" data-rlp="' + esc(p.id) + '"' + (on ? ' disabled' : "") + ' aria-label="' + esc((on ? t("In your rule") : t("Add")) + ": " + p.t) + '">' + esc(on ? t("Added") : t("Add")) + '</button></li>'; }).join("")
    : '<li class="rl-none">' + esc(t("No prayer matches. Try another word, or write your own in the Pray tab.")) + '</li>';
}
function asText(){
  var Pr = P();
  return t("My rule of prayer") + "\n\n" + R.items.map(function(it, i){
    var head = (i + 1) + ". " + label(it), body = "";
    if(it.k === "p" && Pr){ var p = Pr.get(it.id); if(p){ body = Pr.plain(p) || (p.r || ""); if(p.src) body += "\n— " + p.src; } }
    return head + (body ? "\n\n" + body : "");
  }).join("\n\n\n") + "\n";
}

/* ---------- praying the rule: one item at a time, full screen ---------- */
var ov = null, at = 0, tick = 0, left = 0;
function pray(){
  if(!R.items.length) return;
  if(!ov){ ov = document.createElement("div"); ov.className = "pr-slow rl-pray"; ov.setAttribute("role", "dialog"); ov.setAttribute("aria-modal", "true"); ov.setAttribute("aria-labelledby", "rlPrH"); document.body.appendChild(ov);
    ov.addEventListener("click", function(e){ var b = e.target.closest("[data-rlg]"); if(!b) return; var a = b.dataset.rlg; if(a === "x") close(); else if(a === "t") timer(); else step(+a); });
    document.addEventListener("keydown", function(e){ if(!ov || ov.hidden) return; if(e.key === "Escape") close(); else if(e.key === "ArrowRight") step(1); else if(e.key === "ArrowLeft") step(-1); }); }
  at = 0; ov.hidden = false; document.body.classList.add("pr-slow-on"); draw();
}
function step(d){ var n = at + d; if(n < 0) return; if(n >= R.items.length){ close(); toast(t("Amen. Your rule is prayed for today.")); return; } at = n; draw(); }
function close(){ clearInterval(tick); if(ov){ ov.hidden = true; document.body.classList.remove("pr-slow-on"); } }
function timer(){ var b = $(".rl-timer", ov); if(!b) return; if(tick){ clearInterval(tick); tick = 0; b.textContent = t("Resume"); return; }
  b.textContent = t("Pause"); tick = setInterval(function(){ left--; var c = $(".rl-clock", ov); if(c) c.textContent = mmss(left); if(left <= 0){ clearInterval(tick); tick = 0; step(1); } }, 1000); }
function mmss(s){ s = Math.max(0, s); return Math.floor(s / 60) + ":" + ("0" + (s % 60)).slice(-2); }
function draw(){
  clearInterval(tick); tick = 0;
  var it = R.items[at], n = R.items.length, last = at === n - 1, Pr = P();
  var body = '<div class="bib-load"><span></span><span></span><span></span></div>';
  if(it.k === "silence"){ left = it.m * 60; body = '<p class="rl-clock" aria-live="off">' + mmss(left) + '</p><p><button type="button" class="btn-sm rl-timer" data-rlg="t">' + esc(t("Start")) + '</button></p>'; }
  if(it.k === "office") body = '<p>' + esc(t("Tonight’s Evening Prayer, put together for the day, opens in the Pray tab.")) + '</p><p><a class="btn-sm" href="#ref-office~ep" data-rlg="x">' + esc(t("Open Evening Prayer")) + '</a></p>';
  ov.innerHTML = '<div class="pr-sin"><p class="eyebrow">' + esc(t("My rule")) + ' · ' + (at + 1) + ' ' + esc(t("of")) + ' ' + n + '</p><h2 id="rlPrH">' + esc(label(it)) + '</h2><div class="pr-stext">' + body + '</div><p class="pr-src">' + esc(kind(it)) + '</p></div>' +
    '<div class="pr-snav"><button type="button" class="btn-sm" data-rlg="-1"' + (at ? "" : " disabled") + ' aria-label="' + esc(t("Previous")) + '">←</button><button type="button" class="btn-sm" data-rlg="x">' + esc(t("Close")) + '</button><button type="button" class="btn-sm pri" data-rlg="1">' + esc(t(last ? "Amen" : "Next")) + '</button></div>';
  var x = $(".pr-stext", ov), mine = it;
  if(it.k === "p"){ var p = Pr && Pr.get(it.id); if(p) Pr.html(p, function(h){ if(R.items[at] === mine && x) x.innerHTML = h; }); else x.innerHTML = '<p>' + esc(t("This prayer is no longer in the app. You can remove it from your rule.")) + '</p>'; }
  if(it.k === "psalm"){ var B = window.HCCBible, ps = psalmToday();
    if(B && B.text) B.text({b: "PSA", c: ps, v: 1, v2: 999}, function(r){ if(R.items[at] === mine && x) x.innerHTML = r ? '<p>' + esc(r.text.replace(/\[([^\]]{1,80})\]/g, "$1")) + '</p><p class="pr-ed">' + esc(t("Psalm") + " " + ps) + ' · ' + esc(r.ed) + '</p>' : '<p>' + esc(t("Psalm") + " " + ps) + '</p>'; }); }
  var f = $('[data-rlg="1"]', ov); if(f) f.focus();
}

if(mount){
  mount.addEventListener("click", function(e){
    var b;
    if((b = e.target.closest("[data-rlmv]"))){ var p = b.dataset.rlmv.split("~"), i = +p[0], j = i + (+p[1]); if(j < 0 || j >= R.items.length) return; var x = R.items[i]; R.items[i] = R.items[j]; R.items[j] = x; save(); render();
      var nb = mount.querySelector('[data-rlmv="' + j + "~" + p[1] + '"]') || mount.querySelector('[data-rlmv="' + j + '~' + (-p[1]) + '"]'); if(nb) nb.focus(); return; }
    if((b = e.target.closest("[data-rlx]"))){ var k = +b.dataset.rlx, gone = R.items.splice(k, 1)[0]; save(); render(); toast(t("Removed from your rule"), {action: "Undo", run: function(){ R.items.splice(k, 0, gone); save(); render(); }}); return; }
    if((b = e.target.closest("[data-rladd]"))){ var a = b.dataset.rladd.split("~"); add(a[0] === "silence" ? {k: "silence", m: +a[1]} : {k: a[0]}); return; }
    if((b = e.target.closest("[data-rlp]"))){ var q = $("#rlQ", mount), v = q ? q.value : ""; add({k: "p", id: b.dataset.rlp}); var q2 = $("#rlQ", mount); if(q2 && v){ q2.value = v; found(v); } return; }
    if((b = e.target.closest("[data-rl]"))){ var w = b.dataset.rl;
      if(w === "pray") pray();
      if(w === "copy"){ try{ navigator.clipboard.writeText(asText()).then(function(){ toast(t("Copied")); }, function(){ toast(t("Could not copy")); }); }catch(err){ toast(t("Could not copy")); } }
      if(w === "file"){ var u = URL.createObjectURL(new Blob([asText()], {type: "text/plain"})), l = document.createElement("a"); l.href = u; l.download = "my-rule-of-prayer.txt"; document.body.appendChild(l); l.click(); l.remove(); setTimeout(function(){ URL.revokeObjectURL(u); }, 1000); }
    }
  });
  var qT = 0; mount.addEventListener("input", function(e){ if(e.target.id === "rlQ"){ clearTimeout(qT); var v = e.target.value; qT = setTimeout(function(){ found(v); }, 150); } });
}
function route(){ if(location.hash === "#ref-rule"){ R = load(); render(); } else close(); }
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 80);
window.HCCRule = {add: add, get items(){ return R.items.slice(); }, text: asText, pray: pray};
})();
