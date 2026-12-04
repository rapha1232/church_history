(function(){
"use strict";
/* What the churches teach (#ref-traditions, built by tools/traditions.py): chips choose which traditions are shown,
   so two or three can be compared side by side. The choice is kept on this device. */
var $$ = function(s,r){ return Array.prototype.slice.call((r||document).querySelectorAll(s)); };
var a = document.getElementById("ref-traditions"); if(!a) return;
var off = {}; try{ off = JSON.parse(localStorage.getItem("hcc.trf") || "{}") || {}; }catch(e){}
function apply(){
  $$("[data-trf]", a).forEach(function(b){ b.setAttribute("aria-pressed", String(!off[b.dataset.trf])); });
  $$(".tr-row", a).forEach(function(r){ r.hidden = !!off[r.dataset.trad]; });
}
a.addEventListener("click", function(e){
  var b = e.target.closest("[data-trf]"); if(!b) return;
  var k = b.dataset.trf, shown = $$("[data-trf]", a).filter(function(x){ return !off[x.dataset.trf]; }).length;
  if(!off[k] && shown === 1){ off = {}; } else off[k] = !off[k];
  try{ localStorage.setItem("hcc.trf", JSON.stringify(off)); }catch(err){}
  apply();
});
/* the page may be lazy (js/pages-lazy.js): apply the saved choice once its contents exist */
if(window.HCCPages) HCCPages.when("ref-traditions", apply); else apply();
})();
