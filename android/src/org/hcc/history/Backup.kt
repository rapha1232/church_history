package org.hcc.history

import android.app.backup.BackupManager
import android.content.Context
import java.io.File

/**
 * A copy of the reader's progress (bookmarks, notes, plans, read chapters, settings) outside the WebView, written by the page.
 * Android's backup keeps this file (see res/xml/backup_rules.xml), so a new phone or a reinstall gets it back,
 * and the page restores from it when its own storage is empty.
 */
object Backup {
    private fun file(c: Context) = File(c.filesDir, "backup.json")

    fun put(c: Context, json: String) {
        val f = file(c); val tmp = File(f.path + ".tmp")
        try {
            tmp.writeText(json)
            if (tmp.renameTo(f)) BackupManager(c).dataChanged()
            Reader.drop()
        } catch (_: Exception) { tmp.delete() }
    }

    fun get(c: Context): String = try { file(c).takeIf { it.isFile }?.readText() ?: "" } catch (_: Exception) { "" }
    fun time(c: Context): Long = file(c).lastModified()

    /** What a backup file holds, as the page's mine(): the reader's own keys, not sync state or bookkeeping. */
    private fun mine(k: String) = (k.startsWith("hcc.") || k == "theme" || k == "marks" || k == "hcc-rscale") && !k.startsWith("hcc.sync") && k != "hcc.useds" && k != "hcc.nativeSeen"

    /** A backup file, the same as the page's "Save to a file" (js/settings.js snapshot). */
    fun snapshot(c: Context): String {
        val d = Reader.data(c); val o = org.json.JSONObject()
        for (k in d.keys()) if (mine(k)) o.put(k, d.optString(k))
        val at = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date())
        return org.json.JSONObject().put("app", "church-history").put("v", 1).put("at", at).put("data", o).toString(1)
    }

    /** The reader's keys in a backup file, or null when it is not one. */
    fun read(json: String): org.json.JSONObject? = try {
        org.json.JSONObject(json).takeIf { it.optString("app") == "church-history" }?.optJSONObject("data")?.let { d ->
            org.json.JSONObject().also { o -> for (k in d.keys()) if (mine(k) && d.opt(k) is String) o.put(k, d.getString(k)) } }
    } catch (_: Exception) { null }

    /** Replace the reader's data with a backup's; every key is marked as the app's, so the page takes them over too. */
    fun restore(c: Context, data: org.json.JSONObject) {
        val now = System.currentTimeMillis(); val keys = org.json.JSONObject()
        for (k in data.keys()) keys.put(k, now)
        put(c, org.json.JSONObject().put("app", "church-history").put("v", 1).put("data", data).put("native", now).put("nativeKeys", keys).toString())
    }
}
