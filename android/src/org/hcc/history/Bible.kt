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

    fun editions(c: Context): List<Edition> {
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
