/* Greek, Hebrew and Latin primers (roadmap P4-01), at #ref-primer in the Library.
   For each language: the alphabet, with each letter's name, the transliteration the app's word-by-word data uses and
   the sound it stands for in the usual classroom pronunciation; the words that occur most often, counted from the
   app's own concordance with the lexicon's gloss (HCCBible.vocab); and a first chapter to open in the Words mode.
   The alphabets are standard reference facts; the vocabulary and glosses come from the STEPBible data (CC BY 4.0).
   Latin: the church ("Roman") pronunciation, a standard reference fact like the alphabets; the 50 word forms that occur
   most often in the app's Vulgate, each with a verse in the Vulgate and the Douay-Rheims (site/bible/latin.js, made by
   tools/latin.py; the app has no Latin lexicon, so there are no glosses); and the Lord's Prayer to open in the Vulgate
   beside the Douay-Rheims.
   Syriac: the alphabet (standard reference facts, with the West Syriac letter names and the usual scholarly
   transliteration); the 50 lexemes that occur most often in the Peshitta New Testament, each with the shortest verse
   that holds it and the KJV beside it; and the Lord's Prayer word by word (site/bible/syriac.js, made by
   tools/syriac.py from ETCBC/syrnt, MIT; Peshitta text public domain; SEDRA lexical data by Kiraz and Bennett). */
