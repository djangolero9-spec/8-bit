package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.sin

/**
 * Lightweight procedural 8-bit chiptune synthesizer using AudioTrack.
 * Generates classic square/triangle retro sound effects in memory with zero external files.
 */
class ChiptuneSoundEngine {

    private val sampleRate = 22050
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile var enabled: Boolean = true
    @Volatile var volume: Float = 0.65f

    fun playTap() {
        playToneSequence(listOf(ToneStep(880f, 38, Wave.SQUARE), ToneStep(1175f, 24, Wave.SQUARE)))
    }

    fun playSelect() {
        playToneSequence(listOf(ToneStep(659f, 40, Wave.SQUARE), ToneStep(988f, 55, Wave.SQUARE)))
    }

    fun playLaunch() {
        playToneSequence(
            listOf(
                ToneStep(523f, 45, Wave.SQUARE),
                ToneStep(659f, 45, Wave.SQUARE),
                ToneStep(784f, 45, Wave.SQUARE),
                ToneStep(1046f, 90, Wave.SQUARE),
            ),
        )
    }

    fun playToggle(active: Boolean) {
        val steps = if (active) {
            listOf(ToneStep(440f, 36, Wave.SQUARE), ToneStep(660f, 48, Wave.SQUARE))
        } else {
            listOf(ToneStep(520f, 36, Wave.TRIANGLE), ToneStep(330f, 48, Wave.TRIANGLE))
        }
        playToneSequence(steps)
    }

    fun playBack() {
        playToneSequence(listOf(ToneStep(523f, 35, Wave.TRIANGLE), ToneStep(349f, 45, Wave.TRIANGLE)))
    }

    fun playError() {
        playToneSequence(listOf(ToneStep(185f, 70, Wave.SQUARE), ToneStep(130f, 110, Wave.SQUARE)))
    }

    fun playBootJingle() {
        playToneSequence(
            listOf(
                ToneStep(523f, 60, Wave.SQUARE),
                ToneStep(1046f, 180, Wave.SQUARE),
            ),
        )
    }

    private fun playToneSequence(steps: List<ToneStep>) {
        if (!enabled || volume <= 0.02f) return
        val currentVol = volume.coerceIn(0f, 1f)
        executor.execute {
            runCatching {
                val totalSamples = steps.sumOf { (sampleRate * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@runCatching
                val pcm = ShortArray(totalSamples)
                var cursor = 0
                val peak = (Short.MAX_VALUE * 0.28f * currentVol).toInt().coerceAtLeast(1)

                for (step in steps) {
                    val count = (sampleRate * step.durationMs) / 1000
                    for (i in 0 until count) {
                        val phase = (i.toDouble() * step.freqHz) / sampleRate
                        val raw = when (step.wave) {
                            Wave.SQUARE -> if (sin(2.0 * Math.PI * phase) >= 0.0) 1.0 else -1.0
                            Wave.TRIANGLE -> {
                                val frac = phase - phase.toLong()
                                4.0 * kotlin.math.abs(frac - 0.5) - 1.0
                            }
                        }
                        // Crisp fast attack / short tail envelope avoids clicks
                        val env = when {
                            i < 40 -> i / 40.0
                            i > count - 120 -> ((count - i) / 120.0).coerceAtLeast(0.0)
                            else -> 1.0
                        }
                        pcm[cursor++] = (raw * peak * env).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = steps.sumOf { it.durationMs }.toLong() + 40L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            }
        }
    }

    fun release() {
        executor.shutdownNow()
    }

    private enum class Wave { SQUARE, TRIANGLE }
    private data class ToneStep(val freqHz: Float, val durationMs: Int, val wave: Wave)
}
