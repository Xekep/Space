package com.xekep.space.audio

import kotlin.math.*
import kotlin.random.Random

/** Short, deterministic mono cues with no DC offset at the loop boundaries. */
internal enum class SoundCue(val durationMs: Int) {
    Intercept(160), Impact(320), Orbit(440), Supernova(940), RetroClick(90), RetroHit(90);

    fun samples(): ShortArray {
        if (this==RetroClick || this==RetroHit) return RetroAudio.event(this==RetroHit)
        val rate=RetroAudio.SAMPLE_RATE
        val count=durationMs*rate/1000
        val random=Random(178)
        var rumble=0.0
        return ShortArray(count) { i ->
            val t=i.toDouble()/rate
            val u=i.toDouble()/(count-1)
            val envelope=min(1.0,t/.005)*(1-u).pow(2)
            val sample=when (this) {
                Orbit -> .42*sin(2*PI*440*t)+.26*sin(2*PI*660*t)+.18*sin(2*PI*880*t)
                Intercept -> .58*sin(2*PI*(920*t-1850*t*t))+.22*sin(2*PI*1320*t)
                else -> {
                    val pitch=if (this==Supernova) 48 else 94
                    rumble=.89*rumble+.11*random.nextDouble(-1.0,1.0)
                    .47*sin(2*PI*(pitch*t+3*(1-exp(-t*21))))+1.45*rumble
                }
            }
            (sample.coerceIn(-1.0,1.0)*envelope*29000).roundToInt().toShort()
        }
    }
}
