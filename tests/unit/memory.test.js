// Learn by heart (src/js/memory.js): the spaced-repetition schedule (SM-2, simplified) and the first-letters view.
const test = require('node:test'), assert = require('node:assert');
const M = require('../../src/js/memory.js');

test('a new card answered well comes back after 1, then 3 days, then further apart', () => {
  let c = M.grade(null, 4, 100);
  assert.deepStrictEqual([c.n, c.i, c.d], [1, 1, 101]);
  c = M.grade(c, 4, 101); assert.deepStrictEqual([c.n, c.i, c.d], [2, 3, 104]);
  c = M.grade(c, 4, 104); assert.ok(c.i > 3 && c.d === 104 + c.i, 'third interval grows: ' + c.i);
  const easy = M.grade(M.grade(M.grade(null, 5, 0), 5, 1), 5, 5);
  assert.ok(easy.i > c.i, 'easy answers space the card out further');
});

test('a forgotten card starts again tomorrow and gets harder, never below 1.3', () => {
  let c = {n: 5, i: 40, e: 2.5, d: 10};
  c = M.grade(c, 0, 50);
  assert.deepStrictEqual([c.n, c.i, c.d], [0, 1, 51]);
  assert.ok(c.e < 2.5);
  for (let k = 0; k < 20; k++) c = M.grade(c, 0, 50);
  assert.strictEqual(c.e, 1.3);
});

test('due: unseen cards and cards whose day has come', () => {
  assert.ok(M.due(null, 5)); assert.ok(M.due({d: 5}, 5)); assert.ok(!M.due({d: 6}, 5));
});

test('first letters keep punctuation and line breaks', () => {
  assert.strictEqual(M.letters('In the beginning, God created.\nAnd the earth'), 'I t b, G c.\nA t e');
  assert.strictEqual(M.letters('“Blessed are the poor in spirit:'), '“B a t p i s:');
  assert.strictEqual(M.letters('Ἐν ἀρχῇ ἦν ὁ λόγος'), 'Ἐ ἀ ἦ ὁ λ');
});
