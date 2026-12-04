// Evening Prayer (src/js/office.js): the collect of the day and the lectionary entry for sample dates in 2026–2028,
// checked by hand against the Prayer Book's rules (the Sunday's collect for the week after it; Propers by the Sunday
// closest to the date; holy days, with Sundays and the feasts of our Lord first), and every day of 2026–2030 resolving.
const test = require('node:test'), assert = require('node:assert');
const fs = require('fs'), path = require('path');
const O = require('../../src/js/office.js');
const unwrap = f => { const s = fs.readFileSync(path.join(__dirname, '../../site/bible', f), 'utf8'); return JSON.parse(s.slice(s.indexOf('(') + 1, s.lastIndexOf(')'))); };
const LECT = unwrap('lect.js'), OFF = unwrap('office.js'), C = OFF.collects;
const D = s => { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); };
const title = s => O.collectFor(D(s), C).title;

test('collect of the day for sample dates', () => {
  const cases = [
    ['2026-11-29', /^First Sunday of Advent$/], ['2026-12-02', /^First Sunday of Advent$/], ['2026-12-24', /^Fourth Sunday of Advent$/],
    ['2026-12-25', /^The Nativity of Our Lord/], ['2026-12-27', /^First Sunday after Christmas Day$/], ['2026-12-30', /^First Sunday after Christmas Day$/],
    ['2027-01-01', /^The Holy Name/], ['2027-01-03', /^Second Sunday after Christmas Day$/], ['2027-01-06', /^The Epiphany/],
    ['2027-01-10', /^First Sunday after the Epiphany/], ['2027-01-13', /^First Sunday after the Epiphany/], ['2027-02-07', /^Last Sunday after the Epiphany$/],
    ['2027-02-10', /^Ash Wednesday$/], ['2027-02-14', /^First Sunday in Lent$/], ['2027-03-21', /^Sunday of the Passion/],
    ['2027-03-25', /^Maundy Thursday$/], ['2027-03-26', /^Good Friday$/], ['2027-03-28', /^Easter Day$/], ['2027-03-30', /^Tuesday in Easter Week$/],
    ['2027-04-04', /^Second Sunday of Easter$/], ['2027-05-06', /^Ascension Day$/], ['2027-05-08', /^Ascension Day$/], ['2027-05-09', /^Seventh Sunday of Easter/],
    ['2027-05-16', /^The Day of Pentecost/], ['2027-05-23', /^First Sunday after Pentecost/], ['2027-06-13', /^Proper 6 /], ['2027-06-16', /^Proper 6 /],
    ['2027-11-21', /^Proper 29 /], ['2027-11-30', /^Saint Andrew/], ['2026-11-01', /^Proper 26 /], ['2028-08-06', /^The Transfiguration/], ['2028-06-13', /^Proper 5 /]
  ];
  for (const [d, re] of cases) assert.match(title(d), re, d);
});

test('holy days: moved out of Holy Week, noted on Sundays', () => {
  assert.match(O.collectFor(D('2027-03-25'), C).moved, /^The Annunciation/);
  assert.match(O.collectFor(D('2026-11-01'), C).also, /^All Saints/);
  assert.strictEqual(D('2028-08-06').getDay(), 0);   // the Transfiguration on a Sunday still takes its own collect
});

test('Year One and Year Two', () => {
  assert.strictEqual(O.lookup(D('2026-11-29'), LECT).yr, 'Year One');    // Advent before an odd year
  assert.strictEqual(O.lookup(D('2026-11-28'), LECT).yr, 'Year Two');
  const o = O.lookup(D('2026-11-29'), LECT);
  assert.strictEqual(o.hit.title, 'The First Sunday of Advent');
  assert.deepStrictEqual(o.hit.psalms.evening, ['111', '112', '113']);
});

test('the second collect and the seasons', () => {
  assert.strictEqual(O.weekdayCollect(D('2027-03-26')), 'Fridays');
  assert.strictEqual(O.weekdayCollect(D('2027-03-28')), 'Sundays');
  assert.strictEqual(O.weekdayCollect(D('2027-03-27')), 'Saturdays');
  assert.ok(OFF.ep.weekday[O.weekdayCollect(D('2027-03-29'))]);
  assert.strictEqual(O.inLent(D('2027-02-10')), true); assert.strictEqual(O.inLent(D('2027-02-09')), false);
  assert.strictEqual(O.eastertide(D('2027-05-16')), true); assert.strictEqual(O.eastertide(D('2027-05-17')), false);
});

test('every day of 2026–2030 has a collect and readings', () => {
  const missing = [];
  for (let d = D('2026-01-01'); d <= D('2030-12-31'); d.setDate(d.getDate() + 1)) {
    const c = O.collectFor(d, C), o = O.lookup(d, LECT), iso = d.toISOString().slice(0, 10);
    if (!C[c.title] || !C[c.title].length) missing.push(iso + ' collect ' + c.title);
    if (!o.hit && !(c.holy && o.holy)) missing.push(iso + ' readings ' + o.week);
  }
  assert.deepStrictEqual(missing.slice(0, 10), []);
});
