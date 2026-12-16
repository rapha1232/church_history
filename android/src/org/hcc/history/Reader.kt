package org.hcc.history

import android.content.Context
import org.json.JSONObject

/**
 * The reader's own data (bookmarks, notes, progress, settings) for the native screens.
 * The page already keeps a copy of all of it outside the WebView, refreshed whenever it changes (Backup.kt,
 * js/settings.js mirror()): {"app": "church-history", "data": {"hcc.bible": "<json>", ...}}. The native screens read
 * that copy, so readers' data is there from the first start with nothing to migrate.
 * The native screens write here too (put), and the page adopts what they wrote, so both keep one set of data.
 */
object Reader {
    /** Parsed once and kept: every translated label asks for the language here, so reading the file each time made every new row stutter. Backup.put drops it. */
    @Volatile private var cached: JSONObject? = null
    fun data(c: Context): JSONObject = cached ?: (try { JSONObject(Backup.get(c)).optJSONObject("data") ?: JSONObject() } catch (_: Exception) { JSONObject() }).also { cached = it }
    fun drop() { cached = null; L10n.dropLang() }

    /**
     * Change one key (its value as the page stores it: a JSON string) in the shared copy. "native" marks when the app last
     * wrote, so the page takes these keys over on its next start or return (js/settings.js adoptNative).
     */
    @Synchronized fun put(c: Context, key: String, json: String) {
        val all = try { JSONObject(Backup.get(c)) } catch (_: Exception) { JSONObject().put("app", "church-history").put("v", 1) }
        val d = all.optJSONObject("data") ?: JSONObject().also { all.put("data", it) }
        d.put(key, json)
        val now = System.currentTimeMillis()
        all.put("native", now).put("nativeKeys", (all.optJSONObject("nativeKeys") ?: JSONObject()).put(key, now))
        Backup.put(c, all.toString())
    }

    /** One key as JSON, as the page's HCCUtil.get(key) would return it. */
    fun obj(c: Context, key: String): JSONObject? = try { data(c).optString(key).takeIf { it.isNotEmpty() }?.let(::JSONObject) } catch (_: Exception) { null }
    fun str(c: Context, key: String): String = try { data(c).optString(key).let { if (it.startsWith("\"")) org.json.JSONTokener(it).nextValue() as String else it } } catch (_: Exception) { "" }

    /** Bookmarked pages ("marks"), shared with the page's bookmark button. */
    fun marks(c: Context): List<String> = try { org.json.JSONArray(data(c).optString("marks", "[]")).let { a -> (0 until a.length()).map { a.getString(it) } } } catch (_: Exception) { emptyList() }
    fun toggleMark(c: Context, id: String): Boolean {
        val m = marks(c).toMutableList(); val on = !m.remove(id); if (on) m.add(id)
        put(c, "marks", org.json.JSONArray(m).toString()); return on
    }
}
