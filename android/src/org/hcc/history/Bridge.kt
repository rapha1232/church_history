package org.hcc.history

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Base64
import android.webkit.JavascriptInterface
import org.json.JSONObject

/** What the page can ask of the app (window.HCCApp). Called on a background thread. */
class Bridge(private val act: MainActivity) {
    private fun prefs() = act.getSharedPreferences(Daily.PREFS, Context.MODE_PRIVATE)

    @JavascriptInterface fun isApp() = true
    @JavascriptInterface fun splashReady() = act.releaseLaunchScreen()
    @JavascriptInterface fun haptic(kind: String?) = act.haptic(kind == "strong")
    @JavascriptInterface fun appVersion(): String = BuildConfig.VERSION_NAME

    /* ---------- files ---------- */

    private fun create(name: String?, mime: String) {
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, name)
        try { @Suppress("DEPRECATION") act.startActivityForResult(i, MainActivity.REQ_SAVE) } catch (_: Exception) { }
    }

    @JavascriptInterface fun saveFile(name: String?, mime: String?, text: String?) {
        act.pendingText = text; act.pendingBytes = null
        create(name, if (mime.isNullOrEmpty()) "text/plain" else mime)
    }

    @JavascriptInterface fun saveFileB64(name: String?, mime: String?, b64: String?) {
        act.pendingBytes = try { Base64.decode(b64, Base64.DEFAULT) } catch (_: Exception) { return }
        act.pendingText = null
        create(name, if (mime.isNullOrEmpty()) "application/octet-stream" else mime)
    }

    /* ---------- the sync file (js/sync.js) ---------- */

    @JavascriptInterface fun syncPick(existing: Boolean) {
        val i = if (existing) Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                else Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE, "church-history-sync.json")
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        try { @Suppress("DEPRECATION") act.startActivityForResult(i, MainActivity.REQ_SYNC) } catch (_: Exception) { }
    }
    @JavascriptInterface fun syncName(): String = Sync.name(act)
    @JavascriptInterface fun syncRead(): String? = Sync.read(act)
    @JavascriptInterface fun syncWrite(json: String?): Boolean = json != null && Sync.write(act, json)
    @JavascriptInterface fun syncForget() = Sync.forget(act)

    /* ---------- daily notifications ---------- */

    @JavascriptInterface fun setDaily(on: Boolean, h: Int, m: Int) {
        prefs().edit().putBoolean("on", on).putInt("h", h).putInt("m", m).apply()
        if (on) act.askNotify()
        Daily.schedule(act)
    }

    @JavascriptInterface fun getDaily(): String = prefs().let {
        """{"on":${it.getBoolean("on", false)},"h":${it.getInt("h", 8)},"m":${it.getInt("m", 0)},"otd":${it.getBoolean("otd", true)}}"""
    }

    @JavascriptInterface fun setVerseDaily(on: Boolean, h: Int, m: Int) {
        prefs().edit().putBoolean("von", on).putInt("vh", h).putInt("vm", m).apply()
        if (on) act.askNotify()
        Daily.schedule(act)
    }

    @JavascriptInterface fun getVerseDaily(): String = prefs().let {
        """{"on":${it.getBoolean("von", false)},"h":${it.getInt("vh", 7)},"m":${it.getInt("vm", 0)}}"""
    }

    @JavascriptInterface fun setOtd(on: Boolean) = prefs().edit().putBoolean("otd", on).apply()

    /* ---------- what the widgets show ---------- */

    @JavascriptInterface fun setPlanNote(note: String?) { prefs().edit().putString("plan", note ?: "").apply(); Widgets.all(act) }
    @JavascriptInterface fun setBiblePlan(note: String?) { prefs().edit().putString("bplan", note ?: "").apply(); Widgets.all(act) }
    @JavascriptInterface fun setProgress(title: String?, sub: String?, hash: String?) {
        prefs().edit().putString("pt", title ?: "").putString("ps", sub ?: "").putString("ph", hash ?: "home").apply()
        Widgets.all(act)
    }

    /* ---------- widgets ---------- */

    @JavascriptInterface fun openWidgets() = act.startActivity(Intent(act, WidgetConfig::class.java))
    /** Settings → Native app preview: the screens already drawn natively (NativeActivity). */
    @JavascriptInterface fun openNative() = act.startActivity(Intent(act, NativeActivity::class.java))
    @JavascriptInterface fun canPinWidgets() = Widgets.canPin(act)
    @JavascriptInterface fun pinWidget(key: String?) = Widgets.pin(act, Widgets.kindByKey(key))
    @JavascriptInterface fun widgetCount() = Widgets.placed(act).size
    /* editions added from a file: the page reads the verses of the day from them and sends the texts (js/settings.js) */
    @JavascriptInterface fun widgetVerseRefs(): String {
        val vs = Widgets.verses(act); val out = org.json.JSONArray()
        for (i in 0 until vs.length()) vs.optJSONObject(i)?.let { out.put(org.json.JSONArray().put(it.optString("b")).put(it.optInt("c")).put(it.optString("r"))) }
        return out.toString()
    }
    @JavascriptInterface fun setWidgetEditions(json: String?) { if (json != null && json.length < 8_000_000) Widgets.setUserEds(act, json) }
    /** {"def": id, "eds": [[id, short, name], …]} */
    @JavascriptInterface fun widgetEditions(): String {
        val a = org.json.JSONArray()
        for (e in Widgets.editions(act)) a.put(org.json.JSONArray().put(e[0]).put(e[1]).put(e[2]))
        return JSONObject().put("def", Widgets.defEd(act)).put("eds", a).toString()
    }
    @JavascriptInterface fun setWidgetDefault(id: String?) = Widgets.setDefEd(act, id ?: "web")

    /* ---------- Listen with the screen off (ReadAloud) ---------- */
    /** {"items":[[label,text]...],"from":n,"rate":1,"voice":"","lang":"en","labels":["Pause","Play","Stop","Listening"]} */
    @JavascriptInterface fun ttsStart(json: String?) {
        if (json == null) return
        val o = try { JSONObject(json) } catch (_: Exception) { return }
        ReadAloud.queue = ReadAloud.Queue.parse(json)
        ReadAloud.rate = o.optDouble("rate", 1.0).toFloat().coerceIn(0.5f, 2f)
        ReadAloud.voice = o.optString("voice").ifEmpty { null }
        ReadAloud.lang = o.optString("lang", "en").ifEmpty { "en" }
        o.optJSONArray("labels")?.let { a -> ReadAloud.labels = Array(a.length()) { a.optString(it) } }
        ReadAloud.page = java.lang.ref.WeakReference(act)
        ReadAloud.send(act, "play")
    }
    @JavascriptInterface fun ttsSeek(i: Int) { ReadAloud.queue.i = i.coerceIn(0, maxOf(0, ReadAloud.queue.size - 1)); ReadAloud.send(act, "play") }
    @JavascriptInterface fun ttsPause() = ReadAloud.send(act, "pause")
    @JavascriptInterface fun ttsResume() = ReadAloud.send(act, "resume")
    @JavascriptInterface fun ttsStop() = ReadAloud.send(act, "stop")
    @JavascriptInterface fun ttsRate(r: Float) { ReadAloud.rate = r.coerceIn(0.5f, 2f); if (ReadAloud.playing) ReadAloud.send(act, "play") }
    @JavascriptInterface fun ttsVoice(name: String?) { ReadAloud.voice = name?.ifEmpty { null }; if (ReadAloud.playing) ReadAloud.send(act, "play") }
    @JavascriptInterface fun ttsVoices(lang: String?): String = ReadAloud.voices(lang ?: "")
    @JavascriptInterface fun ttsState(): String = ReadAloud.state()

    /* ---------- study packs ---------- */

    @JavascriptInterface fun packsStatus(): String = act.packs.status()

    @JavascriptInterface fun packDownload(name: String) {
        Thread {
            act.packs.downloadAll(name) { done, total, failed ->
                act.js("HCCPackProgress", JSONObject().put("pack", name).put("done", done).put("total", total).put("failed", failed).toString())
            }
        }.start()
    }

    @JavascriptInterface fun packRemove(name: String) = act.packs.remove(name)

    /* ---------- backup of reading progress (kept by Android backup too) ---------- */

    @JavascriptInterface fun backupPut(json: String?) { if (json != null && json.length < 4_000_000) Backup.put(act, json) }
    @JavascriptInterface fun backupGet(): String = Backup.get(act)
    @JavascriptInterface fun backupTime(): Long = Backup.time(act)

    /* ---------- moving the page to its new origin (see Migrate.kt) ---------- */

    @JavascriptInterface fun migrateBegin() = Migrate.begin(act)
    @JavascriptInterface fun migratePut(name: String?, json: String?): Boolean = name != null && json != null && Migrate.put(act, name, json)
    @JavascriptInterface fun migrateDone() { Migrate.finish(act); act.runOnUiThread { act.startPage() } }
    @JavascriptInterface fun migrateFailed() = act.runOnUiThread { act.startPage(fallback = true) }
    @JavascriptInterface fun migrateNames(): String = Migrate.names(act)
    @JavascriptInterface fun migrateGet(name: String?): String = if (name == null) "" else Migrate.get(act, name)
    @JavascriptInterface fun migrateDrop(name: String?) { if (name != null) Migrate.drop(act, name) }

    /* ---------- language and updates ---------- */

    @JavascriptInterface fun setLanguage(tag: String?) = Lang.set(act, tag ?: "")
    @JavascriptInterface fun getLanguage(): String = Lang.get(act)

    @JavascriptInterface fun checkUpdate() = Updater.checkNow(act)
    @JavascriptInterface fun autoUpdate(): Boolean = Updater.enabled(act)
    @JavascriptInterface fun setAutoUpdate(on: Boolean) = Updater.setEnabled(act, on)
    @JavascriptInterface fun canSelfUpdate(): Boolean = Updater.selfManaged(act)
    /* the page's own update screen (js/updater.js); only the install confirmation is Android's */
    @JavascriptInterface fun updatePoll(): String = Updater.poll(act)
    @JavascriptInterface fun updateStart() = Updater.start(act)
    @JavascriptInterface fun updateInstall() = Updater.installAgain(act)
    @JavascriptInterface fun updateCancel() = Updater.cancel()
    @JavascriptInterface fun updateLater() = Updater.later()
    @JavascriptInterface fun updateSkip(tag: String?) { if (tag != null) Updater.skip(act, tag) }
    @JavascriptInterface fun updateAllow() = act.runOnUiThread { Updater.allow(act) }
    @JavascriptInterface fun sdk(): Int = Build.VERSION.SDK_INT
}
