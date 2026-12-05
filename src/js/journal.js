/* Intentions and journal (roadmap P2-07, F-34), at #ref-journal in the You tab.
   Intentions: people and needs to pray for, marked answered with the date when they are; answered ones are kept in
   their own list. Journal: dated entries, each optionally linked to the Bible passage or the page the reader last had
   open, so an entry leads back to what it was about. Search, and one Markdown export of everything.
   Private: kept on this device only, as hcc.journal ({int: [{id, t, at, ans}], ent: [{id, at, t, ln: {h, l}}]}), and
   so included in backups with the other hcc.* keys. No reminders and no sharing. */
(function(){
"use strict";
var $ = function(s,r){ return (r||document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function get(k,d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function put(k,v){ try{ localStorage.setItem(k, JSON.stringify(v)); return true; }catch(e){ return false; } }
function toast(m, o){ if(window.HCCToast) HCCToast(m, o); }
var KEY = "hcc.journal", J;
function load(){ J = get(KEY, null) || {}; if(!Array.isArray(J.int)) J.int = []; if(!Array.isArray(J.ent)) J.ent = []; }
function save(){ if(!put(KEY, J)) toast("Could not save: this device's storage is full"); }
function uid(){ return Date.now().toString(36) + Math.random().toString(36).slice(2, 6); }
function date(t){ try{ return new Date(t).toLocaleDateString(undefined, {day: "numeric", month: "long", year: "numeric"}); }catch(e){ return new Date(t).toDateString(); } }
/* what an entry can be linked to: the Bible passage last read, the page last opened */
function links(){
  var L = [], b = get("hcc.bible.last", null), r = get("hcc.recent.pages", []) || [];
  if(b && b.l){ var m = window.HCCBible && HCCBible.ref ? HCCBible.ref(b.l) : null; L.push({h: m ? "#bible~" + (get("hcc.bible", {}).ed || "kjv") + "~" + m.b + "~" + m.c + (m.v ? "~" + m.v : "") : "#bible", l: b.l + (b.ed ? " (" + b.ed + ")" : "")}); }
  r.slice(0, 3).forEach(function(id){ var a = document.getElementById(id); if(a && a.dataset.title && id !== "ref-journal") L.push({h: "#" + id, l: a.dataset.title}); });
  return L;
}
var q = "", art = document.getElementById("ref-journal"), mount = art && $("#jrMount", art);
function render(){
  if(!mount) return; load();
  var open = J.int.filter(function(x){ return !x.ans; }), done = J.int.filter(function(x){ return x.ans; }), L = links();
  var h = '<section class="jr-sec" aria-labelledby="jrIH"><h3 id="jrIH">Intentions</h3>' +
    '<label for="jrInt" class="mm-l">Someone or something to pray for</label><div class="mm-row"><input type="text" id="jrInt" maxlength="300" autocomplete="off"><button type="button" class="btn-sm" data-jr="int">Add</button></div>';
  h += open.length ? '<ul class="mm-list">' + open.map(function(x){ return '<li><div><b>' + esc(x.t) + '</b><small>Since ' + esc(date(x.at)) + '</small></div><div class="jr-ac"><button type="button" class="btn-sm" data-jra="' + x.id + '">Answered</button><button type="button" class="btn-sm" data-jrx="i:' + x.id + '" aria-label="' + esc("Remove: " + x.t) + '">✕</button></div></li>'; }).join("") + '</ul>'
    : '<p class="mm-note">Nothing here yet. The people and needs you add stay on this device.</p>';
  if(done.length) h += '<details class="jr-done"><summary>Answered (' + done.length + ')</summary><ul class="mm-list">' + done.map(function(x){ return '<li><div><b>' + esc(x.t) + '</b><small>' + esc(date(x.at)) + ' – answered ' + esc(date(x.ans)) + '</small></div><div class="jr-ac"><button type="button" class="btn-sm" data-jra="' + x.id + '">Not yet</button><button type="button" class="btn-sm" data-jrx="i:' + x.id + '" aria-label="' + esc("Remove: " + x.t) + '">✕</button></div></li>'; }).join("") + '</ul></details>';
  h += '</section><section class="jr-sec" aria-labelledby="jrJH"><h3 id="jrJH">Journal</h3>' +
    '<label for="jrTxt" class="mm-l">New entry</label><textarea id="jrTxt" rows="4" maxlength="20000"></textarea>' +
    '<div class="mm-row jr-link"><label for="jrLn" class="mm-l">Link it to</label><select id="jrLn"><option value="">Nothing</option>' + L.map(function(x, i){ return '<option value="' + i + '">' + esc(x.l) + '</option>'; }).join("") + '</select><button type="button" class="btn-sm pri" data-jr="ent">Save entry</button></div>';
  var E = J.ent.slice().sort(function(a, b){ return b.at - a.at; });
  if(E.length) h += '<label for="jrQ" class="mm-l jr-ql">Search the journal</label><input type="search" id="jrQ" autocomplete="off" value="' + esc(q) + '"><ol class="jr-ents" id="jrEnts"></ol>';
  h += '</section><div class="rl-out"><button type="button" class="btn-sm" data-jr="md"' + (J.int.length || J.ent.length ? "" : " disabled") + '>Download as Markdown</button></div>' +
    '<p class="bd-cite">Kept on this device only and in your own backups. Nothing is sent anywhere.</p>';
  mount.innerHTML = h; list();
}
function list(){
  var ol = $("#jrEnts", mount); if(!ol) return;
  var s = q.toLowerCase().trim(), E = J.ent.slice().sort(function(a, b){ return b.at - a.at; }).filter(function(x){ return !s || (x.t + " " + (x.ln ? x.ln.l : "")).toLowerCase().indexOf(s) >= 0; });
  ol.innerHTML = E.length ? E.map(function(x){ return '<li><p class="jr-d">' + esc(date(x.at)) + '</p><p class="jr-t">' + esc(x.t) + '</p>' + (x.ln ? '<p class="jr-ln">On <a href="' + esc(x.ln.h) + '">' + esc(x.ln.l) + '</a></p>' : "") +
    '<button type="button" class="btn-sm" data-jrx="e:' + x.id + '" aria-label="Delete the entry of ' + esc(date(x.at)) + '">Delete</button></li>'; }).join("") : '<li class="mm-note">No entry matches.</li>';
}
function md(){
  var o = ["# My intentions and journal", ""], open = J.int.filter(function(x){ return !x.ans; }), done = J.int.filter(function(x){ return x.ans; });
  if(open.length){ o.push("## Intentions", ""); open.forEach(function(x){ o.push("- " + x.t + " (since " + date(x.at) + ")"); }); o.push(""); }
  if(done.length){ o.push("## Answered", ""); done.forEach(function(x){ o.push("- " + x.t + " (" + date(x.at) + ", answered " + date(x.ans) + ")"); }); o.push(""); }
  if(J.ent.length){ o.push("## Journal", ""); J.ent.slice().sort(function(a, b){ return a.at - b.at; }).forEach(function(x){ o.push("### " + date(x.at), ""); if(x.ln) o.push("*On " + x.ln.l + "*", ""); o.push(x.t, ""); }); }
  return o.join("\n");
}
if(mount){
  mount.addEventListener("click", function(e){
    var b = e.target.closest("button"); if(!b) return; load();
    if(b.dataset.jr === "int"){ var i = $("#jrInt", mount), v = i.value.trim(); if(!v){ i.focus(); return; } J.int.push({id: uid(), t: v, at: Date.now(), ans: null}); save(); render(); $("#jrInt", mount).focus(); return; }
    if(b.dataset.jr === "ent"){ var tx = $("#jrTxt", mount), t = tx.value.trim(); if(!t){ tx.focus(); return; } var li = $("#jrLn", mount).value, L = links();
      J.ent.push({id: uid(), at: Date.now(), t: t, ln: li !== "" && L[+li] ? L[+li] : null}); save(); render(); toast("Saved"); return; }
    if(b.dataset.jr === "md"){ var u = URL.createObjectURL(new Blob([md()], {type: "text/markdown"})), a = document.createElement("a"); a.href = u; a.download = "journal.md"; document.body.appendChild(a); a.click(); a.parentNode.removeChild(a); setTimeout(function(){ URL.revokeObjectURL(u); }, 1000); return; }
    if(b.dataset.jra){ J.int.forEach(function(x){ if(x.id === b.dataset.jra) x.ans = x.ans ? null : Date.now(); }); save(); render(); return; }
    if(b.dataset.jrx){ var p = b.dataset.jrx.split(":"), arr = p[0] === "i" ? J.int : J.ent, k = -1; arr.forEach(function(x, j){ if(x.id === p[1]) k = j; }); if(k < 0) return;
      var gone = arr.splice(k, 1)[0]; save(); render(); toast(p[0] === "i" ? "Removed" : "Entry deleted", {action: "Undo", run: function(){ load(); (p[0] === "i" ? J.int : J.ent).splice(k, 0, gone); save(); render(); }}); }
  });
  mount.addEventListener("input", function(e){ if(e.target.id === "jrQ"){ q = e.target.value; list(); } });
  mount.addEventListener("keydown", function(e){ if(e.target.id === "jrInt" && e.key === "Enter"){ e.preventDefault(); var b = $('[data-jr="int"]', mount); if(b) b.click(); } });
}
function route(){ if(location.hash === "#ref-journal") render(); }
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 80);
window.HCCJournal = {md: function(){ load(); return md(); }};
})();
