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

// Morning Prayer and Compline (P1-05): the table of suggested canticles (BCP p. 144, Rite Two numbers), the antiphon
// and the opening sentences of the season, each checked by hand for sample dates
test('Morning Prayer canticles follow the table on page 144', () => {
  const cases = [
    ['2024-12-01', [11, 16]], ['2025-03-09', [14, 16]], ['2025-04-27', [8, 21]], ['2025-07-13', [16, 21]],   // Sundays: Advent, Lent, Easter, other
    ['2025-07-14', [9, 19]], ['2025-07-15', [13, 18]], ['2025-07-16', [11, 16]], ['2025-03-12', [14, 16]],   // Mon, Tue, Wed, Wed in Lent
    ['2025-07-17', [8, 20]], ['2024-12-05', [8, 19]], ['2025-03-13', [8, 19]],                               // Thu, Thu in Advent, Thu in Lent
    ['2025-07-18', [10, 18]], ['2025-03-14', [14, 18]], ['2025-07-19', [12, 19]]                              // Fri, Fri in Lent, Sat
  ];
  for (const [d, want] of cases) assert.deepStrictEqual(O.mpCanticles(D(d), false), want, d);
  assert.deepStrictEqual(O.mpCanticles(D('2025-07-16'), true), [16, 21]);
  for (const n of [8, 9, 10, 11, 12, 13, 14, 16, 18, 19, 20, 21]) assert.ok(OFF.mp.canticles[n] && OFF.mp.canticles[n].text.length > 100, 'canticle ' + n);
});

test('Morning Prayer antiphon and sentences of the season', () => {
  const A = (d, k) => O.mpAntiphon(D(d), k || '');
  assert.strictEqual(A('2024-12-08'), 0); assert.strictEqual(A('2024-12-27'), 1); assert.strictEqual(A('2025-01-05'), 1);
  assert.strictEqual(A('2025-01-08'), 2); assert.strictEqual(A('2025-01-12'), 2); assert.ok(A('2025-01-13') >= 8);   // the Baptism of Christ is 12 Jan 2025
  assert.strictEqual(A('2025-03-05'), 3); assert.strictEqual(A('2025-04-20'), 4); assert.strictEqual(A('2025-05-29'), 5);
  assert.strictEqual(A('2025-06-08'), 6); assert.strictEqual(A('2025-06-15'), 7); assert.strictEqual(A('2025-08-06', 'shown'), 2);
  assert.strictEqual(A('2025-11-30', 'saint'), 12); assert.strictEqual(A('2025-03-25', 'incarnation'), 11);
  assert.match(OFF.mp.antiphons[0][1], /^Our King and Savior/); assert.match(OFF.mp.antiphons[12][1], /glorious in his saints/);
  const S = (d, k) => O.mpSeason(D(d), k || '');
  assert.strictEqual(S('2024-12-01'), 'Advent'); assert.strictEqual(S('2024-12-26'), 'Christmas'); assert.strictEqual(S('2025-02-02'), 'Epiphany');
  assert.strictEqual(S('2025-03-10'), 'Lent'); assert.strictEqual(S('2025-04-16'), 'Holy Week'); assert.strictEqual(S('2025-05-10'), 'Easter Season');
  assert.strictEqual(S('2025-06-15'), 'Trinity Sunday'); assert.strictEqual(S('2025-07-16'), 'At any Time'); assert.strictEqual(S('2025-11-30', 'saint'), 'All Saints and other Major Saints’ Days');
  for (const k of ['Advent', 'Christmas', 'Epiphany', 'Lent', 'Holy Week', 'Easter Season', 'Trinity Sunday', 'All Saints and other Major Saints’ Days', 'At any Time']) assert.ok(OFF.mp.sentences[k] && OFF.mp.sentences[k].length, k);
  assert.strictEqual(O.holyKind(D('2026-11-30'), C), 'saint'); assert.strictEqual(O.holyKind(D('2025-11-30'), C), ''); assert.strictEqual(O.holyKind(D('2025-03-25'), C), 'incarnation'); assert.strictEqual(O.holyKind(D('2025-07-16'), C), '');
});

