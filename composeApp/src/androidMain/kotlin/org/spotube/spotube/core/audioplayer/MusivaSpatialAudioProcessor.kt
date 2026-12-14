package org.spotube.spotube.core.audioplayer

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Musiva Rich 3D Spatial & Audiophile Mastering Processor
 * - Warm Full-Body Biquad EQ (58Hz Sub, 165Hz Rich Body, 2.7kHz Vocals, 13kHz Velvet Air)
 * - Phase-Coherent All-Pass 3D Widener on Side Channel (Mid vocals stay 100% rich & intact)
 * - Natural Acoustic Crossfeed + 0.35ms Binaural ITD
 * - Transparent 3ms Lookahead Limiter (Zero squashing at normal volume, zero clipping at max)
 */
@UnstableApi
class MusivaSpatialAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var isHighVolumeProtectionEnabled: Boolean = true

    private var sampleRate = 44100
    private var encoding = C.ENCODING_PCM_16BIT

    // Binaural ITD short delay buffer (~5ms)
    private var itdBufL = FloatArray(256)
    private var itdBufR = FloatArray(256)
    private var itdPos = 0

    // All-Pass filters for phase-coherent 3D spatial width without comb filtering
    private var apL1 = AllPass(19, 0.42f)
    private var apL2 = AllPass(31, 0.35f)
    private var apR1 = AllPass(23, 0.42f)
    private var apR2 = AllPass(37, 0.35f)

    // 3ms Lookahead Limiter Buffers
    private var lookBufL = FloatArray(256)
    private var lookBufR = FloatArray(256)
    private var lookPos = 0
    private var lookSamples = 132
    private var limEnvelope = 0f
    private var limAttackCoeff = 0.01f
    private var limReleaseCoeff = 0.001f

    // Crossover & Warm Crossfeed states
    private var bassL = 0f
    private var bassR = 0f
    private var crossLpL = 0f
    private var crossLpR = 0f

    // 2nd-Order Biquad Filters (Left & Right)
    private val subShelfL = Biquad();  private val subShelfR = Biquad()
    private val bodyPeakL = Biquad();  private val bodyPeakR = Biquad()
    private val vocalPeakL = Biquad(); private val vocalPeakR = Biquad()
    private val harshCutL = Biquad();  private val harshCutR = Biquad()
    private val airShelfL = Biquad();  private val airShelfR = Biquad()

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val supported = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        if (inputAudioFormat.channelCount != 2 || !supported) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate
        encoding = inputAudioFormat.encoding

        val itdSize = (sampleRate * 0.005f).toInt().coerceAtLeast(256)
        itdBufL = FloatArray(itdSize)
        itdBufR = FloatArray(itdSize)
        itdPos = 0

        // Scale All-Pass tap lengths to current sample rate
        val srScale = sampleRate / 44100.0
        apL1 = AllPass((19 * srScale).toInt().coerceAtLeast(11), 0.42f)
        apL2 = AllPass((31 * srScale).toInt().coerceAtLeast(17), 0.35f)
        apR1 = AllPass((23 * srScale).toInt().coerceAtLeast(13), 0.42f)
        apR2 = AllPass((37 * srScale).toInt().coerceAtLeast(21), 0.35f)

        // 3ms Lookahead Limiter setup
        lookSamples = (sampleRate * 0.003f).toInt().coerceIn(32, 512)
        lookBufL = FloatArray(lookSamples)
        lookBufR = FloatArray(lookSamples)
        lookPos = 0
        limEnvelope = 0f
        limAttackCoeff = 1f - exp((-1.0 / (sampleRate * 0.0015)).toFloat())
        limReleaseCoeff = 1f - exp((-1.0 / (sampleRate * 0.075)).toFloat())

        configureFilters(sampleRate.toDouble())
        return inputAudioFormat
    }

    private fun configureFilters(sr: Double) {
        // Rich, Full-Bodied Audiophile Earbud Curve
        subShelfL.setLowShelf(sr, 58.0, 0.75, 3.2)
        subShelfR.setLowShelf(sr, 58.0, 0.75, 3.2)

        // Warmth & Richness (prevents thin/hollow 3D sound)
        bodyPeakL.setPeaking(sr, 165.0, 0.85, 1.8)
        bodyPeakR.setPeaking(sr, 165.0, 0.85, 1.8)

        // Natural Forward Vocals
        vocalPeakL.setPeaking(sr, 2700.0, 0.95, 1.8)
        vocalPeakR.setPeaking(sr, 2700.0, 0.95, 1.8)

        // Smooths Sibilance / High-Volume Harshness
        harshCutL.setPeaking(sr, 6200.0, 1.8, -1.4)
        harshCutR.setPeaking(sr, 6200.0, 1.8, -1.4)

        // Velvet Studio Air
        airShelfL.setHighShelf(sr, 13000.0, 0.70, 2.4)
        airShelfR.setHighShelf(sr, 13000.0, 0.70, 2.4)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val mode = MusivaSpatialSettings.currentMode
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        if (mode == SpatialAudioMode.OFF && !isHighVolumeProtectionEnabled) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            return
        }

        val out = replaceOutputBuffer(remaining)
        val itdSize = itdBufL.size
        val bytesPerFrame = if (encoding == C.ENCODING_PCM_FLOAT) 8 else 4

        // Musical, Rich 3D Parameters (Balanced so vocals stay thick & center-locked)
        val stereoWidth: Float
        val spatialBlend: Float
        val crossfeedAmt: Float
        val midWarmth: Float
        val subPunch: Float

        when (mode) {
            SpatialAudioMode.OFF -> {
                stereoWidth = 1.0f; spatialBlend = 0f; crossfeedAmt = 0f; midWarmth = 1.0f; subPunch = 0f
            }
            SpatialAudioMode.STUDIO_3D -> {
                stereoWidth = 1.24f; spatialBlend = 0.22f; crossfeedAmt = 0.10f; midWarmth = 1.05f; subPunch = 0.10f
            }
            SpatialAudioMode.IMMERSIVE_PRO -> {
                stereoWidth = 1.44f; spatialBlend = 0.34f; crossfeedAmt = 0.15f; midWarmth = 1.08f; subPunch = 0.14f
            }
            SpatialAudioMode.CONCERT_HALL -> {
                stereoWidth = 1.62f; spatialBlend = 0.45f; crossfeedAmt = 0.20f; midWarmth = 1.10f; subPunch = 0.12f
            }
        }

        val itdDelay = ((sampleRate * 0.00035f).toInt()).coerceIn(1, itdSize - 2) // 0.35ms natural ITD
        val bassAlpha = 0.016f  // ~95Hz sub-bass isolation
        val crossAlpha = 0.09f  // ~650Hz warm crossfeed filter
        val limThreshold = 0.92f

        while (inputBuffer.remaining() >= bytesPerFrame) {
            var left = if (encoding == C.ENCODING_PCM_FLOAT) inputBuffer.float else inputBuffer.short / 32768.0f
            var right = if (encoding == C.ENCODING_PCM_FLOAT) inputBuffer.float else inputBuffer.short / 32768.0f

            if (mode != SpatialAudioMode.OFF) {
                // 1. Rich Biquad Mastering EQ
                left = airShelfL.process(harshCutL.process(vocalPeakL.process(bodyPeakL.process(subShelfL.process(left)))))
                right = airShelfR.process(harshCutR.process(vocalPeakR.process(bodyPeakR.process(subShelfR.process(right)))))

                // 2. Sub-Bass Separation (Keeps low-end tight, deep & non-muddy)
                bassL += bassAlpha * (left - bassL)
                bassR += bassAlpha * (right - bassR)
                val highL = left - bassL
                val highR = right - bassR

                // 3. Mid-Side Separation with Center Vocal/Body Preservation
                val mid = (highL + highR) * 0.5f * midWarmth
                val rawSide = (highL - highR) * 0.5f * stereoWidth

                // 4. Phase-Coherent All-Pass 3D Decorrelation ONLY on Side Channel
                val apSideL = apL2.process(apL1.process(rawSide))
                val apSideR = apR2.process(apR1.process(rawSide))

                val sideL = rawSide * (1f - spatialBlend) + apSideL * spatialBlend
                val sideR = rawSide * (1f - spatialBlend) + apSideR * spatialBlend

                var procL = mid + sideL
                var procR = mid - sideR

                // 5. Warm Acoustic Crossfeed (Out-of-head stereo image without losing bass/warmth)
                itdBufL[itdPos] = procL
                itdBufR[itdPos] = procR
                val readIdx = (itdPos - itdDelay + itdSize) % itdSize
                val delL = itdBufL[readIdx]
                val delR = itdBufR[readIdx]
                itdPos = (itdPos + 1) % itdSize

                crossLpL += crossAlpha * (delR - crossLpL)
                crossLpR += crossAlpha * (delL - crossLpR)

                procL = procL * (1f - crossfeedAmt * 0.35f) + crossLpL * crossfeedAmt
                procR = procR * (1f - crossfeedAmt * 0.35f) + crossLpR * crossfeedAmt

                // 6. Recombine with Warm Stereo-Preserved Sub-Bass
                val warmBassL = bassL + tanh((bassL * 1.8f).toDouble()).toFloat() * subPunch
                val warmBassR = bassR + tanh((bassR * 1.8f).toDouble()).toFloat() * subPunch

                left = procL + warmBassL
                right = procR + warmBassR
            }

            // 7. Transparent 3ms Lookahead Limiter (Untouched below threshold -> full rich dynamics)
            if (isHighVolumeProtectionEnabled) {
                val peak = max(abs(left), abs(right))
                val coeff = if (peak > limEnvelope) limAttackCoeff else limReleaseCoeff
                limEnvelope += coeff * (peak - limEnvelope)

                val delayedL = lookBufL[lookPos]
                val delayedR = lookBufR[lookPos]
                lookBufL[lookPos] = left
                lookBufR[lookPos] = right
                lookPos = (lookPos + 1) % lookSamples

                if (limEnvelope > limThreshold) {
                    val gain = limThreshold / limEnvelope
                    left = delayedL * gain
                    right = delayedR * gain
                } else {
                    left = delayedL
                    right = delayedR
                }

                // Final safety ceiling only for extreme peaks
                if (left > 0.96f || left < -0.96f) left = tanh(left.toDouble()).toFloat()
                if (right > 0.96f || right < -0.96f) right = tanh(right.toDouble()).toFloat()
            }

            if (encoding == C.ENCODING_PCM_FLOAT) {
                out.putFloat(left.coerceIn(-1.0f, 1.0f))
                out.putFloat(right.coerceIn(-1.0f, 1.0f))
            } else {
                out.putShort((left.coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort())
                out.putShort((right.coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort())
            }
        }

        out.flip()
    }

    override fun onFlush() {
        itdBufL.fill(0f); itdBufR.fill(0f); itdPos = 0
        apL1.reset(); apL2.reset(); apR1.reset(); apR2.reset()
        lookBufL.fill(0f); lookBufR.fill(0f); lookPos = 0
        limEnvelope = 0f
        bassL = 0f; bassR = 0f
        crossLpL = 0f; crossLpR = 0f
        subShelfL.reset(); subShelfR.reset()
        bodyPeakL.reset(); bodyPeakR.reset()
        vocalPeakL.reset(); vocalPeakR.reset()
        harshCutL.reset(); harshCutR.reset()
        airShelfL.reset(); airShelfR.reset()
    }

    // 1st-Order Schroeder All-Pass Filter (Shifts phase for 3D depth with 100% flat frequency response)
    private class AllPass(size: Int, private val feedback: Float) {
        private val buffer = FloatArray(size)
        private var index = 0

        fun process(input: Float): Float {
            val buffered = buffer[index]
            val out = -feedback * input + buffered
            buffer[index] = input + feedback * out
            index = (index + 1) % buffer.size
            return out
        }

        fun reset() {
            buffer.fill(0f)
            index = 0
        }
    }

    // Zero-allocation 2nd-Order Biquad Filter (Direct Form II Transposed)
    private class Biquad {
        private var b0 = 1f; private var b1 = 0f; private var b2 = 0f
        private var a1 = 0f; private var a2 = 0f
        private var z1 = 0f; private var z2 = 0f

        fun process(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }

        fun reset() { z1 = 0f; z2 = 0f }

        fun setPeaking(sr: Double, freq: Double, q: Double, gainDb: Double) {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freq / sr
            val alpha = sin(w0) / (2.0 * q)
            val cosW0 = cos(w0)
            val a0 = 1.0 + alpha / a
            b0 = ((1.0 + alpha * a) / a0).toFloat()
            b1 = ((-2.0 * cosW0) / a0).toFloat()
            b2 = ((1.0 - alpha * a) / a0).toFloat()
            a1 = ((-2.0 * cosW0) / a0).toFloat()
            a2 = ((1.0 - alpha / a) / a0).toFloat()
        }

        fun setLowShelf(sr: Double, freq: Double, q: Double, gainDb: Double) {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freq / sr
            val cosW0 = cos(w0)
            val alpha = sin(w0) / (2.0 * q)
            val twoSqrtA = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtA
            b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtA) / a0).toFloat()
            b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0) / a0).toFloat()
            b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtA) / a0).toFloat()
            a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0) / a0).toFloat()
            a2 = (((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtA) / a0).toFloat()
        }

        fun setHighShelf(sr: Double, freq: Double, q: Double, gainDb: Double) {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freq / sr
            val cosW0 = cos(w0)
            val alpha = sin(w0) / (2.0 * q)
            val twoSqrtA = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtA
            b0 = (a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtA) / a0).toFloat()
            b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0) / a0).toFloat()
            b2 = (a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtA) / a0).toFloat()
            a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW0) / a0).toFloat()
            a2 = (((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtA) / a0).toFloat()
        }
    }
}