(function(){
"use strict";
var $ = function(s,r){ return (r||document).querySelector(s); };
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }); }
var art = document.getElementById("ref-primer"), mount = art && $("#prMount", art); if(!mount) return;
/* [capital, small, name, transliteration, sound] */
var GREEK = [
  ["Α", "α", "alpha", "a", "a as in father"], ["Β", "β", "beta", "b", "b"], ["Γ", "γ", "gamma", "g", "g as in go; ng before γ, κ, ξ, χ"],
  ["Δ", "δ", "delta", "d", "d"], ["Ε", "ε", "epsilon", "e", "short e as in met"], ["Ζ", "ζ", "zeta", "z", "z, or dz"],
  ["Η", "η", "eta", "ē", "long e, as in they"], ["Θ", "θ", "theta", "th", "th as in thin"], ["Ι", "ι", "iota", "i", "i as in machine or in it"],
  ["Κ", "κ", "kappa", "k", "k"], ["Λ", "λ", "lambda", "l", "l"], ["Μ", "μ", "mu", "m", "m"], ["Ν", "ν", "nu", "n", "n"],
  ["Ξ", "ξ", "xi", "x", "ks as in box"], ["Ο", "ο", "omicron", "o", "short o as in not"], ["Π", "π", "pi", "p", "p"],
  ["Ρ", "ρ", "rho", "r", "r; rh at the start of a word"], ["Σ", "σ ς", "sigma", "s", "s; written ς at the end of a word"],
  ["Τ", "τ", "tau", "t", "t"], ["Υ", "υ", "upsilon", "u", "French u or German ü; often written y in English words"],
  ["Φ", "φ", "phi", "ph", "f"], ["Χ", "χ", "chi", "ch", "ch as in Scottish loch"], ["Ψ", "ψ", "psi", "ps", "ps as in lips"],
  ["Ω", "ω", "omega", "ō", "long o as in tone"]
];
/* [letter (final form), name, transliteration, sound] */
var HEBREW = [
  ["א", "aleph", "'", "a glottal stop, or silent"], ["ב", "bet", "b, v", "b; v without the dot (dagesh)"], ["ג", "gimel", "g", "g as in go"],
  ["ד", "dalet", "d", "d"], ["ה", "he", "h", "h; often silent at the end of a word"], ["ו", "vav", "v", "v; also the vowels o and u"],
  ["ז", "zayin", "z", "z"], ["ח", "chet", "ch", "a throaty h, as in Scottish loch"], ["ט", "tet", "t", "t"],
  ["י", "yod", "y", "y; also the vowel i"], ["כ ך", "kaf", "k, kh", "k; kh without the dot"], ["ל", "lamed", "l", "l"],
  ["מ ם", "mem", "m", "m"], ["נ ן", "nun", "n", "n"], ["ס", "samekh", "s", "s"], ["ע", "ayin", "'", "a sound from the throat, or silent"],
  ["פ ף", "pe", "p, ph", "p; f without the dot"], ["צ ץ", "tsade", "ts", "ts as in cats"], ["ק", "qof", "q", "k, further back"],
  ["ר", "resh", "r", "r"], ["שׁ שׂ", "shin, sin", "sh, s", "sh with the dot on the right; s with the dot on the left"], ["ת", "tav", "t", "t"]
];
/* [letters, where, sound, example] */
var LATIN = [
  ["a", "", "a as in father", "pater"], ["e", "", "e as in met, or as in they", "Deus"], ["i", "", "i as in machine", "in"],
  ["o", "", "o as in for", "Dominus"], ["u", "", "u as in rule", "unus"], ["ae, æ, oe, œ", "", "like e", "cælum, cœna"],
  ["c", "before e, i, y, ae, oe", "ch as in church", "cæli"], ["c", "elsewhere", "k", "credo"],
  ["cc", "before e, i", "tch", "ecce"], ["ch", "", "k", "Christus"],
  ["g", "before e, i, y, ae, oe", "g as in gem", "genuit"], ["g", "elsewhere", "g as in go", "gratia"],
  ["gn", "", "ny as in canyon", "agnus, regnum"], ["h", "", "silent; k in mihi and nihil", "hodie"],
  ["j", "", "y as in yes", "Jesus, ejus"], ["qu", "", "kw", "qui"], ["sc", "before e, i", "sh", "descendit"],
  ["ti", "before a vowel, not after s, t or x", "tsee", "gratia"], ["th", "", "t", "thronus"], ["ph", "", "f", "propheta"],
  ["xc", "before e, i", "ksh", "excelsis"], ["z", "", "dz", "zelus"]
];
/* [letter, name, transliteration, sound] */
var SYRIAC = [
  ["ܐ", "olaph (alaph)", "'", "a glottal stop, or silent; carries a first vowel"], ["ܒ", "beth", "b, v", "b; v after a vowel (soft)"],
  ["ܓ", "gomal (gamal)", "g, gh", "g as in go; a throaty gh when soft"], ["ܕ", "dolath (dalath)", "d, dh", "d; th as in this when soft; the dot under it tells it from resh"],
  ["ܗ", "he", "h", "h"], ["ܘ", "waw", "w", "w; also the vowels o and u"], ["ܙ", "zain", "z", "z"],
  ["ܚ", "heth", "ḥ", "a throaty h, as in Scottish loch"], ["ܛ", "teth", "ṭ", "an emphatic t"], ["ܝ", "yudh", "y", "y; also the vowels i and e"],
  ["ܟ", "kaph", "k, kh", "k; kh as in loch when soft"], ["ܠ", "lomadh (lamadh)", "l", "l"], ["ܡ", "mim", "m", "m"], ["ܢ", "nun", "n", "n"],
  ["ܣ", "semkath", "s", "s"], ["ܥ", "e (ayin)", "ʿ", "a sound from the throat, or silent"], ["ܦ", "pe", "p, f", "p; f when soft"],
  ["ܨ", "sodhe (sadhe)", "ṣ", "an emphatic s"], ["ܩ", "qoph", "q", "k, further back"], ["ܪ", "rish (resh)", "r", "r; the dot over it tells it from dolath"],
  ["ܫ", "shin", "sh", "sh"], ["ܬ", "taw", "t, th", "t; th as in thin when soft"]
];
var L = {
  g: {name: "Greek", h: "The Greek of the New Testament", lang: "grc", dir: "ltr", read: ["JOH", 1, "John 1"],
    note: "Breathings: a rough breathing (ʽ) over a first vowel adds h, as in ὁ (ho), “the”; a smooth breathing (ʼ) adds nothing. The three accents mark the stressed syllable. Iota is sometimes written small under a vowel (ᾳ ῃ ῳ) and is not pronounced."},
  h: {name: "Hebrew", h: "The Hebrew of the Old Testament", lang: "hbo", dir: "rtl", read: ["GEN", 1, "Genesis 1"],
    note: "Hebrew is read from right to left. The alphabet has only consonants: the vowels are dots and dashes written under, over or beside them (added by the Masoretes, from about AD 600 to 1000). Five letters have a different form at the end of a word, shown second."},
  l: {name: "Latin", h: "The Latin of the Vulgate", lang: "la", dir: "ltr", read: ["MAT", 6, "the Lord’s Prayer"],
    note: "This is the pronunciation used in church, the Roman or Italian one, as in chant and the older liturgy. Schools that teach classical Latin pronounce some letters differently: c and g always hard, v as w, ae as in aisle. The Vulgate in this app writes j and v for the consonants, and æ and œ for the diphthongs."},
  s: {name: "Syriac", h: "The Syriac of the Peshitta", lang: "syc", dir: "rtl", read: ["MAT", 6, "the Lord’s Prayer"],
    note: "Syriac, the Aramaic of Edessa, is read from right to left, and most letters join the next one. Like Hebrew it writes only consonants: vowels are marks added above or below, in two systems, East Syriac (dots) and West Syriac (small Greek letters), and most texts leave them out. Six letters, b g d k p t, have a hard and a soft sound: soft after a vowel. Two dots over a word (seyame) mark a plural. There are three scripts for the same letters: Estrangela, the oldest, Serto (West) and Madnhaya (East); this page shows them in whichever Syriac font your device has. Pronunciation follows the usual teaching in Western schools; the Syriac churches have their own East and West traditions."}
};
var cur = "g", VOC = {}, DATA = {}, WAIT = {};
function data(file, cb){
  if(DATA[file]) return cb(DATA[file]); (WAIT[file] = WAIT[file] || []).push(cb); if(WAIT[file].length > 1) return;
  function done(d){ DATA[file] = d; var w = WAIT[file]; WAIT[file] = []; w.forEach(function(f){ f(d); }); }
  window["__" + file.toUpperCase()] = done;
  var s = document.createElement("script"); s.src = "bible/" + file + ".js"; s.async = true;
  s.onerror = function(){ var w = WAIT[file]; WAIT[file] = []; w.forEach(function(f){ f(); }); }; document.head.appendChild(s);
}
function latin(cb){ data("latin", cb); }
function alpha(k){
  if(k === "l") return '<table class="data pr-ab"><caption class="vh">Latin pronunciation</caption><thead><tr><th scope="col">Letters</th><th scope="col">Where</th><th scope="col">Sound</th><th scope="col">Example</th></tr></thead><tbody>' +
    LATIN.map(function(x){ return '<tr><td lang="la" class="pr-l">' + esc(x[0]) + '</td><td>' + esc(x[1] || "always") + '</td><td>' + esc(x[2]) + '</td><td lang="la">' + esc(x[3]) + '</td></tr>'; }).join("") + '</tbody></table>';
  if(k === "g") return '<table class="data pr-ab"><caption class="vh">The Greek alphabet</caption><thead><tr><th scope="col">Letter</th><th scope="col">Name</th><th scope="col">Written</th><th scope="col">Sound</th></tr></thead><tbody>' +
    GREEK.map(function(x){ return '<tr><td lang="grc" class="pr-l">' + esc(x[0] + " " + x[1]) + '</td><td>' + esc(x[2]) + '</td><td>' + esc(x[3]) + '</td><td>' + esc(x[4]) + '</td></tr>'; }).join("") + '</tbody></table>';
  if(k === "s") return '<table class="data pr-ab"><caption class="vh">The Syriac alphabet</caption><thead><tr><th scope="col">Letter</th><th scope="col">Name</th><th scope="col">Written</th><th scope="col">Sound</th></tr></thead><tbody>' +
    SYRIAC.map(function(x){ return '<tr><td lang="syc" dir="rtl" class="pr-l">' + esc(x[0]) + '</td><td>' + esc(x[1]) + '</td><td>' + esc(x[2]) + '</td><td>' + esc(x[3]) + '</td></tr>'; }).join("") + '</tbody></table>';
  return '<table class="data pr-ab"><caption class="vh">The Hebrew alphabet</caption><thead><tr><th scope="col">Letter</th><th scope="col">Name</th><th scope="col">Written</th><th scope="col">Sound</th></tr></thead><tbody>' +
    HEBREW.map(function(x){ return '<tr><td lang="hbo" dir="rtl" class="pr-l">' + esc(x[0]) + '</td><td>' + esc(x[1]) + '</td><td>' + esc(x[2]) + '</td><td>' + esc(x[3]) + '</td></tr>'; }).join("") + '</tbody></table>';
}
function render(){
  var x = L[cur];
  mount.innerHTML = '<div class="st-view" role="radiogroup" aria-label="Language">' + ["g", "h", "l", "s"].map(function(k){ return '<button type="button" role="radio" data-prl="' + k + '" aria-checked="' + (k === cur) + '">' + esc(L[k].name) + '</button>'; }).join("") + '</div>' +
    '<section class="hb-sec" aria-labelledby="prA"><h3 id="prA">' + (cur === "l" ? "Pronunciation" : "The alphabet") + '</h3>' + alpha(cur) + '<p class="hb-note">' + esc(x.note) + '</p></section>' +
    (cur === "s" ?
      '<section class="hb-sec" aria-labelledby="prR"><h3 id="prR">Read a first text</h3><p>The Lord’s Prayer (Matthew 6:9–13) in the Peshitta, word by word: each word as written, how to say it in English letters, its dictionary form, and the King James Version after each verse. Syllables are split with hyphens; an apostrophe joins the little words d-, w- and l- to the next word, or stands for the catch in the throat of ʿe (ܥ). Say “kh” as in Scottish loch, “th” as in thin, and “dh” as in this.</p><div id="prAud"></div><div id="prPray"><p class="st-load">Loading the prayer…</p></div></section>' +
      '<section class="hb-sec" aria-labelledby="prV"><h3 id="prV">The 50 most frequent words</h3><div id="prVoc"><p class="st-load">Loading the words…</p></div></section>' +
      '<p class="vs-cite">Words counted in the Peshitta New Testament by their dictionary form (lexeme), from the SEDRA database of George A. Kiraz and James W. Bennett, in the ETCBC/syrnt edition (MIT licence); the Peshitta text is in the public domain. The data has no English meanings, so each word is shown in the shortest verse that holds it, with the KJV beside it; the Peshitta and the KJV divide a few verses differently. How to say the words is the West Syriac pronunciation. For the prayer it follows Gareth Hughes’s transliteration on Wikimedia Commons (CC BY-SA); the three words marked * differ in his text, and are given by the same rules from the vowel-pointed text that comes with the East Syriac recording (CC BY 3.0). The four words before the prayer are in neither, so they have none. For the word list it follows Wiktionary (CC BY-SA): its West Syriac form where it gives one, otherwise its transliteration with the long a (ā) said o, the West Syriac way; a word Wiktionary does not give, or gives only for another word written the same, has none.</p>' :
    cur === "l" ?
      '<section class="hb-sec" aria-labelledby="prR"><h3 id="prR">Read a first text</h3><p>Open the Lord’s Prayer (Matthew 6:9–13) in the Vulgate, with the Douay-Rheims, the English translation made from it, beside it.</p><p><button type="button" class="btn-sm pri" data-prread="1">Read the Lord’s Prayer in Latin</button></p></section>' +
      '<section class="hb-sec" aria-labelledby="prV"><h3 id="prV">The 50 most frequent words</h3><div id="prVoc"><p class="st-load">Loading the words…</p></div></section>' +
      '<p class="vs-cite">Word forms counted in the Clementine Vulgate in this app; each verse is shown in the Vulgate and the Douay-Rheims. The app has no Latin dictionary, so the list gives the forms as written, without meanings: the verse beside each shows it at work.</p>' :
      '<section class="hb-sec" aria-labelledby="prR"><h3 id="prR">Read a first chapter</h3><p>Open ' + esc(x.read[2]) + ' word by word: each word with its transliteration and meaning, and the English beneath. Tap a word for its full lexicon entry.</p><p><button type="button" class="btn-sm pri" data-prread="1">Read ' + esc(x.read[2]) + ' word by word</button></p></section>' +
      '<section class="hb-sec" aria-labelledby="prV"><h3 id="prV">The 50 most frequent words</h3><div id="prVoc"><p class="st-load">Counting the words…</p></div></section>' +
      '<p class="vs-cite">Word counts from the concordance and glosses from the lexicon in this app: STEPBible.org (Tyndale House, Cambridge), CC BY 4.0. Pronunciation as usually taught to students; it differs from modern Greek and modern Israeli Hebrew.</p>');
  vocab(cur);
}
function vocab(k){
  var box = $("#prVoc", mount);
  function show(V){
    if(!box || cur !== k) return;
    if(!V){ box.innerHTML = '<p class="mm-note">The word list could not be loaded.</p>'; return; }
    var total = 0; V.forEach(function(v){ total += v[4]; });
    box.innerHTML = '<ol class="pr-voc">' + V.map(function(v){ return '<li><b lang="' + L[k].lang + '"' + (k === "h" ? ' dir="rtl"' : "") + '>' + esc(v[1]) + '</b> <i>' + esc(v[2]) + '</i> <span>' + esc(v[3]) + '</span> <small>' + v[4].toLocaleString() + ' times</small></li>'; }).join("") + '</ol>' +
      '<p class="hb-note">Together these ' + V.length + ' words occur ' + total.toLocaleString() + ' times in the ' + (k === "g" ? "New Testament" : "Hebrew Bible") + ', counted in the concordance: learning them first makes most of any page familiar.</p>';
  }
  if(k === "s") return data("syriac", function(d){
    var pb = $("#prPray", mount);
    if(!box || cur !== "s") return;
    if(!d){ box.innerHTML = '<p class="mm-note">The word list could not be loaded.</p>'; if(pb) pb.innerHTML = ""; return; }
    if(pb) pb.innerHTML = d.prayer.map(function(v){
      return '<div class="pr-pv"><p class="pr-ws" lang="syc" dir="rtl">' + v[1].map(function(w){ return '<span><b>' + esc(w[0]) + '</b>' + (w[3] ? '<i class="pr-say" lang="en" dir="ltr" title="' + esc(w[2]) + '">' + esc(w[3]) + (w[4] ? '*' : "") + '</i>' : '<i class="pr-say pr-none" lang="en" dir="ltr">–</i>') + '<small>' + esc(w[1]) + '</small></span>'; }).join(" ") + '</p><p class="pr-en"><button type="button" class="sref" data-sref="MAT~6~' + v[0] + '">Matthew 6:' + v[0] + '</button> ' + esc(v[2]) + '</p></div>'; }).join("");
    var ab = $("#prAud", mount);
    if(ab) ab.innerHTML = (d.audio || []).map(function(a){ return '<figure class="pr-aud"><figcaption>' + esc(a.how) + ' <small>(' + esc(a.who) + ', ' + esc(a.licence) + ', from Wikimedia Commons)</small></figcaption><audio controls preload="none">' + a.src.map(function(f){ return '<source src="bible/audio/' + esc(f) + '" type="audio/' + (/\.ogg$/.test(f) ? "ogg" : "mpeg") + '">'; }).join("") + '</audio></figure>'; }).join("");
    var n = 0; d.words.forEach(function(w){ n += w[1]; });
    box.innerHTML = '<ol class="pr-voc pr-lat">' + d.words.map(function(w){
      var v = w[3].split(" ").map(function(f){ return f === w[2] ? '<mark>' + esc(f) + '</mark>' : esc(f); }).join(" ");
      return '<li><b lang="syc" dir="rtl">' + esc(w[0]) + '</b>' + (w[8] ? ' <i class="pr-say" title="' + esc(w[7]) + '">say ' + esc(w[8]) + '</i>' : "") + ' <small>' + w[1].toLocaleString() + ' times' + (w[2] !== w[0] ? '; here written <span lang="syc">' + esc(w[2]) + '</span>' : "") + '</small><span class="pr-ex"><span lang="syc" dir="rtl">' + v + '</span> <span>' + esc(w[5]) + '</span> <button type="button" class="sref" data-sref="' + esc(w[4]) + '">' + esc(w[6]) + '</button></span></li>'; }).join("") + '</ol>' +
      '<p class="hb-note">Together these ' + d.words.length + ' words make up ' + n.toLocaleString() + ' of the ' + d.total.toLocaleString() + ' words of the Peshitta New Testament, more than ' + Math.floor(100 * n / d.total) + ' in every hundred. The little words d- (“of, who, that”), w- (“and”), b- (“in”) and l- (“to”) are written joined to the next word and are not counted on their own.</p>';
  });
  if(k === "l") return latin(function(d){
    if(!box || cur !== "l") return;
    if(!d){ box.innerHTML = '<p class="mm-note">The word list could not be loaded.</p>'; return; }
    var n = 0; d.words.forEach(function(w){ n += w[1]; });
    box.innerHTML = '<ol class="pr-voc pr-lat">' + d.words.map(function(w){
      return '<li><b lang="la">' + esc(w[0]) + '</b> <small>' + w[1].toLocaleString() + ' times</small><span class="pr-ex"><span lang="la">' + esc(w[3]) + '</span> <span>' + esc(w[4]) + '</span> <button type="button" class="sref" data-sref="' + esc(w[2]) + '">' + esc(w[5]) + '</button></span></li>'; }).join("") + '</ol>' +
      '<p class="hb-note">Together these ' + d.words.length + ' forms make up ' + n.toLocaleString() + ' of the ' + d.total.toLocaleString() + ' words of the Vulgate, more than ' + Math.floor(100 * n / d.total) + ' in every hundred.</p>';
  });
  if(VOC[k]) return show(VOC[k]);
  if(!window.HCCBible || !HCCBible.vocab) return show(null);
  HCCBible.vocab(k, 50, function(V){ VOC[k] = V; show(V); });
}
mount.addEventListener("click", function(e){
  var b = e.target.closest("[data-prl]"); if(b){ cur = b.dataset.prl; render(); var f = $('[data-prl="' + cur + '"]', mount); if(f) f.focus(); return; }
  if(e.target.closest("[data-prread]") && cur === "l"){
    try{ var s = JSON.parse(localStorage.getItem("hcc.bible") || "{}"); s.cmp = "dra"; if(s.cmp3 === "dra" || s.cmp3 === "vul") s.cmp3 = ""; localStorage.setItem("hcc.bible", JSON.stringify(s)); }catch(x){}
    try{ dispatchEvent(new Event("hcc:bible-state")); }catch(x){}
    location.hash = "bible~vul~MAT~6~9"; return;
  }
  if(e.target.closest("[data-prread]") && window.HCCBible && HCCBible.words){ var r = L[cur].read; HCCBible.words(r[0], r[1]); }
});
function route(){ if(location.hash === "#ref-primer" && !mount.innerHTML) render(); }
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 90);
})();
