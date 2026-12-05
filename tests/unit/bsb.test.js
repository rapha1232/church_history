// The Berean Standard Bible edition (roadmap P1-01): run with  node --test tests/unit/
// The text must be the BSB unchanged. tests/fixtures/bsb_oracle.json holds 100 random verses as served by an
// independent copy (the HelloAO Free Use Bible API, bible.helloao.org/api/BSB); each must match the shipped text.
// That copy splits verses into segments, which moves some spaces (around dashes, inside "1,700"), so the
// comparison ignores whitespace: every letter and mark must be the same.
const test = require("node:test");
const assert = require("node:assert");
const fs = require("fs");
const path = require("path");
const root = path.join(__dirname, "..", "..");

const D = {};
for (const f of ["ot1", "ot2", "nt"]) {
  const s = fs.readFileSync(path.join(root, "site/bible/bsb", f + ".js"), "utf8");
  for (const m of s.matchAll(/__BIB\("bsb","(\w+)",(.*?)\);\n/g)) D[m[1]] = new Map(JSON.parse(m[2]));
}
const man = JSON.parse(fs.readFileSync(path.join(root, "src/data/BIBMAN.json"), "utf8"));
const ed = man.eds.find(e => e.id === "bsb");

test("the edition is in the manifest with all 66 books and its credit", () => {
  assert.ok(ed);
  assert.strictEqual(ed.books.length, 66);
  assert.ok(/Berean Standard Bible/.test(man.src.bsb));
  for (const b of ed.books) assert.strictEqual(D[b[0]].size, b[3], b[0]);
});

test("every verse of the source is present: 31,086, with the 16 the BSB leaves out", () => {
  let n = 0;
  for (const b in D) for (const vs of D[b].values()) n += vs.length;
  assert.strictEqual(n, 31086);
  const has = (b, c, v) => D[b].get(c).some(x => x[0] === v);
  assert.ok(!has("MAT", 17, 21) && !has("ACT", 8, 37) && !has("JOH", 5, 4));
  assert.ok(has("MAT", 17, 22) && has("MAR", 16, 9) && has("JOH", 7, 53));
});

test("100 random verses match an independent copy of the BSB", () => {
  const rows = require("../fixtures/bsb_oracle.json");
  assert.strictEqual(rows.length, 100);
  const ws = s => s.replace(/\s+/g, "");
  for (const [b, c, v, t] of rows) {
    const mine = (D[b].get(c).find(x => x[0] === v) || [])[1];
    assert.strictEqual(ws(mine || ""), ws(t), b + " " + c + ":" + v);
  }
});
