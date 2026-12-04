// The church year (src/js/church-year.js): Easter, Pascha, Advent and the great fasts for 2026–2030 against published
// calendars (the Church Calendar API for the Western dates; Orthodox and Coptic Church calendars for the Eastern ones).
const test = require('node:test'), assert = require('node:assert');
const CY = require('../../src/js/church-year.js');
const iso = d => d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
const D = s => { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); };

test('Western Easter 2026–2030', () => {
  assert.deepStrictEqual([2026, 2027, 2028, 2029, 2030].map(y => iso(CY.westernEaster(y))), ['2026-04-05', '2027-03-28', '2028-04-16', '2029-04-01', '2030-04-21']);
});
test('Orthodox Pascha 2026–2030', () => {
  assert.deepStrictEqual([2026, 2027, 2028, 2029, 2030].map(y => iso(CY.orthodoxEaster(y))), ['2026-04-12', '2027-05-02', '2028-04-16', '2029-04-08', '2030-04-28']);
});
test('Advent Sunday 2026–2030', () => {
  assert.deepStrictEqual([2026, 2027, 2028, 2029, 2030].map(y => iso(CY.adventSunday(y))), ['2026-11-29', '2027-11-28', '2028-12-03', '2029-12-02', '2030-12-01']);
});
test('Ash Wednesday and Lent (Catholic)', () => {
  for (const [ash, before] of [['2026-02-18', '2026-02-17'], ['2027-02-10', '2027-02-09'], ['2028-03-01', '2028-02-29'], ['2029-02-14', '2029-02-13'], ['2030-03-06', '2030-03-05']]) {
    const o = CY.on(D(ash), 'catholic');
    assert.strictEqual(o.season, 'Lent', ash); assert.strictEqual(o.fast, 'Fast and abstinence', ash);
    assert.notStrictEqual(CY.on(D(before), 'catholic').season, 'Lent', before);
  }
});
test('Great Lent begins on Clean Monday (Orthodox)', () => {
  for (const cm of ['2026-02-23', '2027-03-15', '2028-02-28', '2029-02-19', '2030-03-11']) {
    assert.strictEqual(CY.on(D(cm), 'orthodox').season, 'Great Lent', cm);
    const sun = D(cm); sun.setDate(sun.getDate() - 1);
    assert.strictEqual(CY.on(sun, 'orthodox').season, 'Cheesefare week', iso(sun));
  }
});
test('Nativity Fast (Orthodox, new calendar) and Advent (Western)', () => {
  assert.strictEqual(CY.on(D('2026-11-15'), 'orthodox').season, 'Nativity Fast');
  assert.strictEqual(CY.on(D('2026-11-14'), 'orthodox').fast === 'Nativity Fast', false);
  assert.strictEqual(CY.on(D('2026-12-24'), 'orthodox').season, 'Nativity Fast');
  assert.strictEqual(CY.on(D('2026-12-25'), 'orthodox').fast, 'Fast-free');
  assert.strictEqual(CY.on(D('2026-11-29'), 'anglican').season, 'Advent');
  assert.strictEqual(CY.on(D('2026-11-28'), 'anglican').season !== 'Advent', true);
});
test('Coptic: 55-day Lent, Jonah, the Holy Fifty Days, Nativity Fast', () => {
  // Pascha 2026-04-12: Lent from 2026-02-16 (55 days before), Nineveh 2026-02-02..04
  assert.strictEqual(CY.on(D('2026-02-16'), 'coptic').season, 'Great Lent');
  assert.strictEqual(CY.on(D('2026-02-15'), 'coptic').season !== 'Great Lent', true);
  assert.strictEqual(CY.on(D('2026-02-02'), 'coptic').season, 'Fast of Nineveh');
  assert.strictEqual(CY.on(D('2026-04-17'), 'coptic').fast, 'No fasting');
  assert.strictEqual(CY.on(D('2026-11-25'), 'coptic').season, 'Nativity Fast');
  assert.strictEqual(CY.on(D('2027-01-06'), 'coptic').season, 'Nativity Fast');
});
test('Oriental churches without rules here are told so', () => {
  const o = CY.on(D('2026-03-10'), 'armenian');
  assert.ok(o.season); assert.strictEqual(o.fast, ''); assert.match(o.note, /not included yet/);
});
test('Wednesday and Friday (Orthodox) outside the fasts; none in Bright Week', () => {
  assert.strictEqual(CY.on(D('2026-09-16'), 'orthodox').fast, 'Wednesday and Friday fast');   // a Wednesday
  assert.strictEqual(CY.on(D('2026-04-15'), 'orthodox').fast, 'Fast-free');                    // Wednesday of Bright Week
});

test('liturgical colour (Western sequence) for 2027', () => {
  const c = s => CY.colour(D(s), 'anglican');
  const want = [['2026-11-29', 'violet'], ['2026-12-24', 'violet'], ['2026-12-25', 'white'], ['2027-01-06', 'white'], ['2027-01-07', 'green'], ['2027-02-10', 'violet'],
    ['2027-03-21', 'red'], ['2027-03-24', 'violet'], ['2027-03-25', 'white'], ['2027-03-26', 'red'], ['2027-03-28', 'white'], ['2027-05-15', 'white'], ['2027-05-16', 'red'], ['2027-05-17', 'green']];
  assert.deepStrictEqual(want.map(([d]) => [d, c(d)]), want);
  assert.strictEqual(CY.colour(D('2027-03-21'), 'maronite'), 'red');
  assert.strictEqual(CY.colour(D('2027-03-21'), 'orthodox'), '');   // no fixed sequence in the East
});
