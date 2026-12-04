(function(){
"use strict";
/* Cite this page (the "Cite" button next to Print on every episode and reference page): the page's citation in
   Chicago, MLA and APA style and as BibTeX, with a stable link to the web app. */
var $ = function(s, r){ return (r || document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
function toast(m){ if(window.HCCToast) HCCToast(m); }
var WEB = "https://rapha1232.github.io/church_history/", SITE = "History of the Christian Church";
var SEASONS = window.__SEASONS__ || [], EP = window.__EP__ || {};
var MON = ["January","February","March","April","May","June","July","August","September","October","November","December"];

/* what is being cited: the page, its season (for an episode), and its address */
function info(a){
  var title = (a.dataset.title || (a.querySelector("h1,h2") || {}).textContent || "").trim(), id = a.id, sea = null;
  var sub = location.hash.slice(1).split("~"); var key = sub[0] === id && sub.length > 1 ? location.hash.slice(1) : id;
  SEASONS.forEach(function(s){ if(s.id === id || (s.e || []).indexOf(id) >= 0) sea = s; });
  var part = sea && sea.id !== id ? sea.l + ": " + sea.t : "";
  if(!sea && /^p[34]-/.test(id)){ var v = document.getElementById(id.slice(0, 2) === "p3" ? "vol-p3" : "vol-p4"); if(v && id.indexOf("vol-") < 0) part = (v.dataset.title || "").trim(); }
  /* a sub-page (a place, a writer, a text) names itself in its own heading */
  var h3 = sub.length > 1 && a.querySelector(".pl-title, .wr-title, .ft-title");
  if(h3 && h3.textContent.trim()){ part = title; title = h3.textContent.trim(); }
  return {title: title, part: part, url: WEB + "#" + key, id: key.replace(/[^\w]+/g, "-")};
}
function styles(c){
  var d = new Date(), day = d.getDate(), mon = MON[d.getMonth()], y = d.getFullYear(), iso = d.toISOString().slice(0, 10);
  var mla = mon.length > 4 ? mon.slice(0, 3) + "." : mon, T = esc(c.title), U = esc(c.url);
  return [
    ["Chicago", "“" + T + ".” In <i>" + SITE + "</i>" + (c.part ? ", " + esc(c.part) : "") + ". Accessed " + mon + " " + day + ", " + y + ". " + U + ".",
      "“" + c.title + ".” In " + SITE + (c.part ? ", " + c.part : "") + ". Accessed " + mon + " " + day + ", " + y + ". " + c.url + "."],
    ["MLA", "“" + T + ".” <i>" + SITE + "</i>, " + U + ". Accessed " + day + " " + mla + " " + y + ".",
      "“" + c.title + ".” " + SITE + ", " + c.url + ". Accessed " + day + " " + mla + " " + y + "."],
    ["APA", SITE + ". (n.d.). <i>" + T + "</i>. Retrieved " + mon + " " + day + ", " + y + ", from " + U,
      SITE + ". (n.d.). " + c.title + ". Retrieved " + mon + " " + day + ", " + y + ", from " + c.url],
    ["BibTeX", null, "@misc{hcc-" + c.id + ",\n  title        = {" + c.title.replace(/[{}]/g, "") + "},\n  howpublished = {" + SITE + (c.part ? ", " + c.part.replace(/[{}]/g, "") : "") + "},\n  url          = {" + c.url + "},\n  note         = {Accessed " + iso + "}\n}"]
  ];
}
var dlg = null, last = null;
function open(btn){
  var a = $("main > article.active"); if(!a) return; last = btn;
  var c = info(a), S = styles(c);
  if(!dlg){
    dlg = document.createElement("dialog"); dlg.className = "cite-dlg"; dlg.setAttribute("aria-labelledby", "citeH");
    document.body.appendChild(dlg);
    dlg.addEventListener("click", function(e){
      if(e.target === dlg || e.target.closest("[data-cx]")){ dlg.close(); return; }
      var b = e.target.closest("[data-cc]"); if(!b) return;
      var txt = b.dataset.cc === "link" ? dlg.dataset.url : dlg.querySelectorAll(".cite-raw")[+b.dataset.cc].textContent;
      try{ navigator.clipboard.writeText(txt).then(function(){ toast(t("Citation copied")); }, function(){ prompt("Copy:", txt); }); }catch(x){ prompt("Copy:", txt); }
    });
    /* focus back where Cite was chosen: the button, or the "⋯" button of the menu it was in */
    dlg.addEventListener("close", function(){ var m = last && last.closest(".ed21-more"), to = m ? m.querySelector(".ed21-morebtn") : last; if(to && to.focus) to.focus({preventScroll: true}); });
  }
  dlg.dataset.url = c.url;
  dlg.innerHTML = '<div class="cite-in"><div class="cite-top"><h2 id="citeH">'+esc(t("Cite this page"))+'</h2><button type="button" class="btn-sm cite-x" data-cx="1" aria-label="'+esc(t("Close"))+'">✕</button></div>' +
    '<p class="cite-t">'+esc(c.title)+(c.part ? ' <span>· '+esc(c.part)+'</span>' : "")+'</p>' +
    S.map(function(s, i){ return '<section class="cite-s"><h3>'+s[0]+'</h3>' + (s[1] ? '<p class="cite-f">'+s[1]+'</p>' : "") +
      '<'+(s[1] ? 'p hidden' : 'pre')+' class="cite-raw">'+esc(s[2])+'</'+(s[1] ? 'p' : 'pre')+'><button type="button" class="btn-sm" data-cc="'+i+'">'+esc(t("Copy"))+' '+s[0]+'</button></section>'; }).join("") +
    '<p class="cite-link"><span>'+esc(c.url)+'</span><button type="button" class="btn-sm" data-cc="link">'+esc(t("Copy link"))+'</button></p>' +
    '<p class="cite-note">'+esc(t("Check the style guide your teacher or publisher uses; dates of access may not be needed."))+'</p></div>';
  dlg.showModal();
  var f = dlg.querySelector("[data-cc]"); if(f) f.focus();
}
document.addEventListener("click", function(e){ var b = e.target.closest(".ed21-cite"); if(b) open(b); });
window.HCCCite = {open: function(){ open(null); }, info: function(){ var a = $("main > article.active"); return a ? info(a) : null; }};
})();
