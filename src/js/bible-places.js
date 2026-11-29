(function(){
"use strict";
/* The Bible: "Map of this chapter". Every place named in the chapter being read (or the whole book), on one map,
   numbered in the order the text first names them. Tap a pin or a row to see where the place is named, open its
   profile (people and places directory) or jump to the verse. Data: site/bible/names.js (STEPBible TIPNR, CC BY 4.0;
   locations from OpenBible.info, often approximate). */
var X = window.HCCBibleX; if(!X) return;
var $ = function(s,r){ return (r||document).querySelector(s); };
var esc = X.esc, st = X.st, view = X.view;
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
var sel = "";

X.XMODE.places = function(){
  view.innerHTML = '<h3 class="bib-h">'+esc(t("Map of this chapter"))+'</h3><div class="bib-load"><span></span><span></span><span></span></div>';
  X.script("bible/names.js", function(){ return !!X.NAMES(); }, function(ok){
    if(X.mode() !== "places") return;
    if(!ok){ view.innerHTML = '<p class="vs-none">The map could not be loaded.</p>'; return; }
    draw();
  });
};
function collect(){
  var N = X.NAMES(), idx = X.namesIndex(), ob = X.origBook(st.b) || st.b, whole = st.plb === "book";
  var ch = X.engCh(st.ed, st.b, st.c), pre = whole ? null : ob + ch + ":", found = {}, order = [];
  Object.keys(idx).forEach(function(r){
    var m = r.match(/^([1-3A-Z]{3})(\d+):(\d+)$/); if(!m || m[1] !== ob) return;
    if(pre && r.indexOf(pre) !== 0) return;
    idx[r].forEach(function(h){ if(h[0] !== "l") return; var f = found[h[1]]; if(!f){ f = found[h[1]] = {id: h[1], x: N.l[h[1]], refs: []}; order.push(f); } f.refs.push([+m[2], +m[3]]); });
  });
  order.forEach(function(f){ f.refs.sort(function(a, b){ return a[0] - b[0] || a[1] - b[1]; }); });
  order.sort(function(a, b){ return a.refs[0][0] - b.refs[0][0] || a.refs[0][1] - b.refs[0][1]; });
  return order;
}
function draw(){
  var list = collect(), whole = st.plb === "book", name = X.shortName(st.ed, st.b), on = list.filter(function(f){ return f.x && f.x.g; }), off = list.filter(function(f){ return !(f.x && f.x.g); });
  var head = '<h3 class="bib-h">'+esc(t("Map of this chapter"))+'</h3><div class="cm-chips" role="group" aria-label="'+esc(t("Show"))+'"><button type="button" class="chip" data-plb="ch" aria-pressed="'+(!whole)+'">'+esc(name)+' '+st.c+'</button><button type="button" class="chip" data-plb="book" aria-pressed="'+whole+'">'+esc(t("The whole book"))+'</button></div>';
  if(!list.length){ view.innerHTML = head + '<p class="vs-none">'+esc(t("No place is named in"))+' '+esc(whole ? name : name + " " + st.c)+'. '+'<button type="button" class="btn-sm" data-plb="book">'+esc(t("Show the whole book"))+'</button></p>'; return; }
  var pts = on.map(function(f){ return X.geoXY(f.x.g); }), xs = pts.map(function(p){ return p[0]; }), ys = pts.map(function(p){ return p[1]; });
  var map = "";
  if(pts.length){
    var x0 = Math.min.apply(null, xs), x1 = Math.max.apply(null, xs), y0 = Math.min.apply(null, ys), y1 = Math.max.apply(null, ys);
    var w = Math.max(70, (x1 - x0) * 1.3 + 24), h = Math.max(52, (y1 - y0) * 1.3 + 24); if(w / h > 1.8) h = w / 1.8; if(h / w > 1.1) w = h / 1.1;
    var cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, r = w / 120, fs = w / 40;
    map = '<figure class="nm-map pl-map'+(on.length <= 4 ? " few" : "")+'"><svg viewBox="'+(cx - w/2).toFixed(1)+' '+(cy - h/2).toFixed(1)+' '+w.toFixed(1)+' '+h.toFixed(1)+'" role="group" aria-label="'+esc(t("Map of the places named"))+'"><use href="#landR" class="land"/>' +
      on.map(function(f, i){ var p = pts[i], n = list.indexOf(f) + 1;
        return '<g class="pl-pin'+(sel === f.id ? " on" : "")+'" data-plid="'+esc(f.id)+'" tabindex="0" role="button" aria-label="'+n+'. '+esc(f.x.n)+'"><circle cx="'+p[0].toFixed(2)+'" cy="'+p[1].toFixed(2)+'" r="'+(r * 2).toFixed(2)+'" class="nm-halo"/><circle cx="'+p[0].toFixed(2)+'" cy="'+p[1].toFixed(2)+'" r="'+r.toFixed(2)+'" class="nm-pin"/><text x="'+(p[0] + r * 1.6).toFixed(2)+'" y="'+(p[1] - r * 1.2).toFixed(2)+'" font-size="'+fs.toFixed(2)+'"><tspan>'+n+'</tspan><tspan class="pl-lab"> '+esc(f.x.n)+'</tspan></text></g>'; }).join("") +
      '</svg><figcaption>'+on.length+' '+esc(t(on.length === 1 ? "place on the map" : "places on the map"))+(off.length ? ' · '+off.length+' '+esc(t("without a known location"))+'' : "")+'</figcaption></figure>';
  }
  function rowHTML(f){ var n = list.indexOf(f) + 1, x = f.x || {n: f.id.split("@")[0]};
    return '<li class="pl-row'+(sel === f.id ? " on" : "")+'" id="pl-'+esc(f.id.replace(/[^\w-]/g, "_"))+'"><p class="pl-h"><b>'+n+'</b> <button type="button" class="pl-name" data-nid="'+esc(f.id)+'">'+esc(x.n)+'</button>'+(x.area ? ' <small>'+esc(x.area)+'</small>' : "")+'</p>' +
      (x.b || x.s ? '<p class="pl-d">'+esc(x.b || x.s)+'</p>' : "") +
      '<p class="pl-refs">'+f.refs.slice(0, 24).map(function(r){ return '<button type="button" class="chip" data-plgo="'+r[0]+'~'+r[1]+'">'+(whole ? r[0] + ":" : "v. ")+r[1]+'</button>'; }).join("")+(f.refs.length > 24 ? ' <small>+'+(f.refs.length - 24)+'</small>' : "")+'</p></li>'; }
  view.innerHTML = head + map + '<ol class="pl-list">' + on.concat(off).map(rowHTML).join("") + '</ol>' +
    '<p class="vs-cite">Places: STEPBible.org TIPNR (Tyndale House, Cambridge), CC BY 4.0. Locations follow OpenBible.info and are often approximate or debated; some places cannot be located at all.</p>';
}
function pick(id){
  sel = sel === id ? "" : id;
  Array.prototype.forEach.call(view.querySelectorAll(".pl-pin, .pl-row"), function(el){ el.classList.toggle("on", !!sel && (el.dataset.plid === sel || el.id === "pl-" + sel.replace(/[^\w-]/g, "_"))); });
  var g = sel && view.querySelector('.pl-pin[data-plid="'+sel.replace(/"/g, '\\"')+'"]'); if(g) g.parentNode.appendChild(g);
  var row = sel && document.getElementById("pl-" + sel.replace(/[^\w-]/g, "_")); if(row) row.scrollIntoView({block: "nearest", behavior: "smooth"});
}
view.addEventListener("click", function(e){
  if(X.mode() !== "places") return;
  var b;
  if((b = e.target.closest("[data-plb]"))){ st.plb = b.dataset.plb; sel = ""; X.save(); draw(); return; }
  if((b = e.target.closest(".pl-pin"))){ pick(b.dataset.plid); return; }
  if((b = e.target.closest("[data-plgo]"))){ var p = b.dataset.plgo.split("~"); X.goEng(X.origBook(st.b) || st.b, +p[0], +p[1]); return; }
});
view.addEventListener("keydown", function(e){ var g = e.target.closest && e.target.closest(".pl-pin"); if(g && (e.key === "Enter" || e.key === " ")){ e.preventDefault(); pick(g.dataset.plid); } });

/* the chip in the tools strip, after "People & places" */
var tools = $("#bibTools");
if(tools && !$('[data-act="places"]', tools)){
  var b = document.createElement("button"); b.type = "button"; b.dataset.act = "places"; b.setAttribute("aria-pressed", "false"); b.textContent = "Map of this chapter";
  var after = $('[data-act="names"]', tools); if(after && after.nextSibling) tools.insertBefore(b, after.nextSibling); else tools.appendChild(b);
}
/* the verse sheet already lists the places in a verse; a link from there opens the map of its chapter */
})();
