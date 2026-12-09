package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.model.SoundscapeTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

private const val TAG = "AmbientSoundscapeEngine"
private const val SAMPLE_RATE_HZ = 22050
private const val BUFFER_FRAMES = 2048

/**
 * Real-time procedural DSP audio synthesizer built on Android AudioTrack.
 * Produces seamless infinite ambient focus soundscapes offline without external assets or permissions.
 */
class AmbientSoundscapeEngine {

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var playbackJob: Job? = null

    @Volatile
    private var currentTrack: SoundscapeTrack = SoundscapeTrack.MIDNIGHT_RAIN

    @Volatile
    private var targetVolume: Float = 0.55f

    @Volatile
    private var isPlaybackActive: Boolean = false

    fun setTrack(track: SoundscapeTrack) {
        currentTrack = track
    }

    fun setVolume(volume: Float) {
        targetVolume = volume.coerceIn(0f, 1f)
    }

    fun start(track: SoundscapeTrack = currentTrack, volume: Float = targetVolume) {
        currentTrack = track
        targetVolume = volume.coerceIn(0f, 1f)
        if (isPlaybackActive && playbackJob?.isActive == true) {
            return
        }
        isPlaybackActive = true
        playbackJob?.cancel()
        playbackJob = engineScope.launch {
            runAudioLoop()
        }
    }

    fun stop() {
        isPlaybackActive = false
        playbackJob?.cancel()
        playbackJob = null
    }

    fun release() {
        stop()
        engineScope.cancel()
    }

    private fun runAudioLoop() {
        val minBufBytes = try {
            AudioTrack.getMinBufferSize(
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
        } catch (t: Throwable) {
            Log.w(TAG, "AudioTrack unavailable in current environment", t)
            return
        }
        if (minBufBytes <= 0) {
            Log.w(TAG, "Invalid AudioTrack buffer size: $minBufBytes")
            return
        }

        val bufferSizeBytes = maxOf(minBufBytes, BUFFER_FRAMES * 2 * 2)
        val audioTrack = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE_HZ)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSizeBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to create AudioTrack", t)
            return
        }

        val pcmBuffer = ShortArray(BUFFER_FRAMES)
        val dsp = DspState()

