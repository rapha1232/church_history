/* The Maronite liturgy page (#ref-maronite): today's celebration and readings, and this year's season dates,
   from bible/maro.js through HCCReadings (bible.js). */
(function(){
"use strict";
var $ = function(s, r){ return (r || document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
var MON = ["Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"], DOW = ["Sun","Mon","Tue","Wed","Thu","Fri","Sat"];
function fmt(d){ return DOW[d.getDay()] + " " + d.getDate() + " " + MON[d.getMonth()]; }
function refBtn(r){
  var m = r.replace(/^or /, "").match(/^((?:[1-4] )?[A-Za-z]+\.? ?\d+)(?:[:.](\d+))?/), p = m && window.HCCBible && HCCBible.ref(m[1] + (m[2] ? ":" + m[2] : ""));
  return p ? '<button type="button" class="lc-ref" data-mrref="'+p.b+'~'+p.c+'~'+(p.v || 1)+'">'+esc(r)+'</button>' : '<span class="lc-ref">'+esc(r)+'</span>';
}
function day(label, d, x){
  if(!x) return "";
  return '<div class="mr-day"><p class="eyebrow">'+esc(label)+' · '+esc(fmt(d))+'</p><h4>'+esc(x.t || "—")+'</h4><p class="mr-season">'+esc(x.season)+'</p>' +
    (x.r.length ? '<p class="mr-refs">'+x.r.map(refBtn).join("")+'</p>' : "") + (x.alt ? '<p class="gd-note">Also remembered: '+esc(x.alt)+'</p>' : "") + '</div>';
}
var drawn = "";
function draw(){
  var box = $("#mrNow"); if(!box || !window.HCCReadings || !HCCReadings.maroYear) return;
  var now = new Date(), key = now.toDateString(); if(drawn === key) return; drawn = key;
  HCCReadings.maroYear(now.getFullYear(), function(days){
    if(!days){ box.innerHTML = '<p class="gd-note">The Maronite calendar data covers 2023 to 2040.</p>'; return; }
    var i = Math.round((Date.UTC(now.getFullYear(), now.getMonth(), now.getDate()) - Date.UTC(now.getFullYear(), 0, 1)) / 864e5), t = days[i], s = null;
    for(var k = i + 1; k < days.length && k < i + 8; k++) if(days[k].d.getDay() === 0){ s = days[k]; break; }
    box.innerHTML = '<div class="mr-days">' + day("Today", now, t) + (s ? day("Next Sunday", s.d, s) : "") + '</div>';
    /* this year's season dates in the table */
    var first = {}; days.forEach(function(x, n){ if(!n || x.season !== days[n - 1].season){ (first[x.season] = first[x.season] || []).push(x.d); } });
    var rows = document.querySelectorAll("#mrYear tbody tr"), names = ["Season of the Church", "Season of the Glorious Birth of Our Lord", "Season of the Glorious Epiphany", "Season of Great Lent", "Week of the Passion", "Season of the Glorious Resurrection", "Season of Glorious Pentecost", "Season of the Holy Cross"];
    /* the column the script adds is marked l10n-skip, so the table's own cells still match their translation (js/l10n.js);
       its dates are written in the reader's language */
    var th = $("#mrYear thead tr"); if(th && th.children.length === 2) th.insertAdjacentHTML("beforeend", '<th scope="col" class="l10n-skip">'+now.getFullYear()+'</th>');
    var lg = window.HCCSettings && HCCSettings.lang ? HCCSettings.lang() : "en", loc = {es: "es", pt: "pt-PT", fr: "fr", ar: "ar-LB-u-nu-latn"}[lg];
    var from = function(d){ var x = loc ? d.toLocaleDateString(loc, {day: "numeric", month: "long"}) : d.getDate() + "\u00a0" + MON[d.getMonth()]; return loc && HCCSettings.t ? HCCSettings.t("from {d}").replace("{d}", x) : "from " + x; };
    rows.forEach(function(r, n){ var ds = first[names[n]] || [], c = r.querySelector(".mr-when") || r.appendChild(document.createElement("td")); c.className = "mr-when l10n-skip"; c.textContent = ds.map(from).join(", "); });
  });
}
function route(){ if(location.hash.indexOf("#ref-maronite") === 0 || location.hash.indexOf("#mr-") === 0) setTimeout(draw, 60); }
addEventListener("hashchange", route); setTimeout(route, 120);
document.addEventListener("click", function(e){
  var b = e.target.closest("[data-mrref]"); if(b && window.HCCBible){ var p = b.dataset.mrref.split("~"); HCCBible.go(null, p[0], +p[1], +p[2]); return; }
  if(e.target.closest("[data-mropen]") && window.HCCReadings)HCCReadings.open(null, "maro");
});
})();
