(function(){
"use strict";
/* Places (#ref-places, #ref-places~<place>): a gazetteer built by tools/places.py (data/PLACES.json). The list can be
   searched and filtered by region; each place gathers its atlas notes, the episodes that name it, councils, people,
   the spread of Christianity, the chronology, "On this day" and pictures. */
var A = document.getElementById("ref-places"), PL = window.__PLACES__; if(!A || !PL) return;
var $ = function(s, r){ return (r || document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function norm(s){ return String(s).normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase(); }
var P = PL.places, EP = window.__EP__ || {}, X = window.__X__ || {}, PEOPLE = X.people || {}, CO = (window.__X3__ || {}).councils || {}, IMG = window.__IMG__ || {},
    MAPS = ((window.__DATA__ || {}).maps) || {};
var MON = ["Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"];
var M = $("#plMount", A), st = {q: "", r: -1};
function yr(y){ return y < 0 ? -y + " BC" : String(y); }
function epTitle(e){ var x = EP[e]; if(x) return x.t; var a = document.getElementById(e); return a ? a.dataset.title || e : e; }
function epGroup(e){ var x = EP[e]; return x ? x.g : ""; }
function coord(p){ return Math.abs(p.lat).toFixed(2) + "° " + (p.lat >= 0 ? "N" : "S") + ", " + Math.abs(p.lon).toFixed(2) + "° " + (p.lon >= 0 ? "E" : "W"); }
function blurb(p){ var t = p.t && p.t[0] ? p.t[0][0] : ""; return t.length > 140 ? t.slice(0, 138).replace(/\s\S*$/, "") + "…" : t; }

/* ---------- the list ---------- */
function list(){
  var q = norm(st.q.trim()), ids = Object.keys(P).filter(function(k){
    var p = P[k]; if(st.r >= 0 && p.r !== st.r) return false;
    return !q || norm(p.n + " " + (p.aka || []).join(" ")).indexOf(q) >= 0;
  });
  var h = '<div class="pl-bar"><label class="pl-q"><span>Find a place</span><input type="search" id="plQ" value="'+esc(st.q)+'" autocomplete="off" placeholder="e.g. Nisibis"></label>' +
    '<div class="pl-regs" role="group" aria-label="Region"><button type="button" class="chip" data-plr="-1" aria-pressed="'+(st.r < 0)+'">All</button>' +
    PL.regions.map(function(r, i){ return '<button type="button" class="chip" data-plr="'+i+'" aria-pressed="'+(st.r === i)+'">'+esc(r)+'</button>'; }).join("") + '</div></div>';
  if(!ids.length) h += '<p class="pl-none">No place matches “'+esc(st.q)+'”. <button type="button" class="btn-sm" data-plclear="1">Show every place</button></p>';
  PL.regions.forEach(function(r, i){
    var rows = ids.filter(function(k){ return P[k].r === i; }); if(!rows.length) return;
    h += '<section class="pl-reg"><h3 class="ed21-h">'+esc(r)+'</h3><ul class="ed21-rows pl-rows">' + rows.map(function(k){
      var p = P[k], n = (p.ep || []).length, bits = [];
      if(n) bits.push(n + (n === 1 ? " episode" : " episodes")); if(p.co) bits.push(p.co.length + (p.co.length === 1 ? " council" : " councils")); if(p.pe) bits.push(p.pe.length + (p.pe.length === 1 ? " person" : " people"));
      return '<li><a href="#ref-places~'+k+'"><b>'+esc(p.n)+'</b><span>'+esc(blurb(p) || bits.join(" · "))+'</span>'+(blurb(p) && bits.length ? '<span class="pl-n">'+esc(bits.join(" · "))+'</span>' : "")+'</a></li>';
    }).join("") + '</ul></section>';
  });
  M.innerHTML = h;
}

/* ---------- one place ---------- */
function mapSVG(p){
  var m = p.map && MAPS[p.map[0]]; if(!m || !m.land) return "";
  var W = +m.W, H = +m.H, x = p.map[1], y = p.map[2], vw = Math.min(W, 520), vh = Math.round(vw * 0.62),
      vx = Math.max(0, Math.min(W - vw, x - vw / 2)), vy = Math.max(0, Math.min(H - vh, y - vh / 2));
  return '<figure class="pl-map"><svg viewBox="'+vx.toFixed(0)+' '+vy.toFixed(0)+' '+vw+' '+vh+'" role="img" aria-label="'+esc(p.n)+' on the map"><rect x="0" y="0" width="'+W+'" height="'+H+'" class="pl-sea"/><path d="'+m.land+'" class="pl-land"/>' +
    '<circle cx="'+x+'" cy="'+y+'" r="13" class="pl-halo"/><circle cx="'+x+'" cy="'+y+'" r="5.5" class="pl-dot"/></svg><figcaption>'+esc(coord(p))+' · <a href="#ref-atlas">Open the atlas</a></figcaption></figure>';
}
function sec(title, body){ return body ? '<section class="gd-sec pl-sec"><h4>'+esc(title)+'</h4>'+body+'</section>' : ""; }
function show(k){
  var p = P[k]; if(!p){ list(); return; }
  var h = '<a class="st-back" href="#ref-places">← All places</a><header class="pl-head"><p class="eyebrow">'+esc(PL.regions[p.r])+'</p><h3 class="pl-title">'+esc(p.n)+'</h3>' +
    (p.aka && p.aka.length ? '<p class="pl-aka">Also: '+esc(p.aka.join(", "))+'</p>' : "") + '</header>';
  h += '<div class="pl-top">' + mapSVG(p) + '<div class="pl-notes">' + (p.t ? p.t.map(function(t){ return '<p>'+esc(t[0])+(t[1] ? ' <a href="#'+esc(t[1])+'">'+esc(epTitle(t[1]))+'</a>' : "")+'</p>'; }).join("") : "") +
    (!p.map ? '<p class="pl-c">'+esc(coord(p))+'</p>' : "") + '</div></div>';
  if(p.ep){
    var top = p.ep.slice(0, 8), more = p.ep.slice(8);
    function li(e){ return '<li><a href="#'+esc(e[0])+'"><b>'+esc(epTitle(e[0]))+'</b><span>'+esc(epGroup(e[0]))+' · named '+(e[1] === 1 ? "once" : e[1] + " times")+'</span></a></li>'; }
    h += sec("In the series", '<ul class="ed21-rows">' + top.map(li).join("") + '</ul>' + (more.length ? '<details class="pl-more"><summary>'+more.length+' more episodes</summary><ul class="ed21-rows">'+more.map(li).join("")+'</ul></details>' : ""));
  }
  if(p.co) h += sec("Councils held here", '<ul class="pl-list">' + p.co.map(function(c){ var x = CO[c]; if(!x) return ""; return '<li><a href="#'+esc(x.ep || "ref-councils")+'">'+esc(x.n)+'</a> <span>'+(x.s === x.e ? x.s : x.s + "–" + x.e)+'. '+esc(x.d)+'</span></li>'; }).join("") + '</ul><p class="pl-go"><a href="#ref-councilmap">Map of the councils</a></p>');
  if(p.sp) h += sec("How Christianity reached it", '<ul class="pl-list">' + p.sp.map(function(r){ return '<li><a href="#ref-spread~'+r[0]+'">'+esc(yr(r[0]))+'</a> <span>'+esc(r[1])+'</span></li>'; }).join("") + '</ul>');
  if(p.pe) h += sec("People", '<p class="pl-people">' + p.pe.filter(function(i){ return PEOPLE[i]; }).map(function(i){ var q = PEOPLE[i]; return '<button type="button" class="prel" data-person="'+esc(i)+'">'+esc(q.name)+'</button> <span>'+esc(q.d)+'</span>'; }).join("<br>") + '</p>');
  if(p.tl) h += sec("In the chronology", '<ul class="pl-list">' + p.tl.map(function(r){ return '<li><b>'+esc(r[0])+'</b> <span>'+(r[2] ? '<a href="#'+esc(r[2])+'">'+esc(r[1])+'</a>' : esc(r[1]))+'</span></li>'; }).join("") + '</ul>');
  if(p.od) h += sec("On this day", '<ul class="pl-list">' + p.od.map(function(r){ return '<li><b>'+r[1]+' '+MON[r[0] - 1]+' '+esc(yr(r[2]))+'</b> <span>'+(r[4] ? '<a href="#'+esc(r[4])+'">'+esc(r[3])+'</a>' : esc(r[3]))+'</span></li>'; }).join("") + '</ul>');
  if(p.im) h += sec("Pictures", '<div class="pl-ims">' + p.im.filter(function(i){ return IMG[i]; }).map(function(i){ var m = IMG[i]; return '<button type="button" class="pl-im" data-img="'+esc(i)+'" aria-label="'+esc(m.t)+'"><img src="'+esc(m.src)+'" alt="" loading="lazy" decoding="async"><span>'+esc(m.t)+'</span></button>'; }).join("") + '</div>');
  M.innerHTML = h;
}

/* ---------- route and events ---------- */
function route(){
  if(location.hash.indexOf("#ref-places") !== 0) return;
  var k = decodeURIComponent(location.hash.slice(1)).split("~")[1];
  if(k && P[k]){ show(k); window.scrollTo(0, 0); } else list();
}
A.addEventListener("input", function(e){ if(e.target.id === "plQ"){ st.q = e.target.value; var pos = e.target.selectionStart; list(); var i = $("#plQ"); i.focus(); try{ i.setSelectionRange(pos, pos); }catch(x){} } });
A.addEventListener("click", function(e){
  var r = e.target.closest("[data-plr]"); if(r){ st.r = +r.dataset.plr; list(); return; }
  if(e.target.closest("[data-plclear]")){ st.q = ""; st.r = -1; list(); }
});
addEventListener("hashchange", function(){ setTimeout(route, 20); }); setTimeout(route, 50);
/* other pages can find a place by name: HCCPlaces.find("Nicaea") → "nicaea" */
window.HCCPlaces = {find: function(name){ var n = norm(name); for(var k in P){ if(norm(P[k].n) === n || (P[k].aka || []).some(function(a){ return norm(a) === n; })) return k; } return null; }};
})();
