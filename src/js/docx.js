(function(){
"use strict";
/* A minimal Word (.docx) writer, with no library: a stored (uncompressed) ZIP of the four parts Word needs.
   HCCDocx.build(title, blocks) → Uint8Array. Blocks: {h: 1|2, t: "…"} headings, {p: [runs]} paragraphs,
   {q: [runs]} indented quotations, {li: [runs]} bulleted items, {small: [runs]} a footnote-sized line.
   A run is a string or {t: "…", b: true, i: true}. Opens in Word, LibreOffice, Pages and Google Docs. */
function x(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]; }).replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f]/g, ""); }
function runs(rs, size){
  return (Array.isArray(rs) ? rs : [rs]).map(function(r){
    if(typeof r === "string") r = {t: r};
    var pr = (r.b ? "<w:b/>" : "") + (r.i ? "<w:i/>" : "") + (size ? '<w:sz w:val="' + size + '"/>' : "");
    return String(r.t).split("\n").map(function(line, k){ return (k ? "<w:r><w:br/></w:r>" : "") + "<w:r>" + (pr ? "<w:rPr>" + pr + "</w:rPr>" : "") + '<w:t xml:space="preserve">' + x(line) + "</w:t></w:r>"; }).join("");
  }).join("");
}
function para(b){
  if(b.h) return '<w:p><w:pPr><w:pStyle w:val="Heading' + b.h + '"/></w:pPr>' + runs(b.t) + "</w:p>";
  if(b.q) return '<w:p><w:pPr><w:pStyle w:val="Quote"/></w:pPr>' + runs(b.q) + "</w:p>";
  if(b.li) return '<w:p><w:pPr><w:pStyle w:val="ListBullet"/></w:pPr>' + runs(b.li) + "</w:p>";
  if(b.small) return '<w:p><w:pPr><w:pStyle w:val="Small"/></w:pPr>' + runs(b.small) + "</w:p>";
  return "<w:p>" + runs(b.p || "") + "</w:p>";
}
var NS = 'xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"';
function styles(){
  function st(id, name, ppr, rpr){ return '<w:style w:type="paragraph" w:styleId="' + id + '"><w:name w:val="' + name + '"/><w:basedOn w:val="Normal"/><w:qFormat/>' + (ppr ? "<w:pPr>" + ppr + "</w:pPr>" : "") + (rpr ? "<w:rPr>" + rpr + "</w:rPr>" : "") + "</w:style>"; }
  return '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:styles ' + NS + '>' +
    '<w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii="Georgia" w:hAnsi="Georgia" w:cs="Georgia"/><w:sz w:val="22"/><w:lang w:val="en-GB"/></w:rPr></w:rPrDefault><w:pPrDefault><w:pPr><w:spacing w:after="120" w:line="276" w:lineRule="auto"/></w:pPr></w:pPrDefault></w:docDefaults>' +
    '<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/><w:qFormat/></w:style>' +
    st("Title", "Title", '<w:spacing w:after="240"/>', '<w:sz w:val="44"/><w:b/>') +
    st("Heading1", "heading 1", '<w:keepNext/><w:spacing w:before="320" w:after="120"/><w:outlineLvl w:val="0"/>', '<w:sz w:val="32"/><w:b/><w:color w:val="7A2E1B"/>') +
    st("Heading2", "heading 2", '<w:keepNext/><w:spacing w:before="240" w:after="80"/><w:outlineLvl w:val="1"/>', '<w:sz w:val="26"/><w:b/>') +
    st("Quote", "Quote", '<w:ind w:left="567" w:right="284"/><w:pBdr><w:left w:val="single" w:sz="12" w:space="8" w:color="C9B48A"/></w:pBdr>', '<w:i/><w:color w:val="333333"/>') +
    st("ListBullet", "List Bullet", '<w:ind w:left="360" w:hanging="360"/>', "") +
    st("Small", "Small", "", '<w:sz w:val="18"/><w:color w:val="666666"/>') + "</w:styles>";
}
function document(title, blocks){
  return '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:document ' + NS + '><w:body>' +
    '<w:p><w:pPr><w:pStyle w:val="Title"/></w:pPr>' + runs(title) + "</w:p>" + blocks.map(para).join("") +
    '<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1247" w:right="1247" w:bottom="1247" w:left="1247" w:header="709" w:footer="709" w:gutter="0"/></w:sectPr></w:body></w:document>';
}
var FILES = function(title, blocks){ return [
  ["[Content_Types].xml", '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/><Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/></Types>'],
  ["_rels/.rels", '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>'],
  ["word/_rels/document.xml.rels", '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>'],
  ["word/styles.xml", styles()],
  ["word/document.xml", document(title, blocks)]
]; };

var MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
window.HCCDocx = {
  build: function(title, blocks){ return HCCUtil.zip(FILES(title, blocks)); },
  /* save it: in the Android app through the bridge, elsewhere as a download */
  save: function(name, title, blocks){ return HCCUtil.saveFile(name, MIME, HCCUtil.zip(FILES(title, blocks)), true); }
};
})();
