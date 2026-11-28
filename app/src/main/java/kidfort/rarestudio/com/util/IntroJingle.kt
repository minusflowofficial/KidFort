package kidfort.rarestudio.com.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Intro chime for Splash, generated in code, no audio file.
 *
 * Run 30 failed in :app:mergeDebugResources because the intro sound
 * lived as a binary file under res/raw (intro_jingle.wav). AAPT
 * rejected it at resource merge time, so the sound now comes from
 * code instead. Nothing binary is left for AAPT to compile, and the
 * Splash keeps its sound with no new permission.
 *
 * Melody: a warm two-phrase C major line, 2.6 seconds total.
 * Phrase 1 rises E5, G5, C6. Phrase 2 falls back G5, E5, D5, C5
 * and resolves on the low C. Each note has a soft 40 ms attack
 * (raised cosine, so no click at the start), a gentle decay, and a
 * quiet second harmonic for warmth: sine plus 0.25 times the octave.
 * 44.1 kHz, 16-bit mono, volume 0.5. Splash shows for 2.6 seconds
 * so the melody is heard in full instead of being cut off.
 */
object IntroJingle {
    private const val SAMPLE_RATE = 44100
    private const val VOLUME = 0.5f
    private const val ATTACK_SECONDS = 0.04
    private const val DECAY = 2.2
    private const val HARMONIC_LEVEL = 0.25
    private const val TONE_SCALE = 0.85

    // Frequency in Hz, length in seconds. Total is 2.6 seconds.
    private val NOTES = listOf(
        659.25 to 0.30, // E5
        783.99 to 0.30, // G5
        1046.50 to 0.45, // C6
        783.99 to 0.30, // G5
        659.25 to 0.30, // E5
        587.33 to 0.30, // D5
        523.25 to 0.65 // C5, resolving note, held longest
    )

    fun play(): AudioTrack? {
        val totalFrames = NOTES.sumOf { (SAMPLE_RATE * it.second).toInt() }
        val samples = ShortArray(totalFrames)
        var offset = 0
        for ((freq, noteSeconds) in NOTES) {
            val framesPerNote = (SAMPLE_RATE * noteSeconds).toInt()
            for (i in 0 until framesPerNote) {
                val t = i.toDouble() / SAMPLE_RATE
                val attack = if (t < ATTACK_SECONDS) {
                    (1.0 - cos(PI * t / ATTACK_SECONDS)) / 2.0
                } else {
                    1.0
                }
                val envelope = attack * exp(-DECAY * t / noteSeconds)
                val tone = sin(2.0 * PI * freq * t) +
                    HARMONIC_LEVEL * sin(4.0 * PI * freq * t)
                samples[offset + i] =
                    (tone * envelope * TONE_SCALE * Short.MAX_VALUE).toInt().toShort()
            }
            offset += framesPerNote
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
