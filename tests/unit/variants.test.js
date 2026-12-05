// Textual-variant notes (roadmap P3-08): run with  node --test tests/unit/
// site/bible/var/nt.js is built by tools/variants.py from STEPBible's TAGNT. These checks pin well-known places where
// the Textus Receptus (behind the KJV) and Nestle-Aland (NA28, behind most modern Bibles) differ, so a rebuild that
// misreads the source fails here.
const test = require("node:test");
const assert = require("node:assert");
const fs = require("fs");
const path = require("path");

let V = null;
global.__VAR = d => { V = d; };
eval(fs.readFileSync(path.join(__dirname, "..", "..", "site/bible/var/nt.js"), "utf8"));
const g = (k, kind) => (V[k] && V[k][kind] || []).map(w => w[0]).join(" ").normalize("NFC");

test("verses missing from NA28 are Textus Receptus only", () => {
  assert.match(g("MAT.17.21", "k"), new RegExp("^" + "Τοῦτο δὲ τὸ γένος".normalize("NFC")));
  assert.match(g("ACT.8.37", "k"), /πιστεύω/);
  assert.match(g("1JO.5.7", "k"), /πατήρ ὁ λόγος/);        // the Johannine Comma
  assert.match(g("MAT.6.13", "k"), /βασιλεία/);              // the doxology of the Lord's Prayer
  assert.ok(!V["MAT.17.21"].n, "nothing NA28-only in Matthew 17:21");
});

test("a different word is given in both editions", () => {
  const s = V["JOH.1.18"].s;
  assert.ok(s && s.length === 1);
  assert.deepStrictEqual([s[0][0], s[0][3]], ["θεὸς", "υἱός"].map(x => x.normalize("NFC")));
});

test("NA28's double-bracketed passages are flagged", () => {
  for (const k of ["MAR.16.9", "MAR.16.20", "JOH.7.53", "JOH.8.11", "LUK.22.43", "LUK.22.44", "LUK.23.34"]) assert.strictEqual(V[k] && V[k].b, 1, k);
  for (const k of ["MAR.16.7", "JOH.8.12", "LUK.22.45", "MAT.17.21"]) assert.ok(!(V[k] && V[k].b), k);
});

test("minor differences (spelling, word order) are left out", () => {
  const n = Object.keys(V).length;
  assert.ok(n > 2500 && n < 4500, "verses: " + n);
  for (const k in V) {
    assert.match(k, /^[1-3A-Z]{3}\.\d+\.\d+$/);
    for (const kind of ["k", "n"]) for (const w of V[k][kind] || []) assert.ok(w.length === 3 && w[0] && w[2] !== undefined, k);
  }
});
