(function(){
"use strict";
/* Flow (December 2026): how moving around the app feels, after the patterns of daily-prayer apps.
   1. Each tab keeps its own place: leaving Library on a Father's page and coming back opens that page again, where
      you left it. Tapping the tab you are on goes to its first page, and on its first page scrolls to the top.
   2. Pages change with a short animated transition (View Transitions): forward slides in from the reading side,
      back slides the other way, a tab switch cross-fades. The top bar and tab bar stay still. Off with reduced motion
      or where the browser has no View Transitions.
   3. Bottom sheets on phones (verse panel, pickers, dialogs) can be pulled down to close. */
var U = window.HCCUtil || {}, body = document.body, root = document.documentElement;
var reduce = matchMedia("(prefers-reduced-motion: reduce)"), phone = matchMedia("(max-width: 760px)");
function id(h){ return (h || location.hash).replace(/^#/, "").split("~")[0] || "home"; }
function sec(h){ var N = window.HCCNav; return N && N.sectionOf ? N.sectionOf(id(h)) || "" : ""; }
var TABROOT = {home: "home", bible: "bible", pray: "prayers", library: "library", you: "you"};

/* ---------- page transitions ---------- */
var stack = [location.hash];
function kind(to){
  if(sec(to) !== sec(location.hash)) return "tab";
  return stack.length > 1 && stack[stack.length - 2] === to ? "back" : "fwd";
}
function go(to, after){
  if(to.charAt(0) !== "#") to = "#" + to;
  var same = id(to) === id(location.hash);
  function nav(done){
    var t = setTimeout(fin, 400);
    function fin(){ clearTimeout(t); removeEventListener("hashchange", fin); if(after) after(); if(done) done(); }
    addEventListener("hashchange", fin);
    location.hash = to;
  }
  if(same || !document.startViewTransition || reduce.matches || location.hash === to){ nav(); return; }
  root.dataset.vt = kind(to);
  var vt = document.startViewTransition(function(){ return new Promise(function(r){ nav(function(){ setTimeout(r, 0); }); }); });
  vt.ready.catch(function(){}); vt.updateCallbackDone.catch(function(){});
  vt.finished.then(function(){ delete root.dataset.vt; }, function(){ delete root.dataset.vt; });
}
addEventListener("hashchange", function(){
  var h = location.hash;
  if(stack[stack.length - 2] === h) stack.pop(); else if(stack[stack.length - 1] !== h) stack.push(h);
  if(stack.length > 60) stack.shift();
});
/* in-page links to another page (not a step within the same page, such as the next Bible chapter) */
document.addEventListener("click", function(e){
  if(e.defaultPrevented || e.button || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
  var a = e.target.closest && e.target.closest('a[href^="#"]'); if(!a || a.target || a.hasAttribute("download")) return;
  var h = a.getAttribute("href"); if(h.length < 2 || id(h) === id(location.hash) || !document.getElementById(id(h))) return;
  e.preventDefault(); go(h);
});

/* ---------- tabs keep their place ---------- */
var place = {};
try{ place = JSON.parse(sessionStorage.getItem("hcc.tabs") || "{}") || {}; }catch(err){}
var lastY = 0;
addEventListener("scroll", function(){ lastY = scrollY; }, {passive: true});
function remember(){ var s = sec(); if(s && TABROOT[s]){ place[s] = {h: location.hash || "#home", y: lastY}; try{ sessionStorage.setItem("hcc.tabs", JSON.stringify(place)); }catch(err){} } }
addEventListener("scroll", function(){ clearTimeout(remember.t); remember.t = setTimeout(remember, 150); }, {passive: true});
addEventListener("hashchange", function(){ lastY = 0; remember(); });
/* runs before the tab bar's own handler (capture), which still handles the tab the reader is on */
document.addEventListener("click", function(e){
  var b = e.target.closest && e.target.closest(".tabbar [data-sec]"); if(!b) return;
  var s = b.dataset.sec, now = sec(), to = TABROOT[s];
  if(!to || (now === "library" && s === "library" && body.classList.contains("ed21-series") && id() !== "series")) return; /* the tab bar opens the Series contents */
  e.stopPropagation(); e.preventDefault();
  try{ if(window.HCCApp && HCCApp.haptic) HCCApp.haptic("tick"); }catch(err){}
  body.classList.remove("navopen");
  if(now === s){
    if(id() === id(to)) scrollTo({top: 0, behavior: reduce.matches ? "auto" : "smooth"});
    else go(to);
    return;
  }
  var p = place[s];
  if(p && p.h && document.getElementById(id(p.h))) go(p.h, function(){ setTimeout(function(){ scrollTo(0, p.y || 0); }, 30); });
  else go(to);
}, true);

/* ---------- pull a bottom sheet down to close it (phones) ---------- */
var SHEET = ".vsheet:not(.docked), .bpick-in, .ed21-panel";
var GRIP = ".vs-head, .vs-tabs, .bpick-grab, .bpick-head, .ed21-ph, .ed21-panel > h3";
var CLOSE = '.vs-x, [data-pclose]:not(.bpick-bg), [data-sclose]:not(.bpick-bg), [data-dx]:not(.ed21-scrim), [aria-label="Close"]';
var drag = null;
document.addEventListener("touchstart", function(e){
  if(!phone.matches || e.touches.length !== 1) return;
  var s = e.target.closest(SHEET); if(!s || e.target.closest("input, textarea, select")) return;
  var scroller = e.target.closest(".vs-body, .bpick-body, .ed21-body");
  if(!e.target.closest(GRIP) && !(scroller && scroller.scrollTop <= 0)) return;
  drag = {s: s, y0: e.touches[0].clientY, x0: e.touches[0].clientX, dy: 0, on: false};
}, {passive: true});
document.addEventListener("touchmove", function(e){
  if(!drag) return;
  var dy = e.touches[0].clientY - drag.y0, dx = e.touches[0].clientX - drag.x0;
  if(!drag.on){ if(Math.abs(dx) > Math.abs(dy) || dy < 6){ if(dy < -6 || Math.abs(dx) > 10) drag = null; return; } drag.on = true; drag.s.style.transition = "none"; }
  drag.dy = Math.max(0, dy);
  drag.s.style.transform = "translateY(" + drag.dy + "px)";
}, {passive: true});
document.addEventListener("touchend", function(){
  if(!drag) return; var d = drag; drag = null; if(!d.on) return;
  var s = d.s, h = s.offsetHeight || 400;
  s.style.transition = "transform .22s cubic-bezier(.2,.8,.2,1)";
  if(d.dy > Math.min(120, h * .25)){
    s.style.transform = "translateY(" + h + "px)";
    setTimeout(function(){
      var scope = s.closest(".bpick, .ed21-dlg") || s, x = scope.querySelector(CLOSE);
      s.style.transition = ""; s.style.transform = "";
      if(x) x.click();
    }, 200);
  } else {
    s.style.transform = "";
    setTimeout(function(){ s.style.transition = ""; }, 240);
  }
});

window.HCCFlow = {go: go};
})();
