// Unit tests for src/js/schema.js: run with  node --test tests/unit/
const test = require("node:test");
const assert = require("node:assert");
const S = require("../../src/js/schema.js");
const fixture = require("../fixtures/study.json");

test("a real study file passes and keeps its items", () => {
  const r = S.studyFile(fixture);
  assert.ok(r.ok);
  assert.strictEqual(r.value.sides.length, fixture.study.sides.length);
  assert.strictEqual(r.value.sides[0].items[0].type, "verse");
  assert.strictEqual(r.value.sides[0].items[1].answers, "c");
});

const bad = {
  "not an object": null,
  "wrong kind": {kind: "backup", study: fixture.study},
  "no sides": {kind: "study", study: {title: "x"}},
  "empty sides": {kind: "study", study: {sides: []}},
  "too many sides": {kind: "study", study: {sides: Array(9).fill({items: []})}},
  "side not an object": {kind: "study", study: {sides: ["x"]}},
  "too many items": {kind: "study", study: {sides: [{items: Array(700).fill({type: "note"})}]}},
};
for (const [name, o] of Object.entries(bad)) {
  test("rejects a study file: " + name, () => assert.strictEqual(S.studyFile(o).ok, false));
}

test("hostile item type becomes a note", () => {
  const r = S.studyFile({kind: "study", study: {sides: [{items: [{type: 'x"><img src=x onerror=alert(1)>', title: "t"}]}]}});
  assert.ok(r.ok);
  assert.strictEqual(r.value.sides[0].items[0].type, "note");
});

test("javascript: link becomes a note, https link stays", () => {
  const r = S.studyFile({kind: "study", study: {sides: [{items: [
    {type: "link", url: "javascript:alert(1)", title: "bad"},
    {type: "link", url: "https://example.org/a", title: "good"}]}]}});
  assert.strictEqual(r.value.sides[0].items[0].type, "note");
  assert.strictEqual(r.value.sides[0].items[1].url, "https://example.org/a");
});

test("bad verse reference becomes a note", () => {
  const r = S.studyFile({kind: "study", study: {sides: [{items: [{type: "verse", b: "<b>", c: 1, v: 1}]}]}});
  assert.strictEqual(r.value.sides[0].items[0].type, "note");
});

test("long strings are capped", () => {
  const r = S.studyFile({kind: "study", study: {title: "x".repeat(5000), sides: [{items: []}]}});
  assert.ok(r.value.title.length <= S.LIMITS.title);
});

const mine = k => k.startsWith("hcc.") || k === "theme" || k === "marks";
test("backup: keeps own string keys only", () => {
  const r = S.backup({app: "church-history", data: {"hcc.notes": "[]", "evil": "x", "hcc.n": 5}, t: {"hcc.notes": 3, "evil": 4}}, mine);
  assert.ok(r.ok);
  assert.deepStrictEqual(Object.keys(r.value.data), ["hcc.notes"]);
  assert.deepStrictEqual(r.value.t, {"hcc.notes": 3});
  assert.strictEqual(r.skipped, 2);
});
test("backup: rejects foreign files", () => {
  assert.strictEqual(S.backup({app: "other", data: {}}, mine).ok, false);
  assert.strictEqual(S.backup({app: "church-history"}, mine).ok, false);
  assert.strictEqual(S.backup("x", mine).ok, false);
});
test("summary counts notes and studies", () => {
  const p = S.summary({"hcc.notes": "[1,2,3]", "hcc.studies": "[{}]", "theme": "\"dark\""});
  assert.deepStrictEqual(p, ["3 notes", "1 studies", "1 settings and other entries"]);
});

test("class notes and discussion questions travel with a shared study, cleaned", () => {
  const f = {kind: "study", study: {...fixture.study, lead: "Read John 1 first.", qs: ["What is the Word?", "", 42, "x".repeat(900)]}};
  const r = S.studyFile(f);
  assert.ok(r.ok);
  assert.strictEqual(r.value.lead, "Read John 1 first.");
  assert.deepStrictEqual(r.value.qs.slice(0, 1), ["What is the Word?"]);
  assert.strictEqual(r.value.qs.length, 2);
  assert.ok(r.value.qs[1].length <= 500);
  const plain = S.studyFile(fixture);
  assert.ok(!("lead" in plain.value) && !("qs" in plain.value));
});

test("the newer kinds of evidence keep their own fields and lose anything else", () => {
  const r = S.studyFile({kind: "study", study: {sides: [{items: [
    {type: "council", council: 'nic1"><x', title: "Canon 6", quote: "q", evil: 1},
    {type: "teach", topic: "authority", trad: "catholic", tradName: "Catholic", title: "Scripture and tradition", text: "t", quote: "q", src: "s"},
    {type: "prayer", pid: "our-father", title: "The Lord’s Prayer"},
    {type: "text", ft: "1clem~5", work: "1 Clem. 5", quote: "q"}]}]}});
  assert.ok(r.ok);
  const [c, t, p, x] = r.value.sides[0].items;
  assert.strictEqual(c.council, "nic1x"); assert.strictEqual(c.evil, undefined);
  assert.strictEqual(t.trad, "catholic"); assert.strictEqual(t.text, "t");
  assert.strictEqual(p.pid, "our-father");
  assert.strictEqual(x.ft, "1clem~5");
});
