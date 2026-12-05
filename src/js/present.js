/* Presentation mode (roadmap P3-05, F-43 class mode): one thing at a time, large, for projecting to a class.
   HCCPresent.open({title, slides: [{k, h, body, foot}]}): k is a small label, h the heading, body plain text (paragraphs
   split on blank lines) and foot a source line. Arrow keys, Page Up/Down, Space or a tap on either half move between
   slides; Escape closes. It asks the browser for full screen and works without it.
   Used by: a study ("Present" in its tools), the Bible (from a verse, the rest of the chapter, a few verses a slide),
   and "Full screen" on the interactive timeline and the Bible map (HCCPresent.full(el)). */
(function(){
"use strict";
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
var ov = null, S = [], i = 0, back = null;
function paras(t){ return String(t || "").split(/\n\s*\n/).map(function(p){ return p.trim() ? '<p>' + esc(p.trim()).replace(/\n/g, "<br>") + '</p>' : ""; }).join(""); }
function draw(){
  var s = S[i] || {};
  ov.querySelector(".pz-slide").innerHTML = (s.k ? '<p class="pz-k">' + esc(s.k) + '</p>' : "") + (s.h ? '<h2 class="pz-h" id="pzH">' + esc(s.h) + '</h2>' : "") +
    '<div class="pz-body' + ((s.body || "").length > 600 ? " long" : "") + '">' + paras(s.body) + (s.list ? '<ol>' + s.list.map(function(x){ return '<li>' + esc(x) + '</li>'; }).join("") + '</ol>' : "") + '</div>' + (s.foot ? '<p class="pz-foot">' + esc(s.foot) + '</p>' : "");
  ov.querySelector(".pz-n").textContent = (i + 1) + " / " + S.length;
  ov.querySelector("[data-pz='-1']").disabled = i === 0; ov.querySelector("[data-pz='1']").disabled = i === S.length - 1;
}
function go(d){ var n = Math.max(0, Math.min(S.length - 1, i + d)); if(n !== i){ i = n; draw(); } }
function close(){
  if(!ov) return; ov.hidden = true; document.body.classList.remove("pz-on");
  try{ if(document.fullscreenElement) document.exitFullscreen(); }catch(e){}
  if(back && back.focus) try{ back.focus({preventScroll: true}); }catch(e){}
}
function build(){
  ov = document.createElement("div"); ov.className = "pz"; ov.hidden = true; ov.setAttribute("role", "dialog"); ov.setAttribute("aria-modal", "true"); ov.setAttribute("aria-label", "Presentation");
  ov.innerHTML = '<div class="pz-slide" aria-live="polite"></div><div class="pz-bar"><span class="pz-t"></span><button type="button" class="iconbtn" data-pz="-1" aria-label="Previous slide">‹</button><span class="pz-n"></span><button type="button" class="iconbtn" data-pz="1" aria-label="Next slide">›</button><button type="button" class="iconbtn" data-pz="x" aria-label="End the presentation">✕</button></div>';
  document.body.appendChild(ov);
  ov.addEventListener("click", function(e){
    var b = e.target.closest("[data-pz]"); if(b){ if(b.dataset.pz === "x") close(); else go(+b.dataset.pz); return; }
    if(e.target.closest("a,button,.pz-bar") || (window.getSelection && String(getSelection()))) return;
    go(e.clientX < innerWidth / 3 ? -1 : 1);
  });
  document.addEventListener("keydown", function(e){
    if(!ov || ov.hidden) return;
    if(e.key === "Escape"){ e.preventDefault(); close(); }
    else if(e.key === "ArrowRight" || e.key === "PageDown" || (e.key === " " && !e.target.closest("button"))){ e.preventDefault(); go(1); }
    else if(e.key === "ArrowLeft" || e.key === "PageUp"){ e.preventDefault(); go(-1); }
    else if(e.key === "Home"){ e.preventDefault(); i = 0; draw(); }
    else if(e.key === "End"){ e.preventDefault(); i = S.length - 1; draw(); }
    else if(e.key === "Tab"){ var f = ov.querySelectorAll("button:not([disabled])"), a = f[0], z = f[f.length - 1]; if(e.shiftKey && document.activeElement === a){ e.preventDefault(); z.focus(); } else if(!e.shiftKey && document.activeElement === z){ e.preventDefault(); a.focus(); } }
  });
}
function open(o){
  if(!o || !o.slides || !o.slides.length) return;
  if(!ov) build();
  S = o.slides; i = 0; back = document.activeElement;
  ov.querySelector(".pz-t").textContent = o.title || "";
  ov.hidden = false; document.body.classList.add("pz-on"); draw();
  try{ if(ov.requestFullscreen && !o.noFull){ var p = ov.requestFullscreen(); if(p && p.catch) p.catch(function(){}); } }catch(e){}
  var n = ov.querySelector("[data-pz='1']"); if(n) n.focus({preventScroll: true});
}
/* an existing view (the timeline, a map) full screen, for projecting */
function full(el){
  if(!el) return false;
  try{ if(document.fullscreenElement){ document.exitFullscreen(); return true; } if(el.requestFullscreen){ var p = el.requestFullscreen(); if(p && p.catch) p.catch(function(){ if(window.HCCToast) HCCToast("Full screen is not available here"); }); return true; } }catch(e){}
  if(window.HCCToast) HCCToast("Full screen is not available here");
  return false;
}
window.HCCPresent = {open: open, close: close, full: full, isOpen: function(){ return !!ov && !ov.hidden; }};
})();