test('Compline has its psalms, readings and collects', () => {
  const P = OFF.cp;
  assert.deepStrictEqual(P.psalms.map(p => p[0] + ':' + p[2].length), ['4:8', '31:5', '91:16', '134:2']);
  assert.strictEqual(P.readings.length, 4); assert.strictEqual(P.collects.length, 4); assert.strictEqual(P.prayers.length, 2);
  assert.match(P.antiphon, /^Guide us waking/);
});

test('Roman Compline follows the seasons of Bute\'s rubrics', () => {
  const Z = d => O.rcSeason(D(d));
  // 2025: Septuagesima 16 Feb, Easter 20 April, the Saturday after Pentecost 14 June, Advent Sunday 30 November
  assert.strictEqual(Z('2025-01-10').bvm, 'almax'); assert.strictEqual(Z('2025-02-01').bvm, 'almax'); assert.strictEqual(Z('2025-02-02').bvm, 'ave');
  assert.strictEqual(Z('2025-04-16').bvm, 'ave'); assert.strictEqual(Z('2025-04-17').bvm, ''); assert.strictEqual(Z('2025-04-19').bvm, 'regina');
  assert.strictEqual(Z('2025-06-13').bvm, 'regina'); assert.strictEqual(Z('2025-06-14').bvm, 'salve'); assert.strictEqual(Z('2025-11-28').bvm, 'salve');
  assert.strictEqual(Z('2025-11-29').bvm, 'alma'); assert.strictEqual(Z('2025-12-24').bvm, 'almax');
  assert.ok(!Z('2025-02-14').septua); assert.ok(Z('2025-02-15').septua); assert.ok(Z('2025-04-18').septua); assert.ok(!Z('2025-04-19').septua);
  assert.ok(Z('2025-04-19').paschal && !Z('2025-04-19').eastertide); assert.ok(Z('2025-04-26').eastertide); assert.ok(Z('2025-06-13').paschal); assert.ok(!Z('2025-06-14').paschal);
  assert.ok(Z('2025-04-17').holy && Z('2025-04-25').holy && !Z('2025-04-26').holy);
});

test('Terce, Sext and None take the antiphon and Chapter Bute\'s Psalter gives for the day', () => {
  const Z = d => O.lhSeason(D(d)), k = d => { const z = Z(d); return z.ant + '/' + z.cap + (z.resp ? '/resp' : '') + (z.holy ? '/holy' : ''); };
  // 2025: second Sunday after the Epiphany 19 Jan, Septuagesima 16 Feb, Ash Wednesday 5 March, Passion Sunday 6 April,
  // Easter 20 April, Low Sunday 27 April, the third Sunday after Pentecost 29 June, Advent Sunday 30 November
  assert.strictEqual(k('2025-01-12'), '/'); assert.strictEqual(k('2025-01-19'), 'sun/sun'); assert.strictEqual(k('2025-01-20'), 'week/week');
  assert.strictEqual(k('2025-02-16'), '//resp'); assert.strictEqual(k('2025-03-02'), '//resp'); assert.strictEqual(k('2025-03-09'), '/');
  assert.strictEqual(k('2025-03-04'), 'week/week'); assert.strictEqual(k('2025-03-05'), 'lent/lent'); assert.strictEqual(k('2025-04-05'), 'lent/lent');
  assert.strictEqual(k('2025-04-07'), 'passion/passion'); assert.strictEqual(k('2025-04-16'), 'passion/passion');
  assert.strictEqual(k('2025-04-17'), '//holy'); assert.strictEqual(k('2025-04-26'), '//holy');
  assert.strictEqual(k('2025-04-27'), 'pasch/'); assert.strictEqual(k('2025-04-28'), 'pasch/pasch'); assert.strictEqual(k('2025-06-14'), 'pasch/pasch');
  assert.strictEqual(k('2025-06-16'), 'week/week'); assert.strictEqual(k('2025-06-22'), '/'); assert.strictEqual(k('2025-06-29'), 'sun/sun');
  assert.strictEqual(k('2025-11-30'), '/'); assert.strictEqual(k('2025-12-01'), 'advent/advent'); assert.strictEqual(k('2025-12-26'), 'week/week');
  assert.ok(Z('2025-04-28').paschal && !Z('2025-06-15').paschal && Z('2025-02-16').septua && !Z('2025-02-15').septua);
});

