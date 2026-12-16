package org.hcc.history

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.json.JSONArray
import org.json.JSONObject
import java.lang.ref.WeakReference
import java.util.Locale

/**
 * Listen with the screen off (roadmap P1-02). The page hands over the verses of the chapter being read and of the rest
 * of the book; this foreground service reads them one by one with the device's text-to-speech, so reading goes on
 * when the screen is off or another app is in front. The page is told which verse is being read (to highlight it) and
 * when the queue ends (to fetch the next book). Nothing leaves the device: the system's own speech engine is used.
 */
class ReadAloud : Service(), TextToSpeech.OnInitListener {
    companion object {
        private const val CH = "listen"
        private const val NID = 7301
        /** what is being read: [label, text] per verse, with the chapter and verse for the page */
        @Volatile var queue: Queue = Queue(emptyList())
        @Volatile var playing = false
        @Volatile var rate = 1f
        @Volatile var voice: String? = null
        @Volatile var lang = "en"
        @Volatile var labels = arrayOf("Pause", "Play", "Stop")
        var page: WeakReference<MainActivity>? = null
        private var self: WeakReference<ReadAloud>? = null

        fun send(c: Context, action: String) {
            val i = Intent(c, ReadAloud::class.java).setAction(action)
            if (action == "play" && Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
        }
        /** the voices the engine offers for a language, as JSON [[name, locale]] (empty until the engine is ready) */
        fun voices(prefix: String): String {
            val t = self?.get()?.tts ?: return "[]"
            val a = JSONArray()
            try { t.voices?.filter { !it.isNetworkConnectionRequired && it.locale.toLanguageTag().startsWith(prefix) }?.sortedBy { it.name }
                ?.forEach { a.put(JSONArray().put(it.name).put(it.locale.toLanguageTag())) } } catch (_: Exception) { }
            return a.toString()
        }
        fun state(): String = JSONObject().put("on", self?.get() != null).put("playing", playing).put("i", queue.i).toString()
        /** for the native Bible: the place of each item ([chapter, verse]), the item being read, and whether reading is on */
        @Volatile var where: List<IntArray> = emptyList()
        @Volatile var book = ""
        val at = androidx.compose.runtime.mutableIntStateOf(-1)
        val on = androidx.compose.runtime.mutableStateOf(false)
        val isPlaying = androidx.compose.runtime.mutableStateOf(false)
        private val ui = Handler(Looper.getMainLooper())
        internal fun tell(ev: String, i: Int) {
            ui.post { when (ev) { "at" -> { at.intValue = i; on.value = true; isPlaying.value = true }; "play" -> isPlaying.value = true; "stop", "end", "error" -> { on.value = false; isPlaying.value = false; at.intValue = -1 } } }
            page?.get()?.js("HCCListen&&HCCListen._nat", JSONObject().put("ev", ev).put("i", i).toString())
        }
    }

    /** the verses to read and where we are; pure, so it can be unit-tested */
    class Queue(val items: List<Array<String>>, var i: Int = 0) {
        val size get() = items.size
        fun text(k: Int): String? = items.getOrNull(k)?.getOrNull(1)
        fun label(k: Int): String = items.getOrNull(k)?.getOrNull(0) ?: ""
        companion object {
            /** {"items":[[label,text],...],"from":n} */
            fun parse(json: String): Queue {
                val o = JSONObject(json); val a = o.getJSONArray("items")
                val l = ArrayList<Array<String>>(a.length())
                for (k in 0 until a.length()) { val x = a.getJSONArray(k); l.add(arrayOf(x.optString(0), x.optString(1))) }
                return Queue(l, o.optInt("from", 0).coerceIn(0, maxOf(0, l.size - 1)))
            }
        }
    }

    private var tts: TextToSpeech? = null
    private var ready = false
    private val main = Handler(Looper.getMainLooper())
    private var focus: AudioFocusRequest? = null
    private var wake: PowerManager.WakeLock? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        self = WeakReference(this)
        tts = TextToSpeech(applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) { tell("error", queue.i); stopAll(); return }
        ready = true
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { id?.toIntOrNull()?.let { tell("at", it) } }
            override fun onDone(id: String?) { main.post { val k = id?.toIntOrNull() ?: return@post; if (playing && k == queue.i) next() } }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { main.post { if (playing) next() } }
        })
        if (playing) speak()
    }

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        when (i?.action) {
            "play" -> { playing = true; foreground(); if (ready) speak() }
            "pause" -> pause()
            "resume" -> { playing = true; foreground(); if (ready) speak() }
            "toggle" -> if (playing) pause() else { playing = true; foreground(); if (ready) speak(); tell("play", queue.i) }
            "stop" -> { tell("stop", queue.i); stopAll() }
            else -> if (!playing) stopAll()
        }
        return START_NOT_STICKY
    }

    private fun speak() {
        val t = tts ?: return
        val text = queue.text(queue.i)
        if (text == null) { playing = false; tell("end", queue.i); stopAll(); return }
        if (!takeFocus()) { pause(); return }
        t.setSpeechRate(rate)
        val v = voice?.let { n -> try { t.voices?.firstOrNull { it.name == n } } catch (_: Exception) { null } }
        if (v != null) t.voice = v else t.language = Locale.forLanguageTag(lang)
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, queue.i.toString())
        notifyNow()
    }

    private fun next() { queue.i++; speak() }

    private fun pause() {
        ui.post { isPlaying.value = false }
        playing = false; tts?.stop(); dropFocus(); unlock()
        tell("pause", queue.i); notifyNow()
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_DETACH)
    }

    private fun stopAll() {
        playing = false; tts?.stop(); dropFocus(); unlock()
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel(NID)
        stopSelf()
    }

    override fun onDestroy() {
        tts?.shutdown(); tts = null; ready = false; playing = false; dropFocus(); unlock()
        if (self?.get() === this) self = null
        super.onDestroy()
    }

    override fun onTaskRemoved(root: Intent?) { tell("stop", queue.i); stopAll() }

    /* ---------- audio focus: another app playing pauses the reading ---------- */
    private val onFocus = AudioManager.OnAudioFocusChangeListener { f -> if (f < 0) main.post { if (playing) pause() } }
    private fun takeFocus(): Boolean {
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        lock()
        if (Build.VERSION.SDK_INT >= 26) {
            val r = focus ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setOnAudioFocusChangeListener(onFocus).build().also { focus = it }
            return am.requestAudioFocus(r) != AudioManager.AUDIOFOCUS_REQUEST_FAILED
        }
        @Suppress("DEPRECATION")
        return am.requestAudioFocus(onFocus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) != AudioManager.AUDIOFOCUS_REQUEST_FAILED
    }
    private fun dropFocus() {
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= 26) focus?.let { am.abandonAudioFocusRequest(it) }
        else @Suppress("DEPRECATION") am.abandonAudioFocus(onFocus)
    }

    /* the CPU stays awake between verses while reading, and only then */
    private fun lock() {
        if (wake?.isHeld == true) return
        wake = (getSystemService(POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hcc:listen").apply { setReferenceCounted(false); acquire(30 * 60 * 1000L) }
    }
    private fun unlock() { try { if (wake?.isHeld == true) wake?.release() } catch (_: Exception) { } }

    /* ---------- the notification: what is being read, with pause and stop ---------- */
    private fun build(): Notification {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CH) == null)
            nm.createNotificationChannel(NotificationChannel(CH, labels.getOrElse(3) { "Listening" }, NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CH) else @Suppress("DEPRECATION") Notification.Builder(this)
        fun pi(a: String, n: Int) = PendingIntent.getService(this, n, Intent(this, ReadAloud::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val open = PendingIntent.getActivity(this, 0, Intent(this, NativeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        @Suppress("DEPRECATION")
        return b.setSmallIcon(R.drawable.ic_stat).setContentTitle(queue.label(queue.i)).setContentIntent(open).setOngoing(playing).setOnlyAlertOnce(true)
            .setShowWhen(false).setCategory(Notification.CATEGORY_TRANSPORT).setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(Notification.Action.Builder(null, if (playing) labels[0] else labels[1], pi("toggle", 1)).build())
            .addAction(Notification.Action.Builder(null, labels[2], pi("stop", 2)).build())
            .setStyle(Notification.MediaStyle().setShowActionsInCompactView(0, 1))
            .build()
    }
    private fun foreground() {
        val n = build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(NID, n)
    }
    private fun notifyNow() = (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(NID, build())
}
