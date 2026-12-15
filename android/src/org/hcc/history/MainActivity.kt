package org.hcc.history

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.webkit.GeolocationPermissions
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.Toast
import android.window.OnBackInvokedDispatcher
import androidx.webkit.WebViewAssetLoader

/** The app: one WebView showing the bundled site, with a bridge for notifications, widgets, files, packs and backups. */
class MainActivity : Activity() {
    companion object {
        const val REQ_SAVE = 41
        const val REQ_OPEN = 42
        const val REQ_SYNC = 43
        const val REQ_NOTIFY = 7
        const val REQ_LOC = 8
        const val COARSE = "android.permission.ACCESS_COARSE_LOCATION"
        val HASH = Regex("[A-Za-z0-9~_%.-]{1,200}")   // % for encoded words (#search~holy%20spirit); no quotes, so safe in location.hash='…'
        fun hashOf(i: Intent?): String? = i?.getStringExtra("hash")?.takeIf { HASH.matches(it) }
    }

    lateinit var web: WebView
    lateinit var packs: Packs
    lateinit var assets: WebViewAssetLoader
    /** A page asked for by a notification or widget while the first start copies the reader's data (Migrate.kt). */
    private var startHash: String? = null
    var pendingText: String? = null
    var pendingBytes: ByteArray? = null
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    /** A "Near me" request waiting for the Android location prompt. */
    private var geoPending: Pair<String, GeolocationPermissions.Callback>? = null
    /** Android 12+: the system launch screen stays up until the page has put its own splash in the same place. */
    @Volatile private var holdLaunch = Build.VERSION.SDK_INT >= 31

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        packs = Packs(applicationContext)
        assets = WebViewAssetLoader.Builder().setDomain(Migrate.HOST)
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        ReadAloud.page = java.lang.ref.WeakReference(this)
        web = WebView(this).apply {
            setBackgroundColor(0xFF0B0C10.toInt())
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false   // the page is served over https by the asset loader; file:///android_asset/ still works
            settings.textZoom = 100
            settings.setGeolocationEnabled(true)
            isHapticFeedbackEnabled = true
            webViewClient = Client(this@MainActivity)
            webChromeClient = Chrome()
            addJavascriptInterface(Bridge(this@MainActivity), "HCCApp")
        }
        val root = FrameLayout(this).apply { setBackgroundColor(0xFF0B0C10.toInt()); addView(web) }
        setContentView(root)
        holdLaunchScreen(root)
        edgeToEdge(root)
        backHandling()
        startHash = hashOf(intent)
        // a page restored after Android closed the app comes back only if it is already on the new origin
        val restored = state != null && startHash == null && Migrate.moved(this) &&
            web.restoreState(state)?.currentItem?.url?.startsWith(Migrate.HOME) == true
        if (!restored) startPage()
        Daily.schedule(this)
        Updater.checkOnStart(this)
    }

    /** Open the page: on its own origin, or first copy the reader's data there (Migrate.kt). If the copy failed,
     *  the page opens where the data still is, and the copy is tried again next start. */
    fun startPage(fallback: Boolean = false) {
        val tail = startHash?.let { "#$it" } ?: ""
        web.loadUrl(when { fallback -> Migrate.FALLBACK + tail; Migrate.moved(this) -> Migrate.HOME + tail; else -> Migrate.OLD })
    }

    private fun holdLaunchScreen(root: FrameLayout) {
        if (!holdLaunch) return
        root.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (holdLaunch) return false
                root.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
        root.postDelayed({ holdLaunch = false }, 1500)   // never longer than this, even if the page does not answer
    }

    /** Called by the page (Bridge.splashReady) once its splash is in place. */
    fun releaseLaunchScreen() { holdLaunch = false }

    /** From Android 15 the app draws behind the status and navigation bars: keep the page clear of them and of the keyboard. */
    private fun edgeToEdge(root: FrameLayout) {
        if (Build.VERSION.SDK_INT < 35) return   // older versions lay the page out between the bars themselves
        root.setOnApplyWindowInsetsListener { v, ins ->
            val bars = ins.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val ime = ins.getInsets(WindowInsets.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            WindowInsets.CONSUMED
        }
    }

    /** Back closes what is open in the page first (sheets, the reader, menus), then leaves. */
    private fun backHandling() {
        if (Build.VERSION.SDK_INT >= 33)
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { goBack() }
    }

    @Deprecated("Android 12 and older")
    override fun onBackPressed() = goBack()

    private var entry = 0   // the history index of the page the native app opened (onNewIntent); 0 on a fresh start
    private fun goBack() {
        web.evaluateJavascript(BACK_JS) { v ->
            if (v != null && v.contains("h")) return@evaluateJavascript
            // opened from the native app: back past the page it opened returns there, not through older web history
            val atEntry = intent.getBooleanExtra("native", false) && web.copyBackForwardList().currentIndex <= entry
            if (web.canGoBack() && !atEntry) web.goBack() else finish()
        }
    }

    /* Without these the page never learns it went to the background: it could not save reading progress there,
       and its timers (carousels, backups) kept running while the app was hidden. */
    override fun onPause() {
        web.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        web.onResume()
    }

    override fun onDestroy() {
        (web.parent as? android.view.ViewGroup)?.removeView(web)
        web.destroy()
        super.onDestroy()
    }

    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i)
        setIntent(i)
        hashOf(i)?.let { entry = web.copyBackForwardList().currentIndex + 1; startHash = it; web.evaluateJavascript("location.hash='$it'", null) }
    }

    fun askNotify() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0)
            runOnUiThread { requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), REQ_NOTIFY) }
    }

    fun haptic(strong: Boolean) = runOnUiThread {
        web.performHapticFeedback(if (strong) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun openExternal(u: Uri): Boolean {
        if (u.scheme == "file" || u.host == Migrate.HOST) return false
        try { startActivity(Intent(Intent.ACTION_VIEW, u)) } catch (_: Exception) { }
        return true
    }

    /** Call a function in the page with a JSON argument (from any thread). */
    fun js(fn: String, json: String) = runOnUiThread {
        web.evaluateJavascript("window.$fn&&window.$fn($json)", null)
    }

    /** <input type="file"> in the page: lets the reader pick a backup or a Bible edition to import. */
    inner class Chrome : WebChromeClient() {
        override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
            fileCallback?.onReceiveValue(null)
            fileCallback = cb
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, p.mode == FileChooserParams.MODE_OPEN_MULTIPLE)
            return try { startActivityForResult(i, REQ_OPEN); true } catch (_: Exception) { fileCallback = null; false }
        }

        /** Pilgrim mode "Near me": the page asks for one position. Android's own prompt appears only now, the
         *  first time; the answer is never remembered by the WebView (retain = false), and nothing is stored or sent. */
        override fun onGeolocationPermissionsShowPrompt(origin: String, cb: GeolocationPermissions.Callback) {
            if (checkSelfPermission(COARSE) == 0) { cb.invoke(origin, true, false); return }
            geoPending?.let { it.second.invoke(it.first, false, false) }
            geoPending = origin to cb
            requestPermissions(arrayOf(COARSE), REQ_LOC)
        }

        override fun onGeolocationPermissionsHidePrompt() { geoPending = null }
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<String>, res: IntArray) {
        super.onRequestPermissionsResult(req, perms, res)
        if (req != REQ_LOC) return
        val ok = res.isNotEmpty() && res[0] == 0
        geoPending?.let { it.second.invoke(it.first, ok, false) }
        geoPending = null
    }

    @Deprecated("startActivityForResult is enough for a single WebView activity")
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == REQ_OPEN) {
            val clip = data?.clipData
            val uris = if (res != RESULT_OK) null else if (clip != null) Array(clip.itemCount) { clip.getItemAt(it).uri } else data?.data?.let { arrayOf(it) }
            fileCallback?.onReceiveValue(uris)
            fileCallback = null
            return
        }
        if (req == REQ_SYNC) {
            if (res == RESULT_OK && data?.data != null) { Sync.chosen(this, data.data!!); js("HCCSyncPicked", "null") }
            return
        }
        if (req == REQ_SAVE && res == RESULT_OK && data?.data != null && (pendingText != null || pendingBytes != null)) {
            try {
                contentResolver.openOutputStream(data.data!!)!!.use { it.write(pendingBytes ?: pendingText!!.toByteArray()) }
                Toast.makeText(this, getString(R.string.saved), Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(this, getString(R.string.save_failed), Toast.LENGTH_SHORT).show()
            }
        }
        pendingText = null; pendingBytes = null
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        web.saveState(out)
    }
}

