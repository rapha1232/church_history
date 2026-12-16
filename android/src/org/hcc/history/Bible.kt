package org.hcc.history

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The Bible library for the native screens: the same files the page reads (site/bible/, shipped in assets/bible/).
 *   manifest.js  __BIBMAN({grp, sgrp, eds:[{id, name, short, books:[[code, sourceEd, name, chapters, testament]]}]})
 *   <ed>/<part>.js  __BIB("ed", "BOOK", [[chapter, [[verse, text, newParagraph?], ...]], ...]) for each book
 * A book an edition doesn't have comes from the edition named in its row (sourceEd), as on the page.
 */
object Bible {
    data class Book(val code: String, val src: String, val name: String, val chapters: Int)
    data class Edition(val id: String, val name: String, val short: String, val books: List<Book>)
    data class Verse(val n: Int, val text: String, val para: Boolean)

    /** Books set as poetry, one verse to a line (js/bible.js POETRY). */
    val POETRY = setOf("PSA", "PRO", "JOB", "SOL", "LAM", "ECC", "PSX", "PRM")

    private var man: JSONObject? = null
    private val parts = HashMap<String, Map<String, JSONArray>>()   // "web/nt" -> book -> chapters

    /** The JSON inside a script that wraps it in a call, such as __BIBMAN({...}). */
    fun unwrap(js: String): String = js.substring(js.indexOf('(') + 1, js.lastIndexOf(')'))

    @Synchronized private fun manifest(c: Context): JSONObject =
        man ?: JSONObject(unwrap(Widgets.asset(c, "bible/manifest.js").ifEmpty { "x({\"eds\":[]})" })).also { man = it }

    fun editions(c: Context): List<Edition> = shipped(c) + UserEds.list(c)
    private fun shipped(c: Context): List<Edition> {
        val eds = manifest(c).optJSONArray("eds") ?: return emptyList()
        return (0 until eds.length()).map { i ->
            val e = eds.getJSONObject(i); val b = e.getJSONArray("books")
            Edition(e.getString("id"), e.getString("name"), e.getString("short"), (0 until b.length()).map { j ->
                val r = b.getJSONArray(j); Book(r.getString(0), r.getString(1), r.getString(2), r.getInt(3))
            })
        }
    }

    /** Every __BIB(...) call in one part file, by book. */
    fun parse(js: String): Map<String, JSONArray> {
        val out = HashMap<String, JSONArray>()
        var i = js.indexOf("__BIB(")
        while (i >= 0) {
            val next = js.indexOf("__BIB(", i + 6)
            val call = js.substring(i, if (next < 0) js.length else next)
            val a = JSONArray("[" + call.substring(6, call.lastIndexOf(')')) + "]")
            out[a.getString(1)] = a.getJSONArray(2)
            i = next
        }
        return out
    }

    /** A book's file group (law, hist, wis, proph, gosp, epis, dc), as the page's grpOf(). */
    fun group(c: Context, code: String) = manifest(c).optJSONObject("grp")?.optString(code)?.ifEmpty { null } ?: "dc"

    /** A data file from the APK, or from a study pack: downloaded once, then kept (Packs.kt). */
    fun file(c: Context, path: String): String = Widgets.asset(c, path).ifEmpty {
        try { Packs(c).let { p -> if (p.owns(path)) p.fetch(path)?.let(File::readText) else null } } catch (_: Exception) { null } ?: ""
    }

    /** The verses of one chapter, or null when its file is missing (a study pack not downloaded and no network). */
    @Synchronized fun chapter(c: Context, book: Book, ch: Int): List<Verse>? {
        if (UserEds.owns(book.src)) return UserEds.chapter(c, book.src, book.code, ch)
        val m = manifest(c)
        val part = m.optJSONObject("sgrp")?.optString(m.optJSONObject("grp")?.optString(book.code) ?: "") ?: return null
        val key = "${book.src}/$part"
        val books = parts.getOrPut(key) {
            val path = "bible/$key.js"
            val js = file(c, path)
            if (js.isEmpty()) return null
            parse(js)
        }
        val chs = books[book.code] ?: return null
        for (k in 0 until chs.length()) {
            val r = chs.getJSONArray(k)
            if (r.getInt(0) == ch) {
                val vs = r.getJSONArray(1)
                return (0 until vs.length()).map { j -> val v = vs.getJSONArray(j); Verse(v.getInt(0), v.getString(1), v.optInt(2, 0) != 0) }
            }
        }
        return null
    }
}

/**
 * Bible editions the reader adds from a JSON file (the page's Settings > Bible editions from a file): kept in the app's
 * files only (useds/), listed with the others. The page keeps its own in the WebView; the two lists are separate.
 */
