package com.bloombound.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundManager {

    private val sfxExecutor = Executors.newSingleThreadExecutor()
    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
        private set

    private var musicThread: Thread? = null
    @Volatile private var musicRunning = false
    @Volatile private var lastSegmentMs = 0L

    fun setMusicEnabled(enabled: Boolean) {
        musicEnabled = enabled
        if (enabled) startMusic() else stopMusic()
    }

    fun playStartVine() = playChime(392.0, 90, 0.25f)

    fun playDrawSegment(stepIndex: Int) {
        val now = System.currentTimeMillis()
        if (now - lastSegmentMs < 35L) return
        lastSegmentMs = now
        val scale = doubleArrayOf(329.63, 392.0, 440.0, 523.25, 587.33, 659.25)
        playChime(scale[stepIndex % scale.size], 65, 0.16f)
    }

    fun playCloseLoop() {
        playChime(523.25, 130, 0.28f)
        playChime(659.25, 160, 0.26f, delayMs = 45)
    }

    fun playFlowerBloom(count: Int) {
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
        val n = count.coerceIn(1, 4)
        for (i in 0 until n) {
            playChime(notes[i], 240, 0.22f, delayMs = i * 55L)
        }
    }

    fun playDewdropCollect() {
        playChime(880.0, 140, 0.22f, delayMs = 30L)
        playChime(1318.5, 190, 0.20f, delayMs = 85L)
    }

    fun playInvalidPath() = playChime(196.0, 110, 0.22f)

    fun playButtonClick() = playChime(500.0, 45, 0.15f)

    fun playVictory() {
        val chord = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
        chord.forEachIndexed { idx, freq ->
            playChime(freq, 360, 0.24f, delayMs = idx * 80L)
        }
    }

    fun playFailure() {
        playChime(349.23, 180, 0.20f)
        playChime(293.66, 260, 0.20f, delayMs = 130)
    }

    private fun playChime(freqHz: Double, durationMs: Int, amplitude: Float, delayMs: Long = 0L) {
        if (!soundEnabled) return
        sfxExecutor.execute {
            try {
                if (delayMs > 0) Thread.sleep(delayMs)
                if (!soundEnabled) return@execute
                playToneSync(freqHz, durationMs, amplitude)
            } catch (_: InterruptedException) {
            } catch (_: Throwable) {
            }
        }
    }

    private fun playToneSync(freqHz: Double, durationMs: Int, amplitude: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs / 1000).coerceAtLeast(1)
        val buffer = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-4.5 * i.toDouble() / count)
            val sample = sin(2.0 * PI * freqHz * t) * env * amplitude
            buffer[i] = (sample * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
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
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(buffer, 0, buffer.size)
        track.play()
        Thread.sleep(durationMs.toLong() + 15L)
        track.stop()
        track.release()
    }

    private fun startMusic() {
        if (musicRunning) return
        musicRunning = true
        musicThread = Thread {
            val sampleRate = 22050
            val chunkSize = 2048
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSize * 4)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val buffer = ShortArray(chunkSize)
            var sampleIdx = 0L
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var waterLp = 0.0
            var airLp = 0.0

            // Water bubble droplet state
            var bubbleActive = false
            var bubbleStartFreq = 600.0
            var bubblePhase = 0.0
            var bubbleAge = 0
            var bubbleSamples = (sampleRate * 0.032).toInt()
            var nextBubbleSample = (sampleRate * 0.35).toLong()

            // Natural bird chirping state
            var birdActive = false
            var birdStyle = 0 // 0: multi-chirp, 1: FM warble, 2: sweet single tweet
            var birdBaseFreq = 2500.0
            var birdPhase = 0.0
            var birdAge = 0
            var birdChirpsLeft = 0
            var birdChirpLen = (sampleRate * 0.075).toInt()
            var birdGapLen = (sampleRate * 0.06).toInt()
            var nextBirdSample = (sampleRate * 1.1).toLong()

            val fadeInSamples = sampleRate * 1.4

            try {
                track.play()
                while (musicRunning && musicEnabled) {
                    for (i in 0 until chunkSize) {
                        val tSec = sampleIdx.toDouble() / sampleRate
                        val masterFade = (sampleIdx.toDouble() / fadeInSamples).coerceIn(0.0, 1.0)

                        // Soft pink-filtered noise foundation
                        val white = Random.nextDouble(-1.0, 1.0)
                        b0 = 0.997 * b0 + white * 0.029
                        b1 = 0.985 * b1 + white * 0.032
                        b2 = 0.950 * b2 + white * 0.048
                        val pink = (b0 + b1 + b2 + white * 0.015) * 0.36

                        // 1. Natural Flowing Garden Water (warm filtered stream + slow ebb)
                        waterLp += 0.12 * (pink - waterLp)
                        val waterLfo = 0.72 + 0.28 * sin(2.0 * PI * 0.14 * tSec)
                        val waterSample = waterLp * 0.030 * waterLfo

                        // 2. Very Light Air / Leaf Breeze (whisper-soft bandpass drift)
                        airLp += 0.22 * ((pink - waterLp) - airLp)
                        val airLfo = 0.65 + 0.35 * sin(2.0 * PI * 0.075 * tSec)
                        val airSample = airLp * 0.015 * airLfo

                        // 3. Delicate Water Droplets & Stream Bubbles
                        if (sampleIdx >= nextBubbleSample && !bubbleActive) {
                            bubbleActive = true
                            bubbleStartFreq = 480.0 + Random.nextDouble(560.0)
                            bubblePhase = 0.0
                            bubbleAge = 0
                            bubbleSamples = (sampleRate * (0.024 + Random.nextDouble(0.022))).toInt()
                            nextBubbleSample = sampleIdx + (sampleRate * (0.24 + Random.nextDouble(0.50))).toLong()
                        }

                        var dropletSample = 0.0
                        if (bubbleActive) {
                            val u = bubbleAge.toDouble() / bubbleSamples
                            val instFreq = bubbleStartFreq * (1.0 + 1.05 * u)
                            bubblePhase += 2.0 * PI * instFreq / sampleRate
                            val env = sin(PI * u) * exp(-1.2 * u)
                            dropletSample = sin(bubblePhase) * 0.014 * env
                            bubbleAge++
                            if (bubbleAge >= bubbleSamples) bubbleActive = false
                        }

                        // 4. Natural Garden Birds Chirping
                        if (sampleIdx >= nextBirdSample && !birdActive) {
                            birdActive = true
                            val r = Random.nextDouble()
                            birdStyle = when {
                                r < 0.45 -> 0
                                r < 0.80 -> 1
                                else -> 2
                            }
                            birdPhase = 0.0
                            birdAge = 0
                            when (birdStyle) {
                                0 -> {
                                    birdBaseFreq = 2400.0 + Random.nextDouble(800.0)
                                    birdChirpsLeft = if (Random.nextDouble() < 0.6) 2 else 3
                                    birdChirpLen = (sampleRate * (0.065 + Random.nextDouble(0.03))).toInt()
                                    birdGapLen = (sampleRate * (0.05 + Random.nextDouble(0.05))).toInt()
                                }
                                1 -> {
                                    birdBaseFreq = 2650.0 + Random.nextDouble(550.0)
                                    birdChirpsLeft = 1
                                    birdChirpLen = (sampleRate * (0.16 + Random.nextDouble(0.09))).toInt()
                                    birdGapLen = 0
                                }
                                else -> {
                                    birdBaseFreq = 3050.0 + Random.nextDouble(550.0)
                                    birdChirpsLeft = 1
                                    birdChirpLen = (sampleRate * (0.085 + Random.nextDouble(0.03))).toInt()
                                    birdGapLen = 0
                                }
                            }
                            nextBirdSample = sampleIdx + (sampleRate * (1.9 + Random.nextDouble(2.9))).toLong()
                        }

                        var birdSample = 0.0
                        if (birdActive) {
                            if (birdAge < birdChirpLen) {
                                val u = birdAge.toDouble() / birdChirpLen
                                val instFreq = when (birdStyle) {
                                    0 -> birdBaseFreq * (1.0 + 0.28 * sin(PI * u))
                                    1 -> birdBaseFreq * (1.0 + 0.07 * sin(2.0 * PI * 26.0 * (birdAge.toDouble() / sampleRate)) + 0.10 * sin(PI * u))
                                    else -> birdBaseFreq * (1.0 + 0.22 * sin(PI * u))
                                }
                                birdPhase += 2.0 * PI * instFreq / sampleRate
                                val env = sin(PI * u)
                                val amp = if (birdStyle == 2) 0.011 else 0.016
                                birdSample = sin(birdPhase) * amp * env
                            }
                            birdAge++
                            if (birdAge >= birdChirpLen + birdGapLen) {
                                birdChirpsLeft--
                                if (birdChirpsLeft <= 0) {
                                    birdActive = false
                                } else {
                                    birdAge = 0
                                }
                            }
                        }

                        val mixed = (waterSample + airSample + dropletSample + birdSample) * masterFade
                        buffer[i] = (mixed * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                        sampleIdx++
                    }
                    track.write(buffer, 0, chunkSize)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track.pause()
                    track.flush()
                    track.stop()
                } catch (_: Throwable) {
                }
                track.release()
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun stopMusic() {
        musicRunning = false
        musicThread?.interrupt()
        musicThread = null
    }

    fun release() {
        stopMusic()
        sfxExecutor.shutdownNow()
    }
}
