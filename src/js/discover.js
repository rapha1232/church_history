(function(){
"use strict";
/* Finding things. The app has many tools, and readers miss most of them or forget they exist. This file keeps one
   list of every feature (FEATURES) and uses it in five places:
   1. Search: a "Pages and tools" group, so typing "harmony", "widget" or "map" finds the tool itself.
   2. #ref-tools "Everything in the app": the whole list, grouped and searchable, with the ones not yet opened marked.
   3. Home: "Something to try", one feature a day that the reader has not opened yet; and a "New in this version" card.
   4. The end of each episode and reference page: "Go further", the people, maps, timeline and tools that belong to it.
   5. Library: "Recently opened", the last pages visited.
   What the reader has opened is kept in hcc.seen (page and tool ids with the time); nothing leaves the device. */

var $ = function(s,r){ return (r||document).querySelector(s); };
var $$ = function(s,r){ return Array.prototype.slice.call((r||document).querySelectorAll(s)); };
function get(k,d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function put(k,v){ try{ localStorage.setItem(k, JSON.stringify(v)); }catch(e){} }
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
function norm(s){ return String(s||"").toLowerCase().normalize("NFD").replace(/[̀-ͯ]/g,"").replace(/[’']/g,""); }
function art(id){ var a = document.getElementById(id); return a && a.tagName === "ARTICLE" ? a : null; }
var X = window.__X__ || {}, X3 = window.__X3__ || {}, EP = window.__EP__ || {}, D = window.__DATA__ || {};
var APP = window.HCCApp && HCCApp.isApp ? HCCApp : null;

/* ====================================================================== the list of features
   [id, group, title, what it does, extra search words, where it goes]
   where: "#page", "bible:<tool>" (a tool of the Bible page), or "do:<action>" (see act()).
   The id is also what hcc.seen records: the page id, or "bible:<tool>". */
var G = ["Read", "Bible", "Prayer and the Church’s year", "Time", "People and places", "Councils and doctrine", "Texts and sources", "Worship and art", "Pictures", "Yours", "The app"];
var FEATURES = [
  ["series", 0, "The Series", "Fifteen seasons of short episodes, from ancient Israel to today.", "seasons episodes chapters story read"],
  ["method", 0, "Method and sources", "How the edition separates what the sources show, what historians infer and what churches teach.", "evidence labels sources method"],
  ["ref-debates", 0, "Debates and uncertainties", "Every contested or uncertain claim in the series, with the scholarly positions.", "contested uncertain disputed evidence"],
  ["ref-myths", 0, "Common misconceptions", "Widely repeated claims and what the evidence says.", "myths misconceptions false claims"],
  ["do:all", 0, "Read everything on one page", "The whole series as one long page, for reading straight through or printing.", "one page all print"],

  ["bible", 1, "The Bible in fourteen editions", "The Berean Standard Bible, KJV, WEB, Douay–Rheims, the Septuagint, the Vulgate, the Spanish, French, Portuguese and Arabic Bibles and more, with a reader built for long reading.", "scripture read edition kjv web douay vulgate arabic septuagint"],
  ["bible:search", 1, "Search the Bible", "Every verse with your words, in the edition you are reading.", "find verse word concordance"],
  ["bible:today", 1, "Today’s readings", "The day’s lectionary for Catholic, Maronite, Orthodox and Anglican traditions, with the coming Sundays.", "lectionary daily readings mass liturgy office sunday maronite qurbono"],
  ["bible:plans", 1, "Bible reading plans", "Read the Bible in a year, the New Testament, the Psalms and more, with reminders.", "plan year schedule"],
  ["bible:notes", 1, "Your Bible highlights and notes", "Highlights, bookmarks, tags and notes on verses, searchable and exportable.", "highlight tags bookmarks"],
  ["bible:topics", 1, "Topics", "Verses gathered by subject: grace, prayer, forgiveness and hundreds more.", "subject theme topical"],
  ["bible:names", 1, "People and places of the Bible", "Three thousand people and a thousand places, with families, stories and every mention.", "names who where genealogy family"],
  ["bible:places", 1, "Map of this chapter", "Every place named in the chapter you are reading, on a map.", "map places geography location atlas where"],
  ["bible:harmony", 1, "Gospel harmony", "The life of Jesus event by event, with the four Gospels side by side.", "synoptic gospels parallel four matthew mark luke john"],
  ["bible:parallels", 1, "Parallel passages", "Passages that tell the same story or say the same thing, side by side.", "synoptic kings chronicles parallel"],
  ["bible:fathers", 1, "Church Fathers on a passage", "What the Fathers wrote on any chapter, verse by verse.", "commentary patristic fathers exegesis"],
  ["bible:lexicon", 1, "Greek and Hebrew lexicon", "Look up any Greek or Hebrew word: meaning, translations and every place it is used.", "strong greek hebrew word study original language"],
  ["bible:psalter", 1, "Psalter", "The Psalms arranged for daily prayer, as the churches pray them.", "psalms prayer office"],
  ["ref-primer", 1, "Language primers", "Greek, Hebrew, Latin and Syriac: the alphabets, the most frequent words of each Bible, and a first text to read.", "greek hebrew latin syriac aramaic peshitta vulgate alphabet learn language primer vocabulary"],
  ["bible-maps", 1, "Bible maps", "Abraham, the Exodus, the tribes, the ministry of Jesus and the journeys of Paul.", "journeys paul exodus map"],
  ["bible-canon", 1, "How the canon formed", "The lists of books, from the second century to the Reformation.", "canon books apocrypha deuterocanon"],
  ["bible-dcnt", 1, "The deuterocanon in the New Testament", "Where New Testament writers echo Wisdom, Sirach, Tobit and Maccabees.", "deuterocanonical apocrypha wisdom sirach"],
  ["bible-arcs", 1, "Connections chart", "Eight thousand links between the chapters of the Bible in one picture.", "cross references arcs chart"],

  ["prayers", 2, "Prayers", "Prayers for every hour and need, from the whole Church, sorted by theme.", "prayer pray morning evening psalm"],
  ["ref-calendar", 2, "Saints and feasts", "The Church’s year in the Roman, Byzantine, Maronite, Anglican, Coptic, Ethiopian and Armenian calendars.", "saint feast calendar easter pascha lent advent coptic ethiopian armenian timkat meskel vardavar"],
  ["ref-easter", 2, "The date of Easter", "Why Easter and Orthodox Pascha usually fall on different days, reckoned step by step for any year.", "easter pascha date computus julian gregorian full moon equinox nicaea quartodeciman"],
  ["ref-otd", 2, "On this day", "Councils, deaths and turning points, day by day.", "anniversary today date"],
  ["ref-maronite", 2, "The Maronite liturgy", "The Holy Qurbono step by step, daily prayer, the eight seasons and today’s Maronite readings.", "maronite qurbono syriac lebanon antioch maron sharbel liturgy anaphora season readings calendar"],
  ["ref-rites", 2, "One rite, many names", "The same parts of the liturgy and the Church’s life as the Roman, Byzantine, Maronite and Anglican traditions name them.", "liturgy rite mass qurbono anaphora vestments glossary terms names"],
  ["ref-buildings", 7, "Church buildings and the liturgy", "How the shape of a church follows what happens inside it.", "architecture basilica cathedral iconostasis altar"],
  ["ref-icons", 7, "How to read an icon", "Types, colours and gestures: how to read an icon like a text.", "icon art byzantine colours"],

  ["ref-zoom", 3, "Interactive timeline", "Every episode, council and person on one zoomable line.", "timeline zoom chronology dates"],
  ["ref-timeline", 3, "Master chronology", "The events of all fifteen seasons in order.", "chronology dates events list"],
  ["ref-tree", 3, "Family tree of the churches", "From one apostolic movement to the families of churches today.", "tree branches schism denominations"],
  ["ref-spread", 3, "How Christianity spread", "Two thousand years on one animated map.", "spread mission map animation expansion"],

  ["ref-people", 4, "People directory", "Popes, bishops, rulers, theologians and reformers, with who taught, succeeded and opposed whom.", "people biography who saints fathers"],
  ["ref-succession", 4, "Apostolic succession", "The lists of bishops of the great sees, from the apostles to today.", "popes patriarchs bishops list succession"],
  ["ref-atlas", 4, "Atlas", "Maps of the Church’s world, era by era.", "maps atlas geography"],
  ["ref-threads", 4, "Threads", "Follow a person or a place through every episode that names them, in order.", "thread follow person place life story through history"],
  ["ref-places", 4, "Places", "Ninety cities, monasteries and sees: what happened there, the episodes, councils, people and pictures.", "places cities gazetteer where geography sees monasteries rome alexandria antioch"],
  ["ref-councilmap", 4, "Map of the councils", "Thirty-one councils on a map and through time.", "councils map nicaea"],
  ["ref-churches", 4, "Directory of churches", "The churches traced in this edition, by family.", "churches denominations directory"],

  ["ref-traditions", 5, "What the churches teach", "Baptism, the Eucharist, Mary, justification and authority: what each tradition teaches, in its own documents.", "compare doctrine denominations catholic orthodox lutheran reformed anglican baptist methodist beliefs differences"],
  ["ref-hubs", 5, "Doctrine hubs", "Twenty-four doctrines, each with its definitions, what the churches teach, the key passages, witnesses, councils and episodes.", "doctrine factbook trinity eucharist baptism mary justification papacy purgatory icons"],
  ["ref-doctrines", 5, "How doctrines developed", "The witnesses for three disputed doctrines, from Scripture to the confessions.", "doctrine development primacy eucharist justification"],
  ["ref-councils", 5, "Councils table", "Which churches receive which councils.", "councils ecumenical recognition"],
  ["ref-heresies", 5, "Heresies and the answers", "What each heresy claimed, who answered it and whether it survives.", "heresy arianism nestorianism gnostic"],
  ["ref-controversies", 5, "Index of controversies", "The disputes of the series in one index.", "controversy dispute"],
  ["ref-compare", 5, "Compare the creeds", "What changed between the great creeds, word by word.", "creed nicene filioque apostles"],
  ["ref-sidebyside", 5, "Side by side", "Two people, two councils or two traditions next to each other: dates, decisions, and where their stories meet.", "compare versus vs side by side people councils traditions difference"],
  ["ref-glossary", 5, "Glossary", "The terms of church history, and how their meaning changed.", "terms words definitions dictionary"],

  ["ref-fathers", 6, "Early Christian texts", "The Didache, Ignatius, Justin, Irenaeus, Tertullian, Eusebius, Athanasius, Ephrem, Augustine’s Confessions, Egeria and the Rule of Benedict in full.", "fathers patristic didache ignatius syriac ephrem aphrahat eusebius church history augustine confessions athanasius incarnation antony tertullian benedict rule egeria pilgrimage"],
  ["ref-writers", 6, "The Church Fathers", "Forty-five writers: who they were, what you can read of theirs, and what they wrote on each book of the Bible.", "fathers writers authors augustine chrysostom origen jerome commentary patristic"],
  ["ref-texts", 6, "Creeds and confessions", "Twenty-five creeds, definitions and confessions in full.", "confession creed catechism westminster augsburg"],
  ["ref-docs", 6, "Historical documents", "The documents behind the story, with links to their full texts.", "documents sources primary"],
  ["ref-originals", 6, "The creeds in Greek and Latin", "Clause by clause in the original languages.", "greek latin original creed"],
  ["ref-bib", 6, "Bibliography", "The works cited, with notes.", "books bibliography further reading"],
  ["ref-register", 6, "Verification register", "Every quotation and how it was checked.", "verification sources quotes"],

  ["ref-gallery", 8, "Image atlas", "Every picture in the edition in one place.", "images pictures gallery art"],
  ["ref-images", 8, "Visual sources", "The surviving objects discussed in the text.", "objects artefacts archaeology"],

  ["studies", 9, "Studies", "Gather the evidence for and against a question, from the Bible, the Fathers and the documents.", "study research for against evidence"],
  ["ref-notebook", 9, "My notebook", "Your highlights and notes from the episodes.", "notes highlights notebook"],
  ["ref-plans", 9, "Reading plans", "Short guided paths through the series, with a daily reminder.", "plan guided reminder"],
  ["ref-paths", 9, "Study paths", "Five short courses: an episode, something to read beside it and three questions each session.", "study path course questions recall councils fathers reformation"],
  ["library", 9, "Bookmarks", "The pages you bookmarked, in the Library.", "saved bookmarks"],

  ["ref-settings", 10, "Settings", "Language, default Bible, offline packs and updates.", "preferences options language"],
  ["do:sync", 10, "Back up and sync", "Keep your notes and progress in a file on Google Drive, Dropbox or OneDrive, or move them to another device with a link.", "backup sync google drive dropbox onedrive transfer restore export import qr"],
  ["do:look", 10, "Reading settings", "Theme (night, light, sepia), accent colour, text size and spacing.", "theme dark mode font size sepia night light"],
  ["do:print", 10, "Print or save as PDF", "Any page, cleanly laid out for paper.", "print pdf paper"],
  ["do:cite", 10, "Cite this page", "Any page’s citation in Chicago, MLA or APA style, or as BibTeX, with a stable link.", "cite citation reference bibliography chicago mla apa bibtex footnote"],
  ["do:widgets", 10, "Home screen widgets", "Verse, quote, saint and word of the day on your phone’s home screen.", "widget home screen android"],
  ["do:install", 10, "Install on iPhone or iPad", "Add the web app to your home screen; save everything for offline.", "install offline iphone ipad pwa home screen"],
  ["do:keys", 10, "Keyboard shortcuts", "/ to search, [ and ] for the previous and next chapter, Esc to close.", "keyboard shortcuts keys"],
  ["ref-tools", 10, "Everything in the app", "This list: every page and tool, and the ones you have not tried yet.", "features tools help index all"],
  ["ref-report", 10, "Editorial report", "What this edition contains, how it was checked and what remains to be done.", "report verification"]
];
/* episodes' topics → the reference tools that go with them */
var BY_TOPIC = {
  councils: ["ref-councilmap", "ref-councils", "ref-compare"], trinity: ["ref-heresies", "ref-compare", "ref-originals"], christology: ["ref-heresies", "ref-originals"],
  controversy: ["ref-controversies", "ref-heresies"], authority: ["ref-doctrines", "ref-succession", "ref-traditions"], papacy: ["ref-succession", "ref-doctrines"],
  "east-west": ["ref-tree", "ref-compare", "ref-rites"], schism: ["ref-tree", "ref-churches"], scripture: ["bible-canon", "bible"], canon: ["bible-canon", "bible-dcnt"],
  liturgy: ["ref-rites", "ref-buildings"], ministry: ["ref-rites", "ref-succession"], icons: ["ref-icons", "ref-gallery"], art: ["ref-icons", "ref-gallery"],
  fathers: ["ref-fathers", "bible:fathers"], missions: ["ref-spread", "ref-atlas"], east: ["ref-rites", "ref-churches", "ref-spread"], maronite: ["ref-maronite", "ref-rites", "ref-calendar"],
  "oriental-orthodox": ["ref-churches", "ref-tree"], "church-of-the-east": ["ref-churches", "ref-spread"], reformation: ["ref-traditions", "ref-texts"],
  lutheran: ["ref-traditions", "ref-texts"], reformed: ["ref-traditions", "ref-texts"], anglican: ["ref-traditions", "ref-rites"], anabaptist: ["ref-traditions"],
  "catholic-reform": ["ref-traditions", "ref-texts"], doctrine: ["ref-traditions", "ref-doctrines"], comparison: ["ref-traditions", "ref-compare"],
  jesus: ["bible:harmony", "bible-maps"], apostolic: ["bible-maps", "ref-succession"], judaism: ["bible-maps", "bible-canon"], background: ["ref-atlas"],
  empire: ["ref-atlas", "ref-zoom"], persecution: ["ref-calendar", "ref-zoom"], monasticism: ["ref-people", "prayers"], myths: ["ref-myths"], terms: ["ref-glossary"],
  ecumenism: ["ref-traditions", "ref-churches"], mary: ["ref-traditions", "ref-calendar"], methodist: ["ref-traditions"], evangelical: ["ref-traditions"], pentecostal: ["ref-churches"]
};

/* ====================================================================== which features exist here */
function bx(){ return window.HCCBibleX || null; }
function exists(f){
  var id = f[0];
  if(id.indexOf("bible:") === 0){ var B = bx(); return !!(B && B.XMODE && B.XMODE[id.slice(6)]); }
  if(id.indexOf("do:") === 0){
    var a = id.slice(3);
    if(a === "all") return !!$("#allBtn");
    if(a === "widgets") return !!(APP && APP.openWidgets);
    if(a === "install") return !APP && !window.matchMedia("(display-mode: standalone)").matches;
    if(a === "print") return !!window.HCCPrint;
    if(a === "cite") return !!window.HCCCite;
    if(a === "sync") return !!art("ref-settings");
    if(a === "keys") return !window.matchMedia("(pointer: coarse)").matches;
    return true;
  }
  return !!art(id);
}
function list(){ return FEATURES.filter(exists); }
function byId(id){ return FEATURES.filter(function(f){ return f[0] === id; })[0] || null; }
function href(f){ var id = f[0]; return id.indexOf("bible:") === 0 ? "#bible" : id.indexOf("do:") === 0 ? (id === "do:sync" ? "#ref-settings" : "#") : "#" + id; }
/* open a feature; returns true when it handled navigation itself */
function act(id){
  seen(id);
  if(id.indexOf("bible:") === 0){ var B = bx(); if(B) B.tool(id.slice(6)); return true; }
  if(id === "do:all"){ var ab = $("#allBtn"); if(ab) ab.click(); return true; }
  if(id === "do:look"){ var rs = $("#rsBtn"); if(rs) rs.click(); return true; }
  if(id === "do:print"){ if(window.HCCPrint) HCCPrint.page(); return true; }
  if(id === "do:cite"){ if(window.HCCCite) HCCCite.open(); return true; }
  if(id === "do:widgets"){ try{ APP.openWidgets(); }catch(e){} return true; }
  if(id === "do:sync"){ location.hash = "ref-settings"; setTimeout(function(){ var s = $("#setSync"); if(s) s.scrollIntoView({block: "start"}); }, 350); return true; }
  if(id === "do:install"){ toast(t("In Safari, tap Share, then Add to Home Screen. In Chrome, open the menu and choose Install app.")); return true; }
  if(id === "do:keys"){ toast(t("/ search · [ ] previous and next chapter · Esc close")); return true; }
  return false;
}
function toast(m){ if(window.HCCToast) HCCToast(m); else alert(m); }

/* ====================================================================== what the reader has opened */
var SEEN = get("hcc.seen", {}) || {};
function seen(id){ if(!id) return; SEEN[id] = Date.now(); clearTimeout(seen.t); seen.t = setTimeout(function(){ put("hcc.seen", SEEN); }, 400); }
function hashId(){ var h = location.hash.slice(1); try{ h = decodeURIComponent(h); }catch(e){} return h.split("~")[0] || "home"; }
/* pages opened, newest first: their own key (hcc.recent holds the search box's recent searches, js/ux.js). Page ids that were
   kept in hcc.recent before the two were separated are carried over once. */
var RECENT = get("hcc.recent.pages", null);
if(!Array.isArray(RECENT)){ RECENT = (get("hcc.recent", []) || []).filter(function(x){ return typeof x === "string" && !!art(x); }).slice(0, 12); put("hcc.recent.pages", RECENT); }
function visit(){
  var id = hashId(); if(!art(id)) return; seen(id);
  if(/^(home|library|series|studies|ref-settings|ref-tools)$/.test(id)) return;
  RECENT = [id].concat(RECENT.filter(function(x){ return x !== id; })).slice(0, 12); put("hcc.recent.pages", RECENT);
}
addEventListener("hashchange", function(){ setTimeout(visit, 50); }); setTimeout(visit, 300);
/* Bible tools are opened by their chips, not by the address */
document.addEventListener("click", function(e){ var b = e.target.closest("#bibTools [data-act]"); if(b) seen("bible:" + b.dataset.act); }, true);

/* ====================================================================== 1. search */
function search(q){
  var toks = norm(q).split(/[^a-z0-9]+/).filter(function(x){ return x.length > 1; }); if(!toks.length) return [];
  return list().map(function(f){
    var title = norm(t(f[2]) + " " + f[2]), hay = title + " " + norm(t(f[3]) + " " + f[3] + " " + f[4]), s = 0;
    for(var i = 0; i < toks.length; i++){
      var w = toks[i];
      if(title.indexOf(w) >= 0) s += 10; else if(hay.indexOf(w) >= 0) s += 3;
      else if(w.length >= 5 && hay.split(/[^a-z0-9]+/).some(function(x){ return x.length >= 4 && near(x, w); })) s += 2;
      else return null;
    }
    return [s, f];
  }).filter(Boolean).sort(function(a, b){ return b[0] - a[0]; }).map(function(x){ return x[1]; });
}
/* one typo allowed (edit distance 1, or two letters swapped) */
function near(a, b){
  if(a === b) return true; if(Math.abs(a.length - b.length) > 1) return false;
  var i = 0; while(i < a.length && a[i] === b[i]) i++;
  if(a.slice(i + 1) === b.slice(i + 1) || a.slice(i) === b.slice(i + 1) || a.slice(i + 1) === b.slice(i)) return true;
  return a[i] === b[i + 1] && a[i + 1] === b[i] && a.slice(i + 2) === b.slice(i + 2);
}

/* ====================================================================== 2. #ref-tools: everything in the app */
function renderTools(){
  var host = $("#toolsMount"); if(!host) return;
  var q = ($("#toolsQ") || {}).value || "", fs = q ? search(q) : list(), n = list().length, tried = list().filter(function(f){ return SEEN[f[0]]; }).length;
  var html = '<p class="dv-count">'+esc(t("You have opened"))+' <b>'+tried+'</b> '+esc(t("of"))+' <b>'+n+'</b>. '+esc(t("The ones marked “Not opened yet” are waiting for you."))+'</p>';
  if(!fs.length) html += '<p class="dv-empty">'+esc(t("Nothing matches. Try another word, or search the whole app from the search box."))+'</p>';
  G.forEach(function(g, gi){
    var items = fs.filter(function(f){ return f[1] === gi; }); if(!items.length) return;
    html += '<section class="dv-sec"><h3 class="ed21-h">'+esc(t(g))+'</h3><ul class="ed21-rows">' + items.map(row).join("") + '</ul></section>';
  });
  host.innerHTML = html;
}
function row(f){
  var isNew = NEW.indexOf(f[0]) >= 0, unseen = !SEEN[f[0]] && Object.keys(SEEN).length >= 8;
  return '<li><a href="'+href(f)+'" data-dv="'+esc(f[0])+'"><b>'+esc(t(f[2]))+(isNew ? ' <span class="dv-new">'+esc(t("New"))+'</span>' : unseen ? ' <span class="dv-un">'+esc(t("Not opened yet"))+'</span>' : "")+'</b><span>'+esc(t(f[3]))+'</span></a></li>';
}
document.addEventListener("click", function(e){
  var a = e.target.closest("[data-dv]"); if(!a) return;
  var id = a.dataset.dv;
  if(act(id)) e.preventDefault();
});
document.addEventListener("input", function(e){ if(e.target.id === "toolsQ"){ clearTimeout(renderTools.t); renderTools.t = setTimeout(renderTools, 120); } });
function route(){
  var id = hashId();
  if(id === "ref-tools") renderTools();
  if(id === "home"){ homeCards(); }
  if(id === "library") setTimeout(libraryRecent, 30);
  var a = art(id); if(a) setTimeout(function(){ goFurther(a); }, 120);
}
addEventListener("hashchange", function(){ setTimeout(route, 60); }); setTimeout(route, 500);
addEventListener("hcc:lang", function(){ route(); });

/* ====================================================================== 3. home: something to try, and what is new */
/* features added in this version: shown once on the home page, and marked "New" in the list */
var NEW_V = "28", NEW = ["do:cite", "ref-fathers", "ref-writers", "ref-places", "ref-sidebyside", "ref-easter", "ref-calendar", "studies", "do:look", "ref-register"];
var NEW_TEXT = {"do:cite": "A Cite button on every page: Chicago, MLA, APA and BibTeX", "ref-fathers": "Eusebius’ Church History, Augustine’s Confessions, Athanasius, Tertullian, Egeria and the Rule of Benedict, in full",
  "ref-writers": "A page for each of 45 Church Fathers: their life, their works and what they wrote on each book of the Bible",
  "ref-places": "Ninety places, from Jerusalem to Khanbaliq, with their episodes, councils, people and pictures",
  "ref-sidebyside": "Put two people, two councils or two traditions side by side", "ref-easter": "Why Easter and Pascha usually fall on different days, for any year",
  "ref-calendar": "The Coptic, Ethiopian and Armenian calendars", "studies": "Save a study as a Word handout",
  "do:look": "Easy read now uses Atkinson Hyperlegible, a font made for readers with low vision", "ref-register": "Every quotation in the edition is now checked against a source"};
function day(){ var d = new Date(); return Math.floor((d - new Date(d.getFullYear(), 0, 0)) / 864e5) + d.getFullYear() * 400; }
var shift = 0;
function pickTry(){
  var all = list().filter(function(f){ return f[0] !== "ref-tools" && f[0] !== "ref-settings" && f[0] !== "do:keys"; });
  var fresh = all.filter(function(f){ return !SEEN[f[0]]; }), pool = fresh.length ? fresh : all;
  return pool[(day() + shift) % pool.length];
}
function homeCards(){
  var sh = $("#home .shelves"); if(!sh) return;
  var nw = $(".dv-whatsnew", sh);
  if(get("hcc.whatsnew", "") !== NEW_V){
    var items = NEW.map(byId).filter(function(f){ return f && exists(f); });
    if(!nw && items.length){
      nw = document.createElement("section"); nw.className = "dv-card dv-whatsnew"; nw.setAttribute("aria-label", t("New in this version"));
      sh.insertBefore(nw, sh.firstChild);
    }
    var more = items.length - 6; items = items.slice(0, 6);
    if(nw) nw.innerHTML = '<p class="shelf-h">'+esc(t("New in this version"))+'</p><ul class="dv-list">' + items.map(function(f){ return '<li><a href="'+href(f)+'" data-dv="'+esc(f[0])+'"><b>'+esc(t(f[2]))+'</b><span>'+esc(t(NEW_TEXT[f[0]] || f[3]))+'</span></a></li>'; }).join("") +
      '</ul>'+(more > 0 ? '<p class="dv-d">'+esc(t("And more: the Everything page marks what is new."))+'</p>' : "")+'<div class="dv-acts"><a class="btn-sm" href="#ref-tools">'+esc(t("Everything in the app"))+'</a><button type="button" class="btn-sm" data-dvx="new">'+esc(t("Got it"))+'</button></div>';
  } else if(nw) nw.remove();
  var tr = $(".dv-try", sh), f = pickTry(); if(!f) return;
  if(!tr){ tr = document.createElement("section"); tr.className = "dv-card dv-try"; tr.setAttribute("aria-label", t("Something to try")); sh.appendChild(tr); }
  tr.innerHTML = '<p class="shelf-h">'+esc(t(SEEN[f[0]] ? "From the library" : "Something to try"))+'</p><h3 class="dv-t">'+esc(t(f[2]))+'</h3><p class="dv-d">'+esc(t(f[3]))+'</p>' +
    '<div class="dv-acts"><a class="btn-sm pri" href="'+href(f)+'" data-dv="'+esc(f[0])+'">'+esc(t("Open"))+'</a><button type="button" class="btn-sm" data-dvx="next">'+esc(t("Show me another"))+'</button><a class="btn-sm" href="#ref-tools">'+esc(t("Everything in the app"))+'</a></div>';
}
document.addEventListener("click", function(e){
  var x = e.target.closest("[data-dvx]"); if(!x) return;
  if(x.dataset.dvx === "new"){ put("hcc.whatsnew", NEW_V); var c = x.closest(".dv-whatsnew"); if(c) c.remove(); }
  if(x.dataset.dvx === "next"){ shift++; homeCards(); var b = $('.dv-try [data-dvx="next"]'); if(b) b.focus(); }
});

/* ====================================================================== 4. go further */
function peopleIn(id){ var P = X.people || {}; return Object.keys(P).filter(function(k){ var p = P[k]; return p.link === id || (p.ep || []).indexOf(id) >= 0; }).sort(function(a, b){ return (P[a].link === id ? 0 : 1) - (P[b].link === id ? 0 : 1) || (P[a].b || 0) - (P[b].b || 0); }); }
function goFurther(a){
  if(!a || a.querySelector(":scope > .dv-further")) return;
  var id = a.id, isEp = !!a.dataset.ep, links = [], seenL = {};
  if(!isEp && !/^ref-|^bible-|^prayers$/.test(id)) return;
  if(id === "ref-tools" || id === "ref-settings") return;
  function add(fid){ if(seenL[fid] || fid === id) return; var f = byId(fid); if(f && exists(f)){ seenL[fid] = 1; links.push(f); } }
  var html = "";
  if(isEp){
    var ppl = peopleIn(id).slice(0, 10);
    if(ppl.length) html += '<p class="shelf-h">'+esc(t("People in this episode"))+'</p><div class="dv-chips">' + ppl.map(function(k){ return '<button type="button" class="chip" data-person="'+esc(k)+'">'+esc(X.people[k].name)+'</button>'; }).join("") + '</div>';
    var per = String(a.dataset.period || "").match(/-?\d+/), yr = per ? +per[0] : null;
    var places = [];
    if(yr != null && art("ref-spread") && yr >= 30) places.push('<a class="btn-sm" href="#ref-spread~'+Math.min(2000, yr)+'">'+esc(t("Where the Church was in"))+' '+yr+'</a>');
    if(art("ref-zoom")) places.push('<a class="btn-sm" href="#ref-zoom">'+esc(t("This period on the timeline"))+'</a>');
    var cs = Object.keys(X3.councils || {}).filter(function(k){ var c = X3.councils[k]; return yr != null && c.s >= yr - 15 && c.s <= yr + 40 && String(a.dataset.period).indexOf("-") > 0 && c.s <= +String(a.dataset.period).split("-").pop() + 5; }).slice(0, 3);
    cs.forEach(function(k){ places.push('<a class="btn-sm" href="#ref-councilmap" data-cgo2="'+esc(k)+'">'+esc(X3.councils[k].n)+' '+esc(t("on the map"))+'</a>'); });
    if(places.length) html += '<div class="dv-chips">' + places.join("") + '</div>';
  }
  String(a.dataset.topics || "").split(",").forEach(function(tp){ (BY_TOPIC[tp] || []).forEach(add); });
  if(!isEp) (RELATED[id] || []).forEach(add);
  if(!html && !links.length) return;
  var box = document.createElement("aside"); box.className = "dv-further"; box.setAttribute("aria-label", t("Go further"));
  box.innerHTML = '<h3 class="dv-h">'+esc(t("Go further"))+'</h3>' + html + (links.length ? '<ul class="dv-rows">' + links.slice(0, 5).map(function(f){ return '<li><a href="'+href(f)+'" data-dv="'+esc(f[0])+'"><b>'+esc(t(f[2]))+'</b><span>'+esc(t(f[3]))+'</span></a></li>'; }).join("") + '</ul>' : "");
  var before = a.querySelector(":scope > .upnext") || a.querySelector(":scope > .pager");
  if(before) a.insertBefore(box, before); else a.appendChild(box);
}
/* reference pages without topics: what goes with them */
var RELATED = {
  "ref-people": ["ref-succession", "ref-zoom", "ref-calendar"], "ref-succession": ["ref-people", "ref-doctrines", "ref-tree"], "ref-councilmap": ["ref-councils", "ref-heresies", "ref-compare"],
  "ref-councils": ["ref-councilmap", "ref-heresies", "ref-traditions"], "ref-heresies": ["ref-councilmap", "ref-compare", "ref-fathers"], "ref-compare": ["ref-originals", "ref-texts", "ref-traditions"],
  "ref-traditions": ["ref-texts", "ref-doctrines", "ref-tree", "ref-rites"], "ref-rites": ["ref-maronite", "ref-buildings", "ref-calendar", "prayers"], "ref-maronite": ["ref-calendar", "bible:today", "ref-rites", "ref-buildings"], "ref-calendar": ["ref-otd", "ref-rites", "prayers"],
  "ref-otd": ["ref-calendar", "ref-zoom"], "ref-tree": ["ref-churches", "ref-traditions", "ref-spread"], "ref-spread": ["ref-atlas", "ref-tree", "ref-churches"],
  "ref-fathers": ["bible:fathers", "ref-doctrines", "ref-people"], "ref-texts": ["ref-traditions", "ref-compare", "ref-doctrines"], "ref-glossary": ["ref-rites", "ref-myths"],
  "ref-buildings": ["ref-rites", "ref-icons"], "ref-icons": ["ref-buildings", "ref-gallery"], "ref-doctrines": ["ref-traditions", "studies", "ref-fathers"],
  "ref-myths": ["ref-debates", "ref-register"], "ref-debates": ["ref-myths", "ref-register"], "ref-zoom": ["ref-timeline", "ref-otd", "ref-spread"], "ref-timeline": ["ref-zoom", "ref-otd"],
  "prayers": ["ref-calendar", "bible:psalter", "bible:today"], "bible-maps": ["bible:places", "ref-atlas"], "bible-canon": ["bible-dcnt", "ref-texts"], "ref-atlas": ["bible-maps", "ref-spread", "ref-councilmap"]
};
/* links to a council on the map */
document.addEventListener("click", function(e){ var c = e.target.closest(".dv-further [data-cgo2]"); if(!c) return; var k = c.dataset.cgo2; setTimeout(function(){ var g = $('[data-cgo="'+k+'"]'); if(g) g.click(); }, 450); });

/* ====================================================================== 5. library: recently opened */
function libraryRecent(){
  var lib = art("library"); if(!lib || $(".dv-recent", lib)) return;
  var ids = RECENT.filter(art).slice(0, 6);
  var sec = document.createElement("section"); sec.className = "ed21-lsec dv-recent";
  sec.innerHTML = '<h3 class="ed21-h">'+esc(t("Find anything"))+'</h3><ul class="ed21-rows"><li><a href="#ref-tools"><b>'+esc(t("Everything in the app"))+'</b><span>'+esc(t("Every page and tool in one list, with the ones you have not tried yet."))+'</span></a></li></ul>' +
    (ids.length ? '<h4 class="ed21-sh">'+esc(t("Recently opened"))+'</h4><ul class="ed21-rows">' + ids.map(function(id){ var a = art(id); return '<li><a href="#'+id+'"><b>'+esc(a.dataset.title)+'</b>'+(a.dataset.ep ? '<span>'+esc(a.dataset.ep)+'</span>' : "")+'</a></li>'; }).join("") + '</ul>' : "");
  var first = $(".ed21-lsec", lib); if(first) lib.insertBefore(sec, first); else lib.appendChild(sec);
}

window.HCCFeatures = {list: list, search: search, act: act, href: href, seen: seen, exists: exists, byId: byId, groups: G};
})();
