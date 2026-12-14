/* Doctrine hubs (roadmap P2-04, F-10), at #ref-hubs and #ref-hubs~<topic> in the Library.
   One page for each of the 24 doctrines of the comparison matrix (p3-matrix), gathering what the app already holds on
   it: the glossary's definitions, what twelve churches teach (the matrix row, with its note), the key passages of the
   Bible's topical index, the dated witnesses of the doctrine timeline, the councils whose decisions concern it, the
   episodes that tell its history, and the ready-made study on it. Nothing is written here: every line is drawn from
   the app's data. MAP below only says where to look for each doctrine (which glossary terms, which topic, which
   words in a council's decision or an episode's summary). */
(function(){
"use strict";
var U = HCCUtil, $ = U.$, esc = U.esc, pageHtml = U.pageHtml;
var art = document.getElementById("ref-hubs"), mount = art && $("#hbMount", art); if(!mount) return;
var D = window.__DATA__ || {}, GL = D.glossary || {}, TR = D.mxtrad || [], EP = window.__EP__ || {}, ORDER = D.order || [], CO = ((window.__X3__ || {}).councils) || {};
/* g: glossary terms; tp: Bible topics; dc: doctrine timeline; st: ready-made study; rx: words in a council's decision or an episode */
var MAP = {
  trinity: {g: ["homoousios", "homoiousios", "ousia", "hypostasis", "filioque", "subordinationism", "sabellianism", "monarchianism", "pneumatomachians", "homoian"], tp: ["The Trinity", "The Holy Spirit"], rx: "trinit|homoousi|consubstantial|filioque|\\barian|\\barius\\b|pneumatomach|procession of the (holy )?spirit|divinity of the holy spirit", x: "not about the trinity|in the name of the trinity"},
  christology: {g: ["logos", "physis", "prosopon", "qnoma", "dyophysite", "miaphysite", "monophysite", "nestorian", "chalcedonian", "monothelitism", "henotikon", "three chapters", "theotokos"], tp: ["Jesus as God", "Jesus Christ"], rx: "two natures|one nature|chalcedon|nestori|miaphysit|monophysit|monothelit|christolog|theotokos|hypostatic"},
  church: {g: ["catholic", "orthodox", "communion", "conciliarity", "autocephaly", "jurisdiction", "pentarchy", "schism", "eastern catholic", "uniatism"], tp: ["The Church", "Unity in the Church", "The body of Christ"], rx: "ecclesiolog|one church|autocephal|schism|reunion|union with rome"},
  papacy: {g: ["pope", "primacy", "supremacy", "apostolic see", "ultramontanism", "conciliarism", "magisterium", "investiture"], dc: "rome", st: "papacy", rx: "pope|papa|primacy|bishop of rome|infallib|apostolic see|conciliaris"},
  succession: {g: ["apostolic succession", "episcopos", "see", "metropolitan", "patriarch"], tp: ["Apostles", "Elders", "Church leadership"], rx: "apostolic succession|succession of bishops|\\bsuccession\\b|episcopacy"},
  authority: {g: ["sola scriptura", "rule of faith", "magisterium", "reception", "dogma", "doctrine"], tp: ["Tradition", "The Bible", "The word of God"], st: "scripture", rx: "scripture alone|sola scriptura|scripture and tradition|tradition and scripture|rule of faith|authority of scripture|magisterium"},
  canon: {g: ["canon", "deuterocanonical", "apocrypha", "septuagint"], tp: ["The Bible"], st: "canon", rx: "canon of|the canon\\b|transmission and canon|apocrypha|deuterocanon|septuagint|books of (the )?(bible|scripture|old testament)|list of books"},
  justification: {g: ["sola fide", "arminianism", "indulgence"], tp: ["Justification", "Faith", "Righteousness", "Salvation"], dc: "justification", st: "justification", rx: "justif|by faith|sola fide|works|indulgence"},
  grace: {g: ["arminianism", "theosis", "energies"], tp: ["Grace", "Free will", "Predestination", "Election"], rx: "free will|predestin|pelagi|jansen|arminian|by grace|grace alone|doctrine of grace|nature and grace"},
  baptism: {st: "baptism", g: ["catechumen", "ordinance", "anabaptists"], tp: ["Baptism", "Being born again"], rx: "baptis|rebaptis|catechumen"},
  eucharist: {g: ["eucharist", "transubstantiation", "azymes", "communion"], tp: ["Eucharist", "Communion", "The Lord’s Supper"], dc: "eucharist", st: "eucharist", rx: "eucharist|transubstantia|real presence|lord's supper|mass\\b|communion in both|azymes"},
  confession: {st: "confession", g: ["lapsi", "indulgence"], tp: ["Confession", "Repentance", "Forgiveness"], rx: "penance|confession|lapsi|absolution|indulgence|penitential"},
  confirmation: {g: [], tp: ["The Holy Spirit", "Gifts of the Spirit"], rx: "confirmation|chrismation|chrism"},
  orders: {g: ["episcopos", "apostolic succession"], tp: ["Elders", "Church leadership"], rx: "ordination|ordain|priesthood|deacon|women priests|holy orders"},
  marriage: {g: [], tp: ["Marriage", "Family"], rx: "marriage|wedding"},
  divorce: {g: [], tp: ["Divorce", "Marriage"], rx: "divorce|remarri"},
  celibacy: {g: ["mendicants"], tp: [], rx: "celiba|married clergy|married priests|chastity|monastic vow"},
  saints: {st: "saints", g: ["diptychs"], tp: ["Saints", "Martyrs"], rx: "saints|canoniz|relics|veneration of|martyr cult|intercession"},
  mary: {st: "mary", g: ["theotokos"], tp: ["The Virgin Mary"], rx: "theotokos|virgin mary|marian|immaculate|assumption of|mother of god|ever-virgin"},
  dead: {st: "purgatory", g: [], tp: ["Death", "Eternal life"], rx: "prayers? for the dead|purgator|requiem|the departed"},
  purgatory: {st: "purgatory", g: ["indulgence"], tp: ["Judgment", "Death"], rx: "purgator|indulgence|intermediate state"},
  images: {g: ["iconoclasm"], tp: ["Idolatry"], rx: "icon|iconoclas|images|veneration of images"},
  liturgy: {g: ["azymes", "diptychs"], tp: ["Praise", "Prayer"], rx: "liturg|vernacular|missal|divine office|book of common prayer"},
  eschatology: {g: ["apocalyptic", "messiah", "adventism"], tp: ["The end times", "The second coming", "Judgment", "Hell"], rx: "millenn|second coming|eschatolog|end of the world|apocalyp|last judgment|rapture"}
};
/* the matrix rows: {key: {name, go, note, cells: {C: "...", ...}}}, read from the episode's own table */
var MX = null;
function matrix(){
  if(MX) return MX; MX = {};
  var doc = new DOMParser().parseFromString('<table>' + (pageHtml("p3-matrix").match(/<tbody>[\s\S]*?<\/tbody>/) || [""])[0] + '</table>', "text/html");
  Array.prototype.forEach.call(doc.querySelectorAll("tr[data-key]"), function(tr){
    var first = tr.querySelector("td"), go = first && first.querySelector("a.go"), cap = first && first.querySelector(".caption"), cells = {};
    Array.prototype.forEach.call(tr.querySelectorAll("td[data-t]"), function(td){ cells[td.dataset.t] = td.textContent.trim(); });
    MX[tr.dataset.key] = {name: first && first.querySelector("strong") ? first.querySelector("strong").textContent.trim() : tr.dataset.key, go: go ? go.getAttribute("href") : "", note: cap ? cap.textContent.trim() : "", cells: cells};
  });
  return MX;
}
function sec(id, h, body){ return body ? '<section class="hb-sec" aria-labelledby="hb-' + id + '"><h3 id="hb-' + id + '">' + esc(h) + '</h3>' + body + '</section>' : ""; }
/* a council or episode belongs to a hub when its words match, unless they match the hub's exclusions (x) */
function rx(k){ var r = new RegExp("(" + MAP[k].rx + ")", "i"), x = MAP[k].x ? new RegExp(MAP[k].x, "i") : null; return {test: function(t){ return r.test(t) && !(x && x.test(t)); }}; }
function index(){
  var M = matrix(), keys = Object.keys(MAP).filter(function(k){ return M[k]; });
  return '<p class="mm-note">' + keys.length + ' doctrines, each gathered on one page: the definitions, what twelve churches teach, the key passages, the witnesses through the centuries, the councils and the episodes.</p><ul class="hb-idx">' +
    keys.map(function(k){ return '<li><a href="#ref-hubs~' + k + '"><b>' + esc(M[k].name) + '</b></a></li>'; }).join("") + '</ul>';
}
function hub(k){
  var M = matrix()[k], m = MAP[k], R = rx(k), h = '<p class="st-back"><a href="#ref-hubs">← All doctrines</a></p><h3 class="hb-h" id="hbH" tabindex="-1">' + esc(M.name) + '</h3>';
  /* contents */
  var toc = [];
  /* definitions */
  var g = m.g.filter(function(t){ return GL[t]; });
  if(g.length){ toc.push(["def", "Definitions"]); h += sec("def", "Definitions", '<dl class="hb-dl">' + g.map(function(t){ var e = GL[t]; return '<dt>' + esc(t) + '</dt><dd>' + esc(e[0]) + (e[1] && document.getElementById(e[1]) ? ' <a href="#' + esc(e[1]) + '">Read more</a>' : "") + '</dd>'; }).join("") + '</dl>'); }
  /* the churches */
  toc.push(["tr", "What the churches teach"]);
  h += sec("tr", "What the churches teach", '<table class="data hb-tr"><caption class="vh">' + esc(M.name) + ': the official or majority position of each church</caption><tbody>' + TR.map(function(t){ return M.cells[t[0]] ? '<tr><th scope="row">' + esc(t[1]) + '</th><td>' + esc(M.cells[t[0]]) + '</td></tr>' : ""; }).join("") + '</tbody></table>' +
    (M.note ? '<p class="hb-note">' + esc(M.note) + '</p>' : "") + '<p class="hb-more"><a href="#p3-matrix">The whole comparison matrix</a>' + (M.go ? ' · <a href="' + esc(M.go) + '">The chapter on it</a>' : "") + '</p>');
  /* Scripture, witnesses and the study load afterwards */
  if(m.tp && m.tp.length){ toc.push(["bib", "Key passages"]); h += sec("bib", "Key passages", '<div class="hb-bib" data-hbtp="1"><p class="st-load">Loading the passages…</p></div>'); }
  if(m.dc){ toc.push(["wit", "Witnesses through the centuries"]); h += sec("wit", "Witnesses through the centuries", '<div data-hbdc="1"><p class="st-load">Loading…</p></div>'); }
  /* councils */
  var cs = Object.keys(CO).filter(function(id){ var c = CO[id]; return R.test((c.n || "") + " " + (c.d || "")); }).sort(function(a, b){ return CO[a].s - CO[b].s; });
  if(cs.length){ toc.push(["co", "Councils"]); h += sec("co", "Councils", '<ul class="hb-list">' + cs.map(function(id){ var c = CO[id]; return '<li><b>' + esc(c.n) + '</b> <span>' + esc(c.s + (c.e && c.e !== c.s ? "–" + c.e : "")) + '</span><p>' + esc(c.d || "") + '</p></li>'; }).join("") + '</ul><p class="hb-more"><a href="#ref-councils">All the councils</a></p>'); }
  /* episodes */
  var eps = ORDER.filter(function(id){ var e = EP[id]; return e && document.getElementById(id) && R.test((e.t || "") + " " + (e.y || "")); });
  if(eps.length){ toc.push(["ep", "In the history"]); h += sec("ep", "In the history", '<ul class="hb-list">' + eps.slice(0, 14).map(function(id){ var e = EP[id]; return '<li><a href="#' + esc(id) + '"><b>' + esc(e.t) + '</b></a> <span>' + esc(e.g || "") + '</span>' + (e.y ? '<p>' + esc(e.y) + '</p>' : "") + '</li>'; }).join("") + '</ul>' + (eps.length > 14 ? '<p class="hb-more">' + (eps.length - 14) + ' more episodes: <a href="#search~' + encodeURIComponent(M.name) + '">search for them</a></p>' : "")); }
  /* the reader's own studies on it (js/navigation-studies.js) */
  var own = window.HCCStudies && HCCStudies.forHub ? HCCStudies.forHub(k) : [];
  if(own.length){ toc.push(["own", "Your studies"]); h += sec("own", "Your studies", '<ul class="hb-list">' + own.map(function(s){ var n = s.sides.map(function(sd){ return sd.label + " " + sd.items.length; }).join(" · "); return '<li><a href="#studies~' + esc(s.id) + '"><b>' + esc(s.title) + '</b></a> <span>' + esc(n) + '</span></li>'; }).join("") + '</ul>'); }
  if(m.st){ toc.push(["st", "Study it"]); h += sec("st", "Study it", '<p>A ready-made study of the texts cited on each side, every quotation checked against its source.</p><p><button type="button" class="btn-sm pri" data-hbst="' + esc(m.st) + '">Add the study “' + esc(M.name) + '”</button></p>'); }
  h = h.replace('tabindex="-1">' + esc(M.name) + '</h3>', 'tabindex="-1">' + esc(M.name) + '</h3><nav class="hb-toc" aria-label="On this page"><ul>' + toc.map(function(x){ return '<li><a href="#ref-hubs~' + k + '" data-hbto="hb-' + x[0] + '">' + esc(x[1]) + '</a></li>'; }).join("") + '</ul></nav>');
  return h;
}
function fill(k){
  var m = MAP[k], B = window.HCCBible;
  var tp = $("[data-hbtp]", mount);
  if(tp && B && B.topics) B.topics(function(T){
    if(!T){ tp.innerHTML = '<p class="mm-note">The passages could not be loaded.</p>'; return; }
    var by = {}; T.forEach(function(g){ g[1].forEach(function(x){ by[x[0]] = x[1]; }); });
    var seen = {}, refs = [];
    m.tp.forEach(function(t){ (by[t] || []).forEach(function(r){ if(!seen[r] && refs.length < 12){ seen[r] = 1; refs.push(r); } }); });
    tp.innerHTML = refs.length ? '<ul class="hb-refs">' + refs.map(function(r){ var p = B.refParts ? B.refParts(r) : null; return '<li data-hbr="' + esc(r) + '"><a href="' + (p ? "#bible~" + ((JSON.parse(localStorage.getItem("hcc.bible") || "{}") || {}).ed || "kjv") + "~" + p.b + "~" + p.c : "#bible") + '"><b>' + esc(B.refLabel ? B.refLabel(r) : r) + '</b></a> <span class="hb-vt"></span></li>'; }).join("") + '</ul><p class="hb-more">From the Bible’s topics: ' + esc(m.tp.join(", ")) + '</p>' : "";
    refs.forEach(function(r){ var p = B.refParts && B.refParts(r), li = tp.querySelector('[data-hbr="' + r + '"] .hb-vt'); if(p && li && B.text) B.text({b: p.b, c: p.c, v: p.v, v2: Math.min(p.v2, p.v + 2)}, function(x){ if(x) li.textContent = x.text.length > 260 ? x.text.slice(0, 250).replace(/\s\S*$/, "") + "…" : x.text; }); });
  });
  var dc = $("[data-hbdc]", mount);
  if(dc && window.HCCDoctrines) HCCDoctrines.data(function(Dd){
    var d = (Dd || []).filter(function(x){ return x.id === m.dc; })[0]; if(!d){ dc.innerHTML = ""; return; }
    var ST = {affirms: "Affirms", denies: "Denies", qualified: "Affirms in a limited sense", debated: "Read both ways"};
    dc.innerHTML = '<p class="hb-note">Placed against: “' + esc(d.statement) + '”</p><ol class="hb-wit">' + d.items.map(function(it){
      var who = it.type === "bible" ? (B && B.label ? B.label(it.ref[0], it.ref[1], it.ref[2], it.ref[3]) : it.ref.join(" ")) : it.who;
      return '<li><span class="hb-d">' + esc(it.date || it.year) + '</span> <b>' + esc(who) + '</b> <span class="dt-st dt-' + esc(it.stance) + '">' + esc(ST[it.stance] || "") + '</span>' + (it.q ? '<blockquote>“' + esc(it.q.length > 300 ? it.q.slice(0, 290).replace(/\s\S*$/, "") + "…" : it.q) + '”</blockquote>' : "") + '</li>'; }).join("") + '</ol><p class="hb-more"><a href="#ref-doctrines~' + esc(d.id) + '">The full timeline, with every text in context</a></p>';
  });
}
var cur = null;
function route(){
  var h = decodeURIComponent(location.hash.slice(1)).split("~"); if(h[0] !== "ref-hubs") return;
  var k = MAP[h[1]] && matrix()[h[1]] ? h[1] : "";
  var sig = k + "|" + (window.HCCStudies && k ? HCCStudies.forHub(k).map(function(s){ return s.id + s.title; }).join() : "");
  if(sig === cur && mount.innerHTML) return; cur = sig;
  mount.innerHTML = k ? hub(k) : index(); if(k){ fill(k); var t = $("#hbH", mount); if(t) setTimeout(function(){ t.scrollIntoView({block: "start"}); scrollBy(0, -80); }, 40); }
}
mount.addEventListener("click", function(e){
  var t = e.target.closest("[data-hbto]"); if(t){ e.preventDefault(); var s = document.getElementById(t.dataset.hbto); if(s){ s.scrollIntoView({block: "start", behavior: "smooth"}); var hh = s.querySelector("h3"); if(hh){ hh.setAttribute("tabindex", "-1"); hh.focus({preventScroll: true}); } } return; }
  var b = e.target.closest("[data-hbst]"); if(b && window.HCCStudies && HCCStudies.addReady) HCCStudies.addReady(b.dataset.hbst);
});
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 90);
/* the hubs a study's title names: by the hub's own words, or its name ("Mary", "Purgatory") */
function guess(title){ var M = matrix(); return Object.keys(MAP).filter(function(k){ return M[k] && (rx(k).test(title || "") || new RegExp("\\b" + M[k].name.replace(/\W+/g, "\\W+") + "\\b", "i").test(title || "")); }); }
window.HCCHubs = {keys: Object.keys(MAP), matrix: matrix, guess: guess};
})();