object UserEds {
    private fun dir(c: Context) = File(c.filesDir, "useds").apply { mkdirs() }
    private var cache: List<Bible.Edition>? = null
    private val text = HashMap<String, JSONObject>()
    fun owns(src: String) = src.startsWith("u") && cache?.any { it.id == src } == true
    @Synchronized fun list(c: Context): List<Bible.Edition> = cache ?: (try { JSONArray(File(dir(c), "index.json").readText()) } catch (_: Exception) { JSONArray() }).let { a ->
        (0 until a.length()).map { i -> val e = a.getJSONObject(i); val b = e.getJSONArray("books")
            Bible.Edition(e.getString("id"), e.getString("name"), e.getString("short"), (0 until b.length()).map { j -> val r = b.getJSONArray(j); Bible.Book(r.getString(0), e.getString("id"), r.getString(1), r.getInt(2)) }) }
    }.also { cache = it }
    @Synchronized fun chapter(c: Context, id: String, code: String, ch: Int): List<Bible.Verse>? {
        val d = text.getOrPut(id) { try { JSONObject(File(dir(c), "$id.json").readText()) } catch (_: Exception) { JSONObject() } }
        val chs = d.optJSONArray(code) ?: return null
        for (k in 0 until chs.length()) { val r = chs.getJSONArray(k); if (r.getInt(0) == ch) { val vs = r.getJSONArray(1); return (0 until vs.length()).map { val v = vs.getJSONArray(it); Bible.Verse(v.getInt(0), v.getString(1), false) } } }
        return null
    }
    private val ALIAS = mapOf("songofsongs" to "SOL", "songofsolomon" to "SOL", "canticles" to "SOL", "canticleofcanticles" to "SOL", "song" to "SOL", "psalm" to "PSA", "psalms" to "PSA",
        "revelation" to "REV", "apocalypse" to "REV", "revelations" to "REV", "sirach" to "SIR", "ecclesiasticus" to "SIR", "qoheleth" to "ECC", "ecclesiastes" to "ECC",
        "wisdom" to "WIS", "wisdomofsolomon" to "WIS", "1kings" to "1KI", "2kings" to "2KI", "1samuel" to "1SA", "2samuel" to "2SA", "3kings" to "1KI", "4kings" to "2KI",
        "1paralipomenon" to "1CH", "2paralipomenon" to "2CH", "1esdras" to "1ES", "2esdras" to "2ES", "tobias" to "TOB", "tobit" to "TOB", "judith" to "JDT", "baruch" to "BAR",
        "1maccabees" to "1MA", "2maccabees" to "2MA", "3maccabees" to "3MA", "4maccabees" to "4MA", "acts" to "ACT", "actsoftheapostles" to "ACT", "philemon" to "PHM",
        "philippians" to "PHI", "jude" to "JUD", "james" to "JAM", "john" to "JOH", "1john" to "1JO", "2john" to "2JO", "3john" to "3JO", "joel" to "JOE", "ezekiel" to "EZE", "mark" to "MAR",
        "matthew" to "MAT", "luke" to "LUK", "judges" to "JDG", "nahum" to "NAH", "obadiah" to "OBA", "zephaniah" to "ZEP", "zechariah" to "ZEC", "habakkuk" to "HAB", "haggai" to "HAG")
    fun norm(s: String) = s.lowercase().replace(Regex("^(iii|ii|i)\\s+")) { mapOf("i " to "1", "ii " to "2", "iii " to "3")[it.value] ?: it.value }
        .replace(Regex("^(first|second|third)\\s+")) { mapOf("first " to "1", "second " to "2", "third " to "3")[it.value] ?: it.value }.replace(Regex("[^a-z0-9]"), "")
    /** The book order and names of the fullest shipped editions, for codes and names in a file. */
    private fun books(c: Context): List<Bible.Book> { val eds = Bible.editions(c); return listOf("webc", "webo", "kjva", "web", "kjv").flatMap { id -> eds.firstOrNull { it.id == id }?.books.orEmpty() }.distinctBy { it.code } }
    /** [{book, chapters:[{chapter, verses:[{verse, text}]}]}], {books:[…]} or {"Genesis": {"1": {"1": "text"}}}, as the page's parseEdition: code → [[chapter, [[verse, text]]]]. */
    fun parse(c: Context, data: Any?): Map<String, JSONArray> {
        val tb = HashMap<String, String>(); books(c).forEach { b -> tb.putIfAbsent(norm(b.name), b.code); tb.putIfAbsent(b.code.lowercase(), b.code) }; tb.putAll(ALIAS)
        val out = LinkedHashMap<String, JSONArray>()
        fun add(name: String, chs: List<Pair<Any?, List<Pair<Any?, Any?>>>>) {
            val code = tb[norm(name)] ?: return
            val list = chs.mapNotNull { (cn, vs) -> val ch = cn.toString().toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
                val v = vs.mapNotNull { (n, t) -> val vn = n.toString().toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null; val tx = (t?.toString() ?: "").replace(Regex("\\s+"), " ").trim(); if (tx.isEmpty() || t == JSONObject.NULL) null else vn to tx }.sortedBy { it.first }
                if (v.isEmpty()) null else ch to v }.sortedBy { it.first }
            if (list.isNotEmpty()) out[code] = JSONArray(list.map { (ch, v) -> JSONArray().put(ch).put(JSONArray(v.map { JSONArray().put(it.first).put(it.second) })) })
        }
        fun o(x: JSONObject, vararg k: String) = k.firstNotNullOfOrNull { x.opt(it)?.takeIf { v -> v != JSONObject.NULL } }
        val arr = data as? JSONArray ?: (data as? JSONObject)?.optJSONArray("books")
        if (arr != null) for (i in 0 until arr.length()) { val b = arr.optJSONObject(i) ?: continue
            val chs = (o(b, "chapters", "Chapters") as? JSONArray)?.let { a -> (0 until a.length()).mapNotNull(a::optJSONObject).map { ch ->
                o(ch, "chapter", "Chapter", "number") to ((o(ch, "verses", "Verses") as? JSONArray)?.let { vs -> (0 until vs.length()).mapNotNull(vs::optJSONObject).map { v -> o(v, "verse", "Verse", "number") to o(v, "text", "Text") } } ?: emptyList()) } } ?: emptyList()
            add(o(b, "book", "name", "Book", "abbrev")?.toString() ?: "", chs)
        } else (data as? JSONObject)?.let { d -> for (name in d.keys()) { val bk = d.optJSONObject(name) ?: continue
            add(name, bk.keys().asSequence().map { ch -> val x = bk.optJSONObject(ch) ?: JSONObject(); ch to x.keys().asSequence().map { v -> v to x.opt(v) }.toList() }.toList()) } }
        return out
    }
    /** Save a parsed edition; returns its number of books. */
    @Synchronized fun add(c: Context, name: String, short: String, books: Map<String, JSONArray>): Bible.Edition {
        val id = "u" + System.currentTimeMillis().toString(36)
        File(dir(c), "$id.json").writeText(JSONObject(books as Map<*, *>).toString())
        val order = books(c)
        val list = order.filter { it.code in books }.map { b -> val a = books.getValue(b.code); JSONArray().put(b.code).put(b.name).put(a.getJSONArray(a.length() - 1).getInt(0)) }
        val idx = try { JSONArray(File(dir(c), "index.json").readText()) } catch (_: Exception) { JSONArray() }
        idx.put(JSONObject().put("id", id).put("name", name).put("short", short).put("books", JSONArray(list)))
        File(dir(c), "index.json").writeText(idx.toString()); cache = null
        return list(c).first { it.id == id }.also { widgets(c) }
    }
    @Synchronized fun remove(c: Context, id: String) {
        val idx = try { JSONArray(File(dir(c), "index.json").readText()) } catch (_: Exception) { JSONArray() }
        File(dir(c), "index.json").writeText(JSONArray((0 until idx.length()).map(idx::getJSONObject).filter { it.optString("id") != id }).toString())
        File(dir(c), "$id.json").delete(); text.remove(id); cache = null
        widgets(c)
    }

