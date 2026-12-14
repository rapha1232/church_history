package org.hcc.history

import android.content.Context
import org.json.JSONArray
import java.io.File

/**
 * The page moves from file:///android_asset/ to https://appassets.androidplatform.net/ (WebViewAssetLoader), which
 * lets it load scripts and data as separate files. Browser storage belongs to one origin, so the reader's data would
 * be left behind. On the first start of this version assets/migrate.html runs on the old origin and copies everything
 * (localStorage, and the Bible editions the reader added, from IndexedDB) into files here; only when that worked does
 * the app switch. The page on the new origin reads the files back once (js/head/migrate-in.js) and they are deleted.
 * The old origin's storage is never changed, so nothing is lost if a copy fails: the app stays on the old origin and
 * tries again next start.
 */
object Migrate {
    const val OLD = "file:///android_asset/migrate.html"
    const val FALLBACK = "file:///android_asset/index.html"
    const val HOST = "appassets.androidplatform.net"
    const val HOME = "https://$HOST/assets/index.html"
    private val NAME = Regex("(ls|ed-[0-9]{1,4})\\.json")

    private fun dir(c: Context) = File(c.filesDir, "hcc-migrate")
    private fun prefs(c: Context) = c.getSharedPreferences("origin", Context.MODE_PRIVATE)

    fun moved(c: Context) = prefs(c).getBoolean("moved", false)
    fun finish(c: Context) { prefs(c).edit().putBoolean("moved", true).commit() }

    /** Start of a copy: clear what an earlier, unfinished one left. */
    fun begin(c: Context) { dir(c).deleteRecursively() }

    fun put(c: Context, name: String, text: String): Boolean {
        if (!NAME.matches(name)) return false
        val d = dir(c); d.mkdirs()
        val f = File(d, name); val tmp = File(d, "$name.tmp")
        return try { tmp.writeText(text); tmp.renameTo(f) } catch (_: Exception) { tmp.delete(); false }
    }

    fun names(c: Context): String = JSONArray((dir(c).list() ?: emptyArray()).filter { NAME.matches(it) }.sorted()).toString()

    fun get(c: Context, name: String): String =
        if (!NAME.matches(name)) "" else try { File(dir(c), name).readText() } catch (_: Exception) { "" }

    fun drop(c: Context, name: String) {
        if (!NAME.matches(name)) return
        File(dir(c), name).delete()
        dir(c).let { if (it.list()?.isEmpty() == true) it.delete() }
    }
}
