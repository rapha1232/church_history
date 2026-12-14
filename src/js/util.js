/* Shared helpers: the one copy of what every script needs (escaping, storage, translation, toasts, files, ZIP).
   Scripts take what they use in one line:  var U = HCCUtil, esc = U.esc, $ = U.$;
   Runs in the page (window.HCCUtil) and in node tests (require), so nothing here touches the DOM at load. */
(function(root){
"use strict";
var W = typeof window !== "undefined" ? window : null;

function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;"}[c]; }); }
function $(s, r){ return (r || document).querySelector(s); }
function $$(s, r){ return Array.prototype.slice.call((r || document).querySelectorAll(s)); }
/* localStorage as JSON; put() says whether it was saved (false when storage is full) */
function get(k, d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function put(k, v){ try{ localStorage.setItem(k, JSON.stringify(v)); return true; }catch(e){ return false; } }
/* the interface language (js/settings.js); {name} placeholders filled from o */
function t(en, o){
  var x = W && W.HCCSettings && W.HCCSettings.t ? W.HCCSettings.t(en) : en;
  return o ? String(x).replace(/\{(\w+)\}/g, function(m, k){ return o[k] != null ? o[k] : m; }) : x;
}
function toast(m, o){ if(W && W.HCCToast) W.HCCToast(m, o); }
function app(){ return W && W.HCCApp && W.HCCApp.isApp ? W.HCCApp : null; }
/* the Android app offers this bridge call */
function can(f){ var A = app(); return !!(A && A[f]); }
function haptic(k){ try{ var A = app(); if(A && A.haptic) A.haptic(k || "tick"); else if(k === "strong" && navigator.vibrate) navigator.vibrate(12); }catch(e){} }
/* the address after #, decoded */
function hashId(){ var h = location.hash.slice(1); try{ h = decodeURIComponent(h); }catch(e){} return h; }
/* for matching typed words: lower case, no accents */
function norm(s){ return String(s == null ? "" : s).toLowerCase().normalize("NFD").replace(/[̀-ͯ]/g, ""); }
function uid(){ return Date.now().toString(36) + Math.random().toString(36).slice(2, 7); }
function slug(s, d){ return norm(s).replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "").slice(0, 60) || d || "file"; }
function lang(){ return W && W.HCCSettings && W.HCCSettings.lang ? W.HCCSettings.lang() : "en"; }

/* pages: each is an <article> in <main>; lazy pages keep their HTML in a <script type="text/x-page"> until shown */
function art(id){ var a = document.getElementById(id); return a && a.tagName === "ARTICLE" ? a : null; }
function active(){ return $("main article.active"); }
function activeId(){ var a = $("main>article.active"); return a ? a.id : "home"; }
function pageHtml(id){ var a = document.getElementById(id); if(!a) return ""; var s = a.querySelector(':scope>script[type="text/x-page"]'); return s ? s.textContent || (window.__PAGES__ || {})[id] || "" : a.innerHTML; }

/* dates in local time */
function day0(d){ return new Date(d.getFullYear(), d.getMonth(), d.getDate()); }
function ymd(d){ return d.getFullYear() + "-" + ("0" + (d.getMonth() + 1)).slice(-2) + "-" + ("0" + d.getDate()).slice(-2); }
function dayDiff(a, b){ return Math.round((Date.UTC(b.getFullYear(), b.getMonth(), b.getDate()) - Date.UTC(a.getFullYear(), a.getMonth(), a.getDate())) / 864e5); }
function dayNo(){ var d = new Date(); return Math.floor(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 864e5); }

/* two lists of {id, …} as one: everything in b, then what only a has */
function mergeById(a, b){
  var ids = {}, out = b.slice();
  out.forEach(function(v){ if(v && v.id) ids[v.id] = 1; });
  a.forEach(function(v){ if(!v || !v.id || !ids[v.id]) out.push(v); });
  return out;
}

/* two saved copies of one storage key (JSON text) as one, losing nothing either side made: lists are joined
   without duplicates, and in an object every list of {id, …} (a study list, its folders) is merged by id; for
   anything else b wins. Used when two devices are first synced. */
function combineJSON(a, b){
  var x, y; try{ x = JSON.parse(a); y = JSON.parse(b); }catch(e){ return b; }
  function byId(l){ return Array.isArray(l) && l.every(function(v){ return v && typeof v === "object" && v.id != null; }); }
  if(Array.isArray(x) && Array.isArray(y)){
    if(byId(x) && byId(y)) return JSON.stringify(mergeById(x, y));
    var seen = {}, out = []; y.concat(x).forEach(function(v){ var k = JSON.stringify(v); if(!seen[k]){ seen[k] = 1; out.push(v); } }); return JSON.stringify(out);
  }
  if(x && y && typeof x === "object" && typeof y === "object" && !Array.isArray(x) && !Array.isArray(y)){
    var z = {}; Object.keys(x).forEach(function(k){ z[k] = x[k]; }); Object.keys(y).forEach(function(k){ z[k] = y[k]; });
    Object.keys(z).forEach(function(k){ if(byId(x[k]) && byId(y[k])) z[k] = mergeById(x[k], y[k]); });
    return JSON.stringify(z);
  }
  return b;
}

/* ---------- files ---------- */
function b64(bytes){ var s = ""; for(var i = 0; i < bytes.length; i += 0x8000) s += String.fromCharCode.apply(null, bytes.subarray(i, i + 0x8000)); return btoa(s); }
/* save text or bytes: through the Android bridge in the app, as a download elsewhere. Returns true when handed over. */
function saveFile(name, mime, data, quiet){
  var A = app(), bin = typeof data !== "string";
  try{
    if(A && bin && A.saveFileB64){ A.saveFileB64(name, mime, b64(data)); if(!quiet) toast(t("Saved {name}", {name: name})); return true; }
    if(A && !bin && A.saveFile){ A.saveFile(name, mime, data); if(!quiet) toast(t("Saved {name}", {name: name})); return true; }
  }catch(e){}
  if(!bin && W.claude && W.claude.use){
    W.claude.use("downloads").then(function(dl){ if(dl) return dl.save({filename: name, data: data}).catch(function(err){ if(err && err.code !== "declined") toast(t("This file could not be saved here.")); }); blob(); }, blob);
    return true;
  }
  blob(); return true;
  function blob(){
  var a = document.createElement("a"); a.href = URL.createObjectURL(new Blob([data], {type: mime})); a.download = name;
  document.body.appendChild(a); a.click(); setTimeout(function(){ URL.revokeObjectURL(a.href); a.remove(); }, 1500);
  }
}

/* ---------- ZIP ---------- */
var CRC = null;
function crc32(b){
  if(!CRC){ CRC = new Uint32Array(256); for(var n = 0; n < 256; n++){ var c = n; for(var k = 0; k < 8; k++) c = c & 1 ? 0xEDB88320 ^ (c >>> 1) : c >>> 1; CRC[n] = c >>> 0; } }
  var x = 0xFFFFFFFF; for(var i = 0; i < b.length; i++) x = CRC[(x ^ b[i]) & 255] ^ (x >>> 8); return (x ^ 0xFFFFFFFF) >>> 0;
}
/* a stored (uncompressed) ZIP of [[name, text or bytes], …] → Uint8Array; names in UTF-8 */
function zip(files){
  var enc = new TextEncoder(), parts = [], central = [], off = 0, csize = 0;
  function u16(v){ return [v & 255, (v >>> 8) & 255]; }
  function u32(v){ return [v & 255, (v >>> 8) & 255, (v >>> 16) & 255, (v >>> 24) & 255]; }
  files.forEach(function(f){
    var name = enc.encode(f[0]), data = typeof f[1] === "string" ? enc.encode(f[1]) : f[1], crc = crc32(data);
    var common = [].concat(u16(0x0800), u16(0), u16(0), u16(0x21), u32(crc), u32(data.length), u32(data.length), u16(name.length), u16(0));
    var head = new Uint8Array([].concat(u32(0x04034b50), u16(20), common));
    parts.push(head, name, data);
    central.push(new Uint8Array([].concat(u32(0x02014b50), u16(20), u16(20), common, u16(0), u16(0), u16(0), u32(0), u32(off))), name);
    off += head.length + name.length + data.length;
  });
  central.forEach(function(c){ parts.push(c); csize += c.length; });
  parts.push(new Uint8Array([].concat(u32(0x06054b50), u16(0), u16(0), u16(files.length), u16(files.length), u32(csize), u32(off), u16(0))));
  var out = new Uint8Array(parts.reduce(function(n, p){ return n + p.length; }, 0)), at = 0;
  parts.forEach(function(p){ out.set(p, at); at += p.length; });
  return out;
}
function isZip(u){ return u.length > 3 && u[0] === 0x50 && u[1] === 0x4b; }
/* read a stream to text, giving up past max bytes (the size a ZIP declares can lie) */
function readCapped(stream, max){
  var rd = stream.getReader(), chunks = [], n = 0;
  function step(){
    return rd.read().then(function(r){
      if(r.done){ var all = new Uint8Array(n), at = 0; chunks.forEach(function(c){ all.set(c, at); at += c.length; }); return new TextDecoder().decode(all); }
      n += r.value.length; if(n > max){ rd.cancel(); return null; }
      chunks.push(r.value); return step();
    });
  }
  return step();
}
/* the entries of a ZIP whose names pass keep(name), stored or deflated (inflated by the browser's DecompressionStream):
   Promise of [{name, text}]. At most o.files entries and o.max bytes each; anything unreadable is left out. */
function unzip(u, keep, o){
  o = o || {}; var max = o.max || 5e6, lim = o.files || 200;
  var d = new DataView(u.buffer, u.byteOffset, u.byteLength), e = u.length - 22, out = [];
  while(e >= 0 && d.getUint32(e, true) !== 0x06054b50) e--;
  if(e < 0) return Promise.resolve([]);
  var n = Math.min(d.getUint16(e + 10, true), lim), p = d.getUint32(e + 16, true);
  try{
    for(var i = 0; i < n && p + 46 <= u.length && d.getUint32(p, true) === 0x02014b50; i++){
      var m = d.getUint16(p + 10, true), cs = d.getUint32(p + 20, true), nl = d.getUint16(p + 28, true), lo = d.getUint32(p + 42, true);
      var name = new TextDecoder().decode(u.subarray(p + 46, p + 46 + nl));
      p += 46 + nl + d.getUint16(p + 30, true) + d.getUint16(p + 32, true);
      if(keep && !keep(name)) continue;
      var st = lo + 30 + d.getUint16(lo + 26, true) + d.getUint16(lo + 28, true), raw = u.subarray(st, st + cs);
      if(m === 0) out.push(raw.length > max ? null : {name: name, text: new TextDecoder().decode(raw)});
      else if(m === 8 && typeof DecompressionStream === "function") out.push(readCapped(new Blob([raw]).stream().pipeThrough(new DecompressionStream("deflate-raw")), max).then(function(nm){ return function(x){ return x == null ? null : {name: nm, text: x}; }; }(name)));
    }
  }catch(err){}
  return Promise.all(out.map(function(x){ return Promise.resolve(x).catch(function(){ return null; }); })).then(function(l){ return l.filter(Boolean); });
}

var U = {esc: esc, $: $, $$: $$, get: get, put: put, t: t, toast: toast, app: app, can: can, haptic: haptic, hashId: hashId, norm: norm, uid: uid, slug: slug, lang: lang,
  art: art, active: active, activeId: activeId, pageHtml: pageHtml, day0: day0, ymd: ymd, dayDiff: dayDiff, dayNo: dayNo,
  mergeById: mergeById, combineJSON: combineJSON, b64: b64, saveFile: saveFile, crc32: crc32, zip: zip, isZip: isZip, unzip: unzip};
if(typeof module !== "undefined" && module.exports) module.exports = U;
if(root) root.HCCUtil = U;
})(typeof window !== "undefined" ? window : null);