test('Prime takes the psalms, antiphon, responsory and Short Lesson of the day', () => {
  const P = d => O.lhPrime(D(d)), keys = d => Object.keys(P(d)).filter(k => P(d)[k] === true && !/^(notsepta|notpaschal)$/.test(k)).sort().join(' ');
  assert.strictEqual(keys('2025-01-19'), 'ant_sun creed l1 ps117 rp_base sun');
  assert.strictEqual(keys('2025-01-20'), 'ant_week l1 mon rp_base week');
  assert.strictEqual(keys('2025-01-25'), 'ant_week l1 rp_base week');
  assert.strictEqual(keys('2025-02-16'), 'ant_proper creed l1 ps92 rp_base septua sun');
  assert.strictEqual(keys('2025-03-07'), 'ant_lent fri l1 rp_base septua week');
  assert.strictEqual(keys('2025-04-11'), 'ant_passion fri l4 rp_base septua week');
  assert.strictEqual(keys('2025-04-28'), 'ant_pasch l5 paschal rp_pasch sun');
  assert.strictEqual(keys('2025-06-01'), 'ant_pasch creed lnone paschal rp_asc sun');
  assert.strictEqual(keys('2025-06-08'), 'ant_pasch lnone paschal rp_pent sun');
  assert.strictEqual(keys('2025-06-15'), 'ant_proper creed lnone ps117 rp_base sun');
  assert.strictEqual(keys('2025-12-03'), 'ant_advent l2 rp_base wed week');
});

test('Roman Vespers take the Chapter, hymn and Magnificat antiphon of the Psalter only in its weeks', () => {
  const Z = d => O.rvSeason(D(d)), on = d => { const z = Z(d); return ['cap', 'hymn', 'mag', 'paschal', 'preces', 'cross', 'crossp', 'candle', 'holy'].filter(k => z[k]).join(' '); };
  // 2025: Easter 20 April, Septuagesima 16 February, Ash Wednesday 5 March, Trinity Sunday 15 June, Corpus Christi 19 June,
  // Advent Sunday 30 November
  assert.strictEqual(on('2025-01-13'), 'cross');                    // the Octave day of the Epiphany: proper
  assert.strictEqual(on('2025-01-19'), 'cap hymn candle');          // Sunday: the Magnificat antiphon is proper
  assert.strictEqual(on('2025-01-20'), 'cap hymn mag cross candle');
  assert.strictEqual(on('2025-02-08'), 'cap hymn mag');             // Saturday: the Sabbath antiphon until Septuagesima
  assert.strictEqual(on('2025-02-15'), 'hymn');                     // first Vespers of Septuagesima: the Chapter is special
  assert.strictEqual(on('2025-02-17'), 'hymn cross');               // a weekday of Septuagesima
  assert.strictEqual(on('2025-03-06'), 'preces cross');             // Lent
  assert.strictEqual(on('2025-04-18'), 'cross holy');               // Good Friday: proper hours
  assert.strictEqual(on('2025-04-28'), 'paschal crossp');
  assert.strictEqual(on('2025-05-28'), 'paschal');                  // after Rogation Tuesday
  assert.strictEqual(on('2025-06-16'), 'cap hymn mag cross');
  assert.strictEqual(on('2025-06-20'), 'cross');                    // in the octave of Corpus Christi
  assert.strictEqual(on('2025-06-30'), 'cap hymn mag cross');
  assert.strictEqual(on('2025-11-29'), '');                         // first Vespers of Advent: proper
  assert.strictEqual(on('2025-12-03'), 'preces');                   // Advent
});