    /** The widgets show the verse of the day in these editions too: they get its text in each (as the page's settings.js widgetEds did). */
    @Synchronized fun widgets(c: Context) {
        val vs = Widgets.verses(c)
        val out = JSONArray(list(c).map { e ->
            val x = JSONObject(); val xb = JSONObject(); val have = e.books.map { it.code }.toSet()
            for (i in 0 until vs.length()) { val v = vs.optJSONObject(i) ?: continue
                val code = listOf(v.optString("b")).plus(mapOf("DAN" to "DNG", "EST" to "ESG")[v.optString("b")] ?: "").firstOrNull { it in have } ?: continue
                val m = Regex(":(\\d+)(?:-(\\d+))?$").find(v.optString("r")) ?: continue
                val ch = chapter(c, e.id, code, v.optInt("c")) ?: continue
                val a = m.groupValues[1].toInt(); val z = m.groupValues[2].toIntOrNull() ?: a
                val parts = (a..z).map { n -> ch.firstOrNull { it.n == n }?.text ?: "" }; if (parts.any { it.isEmpty() }) continue
                x.put("$i", parts.joinToString(" ").replace(Regex("\\s+"), " ").trim()); if (code != v.optString("b")) xb.put("$i", code)
            }
            JSONObject().put("id", e.id).put("short", e.short).put("name", e.name).put("x", x).put("xb", xb)
        })
        Widgets.setUserEds(c, out.toString())
    }
    /** Whether the widgets know a different list of added editions than the Bible has (editions added before they were told). */
    fun widgetsStale(c: Context) = list(c).map { it.id }.sorted() != Widgets.editions(c).map { it[0] }.filter { it.startsWith("u") }.sorted()
}
