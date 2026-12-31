
package com.example.acousticcommunicator.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class AudioReceiver {

    private var audioRecord: AudioRecord? = null
    @Volatile private var listening = false

    private val mainHandler = Handler(Looper.getMainLooper())

    fun startListening(onFrequencyDetected: (Int?) -> Unit) {
        if (listening) return

        val sampleRate = 44100
        val bufferSamples = 4096

        val minBufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        if (minBufferSize <= 0) {
            throw IllegalStateException("Microphone recording unavailable")
        }

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBufferSize, bufferSamples * 2)
        )

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw IllegalStateException("Could not initialise microphone")
        }

        audioRecord = recorder
        recorder.startRecording()
        listening = true

        Thread {
            val samples = ShortArray(bufferSamples)

            var consecutiveHits = 0
            var consecutiveMisses = 0
            var reportedFrequency: Int? = null

            while (listening) {
                val count = recorder.read(samples, 0, samples.size)

                if (count != bufferSamples) continue

                val mean = samples.take(count).average()

                var energy = 0.0
                var power1000 = 0.0
                var power2000 = 0.0

                var real1000 = 0.0
                var imaginary1000 = 0.0
                var real2000 = 0.0
                var imaginary2000 = 0.0

                for (i in 0 until count) {
                    val sample = samples[i] - mean
                    energy += sample * sample

                    val angle1000 = 2.0 * PI * 1000.0 * i / sampleRate
                    val angle2000 = 2.0 * PI * 2000.0 * i / sampleRate

                    real1000 += sample * cos(angle1000)
                    imaginary1000 += sample * sin(angle1000)

                    real2000 += sample * cos(angle2000)
                    imaginary2000 += sample * sin(angle2000)
                }

                power1000 = real1000 * real1000 +
                        imaginary1000 * imaginary1000

                power2000 = real2000 * real2000 +
                        imaginary2000 * imaginary2000

                val rms = sqrt(energy / count)
                val expectedPower = count * energy / 2.0

                val concentration1000 =
                    if (expectedPower > 0.0) power1000 / expectedPower else 0.0

                val concentration2000 =
                    if (expectedPower > 0.0) power2000 / expectedPower else 0.0

                val strongestFrequency = when {
                    concentration1000 >= concentration2000 -> 1000
                    else -> 2000
                }

                val strongestConcentration = maxOf(
                    concentration1000,
                    concentration2000
                )

                val detectedFrequency =
                    if (rms > 450 && strongestConcentration > 0.55) {
                        strongestFrequency
                    } else {
                        null
                    }

                if (detectedFrequency != null) {
                    consecutiveHits++
                    consecutiveMisses = 0
                } else {
                    consecutiveHits = 0
                    consecutiveMisses++
                }

                if (consecutiveHits >= 3 &&
                    reportedFrequency != detectedFrequency
                ) {
                    reportedFrequency = detectedFrequency
                    mainHandler.post {
                        onFrequencyDetected(detectedFrequency)
                    }
                }

                if (consecutiveMisses >= 2 && reportedFrequency != null) {
                    reportedFrequency = null
                    mainHandler.post {
                        onFrequencyDetected(null)
                    }
                }
            }
        }.start()
    }

    fun stopListening() {
        listening = false

        audioRecord?.let {
            try {
                it.stop()
            } catch (_: IllegalStateException) {
            }
            it.release()
        }

        audioRecord = null
    }
}
