/* Listen (roadmap P1-02): read the Bible chapter aloud with the device's own voice, highlighting each verse as it is
   read, then go on to the next chapter. Speed and voice can be chosen; both are remembered. It uses the browser's
   speech synthesis (Web Speech API), so the voice and its quality depend on the device; nothing is sent anywhere.
   Where speech synthesis is missing (some Android WebViews), the Listen button says so instead of failing silently.
   In the Android app the reading is handed to the app's own service (ReadAloud.kt): the chapter and the rest of the
   book are queued there and read with the system's text-to-speech, so it goes on with the screen off; the page only
   follows along, highlighting the verse the app reports and turning the chapter when the app moves on. */
(function(){
"use strict";
var $ = function(s,r){ return (r||document).querySelector(s); };
var $$ = function(s,r){ return Array.prototype.slice.call((r||document).querySelectorAll(s)); };
function get(k,d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function put(k,v){ try{ localStorage.setItem(k, JSON.stringify(v)); }catch(e){} }
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
function toast(m){ if(window.HCCToast) HCCToast(m); }
var SS = window.speechSynthesis, tools = $("#bibTools"), view = $("#bibView");
if(!tools || !view) return;

var P = get("hcc.listen", {}) || {}; if(!P.rate) P.rate = 1;
var on = false, paused = false, idx = 0, verses = [], utter = null, chapterKey = "";
var NAT = window.HCCApp && typeof window.HCCApp.ttsStart === "function" ? window.HCCApp : null, natQ = [];

var btn = document.createElement("button"); btn.type = "button"; btn.dataset.act = "listen"; btn.setAttribute("aria-pressed", "false"); btn.textContent = t("Listen");
tools.insertBefore(btn, tools.firstChild);
/* and a headphones button in the Bible's top bar, next to "⋯", so it is one tap away while reading */
var BARI = '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 15v-3a8 8 0 0 1 16 0v3"/><rect x="3.5" y="14" width="4" height="6" rx="1.2"/><rect x="16.5" y="14" width="4" height="6" rx="1.2"/></svg>';
function barBtn(){
  var b = $("#bibBar"); if(!b || $(".bib-listen", b)) return;
  var x = document.createElement("button"); x.type = "button"; x.className = "bib-more bib-listen"; x.dataset.listen = "1";
  x.setAttribute("aria-label", t("Listen to this chapter")); x.title = t("Listen"); x.setAttribute("aria-pressed", String(on)); x.innerHTML = BARI;
  var m = $(".bib-more", b); b.insertBefore(x, m || null);
}
var bb = $("#bibBar"); if(bb){ new MutationObserver(barBtn).observe(bb, {childList: true}); barBtn(); }
document.addEventListener("click", function(e){ if(e.target.closest("[data-listen]")){ e.preventDefault(); if(on) stop(); else start(); } });
function pressed(v){ btn.setAttribute("aria-pressed", String(v)); var x = $(".bib-listen"); if(x) x.setAttribute("aria-pressed", String(v)); }

var bar = document.createElement("div"); bar.className = "tts-bar"; bar.hidden = true; bar.setAttribute("role", "region"); bar.setAttribute("aria-label", t("Listening"));
bar.innerHTML = '<button type="button" class="tts-b" data-tts="prev" aria-label="' + esc(t("Previous verse")) + '">‹</button>' +
  '<button type="button" class="tts-b tts-main" data-tts="play" aria-label="' + esc(t("Pause")) + '">❚❚</button>' +
  '<button type="button" class="tts-b" data-tts="next" aria-label="' + esc(t("Next verse")) + '">›</button>' +
  '<span class="tts-now" aria-live="polite"></span>' +
  '<label class="vh" for="ttsRate">' + esc(t("Speed")) + '</label><select id="ttsRate">' + [0.75, 0.9, 1, 1.15, 1.3, 1.5].map(function(r){ return '<option value="' + r + '"' + (r === P.rate ? " selected" : "") + '>' + r + '×</option>'; }).join("") + '</select>' +
  '<label class="vh" for="ttsVoice">' + esc(t("Voice")) + '</label><select id="ttsVoice"><option value="">' + esc(t("Device voice")) + '</option></select>' +
  '<button type="button" class="tts-b" data-tts="stop" aria-label="' + esc(t("Stop listening")) + '">✕</button>';
document.body.appendChild(bar);

function lang(){ var l = view.closest("[lang]") ? view.closest("[lang]").getAttribute("lang") : ""; var x = $("[lang]", view); return (x && x.getAttribute("lang")) || l || document.documentElement.lang || "en"; }
function voices(){
  if(NAT){ try{ return JSON.parse(NAT.ttsVoices(lang().slice(0, 2)) || "[]").map(function(v){ return {name: v[0], lang: v[1]}; }); }catch(e){ return []; } }
  if(!SS) return [];
  var l = lang().slice(0, 2), all = SS.getVoices() || [];
  var mine = all.filter(function(v){ return (v.lang || "").toLowerCase().indexOf(l) === 0; });
  return mine.length ? mine : all;
}
function fillVoices(){
  var sel = $("#ttsVoice", bar), vs = voices();
  sel.innerHTML = '<option value="">' + esc(t("Device voice")) + '</option>' + vs.map(function(v){ return '<option value="' + esc(v.name) + '"' + (v.name === P.voice ? " selected" : "") + '>' + esc(v.name + (v.lang ? " (" + v.lang + ")" : "")) + '</option>'; }).join("");
}
if(SS && "onvoiceschanged" in SS) SS.addEventListener("voiceschanged", fillVoices);

/* the text of a verse, without its number, the Fathers count or note markers */
function textOf(el){
  var c = el.cloneNode(true);
  $$("sup, button, .fv, .xr, .fn, .vh, [aria-hidden='true']", c).forEach(function(x){ x.remove(); });
  return c.textContent.replace(/\[([^\]]{1,80})\]/g, "$1").replace(/\s+/g, " ").trim();
}
function collect(){ verses = $$(".bv", view).filter(function(v){ return v.offsetParent !== null || v.getClientRects().length; }); }
function key(){ return location.hash; }
function mark(i){
  $$(".bv.tts-on", view).forEach(function(x){ x.classList.remove("tts-on"); });
  var v = NAT ? (natQ[i] && $('.bv[data-v="' + natQ[i].v + '"]', view)) : verses[i]; if(!v) return;
  v.classList.add("tts-on");
  var r = v.getBoundingClientRect(); if(r.top < 70 || r.bottom > innerHeight - 140) scrollTo({top: scrollY + r.top - innerHeight / 3, behavior: "smooth"});
  var h = $(".tts-now", bar); h.textContent = t("Verse") + " " + (v.dataset.v || i + 1);
}
function speak(i){
  if(NAT) return natSpeak(i);
  if(!SS) return;
  SS.cancel();
  if(i >= verses.length){ nextChapter(); return; }
  idx = Math.max(0, i); mark(idx);
  var u = new SpeechSynthesisUtterance(textOf(verses[idx]));
  u.lang = lang(); u.rate = P.rate || 1;
  var vv = voices().filter(function(v){ return v.name === P.voice; })[0]; if(vv) u.voice = vv;
  u.onend = function(){ if(utter !== u || !on || paused) return; speak(idx + 1); };
  u.onerror = function(e){ if(utter !== u || !on) return; if(e && (e.error === "interrupted" || e.error === "canceled")) return; stop(); toast(t("This device could not read the text aloud.")); };
  utter = u; SS.speak(u);
}
function nextChapter(){
  var nx = $(".bib-pn .nx", view.parentNode) || $(".bib-pn [data-step='1']");
  if(!nx){ stop(); return; }
  chapterKey = "";
  nx.click();
  var tries = 0;
  (function wait(){ if(!on) return; collect(); if(key() !== chapterKey && verses.length){ chapterKey = key(); speak(0); } else if(++tries < 40) setTimeout(wait, 150); else stop(); })();
}
/* ---------- in the Android app: the app reads, the page follows ---------- */
function X(){ return window.HCCBibleX; }
function hashFor(c){ var st = X().st; return "#bible~" + st.ed + "~" + st.b + "~" + c; }
function plain(s){ return String(s).replace(/<[^>]+>/g, "").replace(/\[([^\]]{1,80})\]/g, "$1").replace(/\s+/g, " ").trim(); }
/* the verses of this chapter as shown, then the following chapters of the book from the edition's data */
function natQueue(cb){
  var x = X(), st = x && x.st; if(!st) return cb([]);
  var name = x.shortName(st.ed, st.b), q = verses.map(function(el){ return {c: st.c, v: +el.dataset.v, label: name + " " + st.c + ":" + el.dataset.v, text: textOf(el)}; });
  x.load(x.srcOf(st.ed, st.b), st.b, function(d){
    (d || []).forEach(function(ch){
      if(ch[0] <= st.c || q.length > 3000) return;
      ch[1].forEach(function(v){ var tx = plain(v[1]); if(tx) q.push({c: ch[0], v: v[0], label: name + " " + ch[0] + ":" + v[0], text: tx}); });
    });
    cb(q);
  });
}
function natSpeak(i){
  if(natQ.length && natQ._key === chapterKey){
    if(i >= natQ.length){ nextChapter(); return; }
    idx = Math.max(0, i); mark(idx); NAT.ttsSeek(idx); return;
  }
  natQueue(function(q){
    if(!on) return;
    natQ = q; natQ._key = chapterKey; idx = Math.max(0, Math.min(i, q.length - 1)); mark(idx);
    NAT.ttsStart(JSON.stringify({items: q.map(function(x){ return [x.label, x.text]; }), from: idx, rate: P.rate || 1, voice: P.voice || "",
      lang: lang(), labels: [t("Pause"), t("Play"), t("Stop"), t("Listening")]}));
  });
}
/* when the chapter is redrawn (the app moved on, or the reader turned back), mark the verse being read again */
new MutationObserver(function(){ if(NAT && on && natQ[idx] && X() && natQ[idx].c === X().st.c){ collect(); mark(idx); } }).observe(view, {childList: true});
/* what the app reports: the verse it is reading, pause, play, stop, the end of the queue */
function fromApp(m){
  if(!m || !on) return;
  if(m.ev === "at"){
    idx = m.i; var x = natQ[idx]; if(!x) return;
    if($("#ttsVoice", bar).options.length < 2) fillVoices();   /* the engine's voices are known once it has started */
    if(x.c !== X().st.c){ var h = hashFor(x.c); chapterKey = h; natQ._key = h; location.hash = h; }   /* the redraw marks the verse */
    else mark(idx);
  }
  else if(m.ev === "pause"){ paused = true; setMain(); }
  else if(m.ev === "play"){ paused = false; setMain(); }
  else if(m.ev === "stop"){ stop(true); }
  else if(m.ev === "end"){ var last = natQ[natQ.length - 1]; if(last && last.c !== X().st.c){ chapterKey = hashFor(last.c); location.hash = chapterKey; } setTimeout(nextChapter, 500); }
  else if(m.ev === "error"){ stop(true); toast(t("This device could not read the text aloud.")); }
}
function start(){
  if(!SS && !NAT){ toast(t("Listening needs speech on this device, which is not available here.")); return; }
  collect(); if(!verses.length){ toast(t("Open a chapter to listen to it.")); return; }
  on = true; paused = false; chapterKey = key(); bar.hidden = false; document.body.classList.add("tts-open");
  pressed(true); fillVoices(); setMain();
  var sel = $(".bv.sel", view) || $(".bv.hl-tmp", view), first = sel ? verses.indexOf(sel) : 0;
  speak(first > 0 ? first : 0);
}
function stop(fromApp){
  if(NAT && !fromApp && on) NAT.ttsStop();
  on = false; paused = false; utter = null; natQ = []; if(SS) SS.cancel();
  bar.hidden = true; document.body.classList.remove("tts-open"); pressed(false);
  $$(".bv.tts-on", view).forEach(function(x){ x.classList.remove("tts-on"); });
}
function setMain(){ var m = $(".tts-main", bar); m.textContent = paused ? "▶" : "❚❚"; m.setAttribute("aria-label", t(paused ? "Play" : "Pause")); }
btn.addEventListener("click", function(e){ e.stopPropagation(); if(on) stop(); else start(); }, true);
bar.addEventListener("click", function(e){
  var b = e.target.closest("[data-tts]"); if(!b) return; var a = b.dataset.tts;
  if(a === "stop"){ stop(); return; }
  if(a === "play"){ paused = !paused; setMain(); if(NAT){ if(paused) NAT.ttsPause(); else NAT.ttsResume(); return; } if(paused){ utter = null; SS.cancel(); } else speak(idx); return; }
  if(a === "prev"){ paused = false; setMain(); speak(Math.max(0, idx - 1)); return; }
  if(a === "next"){ paused = false; setMain(); speak(idx + 1); }
});
bar.addEventListener("change", function(e){
  if(e.target.id === "ttsRate"){ P.rate = +e.target.value; put("hcc.listen", P); if(NAT){ NAT.ttsRate(P.rate); return; } if(on && !paused) speak(idx); }
  if(e.target.id === "ttsVoice"){ P.voice = e.target.value; put("hcc.listen", P); if(NAT){ NAT.ttsVoice(P.voice); return; } if(on && !paused) speak(idx); }
});
/* leaving the Bible stops reading; changing chapter by hand restarts at its first verse */
addEventListener("hashchange", function(){
  if(!on) return;
  if(!/^#bible(~|$)/.test(location.hash)){ stop(); return; }
  setTimeout(function(){ if(on && key() !== chapterKey){ chapterKey = key(); collect(); speak(0); } }, 400);
});
document.addEventListener("keydown", function(e){ if(e.key === "Escape" && on && !e.target.closest("input,textarea,select")) stop(); });
window.HCCListen = {start: start, stop: stop, get on(){ return on; }, get verse(){ return idx; }, text: textOf, _nat: fromApp, get native(){ return !!NAT; }};
/* the app was reading before the page was (re)loaded: show the controls again so it can be paused or stopped */
if(NAT && NAT.ttsState){ try{ var s0 = JSON.parse(NAT.ttsState()); if(s0.on){ on = true; paused = !s0.playing; bar.hidden = false; document.body.classList.add("tts-open"); pressed(true); setMain(); } }catch(e){} }
})();