test('Roman Lauds follow the Psalter\'s seasons for Sundays and weekdays', () => {
  const K = ['sunPs', 'ant', 'cap', 'hymn', 'summer', 'v', 'ben', 'lent', 'paschal', 'preces', 'cross', 'crossp', 'holy'];
  const on = d => { const z = O.rlSeason(D(d)); return K.filter(k => z[k]).join(' ') + '/' + z.bvm; };
  // 2025: Easter 20 April, Septuagesima 16 February, Ash Wednesday 5 March, Corpus Christi 19 June, first Sunday of October
  // 5 October, Advent Sunday 30 November
  assert.strictEqual(on('2025-01-12'), 'sunPs/alma');                       // in the Octave of the Epiphany: proper
  assert.strictEqual(on('2025-01-19'), 'sunPs ant cap hymn v/alma');
  assert.strictEqual(on('2025-01-20'), 'ant cap hymn v ben cross/alma');
  assert.strictEqual(on('2025-02-16'), 'sunPs hymn lent/ave');              // Septuagesima: the Psalter's hymn only
  assert.strictEqual(on('2025-03-06'), 'ant cap hymn v preces cross/ave');  // after Ash Wednesday: proper Benedictus antiphon
  assert.strictEqual(on('2025-03-10'), 'ant preces cross/ave');             // Lent
  assert.strictEqual(on('2025-04-19'), 'ant cross holy/');                  // Holy Saturday: no anthem
  assert.strictEqual(on('2025-04-27'), 'sunPs paschal/regina');
  assert.strictEqual(on('2025-04-28'), 'sunPs paschal crossp/regina');      // Paschal weekdays take the Sunday psalms
  assert.strictEqual(on('2025-06-22'), 'sunPs/salve');                      // the octave of Corpus Christi
  assert.strictEqual(on('2025-06-29'), 'sunPs ant cap hymn summer v/salve');
  assert.strictEqual(on('2025-10-05'), 'sunPs ant cap hymn v/salve');       // the first Sunday of October: the first hymn again
  assert.strictEqual(on('2025-12-03'), 'ant preces/alma');                  // Advent
  assert.ok(O.rlSeason(D('2025-12-28')).almax && !O.rlSeason(D('2025-12-03')).almax);
});

test('Roman Mattins follow the Psalter\'s seasons for Sundays and weekdays', () => {
  const K = ['inv', 'hymn', 'summer', 'te', 'paschal', 'holy'];
  const on = d => { const z = O.mmSeason(D(d)); return K.filter(k => z[k]).join(' ') + '/' + z.ant + '/' + z.vk; };
  // 2025: Easter 20 April, Septuagesima 16 February, Ash Wednesday 5 March, Passion Sunday 6 April, Rogation Monday
  // 26 May, Corpus Christi 19 June, first Sunday of October 5 October, Advent Sunday 30 November
  assert.strictEqual(on('2025-01-12'), 'te/year/year');                   // in the Octave of the Epiphany: proper
  assert.strictEqual(on('2025-01-19'), 'inv hymn te/year/year');
  assert.strictEqual(on('2025-01-20'), 'inv hymn/year/year');
  assert.strictEqual(on('2025-02-16'), 'hymn/year/year');                 // Septuagesima: no Te Deum, own Invitatory
  assert.strictEqual(on('2025-03-10'), 'inv hymn/year/lent');             // Lent: the weekday hymn till Passion Sunday
  assert.strictEqual(on('2025-04-08'), '/year/passion');
  assert.ok(O.mmSeason(D('2025-04-19')).holy);                           // Holy Saturday: proper
  assert.strictEqual(on('2025-04-27'), 'te paschal/pasch/pasch');
  assert.strictEqual(on('2025-05-26'), 'paschal/pasch/pasch');            // Rogation Monday: no Te Deum
  assert.strictEqual(on('2025-05-27'), 'te paschal/pasch/pasch');
  assert.strictEqual(on('2025-06-22'), 'te/year/year');                   // the octave of Corpus Christi
  assert.strictEqual(on('2025-06-29'), 'inv hymn summer te/year/year');
  assert.strictEqual(on('2025-10-05'), 'inv hymn te/year/year');          // the first Sunday of October: the first hymn
  assert.strictEqual(on('2025-12-07'), '/advent/advent');                 // in Advent: Advent antiphons, no Te Deum, own hymn
});
