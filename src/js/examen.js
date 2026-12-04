/* Examination of conscience (roadmap P2-06, F-33), at #ref-examen in the Pray tab. Three forms, each from a source
   that is in the public domain or is Scripture: the General Examen of St Ignatius of Loyola (Spiritual Exercises §43,
   in Father Elder Mullan's translation, New York 1914), the Ten Commandments (Exodus 20:1–17) and the Beatitudes
   (Matthew 5:3–12), the last two in the reader's default Bible edition. Each ends with prayers of confession from
   several traditions. Nothing the reader does here is stored: there is no text box and no record. Only the form last
   chosen is kept, as hcc.examen. */
(function(){
"use strict";
var $ = function(s,r){ return (r||document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
var KEY = "hcc.examen";
var IGN = [   /* Mullan (1914), "Method for making the General Examen", word for word */
  ["First Point", "The first Point is to give thanks to God our Lord for the benefits received."],
  ["Second Point", "The second, to ask grace to know our sins and cast them out."],
  ["Third Point", "The third, to ask account of our soul from the hour that we rose up to the present Examen, hour by hour, or period by period: and first as to thoughts, and then as to words, and then as to acts, in the same order as was mentioned in the Particular Examen."],
  ["Fourth Point", "The fourth, to ask pardon of God our Lord for the faults."],
  ["Fifth Point", "The fifth, to purpose amendment with His grace."]
];
var FORMS = {
  ignatius: {t: "The General Examen", by: "St Ignatius of Loyola", src: "Spiritual Exercises §43, translated by Father Elder Mullan, S.J. (New York, 1914)"},
  commandments: {t: "The Ten Commandments", by: "Exodus 20:1–17", ref: "Exodus 20:1-17", src: "Read slowly; stop at each commandment and ask where your life has kept it and where it has not. Churches number the commandments differently, so no numbers are shown."},
  beatitudes: {t: "The Beatitudes", by: "Matthew 5:3–12", ref: "Matthew 5:3-12", src: "Read slowly; stop at each blessing and ask where it is, and is not, true of you."}
};
var ORDER = ["ignatius", "commandments", "beatitudes"];
/* prayers of confession from several traditions (ids in data/PRAYERS.json); only those present are offered */
var CONF = ["general-confession", "act-of-contrition", "ephrem", "jesus-prayer"];
var cur = "ignatius";
try{ var k = localStorage.getItem(KEY); if(FORMS[k]) cur = k; }catch(e){}

var art = document.getElementById("ref-examen"), mount = art && $("#exMount", art);
function render(){
  if(!mount) return;
  var F = FORMS[cur], P = window.HCCPrayers;
  var h = '<div class="chips ex-forms" role="group" aria-label="' + esc(t("Form of the examen")) + '">' + ORDER.map(function(k){
      return '<button type="button" class="chip" data-exf="' + k + '" aria-pressed="' + (k === cur) + '">' + esc(t(FORMS[k].t)) + '</button>'; }).join("") + '</div>' +
    '<section class="ex-body" aria-labelledby="exH"><h3 id="exH">' + esc(t(F.t)) + '</h3><p class="ex-by">' + esc(F.by) + '</p>';
  if(cur === "ignatius") h += '<ol class="ex-pts">' + IGN.map(function(p){ return '<li><b>' + esc(t(p[0])) + '.</b> ' + esc(p[1]) + '</li>'; }).join("") + '</ol><p class="ex-end">Our Father.</p><p class="pr-ed">' + esc(F.src) + '</p>';
  else h += '<p class="ex-how">' + esc(t(F.src)) + '</p><div class="ex-text"><div class="bib-load"><span></span><span></span><span></span></div></div>';
  h += '</section>';
  var conf = P ? CONF.filter(function(id){ return P.get(id); }) : [];
  if(conf.length) h += '<section class="ex-conf" aria-labelledby="exCH"><h3 id="exCH">' + esc(t("Then pray")) + '</h3><ul>' + conf.map(function(id){ var p = P.get(id);
      return '<li><button type="button" class="ex-pr" data-expr="' + esc(id) + '" aria-expanded="false"><b>' + esc(p.t) + '</b><small>' + esc(p.src || "") + '</small></button><div class="ex-prx" hidden></div></li>'; }).join("") + '</ul></section>';
  h += '<p class="bd-cite">' + esc(t("Nothing here is saved or sent anywhere. There is no place to write, so what you call to mind stays between you and God.")) + '</p>';
  mount.innerHTML = h;
  if(F.ref){ var B = window.HCCBible, r = B && B.ref && B.ref(F.ref), x = $(".ex-text", mount), mine = cur;
    if(r && B.text) B.text(r, function(o){ if(cur !== mine || !x) return; x.innerHTML = o ? '<p>' + esc(o.text.replace(/\[([^\]]{1,80})\]/g, "$1")) + '</p><p class="pr-ed">' + esc(o.label) + ' · ' + esc(o.ed) + '</p>' : '<p>' + esc(F.by) + '</p>'; });
    else if(x) x.innerHTML = '<p>' + esc(F.by) + '</p>'; }
}
if(mount){
  mount.addEventListener("click", function(e){
    var b = e.target.closest("[data-exf]");
    if(b){ cur = b.dataset.exf; try{ localStorage.setItem(KEY, cur); }catch(err){} render(); var nb = $('[data-exf="' + cur + '"]', mount); if(nb) nb.focus(); return; }
    b = e.target.closest("[data-expr]"); if(!b) return;
    var box = b.nextElementSibling, on = b.getAttribute("aria-expanded") === "true", P = window.HCCPrayers, p = P && P.get(b.dataset.expr);
    b.setAttribute("aria-expanded", String(!on)); box.hidden = on;
    if(!on && p && !box.innerHTML) P.html(p, function(x){ box.innerHTML = x; });
  });
}
function route(){ if(location.hash === "#ref-examen") render(); }
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 80);
})();
