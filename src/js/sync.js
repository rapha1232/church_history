(function(){
"use strict";
/* Back up and sync: keep the reader's notes, bookmarks, progress and settings in step between devices, with no account
   and no server of ours. Four ways, all in Settings → Back up and sync (#setSync):

   1. A sync file. The reader picks a file once, in any place the system file picker offers: on Android that includes
      Google Drive, Dropbox, OneDrive and Nextcloud; on a computer, a folder that Google Drive for desktop, Dropbox or
      OneDrive keeps in sync. The app then merges with that file when it opens, when it is put away and a few seconds
      after each change. Android: window.HCCApp.syncPick/syncRead/syncWrite (Bridge.kt). Chrome and Edge on a
      computer: the File System Access API, the file handle kept in IndexedDB.
   2. Share the backup file to any app (Drive, Files, mail) with the system share sheet.
   3. Merge from a file: like Restore, but nothing on this device is lost.
   4. A transfer link, with a QR code when it is short enough: opening it on another device merges the data there.

   Merging is key by key: js/head/sync-clock.js records when each key last changed (hcc.sync.t), and the newer copy
   wins, deletions included. */

var $ = function(s,r){ return (r||document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
function toast(m, o){ if(window.HCCToast) HCCToast(m, o); }
var C = window.HCCSyncClock; if(!C) return;
var APP = window.HCCApp && HCCApp.isApp ? HCCApp : null;
function has(f){ return !!(APP && APP[f]); }
var WEB = "https://rapha1232.github.io/church_history/";

/* ====================================================================== snapshot and merge */
function snapshot(){
  var data = {}, T = C.times(), times = {};
  try{ for(var i = 0; i < localStorage.length; i++){ var k = localStorage.key(i); if(C.mine(k)){ data[k] = localStorage.getItem(k); } } }catch(e){}
  Object.keys(T).forEach(function(k){ if(C.mine(k)) times[k] = T[k]; });
  return {app: "church-history", v: 2, at: new Date().toISOString(), data: data, t: times};
}
/* merge another copy into this device; returns the number of keys taken from it.
   The first time a device merges, what it holds was mostly made by the app itself (the sample study, default
   settings) and only looks newer, so the other copy wins; lists and collections (notes, bookmarks, chapters read)
   are combined instead, so nothing the reader made on either side is lost. After that, the newer change wins. */
function first(){ try{ return !localStorage.getItem("hcc.sync.done"); }catch(e){ return false; } }
function combine(a, b){
  var x, y; try{ x = JSON.parse(a); y = JSON.parse(b); }catch(e){ return b; }
  if(Array.isArray(x) && Array.isArray(y)){ var seen = {}, out = []; y.concat(x).forEach(function(v){ var k = JSON.stringify(v); if(!seen[k]){ seen[k] = 1; out.push(v); } }); return JSON.stringify(out); }
  if(x && y && typeof x === "object" && typeof y === "object" && !Array.isArray(x) && !Array.isArray(y)){
    if(Array.isArray(x.list) && Array.isArray(y.list)){ var ids = {}, l = y.list.slice(); l.forEach(function(v){ if(v && v.id) ids[v.id] = 1; }); x.list.forEach(function(v){ if(!v || !v.id || !ids[v.id]) l.push(v); }); var o = {}; Object.keys(x).forEach(function(k){ o[k] = x[k]; }); Object.keys(y).forEach(function(k){ o[k] = y[k]; }); o.list = l; return JSON.stringify(o); }
    var z = {}; Object.keys(x).forEach(function(k){ z[k] = x[k]; }); Object.keys(y).forEach(function(k){ z[k] = y[k]; }); return JSON.stringify(z);
  }
  return b;
}
function check(r){ return window.HCCSchema ? HCCSchema.backup(r, C.mine) : {ok: false, error: t("This file is not a Church History backup.")}; }
function merge(r){
  var ck = check(r); if(!ck.ok) throw new Error(ck.error); r = ck.value;
  var L = snapshot(), rt = r.t || {}, n = 0, keys = {}, fst = first();
  [L.data, r.data, L.t, rt].forEach(function(o){ Object.keys(o).forEach(function(k){ if(C.mine(k)) keys[k] = 1; }); });
  Object.keys(keys).forEach(function(k){
    var a = L.t[k] || 0, b = rt[k] || 0, inL = k in L.data, inR = k in r.data;
    if(fst && inR && typeof r.data[k] === "string"){
      var v = inL && k !== "hcc.studies.seeded" ? combine(L.data[k], r.data[k]) : r.data[k];
      if(v !== L.data[k]){ C.setRaw(k, v, Date.now()); n++; }
      return;
    }
    if(b > a){
      if(inR && typeof r.data[k] === "string"){ if(L.data[k] !== r.data[k]){ C.setRaw(k, r.data[k], b); n++; } else C.times()[k] = b; }
      else if(!inR && inL){ C.removeRaw(k, b); n++; }
      else C.times()[k] = b;
    } else if(!a && !b && !inL && inR && typeof r.data[k] === "string"){ C.setRaw(k, r.data[k], 0); n++; }
  });
  C.flush();
  try{ localStorage.setItem("hcc.sync.done", "1"); }catch(e){}
  return n;
}
function same(a, b){ return JSON.stringify(a.data) === JSON.stringify(b.data); }

/* ====================================================================== 1. the sync file */
var IDB = null;
function idb(cb){
  if(IDB) return cb(IDB);
  try{ var rq = indexedDB.open("hcc-sync", 1); rq.onupgradeneeded = function(){ rq.result.createObjectStore("h"); }; rq.onsuccess = function(){ IDB = rq.result; cb(IDB); }; rq.onerror = function(){ cb(null); }; }catch(e){ cb(null); }
}
function idbGet(cb){ idb(function(db){ if(!db) return cb(null); try{ var r = db.transaction("h").objectStore("h").get("file"); r.onsuccess = function(){ cb(r.result || null); }; r.onerror = function(){ cb(null); }; }catch(e){ cb(null); } }); }
function idbPut(v, cb){ idb(function(db){ if(!db) return cb && cb(); try{ var tx = db.transaction("h", "readwrite"); if(v) tx.objectStore("h").put(v, "file"); else tx.objectStore("h").delete("file"); tx.oncomplete = function(){ if(cb) cb(); }; }catch(e){ if(cb) cb(); } }); }
var FSA = !APP && typeof window.showSaveFilePicker === "function";
var handle = null;
var P = {
  /* is a sync file set up? name of the file, or "" */
  name: function(cb){ if(has("syncName")){ try{ return cb(APP.syncName() || ""); }catch(e){ return cb(""); } } if(FSA){ if(handle) return cb(handle.name); return idbGet(function(h){ handle = h; cb(h ? h.name : ""); }); } cb(""); },
  read: function(cb){
    if(has("syncRead")){ var s; try{ s = APP.syncRead(); }catch(e){ s = null; } return cb(s == null ? null : String(s)); }
    if(handle) handle.getFile().then(function(f){ return f.text(); }).then(function(s){ cb(s); }, function(){ cb(null); }); else cb(null);
  },
  write: function(s, cb){
    if(has("syncWrite")){ var ok = false; try{ ok = APP.syncWrite(s); }catch(e){} return cb(!!ok); }
    if(handle) handle.createWritable().then(function(w){ return w.write(s).then(function(){ return w.close(); }); }).then(function(){ cb(true); }, function(){ cb(false); }); else cb(false);
  },
  /* the browser asks again after a restart; only a click may grant it */
  allowed: function(ask, cb){
    if(!FSA || !handle) return cb(true);
    var o = {mode: "readwrite"};
    handle.queryPermission(o).then(function(p){ if(p === "granted") return cb(true); if(!ask) return cb(false); handle.requestPermission(o).then(function(q){ cb(q === "granted"); }, function(){ cb(false); }); }, function(){ cb(false); });
  }
};
var busy = false, lastSync = 0, status = "", startup = true;
function setStatus(s){ status = s; var el = $("#syncSt"); if(el) el.textContent = s; }
function syncNow(ask, quiet){
  if(busy) return; busy = true;
  P.name(function(nm){
    if(!nm){ busy = false; return; }
    P.allowed(ask, function(ok){
      if(!ok){ busy = false; setStatus(t("Tap Sync now to give the browser permission to use the file again.")); return; }
      setStatus(t("Syncing…"));
      P.read(function(s){
        var r = null, n = 0;
        if(s && s.trim()){ try{ r = JSON.parse(s); }catch(e){ r = null; } if(!r || r.app !== "church-history"){ busy = false; setStatus(t("The sync file is not a Church History backup. Choose another file.")); return; } }
        if(r){ try{ n = merge(r); }catch(e){ busy = false; setStatus(t("The sync file could not be read.")); return; } }
        var mine = snapshot();
        var done = function(okw){
          busy = false; lastSync = Date.now();
          if(okw) try{ localStorage.setItem("hcc.sync.done", "1"); }catch(e){}
          setStatus(okw ? t("Synced") + " " + new Date().toLocaleTimeString([], {hour: "2-digit", minute: "2-digit"}) : t("Could not write the sync file. Check that the app can still reach it."));
          if(n) changed(n, quiet);
          startup = false;
        };
        if(r && same(r, mine) && JSON.stringify(r.t || {}) === JSON.stringify(mine.t)) done(true);
        else P.write(JSON.stringify(mine), done);
      });
    });
  });
}
function changed(n, quiet){
  /* the pages draw from storage when they open, so the simplest correct thing is to reload */
  if(startup){ try{ if(!sessionStorage.getItem("hcc.sync.rl")){ sessionStorage.setItem("hcc.sync.rl", "1"); location.reload(); return; } }catch(e){} }
  toast(n + " " + t(n === 1 ? "change from your other device" : "changes from your other device"), {action: t("Reload"), run: function(){ location.reload(); }});
}
var chT = 0;
addEventListener("hcc:changed", function(){ clearTimeout(chT); chT = setTimeout(function(){ syncNow(false, true); }, 8000); });
document.addEventListener("visibilitychange", function(){ if(document.hidden) syncNow(false, true); else if(Date.now() - lastSync > 30000) syncNow(false, true); });
setTimeout(function(){ syncNow(false, true); }, 2500);
setTimeout(function(){ try{ sessionStorage.removeItem("hcc.sync.rl"); }catch(e){} }, 20000);

function pick(existing){
  if(has("syncPick")){ try{ APP.syncPick(!!existing); }catch(e){} return; }   /* the app calls HCCSyncPicked() when the reader has chosen */
  if(!FSA) return;
  var p = existing ? window.showOpenFilePicker({types: [{description: "Church History backup", accept: {"application/json": [".json"]}}]}).then(function(a){ return a[0]; })
                   : window.showSaveFilePicker({suggestedName: "church-history-sync.json", types: [{description: "Church History backup", accept: {"application/json": [".json"]}}]});
  p.then(function(h){ handle = h; idbPut(h, function(){ render(); syncNow(true); }); }, function(){});
}
window.HCCSyncPicked = function(){ render(); syncNow(true); };
function forget(){
  if(has("syncForget")) try{ APP.syncForget(); }catch(e){}
  handle = null; idbPut(null); setStatus(""); render();
}

/* ====================================================================== 2. share, 3. merge from a file */
function fileName(){ return "church-history-backup-" + new Date().toISOString().slice(0, 10) + ".json"; }
function share(){
  var json = JSON.stringify(snapshot()), name = fileName();
  try{
    var f = new File([json], name, {type: "application/json"});
    if(navigator.canShare && navigator.canShare({files: [f]})){ navigator.share({files: [f], title: name}).catch(function(){}); return; }
  }catch(e){}
  if(has("saveFile")){ APP.saveFile(name, "application/json", json); return; }
  var a = document.createElement("a"); a.href = URL.createObjectURL(new Blob([json], {type: "application/json"})); a.download = name;
  document.body.appendChild(a); a.click(); setTimeout(function(){ URL.revokeObjectURL(a.href); a.remove(); }, 1000);
}
function mergeFile(f){
  var r = new FileReader();
  r.onload = function(){ var b; try{ b = JSON.parse(String(r.result || "")); }catch(e){ b = null; }
    var ck = check(b); if(!ck.ok){ toast(t(ck.error)); return; }
    var n = merge(ck.value); toast(n ? n + " " + t(n === 1 ? "item added or updated" : "items added or updated") : t("Nothing new in this file"), n ? {action: t("Reload"), run: function(){ location.reload(); }} : null); };
  r.readAsText(f);
}

/* ====================================================================== 4. transfer link and QR code */
function b64u(bytes){ var s = ""; for(var i = 0; i < bytes.length; i += 0x8000) s += String.fromCharCode.apply(null, bytes.subarray(i, i + 0x8000)); return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, ""); }
function unb64u(s){ s = s.replace(/-/g, "+").replace(/_/g, "/"); while(s.length % 4) s += "="; var b = atob(s), u = new Uint8Array(b.length); for(var i = 0; i < b.length; i++) u[i] = b.charCodeAt(i); return u; }
function pack(cb){
  var json = JSON.stringify(snapshot()), bytes = new TextEncoder().encode(json);
  if(typeof CompressionStream !== "function") return cb("j" + b64u(bytes));
  new Response(new Blob([bytes]).stream().pipeThrough(new CompressionStream("deflate-raw"))).arrayBuffer().then(function(ab){ cb("z" + b64u(new Uint8Array(ab))); }, function(){ cb("j" + b64u(bytes)); });
}
function unpack(s, cb){
  try{
    var kind = s[0], u = unb64u(s.slice(1));
    if(kind === "j") return cb(JSON.parse(new TextDecoder().decode(u)));
    new Response(new Blob([u]).stream().pipeThrough(new DecompressionStream("deflate-raw"))).text().then(function(x){ cb(JSON.parse(x)); }, function(){ cb(null); });
  }catch(e){ cb(null); }
}
function base(){ return /^https?:/.test(location.protocol) && !/localhost|127\.0\.0\.1/.test(location.host) ? location.origin + location.pathname : WEB; }
function makeLink(){
  var out = $("#syncLink"); if(!out) return;
  out.innerHTML = '<p class="set-p">' + esc(t("Preparing…")) + '</p>';
  pack(function(p){
    var url = base() + "#sync=" + p, qr = "";
    if(url.length <= 2900 && typeof qrcode === "function"){
      try{ var q = qrcode(0, "L"); q.addData(url); q.make(); qr = '<div class="sync-qr">' + q.createSvgTag({cellSize: 4, margin: 4, scalable: true, alt: t("QR code of the transfer link")}) + '</div>'; }catch(e){ qr = ""; }
    }
    out.innerHTML = qr + '<p class="set-p">' + esc(qr ? t("Scan this code with the other device’s camera, or send it the link.") : t("Your data is too large for a QR code. Send the link to your other device (in a message or an email to yourself) and open it there.")) + '</p>' +
      '<div class="set-b"><button type="button" class="btn-sm pri" data-sync="copy">' + esc(t("Copy the link")) + '</button>' + (navigator.share ? '<button type="button" class="btn-sm" data-sync="sendlink">' + esc(t("Send the link")) + '</button>' : "") + '</div>' +
      '<p class="set-p sync-small">' + esc(t("Anyone who has the link can read your notes, so send it only to yourself.")) + ' ' + Math.round(url.length / 1024) + ' KB</p>';
    out.dataset.url = url;
  });
}
function openLink(s){
  unpack(s, function(b){
    var ck = check(b); if(!ck.ok){ toast(t("This transfer link is damaged or incomplete.")); return; }
    var go = function(){ var c = merge(ck.value); toast(c + " " + t(c === 1 ? "item added or updated" : "items added or updated")); setTimeout(function(){ location.reload(); }, 900); };
    if(!window.HCCAsk){ if(confirm(t("Add the notes, bookmarks and progress from your other device to this one?"))) go(); return; }
    HCCAsk({title: t("Add data from your other device?"), text: t("Nothing on this device is lost. Where both devices changed the same thing, the newer change wins."), list: HCCSchema.summary(ck.value.data), ok: t("Add to this device")}, function(yes){ if(yes) go(); });
  });
}
function fromHash(){
  var m = location.hash.match(/^#sync=([A-Za-z0-9_-]+)$/); if(!m) return;
  history.replaceState(null, "", location.pathname + location.search + "#ref-settings");
  setTimeout(function(){ openLink(m[1]); }, 600);
}
fromHash(); addEventListener("hashchange", fromHash);

/* ====================================================================== Settings section */
function section(){
  var canFile = has("syncPick") || FSA;
  var h = '<section class="set-sec" id="setSync"><h3>' + esc(t("Back up and sync")) + '</h3>' +
    '<p class="set-p">' + esc(t("Keep your notes, bookmarks, reading progress and settings the same on all your devices. There is no account: the copy lives in a file you choose or a link you send yourself.")) + '</p>';
  if(canFile){
    h += '<h4 class="sync-h">' + esc(t("A sync file on Google Drive, Dropbox or OneDrive")) + '</h4>' +
      '<div id="syncFile"><p class="set-p">…</p></div>';
  } else {
    h += '<p class="set-p">' + esc(t("Automatic sync needs the Android app, or Chrome or Edge on a computer. Here, use the other ways below.")) + '</p>';
  }
  h += '<h4 class="sync-h">' + esc(t("Other ways")) + '</h4><div class="set-b">' +
    '<button type="button" class="btn-sm" data-sync="share">' + esc(t("Share the backup file")) + '</button>' +
    '<label class="btn-sm">' + esc(t("Merge from a file")) + '<input type="file" accept="application/json,.json" hidden id="syncMerge"></label>' +
    '<button type="button" class="btn-sm" data-sync="link">' + esc(t("Make a transfer link")) + '</button></div>' +
    '<p class="set-p sync-small">' + esc(t("Merging keeps everything on this device and adds what is newer in the other copy. Restoring (above) replaces this device’s data.")) + '</p>' +
    '<div id="syncLink"></div>' +
    (APP ? '<div class="set-form sync-paste"><label for="syncPaste">' + esc(t("Paste a transfer link from another device")) + '</label><input id="syncPaste" type="url" placeholder="https://…#sync=…" autocomplete="off"><button type="button" class="btn-sm" data-sync="paste">' + esc(t("Add to this device")) + '</button></div>' : "") +
    '</section>';
  return h;
}
function render(){
  var box = $("#syncFile"); if(!box) return;
  P.name(function(nm){
    box.innerHTML = nm ?
      '<div class="set-row"><span><b>' + esc(nm) + '</b><small id="syncSt" aria-live="polite">' + esc(status || t("Syncs when the app opens, after changes and when you leave it.")) + '</small></span><span class="set-b"><button type="button" class="btn-sm pri" data-sync="now">' + esc(t("Sync now")) + '</button></span></div>' +
      '<div class="set-b"><button type="button" class="btn-sm" data-sync="pick">' + esc(t("Use another file")) + '</button><button type="button" class="btn-sm" data-sync="forget">' + esc(t("Stop syncing")) + '</button></div>'
      :
      '<p class="set-p">' + esc(t(APP ? "Create the file on this device, then choose the same file on your other devices. In the file picker, open the menu to choose Google Drive, Dropbox, OneDrive or another service." : "Create the file in a folder that Google Drive, Dropbox or OneDrive keeps in sync on this computer, then choose the same file on your other devices.")) + '</p>' +
      '<div class="set-b"><button type="button" class="btn-sm pri" data-sync="new">' + esc(t("Create a sync file")) + '</button><button type="button" class="btn-sm" data-sync="open">' + esc(t("Use an existing sync file")) + '</button></div>';
  });
}
document.addEventListener("click", function(e){
  var b = e.target.closest("[data-sync]"); if(!b) return;
  var d = b.dataset.sync;
  if(d === "new") pick(false);
  else if(d === "open" || d === "pick") pick(true);
  else if(d === "now") syncNow(true);
  else if(d === "forget"){ if(window.HCCAsk) HCCAsk({title: t("Stop syncing with this file?"), text: t("The file and your data stay as they are."), ok: t("Stop syncing")}, function(y){ if(y) forget(); }); else if(confirm(t("Stop syncing with this file? The file and your data stay as they are."))) forget(); }
  else if(d === "share") share();
  else if(d === "link") makeLink();
  else if(d === "copy"){ var u = ($("#syncLink") || {}).dataset; if(u && u.url) try{ navigator.clipboard.writeText(u.url).then(function(){ toast(t("Link copied")); }, function(){ prompt(t("Copy the link"), u.url); }); }catch(err){ prompt(t("Copy the link"), u.url); } }
  else if(d === "sendlink"){ var v = ($("#syncLink") || {}).dataset; if(v && v.url) navigator.share({title: "Church History", url: v.url}).catch(function(){}); }
  else if(d === "paste"){ var inp = $("#syncPaste"), m = inp && inp.value.trim().match(/#sync=([A-Za-z0-9_-]+)/); if(m) openLink(m[1]); else alert(t("This is not a transfer link.")); }
});
document.addEventListener("change", function(e){ if(e.target.id === "syncMerge" && e.target.files && e.target.files[0]){ mergeFile(e.target.files[0]); e.target.value = ""; } });

window.HCCSync = {section: section, render: render, now: syncNow, merge: merge, snapshot: snapshot};
})();
