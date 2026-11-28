package kidfort.rarestudio.com.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Intro chime for Splash, generated in code, no audio file.
 *
 * Run 30 failed in :app:mergeDebugResources because the intro sound
 * lived as a binary file under res/raw (intro_jingle.wav). AAPT
 * rejected it at resource merge time, so the sound now comes from
 * code instead: a soft sine arpeggio C5, E5, G5, C6, each note
 * 0.6 seconds, 2.4 seconds total, with a decay envelope on each
 * note. Nothing binary is left for AAPT to compile, and the Splash
 * keeps its sound with no new permission.
 */
object IntroJingle {
    private const val SAMPLE_RATE = 44100
    private val NOTES = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
    private const val NOTE_SECONDS = 0.6
    private const val VOLUME = 0.5f

    fun play(): AudioTrack? {
        val framesPerNote = (SAMPLE_RATE * NOTE_SECONDS).toInt()
        val samples = ShortArray(framesPerNote * NOTES.size)
        for (noteIndex in NOTES.indices) {
            val freq = NOTES[noteIndex]
            for (i in 0 until framesPerNote) {
                val t = i.toDouble() / SAMPLE_RATE
                val envelope = exp(-3.0 * t / NOTE_SECONDS)
                val value = sin(2.0 * PI * freq * t) * envelope
                samples[noteIndex * framesPerNote + i] =
                    (value * Short.MAX_VALUE).toInt().toShort()
            }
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
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        return try {
            track.write(samples, 0, samples.size)
            track.setVolume(VOLUME)
            track.play()
            track
        } catch (e: Exception) {
            try {
                track.release()
            } catch (ignored: Exception) {
            }
            null
        }
    }

    fun stop(track: AudioTrack?) {
        if (track == null) return
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
        } catch (e: Exception) {
            // Already stopped.
        }
        try {
            track.release()
        } catch (e: Exception) {
            // Already released.
        }
    }
}
