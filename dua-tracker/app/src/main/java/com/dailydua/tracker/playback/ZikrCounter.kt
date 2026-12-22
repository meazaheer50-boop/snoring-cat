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
import android.media.AudioTrack
import android.media.VolumeProvider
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

/** Counts for the zikr being recited, shared by the sheet and the screen-off counter. */
object ZikrCounter {
    private val counts = mutableStateMapOf<String, Int>()

    fun count(id: String) = counts[id] ?: 0
    fun reset(id: String) { counts.remove(id) }

    /** Adds one. Returns false once the total is reached, so extra presses never overrun. */
    fun add(id: String, total: Int): Boolean {
        val n = count(id)
        if (n >= total) return false
        counts[id] = n + 1
        return true
    }
}

/**
 * Lets volume down count while the screen is off or locked. Android hands volume keys to an app then
 * only through a media session that owns its volume, so this holds one, with a silent track so the
 * phone keeps it running. While the screen is on and unlocked it lets go, and volume works as usual.
 * It runs only while a counter is open and stops when the user leaves the app.
 */
class ZikrCounterService : Service() {
    private var id = ""
    private var total = 0
    private var title = ""
    private var session: MediaSession? = null
    private var silence: AudioTrack? = null
    private var wake: PowerManager.WakeLock? = null
    private var lastKey = 0L
    private var down = false
    private var releases = false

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
        if (off && total > 0) listen() else release()
    }

    private fun listen() {
        val s = session ?: return
        if (s.isActive) return
        s.setPlaybackToRemote(object : VolumeProvider(VOLUME_CONTROL_RELATIVE, 100, 50) {
            override fun onAdjustVolume(direction: Int) {
                android.util.Log.w("ZikrCounter", "volume direction=$direction")
                if (direction == 0) { // the key was let go
                    releases = true
                    down = false
                    return
                }
                if (direction > 0) return
                // A held key repeats: once 0.5 s in, then quickly. Only the first press counts. Phones
                // that never report letting go fall back to ignoring just the quick repeats.
                val now = SystemClock.elapsedRealtime()
                val held = if (releases) down && now - lastKey < 700 else now - lastKey < 120
                down = true
                lastKey = now
                if (!held) press()
            }
        })
        s.isActive = true
        startSilence()
        wake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dailydua:zikr").apply { acquire(60 * 60 * 1000L) }
    }

    private fun release() {
        session?.run { if (isActive) { isActive = false; setPlaybackToLocal(MEDIA) } }
        silence?.run { runCatching { stop() }; release() }
        silence = null
        wake?.run { if (isHeld) release() }
        wake = null
    }

    private fun press() {
        if (!ZikrCounter.add(id, total)) return
        buzz(ZikrCounter.count(id) >= total)
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION, notification())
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
        release()
        session?.release()
        session = null
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) = stopSelf()

    companion object {
        private const val CHANNEL = "zikr_counter"
        private const val NOTIFICATION = 4101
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
