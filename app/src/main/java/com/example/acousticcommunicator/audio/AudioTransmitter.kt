
package com.example.acousticcommunicator.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import kotlin.math.PI
import kotlin.math.sin

class AudioTransmitter {

    private var audioTrack: AudioTrack? = null
    private val handler = Handler(Looper.getMainLooper())
    private var releaseTask: Runnable? = null

    fun playTone(
        frequency: Double = 1000.0,
        durationMs: Int = 1000
    ) {
        stopTone()

        val sampleRate = 44100
        val numberOfSamples = sampleRate * durationMs / 1000

        val samples = ShortArray(numberOfSamples) { i ->
            val angle = 2.0 * PI * frequency * i / sampleRate
            (sin(angle) * Short.MAX_VALUE * 0.5).toInt().toShort()
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        val written = track.write(
            samples, 0, samples.size,
            AudioTrack.WRITE_BLOCKING
        )

        if (written != samples.size) {
            track.release()
            throw IllegalStateException("Audio preparation failed")
        }

        audioTrack = track
        track.play()

        val task = Runnable {
            if (audioTrack === track) {
                track.stop()
                track.release()
                audioTrack = null
            }
        }

        releaseTask = task
        handler.postDelayed(task, durationMs.toLong() + 150)
    }

    fun stopTone() {
        releaseTask?.let { handler.removeCallbacks(it) }
        releaseTask = null

        audioTrack?.let {
            if (it.playState == AudioTrack.PLAYSTATE_PLAYING) {
                it.stop()
            }
            it.release()
        }

        audioTrack = null
    }
}
