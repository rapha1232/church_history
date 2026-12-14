(function(){
"use strict";
/* Lazy pages. To start faster, the build (scripts/build_site.py) keeps the contents of every page but the home page
   as text in <script type="text/x-page"> inside its <article>, so the browser does not build their elements at start.
   A page becomes HTML the first time it is needed: when it is opened (js/router.js), searched (js/search.js), read
   from the Bible's "where this passage is discussed" (js/bible.js), or shown all together ("Read everything").
   The page the app opens at is made ready here, before any other script runs, so it is complete for all of them.

   HCCPages.ready(article|id)   make one page HTML (does nothing if it already is); returns the article
   HCCPages.all()               make every page HTML (for search and "read everything")
   HCCPages.owner(id)           the article that contains the element with this id (#fn-iv-6-2, #reg-Q16…)
   Each page made ready fires "hcc:page" on document, with the article as event.detail. */
var main = document.getElementById("main"); if(!main) return;
function src(a){ var s = a && a.firstElementChild; return s && s.tagName === "SCRIPT" && s.type === "text/x-page" ? s : null; }
/* a lazy page's text: in its <script>, or (the built app) in window.__PAGES__ from index.pages.js, a file of its own */
var P = window.__PAGES__ || {};
function text(a){ var s = src(a); return s ? s.textContent || P[a.id] || "" : null; }
function ready(a){
  if(typeof a === "string") a = document.getElementById(a);
  var s = src(a); if(!s) return a;
  var t = document.createElement("template"); t.innerHTML = text(a);
  a.replaceChild(t.content, s);
  try{ document.dispatchEvent(new CustomEvent("hcc:page", {detail: a})); }catch(e){}
  return a;
}
function all(){ Array.prototype.forEach.call(main.querySelectorAll(":scope > article"), ready); }
var lazyIds = null;
function owner(id){
  var el = document.getElementById(id); if(el) return el.closest("article");
  /* look in the pages not yet made HTML */
  var needle = 'id="' + id + '"', arts = main.querySelectorAll(":scope > article");
  for(var i = 0; i < arts.length; i++){ var x = text(arts[i]); if(x && x.indexOf(needle) >= 0) return arts[i]; }
  return null;
}
/* run fn(article) once the page's contents exist: now if they do, or when the page is first made HTML. For scripts that
   set up a page when the app starts (filters, saved choices): HCCPages.when("ref-texts", function(a){ ... }) */
function when(id, fn){
  var a = document.getElementById(id); if(!a) return;
  if(!src(a)){ fn(a); return; }
  var done = false;
  document.addEventListener("hcc:page", function(e){ if(!done && e.detail === a){ done = true; fn(a); } });
}
window.HCCPages = {ready: ready, all: all, owner: owner, when: when, lazy: function(a){ return !!src(typeof a === "string" ? document.getElementById(a) : a); }};

/* the page the app opens at, and printing (which shows only the open page) */
var h = location.hash.slice(1); try{ h = decodeURIComponent(h); }catch(e){}
var id = (h || "home").split("~")[0], a = document.getElementById(id);
if(a && a.tagName === "ARTICLE") ready(a); else if(h){ var o = owner(h); if(o) ready(o); }
})();
