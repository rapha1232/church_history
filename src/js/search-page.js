/* The search results page (#search~<words>[~<group>]): every result for the words, grouped, with chips to show one
   group and counts of pages (not passages). The address can be shared. It uses the same index and ranking as the
   dropdown under the search field (js/search.js), so the two always agree. Roadmap P1-09, audit UX-04. */
(function(){
"use strict";
var $ = function(s,r){ return (r||document).querySelector(s); };
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
var art = document.getElementById("search"), mount = $("#sxpRes"), inp = $("#sxpQ"), sum = $("#sxpSum"), form = $("#sxpForm");
if(!art || !mount || !window.HCCSearch) return;
var page = null;
function parse(){
  var h = location.hash.slice(1), p = h.split("~");
  if(p[0] !== "search") return null;
  var dec = function(x){ try{ return decodeURIComponent(x || ""); }catch(e){ return x || ""; } };
  return {q: dec(p[1]).trim(), f: dec(p[2])};
}
function addr(q, f){ return "#search~" + encodeURIComponent(q) + (f ? "~" + encodeURIComponent(f) : ""); }
function show(){
  var r = parse(); if(!r) return;
  if(inp && document.activeElement !== inp) inp.value = r.q;
  if(!r.q){ mount.innerHTML = ""; sum.textContent = t("Type a word, a name or a Bible reference."); return; }
  sum.textContent = t("Searching…");
  page = {q: r.q, f: r.f,
    filter: function(f){ history.replaceState(history.state, "", addr(r.q, f)); show(); var on = $('[data-sxf="' + f + '"]', mount); if(on) on.focus(); },
    done: function(counts, any){
      var f = mount.dataset.f || "";
      [].forEach.call(mount.querySelectorAll(".sx-g"), function(g){ g.hidden = !!f && g.dataset.sxg !== f; });
      var n = counts.reduce(function(a, c){ return a + (c[2] || 0); }, 0);
      sum.textContent = !any ? t("Nothing found. Try fewer words, or another spelling.") : n ? n + " " + (n === 1 ? t("page") : t("pages")) + " " + t("for") + " “" + r.q + "”" : t("Results for") + " “" + r.q + "”";
    }};
  setTimeout(function(){ HCCSearch.build(); HCCSearch.render(mount, page); }, 0);
}
mount.addEventListener("click", function(e){ if(page) HCCSearch.pick(e, mount, page); });
if(form) form.addEventListener("submit", function(e){ e.preventDefault(); var v = inp.value.trim(); if(v) location.hash = addr(v); });
addEventListener("hashchange", show);
show();
})();
