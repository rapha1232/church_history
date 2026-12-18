package org.hcc.history

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Optional study data (word-by-word Greek and Hebrew, lexicons, the Greek Bible, the Vulgate) is left out of the APK
 * to keep it small. Each file is downloaded from the web app the first time the page asks for it and kept for good;
 * Settings can also download a whole pack ahead of time for offline use, or remove it.
 */
class Packs(private val c: Context) {
    private val dir = File(c.filesDir, "packs")
    /** pack name -> list of (path, size) */
    val index: Map<String, List<Pair<String, Long>>>
    private val owner = HashMap<String, String>()
    private val locks = ConcurrentHashMap<String, Any>()
    /** Why the last download failed (an HTTP status or the exception), for Settings to show. */
    @Volatile var lastError = ""

    init {
        val m = LinkedHashMap<String, List<Pair<String, Long>>>()
        try {
            val o = JSONObject(Widgets.asset(c, "packs.json"))
            for (name in o.keys()) {
                val a = o.getJSONArray(name)
                m[name] = (0 until a.length()).map { val r = a.getJSONArray(it); r.getString(0) to r.getLong(1) }
                m[name]!!.forEach { owner[it.first] = name }
            }
        } catch (_: Exception) { }
        index = m
    }

    fun owns(path: String) = owner.containsKey(path)
    private fun file(path: String) = File(dir, path)
    fun have(path: String) = file(path).let { it.isFile && it.length() > 0 }

    /** Download one file (once, even if the page asks for it twice at the same time), reporting the bytes received so far. */
    fun fetch(path: String, onBytes: (Long) -> Unit = {}): File? {
        val lock = locks.getOrPut(path) { Any() }
        synchronized(lock) {
            if (have(path)) return file(path)
            val out = file(path); out.parentFile?.mkdirs()
            val tmp = File(out.path + ".part")
            // a phone network drops long downloads now and then: try each file three times
            repeat(3) { attempt ->
                try {
                    val con = URL(BuildConfig.PACK_BASE + path).openConnection() as HttpURLConnection
                    con.connectTimeout = 15000; con.readTimeout = 60000
                    con.setRequestProperty("User-Agent", "ChurchHistory/" + BuildConfig.VERSION_NAME)
                    val code = con.responseCode
                    if (code != 200) { con.disconnect(); lastError = "HTTP $code"; if (code in 400..499) return null }
                    else {
                        con.inputStream.use { inp -> tmp.outputStream().use { o ->
                            val buf = ByteArray(64 * 1024); var got = 0L; var n: Int
                            while (inp.read(buf).also { n = it } >= 0) { o.write(buf, 0, n); got += n; onBytes(got) }
                        } }
                        con.disconnect()
                        if (tmp.length() > 0L && tmp.renameTo(out)) return out
                        lastError = "could not save the file"
                    }
                } catch (e: Exception) { lastError = e.javaClass.simpleName + (e.message?.let { ": $it" } ?: "") }
                tmp.delete()
                if (attempt < 2) Thread.sleep(1500L * (attempt + 1))
            }
            return null
        }
    }


    /** {"study":{"mb":38.5,"files":40,"have":3}, ...} */
    fun status(): String {
        val o = JSONObject()
        for ((name, files) in index) {
            o.put(name, JSONObject().put("mb", Math.round(files.sumOf { it.second } / 1e5) / 10.0)
                .put("files", files.size).put("have", files.count { have(it.first) }))
        }
        return o.toString()
    }

    /** Download every file of a pack, reporting progress as (fraction of the bytes, files failed), while each file arrives. */
    fun downloadAll(name: String, progress: (Float, Int) -> Unit) {
        val files = index[name] ?: return progress(1f, 0)
        val total = files.sumOf { it.second }.coerceAtLeast(1).toFloat()
        var done = 0L; var failed = 0
        for ((p, size) in files) {
            if (!have(p) && fetch(p) { got -> progress((done + got.coerceAtMost(size)) / total, failed) } == null) failed++
            done += size
            progress(done / total, failed)
        }
    }

    fun remove(name: String) {
        index[name]?.forEach { file(it.first).delete() }
    }

    fun packsJson(): String = JSONArray(index.keys.toList()).toString()
}