        try {
            audioTrack.play()
            while (engineScope.isActive && isPlaybackActive) {
                val track = currentTrack
                val vol = targetVolume
                dsp.fillBuffer(pcmBuffer, track, vol)
                val written = audioTrack.write(pcmBuffer, 0, pcmBuffer.size)
                if (written < 0) {
                    break
                }
            }
        } catch (t: Throwable) {
            if (isPlaybackActive) {
                Log.w(TAG, "Audio playback loop interrupted", t)
            }
        } finally {
            try {
                if (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    audioTrack.pause()
                }
                audioTrack.flush()
                audioTrack.stop()
            } catch (_: Throwable) {
            }
            try {
                audioTrack.release()
            } catch (_: Throwable) {
            }
        }
    }

    private class DspState {
        private var b0 = 0.0
        private var b1 = 0.0
        private var b2 = 0.0
        private var b3 = 0.0
        private var b4 = 0.0
        private var b5 = 0.0
        private var b6 = 0.0

        private var brownLast = 0.0
        private var rainLp = 0.0
        private var dropletEnv = 0.0
        private var dropletPhase = 0.0
        private var dropletFreq = 1200.0

        private var windLp = 0.0
        private var windLp2 = 0.0
        private var windLfoPhase = 0.0

        private var dronePhase1 = 0.0
        private var dronePhase2 = 0.0
        private var dronePhase3 = 0.0
        private var dronePhase4 = 0.0
        private var droneLfo = 0.0

        private var smoothedGain = 0.0
        private val rng = Random(System.nanoTime())

        fun fillBuffer(out: ShortArray, track: SoundscapeTrack, targetVol: Float) {
            val dt = 1.0 / SAMPLE_RATE_HZ
            for (i in out.indices) {
                smoothedGain += (targetVol.toDouble() - smoothedGain) * 0.0025

                val white = rng.nextDouble() * 2.0 - 1.0
                val sample = when (track) {
                    SoundscapeTrack.MIDNIGHT_RAIN -> nextRainSample(white)
                    SoundscapeTrack.VELVET_BROWN -> nextBrownSample(white)
                    SoundscapeTrack.ALPINE_BREEZE -> nextWindSample(white, dt)
                    SoundscapeTrack.OBSIDIAN_DRONE -> nextDroneSample(dt)
                }

                val scaled = tanh(sample * 0.85) * smoothedGain * 0.65
                val clamped = (scaled * Short.MAX_VALUE).toInt().coerceIn(
                    Short.MIN_VALUE.toInt(),
                    Short.MAX_VALUE.toInt()
                )
                out[i] = clamped.toShort()
            }
        }

        private fun nextPinkNoise(white: Double): Double {
            b0 = 0.99886 * b0 + white * 0.0555179
            b1 = 0.99332 * b1 + white * 0.0750759
            b2 = 0.96900 * b2 + white * 0.1538520
            b3 = 0.86650 * b3 + white * 0.3104856
            b4 = 0.55000 * b4 + white * 0.5329522
            b5 = -0.7616 * b5 - white * 0.0168980
            val pink = b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362
            b6 = white * 0.115926
            return pink * 0.11
        }

        private fun nextRainSample(white: Double): Double {
            val pink = nextPinkNoise(white)
            rainLp += 0.24 * (pink - rainLp)
            if (dropletEnv < 0.002 && rng.nextDouble() < 0.00055) {
                dropletEnv = 0.18 + rng.nextDouble() * 0.14
                dropletFreq = 900.0 + rng.nextDouble() * 1100.0
                dropletPhase = 0.0
            }
            val droplet = if (dropletEnv > 0.001) {
                dropletPhase += 2.0 * PI * dropletFreq / SAMPLE_RATE_HZ
                dropletEnv *= 0.992
                sin(dropletPhase) * dropletEnv
            } else {
                0.0
            }
            return rainLp * 0.85 + droplet * 0.25
        }

        private fun nextBrownSample(white: Double): Double {
            brownLast = (brownLast + 0.025 * white) / 1.025
            return brownLast * 2.6
        }

        private fun nextWindSample(white: Double, dt: Double): Double {
            val pink = nextPinkNoise(white)
            windLfoPhase += 2.0 * PI * 0.09 * dt
            if (windLfoPhase > 2.0 * PI) windLfoPhase -= 2.0 * PI
            val lfo = 0.5 + 0.5 * sin(windLfoPhase)
            val cutoff = 0.03 + 0.16 * lfo
            windLp += cutoff * (pink - windLp)
            windLp2 += (cutoff * 0.75) * (windLp - windLp2)
            return windLp2 * (0.75 + 0.55 * lfo)
        }

        private fun nextDroneSample(dt: Double): Double {
            // D2 (73.42 Hz), A2 (110.0 Hz), D3 (146.83 Hz), A3 subtle warmth
            dronePhase1 += 2.0 * PI * 73.42 * dt
            dronePhase2 += 2.0 * PI * 110.00 * dt
            dronePhase3 += 2.0 * PI * 146.83 * dt
            dronePhase4 += 2.0 * PI * 220.00 * dt
            droneLfo += 2.0 * PI * 0.11 * dt

            if (dronePhase1 > 2.0 * PI) dronePhase1 -= 2.0 * PI
            if (dronePhase2 > 2.0 * PI) dronePhase2 -= 2.0 * PI
            if (dronePhase3 > 2.0 * PI) dronePhase3 -= 2.0 * PI
            if (dronePhase4 > 2.0 * PI) dronePhase4 -= 2.0 * PI
            if (droneLfo > 2.0 * PI) droneLfo -= 2.0 * PI

            val breathMod = 0.78 + 0.22 * sin(droneLfo)
            val pad = sin(dronePhase1) * 0.42 +
                sin(dronePhase2) * 0.28 +
                sin(dronePhase3) * 0.18 +
                sin(dronePhase4) * (0.07 + 0.05 * sin(droneLfo + 1.2))
            return pad * breathMod
        }
    }
}
