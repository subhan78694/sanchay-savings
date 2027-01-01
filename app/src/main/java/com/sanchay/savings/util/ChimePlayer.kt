package com.sanchay.savings.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes a soft, pleasant two-note emerald chime via AudioTrack without
 * requiring bundled audio asset files. Muted by default via user preferences.
 */
object ChimePlayer {
    suspend fun playMilestoneChime() = withContext(Dispatchers.Default) {
        runCatching {
            val sampleRate = 22_050
            val durationSec = 0.55
            val numSamples = (sampleRate * durationSec).toInt()
            val samples = ShortArray(numSamples)

            val note1Freq = 587.33 // D5
            val note2Freq = 880.00 // A5

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val tone1 = sin(2.0 * PI * note1Freq * t) * exp(-t * 7.5)
                val tone2 = if (t > 0.11) {
                    val t2 = t - 0.11
                    sin(2.0 * PI * note2Freq * t2) * exp(-t2 * 6.5)
                } else 0.0
                val attack = (t / 0.012).coerceIn(0.0, 1.0)
                val value = (tone1 * 0.45 + tone2 * 0.55) * attack * 0.25
                samples[i] = (value * Short.MAX_VALUE).toInt().coerceIn(
                    Short.MIN_VALUE.toInt(),
                    Short.MAX_VALUE.toInt()
                ).toShort()
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((durationSec * 1000).toLong() + 80L)
            track.stop()
            track.release()
        }
    }
}
