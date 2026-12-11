// Unit tests for src/js/util.js: run with  node --test tests/unit/
const test = require("node:test");
const assert = require("node:assert");
const U = require("../../src/js/util.js");

test("first sync keeps the study folders of both devices", () => {
  const a = JSON.stringify({v: 1, list: [{id: "s1", title: "A", folder: "fa"}], folders: [{id: "fa", name: "Mine"}]});
  const b = JSON.stringify({v: 1, list: [{id: "s2", title: "B", folder: "fb"}], folders: [{id: "fb", name: "Theirs"}]});
  const m = JSON.parse(U.combineJSON(a, b));
  assert.deepStrictEqual(m.folders.map(f => f.id).sort(), ["fa", "fb"]);
  assert.deepStrictEqual(m.list.map(s => s.id).sort(), ["s1", "s2"]);
});

test("the same id on both sides: the other copy wins, once", () => {
  const m = JSON.parse(U.combineJSON(JSON.stringify([{id: 1, t: "old"}, {id: 2}]), JSON.stringify([{id: 1, t: "new"}])));
  assert.deepStrictEqual(m, [{id: 1, t: "new"}, {id: 2}]);
});

test("plain lists are joined without duplicates; other values: the other copy wins", () => {
  assert.deepStrictEqual(JSON.parse(U.combineJSON('["a","b"]', '["b","c"]')), ["b", "c", "a"]);
  assert.strictEqual(U.combineJSON('"x"', '"y"'), '"y"');
  assert.strictEqual(U.combineJSON("not json", '"y"'), '"y"');
});

test("zip and unzip round trip, names in UTF-8, filter by name", async () => {
  const z = U.zip([["Église/a.study.json", '{"x":1}'], ["b.txt", new Uint8Array([1, 2, 3])]]);
  assert.ok(U.isZip(z));
  const l = await U.unzip(z, n => /\.json$/.test(n));
  assert.deepStrictEqual(l, [{name: "Église/a.study.json", text: '{"x":1}'}]);
});

test("unzip skips an entry larger than the limit", async () => {
  const l = await U.unzip(U.zip([["big.json", "x".repeat(2000)], ["ok.json", "{}"]]), null, {max: 1000});
  assert.deepStrictEqual(l.map(x => x.name), ["ok.json"]);
});

test("slug, escaping and placeholders", () => {
  assert.strictEqual(U.slug("Église & État!", "x"), "eglise-etat");
  assert.strictEqual(U.slug("", "study"), "study");
  assert.strictEqual(U.esc('<a href="x">&'), "&lt;a href=&quot;x&quot;&gt;&amp;");
  assert.strictEqual(U.esc(null), "");
  assert.strictEqual(U.esc(0), "0");
  assert.strictEqual(U.t("{n} studies", {n: 3}), "3 studies");
});