private const val BACK_JS = "(function(){function c(s){var e=document.querySelector(s);if(e){e.click();return true}return false}" +
    "if(window.HCCCardOpen&&HCCCardOpen()){HCCCardClose();return 'h';}" +
    "if(window.HCCSourcesOpen&&HCCSourcesOpen()){HCCSourcesClose();return 'h';}" +
    "var ob=document.querySelector('.onb');if(ob){var sk=ob.querySelector('[data-ob]');if(sk)sk.click();return 'h';}" +
    "if(window.HCCBiblePickOpen&&HCCBiblePickOpen()){HCCBiblePickClose();return 'h';}" +
    "if(window.HCCBibleSheetOpen&&HCCBibleSheetOpen()){HCCBibleSheetClose();return 'h';}" +
    "if(window.HCCVerseBarOpen&&HCCVerseBarOpen()){HCCVerseBarClose();return 'h';}" +
    "if(window.HCCReadSetOpen&&HCCReadSetOpen()){HCCReadSetClose();return 'h';}" +
    "var lb=document.getElementById('lb');if(lb&&!lb.hidden){c('#lbClose');return 'h';}" +
    "var b=document.querySelector('.bio');if(b&&!b.hidden){c('.bio-x');return 'h';}" +
    "var np=document.querySelector('.notepop');if(np&&!np.hidden){np.hidden=true;return 'h';}" +
    "var r=document.getElementById('reader');if(r&&!r.hidden){c('#rclose');return 'h';}" +
    "if(document.body.classList.contains('navopen')){document.body.classList.remove('navopen');return 'h';}" +
    "var rs=document.getElementById('results');if(rs&&!rs.hidden){rs.hidden=true;var q=document.getElementById('q');if(q)q.blur();document.body.classList.remove('search-on');return 'h';}" +
    "if(location.hash&&location.hash!=='#home'&&history.length<2){location.hash='home';return 'h';}return '';})()"
