/* Schemas for data that comes from outside the app: shared study files, backups and sync files, transfer links.
   Each check returns {ok: true, value} with a cleaned copy, or {ok: false, error} with a sentence the reader can act on.
   Nothing here trusts the input: unknown item types become notes, strings are capped, arrays are capped, and only
   the app's own storage keys are accepted from a backup. Runs in the page (window.HCCSchema) and in node tests. */
(function(root){
"use strict";

var LIM = {title: 300, label: 120, text: 20000, id: 80, items: 600, sides: 6, keys: 4000, value: 4000000, total: 20000000};
var TYPES = ["verse", "father", "text", "doc", "council", "teach", "prayer", "ep", "note", "link"];   /* the kinds in js/navigation-studies.js (KIND) */
var BOOK = /^[1-4A-Z][A-Z0-9]{2}$/;

function isObj(x){ return !!x && typeof x === "object" && !Array.isArray(x); }
function str(x, max){ return x == null ? "" : String(x).slice(0, max || LIM.text); }
function int(x){ var n = Math.floor(Number(x)); return isFinite(n) && n > 0 && n < 100000 ? n : 0; }

function item(it){
  if(!isObj(it)) return null;
  var t = TYPES.indexOf(it.type) >= 0 ? it.type : "note";
  var o = {id: str(it.id, LIM.id), type: t, note: str(it.note)};
  if(it.answers) o.answers = str(it.answers, LIM.id);
  if(t === "verse"){
    o.b = str(it.b, 3).toUpperCase(); o.c = int(it.c); o.v = int(it.v); o.v2 = int(it.v2) || o.v;
    if(!BOOK.test(o.b) || !o.c || !o.v) return {id: o.id, type: "note", title: "Bible reference", text: [it.b, it.c, it.v].join(" "), note: o.note};
    if(it.ed) o.ed = str(it.ed, 20);
    if(it.text) o.text = str(it.text);
  } else if(t === "father"){
    o.author = str(it.author, LIM.title); o.work = str(it.work, LIM.title); o.date = str(it.date, 60); o.quote = str(it.quote);
    if(it.ft) o.ft = str(it.ft, LIM.id); if(it.src) o.src = str(it.src, LIM.title);
  } else if(t === "doc"){
    o.doc = str(it.doc, LIM.id); if(it.title) o.title = str(it.title, LIM.title); if(it.quote) o.quote = str(it.quote);
  } else if(t === "text"){
    o.ft = str(it.ft, LIM.id).replace(/[^\w~.\-]/g, ""); o.work = str(it.work, LIM.title); o.quote = str(it.quote);
    if(it.author) o.author = str(it.author, LIM.title); if(it.src) o.src = str(it.src, LIM.title);
  } else if(t === "council"){
    o.council = str(it.council, LIM.id).replace(/[^\w-]/g, ""); if(it.title) o.title = str(it.title, LIM.title); if(it.quote) o.quote = str(it.quote);
  } else if(t === "teach"){
    o.topic = str(it.topic, LIM.id).replace(/[^\w-]/g, ""); o.trad = str(it.trad, LIM.id).replace(/[^\w-]/g, "");
    ["tradName", "title", "src"].forEach(function(k){ if(it[k]) o[k] = str(it[k], LIM.title); }); ["text", "quote"].forEach(function(k){ if(it[k]) o[k] = str(it[k]); });
  } else if(t === "prayer"){
    o.pid = str(it.pid, LIM.id).replace(/[^\w~.\-]/g, ""); if(it.title) o.title = str(it.title, LIM.title); if(it.trad) o.trad = str(it.trad, LIM.title); if(it.quote) o.quote = str(it.quote);
  } else if(t === "ep"){
    o.ep = str(it.ep, LIM.id).replace(/[^\w~.-]/g, "");
  } else if(t === "note"){
    o.title = str(it.title || "", LIM.title); o.text = str(it.text != null ? it.text : it.quote);
  } else if(t === "link"){
    o.title = str(it.title, LIM.title); o.url = safeUrl(it.url);
    if(!o.url) return {id: o.id, type: "note", title: o.title || "Link", text: str(it.url, 2000), note: o.note};
  }
  return o;
}

function safeUrl(u){
  if(!u) return "";
  var s = String(u).trim().slice(0, 2000);
  if(!/^https?:\/\/[^\s]+$/i.test(s)) return "";
  return s;
}

function study(s){
  if(!isObj(s)) return {ok: false, error: "The file has no study in it."};
  if(!Array.isArray(s.sides) || !s.sides.length) return {ok: false, error: "The study in this file has no sides."};
  if(s.sides.length > LIM.sides) return {ok: false, error: "The study in this file has too many sides."};
  var n = 0, sides = [];
  for(var i = 0; i < s.sides.length; i++){
    var sd = s.sides[i]; if(!isObj(sd)) return {ok: false, error: "The study in this file is damaged."};
    var items = Array.isArray(sd.items) ? sd.items : [];
    n += items.length; if(n > LIM.items) return {ok: false, error: "The study in this file has more than " + LIM.items + " items."};
    sides.push({label: str(sd.label || (i ? "Against" : "For"), LIM.label), items: items.map(item).filter(Boolean)});
  }
  var v = {id: str(s.id, LIM.id), title: str(s.title || "Imported study", LIM.title), overview: str(s.overview), sides: sides};
  /* class mode (P3-05): the teacher's notes and discussion questions travel with the study */
  if(s.lead) v.lead = str(s.lead);
  if(Array.isArray(s.qs)){ var q = s.qs.filter(function(x){ return typeof x === "string" && x.trim(); }).slice(0, 30).map(function(x){ return str(x, 500); }); if(q.length) v.qs = q; }
  return {ok: true, value: v, count: n};
}

/* a shared study file: {app, kind: "study", v, study} */
function studyFile(o){
  if(!isObj(o) || o.kind !== "study") return {ok: false, error: "That file is not a shared study. Choose a file made with “Share as a file”."};
  return study(o.study);
}

/* a backup, sync file or unpacked transfer link: {app: "church-history", v, at, data: {key: string}, t: {key: number}} */
function backup(o, mine){
  if(!isObj(o) || o.app !== "church-history") return {ok: false, error: "This file is not a Church History backup."};
  if(!isObj(o.data)) return {ok: false, error: "This backup has no data in it."};
  var keys = Object.keys(o.data);
  if(keys.length > LIM.keys) return {ok: false, error: "This backup has too many entries to be one of ours."};
  var data = {}, t = {}, total = 0, skipped = 0;
  keys.forEach(function(k){
    var v = o.data[k];
    if(typeof v !== "string" || (mine && !mine(k)) || v.length > LIM.value){ skipped++; return; }
    total += v.length; data[k] = v;
  });
  if(total > LIM.total) return {ok: false, error: "This backup is too large to be one of ours."};
  if(isObj(o.t)) Object.keys(o.t).forEach(function(k){ var n = Number(o.t[k]); if(k in data || (mine && mine(k))) if(isFinite(n) && n >= 0) t[k] = n; });
  return {ok: true, value: {app: "church-history", v: o.v, at: str(o.at, 40), data: data, t: t}, skipped: skipped};
}

/* what a backup holds, in words the reader understands, for the "merge?" sheet */
function summary(data){
  function len(k){ try{ var x = JSON.parse(data[k]); if(Array.isArray(x)) return x.length; if(isObj(x)) return Array.isArray(x.list) ? x.list.length : Object.keys(x).length; }catch(e){} return 0; }
  var parts = [], m = {"hcc.notes": "notes", "hcc.bnotes": "Bible notes", "hcc.studies": "studies", "marks": "bookmarks", "hcc.bible": "Bible highlights and bookmarks", "hcc.read": "episodes read", "hcc.prayers.fav": "saved prayers"};
  Object.keys(m).forEach(function(k){ if(k in data){ var n = len(k); if(n) parts.push(n + " " + m[k]); } });
  var other = Object.keys(data).filter(function(k){ return !(k in m); }).length;
  if(other) parts.push(other + " settings and other entries");
  return parts;
}

var API = {study: study, studyFile: studyFile, backup: backup, summary: summary, safeUrl: safeUrl, TYPES: TYPES, LIMITS: LIM};
if(typeof module === "object" && module.exports) module.exports = API; else root.HCCSchema = API;
})(typeof window !== "undefined" ? window : this);
