package org.hcc.history

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns

/**
 * The sync file (Settings → Back up and sync): one JSON file the reader picks with the system file picker, so it can
 * live on Google Drive, Dropbox, OneDrive, Nextcloud or this phone. The app keeps a persistable permission to it
 * and the page (js/sync.js) reads, merges and writes it. Nothing here talks to any service directly: the provider
 * that owns the file does the uploading.
 */
object Sync {
    private const val PREFS = "sync"
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    @Volatile private var lastLen = 0

    fun uri(c: Context): Uri? = prefs(c).getString("uri", null)?.let { Uri.parse(it) }

    /** after the picker: keep read and write access across restarts */
    fun chosen(c: Context, u: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try { c.contentResolver.takePersistableUriPermission(u, flags) } catch (_: Exception) { }
        prefs(c).edit().putString("uri", u.toString()).apply()
        lastLen = 0
    }

    fun forget(c: Context) {
        uri(c)?.let { u -> try { c.contentResolver.releasePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (_: Exception) { } }
        prefs(c).edit().remove("uri").apply()
    }

    fun name(c: Context): String {
        val u = uri(c) ?: return ""
        return try {
            c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (_: Exception) { null } ?: u.lastPathSegment ?: "sync file"
    }

    /** the file's text, "" for an empty file, null if it cannot be read */
    fun read(c: Context): String? {
        val u = uri(c) ?: return null
        return try {
            val b = c.contentResolver.openInputStream(u)?.use { it.readBytes() } ?: return null
            lastLen = b.size
            String(b, Charsets.UTF_8)
        } catch (_: Exception) { null }
    }

    /** Some providers cannot truncate ("wt"); then the new text is padded with spaces to the old length, which JSON allows. */
    fun write(c: Context, text: String): Boolean {
        val u = uri(c) ?: return false
        val b = text.toByteArray(Charsets.UTF_8)
        for (mode in arrayOf("wt", "w")) {
            try {
                val out = if (mode == "w" && b.size < lastLen) b + ByteArray(lastLen - b.size) { ' '.code.toByte() } else b
                c.contentResolver.openOutputStream(u, mode)?.use { it.write(out) } ?: continue
                lastLen = out.size
                return true
            } catch (_: Exception) { }
        }
        return false
    }
}
