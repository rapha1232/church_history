package org.hcc.history

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * The reader's language, and the page's own translations (assets/l10n/<lang>.js, the same files the website loads):
 * episode and season titles, people, prayers, councils, places, the strings of the interface. English needs none.
 */
object L10n {
    private var cur = "" ; private var d = JSONObject()
    /** As the page's LANG: hcc.lang, else Android's per-app language, else the phone's, if it is one we have. */
    /** Kept until the reader's data or the app's language changes: tr() asks for it on every label. */
    @Volatile private var lc: String? = null
    fun dropLang() { lc = null }
    fun lang(c: Context): String = lc ?: findLang(c).also { lc = it }
    private fun findLang(c: Context): String = Reader.str(c, "hcc.lang").ifEmpty { Lang.get(c) }.ifEmpty { java.util.Locale.getDefault().language }.takeIf { it in Lang.SUPPORTED } ?: "en"
    @Synchronized fun data(c: Context): JSONObject {
        val l = lang(c)
        if (l != cur) { cur = l; d = if (l == "en") JSONObject() else try { JSONObject(Bible.unwrap(Widgets.asset(c, "l10n/$l.js"))) } catch (_: Exception) { JSONObject() } }
        return d
    }
    /** One row of a table ("ep", "se", "pe", "prx"): its translated fields, or null in English or where none is. */
    fun row(c: Context, table: String, id: String): JSONArray? = data(c).optJSONObject(table)?.optJSONArray(id)
    /** A translated string from a table of plain strings ("cox", "plx", "sx", "otd"), else the English. */
    fun str(c: Context, table: String, en: String): String = data(c).optJSONObject(table)?.optString(en)?.ifEmpty { null } ?: en
    private var ui: Pair<String, JSONObject>? = null
    /** The interface's own words: tr("Settings"), from native/UI-<language>.json (the page's strings and the native app's); only the reader's language is read. */
    @Synchronized fun tr(c: Context, en: String): String { val l = lang(c); if (l == "en") return en
        val u = ui?.takeIf { it.first == l }?.second ?: (try { JSONObject(Widgets.asset(c, "native/UI-$l.json")) } catch (_: Exception) { JSONObject() }).also { ui = l to it }
        return u.optString(en).ifEmpty { null } ?: en }
}

/** The interface's words in the reader's language (L10n.tr), for composables: Text(tr("Settings")). */
@androidx.compose.runtime.Composable
fun tr(en: String): String = L10n.tr(androidx.compose.ui.platform.LocalContext.current, en)
