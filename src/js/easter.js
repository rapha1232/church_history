(function(){
"use strict";
/* The date of Easter (#ref-easter, #ref-easter~<year>): how the Gregorian and Julian reckonings find Easter in any year,
   step by step, and a table of the coming years. The reckoning is the same as js/calendar.js (window.HCCCalendar). */
var A = document.getElementById("ref-easter"); if(!A) return;
var $ = function(s, r){ return (r || document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
var MON = ["January","February","March","April","May","June","July","August","September","October","November","December"];
var WD = ["Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday"];
/* in the reader's language: the wording from js/strings-more.js, the dates from the browser (Latin digits, the
   Levantine month names in Arabic) */
function lang(){ return window.HCCSettings && HCCSettings.lang ? HCCSettings.lang() : "en"; }
function tt(en, o){ var x = window.HCCSettings && HCCSettings.t ? HCCSettings.t(en) : en; return x.replace(/\{(\w+)\}/g, function(m, k){ return o && o[k] != null ? o[k] : m; }); }
var LOC = {es: "es", pt: "pt-PT", fr: "fr", ar: "ar-LB-u-nu-latn"};
function fmt(d, wd){
  var l = LOC[lang()];
  if(l){ try{ return d.toLocaleDateString(l, wd ? {weekday: "long", day: "numeric", month: "long"} : {day: "numeric", month: "long"}); }catch(e){} }
  return (wd ? WD[d.getDay()] + " " : "") + d.getDate() + " " + MON[d.getMonth()];
}
function addDays(d, n){ return new Date(d.getFullYear(), d.getMonth(), d.getDate() + n); }
function nextSunday(d){ return addDays(d, 7 - d.getDay()); }   // strictly after
function shift(y){ return Math.floor(y / 100) - Math.floor(y / 400) - 2; }   // days the Julian calendar lags

/* Gregorian: the anonymous algorithm, keeping the Paschal full moon it finds on the way */
function gregorian(y){
  var a = y % 19, b = Math.floor(y / 100), d = Math.floor(b / 4), f = Math.floor((b + 8) / 25), g = Math.floor((b - f + 1) / 3),
      h = (19 * a + b - d - g + 15) % 30;
  var pfm = addDays(new Date(y, 2, 21), h - (h === 29 || (h === 28 && a > 10) ? 1 : 0));
  return {golden: a + 1, pfm: pfm, easter: nextSunday(pfm)};
}
/* Julian: Meeus' algorithm. The full moon and Sunday are found on the Julian calendar, then moved to the civil one. */
function julian(y){
  var a = y % 19, d = (19 * a + 15) % 30, k = shift(y);
  var pfmJ = addDays(new Date(y, 2, 21), d);                 // a Julian date, written as if it were civil
  var easterJ = nextSunday(addDays(pfmJ, k));                // the weekday is real only after the shift
  return {golden: a + 1, pfmJ: pfmJ, pfm: addDays(pfmJ, k), easter: easterJ, easterJ: addDays(easterJ, -k), lag: k};
}
function weeks(a, b){ return Math.round((b - a) / 6048e5); }
function gap(g, j){ var w = weeks(g.easter, j.easter); return w === 0 ? tt("the same day") : w === 1 ? tt("one week later") : tt("{n} weeks later", {n: w}); }

var y0 = new Date().getFullYear(), year = y0;
function render(){
  var g = gregorian(year), j = julian(year), w = weeks(g.easter, j.easter);
  $("#eaCalc").innerHTML =
    '<p class="ea-y"><label for="eaY">'+esc(tt("Year"))+'</label> <input id="eaY" type="number" min="1583" max="4099" inputmode="numeric" value="'+year+'"> ' +
      '<button type="button" class="btn-sm" data-ea="-1" aria-label="'+esc(tt("Previous year"))+'">←</button><button type="button" class="btn-sm" data-ea="1" aria-label="'+esc(tt("Next year"))+'">→</button>' +
      (year !== y0 ? '<button type="button" class="btn-sm" data-ea="0">'+esc(tt("This year"))+'</button>' : "") + '</p>' +
    '<p class="ea-sum" aria-live="polite">'+tt("In {y} Western Easter is {g} and Orthodox Pascha is {j}: {gap}.", {y: year, g: '<b>'+esc(fmt(g.easter))+'</b>', j: '<b>'+esc(fmt(j.easter))+'</b>', gap: w === 0 ? '<b>'+esc(tt("the same day"))+'</b>' : esc(gap(g, j))})+'</p>' +
    '<div class="ea-cols">' +
      '<section class="ea-col"><h4>'+esc(tt("Gregorian reckoning"))+'</h4><p class="ea-who">'+esc(tt("Catholic, Protestant and Anglican churches; the Armenian Church; the Finnish Orthodox Church"))+'</p><ol>' +
        '<li><span>'+esc(tt("Golden number"))+'</span><b>'+g.golden+'</b><small>'+esc(tt("Year {n} of the 19-year lunar cycle ({y} mod 19, plus 1)", {n: g.golden, y: year}))+'</small></li>' +
        '<li><span>'+esc(tt("Equinox"))+'</span><b>'+esc(fmt(new Date(year, 2, 21)))+'</b><small>'+esc(tt("Fixed by rule"))+'</small></li>' +
        '<li><span>'+esc(tt("Paschal full moon"))+'</span><b>'+esc(fmt(g.pfm, true))+'</b><small>'+esc(tt("From the corrected lunar table of 1582"))+'</small></li>' +
        '<li><span>'+esc(tt("Easter"))+'</span><b>'+esc(fmt(g.easter, true))+'</b><small>'+esc(tt("The Sunday after the full moon"))+'</small></li></ol></section>' +
      '<section class="ea-col"><h4>'+esc(tt("Julian reckoning"))+'</h4><p class="ea-who">'+esc(tt("The Eastern Orthodox churches; the Coptic, Ethiopian and other Oriental Orthodox churches"))+'</p><ol>' +
        '<li><span>'+esc(tt("Golden number"))+'</span><b>'+j.golden+'</b><small>'+esc(tt("The same place in the same cycle"))+'</small></li>' +
        '<li><span>'+esc(tt("Equinox"))+'</span><b>'+esc(tt("{d} Julian", {d: fmt(new Date(year, 2, 21))}))+'</b><small>'+esc(tt("= {d} civil: the Julian calendar is {n} days behind", {d: fmt(addDays(new Date(year, 2, 21), j.lag)), n: j.lag}))+'</small></li>' +
        '<li><span>'+esc(tt("Paschal full moon"))+'</span><b>'+esc(tt("{d} Julian", {d: fmt(j.pfmJ)}))+'</b><small>'+esc(tt("= {d} civil, from the lunar table of the fourth century", {d: fmt(j.pfm, true)}))+'</small></li>' +
        '<li><span>'+esc(tt("Pascha"))+'</span><b>'+esc(fmt(j.easter, true))+'</b><small>'+esc(tt("= {d} Julian", {d: fmt(j.easterJ)}))+'</small></li></ol></section>' +
    '</div>' +
    '<p class="gd-note">'+esc(w === 0 ? tt("Both tables put the full moon in the same week, so both find the same Sunday.") :
      weeks(g.pfm, j.pfm) >= 3 ? tt("The Gregorian full moon falls after 21 March but before the Julian equinox ({d}), so the Julian reckoning waits for the next moon.", {d: fmt(addDays(new Date(year, 2, 21), j.lag))}) :
      tt("Both reckonings find the same moon, but the Julian table puts it a few days later, past the Gregorian Easter Sunday."))+'</p>' +
    '<p><a href="#ref-calendar">'+esc(tt("Every movable feast, in Saints and feasts"))+'</a></p>';
}
function years(){
  var rows = [], same = 0, from = y0, to = y0 + 24;
  for(var y = from; y <= to; y++){ var g = gregorian(y), j = julian(y), w = weeks(g.easter, j.easter); if(!w) same++;
    rows.push('<tr'+(w === 0 ? ' class="ea-same"' : "")+'><th scope="row"><a href="#ref-easter~'+y+'">'+y+'</a></th><td>'+esc(fmt(g.easter))+'</td><td>'+esc(fmt(j.easter))+'</td><td>'+esc(w === 0 ? tt("Together") : gap(g, j))+'</td></tr>'); }
  $("#eaYears").innerHTML = '<p>'+esc(tt("From {a} to {b}, the churches keep Easter together in {n} years out of {t}.", {a: from, b: to, n: same, t: to - from + 1}))+'</p>' +
    '<div class="ea-tw"><table class="ea-t"><thead><tr><th scope="col">'+esc(tt("Year"))+'</th><th scope="col">'+esc(tt("Western Easter"))+'</th><th scope="col">'+esc(tt("Orthodox Pascha"))+'</th><th scope="col">'+esc(tt("Pascha is"))+'</th></tr></thead><tbody>' + rows.join("") + '</tbody></table></div>';
}
function set(y){ if(y >= 1583 && y <= 4099 && y !== year){ year = y; render(); } }
A.addEventListener("click", function(e){ var b = e.target.closest("[data-ea]"); if(!b) return; var d = +b.dataset.ea; set(d ? year + d : y0); var i = $("#eaY"); if(i) i.focus(); });
A.addEventListener("change", function(e){ if(e.target.id === "eaY") set(+e.target.value); });
function route(){
  if(location.hash.indexOf("#ref-easter") !== 0) return;
  var m = location.hash.match(/^#ref-easter~(\d{4})$/);
  if(m){ set(+m[1]); setTimeout(function(){ var s = $("#ea-calc"); if(s) s.scrollIntoView({block: "start"}); }, 60); }
}
render(); years();
addEventListener("hcc:l10n", function(){ render(); years(); });   /* the reader's language is ready, or gone */
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 60);
window.HCCEaster = {gregorian: gregorian, julian: julian};
})();
