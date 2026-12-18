package org.hcc.history

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL

/**
 * Free updates without an app store: the app looks at the latest GitHub release, and if it is newer offers to
 * download its APK and hand it to Android's installer. Skipped when an app store installed the app (it updates it).
 *
 * The offer, the download and its progress, and any error are shown by the page itself (js/updater.js), through
 * window.HCCUpdate(state); only the last step, the install confirmation, is Android's own screen.
 */
object Updater {
    private const val P = "updater"
    private val STORES = setOf("com.android.vending", "com.sec.android.app.samsungapps", "org.fdroid.fdroid", "org.fdroid.basic",
        "com.looker.droidify", "com.aurora.store", "com.huawei.appmarket", "com.amazon.venezia", "dev.imranr.obtainium",
        "dev.imranr.obtainium.fdroid", "com.machiav3lli.fdroid", "in.sunilpaulmathew.izzyondroid")

    data class Release(val tag: String, val name: String, val code: Int, val apk: String, val notes: String, val size: Long)

    @Volatile private var pending: Release? = null      // the version offered
    @Volatile private var offered: String = ""          // its state for a page that loads after the offer
    @Volatile private var busy = false                  // a download is running
    @Volatile private var cancelled = false
    private var act: WeakReference<Activity>? = null
    /** The last state sent, for the native screens (Settings → Updates, the offer on start); JSON as the page gets it. */
    val state = androidx.compose.runtime.mutableStateOf("")

    /** "v19", "19.1", "v19.1.2" -> 1900000, 1900100, 1900102: the same rule as the release workflow. */
    fun codeOf(tag: String): Int {
        // a -test.N suffix (test builds) is ignored
        val p = tag.trim().removePrefix("v").removePrefix("V").substringBefore('-').split('.')
        val major = p.getOrNull(0)?.toIntOrNull() ?: return -1
        val minor = p.getOrNull(1)?.toIntOrNull() ?: 0
        val patch = p.getOrNull(2)?.toIntOrNull() ?: 0
        return major * 100000 + minor * 100 + patch
    }

    private fun installer(c: Context): String? = try {
        if (Build.VERSION.SDK_INT >= 30) c.packageManager.getInstallSourceInfo(c.packageName).installingPackageName
        else @Suppress("DEPRECATION") c.packageManager.getInstallerPackageName(c.packageName)
    } catch (_: Exception) { null }

    fun selfManaged(c: Context) = !BuildConfig.PLAY && installer(c) !in STORES
    fun enabled(c: Context) = c.getSharedPreferences(P, 0).getBoolean("on", true)
    fun setEnabled(c: Context, on: Boolean) = c.getSharedPreferences(P, 0).edit().putBoolean("on", on).apply()

    fun latest(): Release? = try {
        val con = URL(BuildConfig.RELEASES_API).openConnection() as HttpURLConnection
        con.setRequestProperty("Accept", "application/vnd.github+json")
        con.connectTimeout = 10000; con.readTimeout = 15000
        if (con.responseCode != 200) null else {
            val o = JSONObject(con.inputStream.bufferedReader().readText())
            val assets = o.optJSONArray("assets")
            var apk = ""; var size = 0L
            for (i in 0 until (assets?.length() ?: 0)) {
                val a = assets!!.getJSONObject(i)
                if (a.optString("name").endsWith(".apk")) { apk = a.optString("browser_download_url"); size = a.optLong("size"); break }
            }
            val tag = o.optString("tag_name")
            Release(tag, o.optString("name", tag), codeOf(tag), apk, o.optString("body"), size)
        }
    } catch (_: Exception) { null }

    private fun newer(r: Release?) = r != null && r.apk.isNotEmpty() && r.code > BuildConfig.VERSION_CODE

    /** Send a state to the page: {"state": ..., ...}. */
    private fun post(state: String, extra: JSONObject.() -> Unit = {}) {
        val o = JSONObject().put("state", state).put("current", BuildConfig.VERSION_NAME).apply(extra)
        if (state == "available") offered = o.toString()
        this.state.value = o.toString()
    }
    private fun bind(a: Activity) { act = WeakReference(a) }

    /** The offer made before the page had loaded (the page asks for it once it is ready), or "". */
    fun poll(a: Activity): String { bind(a); return if (busy) "" else offered }

    /** On app start, at most twice a day. */
    fun checkOnStart(a: Activity) {
        bind(a)
        if (!enabled(a) || !selfManaged(a)) return
        val p = a.getSharedPreferences(P, 0)
        if (System.currentTimeMillis() - p.getLong("last", 0) < 12 * 3600_000L) return
        p.edit().putLong("last", System.currentTimeMillis()).apply()
        Thread {
            val r = latest()
            if (newer(r) && p.getString("skip", "") != r!!.tag) offer(r, true)
        }.start()
    }

    /** From Settings: always answers. */
    fun checkNow(a: Activity) {
        bind(a)
        if (BuildConfig.PLAY) return post("store")   // Play updates the Play build: no call to GitHub
        Thread {
            val r = latest()
            when {
                r == null -> post("offline")
                !newer(r) -> post("latest")
                !selfManaged(a) -> post("store")
                else -> offer(r!!, false)
            }
        }.start()
    }

