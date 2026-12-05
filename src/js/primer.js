/* Greek and Hebrew primers (roadmap P4-01), at #ref-primer in the Library.
   For each language: the alphabet, with each letter's name, the transliteration the app's word-by-word data uses and
   the sound it stands for in the usual classroom pronunciation; the words that occur most often, counted from the
   app's own concordance with the lexicon's gloss (HCCBible.vocab); and a first chapter to open in the Words mode.
   The alphabets are standard reference facts; the vocabulary and glosses come from the STEPBible data (CC BY 4.0). */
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
var L = {
  g: {name: "Greek", h: "The Greek of the New Testament", lang: "grc", dir: "ltr", read: ["JOH", 1, "John 1"],
    note: "Breathings: a rough breathing (ʽ) over a first vowel adds h, as in ὁ (ho), “the”; a smooth breathing (ʼ) adds nothing. The three accents mark the stressed syllable. Iota is sometimes written small under a vowel (ᾳ ῃ ῳ) and is not pronounced."},
  h: {name: "Hebrew", h: "The Hebrew of the Old Testament", lang: "hbo", dir: "rtl", read: ["GEN", 1, "Genesis 1"],
    note: "Hebrew is read from right to left. The alphabet has only consonants: the vowels are dots and dashes written under, over or beside them (added by the Masoretes, from about AD 600 to 1000). Five letters have a different form at the end of a word, shown second."}
};
var cur = "g", VOC = {};
function alpha(k){
  if(k === "g") return '<table class="data pr-ab"><caption class="vh">The Greek alphabet</caption><thead><tr><th scope="col">Letter</th><th scope="col">Name</th><th scope="col">Written</th><th scope="col">Sound</th></tr></thead><tbody>' +
    GREEK.map(function(x){ return '<tr><td lang="grc" class="pr-l">' + esc(x[0] + " " + x[1]) + '</td><td>' + esc(x[2]) + '</td><td>' + esc(x[3]) + '</td><td>' + esc(x[4]) + '</td></tr>'; }).join("") + '</tbody></table>';
  return '<table class="data pr-ab"><caption class="vh">The Hebrew alphabet</caption><thead><tr><th scope="col">Letter</th><th scope="col">Name</th><th scope="col">Written</th><th scope="col">Sound</th></tr></thead><tbody>' +
    HEBREW.map(function(x){ return '<tr><td lang="hbo" dir="rtl" class="pr-l">' + esc(x[0]) + '</td><td>' + esc(x[1]) + '</td><td>' + esc(x[2]) + '</td><td>' + esc(x[3]) + '</td></tr>'; }).join("") + '</tbody></table>';
}
function render(){
  var x = L[cur];
  mount.innerHTML = '<div class="st-view" role="radiogroup" aria-label="Language">' + ["g", "h"].map(function(k){ return '<button type="button" role="radio" data-prl="' + k + '" aria-checked="' + (k === cur) + '">' + esc(L[k].name) + '</button>'; }).join("") + '</div>' +
    '<section class="hb-sec" aria-labelledby="prA"><h3 id="prA">The alphabet</h3>' + alpha(cur) + '<p class="hb-note">' + esc(x.note) + '</p></section>' +
    '<section class="hb-sec" aria-labelledby="prR"><h3 id="prR">Read a first chapter</h3><p>Open ' + esc(x.read[2]) + ' word by word: each word with its transliteration and meaning, and the English beneath. Tap a word for its full lexicon entry.</p><p><button type="button" class="btn-sm pri" data-prread="1">Read ' + esc(x.read[2]) + ' word by word</button></p></section>' +
    '<section class="hb-sec" aria-labelledby="prV"><h3 id="prV">The 50 most frequent words</h3><div id="prVoc"><p class="st-load">Counting the words…</p></div></section>' +
    '<p class="vs-cite">Word counts from the concordance and glosses from the lexicon in this app: STEPBible.org (Tyndale House, Cambridge), CC BY 4.0. Pronunciation as usually taught to students; it differs from modern Greek and modern Israeli Hebrew.</p>';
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
  if(VOC[k]) return show(VOC[k]);
  if(!window.HCCBible || !HCCBible.vocab) return show(null);
  HCCBible.vocab(k, 50, function(V){ VOC[k] = V; show(V); });
}
mount.addEventListener("click", function(e){
  var b = e.target.closest("[data-prl]"); if(b){ cur = b.dataset.prl; render(); var f = $('[data-prl="' + cur + '"]', mount); if(f) f.focus(); return; }
  if(e.target.closest("[data-prread]") && window.HCCBible && HCCBible.words){ var r = L[cur].read; HCCBible.words(r[0], r[1]); }
});
function route(){ if(location.hash === "#ref-primer" && !mount.innerHTML) render(); }
addEventListener("hashchange", function(){ setTimeout(route, 30); }); setTimeout(route, 90);
})();
