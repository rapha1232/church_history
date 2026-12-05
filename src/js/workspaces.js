/* Workspaces (roadmap P3-06, F-51), at #ref-workspaces in the You tab.
   A workspace is a named set of places to study together: a Bible passage with its edition and comparison editions,
   and any pages of the app (a Father's text, a study, a council, an episode), each kept with its full address.
   Opening one shows a bar at the top of every page with its places, so the reader moves between them in one tap, and
   "Add this page" puts the page in view into it. Closing the bar leaves the workspace saved.
   Kept on this device as hcc.workspaces ([{id, n, at, pages: [{h, l}]}]) and hcc.ws.cur (the open one), so they go
   into backups with the other hcc.* keys. */
(function(){
"use strict";
var $ = function(s,r){ return (r||document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function get(k,d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function put(k,v){ try{ localStorage.setItem(k, JSON.stringify(v)); return true; }catch(e){ return false; } }
function toast(m, o){ if(window.HCCToast) HCCToast(m, o); }
var KEY = "hcc.workspaces", CUR = "hcc.ws.cur", MAX = 12;
function all(){ var w = get(KEY, []); return Array.isArray(w) ? w : []; }
function save(W){ if(!put(KEY, W)) toast("Could not save: this device's storage is full"); }
function uid(){ return Date.now().toString(36) + Math.random().toString(36).slice(2, 6); }
function byId(id){ return all().filter(function(w){ return w.id === id; })[0] || null; }

/* what the page in view is called: its title, with the passage or the item it shows */
function here(){
  var h = location.hash || "#home", id = decodeURIComponent(h.slice(1)).split("~")[0], a = document.getElementById(id);
  if(id === "bible"){ var b = get("hcc.bible", {}); var B = window.HCCBible; var l = B && B.label && b.b ? B.label(b.b, b.c || 1) : "Bible";
    return {h: "#bible~" + (b.ed || "kjv") + "~" + (b.b || "JOH") + "~" + (b.c || 1), l: l + " (" + String(b.ed || "kjv").toUpperCase() + ")", bib: {ed: b.ed, cmp: b.cmp || "", cmp3: b.cmp3 || ""}}; }
  if(!a || !a.dataset.title) return null;
  var l = a.dataset.title, sub = $("h3, .th-th h3", a);
  if(h.indexOf("~") > 0){ var t = a.querySelector("#thH, .pl-h, h3"); if(t && t.textContent.trim()) l += ": " + t.textContent.trim().slice(0, 60); }
  return {h: h, l: l};
}
/* the places a new workspace can start from: the passage last read and the pages last opened */
function seeds(){
  var L = [], b = get("hcc.bible", {}), B = window.HCCBible;
  if(b && b.b) L.push({h: "#bible~" + (b.ed || "kjv") + "~" + b.b + "~" + (b.c || 1), l: (B && B.label ? B.label(b.b, b.c || 1) : b.b + " " + (b.c || 1)) + " (" + String(b.ed || "kjv").toUpperCase() + ")", bib: {ed: b.ed, cmp: b.cmp || "", cmp3: b.cmp3 || ""}});
  (get("hcc.recent.pages", []) || []).slice(0, 8).forEach(function(id){ var a = document.getElementById(id); if(a && a.dataset.title && id !== "ref-workspaces" && id !== "bible") L.push({h: "#" + id, l: a.dataset.title}); });
  return L;
}
/* go to one place of a workspace: a Bible place also brings back its comparison editions */
function visit(p){
  if(p.bib){ var b = get("hcc.bible", {}); b.cmp = p.bib.cmp || ""; b.cmp3 = p.bib.cmp3 || ""; if(p.bib.ed) b.ed = p.bib.ed; put("hcc.bible", b); try{ dispatchEvent(new Event("hcc:bible-state")); }catch(e){} }
  if(location.hash === p.h){ try{ dispatchEvent(new HashChangeEvent("hashchange")); }catch(e){} } else location.hash = p.h.slice(1);
}

/* ---------- the bar shown on every page while a workspace is open ---------- */
var bar = document.createElement("nav"); bar.className = "ws-bar"; bar.hidden = true; bar.setAttribute("aria-label", "Workspace");
function drawBar(){
  var w = byId(get(CUR, "")); if(!w){ bar.hidden = true; bar.innerHTML = ""; return; }
  /* at the top of the page in view: each page scrolls to its own top when opened, so the bar goes inside it */
  var a = document.querySelector("main article.active") || document.getElementById("main"); if(!a) return;
  if(bar.parentNode !== a || a.firstChild !== bar) a.insertBefore(bar, a.firstChild);
  var h = location.hash, cur = here(), inIt = cur && w.pages.some(function(p){ return p.h === cur.h; });
  bar.innerHTML = '<a class="ws-name" href="#ref-workspaces" title="All workspaces">' + esc(w.n) + '</a><ul class="ws-places">' + w.pages.map(function(p, i){
    var on = p.h === h || (cur && p.h === cur.h);
    return '<li><a href="' + esc(p.h) + '" data-wsv="' + i + '"' + (on ? ' aria-current="page"' : "") + '>' + esc(p.l) + '</a></li>'; }).join("") + '</ul>' +
    (cur && !inIt && w.pages.length < MAX && location.hash !== "#ref-workspaces" ? '<button type="button" class="btn-sm" data-wsadd="1">Add this page</button>' : "") +
    '<button type="button" class="iconbtn ws-x" data-wsclose="1" aria-label="Close the workspace bar (the workspace stays saved)">✕</button>';
  bar.hidden = false;
}
bar.addEventListener("click", function(e){
  var t = e.target.closest("[data-wsv]"); if(t){ var w = byId(get(CUR, "")), p = w && w.pages[+t.dataset.wsv]; if(p){ e.preventDefault(); visit(p); } return; }
  if(e.target.closest("[data-wsadd]")){ var W = all(), c = here(), x = W.filter(function(w){ return w.id === get(CUR, ""); })[0]; if(!x || !c) return; x.pages.push(c); save(W); drawBar(); toast("Added to " + x.n); return; }
  if(e.target.closest("[data-wsclose]")){ put(CUR, ""); drawBar(); render(); }
});

/* ---------- the page ---------- */
var art = document.getElementById("ref-workspaces"), mount = art && $("#wsMount", art);
function render(){
  if(!mount || location.hash !== "#ref-workspaces") return;
  var W = all(), cur = get(CUR, ""), S = seeds();
  var h = '<section class="jr-sec" aria-labelledby="wsNH"><h3 id="wsNH">New workspace</h3>' +
    '<label for="wsName" class="mm-l">Name</label><input type="text" id="wsName" maxlength="60" autocomplete="off" placeholder="e.g. Nicaea and John 1">' +
    (S.length ? '<fieldset class="ws-seed"><legend class="mm-l">Start it with</legend>' + S.map(function(p, i){ return '<label><input type="checkbox" value="' + i + '"' + (i < 3 ? " checked" : "") + '> ' + esc(p.l) + '</label>'; }).join("") + '</fieldset>'
      : '<p class="mm-note">Open a Bible passage or a few pages first, and they will be offered here. You can also add any page later from the workspace bar.</p>') +
    '<div class="mm-row"><button type="button" class="btn-sm pri" data-ws="new">Create and open</button></div></section>';
  h += '<section class="jr-sec" aria-labelledby="wsLH"><h3 id="wsLH">Your workspaces</h3>' + (W.length ? '<ul class="mm-list ws-list">' + W.map(function(w){
    return '<li><div><b>' + esc(w.n) + (w.id === cur ? ' <small class="ws-open">open</small>' : "") + '</b><small>' + w.pages.length + (w.pages.length === 1 ? " place" : " places") + (w.pages.length ? ": " + esc(w.pages.slice(0, 3).map(function(p){ return p.l; }).join(", ")) + (w.pages.length > 3 ? "…" : "") : "") + '</small>' +
      (w.pages.length ? '<ol class="ws-pages">' + w.pages.map(function(p, i){ return '<li>' + esc(p.l) + ' <button type="button" class="btn-sm" data-wsrm="' + w.id + ':' + i + '" aria-label="' + esc("Remove " + p.l + " from " + w.n) + '">Remove</button></li>'; }).join("") + '</ol>' : "") +
      '</div><div class="jr-ac"><button type="button" class="btn-sm pri" data-wso="' + w.id + '">Open</button><button type="button" class="btn-sm" data-wsx="' + w.id + '" aria-label="' + esc("Delete the workspace " + w.n) + '">Delete</button></div></li>'; }).join("") + '</ul>'
    : '<p class="mm-note">No workspace yet.</p>') + '</section>' +
    '<p class="bd-cite">Kept on this device and in your backups. A workspace keeps addresses only, so it opens whatever those pages hold today.</p>';
  mount.innerHTML = h;
}
function open(id){ var w = byId(id); if(!w) return; put(CUR, id); drawBar(); if(w.pages.length) visit(w.pages[0]); else toast("Open any page and use “Add this page” in the bar"); }
if(mount){
  mount.addEventListener("click", function(e){
    var b = e.target.closest("button"); if(!b) return; var W = all();
    if(b.dataset.ws === "new"){
      var n = $("#wsName", mount), name = n.value.trim(); if(!name){ n.focus(); toast("Give the workspace a name"); return; }
      var S = seeds(), pages = Array.prototype.slice.call(mount.querySelectorAll(".ws-seed input:checked")).map(function(c){ return S[+c.value]; }).filter(Boolean);
      var w = {id: uid(), n: name, at: Date.now(), pages: pages}; W.unshift(w); save(W); open(w.id); return; }
    if(b.dataset.wso){ open(b.dataset.wso); return; }
    if(b.dataset.wsrm){ var p = b.dataset.wsrm.split(":"); W.forEach(function(w){ if(w.id === p[0]) w.pages.splice(+p[1], 1); }); save(W); render(); drawBar(); return; }
    if(b.dataset.wsx){ var k = -1; W.forEach(function(w, i){ if(w.id === b.dataset.wsx) k = i; }); if(k < 0) return;
      var gone = W.splice(k, 1)[0], was = get(CUR, "") === gone.id; save(W); if(was) put(CUR, ""); render(); drawBar();
      toast("Workspace deleted", {action: "Undo", run: function(){ var V = all(); V.splice(k, 0, gone); save(V); if(was) put(CUR, gone.id); render(); drawBar(); }}); }
  });
  mount.addEventListener("keydown", function(e){ if(e.target.id === "wsName" && e.key === "Enter"){ e.preventDefault(); var b = $('[data-ws="new"]', mount); if(b) b.click(); } });
}
function route(){ drawBar(); render(); }
addEventListener("hashchange", function(){ setTimeout(route, 120); }); setTimeout(route, 150);
window.HCCWorkspaces = {all: all, here: here};
})();
