
package com.example.acousticcommunicator.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

class AudioReceiver {

    private var audioRecord: AudioRecord? = null
    @Volatile private var listening = false

    private val mainHandler = Handler(Looper.getMainLooper())

    fun startListening(onToneDetected: (Boolean) -> Unit) {
        if (listening) return

        val sampleRate = 44100
        val bufferSamples = 4096

        val minBufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        if (minBufferSize <= 0) {
            throw IllegalStateException("Microphone recording is unavailable")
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
            var reportedDetected = false

            while (listening) {

                val count = recorder.read(
                    samples,
                    0,
                    samples.size
                )

                if (count != bufferSamples) continue

                val mean = samples.take(count).average()

                var energy = 0.0
                var real = 0.0
                var imaginary = 0.0

                val frequency = 1000.0
                val omega = 2.0 * PI * frequency / sampleRate

                for (i in 0 until count) {
                    val sample = samples[i] - mean
                    energy += sample * sample

                    real += sample * cos(omega * i)
                    imaginary += sample * kotlin.math.sin(omega * i)
                }

                val rms = sqrt(energy / count)

                val targetPower =
                    real * real + imaginary * imaginary

                val expectedPower = count * energy / 2.0

                val concentration =
                    if (expectedPower > 0.0) {
                        targetPower / expectedPower
                    } else {
                        0.0
                    }

                val detected =
                    rms > 450 && concentration > 0.55

                if (detected) {
                    consecutiveHits++
                    consecutiveMisses = 0
                } else {
                    consecutiveHits = 0
                    consecutiveMisses++
                }

                if (!reportedDetected && consecutiveHits >= 3) {
                    reportedDetected = true
                    mainHandler.post {
                        onToneDetected(true)
                    }
                }

                if (reportedDetected && consecutiveMisses >= 2) {
                    reportedDetected = false
                    mainHandler.post {
                        onToneDetected(false)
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
