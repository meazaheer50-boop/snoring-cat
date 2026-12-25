package com.dailydua.tracker.playback

import com.dailydua.tracker.data.Dua
import com.dailydua.tracker.platform.AppContext
import com.dailydua.tracker.platform.assetUrl
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioPlayerDelegateProtocol
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionModeSpokenAudio
import platform.AVFAudio.setActive
import platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import platform.darwin.NSObject
import kotlin.math.pow

/**
 * Plays the bundled recordings. Same functions as the Android player, so the screens do not know the
 * difference. Audio goes on with the screen locked, with controls on the lock screen.
 */
object PlayerHub {
    data class PState(
        val mediaId: String? = null,
        val isPlaying: Boolean = false,
        val positionMs: Long = 0,
        val durationMs: Long = 0,
        val queueIds: List<String> = emptyList(),
        val index: Int = 0,
        val repeatAll: Boolean = false,
        /** How many times the queue plays; 0 means forever. */
        val rounds: Int = 1,
        val round: Int = 1,
        val hasNext: Boolean = false,
        val hasPrevious: Boolean = false,
    )

    private val _state = MutableStateFlow(PState())
    val state: StateFlow<PState> = _state.asStateFlow()

    private val scope = MainScope()
    private var started = false
    private var player: AVAudioPlayer? = null
    private var queue: List<Dua> = emptyList()
    private var index = 0
    private var rounds = 1
    private var round = 1
    private var level = 0f

    private val ended = object : NSObject(), AVAudioPlayerDelegateProtocol {
        override fun audioPlayerDidFinishPlaying(player: AVAudioPlayer, successfully: Boolean) {
            if (player === this@PlayerHub.player) trackEnded()
        }
    }

    fun init(context: AppContext) {
        if (started) return
        started = true
        lockScreenControls()
        scope.launch {
            var tick = 0
            while (true) {
                val playing = player?.playing == true
                measure(playing)
                if (tick++ % 6 == 0 || !playing) refresh()
                delay(if (playing) 40 else 250)
            }
        }
    }

    /** The background moves with the voice, so read how loud it is now. */
    private fun measure(playing: Boolean) {
        val p = player
        val target = if (!playing || p == null) 0f else {
            p.updateMeters()
            (10f.pow(p.averagePowerForChannel(0u) / 20f) * 3f - 0.1f).coerceIn(0f, 1f)
        }
        level = if (target > level) level + (target - level) * 0.5f else level * 0.9f
        if (level < 0.001f) level = 0f
        if (AudioLevel.level != level) AudioLevel.level = level
    }

    private fun refresh() {
        val p = player
        _state.value = PState(
            mediaId = queue.getOrNull(index)?.id,
            isPlaying = p?.playing == true,
            positionMs = ((p?.currentTime ?: 0.0) * 1000).toLong(),
            durationMs = ((p?.duration ?: 0.0) * 1000).toLong(),
            queueIds = queue.map { it.id },
            index = index,
            rounds = rounds,
            round = round,
            hasNext = index < queue.lastIndex,
            hasPrevious = index > 0,
        )
    }

    private fun load(i: Int, startMs: Long, play: Boolean) {
        player?.stop()
        index = i
        val url = queue.getOrNull(i)?.audioAsset?.let { assetUrl("audio/$it") }
        player = url?.let { AVAudioPlayer(it, null) }?.apply {
            delegate = ended
            meteringEnabled = true
            prepareToPlay()
            currentTime = startMs / 1000.0
        }
        if (play) start()
        changed()
    }

    private fun start() {
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryPlayback, AVAudioSessionModeSpokenAudio, 0u, null)
        session.setActive(true, null)
        player?.play()
    }

    private fun trackEnded() {
        when {
            index < queue.lastIndex -> load(index + 1, 0, true)
            rounds == 0 || round < rounds -> { round++; load(0, 0, true) }
            else -> changed()
        }
    }

    /** Tells the screens and the lock screen. */
    private fun changed() {
        refresh()
        val p = player
        val dua = queue.getOrNull(index)
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = if (p == null || dua == null) null else mapOf(
            MPMediaItemPropertyTitle to dua.title,
            MPMediaItemPropertyArtist to dua.tag,
            MPMediaItemPropertyPlaybackDuration to p.duration,
            MPNowPlayingInfoPropertyElapsedPlaybackTime to p.currentTime,
            MPNowPlayingInfoPropertyPlaybackRate to if (p.playing) 1.0 else 0.0,
        )
    }

    private fun lockScreenControls() {
        val center = MPRemoteCommandCenter.sharedCommandCenter()
        fun on(command: platform.MediaPlayer.MPRemoteCommand, action: () -> Unit) {
            command.addTargetWithHandler { action(); MPRemoteCommandHandlerStatusSuccess }
        }
        on(center.playCommand) { if (player?.playing != true) toggle() }
        on(center.pauseCommand) { if (player?.playing == true) toggle() }
        on(center.togglePlayPauseCommand) { toggle() }
        on(center.nextTrackCommand) { next() }
        on(center.previousTrackCommand) { previous() }
        center.changePlaybackPositionCommand.addTargetWithHandler { event ->
            (event as? MPChangePlaybackPositionCommandEvent)?.let { seekTo((it.positionTime * 1000).toLong()) }
            MPRemoteCommandHandlerStatusSuccess
        }
    }

    fun hasAudio(context: AppContext, dua: Dua): Boolean = dua.audioAsset?.let { assetUrl("audio/$it") } != null

    /** Length of a bundled recording, read from the file so it can be shown before playback starts. */
    fun assetDurationMs(context: AppContext, dua: Dua): Long {
        val asset = dua.audioAsset ?: return 0
        val url = assetUrl("audio/$asset") ?: return 0
        return (AVAudioPlayer(url, null).duration * 1000).toLong()
    }

    /** Plays [duas] one after another, starting at [startIndex]. */
    fun playQueue(duas: List<Dua>, startIndex: Int = 0, startMs: Long = 0) {
        if (duas.isEmpty()) return
        round = 1
        queue = duas
        load(startIndex.coerceIn(0, duas.lastIndex), startMs, true)
    }

    fun playDua(dua: Dua, startMs: Long = 0) = playQueue(listOf(dua), 0, startMs)

    /** Seek inside [dua] if it is the current track, otherwise start it at [positionMs]. */
    fun playFrom(dua: Dua, positionMs: Long) {
        if (queue.getOrNull(index)?.id == dua.id && player != null) {
            player?.currentTime = positionMs / 1000.0
            start()
            changed()
        } else {
            playDua(dua, positionMs)
        }
    }

    fun toggle() {
        val p = player ?: return
        if (p.playing) p.pause() else start()
        changed()
    }

    /** Stops and empties the player, so the mini player and the lock screen controls go away. */
    fun close() {
        player?.stop()
        player = null
        queue = emptyList()
        index = 0
        changed()
        AVAudioSession.sharedInstance().setActive(false, null)
    }

    fun next() { if (index < queue.lastIndex) load(index + 1, 0, player?.playing == true) }
    fun previous() { if (index > 0) load(index - 1, 0, player?.playing == true) }
    fun seekTo(ms: Long) { player?.currentTime = ms / 1000.0; changed() }

    /** Play the queue [count] times (0 = forever, 1 = once). */
    fun setRounds(count: Int) {
        rounds = count.coerceAtLeast(0)
        if (rounds != 0 && round > rounds) round = rounds
        refresh()
    }
}
