(function(){
"use strict";
/* Side by side (#ref-sidebyside~<kind>~<a>~<b>, kind p = people, c = councils, t = traditions).
   People from the people directory (data/X.json), councils and their reception by tradition from data/X3.json. */
var A = document.getElementById("ref-sidebyside"); if(!A) return;
var $ = function(s, r){ return (r || document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
var X = window.__X__ || {}, X3 = window.__X3__ || {}, P = X.people || {}, CO = X3.councils || {}, TR = X3.trads || [], REC = X3.rec || {}, EP = window.__EP__ || {}, IMG = window.__IMG__ || {};
var M = $("#sxMount", A);
var KINDS = [["p", "People"], ["c", "Councils"], ["t", "Traditions"]];
var DEF = {p: ["p-athanasius", "p-arius"], c: ["nic1", "chalc"], t: ["C", "EO"]};
var st = {k: "p", a: DEF.p[0], b: DEF.p[1]};
function yr(y){ return y == null ? "" : y < 0 ? -y + " BC" : String(y); }
function epT(e){ return EP[e] ? EP[e].t : ((document.getElementById(e) || {dataset: {}}).dataset.title || e); }
function name(k, id){ return k === "p" ? (P[id] || {}).name : k === "c" ? (CO[id] ? CO[id].n + " (" + CO[id].s + ")" : "") : (TR.filter(function(t){ return t[0] === id; })[0] || [])[1]; }
function opts(k, sel){
  var ids = k === "p" ? Object.keys(P).sort(function(a, b){ return P[a].name.localeCompare(P[b].name); }) : k === "c" ? Object.keys(CO).sort(function(a, b){ return CO[a].s - CO[b].s; }) : TR.map(function(t){ return t[0]; });
  return ids.map(function(i){ return '<option value="'+esc(i)+'"'+(i === sel ? " selected" : "")+'>'+esc(name(k, i))+'</option>'; }).join("");
}
function place(pl){ var k = window.HCCPlaces && HCCPlaces.find(String(pl).replace(/,.*$/, "")); return k ? '<a href="#ref-places~'+k+'">'+esc(pl)+'</a>' : esc(pl); }
function cell(label, a, b, same){ return '<tr'+(same ? ' class="sx-same"' : "")+'><th scope="row">'+esc(label)+'</th><td>'+a+'</td><td>'+b+'</td></tr>'; }

/* ---------- people ---------- */
function rels(a, b){
  var out = [], pa = P[a], pb = P[b], ra = pa.rel || {}, rb = pb.rel || {};
  function has(r, k, id){ return (r[k] || []).indexOf(id) >= 0; }
  if(has(ra, "t", b)) out.push(pa.name + " learned from " + pb.name + ".");
  if(has(rb, "t", a)) out.push(pb.name + " learned from " + pa.name + ".");
  if(has(ra, "s", b)) out.push(pa.name + " succeeded " + pb.name + ".");
  if(has(rb, "s", a)) out.push(pb.name + " succeeded " + pa.name + ".");
  if(has(ra, "o", b) || has(rb, "o", a)) out.push("They were in conflict.");
  ["t", "o"].forEach(function(k){ (ra[k] || []).filter(function(x){ return (rb[k] || []).indexOf(x) >= 0 && P[x]; }).forEach(function(x){ out.push((k === "t" ? "Both learned from " : "Both opposed ") + P[x].name + "."); }); });
  return out;
}
function lives(pa, pb){
  var a1 = pa.b, a2 = pa.dd, b1 = pb.b, b2 = pb.dd;
  if(a1 == null || a2 == null || b1 == null || b2 == null) return "";
  var lo = Math.max(a1, b1), hi = Math.min(a2, b2);
  if(lo <= hi) return "Their lives overlapped for about " + (hi - lo) + " years (" + yr(lo) + "–" + yr(hi) + ").";
  return a2 < b1 ? pa.name + " died about " + (b1 - a2) + " years before " + pb.name + " was born." : pb.name + " died about " + (a1 - b2) + " years before " + pa.name + " was born.";
}
function people(a, b){
  var pa = P[a], pb = P[b]; if(!pa || !pb) return "";
  function ph(p, id){ var im = IMG[p.img]; return im ? '<button type="button" class="sx-ph" data-person="'+esc(id)+'" aria-label="'+esc(p.name)+'"><img src="'+esc(im.src)+'" alt="" loading="lazy"></button>' : ""; }
  var both = (pa.ep || []).filter(function(e){ return (pb.ep || []).indexOf(e) >= 0; }), r = rels(a, b), lv = lives(pa, pb);
  return '<table class="sx-t sx-2"><thead><tr><td></td><th scope="col">'+ph(pa, a)+'<button type="button" class="prel" data-person="'+esc(a)+'">'+esc(pa.name)+'</button></th><th scope="col">'+ph(pb, b)+'<button type="button" class="prel" data-person="'+esc(b)+'">'+esc(pb.name)+'</button></th></tr></thead><tbody>' +
    cell("Dates and role", esc(pa.d), esc(pb.d)) + cell("In short", esc(pa.sum), esc(pb.sum)) +
    cell("Tradition", esc(pa.trad), esc(pb.trad), pa.trad === pb.trad) + cell("Roles", esc((pa.roles || []).join(", ")), esc((pb.roles || []).join(", "))) +
    cell("Main episode", pa.link ? '<a href="#'+esc(pa.link)+'">'+esc(epT(pa.link))+'</a>' : "", pb.link ? '<a href="#'+esc(pb.link)+'">'+esc(epT(pb.link))+'</a>' : "", pa.link === pb.link) +
    cell("Episodes", (pa.ep || []).length + "", (pb.ep || []).length + "") + '</tbody></table>' +
    '<section class="sx-meet"><h3>Where their stories meet</h3>' + (lv ? '<p>'+esc(lv)+'</p>' : "") + r.map(function(x){ return '<p>'+esc(x)+'</p>'; }).join("") +
    (both.length ? '<p>Both appear in '+both.length+' episode'+(both.length > 1 ? "s" : "")+':</p><ul class="sx-eps">' + both.map(function(e){ return '<li><a href="#'+esc(e)+'">'+esc(epT(e))+'</a></li>'; }).join("") + '</ul>' : '<p>No episode tells both their stories.</p>') + '</section>';
}

/* ---------- councils ---------- */
function rec(v){ return '<span class="sx-r r-'+(v || "x")+'">'+esc(REC[v || ""] || "—")+'</span>'; }
function councils(a, b){
  var ca = CO[a], cb = CO[b]; if(!ca || !cb) return "";
  function when(c){ return c.s === c.e ? String(c.s) : c.s + "–" + c.e; }
  var gap = Math.abs(cb.s - ca.s), h = '<table class="sx-t sx-2"><thead><tr><td></td><th scope="col">'+esc(ca.n)+'</th><th scope="col">'+esc(cb.n)+'</th></tr></thead><tbody>' +
    cell("When", when(ca), when(cb)) + cell("Where", place(ca.pl), place(cb.pl), ca.pl === cb.pl) + cell("Called by", esc(ca.by), esc(cb.by)) + cell("Bishops present", esc(ca.b), esc(cb.b)) +
    cell("Kind", esc(ca.k), esc(cb.k), ca.k === cb.k) + cell("What it decided", esc(ca.d), esc(cb.d)) +
    TR.map(function(t){ return cell("Received by the " + t[1], rec(ca.r[t[0]]), rec(cb.r[t[0]]), (ca.r[t[0]] || "") === (cb.r[t[0]] || "")); }).join("") +
    cell("Read", ca.ep ? '<a href="#'+esc(ca.ep)+'">'+esc(epT(ca.ep))+'</a>' : "", cb.ep ? '<a href="#'+esc(cb.ep)+'">'+esc(epT(cb.ep))+'</a>' : "") + '</tbody></table>';
  var agree = TR.filter(function(t){ return (ca.r[t[0]] || "") === (cb.r[t[0]] || ""); }).length;
  return h + '<section class="sx-meet"><h3>Between them</h3><p>'+(gap ? gap + " years apart." : "The same year.")+' The traditions receive them alike in '+agree+' of '+TR.length+' cases.</p></section>';
}

/* ---------- traditions ---------- */
function trads(a, b){
  var na = name("t", a), nb = name("t", b); if(!na || !nb) return "";
  var ids = Object.keys(CO).sort(function(x, y){ return CO[x].s - CO[y].s; }), diff = ids.filter(function(i){ return (CO[i].r[a] || "") !== (CO[i].r[b] || ""); });
  function count(t){ return ids.filter(function(i){ return /^[EA]$/.test(CO[i].r[t] || ""); }).length; }
  return '<p class="sx-sum">Of the '+ids.length+' councils in this edition, '+count(a)+' are received as ecumenical or accepted in the '+esc(na)+' tradition and '+count(b)+' in the '+esc(nb)+'. The two differ on '+diff.length+'.</p>' +
    '<table class="sx-t"><thead><tr><th scope="col">Council</th><th scope="col">'+esc(na)+'</th><th scope="col">'+esc(nb)+'</th></tr></thead><tbody>' +
    ids.map(function(i){ var c = CO[i], s = (c.r[a] || "") === (c.r[b] || ""); return '<tr'+(s ? ' class="sx-same"' : ' class="sx-diff"')+'><th scope="row"><a href="#'+esc(c.ep || "ref-councils")+'">'+esc(c.n)+'</a> <small>'+c.s+'</small></th><td>'+rec(c.r[a])+'</td><td>'+rec(c.r[b])+'</td></tr>'; }).join("") +
    '</tbody></table><p class="sx-go"><a href="#ref-traditions">What the churches teach</a>, in their own documents, on baptism, the Eucharist, Mary, justification and authority.</p>';
}

function render(){
  var k = st.k;
  M.innerHTML = '<div class="sx-bar"><div class="sx-kinds" role="group" aria-label="Compare">' + KINDS.map(function(x){ return '<button type="button" class="chip" data-sxk="'+x[0]+'" aria-pressed="'+(k === x[0])+'">'+x[1]+'</button>'; }).join("") + '</div>' +
    '<div class="sx-pick"><label><span>First</span><select id="sxA">'+opts(k, st.a)+'</select></label><button type="button" class="btn-sm" data-sxswap="1" aria-label="Swap">⇄</button><label><span>Second</span><select id="sxB">'+opts(k, st.b)+'</select></label></div></div>' +
    '<div class="sx-out" aria-live="polite">' + (st.a === st.b ? '<p class="gd-note">Choose two different ones.</p>' : k === "p" ? people(st.a, st.b) : k === "c" ? councils(st.a, st.b) : trads(st.a, st.b)) + '</div>';
}
function setHash(){ history.replaceState(null, "", "#ref-sidebyside~" + st.k + "~" + st.a + "~" + st.b); }
A.addEventListener("change", function(e){ if(e.target.id === "sxA") st.a = e.target.value; else if(e.target.id === "sxB") st.b = e.target.value; else return; setHash(); render(); });
A.addEventListener("click", function(e){
  var k = e.target.closest("[data-sxk]"); if(k){ st.k = k.dataset.sxk; st.a = DEF[st.k][0]; st.b = DEF[st.k][1]; setHash(); render(); return; }
  if(e.target.closest("[data-sxswap]")){ var t = st.a; st.a = st.b; st.b = t; setHash(); render(); }
});
function route(){
  if(location.hash.indexOf("#ref-sidebyside") !== 0) return;
  var p = decodeURIComponent(location.hash.slice(1)).split("~");
  if(DEF[p[1]]){ st.k = p[1]; st.a = p[2] || DEF[p[1]][0]; st.b = p[3] || DEF[p[1]][1]; var ok = st.k === "p" ? P : st.k === "c" ? CO : null; if(ok && (!ok[st.a] || !ok[st.b])){ st.a = DEF[st.k][0]; st.b = DEF[st.k][1]; } }
  render();
}
addEventListener("hashchange", function(){ setTimeout(route, 20); }); setTimeout(route, 60);
/* other pages: HCCSideBySide.href("p", "p-luther", "p-zwingli") */
window.HCCSideBySide = {href: function(k, a, b){ return "#ref-sidebyside~" + k + "~" + a + "~" + (b || ""); }};
})();
