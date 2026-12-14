package org.hcc.history

import android.content.Context
import org.json.JSONObject

/**
 * The reader's own data (bookmarks, notes, progress, settings) for the native screens.
 * The page already keeps a copy of all of it outside the WebView, refreshed whenever it changes (Backup.kt,
 * js/settings.js mirror()): {"app": "church-history", "data": {"hcc.bible": "<json>", ...}}. The native screens read
 * that copy, so readers' data is there from the first start with nothing to migrate.
 * ponytail: read-only for now; the native screens keep their own changes in their own prefs. Native becomes the
 * owner of this data (and hands it to the page instead) once most screens are native (plan §3).
 */
object Reader {
    fun data(c: Context): JSONObject = try { JSONObject(Backup.get(c)).optJSONObject("data") ?: JSONObject() } catch (_: Exception) { JSONObject() }

    /** One key as JSON, as the page's HCCUtil.get(key) would return it. */
    fun obj(c: Context, key: String): JSONObject? = try { data(c).optString(key).takeIf { it.isNotEmpty() }?.let(::JSONObject) } catch (_: Exception) { null }
    fun str(c: Context, key: String): String = try { data(c).optString(key).let { if (it.startsWith("\"")) org.json.JSONTokener(it).nextValue() as String else it } } catch (_: Exception) { "" }
}
