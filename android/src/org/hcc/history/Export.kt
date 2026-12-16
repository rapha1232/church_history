package org.hcc.history

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** A page saved or shared outside the app (js/cite.js, print.js, docx.js, quote-cards.js): its citation, a Word file,
 *  a PDF and quote cards, written here with the platform's own zip, PDF and canvas. */
internal object Export {
    const val SITE = "History of the Christian Church"
    const val WEB = "https://rapha1232.github.io/church_history/"

    /** The page as text: (level, text), level 1–3 a heading, 0 a paragraph, -1 a list item. */
    fun text(blocks: List<JSONObject>): List<Pair<Int, String>> {
        val out = ArrayList<Pair<Int, String>>()
        fun runs(a: JSONArray) = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.filter { !it.has("fn") }.joinToString("") { it.optString("text") }.replace(Regex("\\s+"), " ").trim()
        fun walk(o: Any?, item: Boolean) {
            when (o) {
                is JSONObject -> when (o.optString("t")) {
                    "hero", "cast", "map", "gallery", "image", "upnext", "plan", "widget", "scrip", "sources" -> {}
                    "h" -> out += o.optInt("level", 2).coerceIn(1, 3) to runs(o.getJSONArray("runs"))
                    else -> {
                        if (o.optString("label").isNotEmpty()) out += 3 to o.optString("label")
                        if (o.optString("title").isNotEmpty()) out += 2 to o.optString("title")
                        o.optJSONArray("runs")?.let { out += (if (item) -1 else 0) to runs(it) }
                        for (k in listOf("blocks", "items", "rows")) o.opt(k)?.let { walk(it, k == "items") }
                    }
                }
                is JSONArray -> if (o.length() > 0 && o.optJSONObject(0)?.has("text") == true && !o.getJSONObject(0).has("t")) out += (if (item) -1 else 0) to runs(o)
                    else for (i in 0 until o.length()) walk(o.opt(i), item)
            }
        }
        blocks.forEach { walk(it, false) }
        return out.filter { it.second.isNotBlank() }
    }

