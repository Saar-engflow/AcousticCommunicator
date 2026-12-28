
package com.example.acousticcommunicator.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class AudioReceiver {

    private var audioRecord: AudioRecord? = null
    @Volatile private var listening = false

    fun startListening(onToneDetected: (Boolean) -> Unit) {
        if (listening) return

        val sampleRate = 44100
        val bufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        if (bufferSize <= 0) {
            throw IllegalStateException("Audio recording is not supported")
        }

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize * 2
        )

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw IllegalStateException("Could not initialise microphone")
        }

        audioRecord = recorder
        recorder.startRecording()
        listening = true

        Thread {
            val samples = ShortArray(2048)

            while (listening) {
                val count = recorder.read(samples, 0, samples.size)

                if (count > 0) {
                    val frequency = 1000.0
                    val power = detectFrequency(samples, count, frequency, sampleRate)
                    val detected = power > 100_000_000.0

                    onToneDetected(detected)
                }
            }
        }.start()
    }

    private fun detectFrequency(
        samples: ShortArray,
        count: Int,
        frequency: Double,
        sampleRate: Int
    ): Double {
        var real = 0.0
        var imaginary = 0.0

        for (i in 0 until count) {
            val angle = 2.0 * PI * frequency * i / sampleRate
            real += samples[i] * cos(angle)
            imaginary += samples[i] * sin(angle)
        }

        return real * real + imaginary * imaginary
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