    /** From the midnight alarm: a notification when an update is out (the app may not be opened for days). */
    @JvmStatic
    fun checkInBackground(c: Context, res: BroadcastReceiver.PendingResult?) {
        if (!enabled(c) || !selfManaged(c)) { res?.finish(); return }
        val p = c.getSharedPreferences(P, 0)
        if (System.currentTimeMillis() - p.getLong("bg", 0) < 20 * 3600_000L) { res?.finish(); return }
        p.edit().putLong("bg", System.currentTimeMillis()).apply()
        Thread {
            try {
                val r = latest()
                if (newer(r) && p.getString("told", "") != r!!.tag) {
                    p.edit().putString("told", r.tag).putLong("last", 0).apply()   // the app offers it when opened from the notification
                    val nm = c.getSystemService(NotificationManager::class.java)
                    if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel("update") == null)
                        nm.createNotificationChannel(NotificationChannel("update", c.getString(R.string.upd_channel), NotificationManager.IMPORTANCE_LOW))
                    @Suppress("DEPRECATION")
                    val b = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(c, "update") else android.app.Notification.Builder(c)
                    b.setSmallIcon(R.drawable.ic_stat).setContentTitle(c.getString(R.string.upd_title, r.name))
                        .setContentText(c.getString(R.string.upd_tap))
                        .setContentIntent(Widgets.open(c, "home", 31)).setAutoCancel(true).setColor(0xFFA3341D.toInt())
                    try { nm.notify(9, b.build()) } catch (_: SecurityException) { }
                }
            } finally { try { res?.finish() } catch (_: Exception) { } }
        }.start()
    }

    private fun offer(r: Release, auto: Boolean) {
        pending = r
        val notes = r.notes.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(8).joinToString("\n").take(600)
        post("available") { put("tag", r.tag).put("name", r.name).put("notes", notes).put("size", r.size).put("auto", auto) }
    }

    fun skip(a: Activity, tag: String) { a.getSharedPreferences(P, 0).edit().putString("skip", tag).apply(); offered = "" }
    fun later() { offered = ""; state.value = "" }
    fun cancel() { cancelled = true }

    /** Allow installs from this app: Android's settings screen for it (the page waits and asks again on return). */
    fun allow(a: Activity) {
        try { a.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.packageName))) } catch (_: Exception) { }
    }

    /** Download the offered version, sending its progress to the page, then hand it to Android's installer. */
    fun start(a: Activity) {
        bind(a)
        val r = pending ?: return post("failed")
        if (busy) return
        if (Build.VERSION.SDK_INT >= 26 && !a.packageManager.canRequestPackageInstalls()) return post("allow")
        val f = File(a.cacheDir, "update-" + r.tag + ".apk")
        if (f.length() > 0 && (r.size <= 0 || f.length() == r.size)) return install(a, f)   // already downloaded
        busy = true; cancelled = false; offered = ""
        Thread {
            val part = File(a.cacheDir, "update.part")
            var why = "failed"
            val ok = try {
                val con = URL(r.apk).openConnection() as HttpURLConnection
                con.instanceFollowRedirects = true; con.connectTimeout = 15000; con.readTimeout = 60000
                val len = con.contentLengthLong.takeIf { it > 0 } ?: r.size
                post("progress") { put("got", 0).put("len", len) }
                con.inputStream.use { inp ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(65536); var n: Int; var got = 0L; var last = 0L
                        while (inp.read(buf).also { n = it } > 0) {
                            if (cancelled) { why = "cancelled"; throw InterruptedException() }
                            out.write(buf, 0, n); got += n
                            val now = System.currentTimeMillis()
                            if (now - last > 150) { last = now; val g = got; post("progress") { put("got", g).put("len", len) } }
                        }
                    }
                }
                (len <= 0 || part.length() == len) && part.length() > 0
            } catch (_: Exception) { false }
            busy = false
            if (ok) {
                a.cacheDir.listFiles { x -> x.name.startsWith("update") && x.name.endsWith(".apk") }?.forEach { it.delete() }
                part.renameTo(f)
                install(a, f)
            } else { part.delete(); post(why) }
        }.start()
    }

    /** The downloaded file again (after the reader closed Android's confirmation). */
    fun installAgain(a: Activity) {
        bind(a)
        val r = pending ?: return post("failed")
        val f = File(a.cacheDir, "update-" + r.tag + ".apk")
        if (f.length() > 0) install(a, f) else start(a)
    }

    private fun install(c: Context, apk: File) {
        post("installing")
        try {
            val pi = c.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            params.setAppPackageName(c.packageName)
            val id = pi.createSession(params)
            pi.openSession(id).use { s ->
                s.openWrite("app.apk", 0, apk.length()).use { out -> apk.inputStream().use { it.copyTo(out) }; s.fsync(out) }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                val cb = PendingIntent.getBroadcast(c, 77, Intent(c, UpdateReceiver::class.java), flags)
                s.commit(cb.intentSender)
            }
        } catch (_: Exception) { post("failed") }
    }

    /** Android's answer, passed on to the page (or a toast when the app is not open). */
    fun answer(c: Context, state: String, toast: Int) {
        if (act?.get()?.let { !it.isFinishing && !it.isDestroyed } == true) post(state)
        else if (toast != 0) Toast.makeText(c, c.getString(toast), Toast.LENGTH_LONG).show()
    }
}

/** Android's answer to the install: show its confirmation screen, or tell the page how it ended. */
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) else i.getParcelableExtra(Intent.EXTRA_INTENT)
                confirm?.let { c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            PackageInstaller.STATUS_SUCCESS -> { }
            PackageInstaller.STATUS_FAILURE_CONFLICT, PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> Updater.answer(c, "key", R.string.upd_key)
            PackageInstaller.STATUS_FAILURE_ABORTED -> Updater.answer(c, "aborted", 0)
            else -> Updater.answer(c, "failed", R.string.upd_failed)
        }
    }
}
