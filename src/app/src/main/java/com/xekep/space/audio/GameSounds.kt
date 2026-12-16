package com.xekep.space.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.annotation.MainThread

/** Static PCM tracks keep rapid events off the frame synthesis path. */
@MainThread
class GameSounds : AutoCloseable {
    private data class Voice(val track: AudioTrack,val frames: Int)
    private val voices = SoundCue.entries.map { cue -> runCatching {
        val pcm = cue.samples()
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RetroAudio.SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size*2).build()
        try {
            check(track.state != AudioTrack.STATE_UNINITIALIZED)
            val bytes=java.nio.ByteBuffer.allocate(pcm.size*2).order(java.nio.ByteOrder.nativeOrder())
            bytes.asShortBuffer().put(pcm)
            check(track.write(bytes.array(),0,bytes.capacity()) == bytes.capacity())
            check(track.state == AudioTrack.STATE_INITIALIZED)
            track.setVolume(.35f)
            Voice(track,pcm.size)
        } catch (error: Exception) { track.release(); throw error }
    }.getOrNull() }
    private val engine=EngineSound()
    private var focusAvailable=true
    internal val isEnginePlaying get()=engine.isPlaying
    private var foreground = false
    private var closed = false
    var enabled = true
        set(value) { field = value; if (!value && !closed) stop() }
    var retro = false
    internal var lastPlayedRetro: Boolean? = null; private set

    private fun Voice.active() = track.playState == AudioTrack.PLAYSTATE_PLAYING && track.playbackHeadPosition < frames

    fun setForeground(value: Boolean) {
        if (closed) return
        foreground = value
        if (!value) stop()
    }

    private fun stop() {
        voices.forEach { it?.track?.stop() }
        engine.silence()
    }

    fun setAudioFocusAvailable(value: Boolean) {
        focusAvailable=value
        if (!value && !closed) engine.silence()
    }
    fun updateEngine(rocket: Boolean, thrust: Float) {
        if (closed) return
        if (!enabled || !foreground || !focusAvailable) { engine.silence(); return }
        engine.update(rocket,thrust,retro)
    }

    fun play(hit: Boolean) = play(if (hit) SoundCue.Impact else SoundCue.Intercept)

    internal fun play(cue: SoundCue) {
        if (closed || !enabled || !foreground) return
        val effect=if (!retro) cue else when (cue) {
            SoundCue.Supernova,SoundCue.Impact -> SoundCue.RetroHit
            else -> SoundCue.RetroClick
        }
        val voice=voices[effect.ordinal] ?: return
        if (voice.active() || (effect==SoundCue.RetroClick && voices[SoundCue.RetroHit.ordinal]?.active()==true)) return
        voice.track.stop()
        voice.track.reloadStaticData()
        voice.track.play()
        lastPlayedRetro = retro
    }

    override fun close() {
        if (closed) return
        setForeground(false)
        closed = true
        engine.close()
        voices.forEach { it?.track?.release() }
    }
}
