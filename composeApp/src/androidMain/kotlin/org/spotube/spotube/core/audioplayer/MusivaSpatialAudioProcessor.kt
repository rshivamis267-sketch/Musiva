package org.spotube.spotube.core.audioplayer

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Musiva Premium 3D Spatial & Audiophile Mastering Processor
 * - Mid-Side Stereo Widening (Vocals center me clear, instruments 3D wide)
 * - Binaural Crossfeed + Micro-ITD (Headphone/Earbud ke bahar soundstage)
 * - Sub-Bass Punch + Air Exciter
 * - Analog Soft-Clipper (Tez awaaz par zero distortion)
 */
@UnstableApi
class MusivaSpatialAudioProcessor : BaseAudioProcessor() {

    enum class SpatialMode(
        val stereoWidth: Float,
        val crossfeed: Float,
        val delayMs: Float,
        val subBassDrive: Float,
        val airBoost: Float
    ) {
        OFF(1.0f, 0.0f, 0.0f, 0.0f, 0.0f),
        STUDIO_3D(1.35f, 0.14f, 0.28f, 0.18f, 0.15f),     // Best for daily listening & vocals
        IMMERSIVE_PRO(1.65f, 0.22f, 0.45f, 0.25f, 0.22f), // "Kho jaane wala" 3D surround
        CONCERT_HALL(1.85f, 0.28f, 0.65f, 0.20f, 0.18f)   // Wide live feel
    }

    @Volatile
    var mode: SpatialMode = SpatialMode.IMMERSIVE_PRO

    @Volatile
    var isHighVolumeProtectionEnabled: Boolean = true

    private var sampleRate = 44100
    private var delayBufferL = FloatArray(128)
    private var delayBufferR = FloatArray(128)
    private var delayIndex = 0
    private var delaySamples = 18

    // Simple 1-pole filter states for Crossfeed low-pass & Bass/Air separation
    private var lpCrossL = 0f
    private var lpCrossR = 0f
    private var subL = 0f
    private var subR = 0f
    private var airPrevL = 0f
    private var airPrevR = 0f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        // Stereo 16-bit PCM support (ExoPlayer ka standard Android output)
        if (inputAudioFormat.channelCount != 2 || inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate
        val maxDelay = (sampleRate * 0.005f).toInt().coerceAtLeast(64)
        delayBufferL = FloatArray(maxDelay)
        delayBufferR = FloatArray(maxDelay)
        delayIndex = 0
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val currentMode = mode
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        if (currentMode == SpatialMode.OFF && !isHighVolumeProtectionEnabled) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            return
        }

        val out = replaceOutputBuffer(remaining)
        delaySamples = ((sampleRate * currentMode.delayMs) / 1000f).toInt()
            .coerceIn(1, delayBufferL.size - 1)

        val width = currentMode.stereoWidth
        val crossfeed = currentMode.crossfeed
        val subDrive = currentMode.subBassDrive
        val airGain = currentMode.airBoost

        // Filter coefficients
        val crossAlpha = 0.12f  // ~700Hz warm crossfeed
        val subAlpha = 0.025f   // ~120Hz sub-bass isolation

        while (inputBuffer.remaining() >= 4) {
            // 16-bit PCM -> Float (-1.0 to 1.0)
            var left = inputBuffer.short / 32768.0f
            var right = inputBuffer.short / 32768.0f

            // 1. Mid-Side 3D Widening (Vocals intact, instruments wide)
            val mid = (left + right) * 0.5f
            val side = (left - right) * 0.5f * width
            left = mid + side
            right = mid - side

            // 2. Binaural Crossfeed + Micro-ITD (3D Spatial feel)
            delayBufferL[delayIndex] = left
            delayBufferR[delayIndex] = right
            val readIndex = (delayIndex - delaySamples + delayBufferL.size) % delayBufferL.size

            val delayedL = delayBufferL[readIndex]
            val delayedR = delayBufferR[readIndex]
            delayIndex = (delayIndex + 1) % delayBufferL.size

            // Warm low-pass on crossfeed (real human ears hear crossfeed warmer)
            lpCrossL += crossAlpha * (delayedR - lpCrossL)
            lpCrossR += crossAlpha * (delayedL - lpCrossR)

            left = left * (1.0f - crossfeed * 0.45f) + lpCrossL * crossfeed
            right = right * (1.0f - crossfeed * 0.45f) + lpCrossR * crossfeed

            // 3. Psychoacoustic Sub-Bass Harmonic Punch (Deep bass bina phate)
            if (subDrive > 0f) {
                subL += subAlpha * (left - subL)
                subR += subAlpha * (right - subR)
                left += tanh((subL * 2.2f).toDouble()).toFloat() * subDrive
                right += tanh((subR * 2.2f).toDouble()).toFloat() * subDrive
            }

            // 4. High-Frequency Air & Sparkle (Crystal clear detail)
            if (airGain > 0f) {
                val highL = left - airPrevL
                val highR = right - airPrevR
                airPrevL = left
                airPrevR = right
                left += highL * airGain * 0.35f
                right += highR * airGain * 0.35f
            }

            // 5. Analog Soft-Clipper (Tez awaaz par speaker/earbuds phatne se bachata hai)
            if (isHighVolumeProtectionEnabled) {
                left = softLimit(left)
                right = softLimit(right)
            }

            // Float -> 16-bit PCM
            val outL = (left.coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort()
            val outR = (right.coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort()
            out.putShort(outL)
            out.putShort(outR)
        }

        out.flip()
    }

    // Smooth tube-like soft limiting: 0.75 tak bilkul untouched, uske upar smooth compression
    private fun softLimit(x: Float): Float {
        return if (x > 0.75f || x < -0.75f) {
            tanh((x * 1.15f).toDouble()).toFloat() * 0.96f
        } else {
            x
        }
    }

    override fun onFlush() {
        delayBufferL.fill(0f)
        delayBufferR.fill(0f)
        delayIndex = 0
        lpCrossL = 0f
        lpCrossR = 0f
        subL = 0f
        subR = 0f
        airPrevL = 0f
        airPrevR = 0f
    }
}
