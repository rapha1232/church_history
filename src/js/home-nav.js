(function(){
"use strict";
/* Home and navigation (DESIGN.md §4 "Navigation model", §5 "Home").
   Wide screens
     - the top menu has one rubric underline that slides to the item under the pointer and back to the current one;
     - Series, Bible and Library open a menu panel on hover or with ↓ (every season; the Bible and its companions;
       the whole Library by group); the item itself still opens its page;
     - Ctrl K / ⌘ K (as well as /) goes to the search field, shown as a key hint in the field;
     - the billboard's season markers become a numbered index of the seasons beside the hero.
   Phones and tablets
     - a back button replaces the mark on pages below a section (an episode, a season, a reference page);
     - the bottom bar's marker slides between tabs.
   Everywhere
     - the Library gets a sticky index of its groups that follows the scroll;
     - the home page's panels fade in once as they scroll into view (not with reduced motion). */

var $ = function(s, r){ return (r || document).querySelector(s); };
var $$ = function(s, r){ return Array.prototype.slice.call((r || document).querySelectorAll(s)); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function get(k, d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
var body = document.body, EP = window.__EP__ || {}, SE = window.__SEASONS__ || [];
var reduce = matchMedia("(prefers-reduced-motion: reduce)");
var wide = matchMedia("(min-width: 961px)");
var fine = matchMedia("(hover: hover) and (pointer: fine)");
var NAV = function(){ return window.HCCNav || {}; };
function art(id){ var a = document.getElementById(id); return a && a.tagName === "ARTICLE" ? a : null; }
function activeId(){ var a = $("main > article.active"); return a ? a.id : "home"; }
function hashId(){ var h = location.hash.slice(1); try{ h = decodeURIComponent(h); }catch(e){} return h || "home"; }
function roman(n){ return NAV().roman ? NAV().roman(n) : String(n); }
function chev(d){ return '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="' + (d || "M15 5l-7 7 7 7") + '"/></svg>'; }

/* ====================================================================== top menu: sliding underline */
var menu = $(".ed21-nav"), ink = null;
function inkTo(a){
  if(!ink || !menu) return;
  if(!a){ ink.style.opacity = "0"; return; }
  var m = menu.getBoundingClientRect(), r = a.getBoundingClientRect();
  ink.style.opacity = "1";
  ink.style.transform = "translateX(" + (r.left - m.left + 12) + "px) scaleX(" + Math.max(0, r.width - 24) / 100 + ")";
}
function inkHome(){ inkTo(menu && $('a[aria-current="page"]', menu)); }
if(menu){
  ink = document.createElement("i"); ink.className = "hn-ink"; ink.setAttribute("aria-hidden", "true");
  menu.appendChild(ink); menu.classList.add("hn-has-ink");
  menu.addEventListener("mouseover", function(e){ var a = e.target.closest("a[data-sec]"); if(a) inkTo(a); });
  menu.addEventListener("focusin", function(e){ var a = e.target.closest("a[data-sec]"); if(a) inkTo(a); });
  menu.addEventListener("mouseleave", function(){ if(!openSec) inkHome(); });
  menu.addEventListener("focusout", function(){ setTimeout(function(){ if(!menu.contains(document.activeElement) && !openSec) inkHome(); }, 0); });
  new MutationObserver(function(){ if(!openSec) inkHome(); }).observe(menu, {subtree: true, attributes: true, attributeFilter: ["aria-current"]});
  addEventListener("resize", inkHome);
  if(document.fonts && document.fonts.ready) document.fonts.ready.then(inkHome);
  setTimeout(inkHome, 50); setTimeout(inkHome, 600);
}

/* ====================================================================== top menu: panels */
var panel = null, openSec = "", openT = 0, closeT = 0;
function seasonsList(){ return SE.filter(function(s){ return /^vol-[ivx]+$/.test(s.id); }); }
function started(){
  var W = get("hcc.watch", {}) || {};
  return Object.keys(W).filter(function(id){ return EP[id] && W[id].p > 0.02 && W[id].p < 0.95; }).sort(function(x, y){ return (W[y].t || 0) - (W[x].t || 0); })[0];
}
function panelHTML(sec){
  var N = NAV(), title = N.title || function(id){ return id; };
  if(sec === "series"){
    var c = started();
    return '<div class="hn-p-lead"><p class="hn-p-k">' + esc(t("The Series")) + '</p><p class="hn-p-t">' + esc(t("Fifteen seasons")) + '</p>' +
      '<p class="hn-p-d">From ancient Israel to today, in short episodes.</p><ul class="hn-p-acts">' +
      (c ? '<li><a href="#' + c + '"><small>' + esc(t("Continue")) + '</small>' + esc(EP[c].t) + '</a></li>' : '<li><a href="#i-1"><small>' + esc(t("Start")) + '</small>' + esc(t("From the beginning")) + '</a></li>') +
      '<li><a href="#series">' + esc(t("All seasons")) + '</a></li><li><a href="#method">' + esc(t("Method and sources")) + '</a></li></ul></div>' +
      '<ol class="hn-p-seasons">' + seasonsList().map(function(s, i){
        return '<li><a href="#' + s.id + '"><b>' + roman(i + 1) + '</b><span>' + esc(s.t) + '</span></a></li>'; }).join("") + '</ol>';
  }
  if(sec === "bible"){
    var last = get("hcc.bible.last", null);
    var comp = ["bible-maps", "bible-canon", "bible-dcnt", "bible-arcs"].filter(art);
    return '<div class="hn-p-lead"><p class="hn-p-k">' + esc(t("Bible")) + '</p><p class="hn-p-t">' + esc(t("The whole Bible")) + '</p>' +
      '<p class="hn-p-d">Ten editions, the Greek and Hebrew with a lexicon, and the Fathers on every verse.</p><ul class="hn-p-acts">' +
      '<li><a href="#bible">' + (last && last.l ? '<small>' + esc(t("Continue")) + '</small>' + esc(last.l) : esc(t("Open the Bible"))) + '</a></li></ul></div>' +
      '<div class="hn-p-cols"><section><h3>' + esc(t("Companions")) + '</h3><ul>' + comp.map(function(id){
        return '<li><a href="#' + id + '"><b>' + esc(title(id)) + '</b><span>' + esc(N.lede ? N.lede(id) : "") + '</span></a></li>'; }).join("") + '</ul></section></div>';
  }
  if(sec === "library"){
    var groups = (N.lib || []).map(function(g){ return [g[0], g[1].filter(art)]; }).filter(function(g){ return g[1].length; });
    return '<div class="hn-p-lead"><p class="hn-p-k">' + esc(t("Library")) + '</p><p class="hn-p-t">' + esc(t("Reference tools")) + '</p>' +
      '<p class="hn-p-d">Timelines, people, maps, councils, texts and pictures.</p><ul class="hn-p-acts">' +
      '<li><a href="#library">' + esc(t("The whole Library")) + '</a></li>' + (art("ref-notebook") ? '<li><a href="#ref-notebook">' + esc(title("ref-notebook")) + '</a></li>' : "") +
      (art("ref-tools") ? '<li><a href="#ref-tools">' + esc(title("ref-tools")) + '</a></li>' : "") + '</ul></div>' +
      '<div class="hn-p-cols hn-p-lib">' + groups.map(function(g){
        return '<section><h3>' + esc(t(g[0])) + '</h3><ul>' + g[1].map(function(id){ return '<li><a href="#' + id + '">' + esc(title(id)) + '</a></li>'; }).join("") + '</ul></section>'; }).join("") + '</div>';
  }
  return "";
}
var HAS_PANEL = {series: 1, bible: 1, library: 1};
function canPanel(){ return wide.matches && !!menu; }
function ensurePanel(){
  if(panel) return panel;
  panel = document.createElement("div"); panel.className = "hn-panel"; panel.id = "hn-panel"; panel.hidden = true;
  panel.setAttribute("role", "region");
  document.body.appendChild(panel);
  panel.addEventListener("mouseenter", function(){ clearTimeout(closeT); });
  panel.addEventListener("mouseleave", function(){ schedClose(); });
  panel.addEventListener("click", function(e){ if(e.target.closest("a")) closePanel(); });
  panel.addEventListener("keydown", function(e){
    if(e.key === "Escape"){ var a = menu && $('a[data-sec="' + openSec + '"]', menu); closePanel(); if(a) a.focus(); }
  });
  panel.addEventListener("focusout", function(){ setTimeout(function(){ var f = document.activeElement; if(panel && !panel.contains(f) && !(menu && menu.contains(f))) closePanel(); }, 0); });
  return panel;
}
function openPanel(sec, focus){
  if(!canPanel() || !HAS_PANEL[sec]) return;
  clearTimeout(closeT); clearTimeout(openT);
  var p = ensurePanel();
  if(openSec !== sec){ p.innerHTML = '<div class="hn-p-in">' + panelHTML(sec) + '</div>'; p.dataset.sec = sec; }
  var a = $('a[data-sec="' + sec + '"]', menu);
  p.setAttribute("aria-label", a ? a.textContent : sec);
  $$("a[data-sec]", menu).forEach(function(x){ if(HAS_PANEL[x.dataset.sec]) x.setAttribute("aria-expanded", String(x === a)); });
  var was = !!openSec; openSec = sec; p.hidden = false; body.classList.add("hn-panel-open");
  if(!was){ p.classList.remove("in"); void p.offsetWidth; } p.classList.add("in");
  if(a) inkTo(a);
  if(focus){ var f = $("a", p); if(f) f.focus(); }
}
function closePanel(){
  clearTimeout(openT); clearTimeout(closeT);
  if(!openSec) return;
  openSec = ""; if(panel){ panel.hidden = true; panel.classList.remove("in"); }
  body.classList.remove("hn-panel-open");
  if(menu) $$("a[aria-expanded]", menu).forEach(function(x){ x.setAttribute("aria-expanded", "false"); });
  inkHome();
}
function schedClose(){ clearTimeout(closeT); closeT = setTimeout(closePanel, 220); }
if(menu){
  $$("a[data-sec]", menu).forEach(function(a){ if(HAS_PANEL[a.dataset.sec]){ a.setAttribute("aria-expanded", "false"); a.setAttribute("aria-controls", "hn-panel"); } });
  menu.addEventListener("mouseover", function(e){
    if(!fine.matches) return;
    var a = e.target.closest("a[data-sec]"); if(!a) return;
    clearTimeout(closeT); clearTimeout(openT);
    var s = a.dataset.sec;
    if(!HAS_PANEL[s]){ if(openSec) openT = setTimeout(closePanel, 120); return; }
    openT = setTimeout(function(){ openPanel(s); }, openSec ? 0 : 140);
  });
  menu.addEventListener("mouseleave", function(){ clearTimeout(openT); if(openSec) schedClose(); });
  menu.addEventListener("keydown", function(e){
    var a = e.target.closest("a[data-sec]"); if(!a) return;
    if(e.key === "ArrowDown" && HAS_PANEL[a.dataset.sec]){ e.preventDefault(); openPanel(a.dataset.sec, true); }
    else if(e.key === "Escape") closePanel();
    else if(e.key === "ArrowRight" || e.key === "ArrowLeft"){
      var all = $$("a[data-sec]", menu), i = all.indexOf(a) + (e.key === "ArrowRight" ? 1 : -1);
      if(all[i]){ e.preventDefault(); all[i].focus(); if(openSec) { if(HAS_PANEL[all[i].dataset.sec]) openPanel(all[i].dataset.sec); else closePanel(); } }
    }
  });
  menu.addEventListener("click", function(){ closePanel(); });
  addEventListener("hashchange", closePanel);
  addEventListener("scroll", function(){ if(openSec && scrollY > 400 && !(panel && panel.matches(":hover"))) closePanel(); }, {passive: true});
  wide.addEventListener && wide.addEventListener("change", closePanel);
  document.addEventListener("keydown", function(e){ if(e.key === "Escape" && openSec) closePanel(); });
}

/* ====================================================================== search: Ctrl K / ⌘ K */
var q = $("#q"), isMac = /Mac|iPhone|iPad/.test(navigator.platform || navigator.userAgent);
if(q){
  q.placeholder = q.placeholder.replace(/\s*\(\s*\/\s*\)\s*$/, "");
  var box = q.closest(".searchbox");
  if(box && !$(".hn-kbd", box)){
    var k = document.createElement("kbd"); k.className = "hn-kbd"; k.setAttribute("aria-hidden", "true");
    k.textContent = isMac ? "⌘K" : "Ctrl K"; box.appendChild(k);
    q.setAttribute("aria-keyshortcuts", isMac ? "Meta+K /" : "Control+K /");
  }
  document.addEventListener("keydown", function(e){
    if((e.metaKey || e.ctrlKey) && !e.altKey && !e.shiftKey && (e.key === "k" || e.key === "K")){
      e.preventDefault(); closePanel(); body.classList.remove("chrome-off"); q.focus(); q.select();
    }
  });
}

/* ====================================================================== billboard: an index of the seasons */
var bb = $(".billboard");
function labelDots(){
  if(!bb) return;
  var dots = $$(".bb-dots button", bb), slides = $$(".bb-s", bb);
  if(!dots.length || dots[0].dataset.hn) return;
  dots.forEach(function(d, i){
    var s = slides[+d.dataset.k] || slides[i]; if(!s) return;
    var k = $$(".co-kick span", s), ti = $(".co-title", s);
    var num = (k[0] ? k[0].textContent : "").replace(/^\D+/, ""), name = ti ? ti.textContent.replace(/\s+/g, " ").trim() : "";
    d.dataset.hn = "1";
    var lab = document.createElement("span"); lab.className = "hn-dl";
    lab.innerHTML = '<b>' + esc(/^\d+$/.test(num) ? roman(+num) : num) + '</b><span>' + esc(name) + '</span>' + (k[1] ? '<small>' + esc(k[1].textContent) + '</small>' : "");
    d.appendChild(lab);
  });
  $(".bb-dots", bb).classList.add("hn-index");
}

/* ====================================================================== phones: back button, sliding tab marker */
var top = $(".topbar"), back = null, stack = [];
function parentOf(id){
  var N = NAV(), sec = N.sectionOf ? N.sectionOf(id) : "";
  if(sec === "series"){ if(EP[id]){ var s = SE.filter(function(x){ return (x.e || []).indexOf(id) >= 0; })[0]; return s ? s.id : "series"; } return "series"; }
  if(sec === "bible") return id === "bible" ? "" : "bible";
  if(sec === "library") return "library";
  if(sec === "settings") return "library";
  return "home";
}
var ROOTS = {home: 1, series: 1, bible: 1, studies: 1, library: 1};
function syncBack(){
  if(!top) return;
  var full = hashId(), id = full.split("~")[0], deep = !ROOTS[id] || (id === "studies" && full !== "studies");
  if(id === "bible") deep = false;
  if(!back){
    back = document.createElement("button"); back.type = "button"; back.className = "iconbtn hn-back";
    back.innerHTML = chev();
    var br = $(".brand", top); if(br) br.insertAdjacentElement("beforebegin", back); else top.insertBefore(back, top.firstChild);
    back.addEventListener("click", function(){
      var cur = hashId();
      if(stack.length > 1 && stack[stack.length - 2] !== cur){ history.back(); return; }
      var p = parentOf(cur.split("~")[0]) || "home";
      if(cur.indexOf("studies~") === 0) p = "studies";
      location.hash = p;
    });
  }
  var p = full.indexOf("studies~") === 0 ? "studies" : parentOf(id);
  var name = p && art(p) ? (p === "home" ? t("Home") : ROOTS[p] ? t(p.charAt(0).toUpperCase() + p.slice(1)) : (art(p).dataset.title || p)) : t("Home");
  back.setAttribute("aria-label", t("Back") + ": " + name);
  back.title = t("Back");
  body.classList.toggle("hn-deep", deep);
}
function track(){ var h = hashId(); if(stack[stack.length - 1] !== h){ if(stack[stack.length - 2] === h) stack.pop(); else stack.push(h); } if(stack.length > 50) stack.shift(); }
track(); syncBack();
addEventListener("hashchange", function(){ track(); syncBack(); });

var tabInk = null;
function tabTo(){
  var tb = $(".tabbar.ed21-tabs"); if(!tb || !tb.offsetParent) return;
  if(!tabInk || tabInk.parentNode !== tb){ tabInk = document.createElement("i"); tabInk.className = "hn-tabink"; tabInk.setAttribute("aria-hidden", "true"); tb.appendChild(tabInk); tb.classList.add("hn-has-ink"); }
  var b = $('button[aria-current="true"]', tb);
  if(!b){ tabInk.style.opacity = "0"; return; }
  var r = b.getBoundingClientRect(), m = tb.getBoundingClientRect();
  tabInk.style.opacity = "1";
  tabInk.style.transform = "translateX(" + (r.left - m.left + r.width / 2 - 14) + "px)";
}
function watchTabs(){
  var tb = $(".tabbar.ed21-tabs"); if(!tb){ setTimeout(watchTabs, 300); return; }
  new MutationObserver(tabTo).observe(tb, {subtree: true, attributes: true, attributeFilter: ["aria-current"]});
  addEventListener("resize", tabTo); tabTo(); setTimeout(tabTo, 400);
}
watchTabs();

/* ====================================================================== Library: sticky index of groups */
var spy = null;
function libIndex(){
  var el = art("library"); if(!el || !el.classList.contains("active")) return;
  var secs = $$(".ed21-lsec", el); if(secs.length < 3 || $(".hn-lidx", el)) return;
  var nav = document.createElement("nav"); nav.className = "hn-lidx"; nav.setAttribute("aria-label", t("Library sections"));
  nav.innerHTML = '<ul>' + secs.map(function(s, i){
    var h = $("h3", s); if(!s.id) s.id = "hn-lib-" + i;
    return '<li><a href="#library" data-to="' + s.id + '">' + esc(h ? h.textContent : "") + '</a></li>'; }).join("") + '</ul>';
  secs[0].insertAdjacentElement("beforebegin", nav);
  nav.addEventListener("click", function(e){
    var a = e.target.closest("a[data-to]"); if(!a) return; e.preventDefault();
    var s = document.getElementById(a.dataset.to); if(!s) return;
    var off = (top ? top.offsetHeight : 56) + nav.offsetHeight + 12;
    scrollTo({top: s.getBoundingClientRect().top + scrollY - off, behavior: reduce.matches ? "auto" : "smooth"});
    mark(a.dataset.to);
  });
  function mark(id){
    $$("a", nav).forEach(function(a){ var on = a.dataset.to === id; if(on) a.setAttribute("aria-current", "true"); else a.removeAttribute("aria-current");
      if(on){ var ul = a.closest("ul"); if(ul && ul.scrollWidth > ul.clientWidth) ul.scrollTo({left: a.offsetLeft - 16, behavior: reduce.matches ? "auto" : "smooth"}); } });
  }
  if(spy) removeEventListener("scroll", spy);
  var raf = 0;
  spy = function(){ if(raf) return; raf = requestAnimationFrame(function(){ raf = 0;
    if(!nav.isConnected){ removeEventListener("scroll", spy); return; }
    var line = nav.getBoundingClientRect().bottom + 48, best = secs[0], bt = -Infinity;
    secs.forEach(function(s){ var y = s.getBoundingClientRect().top; if(y <= line && y > bt + 1){ best = s; bt = y; } });
    mark(best.id);
  }); };
  addEventListener("scroll", spy, {passive: true});
  mark(secs[0].id);
}

/* ====================================================================== home: reveal panels once */
var rio = null;
function reveal(){
  var h = art("home"); if(!h || !h.classList.contains("active") || reduce.matches || !("IntersectionObserver" in window)) return;
  /* the stagger is set as panels come into view, by their order in that batch: panels are added to the shelves at
     different moments by other scripts, so a delay taken from their position here would depend on timing */
  if(!rio) rio = new IntersectionObserver(function(es){
    var k = 0;
    es.forEach(function(en){ if(en.isIntersecting){ en.target.style.setProperty("--hn-d", (k++ % 3) * 60 + "ms"); en.target.classList.add("hn-in"); en.target.classList.remove("hn-pre"); rio.unobserve(en.target); } });
  }, {rootMargin: "0px 0px -6% 0px"});
  $$(".shelves > *", h).forEach(function(el){
    if(el.dataset.hnr || el.hidden) return; el.dataset.hnr = "1";
    if(el.getBoundingClientRect().top > innerHeight){ el.classList.add("hn-pre"); rio.observe(el); }
  });
}

/* ====================================================================== routing */
function onRoute(){
  var id = activeId();
  if(id === "home"){ labelDots(); setTimeout(reveal, 400); setTimeout(reveal, 1400); }
  if(id === "library") setTimeout(libIndex, 60);
}
addEventListener("hashchange", function(){ setTimeout(onRoute, 80); });
setTimeout(onRoute, 200); setTimeout(onRoute, 1300);
})();