    /** Chicago, MLA, APA and BibTeX, as js/cite.js. */
    fun cite(title: String, part: String, id: String): List<Pair<String, String>> {
        val d = LocalDate.now(); val mon = d.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH); val day = d.dayOfMonth; val y = d.year
        val mla = if (mon.length > 4) mon.take(3) + "." else mon; val url = WEB + "#" + id
        return listOf(
            "Chicago" to "“$title.” In $SITE${if (part.isNotEmpty()) ", $part" else ""}. Accessed $mon $day, $y. $url.",
            "MLA" to "“$title.” $SITE, $url. Accessed $day $mla $y.",
            "APA" to "$SITE. (n.d.). $title. Retrieved $mon $day, $y, from $url",
            "BibTeX" to "@misc{hcc-${id.replace(Regex("[^\\w]+"), "-")},\n  title        = {${title.replace(Regex("[{}]"), "")}},\n  howpublished = {$SITE${if (part.isNotEmpty()) ", " + part.replace(Regex("[{}]"), "") else ""}},\n  url          = {$url},\n  note         = {Accessed $d}\n}")
    }

    private fun out(c: Context, name: String) = File(c.cacheDir, "exports").apply { mkdirs() }.let { File(it, name.replace(Regex("[^\\w.-]+"), "-")) }
    fun share(c: Context, f: File, mime: String, subject: String = "") {
        val uri = FileProvider.getUriForFile(c, c.packageName + ".files", f)
        c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_SUBJECT, subject)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun x(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    /** A Word file: the four parts Word needs, zipped (js/docx.js). */
    fun docx(c: Context, title: String, sub: String, body: List<Pair<Int, String>>): File {
        fun run(t: String, sz: Int, b: Boolean = false, i: Boolean = false) = "<w:r><w:rPr><w:rFonts w:ascii=\"Georgia\" w:hAnsi=\"Georgia\"/>${if (b) "<w:b/>" else ""}${if (i) "<w:i/>" else ""}<w:sz w:val=\"$sz\"/></w:rPr><w:t xml:space=\"preserve\">${x(t)}</w:t></w:r>"
        fun para(inner: String, after: Int = 160) = "<w:p><w:pPr><w:spacing w:after=\"$after\"/></w:pPr>$inner</w:p>"
        val doc = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>")
            append(para(run(title, 44, b = true), 120)); if (sub.isNotEmpty()) append(para(run(sub, 22, i = true), 320))
            body.forEach { (lv, t) -> append(when (lv) { 1 -> para(run(t, 36, b = true)); 2 -> para(run(t, 30, b = true)); 3 -> para(run(t, 26, b = true)); -1 -> para(run("•  $t", 22)); else -> para(run(t, 22)) }) }
            append(para(run("$SITE · ${LocalDate.now()}", 18, i = true)))
            append("<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1440\" w:right=\"1440\" w:bottom=\"1440\" w:left=\"1440\"/></w:sectPr></w:body></w:document>")
        }
        val parts = linkedMapOf(
            "[Content_Types].xml" to "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>",
            "_rels/.rels" to "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>",
            "word/document.xml" to doc)
        val f = out(c, "$title.docx")
        ZipOutputStream(f.outputStream()).use { z -> parts.forEach { (n, s) -> val b = s.toByteArray(); z.putNextEntry(ZipEntry(n).apply { method = ZipEntry.STORED; size = b.size.toLong(); compressedSize = b.size.toLong(); crc = CRC32().apply { update(b) }.value }); z.write(b); z.closeEntry() } }
        return f
    }

    /** A PDF on A4 pages, set in serif with headings, for printing or keeping (js/print.js). */
    fun pdf(c: Context, title: String, sub: String, body: List<Pair<Int, String>>): File {
        val W = 595; val H = 842; val M = 56; val doc = PdfDocument(); var n = 0
        var page: PdfDocument.Page? = null; var y = 0f
        fun paint(sz: Float, bold: Boolean = false, italic: Boolean = false, col: Int = 0xFF1E1B16.toInt()) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sz; color = col; typeface = Typeface.create(Typeface.SERIF, if (bold && italic) Typeface.BOLD_ITALIC else if (bold) Typeface.BOLD else if (italic) Typeface.ITALIC else Typeface.NORMAL) }
        fun newPage() { page?.let { doc.finishPage(it) }; n++; page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, n).create()); y = M.toFloat()
            page!!.canvas.drawText("$n", (W / 2).toFloat(), (H - 28).toFloat(), paint(9f, col = 0xFF655D52.toInt()).apply { textAlign = Paint.Align.CENTER }) }
        fun put(t: String, p: TextPaint, before: Float, after: Float, indent: Int = 0) {
            val l = StaticLayout.Builder.obtain(t, 0, t.length, p, W - 2 * M - indent).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.25f).build()
            var from = 0
            while (from < l.lineCount) {
                if (page == null || y + before + l.getLineBottom(from) - l.getLineTop(from) > H - M) newPage() else y += before
                // as many lines as fit on this page
                var to = from; while (to < l.lineCount && y + l.getLineBottom(to) - l.getLineTop(from) <= H - M) to++
                if (to == from) to = from + 1
                val cv = page!!.canvas; cv.save(); cv.translate((M + indent).toFloat(), y - l.getLineTop(from)); cv.clipRect(0, l.getLineTop(from), W, l.getLineBottom(to - 1)); l.draw(cv); cv.restore()
                y += l.getLineBottom(to - 1) - l.getLineTop(from); from = to
            }
            y += after
        }
        put(title, paint(24f, bold = true), 0f, 6f); if (sub.isNotEmpty()) put(sub, paint(11f, italic = true, col = 0xFF655D52.toInt()), 0f, 18f)
        body.forEach { (lv, t) -> when (lv) { 1 -> put(t, paint(17f, bold = true), 10f, 4f); 2 -> put(t, paint(14f, bold = true), 10f, 4f); 3 -> put(t, paint(12f, bold = true), 8f, 2f)
            -1 -> put("•  $t", paint(11f), 0f, 4f, 12); else -> put(t, paint(11f), 0f, 8f) } }
        put(cite(title, sub, "").first().second, paint(9f, italic = true, col = 0xFF655D52.toInt()), 14f, 0f)
        page?.let { doc.finishPage(it) }
        val f = out(c, "$title.pdf"); f.outputStream().use { doc.writeTo(it) }; doc.close()
        return f
    }

    /** A quote card, 1080 × 1350, that names who said it and where; a quote too long is shortened and marked so (quote-cards.js). */
    fun card(c: Context, quote: String, by: String, sub: String, src: String): File {
        val W = 1080; val H = 1350; val P = 110; val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); val cv = Canvas(bmp)
        cv.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, H.toFloat(), 0xFF15171F.toInt(), 0xFF0B0C10.toInt(), Shader.TileMode.CLAMP) })
        val gold = 0xFFE2B85B.toInt()
        cv.drawRect(48f, 48f, (W - 48).toFloat(), (H - 48).toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = gold; alpha = 90 })
        cv.drawText("“", 84f, 290f, Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 240f; color = gold; alpha = 56; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) })
        val q0 = quote.replace(Regex("\\s+"), " ").trim(); val cut = q0.length > 640
        val q = if (cut) q0.take(620).replace(Regex("\\s+\\S*$"), "").trimEnd(',', ';', ':') + " …" else q0
        fun lay(t: String, sz: Float, col: Int, tf: Int, serif: Boolean) = StaticLayout.Builder.obtain(t, 0, t.length, TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = sz; color = col
            typeface = Typeface.create(if (serif) Typeface.SERIF else Typeface.SANS_SERIF, tf) }, W - 2 * P).setLineSpacing(0f, 1.25f).build()
        val meta = listOfNotNull(by.takeIf { it.isNotEmpty() }?.let { lay("— $it", 34f, 0xFFF2EDE4.toInt(), Typeface.BOLD, false) }, sub.takeIf { it.isNotEmpty() }?.let { lay(it, 28f, 0xFFBFB8AC.toInt(), Typeface.NORMAL, false) },
            listOf(src, if (cut) "Abridged; the full passage is longer." else "").filter { it.isNotEmpty() }.joinToString(" · ").takeIf { it.isNotEmpty() }?.let { lay(it, 24f, 0xFF8E877C.toInt(), Typeface.NORMAL, false) })
        val metaH = meta.sumOf { it.height } + 14 * meta.size
        val top = 340; val room = H - 170 - top - metaH - 50
        var size = 64f; var ql = lay(q, size, 0xFFF2EDE4.toInt(), Typeface.NORMAL, true)
        while (ql.height > room && size > 26f) { size -= 2f; ql = lay(q, size, 0xFFF2EDE4.toInt(), Typeface.NORMAL, true) }
        cv.save(); cv.translate(P.toFloat(), top.toFloat()); ql.draw(cv); cv.restore()
        var y = (top + ql.height + 50).toFloat()
        meta.forEach { cv.save(); cv.translate(P.toFloat(), y); it.draw(cv); cv.restore(); y += it.height + 14 }
        cv.drawText(SITE, P.toFloat(), (H - 100).toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 26f; color = gold; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); letterSpacing = .08f })
        val f = out(c, "quote-${System.currentTimeMillis()}.png"); f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return f
    }
}
