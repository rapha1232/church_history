
(function(){
"use strict";
var U = HCCUtil, $ = U.$, $$ = U.$$, get = U.get, put = U.put, esc = U.esc, t = U.t, toast = U.toast, hashId = U.hashId, art = U.art, activeId = U.activeId, uid = U.uid, APP = U.app(), download = U.saveFile, slug = function(s){ return U.slug(s, "study"); };
/* Edition 21: navigation and Studies.
   1. Navigation: five real sections (Home, Series, Bible, Studies, Library) as a top menu on wide screens and the
      bottom bar on phones; Settings has its own gear button (no longer hidden behind the Aa reading panel); the
      contents sidebar only appears while reading the Series; Bookmark moves into the page.
   2. Series and Library: real pages instead of a drawer.
   3. Studies: folders on a question (e.g. the papacy) with a For and an Against column of evidence: Bible verses,
      Church Fathers, documents, episodes, notes and links. Saved on the device (and in the backup file),
      exportable as Markdown and shareable as a file. See DESIGN.md §4 and §5. */

var body = document.body, D = window.__DATA__ || {}, EP = window.__EP__ || {}, SE = window.__SEASONS__ || [], IMG = window.__IMG__ || {};
function titleOf(id){ var a = art(id); return a ? a.dataset.title : id; }

var ICON = {
  reply: '<path d="M9 7L4 12l5 5"/><path d="M4 12h10a6 6 0 0 1 6 6v1"/>',
  home: '<path d="M4 11l8-7 8 7"/><path d="M6 9.5V20h12V9.5"/><path d="M10 20v-5h4v5"/>',
  series: '<rect x="3.5" y="5" width="17" height="12" rx="1.5"/><path d="M8 20h8"/><path d="M10.5 8.8v4.4l3.8-2.2z" fill="currentColor"/>',
  bible: '<path d="M5 4.5h11a2 2 0 0 1 2 2V20H7a2 2 0 0 1-2-2z"/><path d="M5 18a2 2 0 0 1 2-2h11"/><path d="M11.5 7.5v6M9.3 9.6h4.4"/>',
  studies: '<path d="M12 4v16"/><path d="M7 20h10"/><path d="M5 7h14"/><path d="M5 7l-2.5 6a2.6 2.6 0 0 0 5 0z"/><path d="M19 7l-2.5 6a2.6 2.6 0 0 0 5 0z"/>',
  library: '<path d="M4.5 4.5h3.5v15H4.5zM9.5 4.5H13v15H9.5z"/><path d="M14.6 5.4l3.3-.9 3.5 14.4-3.3.9z"/>',
  gear: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>',
  mark: '<path d="M7 4h10v16l-5-3.6L7 20z"/>',
  today: '<path d="M3 18h18"/><path d="M6.5 18a5.5 5.5 0 0 1 11 0"/><path d="M12 4.5V7M5.6 7.6l1.7 1.7M18.4 7.6l-1.7 1.7M3 13h1.8M19.2 13H21"/>',
  pray: '<path d="M12 3.5c1.4 1.6 1.4 3 0 4.5-1.4-1.5-1.4-2.9 0-4.5z"/><path d="M9.5 10h5v10.5h-5z"/><path d="M7 20.5h10"/>',
  you: '<circle cx="12" cy="8.5" r="3.5"/><path d="M5 20a7 7 0 0 1 14 0"/>',
  plus: '<path d="M12 5v14M5 12h14"/>'
};
function svg(k, cls){ return '<svg class="'+(cls||"")+'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">'+ICON[k]+'</svg>'; }

/* ====================================================================== sections */
var ORDER = D.order || [];
var SERIES = {series: 1};
(function(){ var a = ORDER.indexOf("method"), b = ORDER.indexOf("ref-timeline"); if(a < 0) a = 0; if(b < 0) b = ORDER.length; ORDER.slice(a, b).forEach(function(id){ SERIES[id] = 1; }); })();
/* the five tabs: Today · Bible · Pray · Library · You (docs/product-audit/11-information-architecture.md §2) */
var PRAY = {prayers: 1, "ref-calendar": 1, "ref-office": 1, "ref-rule": 1, "ref-counter": 1, "ref-examen": 1};
var YOU = {you: 1, studies: 1, "ref-notebook": 1, "ref-memory": 1, "ref-journal": 1, "ref-workspaces": 1, "ref-plans": 1, "ref-settings": 1};
function sectionOf(id){
  if(!id || id === "home" || id === "today") return "home";
  if(id === "bible" || id.indexOf("bible-") === 0) return "bible";
  if(PRAY[id]) return "pray";
  if(YOU[id]) return "you";
  if(SERIES[id] || id === "library" || id.indexOf("ref-") === 0) return "library";
  return "";
}
var NAV = [["home","Today"],["bible","Bible"],["pray","Pray"],["library","Library"],["you","You"]];
var NAVTO = {home: "home", bible: "bible", pray: "prayers", library: "library", you: "you"};

/* top menu (wide screens) and settings gear */
var top = $(".topbar"), brand = $(".topbar .brand");
var menu = document.createElement("nav"); menu.className = "ed21-nav"; menu.setAttribute("aria-label", "Main");
menu.innerHTML = NAV.map(function(n){ return '<a href="#'+NAVTO[n[0]]+'" data-sec="'+n[0]+'">'+t(n[1])+'</a>'; }).join("");
if(brand) brand.insertAdjacentElement("afterend", menu);
var gear = document.createElement("a"); gear.className = "iconbtn ed21-gear"; gear.href = "#ref-settings"; gear.setAttribute("aria-label", "Settings"); gear.title = "Settings"; gear.innerHTML = svg("gear");
function placeGear(){ if(!top) return; var rs = $("#rsBtn"); if(rs){ if(rs.nextSibling !== gear) rs.insertAdjacentElement("afterend", gear); } else if(!gear.parentNode) top.appendChild(gear); }
placeGear(); setTimeout(placeGear, 400); setTimeout(placeGear, 1500);

/* bottom bar (phones, touch tablets): replace the old five tabs, keeping the element's place and style */
var oldTb = $(".tabbar.tb2"), tb = null;
function buildTabs(){
  oldTb = $(".tabbar.tb2:not(.ed21-tabs)"); if(!oldTb) return false;
  tb = oldTb.cloneNode(false); tb.classList.add("ed21-tabs");
  tb.innerHTML = NAV.map(function(n){ return '<button type="button" data-sec="'+n[0]+'" aria-current="false">'+svg(n[0] === "home" ? "today" : n[0])+'<span>'+t(n[1])+'</span></button>'; }).join("");
  oldTb.parentNode.replaceChild(tb, oldTb);
  tb.addEventListener("click", function(e){
    var b = e.target.closest("[data-sec]"); if(!b) return;
    var s = b.dataset.sec, now = sectionOf(activeId()), to = NAVTO[s] || s;
    if(window.HCCApp && HCCApp.haptic) try{ HCCApp.haptic("tick"); }catch(err){}
    if(now === "library" && s === "library" && SERIES[activeId()] && activeId() !== "series"){ openContents(); return; }
    if(now === s && hashId().split("~")[0] === to){ scrollTo({top: 0, behavior: "smooth"}); return; }
    body.classList.remove("navopen");
    location.hash = to;
  });
  return true;
}
if(!buildTabs()) setTimeout(buildTabs, 300);
function openContents(){
  var tab = $('.navtabs [aria-controls="pane-toc"]'); if(tab) tab.click();
  body.classList.add("navopen");
}

function syncNav(){
  var id = activeId(), sec = sectionOf(id);
  body.classList.toggle("ed21-series", !!SERIES[id] && id !== "series");
  body.dataset.sec = sec || "other";
  /* the posture (Codex, P1-07): today, read (episodes, the Bible, texts), study (library, reference, search, notebook), pray */
  body.dataset.posture = sec === "home" ? "today" : sec === "pray" ? "pray" : (sec === "bible" || SERIES[id] || (art(id) && art(id).dataset.ep)) ? "read" : "study";
  $$("[data-sec]", menu).concat(tb ? $$("[data-sec]", tb) : []).forEach(function(a){
    var on = a.dataset.sec === sec;
    if(a.tagName === "A"){ if(on) a.setAttribute("aria-current", "page"); else a.removeAttribute("aria-current"); }
    else a.setAttribute("aria-current", on ? "true" : "false");
  });
  if(sec === "settings") gear.setAttribute("aria-current", "page"); else gear.removeAttribute("aria-current");
}

/* ====================================================================== bookmark and "add to study" in the page */
function marks(){ var m = get("marks", []); return Array.isArray(m) ? m : []; }
var NOMARK = {home:1, series:1, library:1, studies:1, bible:1, you:1, prayers:1, search:1, "ref-settings":1};
function printBtn(cls){
  var b = document.createElement("button"); b.type = "button"; b.className = cls + " ed21-print";
  b.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M7 9V3.5h10V9M7 17.5H4.5v-7A1.5 1.5 0 0 1 6 9h12a1.5 1.5 0 0 1 1.5 1.5v7H17"/><path d="M7 14h10v6.5H7z"/></svg><span>'+t("Print or save as PDF")+'</span>';
  return b;
}
function citeBtn(cls){
  var b = document.createElement("button"); b.type = "button"; b.className = cls + " ed21-cite"; b.setAttribute("aria-haspopup", "dialog");
  b.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M10 7H6.5A1.5 1.5 0 0 0 5 8.5V12h4.5v5H5M19 7h-3.5A1.5 1.5 0 0 0 14 8.5V12h4.5v5H14"/></svg><span>'+t("Cite")+'</span>';
  return b;
}
/* Page actions (UX-07): at most one primary and one secondary button above the content. Bookmark stays in view on
   reference pages; Print, Cite and (on episodes) Bookmark and Add to study are in a "⋯" menu, a simple disclosure:
   the button says whether it is open, Escape or a click elsewhere closes it, and focus goes back to the button. */
var moreN = 0;
function moreMenu(cls, items){
  var w = document.createElement("div"); w.className = "ed21-more"; var id = "ed21More" + (++moreN);
  var b = document.createElement("button"); b.type = "button"; b.className = cls + " ed21-morebtn"; b.setAttribute("aria-expanded", "false"); b.setAttribute("aria-controls", id);
  b.setAttribute("aria-label", t("More actions")); b.title = t("More actions");
  b.innerHTML = '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><circle cx="5" cy="12" r="1.8"/><circle cx="12" cy="12" r="1.8"/><circle cx="19" cy="12" r="1.8"/></svg>';
  var m = document.createElement("div"); m.className = "ed21-moremenu"; m.id = id; m.hidden = true;
  items.forEach(function(x){ x.className += " ed21-mi"; m.appendChild(x); });
  w.appendChild(b); w.appendChild(m); return w;
}
function closeMore(focus){ $$(".ed21-moremenu:not([hidden])").forEach(function(m){ m.hidden = true; var b = m.parentNode.querySelector(".ed21-morebtn"); if(b){ b.setAttribute("aria-expanded", "false"); if(focus) b.focus(); } }); }
function pageTools(){
  var a = $("main > article.active"); if(!a || NOMARK[a.id]) return;
  var on = marks().indexOf(a.id) >= 0;
  var host = a.querySelector(":scope > .coldopen .co-act, :scope > .season .co-act");
  var mk = a.querySelector(".ed21-mark");
  if(!mk){
    mk = document.createElement("button"); mk.type = "button"; mk.className = "ed21-mark";
    if(host){
      var its = [mk];
      if(a.dataset.ep){ var as = document.createElement("button"); as.type = "button"; as.className = "ed21-addep"; as.innerHTML = svg("plus") + '<span>'+t("Add to study")+'</span>'; its.push(as); }
      its.push(printBtn(""), citeBtn(""));
      host.appendChild(moreMenu("btn-ghost", its));
    } else {
      var h = a.querySelector(":scope > h2"); if(!h) return;
      var row = document.createElement("div"); row.className = "ed21-ptools"; mk.className += " btn-sm"; row.appendChild(mk);
      row.appendChild(moreMenu("btn-sm", [printBtn(""), citeBtn("")]));
      h.insertAdjacentElement("afterend", row);
    }
  }
  mk.setAttribute("aria-pressed", String(on));
  mk.innerHTML = svg("mark") + '<span>' + t(on ? "Bookmarked" : "Bookmark") + '</span>';
}
document.addEventListener("click", function(e){
  var mb = e.target.closest(".ed21-morebtn");
  if(mb){ var m = document.getElementById(mb.getAttribute("aria-controls")), open = m.hidden; closeMore(false); if(open){ m.hidden = false; mb.setAttribute("aria-expanded", "true"); var f = m.querySelector("button"); if(f) f.focus(); } return; }
  var inMenu = e.target.closest(".ed21-moremenu");
  if(!inMenu) closeMore(false);
  var mk = e.target.closest(".ed21-mark"); if(mk){ var mb2 = $("#markBtn"); if(mb2) mb2.click(); setTimeout(pageTools, 0); }
  var ae = e.target.closest(".ed21-addep"); if(ae){ var a = $("main > article.active"); if(a) openAdd({type: "ep", ep: a.id}); }
  /* once an item has done its work, close the menu; a dialog it opened gives focus back to the "⋯" button itself */
  if(inMenu && e.target.closest(".ed21-mi")){ var btn = inMenu.parentNode.querySelector(".ed21-morebtn"); setTimeout(function(){ inMenu.hidden = true; btn.setAttribute("aria-expanded", "false"); if(!document.querySelector("dialog[open], .ed21-dlg")) btn.focus(); }, 0); }
});
document.addEventListener("keydown", function(e){ if(e.key === "Escape" && document.querySelector(".ed21-moremenu:not([hidden])")){ e.stopPropagation(); closeMore(true); } }, true);
addEventListener("hashchange", function(){ closeMore(false); });

/* ====================================================================== Series page */
function seasonInfo(s){
  if(window.HCCPages) HCCPages.ready(s.id);   /* the season page's picture and dates (js/pages-lazy.js) */
  var a = art(s.id), kick = a ? $$(".co-kick span", a) : [], im = a ? a.querySelector("img") : null;
  var mins = (s.e || []).reduce(function(n, id){ return n + ((EP[id] || {}).m || 0); }, 0);
  return {dates: kick.length > 1 ? kick[kick.length - 1].textContent : "", img: im ? im.getAttribute("src") : "", mins: mins};
}
function renderSeries(){
  var el = art("series"); if(!el) return;
  var W = get("hcc.watch", {}) || {};
  var started = Object.keys(W).filter(function(id){ return EP[id] && W[id].p > 0.02 && W[id].p < 0.95; }).sort(function(x, y){ return (W[y].t || 0) - (W[x].t || 0); })[0];
  var html = '<p class="eyebrow">The Series</p><h2>Fifteen seasons</h2><p class="lede">The story of the Church from ancient Israel to today, in short episodes. Each season opens with an overview; each episode takes a few minutes.</p>' +
    '<div class="ed21-acts">' + (started ? '<a class="btn-sm pri" href="#'+started+'">Continue: '+esc(EP[started].t)+'</a>' : '<a class="btn-sm pri" href="#i-1">Start from the beginning</a>') +
    '<button type="button" class="btn-sm" data-ed21="toc">All chapters</button><a class="btn-sm" href="#method">'+esc(t("Method and sources"))+'</a>' + ($("#allBtn") ? '<button type="button" class="btn-sm" data-ed21="all">Read everything on one page</button>' : "") + '</div>';
  html += '<ol class="ed21-seasons">' + SE.filter(function(s){ return /^vol-[ivx]+$/.test(s.id); }).map(function(s, i){
    var inf = seasonInfo(s), done = (s.e || []).filter(function(id){ return W[id] && W[id].p >= 0.95; }).length;
    return '<li><a href="#'+s.id+'"><span class="ed21-sim">' + (inf.img ? '<img src="'+esc(inf.img)+'" alt="" loading="lazy" decoding="async">' : "") + '<b>'+esc(roman(i + 1))+'</b></span>' +
      '<span class="ed21-stx"><small>'+esc(s.l)+(inf.dates ? ' · '+esc(inf.dates) : "")+'</small><strong>'+esc(s.t)+'</strong><em>'+(s.e || []).length+' episodes · '+inf.mins+' min'+(done ? ' · '+done+' finished' : "")+'</em>' +
      (done ? '<i class="ed21-prog"><i style="width:'+Math.round(100 * done / Math.max(1, (s.e || []).length))+'%"></i></i>' : "") + '</span></a></li>';
  }).join("") + '</ol>';
  var extra = SE.filter(function(s){ return !/^vol-[ivx]+$/.test(s.id); });
  if(!extra.length) extra = ["vol-p3", "vol-p4"].filter(art).map(function(id){ return {id: id, t: titleOf(id)}; });
  if(extra.length) html += '<h3 class="ed21-h">Study companions</h3><ul class="ed21-rows">' + extra.map(function(s){ return '<li><a href="#'+s.id+'"><b>'+esc(s.t || titleOf(s.id))+'</b><span>'+esc(lede(s.id))+'</span></a></li>'; }).join("") + '</ul>';
  el.innerHTML = html;
}
function roman(n){ var r = "", m = [[10,"X"],[9,"IX"],[5,"V"],[4,"IV"],[1,"I"]]; m.forEach(function(p){ while(n >= p[0]){ r += p[1]; n -= p[0]; } }); return r; }
function lede(id){ if(window.HCCPages) HCCPages.ready(id); var a = art(id), p = a ? (a.querySelector(".lede") || a.querySelector(":scope > p:not(.eyebrow)")) : null, s = p ? p.textContent.trim() : ""; var m1 = s.match(/^.*?[.!?](?=\s|$)/); if(m1) s = m1[0]; s = t(s); return s.length > 120 ? s.slice(0, 117).replace(/\s\S*$/, "") + "…" : s; }

/* ====================================================================== Library page */
/* Library, grouped by the reader's question (docs/product-audit/11 §2). Prayer moved to the Pray tab; the reader's own
   things (studies, notebook, plans, bookmarks, settings) moved to You. Every page keeps its address. */
var LIB = [
  ["Who?", ["ref-people", "ref-writers", "ref-succession", "ref-tree", "ref-churches"]],
  ["When?", ["ref-zoom", "ref-timeline", "ref-otd", "ref-councils", "ref-easter"]],
  ["Where?", ["ref-atlas", "ref-spread", "ref-places", "ref-councilmap", "bible-maps"]],
  ["What do the churches teach?", ["ref-traditions", "ref-doctrines", "ref-compare", "ref-heresies", "ref-debates", "ref-controversies", "ref-myths", "ref-glossary"]],
  ["Read the sources", ["ref-fathers", "ref-texts", "ref-docs", "ref-originals", "ref-sidebyside", "ref-bib"]],
  ["Worship and art", ["ref-rites", "ref-maronite", "ref-buildings", "ref-icons", "ref-gallery", "ref-images"]],
  ["Bible companions", ["bible-dcnt", "bible-canon", "bible-arcs"]],
  ["About this app", ["method", "ref-charter", "ref-register", "ref-report", "ref-tools"]]
];
window.HCCNav = {lib: LIB, sectionOf: sectionOf, title: titleOf, lede: lede, roman: roman};
function rows(ids){ return '<ul class="ed21-rows">' + ids.map(function(id){ return '<li><a href="#'+id+'"><b>'+esc(t(titleOf(id)))+'</b><span>'+esc(lede(id))+'</span></a></li>'; }).join("") + '</ul>'; }
function epT(id){ var x = window.HCCL10N && HCCL10N.ep(id); return x ? x[0] : EP[id] ? EP[id].t : ""; }   /* an episode's title in the reader's language */
function started(){
  var W = get("hcc.watch", {}) || {};
  return Object.keys(W).filter(function(id){ return EP[id] && W[id].p > 0.02 && W[id].p < 0.95; }).sort(function(x, y){ return (W[y].t || 0) - (W[x].t || 0); })[0];
}
function renderLibrary(){
  var el = art("library"); if(!el) return;
  var used = {library: 1, series: 1}, c = started();
  var html = '<p class="eyebrow">Library</p><h2>Library</h2><p class="lede">'+esc(t("The series, and reference tools grouped by the question you are asking: who, when, where, what the churches teach, and the sources themselves."))+'</p>';
  html += '<section class="ed21-lsec"><h3 class="ed21-h">The Series</h3><ul class="ed21-rows">' +
    '<li><a href="#series"><b>'+esc(t("Fifteen seasons"))+'</b><span>'+esc(t("From ancient Israel to today, in short episodes."))+'</span></a></li>' +
    (c ? '<li><a href="#'+c+'"><b>'+esc(t("Continue"))+'</b><span>'+esc(epT(c))+'</span></a></li>' : '<li><a href="#i-1"><b>'+esc(t("Start the story"))+'</b><span>'+esc(epT("i-1"))+'</span></a></li>') + '</ul></section>';
  LIB.forEach(function(g){
    var ids = g[1].filter(art); ids.forEach(function(id){ used[id] = 1; });
    if(ids.length) html += '<section class="ed21-lsec"><h3 class="ed21-h">'+esc(t(g[0]))+'</h3>' + rows(ids) + '</section>';
  });
  var more = ORDER.filter(function(id){ return (/^ref-|^bible-/).test(id) && !used[id] && !YOU[id] && !PRAY[id] && art(id); });
  if(more.length) html += '<section class="ed21-lsec"><h3 class="ed21-h">More</h3>' + rows(more) + '</section>';
  el.innerHTML = html;
}
/* You: the reader's own things */
function renderYou(){
  var el = art("you"); if(!el) return;
  var m = marks().filter(art), n = studies().length;
  var html = '<p class="eyebrow">You</p><h2>You</h2><p class="lede">'+esc(t("Your notes, studies, plans and bookmarks, kept on this device. Back them up to a file in Settings."))+'</p>';
  html += '<section class="ed21-lsec"><h3 class="ed21-h">'+esc(t("Your work"))+'</h3><ul class="ed21-rows">' +
    (art("ref-notebook") ? '<li><a href="#ref-notebook"><b>'+esc(t(titleOf("ref-notebook")))+'</b><span>'+esc(lede("ref-notebook"))+'</span></a></li>' : "") +
    '<li><a href="#studies"><b>'+esc(t("Studies"))+'</b><span>'+esc(t(n === 1 ? "{n} study" : "{n} studies").replace("{n}", n))+' · '+esc(t("questions with the evidence for and against"))+'</span></a></li>' +
    (art("ref-plans") ? '<li><a href="#ref-plans"><b>'+esc(t(titleOf("ref-plans")))+'</b><span>'+esc(lede("ref-plans"))+'</span></a></li>' : "") +
    ["ref-memory", "ref-journal", "ref-workspaces"].filter(art).map(function(id){ return '<li><a href="#'+id+'"><b>'+esc(t(titleOf(id)))+'</b><span>'+esc(lede(id))+'</span></a></li>'; }).join("") + '</ul></section>';
  html += '<section class="ed21-lsec"><h3 class="ed21-h">'+esc(t("Bookmarks"))+'</h3>' + (m.length ? '<ul class="ed21-rows ed21-marks">' + m.map(function(id){ var a = art(id); return '<li><a href="#'+id+'"><b>'+esc(a.dataset.title)+'</b>'+(a.dataset.ep ? '<span>'+esc(a.dataset.ep)+'</span>' : "")+'</a></li>'; }).join("") + '</ul>' : '<p class="ed21-empty">No bookmarks yet. Use <b>Bookmark</b> at the top of any episode or reference page to keep it here.</p>') + '</section>';
  html += '<section class="ed21-lsec"><h3 class="ed21-h">'+esc(t("Settings"))+'</h3><ul class="ed21-rows">' +
    '<li><a href="#ref-settings"><b>'+esc(t("Settings"))+'</b><span>'+esc(t("Look, tradition, language, backup, Bible editions, offline packs and updates"))+'</span></a></li>' +
    '<li><a href="#ref-charter"><b>'+esc(t(titleOf("ref-charter")))+'</b><span>'+esc(t("How texts are chosen and corrected; the app collects nothing."))+'</span></a></li></ul></section>';
  el.innerHTML = html;
}

/* ====================================================================== Studies: data */
var SK = "hcc.studies";
function studies(){ var s = get(SK, null); return s && Array.isArray(s.list) ? s.list : []; }
function saveStudies(list){ put(SK, {v: 1, list: list, folders: folders()}); }
/* folders: {id, name, shut}; a study's .folder names one. A study whose folder is gone is simply outside any folder. */
function folders(){ var s = get(SK, null); return s && Array.isArray(s.folders) ? s.folders : []; }
function saveFolders(f){ put(SK, {v: 1, list: studies(), folders: f}); }
function folderId(name){
  name = String(name || "").trim().slice(0, 80); if(!name) return "";
  var f = folders(), x = f.filter(function(y){ return y.name === name; })[0];
  if(!x){ x = {id: uid(), name: name}; f.push(x); saveFolders(f); }
  return x.id;
}
/* a name for a new folder or study, in the app's own sheet; cb gets the trimmed name, or "" if cancelled */
function askName(title, value, cb){ HCCAsk({title: title, input: {label: "Name", value: value, max: 80}, ok: "Save"}, function(v){ cb(v || ""); }); }
function find(id){ return studies().filter(function(s){ return s.id === id; })[0] || null; }
function update(id, fn){ var list = studies(), s = list.filter(function(x){ return x.id === id; })[0]; if(!s) return null; fn(s); s.updated = Date.now(); saveStudies(list); return s; }
function newStudy(title){
  var s = {id: uid(), title: title || "Untitled study", overview: "", sides: [{label: "For", items: []}, {label: "Against", items: []}], created: Date.now(), updated: Date.now()};
  var list = studies(); list.unshift(s); saveStudies(list); return s;
}
function seed(){
  if(get("hcc.studies.seeded", false) || get(SK, null)) return;
  put("hcc.studies.seeded", true);
  function v(b, c, v1, v2, note){ return {id: uid(), type: "verse", b: b, c: c, v: v1, v2: v2 || v1, note: note || ""}; }
  function f(author, work, date, quote, note){ return {id: uid(), type: "father", author: author, work: work, date: date, quote: quote, note: note || ""}; }
  /* Pastor aeternus (#text-pastor) is on ref-texts, a lazy page: look for it without making the whole page HTML */
  var pa = document.getElementById("text-pastor") || (window.HCCPages && HCCPages.owner("text-pastor") ? {dataset: {docId: "pastor"}} : null);
  var s = {id: uid(), title: "The papacy", created: Date.now(), updated: Date.now(),
    overview: "An example to show how a study works. It gathers evidence commonly cited on each side of the question of Roman primacy, without a verdict. Edit, add or delete anything, or start your own study.",
    sides: [
      {label: "For Roman primacy", items: [
        v("MAT", 16, 18, 19, "“On this rock”: read in Catholic tradition as Peter himself; others read the rock as Peter’s confession of faith or as Christ."),
        v("LUK", 22, 31, 32, "Christ prays that Peter’s faith will not fail and charges him to strengthen his brothers."),
        v("JOH", 21, 15, 17, "“Feed my sheep”: the threefold pastoral charge to Peter."),
        f("Ignatius of Antioch", "Letter to the Romans, greeting", "c. 110", "…which also presides in the place of the region of the Romans, worthy of God, worthy of honour … and which presides over love.", "Read by some as an early sign of Roman precedence; by others as a precedence of charity rather than of jurisdiction. Trans. ANF 1."),
        f("Irenaeus of Lyons", "Against Heresies 3.3.2", "c. 180", "For it is a matter of necessity that every Church should agree with this Church, on account of its pre-eminent authority.", "The Latin (convenire ad) can mean “agree with” or “resort to”; the original Greek is lost. Trans. ANF 1."),
        pa ? {id: uid(), type: "doc", doc: pa.dataset.docId, note: "The First Vatican Council (1870) defines the pope’s primacy of jurisdiction and infallibility."} : null,
        {id: uid(), type: "ep", ep: "vii-4", note: "Background: how Roman bishops from Damasus to Gregory argued for their primacy."}
      ].filter(Boolean)},
      {label: "Against Roman primacy", items: [
        v("GAL", 2, 11, 11, "Paul opposes Peter to his face at Antioch."),
        v("ACT", 15, 19, 20, "At the Jerusalem council it is James who gives the decisive judgement."),
        v("EPH", 2, 20, 20, "The Church is built on the foundation of the apostles and prophets, with Christ as cornerstone."),
        v("1PE", 5, 1, 1, "Peter calls himself a “fellow elder”."),
        {id: uid(), type: "note", title: "Council of Nicaea (325), canon 6", text: "Let the ancient customs in Egypt, Libya and Pentapolis prevail, that the Bishop of Alexandria have jurisdiction in all these, since the like is customary for the Bishop of Rome also.", note: "Rome’s authority is cited as a regional custom, the model for Alexandria’s. Catholic readers stress that Rome is the reference point."},
        f("Cyprian of Carthage", "Seventh Council of Carthage, opening address", "256", "For neither does any of us set himself up as a bishop of bishops, nor by tyrannical terror does any compel his colleague to the necessity of obedience.", "Spoken during the dispute with Pope Stephen over rebaptism. Trans. ANF 5."),
        f("Gregory the Great", "Letters, Book VII, 33 (to the Emperor Maurice)", "597", "Now I confidently say that whosoever calls himself, or desires to be called, Universal Priest, is in his elation the precursor of Antichrist.", "Aimed at the patriarch of Constantinople’s title “ecumenical patriarch”. Catholic readers note that Gregory still claimed Rome’s care for all the churches. Trans. NPNF 2.13."),
        {id: uid(), type: "ep", ep: "vii-6", note: "Background: how the Orthodox and others distinguish primacy from supremacy in today’s dialogue."}
      ]}
    ]};
  saveStudies([s]);
}

/* ====================================================================== Studies: Bible, documents, episodes */
var BIB = function(){ return window.HCCBible || {}; };
function vLabel(it){ var B = BIB(); var l = B.label ? B.label(it.b, it.c, it.v, it.v2) : (it.b + " " + it.c + ":" + it.v + (it.v2 && it.v2 !== it.v ? "–" + it.v2 : "")); return l; }
function docs(){ if(window.HCCPages) HCCPages.ready("ref-texts"); return $$("details.doctext").map(function(d){ return {id: d.dataset.docId, title: d.dataset.title, date: d.dataset.date, fam: d.dataset.fam, el: d.id}; }); }
function docBy(id){ return docs().filter(function(d){ return d.id === id; })[0] || null; }

/* imported study files are untrusted: only known item types, and only http(s) links */
function safeType(t){ return Object.prototype.hasOwnProperty.call(TYPES, t) ? t : "note"; }
function safeUrl(u){
  try { var x = new URL(String(u), location.href); return (x.protocol === "http:" || x.protocol === "https:") ? x.href : ""; } catch(e){ return ""; }
}
/* ====================================================================== Studies: kinds of evidence
   Every kind in one place. A kind gives:
     name        the label in the study and the "Kind of evidence" choice
     plain(it)   {h, sub, body, url}: its words, for the Word handout, Markdown, slides and cards
     html(it)    {head, main}: the item in the study, with its links (default: built from plain)
     form(it, F) the fields of the add/edit sheet (F: field, inp, area, sel helpers)
     check(x)    an error sentence, or ""
     card        true if "Share card" makes a quotation card of it
     keep        fields carried over that the form does not show (ids from where it was added)
   Imported files are cleaned by js/schema.js, which knows the same kinds: add a new kind there too. */
var X3 = window.__X3__ || {};
function councilOf(id){ return (X3.councils || {})[id] || null; }
function tradName(id){ var l = (window.HCCPrayers && HCCPrayers.trads) || []; return (l.filter(function(x){ return x[0] === id; })[0] || [])[1] || ""; }
function prayerOf(id){ return window.HCCPrayers && HCCPrayers.get ? HCCPrayers.get(id) : null; }
function quoteHTML(q){ return q ? '<blockquote class="st-q">'+esc(q)+'</blockquote>' : ""; }
/* "What the churches teach" (#ref-traditions, a lazy page): its topics, and each tradition's summary and first quotation */
var TEACH = null;
function teach(){
  if(TEACH) return TEACH;
  var d = document.createElement("div"); d.innerHTML = U.pageHtml("ref-traditions"); TEACH = [];
  $$(".tr-topic", d).forEach(function(sec){
    var h = $("h3", sec), topic = {id: sec.id.replace(/^tr-/, ""), title: h ? h.textContent.trim() : sec.id, rows: []};
    $$(".tr-row", sec).forEach(function(r){
      var q = $(".tr-q p", r), f = $(".tr-q footer", r);
      topic.rows.push({trad: r.dataset.trad, name: ($(".tr-t", r) || {}).textContent || r.dataset.trad, text: ($(".tr-s", r) || {}).textContent || "", quote: q ? q.textContent.replace(/^[“"]|[”"]$/g, "") : "", src: f ? f.textContent.trim() : ""});
    });
    TEACH.push(topic);
  });
  return TEACH;
}
var TEXTS = null;
function texts(cb){ if(TEXTS) return cb(TEXTS); if(!window.HCCTexts) return cb([]); HCCTexts.catalog(function(c){ TEXTS = c || []; cb(TEXTS); }); }

var KIND = {
  verse: {name: "Scripture", card: true, keep: ["b", "c", "v", "v2"],
    plain: function(it){ return {h: vLabel(it), sub: it.ed || "", body: it.text || ""}; },
    html: function(it){ return {head: '<button type="button" class="st-ref" data-goverse="'+esc(it.b+"~"+it.c+"~"+it.v)+'">'+esc(vLabel(it))+'</button>' + (it.ed ? ' <small>'+esc(it.ed)+'</small>' : "") + ' <button type="button" class="st-par" data-parverse="'+esc(it.b+"~"+it.c+"~"+it.v)+'">'+esc(t("Parallel"))+'</button>',
      main: '<p class="st-q" data-vtext="'+esc(it.id)+'">'+(it.text ? esc(it.text) : '<span class="st-load">Loading the verse…</span>')+'</p>'}; },
    form: function(it, F){ return F.field("ref", "Bible reference", F.inp("ref", it.b ? vLabel(it) : "", "Matthew 16:18-19"), "A book, chapter and verse or range, e.g. Jn 21:15-17") + '<div class="ed21-prev" aria-live="polite"></div>'; },
    check: function(x){ return x.b ? "" : "Enter a Bible reference, e.g. John 21:15-17."; }},
  father: {name: "Church Father", card: true, keep: ["ft", "src"],
    plain: function(it){ return {h: it.author || "Church Father", sub: [it.work, it.date].filter(Boolean).join(", "), body: it.quote || "", src: it.src}; },
    html: function(it){
      var m = quoteHTML(it.quote), au = window.HCCAuth ? HCCAuth.match(it.author, it.work) : "";
      if(it.ft) m += '<p class="st-ctx"><a href="#ref-fathers~'+esc(it.ft)+'">Read in context</a>'+(it.src ? ' <small>'+esc(it.src)+'</small>' : "")+'</p>';
      if(au) m += HCCAuth.box(au, false);
      return {head: '<b>'+esc(it.author || "Unknown")+'</b>' + (it.work || it.date ? ' <small>'+esc([it.work, it.date].filter(Boolean).join(" · "))+'</small>' : ""), main: m};
    },
    label: function(it){ return (it.author || "Father") + (it.work ? ", " + it.work : ""); },
    form: function(it, F){ return '<div class="ed21-find"><p>Find a Father’s comment on a verse</p><div class="ed21-row">'+F.inp("fref", "", "Matthew 16:18")+'<button type="button" class="btn-sm" data-ff="1">Find</button></div><div class="ed21-fl" aria-live="polite"></div></div>' +
      F.field("author", "Author", F.inp("author", it.author, "Irenaeus of Lyons")) + F.field("work", "Work and passage", F.inp("work", it.work, "Against Heresies 3.3.2")) + F.field("date", "Date", F.inp("date", it.date, "c. 180")) + F.field("quote", "Quotation", F.area("quote", it.quote, 4)); },
    check: function(x){ return x.author || x.quote ? "" : "Add at least the author or the quotation."; }},
  text: {name: "Early text", card: true, keep: ["src", "author"],
    plain: function(it){ return {h: it.work || "Early Christian text", sub: it.author || "", body: it.quote || "", src: it.src}; },
    html: function(it){ return {head: '<b>'+esc(it.work || "Early Christian text")+'</b>' + (it.author ? ' <small>'+esc(it.author)+'</small>' : ""),
      main: quoteHTML(it.quote) + (it.ft ? '<p class="st-ctx"><a href="#ref-fathers~'+esc(it.ft)+'">Read in context</a>'+(it.src ? ' <small>'+esc(it.src)+'</small>' : "")+'</p>' : "")}; },
    form: function(it, F){
      var w = String(it.ft || "").split("~");
      setTimeout(function(){ texts(function(c){ var s = document.getElementById("ed21f-tw"); if(!s) return; s.innerHTML = '<option value="">Choose a text…</option>' + c.map(function(m){ return '<option value="'+esc(m.id)+'"'+(m.id === w[0] ? " selected" : "")+'>'+esc(m.author + ", " + m.title)+'</option>'; }).join(""); if(w[0]) s.dispatchEvent(new Event("change", {bubbles: true})); }); }, 0);
      return F.field("tw", "Text", '<select id="ed21f-tw" data-x="tw"><option value="">Loading the texts…</option></select>') + F.field("tn", "Chapter or section", '<select id="ed21f-tn" data-x="tn" data-was="'+esc(w[1] || "")+'"></select>') +
        F.field("quote", "Passage", F.area("quote", it.quote, 4), "Paste the sentences that matter, from the text in this app.") + '<input type="hidden" data-f="ft" value="'+esc(it.ft || "")+'"><input type="hidden" data-f="work" value="'+esc(it.work || "")+'">';
    },
    change: function(e, P){
      var c = TEXTS || [], wsel = P.querySelector("#ed21f-tw"), nsel = P.querySelector("#ed21f-tn"); if(!wsel || !nsel) return;
      var m = c.filter(function(x){ return x.id === wsel.value; })[0];
      if(e.target === wsel){ nsel.innerHTML = m ? (m.chapters || []).map(function(ch){ return '<option value="'+esc(ch[0])+'"'+(ch[0] === nsel.dataset.was ? " selected" : "")+'>'+esc(ch[0] === "0" ? (ch[1] || "Preface") : ch[0] + (ch[1] ? " · " + ch[1] : ""))+'</option>'; }).join("") : ""; nsel.dataset.was = ""; }
      var ft = P.querySelector('[data-f="ft"]'), wk = P.querySelector('[data-f="work"]');
      if(m && nsel.value){ ft.value = m.id + "~" + nsel.value; wk.value = HCCTexts.cite(m.id, nsel.value) || m.title; P._extra = {author: m.author, src: "trans. " + m.tr}; } else { ft.value = ""; wk.value = ""; }
    },
    check: function(x){ return x.ft ? "" : "Choose a text and a chapter."; }},
  doc: {name: "Document", card: true,
    plain: function(it){ var d = docBy(it.doc); return {h: d ? d.title : it.title || "Document", sub: d && d.date || "", body: it.quote || ""}; },
    html: function(it){ var d = docBy(it.doc); return {head: d ? '<a href="#'+esc(d.el)+'" data-opendoc="'+esc(d.el)+'">'+esc(d.title)+'</a> <small>'+esc(d.date || "")+'</small>' : '<b>'+esc(it.title || "Document")+'</b>', main: quoteHTML(it.quote)}; },
    form: function(it, F){
      var fams = {}; docs().forEach(function(d){ (fams[d.fam] = fams[d.fam] || []).push(d); });
      return F.field("doc", "Document", F.sel("doc", '<option value="">Choose a document…</option>' + Object.keys(fams).map(function(f){ return '<optgroup label="'+esc(f)+'">' + fams[f].map(function(d){ return '<option value="'+esc(d.id)+'"'+(d.id === it.doc ? " selected" : "")+'>'+esc(d.title)+(d.date ? " ("+esc(d.date)+")" : "")+'</option>'; }).join("") + '</optgroup>'; }).join(""))) +
        F.field("quote", "Excerpt (optional)", F.area("quote", it.quote, 4), "Paste the sentence that matters.");
    },
    check: function(x){ return x.doc ? "" : "Choose a document."; }},
  council: {name: "Council", card: true,
    plain: function(it){ var c = councilOf(it.council); return {h: c ? c.n : it.title || "Council", sub: [it.title && c ? it.title : "", c ? (c.s === c.e ? c.s : c.s + "–" + c.e) + (c.pl ? ", " + c.pl : "") : ""].filter(Boolean).join(" · "), body: it.quote || (c && !it.note ? c.d : "")}; },
    html: function(it){ var c = councilOf(it.council), p = KIND.council.plain(it);
      return {head: (c ? '<a href="#'+esc(c.ep || "ref-councils")+'">'+esc(c.n)+'</a>' : '<b>'+esc(p.h)+'</b>') + (p.sub ? ' <small>'+esc(p.sub)+'</small>' : ""), main: it.quote ? quoteHTML(it.quote) : p.body ? '<p class="st-q st-syn">'+esc(p.body)+'</p>' : ""}; },
    label: function(it){ var c = councilOf(it.council); return (c ? c.n : "Council") + (it.title ? ", " + it.title : ""); },
    form: function(it, F){
      var C = X3.councils || {}, ids = Object.keys(C).sort(function(a, b){ return C[a].s - C[b].s; });
      return F.field("council", "Council", F.sel("council", '<option value="">Choose a council…</option>' + ids.map(function(id){ return '<option value="'+esc(id)+'"'+(id === it.council ? " selected" : "")+'>'+esc(C[id].n + " (" + C[id].s + ")")+'</option>'; }).join(""))) +
        F.field("title", "Canon or session (optional)", F.inp("title", it.title, "Canon 6")) + F.field("quote", "Text (optional)", F.area("quote", it.quote, 4), "The words of the canon or decree.");
    },
    check: function(x){ return x.council ? "" : "Choose a council."; }},
  teach: {name: "Church teaching", card: true, keep: ["topic", "trad", "tradName", "title", "text", "quote", "src"],
    plain: function(it){ return {h: (it.tradName || it.trad || "") + ": " + (it.title || ""), sub: it.src || "", body: it.quote ? "“" + it.quote + "”" : it.text || ""}; },
    html: function(it){ return {head: '<a href="#ref-traditions">'+esc((it.tradName || it.trad) + ": " + (it.title || ""))+'</a>', main: (it.text ? '<p class="st-q st-syn">'+esc(it.text)+'</p>' : "") + (it.quote ? quoteHTML(it.quote) : "") + (it.src ? '<p class="st-ctx"><small>'+esc(it.src)+'</small></p>' : "")}; },
    form: function(it, F){
      var T = teach();
      return F.field("tt", "What the churches teach", '<select id="ed21f-tt" data-x="tt"><option value="">Choose a topic and a church…</option>' + T.map(function(tp){ return '<optgroup label="'+esc(tp.title)+'">' + tp.rows.map(function(r){ var v = tp.id + "~" + r.trad; return '<option value="'+esc(v)+'"'+(v === it.topic + "~" + it.trad ? " selected" : "")+'>'+esc(r.name)+'</option>'; }).join("") + '</optgroup>'; }).join("") + '</select>') +
        '<div class="ed21-prev st-tprev" aria-live="polite"></div>';
    },
    change: function(e, P){
      var v = (P.querySelector("#ed21f-tt") || {}).value || "", p = v.split("~"), tp = teach().filter(function(x){ return x.id === p[0]; })[0], r = tp && tp.rows.filter(function(x){ return x.trad === p[1]; })[0];
      P._extra = r ? {topic: tp.id, trad: r.trad, tradName: r.name, title: tp.title, text: r.text, quote: r.quote, src: r.src} : {};
      var pv = P.querySelector(".st-tprev"); if(pv) pv.innerHTML = r ? '<p class="ed21-pt">'+esc(r.text)+'</p>' + (r.quote ? '<p class="ed21-pt">“'+esc(r.quote)+'” <small>'+esc(r.src)+'</small></p>' : "") : "";
    },
    check: function(x){ return x.topic && x.trad ? "" : "Choose a topic and a church."; }},
  prayer: {name: "Prayer", card: true, keep: ["title", "trad"],
    plain: function(it){ var p = prayerOf(it.pid); return {h: it.title || (p && p.t) || "Prayer", sub: it.trad || "", body: it.quote || (p && HCCPrayers.plain ? String(HCCPrayers.plain(p) || "").slice(0, 900) : "")}; },
    html: function(it){ var pl = KIND.prayer.plain(it); return {head: '<button type="button" class="st-ref" data-openprayer="'+esc(it.pid)+'">'+esc(pl.h)+'</button>' + (pl.sub ? ' <small>'+esc(pl.sub)+'</small>' : ""), main: pl.body ? quoteHTML(pl.body.length > 600 ? pl.body.slice(0, 597).replace(/\s\S*$/, "") + "…" : pl.body) : ""}; },
    form: function(it, F){
      var L = window.HCCPrayers ? HCCPrayers.list : [], by = {};
      L.forEach(function(p){ (by[p.tr || ""] = by[p.tr || ""] || []).push(p); });
      return F.field("pid", "Prayer", F.sel("pid", '<option value="">Choose a prayer…</option>' + Object.keys(by).map(function(k){ return '<optgroup label="'+esc(tradName(k) || "Your prayers")+'">' + by[k].map(function(p){ return '<option value="'+esc(p.id)+'"'+(p.id === it.pid ? " selected" : "")+'>'+esc(p.t)+'</option>'; }).join("") + '</optgroup>'; }).join(""))) +
        F.field("quote", "Words to quote (optional)", F.area("quote", it.quote, 3), "Leave empty to show the prayer itself.");
    },
    change: function(e, P){ var s = P.querySelector('[data-f="pid"]'), p = s && prayerOf(s.value); P._extra = p ? {title: p.t, trad: tradName(p.tr)} : {}; },
    check: function(x){ return x.pid ? "" : "Choose a prayer."; }},
  ep: {name: "Episode",
    plain: function(it){ var e = EP[it.ep]; return {h: e ? e.t : titleOf(it.ep), sub: e && e.g || "", body: e && e.y || ""}; },
    html: function(it){ var e = EP[it.ep]; return {head: e ? '<a href="#'+esc(it.ep)+'">'+esc(e.t)+'</a> <small>'+esc(e.g || "")+'</small>' : '<b>'+esc(titleOf(it.ep))+'</b>', main: e && e.y && !it.note ? '<p class="st-q st-syn">'+esc(e.y)+'</p>' : ""}; },
    form: function(it, F){ return F.field("ep", "Episode", F.sel("ep", '<option value="">Choose an episode…</option>' + SE.map(function(se){ return '<optgroup label="'+esc((se.l ? se.l + ": " : "") + se.t)+'">' + (se.e || []).map(function(id){ var e = EP[id]; return e ? '<option value="'+id+'"'+(id === it.ep ? " selected" : "")+'>'+esc(e.g + " · " + e.t)+'</option>' : ""; }).join("") + '</optgroup>'; }).join(""))); },
    check: function(x){ return x.ep ? "" : "Choose an episode."; }},
  note: {name: "Note", ownNote: true,
    plain: function(it){ return {h: it.title || "Note", sub: "", body: it.text || ""}; },
    html: function(it){ return {head: '<b>'+esc(it.title || "Note")+'</b>', main: it.text ? '<p class="st-q st-pre">'+esc(it.text)+'</p>' : ""}; },
    label: function(it){ return it.title || String(it.text || "Note").slice(0, 60); },
    form: function(it, F){ return F.field("title", "Title (optional)", F.inp("title", it.title)) + F.field("text", "Note", F.area("text", it.text, 5)); },
    check: function(x){ return x.text || x.title ? "" : "Write the note first."; }},
  link: {name: "Link",
    plain: function(it){ return {h: it.title || it.url || "Link", sub: "", body: "", url: safeUrl(it.url)}; },
    html: function(it){ var su = it.url ? safeUrl(it.url) : "";
      return {head: su ? '<a href="'+esc(su)+'" target="_blank" rel="noopener noreferrer">'+esc(it.title || it.url)+' ↗</a>' : '<b>'+esc(it.title || "Link")+'</b>', main: it.url ? '<p class="st-url">'+esc(String(it.url).replace(/^https?:\/\//, "").slice(0, 70))+'</p>' : ""}; },
    form: function(it, F){ return F.field("title", "Title", F.inp("title", it.title, "Article or book title")) + F.field("url", "Web address", F.inp("url", it.url, "https://")); },
    check: function(x){ return /^https?:\/\/\S+\.\S+/.test(x.url || "") ? "" : "Enter a full web address starting with https://"; }}
};
var TYPES = {}; Object.keys(KIND).forEach(function(k){ TYPES[k] = KIND[k].name; });
function kindOf(it){ return KIND[safeType(it && it.type)]; }
function plainOf(it){ return kindOf(it).plain(it); }
function itemHTML(it, si, ii, n, L){
  var head = "", main = "", go = "";
  if(safeType(it.type) !== it.type){ it = {id: it.id, type: "note", title: it.title, text: it.text || it.quote, note: it.note}; }
  var hm = kindOf(it).html(it); head = hm.head; main = hm.main;
  var re = L && it.answers && L.at[it.answers] ? '<p class="st-re">'+svg("reply")+'<span>Answers '+goBtn(L, it.answers)+'</span></p>' : "";
  var rby = L && L.by[it.id] ? '<p class="st-rby"><span>Answered by '+L.by[it.id].map(function(id){ return goBtn(L, id); }).join(", ")+'</span></p>' : "";
  return '<li class="st-it t-'+esc(it.type)+(L && L.by[it.id] ? " is-answered" : "")+'" data-si="'+(+si)+'" data-ii="'+(+ii)+'" data-id="'+esc(it.id || "")+'">'+re+'<p class="st-kind">'+esc(TYPES[it.type] || "")+'</p><div class="st-head">'+head+'</div>'+main+
    (it.note ? '<p class="st-note">'+esc(it.note)+'</p>' : "") + rby +
    '<div class="st-acts"><button type="button" data-st="edit">Edit</button><button type="button" data-st="answer">Answer this</button>'+((it.type === "verse" || (kindOf(it).card && plainOf(it).body)) && window.HCCCard ? '<button type="button" data-st="card">Share card</button>' : "")+'<button type="button" data-st="move">Move to '+esc(shortSide(si === 0 ? 1 : 0))+'</button>' +
    (ii > 0 ? '<button type="button" data-st="up" aria-label="Move up">↑</button>' : "") + (ii < n - 1 ? '<button type="button" data-st="down" aria-label="Move down">↓</button>' : "") +
    '<button type="button" data-st="del" class="st-del">Delete</button></div></li>';
}
var CUR = null, VIEW = "cols";
/* linked answers: an item may record the id of the item it answers (it.answers) */
function itemLabel(it){ if(!it) return ""; var k = kindOf(it); return k.label ? k.label(it) : k.plain(it).h; }
function links(s){
  var at = {}, by = {};
  s.sides.forEach(function(sd, si){ sd.items.forEach(function(it, ii){ at[it.id] = {si: si, ii: ii, it: it}; }); });
  s.sides.forEach(function(sd){ sd.items.forEach(function(it){ if(it.answers && at[it.answers] && it.answers !== it.id) (by[it.answers] = by[it.answers] || []).push(it.id); }); });
  return {at: at, by: by};
}
function goBtn(L, id){ var x = L.at[id]; return x ? '<button type="button" class="st-go" data-goit="'+esc(id)+'">'+esc(itemLabel(x.it))+'</button> <small>'+esc(shortSide(x.si))+'</small>' : ""; }
function shortSide(i){ var s = CUR && CUR.sides[i]; return s ? s.label : (i ? "Against" : "For"); }

/* ====================================================================== Studies: backlinks from the rest of the app
   "In your studies: Papacy (For, 3 items)" under a verse, on an episode, a person, a writer or a council. */
function sameName(a, b){ a = U.norm(a); b = U.norm(b); return !!a && !!b && (a.indexOf(b) >= 0 || b.indexOf(a) >= 0); }
var MATCH = {
  verse: function(q, it){ return it.type === "verse" && it.b === q.b && +it.c === +q.c && +q.v >= +it.v && +q.v <= +(it.v2 || it.v); },
  council: function(q, it){ return it.type === "council" && it.council === q.id; },
  ep: function(q, it){ return it.type === "ep" && it.ep === q.id; },
  person: function(q, it){ return (it.type === "father" || it.type === "text") && sameName(it.author, q.name); }
};
function backlinks(q){
  var m = MATCH[q && q.k], hits = []; if(!m) return "";
  studies().forEach(function(s){ (s.sides || []).forEach(function(sd, si){ var n = (sd.items || []).filter(function(it){ return m(q, it); }).length; if(n) hits.push({s: s, sd: sd, n: n}); }); });
  if(!hits.length) return "";
  return '<p class="st-bl">' + svg("studies") + '<span>' + esc(t("In your studies:")) + ' ' + hits.slice(0, 6).map(function(h){
    return '<a href="#studies~' + esc(h.s.id) + '">' + esc(h.s.title) + '</a> <small>(' + esc(h.sd.label) + ', ' + esc(t(h.n === 1 ? "1 item" : "{n} items", {n: h.n})) + ')</small>'; }).join(", ") + '</span></p>';
}
/* the doctrine hubs a study belongs to: the one the reader chose, or those its title names (js/hubs.js) */
function hubsOf(s){ return s.hub ? [s.hub] : window.HCCHubs && HCCHubs.guess ? HCCHubs.guess(s.title) : []; }
function forHub(k){ return studies().filter(function(s){ return hubsOf(s).indexOf(k) >= 0; }); }
/* an episode page ends with the line, when a study cites it */
function epLinks(id){
  var a = art(id); if(!a || !EP[id]) return;
  var old = $(".st-bl-ep", a), h = backlinks({k: "ep", id: id});
  if(!h){ if(old) old.remove(); return; }
  if(!old){ old = document.createElement("aside"); old.className = "st-bl-ep"; a.appendChild(old); }
  if(old._h !== h){ old.innerHTML = h; old._h = h; }
}

/* ====================================================================== Studies: views */
var STV = art("studies"), showSide = 0;
/* the list: search, sort, folders, and a select mode for moving, sharing or deleting several studies at once */
var FIND = "", SORT = "updated", SEL = null;
function renderStudies(){
  if(!STV) return;
  var parts = hashId().split("~"), id = parts[1];
  if(id){ var s = find(id); if(s){ renderStudy(s); return; } }
  CUR = null;
  var none = !studies().length && !folders().length;
  STV.innerHTML = '<p class="eyebrow">Your research</p><h2>Studies</h2><p class="lede">Gather the evidence on a question, for and against: Scripture, the Church Fathers, councils and documents, episodes and your own notes.</p>' +
    '<div class="ed21-acts"><button type="button" class="btn-sm pri" data-st="new">'+svg("plus")+'New study</button><button type="button" class="btn-sm" data-st="ready">Ready-made studies</button><button type="button" class="btn-sm" data-st="newfold">New folder</button><label class="btn-sm">Import study files<input type="file" multiple accept="application/json,.json,application/zip,.zip" hidden data-st="import"></label>' +
    (none ? "" : '<button type="button" class="btn-sm" data-st="select" aria-pressed="'+!!SEL+'">'+esc(t(SEL ? "Done" : "Select"))+'</button>') + '</div>' +
    (none ? "" : '<div class="st-tools-row"><label class="vh" for="stFind">'+esc(t("Find a study"))+'</label><input id="stFind" type="search" placeholder="'+esc(t("Find a study"))+'" value="'+esc(FIND)+'" autocomplete="off">' +
      '<label class="vh" for="stSort">'+esc(t("Sort"))+'</label><select id="stSort">' + [["updated", "Recently changed"], ["title", "Title"], ["size", "Most evidence"]].map(function(o){ return '<option value="'+o[0]+'"'+(SORT === o[0] ? " selected" : "")+'>'+esc(t(o[1]))+'</option>'; }).join("") + '</select></div>') +
    '<div class="st-listbox"></div>';
  renderList();
}
function size(s){ return s.sides.reduce(function(a, sd){ return a + sd.items.length; }, 0); }
function renderList(){
  var box = STV && $(".st-listbox", STV); if(!box) return;
  var all = studies(), fs = folders(), inF = {}, q = U.norm(FIND.trim());
  fs.forEach(function(f){ inF[f.id] = 1; });
  var list = all.filter(function(s){ return !q || U.norm(s.title + " " + (s.overview || "")).indexOf(q) >= 0; });
  list.sort(SORT === "title" ? function(x, y){ return x.title.localeCompare(y.title); } : SORT === "size" ? function(x, y){ return size(y) - size(x); } : function(x, y){ return (y.updated || y.created) - (x.updated || x.created); });
  function row(s){
    var a = s.sides[0] || {items: []}, b = s.sides[1] || {items: []};
    var inner = '<strong>'+esc(s.title)+'</strong>' + (s.overview ? '<span>'+esc(s.overview.length > 160 ? s.overview.slice(0, 157).replace(/\s\S*$/, "") + "…" : s.overview)+'</span>' : "") +
      '<em>'+esc(a.label)+' '+a.items.length+' · '+esc(b.label)+' '+b.items.length+' · '+esc(new Date(s.updated || s.created).toLocaleDateString())+'</em>';
    return SEL ? '<li><label class="st-pick"><input type="checkbox" data-pick="'+esc(s.id)+'"'+(SEL[s.id] ? " checked" : "")+'><span class="st-pickb">'+inner+'</span></label></li>'
               : '<li><a href="#studies~'+esc(s.id)+'">'+inner+'</a></li>';
  }
  function rowsOf(l){ return '<ul class="st-list">' + l.map(row).join("") + '</ul>'; }
  var html = "", n = SEL ? Object.keys(SEL).length : 0;
  if(SEL) html += '<div class="st-selbar" role="region" aria-label="'+esc(t("Selected studies"))+'"><b>'+esc(t(n === 1 ? "1 selected" : "{n} selected", {n: n}))+'</b>' +
    '<label class="vh" for="stMoveTo">'+esc(t("Move to folder"))+'</label><select id="stMoveTo"'+(n ? "" : " disabled")+'><option value="">'+esc(t("Move to folder"))+'…</option><option value="__out">'+esc(t("Not in a folder"))+'</option>' + fs.map(function(f){ return '<option value="'+esc(f.id)+'">'+esc(f.name)+'</option>'; }).join("") + '<option value="__new">'+esc(t("New folder"))+'…</option></select>' +
    '<button type="button" class="btn-sm" data-st="selzip"'+(n ? "" : " disabled")+'>'+esc(t("Share as a ZIP"))+'</button><button type="button" class="btn-sm st-del" data-st="seldel"'+(n ? "" : " disabled")+'>'+esc(t("Delete"))+'</button>' +
    '<button type="button" class="btn-sm" data-st="selall">'+esc(t(n === list.length && n ? "Select none" : "Select all"))+'</button></div>';
  if(!all.length && !fs.length){
    html += '<div class="st-empty"><h3>Start with a question</h3><p>For example: “Was the papacy part of the early Church?” Add the verses, Fathers and documents you find on each side as you read. Every verse menu, Fathers excerpt, document and episode has <b>Add to study</b>.</p><button type="button" class="btn-sm pri" data-st="new">New study</button></div>';
  } else if(!list.length && q){
    html += '<p class="ed21-empty">'+esc(t("No study matches “{q}”.", {q: FIND.trim()}))+' <button type="button" class="btn-sm" data-st="clearfind">'+esc(t("Show all studies"))+'</button></p>';
  } else {
    var loose = list.filter(function(s){ return !inF[s.folder]; });
    html += fs.map(function(f){
      var l = list.filter(function(s){ return s.folder === f.id; });
      if(q && !l.length) return "";
      return '<details class="st-fold" data-fold="'+esc(f.id)+'"'+(f.shut && !q ? "" : " open")+'><summary>'+esc(f.name)+' <small>'+l.length+'</small></summary>' +
        '<div class="ed21-acts"><button type="button" class="btn-sm" data-st="zipfold"'+(l.length ? "" : " disabled")+'>'+esc(t("Share folder"))+'</button><button type="button" class="btn-sm" data-st="renfold">Rename folder</button><button type="button" class="btn-sm" data-st="delfold">Delete folder</button></div>' +
        (l.length ? rowsOf(l) : '<p class="ed21-empty">No studies here yet. Open a study and choose this folder.</p>') + '</details>';
    }).join("") + (fs.length && loose.length ? '<h3 class="st-fh">Not in a folder</h3>' : "") + (loose.length ? rowsOf(loose) : "");
  }
  box.innerHTML = html;
}
/* a study as the file "Share as a file" writes, and several as one ZIP (which "Import study files" reads back) */
function studyFile(s){ var c = JSON.parse(JSON.stringify(s)); delete c.folder; return JSON.stringify({app: "church-history", kind: "study", v: 1, study: c}, null, 1); }
function fileName(s){ return String(s || "").replace(/[\\\/:*?"<>|\u0000-\u001f]+/g, "-").trim().slice(0, 80) || "Studies"; }
function shareZip(name, list){
  var used = {};
  var files = list.map(function(s){ var b = slug(s.title), k = b, i = 2; while(used[k]) k = b + "-" + i++; used[k] = 1; return [k + ".study.json", studyFile(s)]; });
  download(fileName(name) + ".zip", "application/zip", U.zip(files));
}
function selected(){ return studies().filter(function(s){ return SEL && SEL[s.id]; }); }
/* the argument map (roadmap F-11): each claim with the answers given to it, drawn left to right as boxes and curves.
   mapLayout is pure (positions only); mapSVG draws it. A box opens the item in "Both sides"; Threads is the same as a list. */
var AM = {w: 232, gap: 64, line: 17, pad: 12, vgap: 14, chars: 30, lines: 4};
function wrap(text, n, max){
  var words = String(text || "").split(/\s+/), out = [], cur = "";
  words.forEach(function(w){ if((cur + " " + w).trim().length > n && cur){ out.push(cur); cur = w; } else cur = (cur + " " + w).trim(); });
  if(cur) out.push(cur);
  if(out.length > max){ out = out.slice(0, max); out[max - 1] = out[max - 1].replace(/\s*\S*$/, "") + "…"; }
  return out.length ? out : [""];
}
function mapLayout(s, L){
  var seen = {}, nodes = [], edges = [], y = 0;
  function place(id, depth){
    var x = L.at[id]; if(!x || seen[id]) return null; seen[id] = 1;
    var lines = wrap(itemLabel(x.it), AM.chars, AM.lines), h = AM.pad * 2 + 14 + lines.length * AM.line;
    var n = {id: id, si: x.si, kind: TYPES[x.it.type] || "", lines: lines, x: depth * (AM.w + AM.gap), w: AM.w, h: h}, kids = [];
    nodes.push(n);
    (L.by[id] || []).forEach(function(k){ var c = place(k, depth + 1); if(c){ kids.push(c); edges.push([n, c]); } });
    if(kids.length){ var top = kids[0].y + kids[0].h / 2, bot = kids[kids.length - 1].y + kids[kids.length - 1].h / 2; n.y = Math.max((top + bot) / 2 - h / 2, kids[0].y); y = Math.max(y, n.y + h + AM.vgap); }
    else { n.y = y; y += h + AM.vgap; }
    return n;
  }
  var roots = [];
  s.sides.forEach(function(sd){ sd.items.forEach(function(it){ if(!it.answers || !L.at[it.answers] || it.answers === it.id) roots.push(it.id); }); });
  roots.forEach(function(id){ place(id, 0); });
  Object.keys(L.at).forEach(function(id){ place(id, 0); });   /* items caught in a loop of answers */
  var W = 0, H = 0; nodes.forEach(function(n){ W = Math.max(W, n.x + n.w); H = Math.max(H, n.y + n.h); });
  return {nodes: nodes, edges: edges, W: W, H: H};
}
function mapSVG(s, M, standalone){
  var css = standalone ? '<style>text{font:13px Georgia,serif;fill:#2a241c}.k{font:600 10px sans-serif;letter-spacing:.08em;fill:#6b6155}rect{fill:#fbf8f1;stroke-width:1.5}.s0 rect{stroke:#2f5d8a}.s1 rect{stroke:#7a2e4b}path{fill:none;stroke:#9c917f;stroke-width:1.3}</style>' : "";
  return '<svg xmlns="http://www.w3.org/2000/svg" class="am-svg" viewBox="-2 -2 '+(M.W + 4)+' '+(M.H + 4)+'" width="'+(M.W + 4)+'" height="'+(M.H + 4)+'" role="group" aria-label="'+esc(t("Argument map"))+'">' + css +
    M.edges.map(function(e){ var a = e[0], b = e[1], x1 = a.x + a.w, y1 = a.y + a.h / 2, x2 = b.x, y2 = b.y + b.h / 2, mx = (x1 + x2) / 2; return '<path class="am-e" d="M'+x1+' '+y1+' C'+mx+' '+y1+' '+mx+' '+y2+' '+x2+' '+y2+'"/>'; }).join("") +
    M.nodes.map(function(n){
      var side = s.sides[n.si] ? s.sides[n.si].label : "";
      return '<g class="am-n s'+n.si+'" transform="translate('+n.x+' '+n.y+')"'+(standalone ? "" : ' tabindex="0" role="button" data-goit="'+esc(n.id)+'" aria-label="'+esc(side + ": " + n.lines.join(" "))+'"')+'>' +
        '<rect width="'+n.w+'" height="'+n.h+'" rx="4"/><text class="k" x="'+AM.pad+'" y="'+(AM.pad + 9)+'">'+esc((side + " · " + n.kind).toUpperCase().slice(0, 40))+'</text>' +
        n.lines.map(function(l, i){ return '<text x="'+AM.pad+'" y="'+(AM.pad + 14 + (i + 1) * AM.line - 3)+'">'+esc(l)+'</text>'; }).join("") + '</g>';
    }).join("") + '</svg>';
}
function mapHTML(s, L){
  var M = mapLayout(s, L);
  if(!M.nodes.length) return '<p class="ed21-empty">Nothing here yet.</p>';
  return '<p class="st-tnote">Each claim with the answers given to it, left to right. Select a box to open it. <button type="button" class="btn-sm" data-st="mapsave">'+esc(t("Save the map as an image"))+'</button></p><div class="am-wrap">' + mapSVG(s, M, false) + '</div>';
}
function threadsHTML(s, L){
  var seen = {};
  function node(id, depth){
    var x = L.at[id]; if(!x || seen[id]) return ""; seen[id] = 1;
    var kids = (L.by[id] || []).map(function(k){ return node(k, depth + 1); }).join("");
    return '<li class="st-tn" data-depth="'+Math.min(depth, 4)+'"><p class="st-side-tag s'+x.si+'">'+esc(shortSide(x.si))+'</p><ol class="st-items">'+itemHTML(x.it, x.si, x.ii, s.sides[x.si].items.length, L)+'</ol>'+(kids ? '<ol class="st-thread">'+kids+'</ol>' : "")+'</li>';
  }
  var roots = [];
  s.sides.forEach(function(sd){ sd.items.forEach(function(it){ if(!it.answers || !L.at[it.answers] || it.answers === it.id) roots.push(it.id); }); });
  var html = roots.map(function(id){ return node(id, 0); }).join("");
  Object.keys(L.at).forEach(function(id){ if(!seen[id]) html += node(id, 0); }); /* items caught in a loop of answers */
  return '<p class="st-tnote">Each claim with the answers given to it, and the answers to those answers.</p><ol class="st-thread st-root">' + (html || '<li class="ed21-empty">Nothing here yet.</li>') + '</ol>';
}
/* how much evidence each position has, and how much of it is answered: a count, never a verdict (CHARTER.md) */
function balance(s, L){
  var c = s.sides.map(function(sd){ return sd.items.length; }), ans = 0, open = 0;
  s.sides.forEach(function(sd){ sd.items.forEach(function(it){ if(it.answers && L.at[it.answers]) ans++; if(!L.by[it.id]) open++; }); });
  if(!c.some(Boolean)) return "";
  var hi = Math.max.apply(null, c), lo = Math.min.apply(null, c);
  return '<p class="st-bal">' + s.sides.map(function(sd, i){ return esc(sd.label) + ' <b>' + c[i] + '</b>'; }).join(" · ") +
    ' · ' + esc(t(ans === 1 ? "1 answers another item" : "{n} answer another item", {n: ans})) + ' · ' + esc(t("{n} unanswered", {n: open})) +
    (s.sides.length > 1 && hi >= 4 && lo * 2 < hi ? '<span class="st-bal-n">' + esc(t("One position has much less evidence so far. Each side’s own sources may be missing.")) + '</span>' : "") + '</p>';
}
/* the doctrine hub(s) a study goes with: chosen, or found from its title; "Open the hub" for each */
function hubPick(s){
  var H = window.HCCHubs; if(!H || !H.matrix) return "";
  var M = H.matrix(), keys = H.keys.filter(function(k){ return M[k]; }), on = hubsOf(s).filter(function(k){ return M[k]; });
  return '<label class="st-lab" for="stHub">'+esc(t("Doctrine hub"))+'</label><select id="stHub" class="st-fsel"><option value="">'+esc(t("Found from the title"))+'</option>' +
    keys.map(function(k){ return '<option value="'+esc(k)+'"'+(k === s.hub ? " selected" : "")+'>'+esc(M[k].name)+'</option>'; }).join("") + '</select>' +
    (on.length ? '<p class="st-hubs">'+esc(t("Open the hub:"))+' '+on.map(function(k){ return '<a href="#ref-hubs~'+esc(k)+'">'+esc(M[k].name)+'</a>'; }).join(", ")+'</p>' : "");
}
function renderStudy(s){
  CUR = s;
  var L = links(s);
  var html = '<a class="st-back" href="#studies">← All studies</a>' +
    '<label class="st-lab vh" for="stTitle">Study title</label><input id="stTitle" class="st-title" value="'+esc(s.title)+'" data-stf="title" autocomplete="off">' +
    '<label class="st-lab" for="stOv">Overview and your conclusion</label><textarea id="stOv" class="st-ov" rows="3" data-stf="overview" placeholder="What is the question? What do you conclude so far?">'+esc(s.overview || "")+'</textarea>' +
    '<details class="st-class"'+(s.lead || (s.qs && s.qs.length) ? " open" : "")+'><summary>For a class</summary><p class="st-class-n">Notes and questions for the people you teach. They go with the study when you share it as a file, and into “Present”.</p>' +
      '<label class="st-lab" for="stLead">Notes for the class</label><textarea id="stLead" class="st-ov" rows="3" data-stf="lead" placeholder="How to use this study, what to read first">'+esc(s.lead || "")+'</textarea>' +
      '<label class="st-lab" for="stQs">Questions for discussion, one per line</label><textarea id="stQs" class="st-ov" rows="3" data-stf="qs">'+esc((s.qs || []).join("\n"))+'</textarea></details>' +
    '<label class="st-lab" for="stFold">Folder</label><select id="stFold" class="st-fsel"><option value="">'+esc(t("Not in a folder"))+'</option>' + folders().map(function(f){ return '<option value="'+esc(f.id)+'"'+(f.id === s.folder ? " selected" : "")+'>'+esc(f.name)+'</option>'; }).join("") + '<option value="__new">'+esc(t("New folder"))+'…</option></select>' +
    hubPick(s) +
    '<div class="ed21-acts st-tools"><button type="button" class="btn-sm pri" data-st="present">Present</button><button type="button" class="btn-sm" data-st="docx">Save as Word</button><button type="button" class="btn-sm" data-st="md">Export as Markdown</button><button type="button" class="btn-sm" data-st="share">Share as a file</button><button type="button" class="btn-sm st-del" data-st="delstudy">Delete study</button></div>' +
    '<div class="st-view" role="radiogroup" aria-label="View">' + [["cols","Both sides"],["open","Unanswered"],["threads","Threads"],["map","Map"]].map(function(v){ return '<button type="button" role="radio" data-view="'+v[0]+'" aria-checked="'+(VIEW === v[0])+'">'+esc(t(v[1]))+'</button>'; }).join("") + '</div>' +
    balance(s, L) +
    (VIEW === "map" ? mapHTML(s, L) : VIEW === "threads" ? threadsHTML(s, L) : '<div class="st-seg" role="tablist" aria-label="Positions">' + s.sides.map(function(sd, i){ return '<button type="button" role="tab" data-side="'+i+'" aria-selected="'+(i === showSide)+'">'+esc(sd.label)+' <small>'+sd.items.length+'</small></button>'; }).join("") + '</div>' +
    '<div class="st-cols" data-show="'+showSide+'">' + s.sides.map(function(sd, i){
      return '<section class="st-col" data-i="'+i+'"><header><label class="vh" for="stSide'+i+'">Position name</label><input id="stSide'+i+'" class="st-side" value="'+esc(sd.label)+'" data-stf="side" data-i="'+i+'"><span>'+sd.items.length+'</span></header>' +
        '<ol class="st-items">' + sd.items.map(function(it, ii){ return VIEW === "open" && L.by[it.id] ? "" : itemHTML(it, i, ii, sd.items.length, L); }).join("") + '</ol>' +
        (sd.items.length ? (VIEW === "open" && sd.items.every(function(it){ return L.by[it.id]; }) ? '<p class="ed21-empty">Everything here has an answer.</p>' : "") : '<p class="ed21-empty">Nothing here yet.</p>') +
        '<button type="button" class="btn-sm st-add" data-st="add" data-i="'+i+'">'+svg("plus")+'Add evidence</button></section>';
    }).join("") + '</div>');
  STV.innerHTML = html;
  grow($("#stOv", STV)); grow($("#stLead", STV)); grow($("#stQs", STV));
  fillVerses(s);
}
function fillVerses(s){
  var B = BIB(); if(!B.text) return;
  s.sides.forEach(function(sd){ sd.items.forEach(function(it){
    if(it.type !== "verse") return;
    B.text({b: it.b, c: it.c, v: it.v, v2: it.v2}, function(r){
      var el = STV.querySelector('[data-vtext="'+it.id+'"]');
      if(!r){ if(el) el.innerHTML = '<span class="st-load">This verse is not in the editions on this device.</span>'; return; }
      if(el) el.textContent = r.text;
      if(r.text !== it.text || r.ed !== it.ed){ update(s.id, function(x){ x.sides.forEach(function(q){ q.items.forEach(function(y){ if(y.id === it.id){ y.text = r.text; y.ed = r.ed; } }); }); }); var h = el && el.parentNode.querySelector(".st-head small"); if(h) h.textContent = r.ed; else if(el){ var hd = el.parentNode.querySelector(".st-head"); if(hd) hd.insertAdjacentHTML("beforeend", ' <small>'+esc(r.ed)+'</small>'); } }
    });
  }); });
}

function grow(ta){ if(!ta) return; ta.style.height = "auto"; ta.style.height = Math.min(ta.scrollHeight + 2, 420) + "px"; }
/* field edits */
var ft = {};   /* one timer per field, so moving to the next field does not drop an edit */
if(STV) STV.addEventListener("input", function(e){
  if(e.target.id === "stFind"){ FIND = e.target.value; renderList(); return; }
  var f = e.target.closest("[data-stf]"); if(!f || !CUR) return;
  if(f.tagName === "TEXTAREA") grow(f);
  var id = CUR.id, k = f.dataset.stf, val = f.value, i = +f.dataset.i; clearTimeout(ft[k + i]);
  ft[k + i] = setTimeout(function(){
    CUR = update(id, function(s){ if(k === "title") s.title = val.trim() || "Untitled study"; else if(k === "overview") s.overview = val; else if(k === "lead") s.lead = val; else if(k === "qs") s.qs = val.split("\n").map(function(x){ return x.trim(); }).filter(Boolean).slice(0, 30); else if(k === "side" && s.sides[i]) s.sides[i].label = val.trim() || (i ? "Against" : "For"); }) || CUR;
    if(k === "side"){ var b = STV.querySelector('.st-seg [data-side="'+i+'"]'); if(b) b.firstChild.nodeValue = CUR.sides[i].label + " "; }
  }, 350);
});

/* actions */
if(STV) STV.addEventListener("click", function(e){
  var pv = e.target.closest("[data-parverse]");
  if(pv){ var q = pv.dataset.parverse.split("~"), B1 = BIB(); if(B1.compare) B1.compare(q[0], +q[1], +q[2]); return; }
  var g = e.target.closest("[data-goverse]");
  if(g){ var p = g.dataset.goverse.split("~"), B = BIB(); if(B.go) B.go(null, p[0], +p[1], +p[2]); return; }
  var op = e.target.closest("[data-openprayer]"); if(op){ if(window.HCCPrayers) HCCPrayers.open(op.dataset.openprayer); return; }
  var od = e.target.closest("[data-opendoc]"); if(od){ var dd = document.getElementById(od.dataset.opendoc); if(dd) dd.open = true; return; }
  var sd = e.target.closest("[data-side]"); if(sd && sd.closest(".st-seg")){ showSide = +sd.dataset.side; $$(".st-seg [data-side]", STV).forEach(function(b){ b.setAttribute("aria-selected", String(b === sd)); }); var c = $(".st-cols", STV); if(c) c.dataset.show = showSide; return; }
  var vw = e.target.closest("[data-view]"); if(vw && CUR){ VIEW = vw.dataset.view; renderStudy(CUR); return; }
  var gi = e.target.closest("[data-goit]");
  if(gi && CUR){
    var tid = gi.dataset.goit, Lk = links(CUR).at[tid];
    if(VIEW === "map" || (VIEW === "open" && links(CUR).by[tid])){ VIEW = "cols"; renderStudy(CUR); }
    if(Lk && VIEW === "cols" && showSide !== Lk.si && window.matchMedia("(max-width:899px)").matches){ showSide = Lk.si; renderStudy(CUR); }
    var el = STV.querySelector('.st-it[data-id="'+(window.CSS && CSS.escape ? CSS.escape(tid) : tid)+'"]');
    if(el){ el.scrollIntoView({block: "center", behavior: "smooth"}); el.classList.remove("st-flash"); void el.offsetWidth; el.classList.add("st-flash"); var f = el.querySelector("button,a"); if(f) f.focus({preventScroll: true}); }
    return;
  }
  var b = e.target.closest("[data-st]"); if(!b || b.tagName === "INPUT") return;
  var a = b.dataset.st;
  if(a === "ready"){ openReady(); return; }
  if(a === "select"){ SEL = SEL ? null : {}; renderStudies(); return; }
  if(a === "clearfind"){ FIND = ""; renderStudies(); return; }
  if(a === "selall"){ var vis = $$("[data-pick]", STV).map(function(x){ return x.dataset.pick; }), allOn = vis.length && vis.every(function(x){ return SEL[x]; }); SEL = {}; if(!allOn) vis.forEach(function(x){ SEL[x] = 1; }); renderList(); return; }
  if(a === "selzip"){ var sl = selected(); if(sl.length) shareZip(sl.length === 1 ? sl[0].title : "Studies", sl); return; }
  if(a === "seldel"){
    var sd2 = selected(); if(!sd2.length) return;
    HCCAsk({title: t(sd2.length === 1 ? "Delete 1 study?" : "Delete {n} studies?", {n: sd2.length}), text: "They are removed from this device. You can undo for a few seconds.", list: sd2.map(function(x){ return x.title; }), ok: t(sd2.length === 1 ? "Delete 1 study" : "Delete {n} studies", {n: sd2.length})}, function(y){
      if(!y) return; var before = studies(); saveStudies(before.filter(function(x){ return !SEL[x.id]; })); SEL = {}; renderStudies();
      toast(t(sd2.length === 1 ? "1 study deleted" : "{n} studies deleted", {n: sd2.length}), {action: "Undo", run: function(){ saveStudies(before); renderStudies(); }});
    });
    return;
  }
  if(a === "newfold"){ askName("New folder", "", function(nm){ if(folderId(nm)) renderStudies(); }); return; }
  var fd = b.closest("[data-fold]");
  if(fd && (a === "renfold" || a === "delfold" || a === "zipfold")){
    var fs = folders(), fo = fs.filter(function(x){ return x.id === fd.dataset.fold; })[0]; if(!fo) return;
    if(a === "zipfold"){ var inFo = studies().filter(function(x){ return x.folder === fo.id; }); if(inFo.length) shareZip(fo.name, inFo); return; }
    if(a === "renfold"){ askName("Rename folder", fo.name, function(nn){ if(nn){ fo.name = nn.slice(0, 80); saveFolders(fs); renderStudies(); } }); return; }
    var drop = function(){ saveFolders(fs.filter(function(x){ return x !== fo; })); renderStudies(); toast("Folder deleted"); };
    if(!window.HCCAsk) return drop();
    HCCAsk({title: "Delete the folder “" + fo.name + "”?", text: "Its studies are kept, outside any folder.", ok: "Delete folder"}, function(y){ if(y) drop(); });
    return;
  }
  if(a === "new"){ var s = newStudy(""); location.hash = "studies~" + s.id; setTimeout(function(){ var ti = $("#stTitle"); if(ti){ ti.focus(); ti.select(); } }, 200); return; }
  if(!CUR) return;
  if(a === "add"){ openAdd({side: +b.dataset.i, study: CUR.id}); return; }
  if(a === "present"){ present(CUR); return; }
  if(a === "mapsave"){ download(slug(CUR.title) + "-map.svg", "image/svg+xml", mapSVG(CUR, mapLayout(CUR, links(CUR)), true)); return; }
  if(a === "md"){ download(slug(CUR.title) + ".md", "text/markdown", toMD(CUR)); return; }
  if(a === "docx"){ if(window.HCCDocx && HCCDocx.save(slug(CUR.title) + ".docx", CUR.title, toDoc(CUR))) toast("Saved " + slug(CUR.title) + ".docx"); return; }
  if(a === "share"){ download(slug(CUR.title) + ".study.json", "application/json", studyFile(CUR)); return; }
  if(a === "delstudy"){ confirmDelete(CUR); return; }
  var li = b.closest(".st-it"); if(!li) return;
  var si = +li.dataset.si, ii = +li.dataset.ii, id = CUR.id;
  if(a === "edit"){ openAdd({study: id, side: si, edit: ii}); return; }
  if(a === "card"){
    var ci = CUR.sides[si].items[ii];
    if(ci.type === "verse"){ var vt = (STV.querySelector('[data-vtext="'+ci.id+'"]') || {}).textContent || ci.text || ""; if(!vt || /Loading/.test(vt)) return; var M0 = window.__BIBMAN__ || {eds: []}, e0 = M0.eds.filter(function(x){ return x.short === ci.ed; })[0]; window.HCCCard({q: vt, by: vLabel(ci), sub: "", src: e0 ? e0.name + (e0.year ? ", " + e0.year : "") : (ci.ed || "")}); }
    else { var pl = plainOf(ci); if(pl.body) window.HCCCard({q: pl.body, by: pl.h, sub: pl.sub, src: pl.src ? pl.src.replace(/^trans\./, "Trans.") : ""}); }
    return;
  }
  if(a === "answer"){ var src = CUR.sides[si].items[ii]; if(!src.id){ CUR = update(id, function(s){ s.sides[si].items[ii].id = uid(); }); src = CUR.sides[si].items[ii]; } openAdd({study: id, side: si ? 0 : 1, answers: src.id, type: "note"}); return; }
  if(a === "del"){
    var gone = CUR.sides[si].items[ii];
    CUR = update(id, function(s){ s.sides[si].items.splice(ii, 1); }); renderStudy(CUR);
    toast("Evidence deleted", {action: "Undo", run: function(){ CUR = update(id, function(s){ s.sides[si].items.splice(ii, 0, gone); }); if(hashId() === "studies~" + id) renderStudy(CUR); }});
    return;
  }
  CUR = update(id, function(s){
    var L = s.sides[si].items, it = L[ii];
    if(a === "up" && ii > 0){ L.splice(ii, 1); L.splice(ii - 1, 0, it); }
    if(a === "down" && ii < L.length - 1){ L.splice(ii, 1); L.splice(ii + 1, 0, it); }
    if(a === "move"){ L.splice(ii, 1); s.sides[si ? 0 : 1].items.push(it); }
  });
  renderStudy(CUR);
});
/* the map's boxes are SVG groups with role=button: Enter and Space open them */
if(STV) STV.addEventListener("keydown", function(e){ var g = (e.key === "Enter" || e.key === " ") && e.target.closest && e.target.closest("g[data-goit]"); if(g){ e.preventDefault(); g.dispatchEvent(new MouseEvent("click", {bubbles: true})); } });
if(STV) STV.addEventListener("toggle", function(e){
  var d = e.target, fs, fo; if(!d.dataset || !d.dataset.fold) return;
  fs = folders(); fo = fs.filter(function(x){ return x.id === d.dataset.fold; })[0];
  if(fo && !fo.shut !== d.open){ fo.shut = !d.open; saveFolders(fs); }
}, true);
if(STV) STV.addEventListener("change", function(e){
  var pk = e.target.closest("[data-pick]"); if(pk && SEL){ if(pk.checked) SEL[pk.dataset.pick] = 1; else delete SEL[pk.dataset.pick]; var keep = document.activeElement === pk; renderList(); if(keep){ var again = STV.querySelector('[data-pick="'+(window.CSS && CSS.escape ? CSS.escape(pk.dataset.pick) : pk.dataset.pick)+'"]'); if(again) again.focus(); } return; }
  if(e.target.id === "stSort"){ SORT = e.target.value; renderList(); return; }
  if(e.target.id === "stMoveTo"){
    var mv = e.target.value, ids = SEL || {}; if(!mv) return;
    var move = function(fid){ var l = studies(); l.forEach(function(x){ if(ids[x.id]){ if(fid) x.folder = fid; else delete x.folder; } }); saveStudies(l); renderList(); toast("Moved"); };
    if(mv === "__new"){ askName("New folder", "", function(nm){ var fid = folderId(nm); if(fid) move(fid); else renderList(); }); return; }
    move(mv === "__out" ? "" : mv); return;
  }
  if(e.target.id === "stHub" && CUR){ var hv = e.target.value; CUR = update(CUR.id, function(s){ if(hv) s.hub = hv; else delete s.hub; }) || CUR; renderStudy(CUR); return; }
  if(e.target.id === "stFold" && CUR){
    var v = e.target.value;
    var put1 = function(v){ CUR = update(CUR.id, function(s){ if(v) s.folder = v; else delete s.folder; }) || CUR; renderStudy(CUR); };
    if(v === "__new"){ var sel = e.target; askName("New folder", "", function(nm){ var id = folderId(nm); if(id) put1(id); else sel.value = CUR.folder || ""; }); return; }
    put1(v);
    return;
  }
  var f = e.target.closest('input[type=file][data-st="import"]'); if(!f || !f.files || !f.files.length) return;
  var files = [].slice.call(f.files); f.value = "";
  Promise.all(files.map(readStudyFile)).then(function(groups){
    var ok = [], bad = 0, err = "";
    [].concat.apply([], groups).forEach(function(x){
      var o; try{ o = JSON.parse(x.text); }catch(e2){ o = null; }
      var r2 = window.HCCSchema ? HCCSchema.studyFile(o) : {ok: false, error: "This study could not be checked."};
      if(r2.ok) ok.push({s: r2.value, folder: x.folder}); else { bad++; err = r2.error; }
    });
    if(!ok.length){ toast(err || "No study was found in that file."); return; }
    importStudies(ok, bad);
  });
});
/* what makes two copies of a study the same, whatever their ids: title, positions and evidence */
function itemSig(it){ var o = {}; Object.keys(it).sort().forEach(function(k){ if(it[k] !== "" && it[k] != null && k !== "id" && k !== "answers" && k !== "text" && k !== "ed") o[k] = it[k]; }); if(it.type !== "verse" && it.text) o.text = it.text; return JSON.stringify(o); }
function print1(s){ return JSON.stringify([s.title, s.overview || "", s.sides.map(function(sd){ return [sd.label, sd.items.map(itemSig)]; })]); }
/* what a newer copy of a study changes in mine, side by side: "For: 2 added (Matthew 16:18, …), 1 removed (…)" */
function diffLines(mine, next){
  function few(l){ return l.slice(0, 3).map(itemLabel).join("; ") + (l.length > 3 ? "; …" : ""); }
  var out = next.sides.map(function(sd, i){
    var a = ((mine.sides[i] || {}).items || []), have = a.map(itemSig), got = sd.items.map(itemSig);
    var add = sd.items.filter(function(x, j){ return have.indexOf(got[j]) < 0; }), rem = a.filter(function(x, j){ return got.indexOf(have[j]) < 0; });
    if(!add.length && !rem.length) return "";
    return sd.label + ": " + [add.length ? t(add.length === 1 ? "1 added" : "{n} added", {n: add.length}) + " (" + few(add) + ")" : "", rem.length ? t(rem.length === 1 ? "1 removed" : "{n} removed", {n: rem.length}) + " (" + few(rem) + ")" : ""].filter(Boolean).join(", ");
  }).filter(Boolean);
  if((mine.overview || "") !== (next.overview || "")) out.push(t("The overview changed."));
  return out.length ? out : [t("Only the order or the links between items changed.")];
}
/* bring in checked studies [{s, folder}]: the same study twice is skipped; one with the title of a study you have
   can replace it (keeping its place and folder) or come in as a second copy */
function importStudies(ok, bad){
  var have = studies(), same = {}, byTitle = {};
  have.forEach(function(x){ same[print1(x)] = 1; byTitle[x.title] = x; });
  var fresh = ok.filter(function(x){ return !same[print1(x.s)]; }), skip = ok.length - fresh.length;
  var clash = fresh.filter(function(x){ return byTitle[x.s.title]; });
  var notes = [];
  if(skip) notes.push(t(skip === 1 ? "1 study is already here and will be skipped." : "{n} studies are already here and will be skipped.", {n: skip}));
  if(bad) notes.push(t(bad === 1 ? "1 file is not a shared study and will be skipped." : "{n} files are not shared studies and will be skipped.", {n: bad}));
  if(clash.length) notes.push(t(clash.length === 1 ? "1 has the title of a study you already have." : "{n} have the titles of studies you already have.", {n: clash.length}));
  else if(fresh.length && fresh[0].folder) notes.push(t("They go in the folder “{f}”.", {f: fresh[0].folder}));
  if(!fresh.length){ toast(notes[0] || "Nothing new to import."); return; }
  function run(replace){
    fresh.slice().reverse().forEach(function(x){ var old = replace && byTitle[x.s.title]; addStudy(x.s, "", x.folder, true, old ? old.id : ""); });
    if(fresh.length === 1){ var top = replace && byTitle[fresh[0].s.title]; location.hash = "studies~" + (top ? top.id : studies()[0].id); toast("Study imported"); }
    else { renderStudies(); toast(t("{n} studies imported", {n: fresh.length})); }
  }
  var one = fresh.length === 1 ? fresh[0].s : null, n = one ? one.sides.reduce(function(a, sd){ return a + sd.items.length; }, 0) : 0;
  HCCAsk({
    title: one && clash.length ? "Changes to a study you have" : one ? "Import this study?" : t("Import {n} studies?", {n: fresh.length}),
    text: (one ? "“" + one.title + "”. " : "") + notes.join(" "),
    list: one && clash.length ? diffLines(byTitle[one.title], one) : one ? one.sides.map(function(sd){ return sd.label + ": " + sd.items.length + (sd.items.length === 1 ? " item" : " items"); }) :
      fresh.map(function(x){ var o = byTitle[x.s.title]; return x.s.title + (o ? " · " + diffLines(o, x.s).join(" · ") : ""); }),
    ok: clash.length ? "Replace mine" : one ? t(n === 1 ? "Import 1 item" : "Import {n} items", {n: n}) : t("Import {n} studies", {n: fresh.length}),
    alt: clash.length ? "Keep both" : ""
  }, function(v){ if(v) run(v === true && clash.length > 0); });
}
/* one picked file: a .study.json, or a .zip of them (put in a folder named after the zip) */
function readStudyFile(file){
  return file.arrayBuffer().then(function(ab){
    var u = new Uint8Array(ab);
    if(!U.isZip(u)) return [{text: new TextDecoder().decode(u)}];
    var fo = String(file.name || "").replace(/\.zip$/i, "") || "Imported studies";
    return U.unzip(u, function(name){ return /\.json$/i.test(name) && !/(^|\/)(__MACOSX|\.)/.test(name); }).then(function(l){ return l.map(function(x){ return {text: x.text, folder: fo}; }); });
  }).catch(function(){ return [{text: ""}]; });
}

/* add a study from a file or the ready-made set: new ids, links between items kept */
function addStudy(s, msg, folder, stay, over){
  s = JSON.parse(JSON.stringify(s));
  s.id = uid(); s.created = s.updated = Date.now(); var remap = {};
  s.sides.forEach(function(sd){ sd.items = sd.items || []; sd.items.forEach(function(it){ var nid = uid() + Object.keys(remap).length.toString(36); if(it.id) remap[it.id] = nid; it.id = nid; }); });
  s.sides.forEach(function(sd){ sd.items.forEach(function(it){ if(it.answers) it.answers = remap[it.answers] || ""; if(!it.answers) delete it.answers; }); });
  delete s.folder; if(folder) s.folder = folderId(folder);
  var list = studies(), at = over ? list.map(function(x){ return x.id; }).indexOf(over) : -1;
  if(at >= 0){ s.id = over; s.created = list[at].created; if(!folder && list[at].folder) s.folder = list[at].folder; list[at] = s; }
  else list.unshift(s);
  saveStudies(list); if(stay) return; location.hash = "studies~" + s.id; toast(msg);
}
/* ready-made studies (site/bible/studies.js, built and checked by tools/studies.py) */
var READY = null, readyWait = [];
window.__STUDIES = function(x){ READY = x; readyWait.forEach(function(f){ f(); }); readyWait = []; };
function ready(cb){ if(READY) return cb(); readyWait.push(cb); if(readyWait.length > 1) return; var sc = document.createElement("script"); sc.src = "bible/studies.js"; sc.async = true; sc.onerror = function(){ var w = readyWait; readyWait = []; w.forEach(function(f){ f(); }); }; document.head.appendChild(sc); }
function openReady(){
  ready(function(){
    if(!READY){ toast("The ready-made studies could not be loaded"); return; }
    var have = studies().map(function(x){ return x.title; });
    var d = dialog('<div class="ed21-ph"><h3 id="ed21rT">Ready-made studies</h3><button type="button" class="ed21-x" data-dx="1" aria-label="Close">✕</button></div>' +
      '<div class="ed21-body"><p class="st-tnote">Each gathers the main texts cited on both sides, from the Bible, the early Christian texts and the confessions in this app. Every quotation is checked against its source. Adding one makes your own copy to edit.</p><ul class="ed21-rows st-ready">' +
      READY.map(function(r, i){ var n = r.study.sides.reduce(function(a, sd){ return a + sd.items.length; }, 0); return '<li><button type="button" data-ready="'+i+'"><b>'+esc(r.title)+'</b><span>'+esc(r.blurb)+' · '+n+' items'+(have.indexOf(r.title) >= 0 ? ' · you already have a copy' : "")+'</span></button></li>'; }).join("") +
      '</ul></div>', "ed21rT");
    d.on("[data-ready]", function(e){ var r = READY[+e.target.closest("[data-ready]").dataset.ready]; d.close(); addStudy(r.study, "Study added"); });
  });
}

/* delete a whole study: a named confirmation (DESIGN.md §4) */
function confirmDelete(s){
  var d = dialog('<h3 id="ed21dT">Delete “'+esc(s.title)+'”?</h3><p>This removes the study and its '+(s.sides[0].items.length + s.sides[1].items.length)+' pieces of evidence from this device. You can undo for a few seconds.</p>' +
    '<div class="ed21-dact"><button type="button" class="btn-sm" data-dx="1">Keep it</button><button type="button" class="btn-sm pri st-delpri" data-dok="1">Delete “'+esc(s.title.length > 28 ? s.title.slice(0, 26) + "…" : s.title)+'”</button></div>', "ed21dT");
  d.on("[data-dok]", function(){
    var list = studies(), i = list.map(function(x){ return x.id; }).indexOf(s.id); if(i < 0) return d.close();
    var gone = list.splice(i, 1)[0]; saveStudies(list); d.close(); location.hash = "studies";
    toast("Study deleted", {action: "Undo", run: function(){ var l = studies(); l.splice(i, 0, gone); saveStudies(l); location.hash = "studies~" + gone.id; }});
  });
}

/* export */
/* the same study as Word blocks (js/docx.js): a handout with each position, its evidence and the replies */
function toDoc(s){
  var out = [], L = links(s);
  if(s.overview) out.push({p: s.overview});
  if(s.lead){ out.push({h: 1, t: "For the class"}); out.push({p: s.lead}); }
  if(s.qs && s.qs.length){ out.push({h: 1, t: "Questions for discussion"}); s.qs.forEach(function(q, i){ out.push({p: (i + 1) + ". " + q}); }); }
  s.sides.forEach(function(sd){
    out.push({h: 1, t: sd.label + " (" + sd.items.length + ")"});
    if(!sd.items.length) out.push({p: {t: "Nothing yet.", i: true}});
    sd.items.forEach(function(it){
      var pl = plainOf(it);
      out.push({h: 2, t: pl.h + (pl.sub ? " (" + pl.sub + ")" : "") + (pl.url ? " · " + pl.url : "")});
      if(pl.body) out.push({q: pl.body});
      if(it.note) out.push({p: {t: it.note, i: true}});
      if(it.answers && L.at[it.answers]) out.push({small: "Answers: " + itemLabel(L.at[it.answers].it) + " (" + s.sides[L.at[it.answers].si].label + ")"});
    });
  });
  out.push({small: "From History of the Christian Church · " + new Date().toLocaleDateString()});
  return out;
}
/* class mode (P3-05): the study as slides, one piece of evidence each, for projecting (js/present.js) */
function present(s){
  if(!window.HCCPresent) return;
  var sl = [{k: "Study", h: s.title, body: [s.overview, s.lead].filter(Boolean).join("\n\n")}], wait = 0, started = false;
  function go(){ if(started) return; started = true; HCCPresent.open({title: s.title, slides: sl}); }
  s.sides.forEach(function(sd){
    sl.push({k: sd.label, h: sd.label, body: sd.items.length + (sd.items.length === 1 ? " piece of evidence" : " pieces of evidence")});
    sd.items.forEach(function(it){
      var x = {k: sd.label + " · " + (TYPES[safeType(it.type)] || ""), h: "", body: "", foot: ""};
      var pl = plainOf(it); x.h = pl.h; x.body = pl.body || pl.url || ""; x.foot = pl.sub;
      if(it.type === "verse" && !it.text && BIB().text){ wait++; BIB().text({b: it.b, c: it.c, v: it.v, v2: it.v2 || it.v}, function(r){ if(r){ x.body = r.text; x.foot = r.ed; } if(!--wait) go(); }); }
      if(it.note) x.body += (x.body ? "\n\n" : "") + it.note;
      sl.push(x);
    });
  });
  if(s.qs && s.qs.length) sl.push({k: "Discussion", h: "Questions", list: s.qs});
  if(!wait) go(); else setTimeout(go, 4000);
}
function toMD(s){
  var out = ["# " + s.title, ""], L = links(s); if(s.overview) out.push(s.overview, "");
  if(s.lead) out.push("## For the class", "", s.lead, "");
  if(s.qs && s.qs.length){ out.push("## Questions for discussion", ""); s.qs.forEach(function(q, i){ out.push((i + 1) + ". " + q); }); out.push(""); }
  s.sides.forEach(function(sd){
    out.push("## " + sd.label, "");
    if(!sd.items.length) out.push("_Nothing yet._", "");
    sd.items.forEach(function(it){
      var pl = plainOf(it), line = (pl.url ? "[" + pl.h + "](" + pl.url + ")" : "**" + pl.h + "**" + (pl.sub ? " (" + pl.sub + ")" : "")) + (pl.body ? "  \n> " + pl.body : "");
      var re = it.answers && L.at[it.answers] ? "  \n  ↳ _Answers: " + itemLabel(L.at[it.answers].it) + " (" + s.sides[L.at[it.answers].si].label + ")_" : "";
      out.push("- " + line.replace(/\n/g, "\n  ") + (it.note ? "  \n  _" + it.note + "_" : "") + re, "");
    });
  });
  out.push("---", "_From History of the Christian Church · " + new Date().toLocaleDateString() + "_");
  return out.join("\n");
}

/* ====================================================================== dialog (sheet on phones) */
function dialog(inner, labelId){
  var back = document.activeElement;
  var w = document.createElement("div"); w.className = "ed21-dlg"; w.innerHTML = '<div class="ed21-scrim" data-dx="1"></div><div class="ed21-panel" role="dialog" aria-modal="true" aria-labelledby="'+labelId+'">'+inner+'</div>';
  document.body.appendChild(w); body.classList.add("ed21-modal");
  var panel = $(".ed21-panel", w);
  function close(){ w.remove(); body.classList.remove("ed21-modal"); document.removeEventListener("keydown", key, true); if(back && back.focus) try{ back.focus(); }catch(e){} }
  function key(e){
    if(e.key === "Escape"){ e.stopPropagation(); close(); }
    if(e.key === "Tab"){ var f = $$('button,input,select,textarea,a[href]', panel).filter(function(x){ return !x.disabled && x.offsetParent !== null; }); if(!f.length) return; var i = f.indexOf(document.activeElement); if(e.shiftKey && i <= 0){ e.preventDefault(); f[f.length - 1].focus(); } else if(!e.shiftKey && i === f.length - 1){ e.preventDefault(); f[0].focus(); } }
  }
  document.addEventListener("keydown", key, true);
  w.addEventListener("click", function(e){ if(e.target.closest("[data-dx]")) close(); });
  setTimeout(function(){ var f = $("input:not([type=hidden]),select,textarea,button:not([data-dx])", panel); if(f) f.focus(); }, 30);
  return {el: panel, close: close, on: function(sel, fn){ panel.addEventListener("click", function(e){ if(e.target.closest(sel)) fn(e); }); }};
}

/* ====================================================================== add or edit evidence */
function openAdd(o){
  o = o || {};
  var list = studies();
  if(!list.length){ var s0 = newStudy("My first study"); list = [s0]; o.study = s0.id; }
  var sid = o.study || (CUR && find(CUR.id) ? CUR.id : list[0].id), s = find(sid) || list[0];
  var editing = o.edit != null ? s.sides[o.side].items[o.edit] : null;
  var it = editing ? JSON.parse(JSON.stringify(editing)) : {type: o.type || "verse"};
  if(!editing){ ["b","c","v","v2","ed","author","work","date","quote","doc","ep","title","text","url","answers","ft","src","council","pid","topic","trad","tradName"].forEach(function(k){ if(o[k] != null) it[k] = o[k]; }); }
  function answerOpts(st){
    return '<option value="">'+esc(t("Nothing (a new point)"))+'</option>' + st.sides.map(function(sd){ return '<optgroup label="'+esc(sd.label)+'">' + sd.items.filter(function(x){ return x.id && x.id !== it.id; }).map(function(x){ var l = itemLabel(x); return '<option value="'+esc(x.id)+'"'+(x.id === it.answers ? " selected" : "")+'>'+esc(l.length > 70 ? l.slice(0, 68) + "…" : l)+'</option>'; }).join("") + '</optgroup>'; }).join("");
  }
  var side = o.side != null ? o.side : 0;
  function sel(name, opts, val){ return '<select id="ed21f-'+name+'" data-f="'+name+'">' + opts + '</select>'; }
  function field(name, label, inner, hint){ return '<div class="ed21-fld"><label for="ed21f-'+name+'">'+esc(label)+'</label>'+inner+(hint ? '<small>'+esc(hint)+'</small>' : "")+'</div>'; }
  function inp(name, val, ph){ return '<input id="ed21f-'+name+'" data-f="'+name+'" value="'+esc(val || "")+'"'+(ph ? ' placeholder="'+esc(ph)+'"' : "")+' autocomplete="off">'; }
  function area(name, val, rows){ return '<textarea id="ed21f-'+name+'" data-f="'+name+'" rows="'+(rows || 3)+'">'+esc(val || "")+'</textarea>'; }
  var F = {field: field, inp: inp, area: area, sel: sel};
  function formFor(ty){
    var k = KIND[ty];
    return k.form(it, F) + (k.ownNote ? '<input type="hidden" data-f="note" value="">' : field("note", "Your note (optional)", area("note", it.note, 2), "Why it matters, or how the other side reads it."));
  }
  var studyOpts = list.map(function(x){ return '<option value="'+esc(x.id)+'"'+(x.id === s.id ? " selected" : "")+'>'+esc(x.title)+'</option>'; }).join("") + (editing ? "" : '<option value="__new">New study…</option>');
  var d = dialog(
    '<div class="ed21-ph"><h3 id="ed21aT">'+(editing ? "Edit evidence" : "Add to study")+'</h3><button type="button" class="ed21-x" data-dx="1" aria-label="Close">✕</button></div>' +
    '<div class="ed21-body">' +
    (editing ? "" : '<div class="ed21-row2">' + field("study", "Study", '<select id="ed21f-study" data-g="study">'+studyOpts+'</select>') + field("side", "Position", '<select id="ed21f-side" data-g="side">'+s.sides.map(function(x, i){ return '<option value="'+i+'"'+(i === side ? " selected" : "")+'>'+esc(x.label)+'</option>'; }).join("")+'</select>') + '</div>') +
    '<div class="ed21-types" role="radiogroup" aria-label="Kind of evidence">' + Object.keys(TYPES).map(function(k){ return '<button type="button" role="radio" data-ty="'+k+'" aria-checked="'+(k === it.type)+'"'+(editing && k !== it.type ? " disabled" : "")+'>'+esc(TYPES[k])+'</button>'; }).join("") + '</div>' +
    '<div class="ed21-form">' + formFor(it.type) + '</div>' +
    field("answers", "This answers (optional)", '<select id="ed21f-answers" data-g="answers">'+answerOpts(s)+'</select>', "Link it to the claim or point it responds to.") + '</div>' +
    '<div class="ed21-dact"><button type="button" class="btn-sm" data-dx="1">Cancel</button><button type="button" class="btn-sm pri" data-dok="1">'+(editing ? "Save changes" : "Add evidence")+'</button></div>', "ed21aT");
  var P = d.el, form = $(".ed21-form", P);
  function val(k){ var f = P.querySelector('[data-f="'+k+'"]'); return f ? f.value.trim() : ""; }
  function preview(){
    var pv = $(".ed21-prev", P); if(!pv) return; var B = BIB(), r = B.parse ? B.parse(val("ref")) : null;
    if(!val("ref")){ pv.innerHTML = ""; return; }
    if(!r){ pv.innerHTML = '<p class="ed21-err">That reference wasn’t recognised. Try the form “John 21:15-17”.</p>'; return; }
    pv.innerHTML = '<p class="st-load">Loading…</p>';
    B.text(r, function(x){ if(!x){ pv.innerHTML = '<p class="ed21-err">This book isn’t in the editions on this device.</p>'; return; } pv.innerHTML = '<p class="ed21-pl"><b>'+esc(x.label)+'</b> <small>'+esc(x.ed)+'</small></p><p class="ed21-pt">'+esc(x.text)+'</p>'; });
  }
  var pt = 0;
  P.addEventListener("input", function(e){ if(e.target.dataset.f === "ref"){ clearTimeout(pt); pt = setTimeout(preview, 300); } });
  if(it.type === "verse" && it.b) setTimeout(preview, 50);
  P.addEventListener("change", function(e){
    if(KIND[it.type].change && e.target.closest(".ed21-form")) KIND[it.type].change(e, P);
    var g = e.target.dataset.g;
    if(g === "study"){
      if(e.target.value === "__new"){ var sel = e.target; sel.value = s.id; askName("New study", "", function(nm){ if(!nm) return; var ns = newStudy(nm); list = studies(); s = ns; sel.insertAdjacentHTML("afterbegin", '<option value="'+esc(ns.id)+'">'+esc(ns.title)+'</option>'); sel.value = ns.id; sel.dispatchEvent(new Event("change", {bubbles: true})); }); return; }
      else s = find(e.target.value) || s;
      var sideSel = $("#ed21f-side", P); if(sideSel) sideSel.innerHTML = s.sides.map(function(x, i){ return '<option value="'+i+'">'+esc(x.label)+'</option>'; }).join("");
      it.answers = ""; var ans = $("#ed21f-answers", P); if(ans) ans.innerHTML = answerOpts(s);
    }
  });
  P.addEventListener("click", function(e){
    var ty = e.target.closest("[data-ty]");
    if(ty && !ty.disabled){ it = collect(); it.type = ty.dataset.ty; P._extra = {}; $$("[data-ty]", P).forEach(function(b){ b.setAttribute("aria-checked", String(b === ty)); }); form.innerHTML = formFor(it.type); return; }
    if(e.target.closest("[data-ff]")){
      var fl = $(".ed21-fl", P), B = BIB(), r = B.parse ? B.parse(val("fref")) : null;
      if(!r){ fl.innerHTML = '<p class="ed21-err">Enter a verse, e.g. Matthew 16:18.</p>'; return; }
      fl.innerHTML = '<p class="st-load">Looking…</p>';
      B.fathers(r, function(L){
        if(!L || !L.length){ fl.innerHTML = '<p class="ed21-err">No commentary is gathered for that verse. Try a neighbouring verse.</p>'; return; }
        fl.innerHTML = L.slice(0, 8).map(function(x, i){ return '<button type="button" class="ed21-fo" data-fo="'+i+'"><b>'+esc(x.author)+'</b>'+(window.HCCAuth && HCCAuth.fchip ? ' '+HCCAuth.fchip(x.auth) : "")+' <small>'+esc(x.work)+(x.date ? " · "+esc(x.date) : "")+'</small><span>'+esc(x.text.length > 180 ? x.text.slice(0, 177) + "…" : x.text)+'</span></button>'; }).join("");
        fl._list = L;
      });
      return;
    }
    var fo = e.target.closest("[data-fo]");
    if(fo){ var x = $(".ed21-fl", P)._list[+fo.dataset.fo]; [["author", x.author], ["work", x.work], ["date", x.date], ["quote", x.text]].forEach(function(p){ var f = P.querySelector('[data-f="'+p[0]+'"]'); if(f) f.value = p[1] || ""; }); var q = P.querySelector('[data-f="quote"]'); if(q) q.focus(); return; }
  });
  function collect(){
    var o2 = {id: it.id || uid(), type: it.type};
    (KIND[it.type].keep || []).forEach(function(k){ if(it[k] != null) o2[k] = it[k]; });
    var ex = P._extra || {}; Object.keys(ex).forEach(function(k){ o2[k] = ex[k]; });
    $$("[data-f]", form).forEach(function(f){ if(f.dataset.f !== "ref" && f.dataset.f !== "fref") o2[f.dataset.f] = f.value.trim(); });
    if(it.type === "verse"){ var r = BIB().parse ? BIB().parse(val("ref")) : null; if(r){ o2.b = r.b; o2.c = r.c; o2.v = r.v; o2.v2 = r.v2; } else if(it.b){ o2.b = it.b; o2.c = it.c; o2.v = it.v; o2.v2 = it.v2; } }
    return o2;
  }
  d.on("[data-dok]", function(){
    var x = collect(), err = "", av = ($("#ed21f-answers", P) || {value: ""}).value;
    if(av) x.answers = av; else delete x.answers;
    err = KIND[x.type].check(x);
    var eb = $(".ed21-err.top", P); if(eb) eb.remove();
    if(err){ $(".ed21-dact", P).insertAdjacentHTML("beforebegin", '<p class="ed21-err top" role="alert">'+esc(err)+'</p>'); return; }
    var si = editing ? o.side : +($("#ed21f-side", P) || {value: side}).value;
    var target = editing ? sid : s.id;
    var done = update(target, function(st){ if(editing) st.sides[si].items[o.edit] = x; else st.sides[si].items.push(x); });
    d.close();
    if(hashId() === "studies~" + target){ showSide = si; renderStudy(done); }
    else toast(t("Added to") + " " + done.title, {action: "View", run: function(){ showSide = si; location.hash = "studies~" + target; }});
  });
}

/* ====================================================================== "Add to study" from the Bible, the Fathers and the texts */
function hook(){
  var act = $(".bib-act");
  if(act && !act._ed21){ act._ed21 = 1;
    new MutationObserver(function(){ var row = $(".ba-row", act); if(row && !$(".ed21-addv", row)){ var b = document.createElement("button"); b.type = "button"; b.className = "ed21-addv"; b.innerHTML = '＋<small>'+t("Add to study")+'</small>'; row.insertBefore(b, $(".ba-study", row)); } }).observe(act, {childList: true, subtree: true});
    act.addEventListener("click", function(e){ if(!e.target.closest(".ed21-addv")) return; var c = BIB().cur && BIB().cur(); if(!c) return; openAdd({type: "verse", b: c.b, c: c.c, v: c.v, v2: c.v}); });
  }
  var sh = $(".vsheet");
  if(sh && !sh._ed21){ sh._ed21 = 1;
    new MutationObserver(function(){
      $$(".fa", sh).forEach(function(fa){ if($(".ed21-addf", fa)) return; var b = document.createElement("button"); b.type = "button"; b.className = "ed21-addf"; b.textContent = t("Add to study"); fa.appendChild(b); });
      var acts = $(".vs-acts", sh); if(acts && !$(".ed21-addvs", acts)){ var b2 = document.createElement("button"); b2.type = "button"; b2.className = "btn-sm ed21-addvs"; b2.textContent = t("Add to study"); acts.insertBefore(b2, acts.firstChild); }
      var c = BIB().cur && BIB().cur(), hd = $(".vs-head", sh), bl = $(".st-bl", sh), h = c ? backlinks({k: "verse", b: c.b, c: c.c, v: c.v}) : "";
      if(h === sh._bl && (!h || bl)) return; sh._bl = h;   /* only when it changed: this observer sees its own edit */
      if(bl) bl.remove(); if(h && hd) hd.insertAdjacentHTML("afterend", h);
    }).observe(sh, {childList: true, subtree: true});
    sh.addEventListener("click", function(e){
      var c = BIB().cur && BIB().cur();
      if(e.target.closest(".ed21-addvs") && c){ openAdd({type: "verse", b: c.b, c: c.c, v: c.v, v2: c.v}); return; }
      var fb = e.target.closest(".ed21-addf"); if(!fb) return;
      var fa = fb.closest(".fa"), h = $(".fa-h", fa), au = h ? $("b", h) : null, dt = h ? $(".fa-d", h) : null, wk = h ? $("small", h) : null, tx = $(".fa-t", fa);
      var ref = c ? (BIB().label ? BIB().label(c.b, c.c, c.v, c.v) : "") : "";
      openAdd({type: "father", author: au ? au.textContent : "", date: dt ? dt.textContent.replace(/^lived\s+/, "") : "", work: (wk ? wk.textContent.replace(/\s*·\s*on vv\..*$/, "") : "") + (ref ? " (on " + ref + ")" : ""), quote: tx ? tx.innerText.trim() : ""});
    });
  }
}
document.addEventListener("toggle", function(e){
  var d = e.target; if(!d.classList || !d.classList.contains("doctext") || !d.open || $(".ed21-adddoc", d)) return;
  var b = document.createElement("button"); b.type = "button"; b.className = "btn-sm ed21-adddoc"; b.innerHTML = svg("plus") + t("Add to study");
  var intro = $(".docintro", d); if(intro) intro.insertAdjacentElement("afterbegin", b); else d.appendChild(b);
}, true);
document.addEventListener("click", function(e){ var b = e.target.closest(".ed21-adddoc"); if(!b) return; var d = b.closest("details.doctext"); if(d) openAdd({type: "doc", doc: d.dataset.docId}); });

/* ====================================================================== routing */
function onRoute(){
  var id = activeId();
  if(id === "series") renderSeries();
  else if(id === "library") renderLibrary();
  else if(id === "studies") renderStudies();
  else if(id === "you") renderYou();
  else if(EP[id]) epLinks(id);
  syncNav(); pageTools(); hook();
}
window.addEventListener("hashchange", function(){ setTimeout(onRoute, 0); });
/* the Library and You lists follow the language: draw them again once every script (and its words) has loaded, and on a change */
function relang(){ var id = activeId(); if(id === "library") renderLibrary(); else if(id === "you") renderYou(); }
if(document.readyState === "loading") document.addEventListener("DOMContentLoaded", relang); else setTimeout(relang, 0);
window.addEventListener("hcc:lang", relang); window.addEventListener("hcc:l10n", relang);
document.addEventListener("click", function(e){
  var b = e.target.closest('[data-ed21="toc"]'); if(b){ openContents(); return; }
  var a = e.target.closest('[data-ed21="all"]'); if(a){ var ab = $("#allBtn"); if(ab) ab.click(); }
});
seed();
setTimeout(onRoute, 0); setTimeout(hook, 800);
window.HCCStudies = {open: openAdd, list: studies, backlinks: backlinks, forHub: forHub,
  /* a ready-made study by its id (the doctrine hubs offer the one on their doctrine) */
  addReady: function(id){ ready(function(){ var r = (READY || []).filter(function(x){ return x.id === id; })[0]; if(!r){ toast("The ready-made studies could not be loaded"); return; } var have = studies().filter(function(x){ return x.title === r.title || x.title === r.study.title; })[0]; if(have){ location.hash = "studies~" + have.id; return; } addStudy(r.study, "Study added"); }); }};
})();
