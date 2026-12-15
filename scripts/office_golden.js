/* Writes android/test/office_golden.json.gz: what js/office.js says for every day of 2025 to 2028, so the native port
   (android/src/org/hcc/history/OfficeCal.kt) is checked against the page's own calendar (OfficeTest.kt). */
const fs = require("fs"), O = require("../src/js/office.js");
const js = f => JSON.parse(fs.readFileSync(__dirname + "/../site/bible/" + f, "utf8").replace(/^\w+\(/, "").replace(/\);?\s*$/, ""));
const L = js("lect.js"), C = js("office.js").collects, out = {};
for(let d = new Date(2025, 0, 1); d < new Date(2029, 0, 1); d.setDate(d.getDate() + 1)){
  const w = O.where(d), l = O.lookup(d, L), cf = O.collectFor(d, C), k = O.holyKind(d, C);
  const bools = o => Object.keys(o).filter(x => o[x] === true).sort().join(",") + "|" + Object.keys(o).filter(x => typeof o[x] === "string").sort().map(x => x + "=" + o[x]).join(",");
  out[d.getFullYear() + "-" + (d.getMonth() + 1) + "-" + d.getDate()] = [l.yr, l.week, l.hit ? l.hit.day + "/" + (l.hit.week || "") : "", l.holy ? l.holy.day : "",
    cf.title, !!cf.holy, cf.moved || "", cf.also || "", k, O.mpCanticles(d, cf.holy).join(","), O.mpSeason(d, k), O.mpAntiphon(d, k),
    bools(O.rcSeason(d)), bools(O.lhSeason(d)), bools(O.rvSeason(d)), bools(O.rlSeason(d)), bools(O.mmSeason(d)), bools(O.lhPrime(d))];
}
fs.writeFileSync(__dirname + "/../android/test/office_golden.json.gz", require("zlib").gzipSync(JSON.stringify(out), {level: 9}));
