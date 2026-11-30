(function(){
"use strict";
/* The date of Easter (#ref-easter, #ref-easter~<year>): how the Gregorian and Julian reckonings find Easter in any year,
   step by step, and a table of the coming years. The reckoning is the same as js/calendar.js (window.HCCCalendar). */
var A = document.getElementById("ref-easter"); if(!A) return;
var $ = function(s, r){ return (r || document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
var MON = ["January","February","March","April","May","June","July","August","September","October","November","December"];
var WD = ["Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday"];
function fmt(d, wd){ return (wd ? WD[d.getDay()] + " " : "") + d.getDate() + " " + MON[d.getMonth()]; }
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
function gap(g, j){ var w = weeks(g.easter, j.easter); return w === 0 ? "the same day" : w === 1 ? "one week later" : w + " weeks later"; }

var y0 = new Date().getFullYear(), year = y0;
function render(){
  var g = gregorian(year), j = julian(year), w = weeks(g.easter, j.easter);
  $("#eaCalc").innerHTML =
    '<p class="ea-y"><label for="eaY">Year</label> <input id="eaY" type="number" min="1583" max="4099" inputmode="numeric" value="'+year+'"> ' +
      '<button type="button" class="btn-sm" data-ea="-1" aria-label="Previous year">←</button><button type="button" class="btn-sm" data-ea="1" aria-label="Next year">→</button>' +
      (year !== y0 ? '<button type="button" class="btn-sm" data-ea="0">This year</button>' : "") + '</p>' +
    '<p class="ea-sum" aria-live="polite">In '+year+' Western Easter is <b>'+esc(fmt(g.easter))+'</b> and Orthodox Pascha is <b>'+esc(fmt(j.easter))+'</b>: '+(w === 0 ? "<b>the same day</b>." : esc(gap(g, j)) + ".")+'</p>' +
    '<div class="ea-cols">' +
      '<section class="ea-col"><h4>Gregorian reckoning</h4><p class="ea-who">Catholic, Protestant and Anglican churches; the Armenian Church; the Finnish Orthodox Church</p><ol>' +
        '<li><span>Golden number</span><b>'+g.golden+'</b><small>Year '+g.golden+' of the 19-year lunar cycle ('+year+' mod 19, plus 1)</small></li>' +
        '<li><span>Equinox</span><b>21 March</b><small>Fixed by rule</small></li>' +
        '<li><span>Paschal full moon</span><b>'+esc(fmt(g.pfm, true))+'</b><small>From the corrected lunar table of 1582</small></li>' +
        '<li><span>Easter</span><b>'+esc(fmt(g.easter, true))+'</b><small>The Sunday after the full moon</small></li></ol></section>' +
      '<section class="ea-col"><h4>Julian reckoning</h4><p class="ea-who">The Eastern Orthodox churches; the Coptic, Ethiopian and other Oriental Orthodox churches</p><ol>' +
        '<li><span>Golden number</span><b>'+j.golden+'</b><small>The same place in the same cycle</small></li>' +
        '<li><span>Equinox</span><b>21 March Julian</b><small>= '+esc(fmt(addDays(new Date(year, 2, 21), j.lag)))+' civil: the Julian calendar is '+j.lag+' days behind</small></li>' +
        '<li><span>Paschal full moon</span><b>'+esc(fmt(j.pfmJ))+' Julian</b><small>= '+esc(fmt(j.pfm, true))+' civil, from the lunar table of the fourth century</small></li>' +
        '<li><span>Pascha</span><b>'+esc(fmt(j.easter, true))+'</b><small>= '+esc(fmt(j.easterJ))+' Julian</small></li></ol></section>' +
    '</div>' +
    '<p class="gd-note">'+(w === 0 ? "Both tables put the full moon in the same week, so both find the same Sunday." :
      weeks(g.pfm, j.pfm) >= 3 ? "The Gregorian full moon falls after 21 March but before the Julian equinox ("+esc(fmt(addDays(new Date(year, 2, 21), j.lag)))+"), so the Julian reckoning waits for the next moon." :
      "Both reckonings find the same moon, but the Julian table puts it a few days later, past the Gregorian Easter Sunday.")+'</p>' +
    '<p><a href="#ref-calendar">Every movable feast, in Saints and feasts</a></p>';
}
function years(){
  var rows = [], same = 0, from = y0, to = y0 + 24;
  for(var y = from; y <= to; y++){ var g = gregorian(y), j = julian(y), w = weeks(g.easter, j.easter); if(!w) same++;
    rows.push('<tr'+(w === 0 ? ' class="ea-same"' : "")+'><th scope="row"><a href="#ref-easter~'+y+'">'+y+'</a></th><td>'+esc(fmt(g.easter))+'</td><td>'+esc(fmt(j.easter))+'</td><td>'+esc(w === 0 ? "Together" : gap(g, j))+'</td></tr>'); }
  $("#eaYears").innerHTML = '<p>From '+from+' to '+to+', the churches keep Easter together in '+same+' years out of '+(to - from + 1)+'.</p>' +
    '<div class="ea-tw"><table class="ea-t"><thead><tr><th scope="col">Year</th><th scope="col">Western Easter</th><th scope="col">Orthodox Pascha</th><th scope="col">Pascha is</th></tr></thead><tbody>' + rows.join("") + '</tbody></table></div>';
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
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 60);
window.HCCEaster = {gregorian: gregorian, julian: julian};
})();
