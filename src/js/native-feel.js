(function(){
"use strict";
/* Native feel (December 2026): small things the best phone apps do that a web page doesn't by default.
   1. Swipe back from the edge. A home-screen web app on iPhone has no browser back gesture, so on any page below a
      tab, a swipe from the reading edge pulls the page along with the finger and, past a third of the screen (or a
      quick flick), goes back as the back arrow does.
   2. The screen stays on while the hands are off it: while Listen reads aloud, and on the prayer beads and the
      Daily Office. Released when the reader leaves, and asked for again when the app comes back to the front.
   3. The browser's and the system's bar colour follows the reader's theme and look. */
var body = document.body, root = document.documentElement;
var reduce = matchMedia("(prefers-reduced-motion: reduce)");

/* ---------- 1. swipe back from the edge (iPhone home-screen app) ---------- */
var EDGE = 24, drag = null, main = document.querySelector("main");
function standalone(){ return navigator.standalone === true || root.classList.contains("nf-edge"); } /* nf-edge: tests */
function rtl(){ return root.dir === "rtl"; }
document.addEventListener("touchstart", function(e){
  drag = null;
  if(!main || !standalone() || e.touches.length !== 1 || !body.classList.contains("hn-deep")) return;
  if(body.classList.contains("navopen") || body.classList.contains("vs-open") || document.querySelector(".bpick:not([hidden]), .ed21-dlg:not([hidden])")) return;
  var x = e.touches[0].clientX, w = innerWidth;
  if(rtl() ? x < w - EDGE : x > EDGE) return;
  drag = {x0: x, y0: e.touches[0].clientY, t0: Date.now(), dx: 0, on: false};
  e.stopPropagation(); /* the Bible's chapter swipe and carousels below should not see an edge swipe */
}, {capture: true, passive: true});
document.addEventListener("touchmove", function(e){
  if(!drag) return;
  var dx = (e.touches[0].clientX - drag.x0) * (rtl() ? -1 : 1), dy = e.touches[0].clientY - drag.y0;
  if(!drag.on){
    if(Math.abs(dy) > 12 && Math.abs(dy) > dx){ drag = null; return; }
    if(dx < 8) return;
    drag.on = true; main.style.transition = "none"; body.classList.add("nf-dragging");
  }
  drag.dx = Math.max(0, dx);
  main.style.transform = "translateX(" + (rtl() ? -drag.dx : drag.dx) + "px)";
}, {capture: true, passive: true});
function release(){
  if(!drag) return; var d = drag; drag = null; if(!d.on) return;
  var w = innerWidth, fast = d.dx > 60 && d.dx / Math.max(1, Date.now() - d.t0) > 0.5, go = d.dx > w / 3 || fast;
  var ms = reduce.matches ? 0 : 200;
  main.style.transition = "transform " + ms + "ms cubic-bezier(.2,.8,.2,1)";
  main.style.transform = go ? "translateX(" + (rtl() ? -w : w) + "px)" : "";
  setTimeout(function(){
    body.classList.remove("nf-dragging");
    if(go){
      var b = document.querySelector(".hn-back"); if(b) b.click();
      try{ if(window.HCCUtil) HCCUtil.haptic("tick"); }catch(err){}
      main.style.transition = "none"; main.style.transform = "";
      if(ms){ main.style.opacity = "0"; requestAnimationFrame(function(){ main.style.transition = "opacity " + ms + "ms"; main.style.opacity = ""; }); }
    }
    setTimeout(function(){ main.style.transition = ""; }, ms + 20);
  }, ms);
}
document.addEventListener("touchend", release, true);
document.addEventListener("touchcancel", release, true);

/* ---------- 2. keep the screen on while praying or listening ---------- */
var lock = null, asking = false;
function page(){ return (location.hash || "#home").slice(1).split("~")[0]; }
function wanted(){ return body.classList.contains("tts-open") || page() === "ref-counter" || page() === "ref-office"; }
function sync(){
  if(!navigator.wakeLock) return;
  var want = wanted() && document.visibilityState === "visible";
  if(want && !lock && !asking){
    asking = true;
    navigator.wakeLock.request("screen").then(function(l){
      asking = false; lock = l;
      l.addEventListener("release", function(){ if(lock === l) lock = null; });
      if(!wanted()) sync();
    }, function(){ asking = false; });
  } else if(!want && lock){ var l = lock; lock = null; l.release().catch(function(){}); }
}
addEventListener("hashchange", sync);
document.addEventListener("visibilitychange", sync);
new MutationObserver(sync).observe(body, {attributes: true, attributeFilter: ["class"]});
sync();

/* ---------- 3. bar colour follows the theme ---------- */
var meta = document.querySelector('meta[name="theme-color"]');
function tint(){
  var c = getComputedStyle(root).getPropertyValue("--paper").trim() || getComputedStyle(body).backgroundColor;
  if(!c) return;
  if(!meta){ meta = document.createElement("meta"); meta.name = "theme-color"; document.head.appendChild(meta); }
  if(meta.content !== c) meta.content = c;
}
new MutationObserver(tint).observe(root, {attributes: true, attributeFilter: ["data-theme", "data-look", "class"]});
matchMedia("(prefers-color-scheme: dark)").addEventListener("change", tint);
tint();

window.HCCNativeFeel = {awake: function(){ return !!lock; }};
})();
