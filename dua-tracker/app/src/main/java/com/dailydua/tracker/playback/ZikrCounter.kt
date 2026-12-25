package com.dailydua.tracker.playback

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.mutableStateMapOf
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.dailydua.tracker.MainActivity
import com.dailydua.tracker.data.Adhkar.TASBIH

/** Counts for the zikr being recited, shared by the sheet and the screen-off counter. */
object ZikrCounter {
    private val counts = mutableStateMapOf<String, Int>()

    fun count(id: String) = counts[id] ?: 0
    fun reset(id: String) { counts.remove(id); keep(id) }

    private var saved: android.content.SharedPreferences? = null

    /** Brings back the free tasbih count, so a long count is not lost if the phone closes the app. */
    fun restore(context: Context) {
        if (saved != null) return
        saved = context.applicationContext.getSharedPreferences("zikr", Context.MODE_PRIVATE)
        saved!!.getInt(TASBIH, 0).takeIf { it > 0 }?.let { counts[TASBIH] = it }
    }

    private fun keep(id: String) {
        if (id == TASBIH) saved?.edit()?.putInt(TASBIH, count(id))?.apply()
    }

    /** Adds one. Returns false once the total is reached, so extra presses never overrun. */
    fun add(id: String, total: Int): Boolean {
        val n = count(id)
        if (n >= total) return false
        counts[id] = n + 1
        keep(id)
        return true
    }
}

/**
 * Lets volume down count while the screen is off or locked. Android sends no key presses to apps then,
 * but the key still moves the media volume while something plays. So this plays a silent track, counts
 * each step down, and puts the volume straight back. (A remote-volume media session looks neater, but
 * Android 13 and later skip those unless the app is casting.) While the screen is on and unlocked it
 * lets go, and volume works as usual. It runs only while a counter is open.
 */
class ZikrCounterService : Service() {
    private var id = ""
    private var total = 0
    private var title = ""
    private var session: MediaSession? = null
    private var silence: AudioTrack? = null
    private var wake: PowerManager.WakeLock? = null
    private var lastKey = 0L
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private var original = -1 // volume before listening, -1 while not listening
    private var base = 0 // volume that every counted press returns to

    private var lastCheck = 0L
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val watch = object : Runnable {
        override fun run() {
            check()
            if (original >= 0) handler.postDelayed(this, CHECK_MS)
        }
    }

    /**
     * Turns volume steps into counts and puts the volume back. Reading the volume here, rather than
     * waiting for Android's volume broadcast, keeps presses from being merged when the phone is busy.
     */
    private fun check() {
        if (original < 0) return
        val time = SystemClock.elapsedRealtime()
        val stalled = time - lastCheck > 250
        lastCheck = time
        val now = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (now > base) { // volume up still works
            base = now
            original = now
        } else if (now < base) {
            val steps = base - now
            setVolume(base)
            // A held key repeats quickly; those repeats are not separate presses. After a stall, several
            // steps are several presses.
            val held = time - lastKey < 120
            lastKey = time
            repeat(if (stalled) steps else if (held) 0 else 1) { press() }
        }
    }

    private val volume = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = check()
    }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = update()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Zikr counter", NotificationManager.IMPORTANCE_LOW),
        )
        session = MediaSession(this, "zikr").apply {
            setPlaybackState(PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING, 0L, 1f).build())
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screen, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        ContextCompat.registerReceiver(
            this, volume, IntentFilter("android.media.VOLUME_CHANGED_ACTION"), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        id = intent?.getStringExtra("id").orEmpty()
        total = intent?.getIntExtra("total", 0) ?: 0
        title = intent?.getStringExtra("title").orEmpty()
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        runCatching { ServiceCompat.startForeground(this, NOTIFICATION, notification(), type) }.onFailure { stopSelf() }
        update()
        return START_NOT_STICKY
    }

    private fun update() {
        val off = !getSystemService(PowerManager::class.java).isInteractive ||
            getSystemService(KeyguardManager::class.java).isKeyguardLocked
        if (off && ZikrCounter.count(id) < total) listen() else { check(); release() }
    }

    private fun listen() {
        if (original >= 0) return
        original = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        // At zero there is no step down to notice, so sit one above it until counting ends.
        base = original.coerceAtLeast(1)
        if (base != original) setVolume(base)
        lastCheck = SystemClock.elapsedRealtime()
        session?.isActive = true
        startSilence()
        wake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dailydua:zikr").apply { acquire(60 * 60 * 1000L) }
        handler.post(watch)
    }

    private fun release() {
        handler.removeCallbacks(watch)
        if (original >= 0) {
            val back = original
            original = -1
            if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) != back) setVolume(back)
        }
        session?.isActive = false
        silence?.run { runCatching { stop() }; release() }
        silence = null
        wake?.run { if (isHeld) release() }
        wake = null
    }

    private fun setVolume(level: Int) {
        // Do Not Disturb can refuse this; counting carries on without it.
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0) }
    }

    private fun press() {
        if (!ZikrCounter.add(id, total)) return
        buzz(ZikrCounter.count(id) >= total)
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION, notification())
        if (ZikrCounter.count(id) >= total) release()
    }

    private fun buzz(finished: Boolean) {
        val effect = if (finished) VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 320), -1)
        else VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE)
        @Suppress("DEPRECATION")
        (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).vibrate(
            effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
        )
    }

    private fun startSilence() = runCatching {
        val rate = 8000
        val data = ShortArray(rate)
        silence = AudioTrack.Builder()
            .setAudioAttributes(MEDIA)
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(data.size * 2)
            .build().apply {
                write(data, 0, data.size)
                setLoopPoints(0, data.size, -1)
                play()
            }
    }

    private fun notification(): Notification {
        val n = ZikrCounter.count(id)
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(com.dailydua.tracker.R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(if (n >= total) "Done, all $total" else "$n of $total \u00b7 volume down counts with the screen off")
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screen) }
        runCatching { unregisterReceiver(volume) }
        release()
        session?.release()
        session = null
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) = stopSelf()

    companion object {
        private const val CHANNEL = "zikr_counter"
        private const val NOTIFICATION = 4101
        private const val CHECK_MS = 40L
        private val MEDIA: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()

        fun start(context: Context, id: String, title: String, total: Int) {
            runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, ZikrCounterService::class.java).putExtra("id", id).putExtra("title", title).putExtra("total", total),
                )
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ZikrCounterService::class.java))
        }
    }
}
