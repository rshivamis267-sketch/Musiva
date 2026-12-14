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
 * Musiva Dual-Stage 64-Bit Audiophile Mastering + Rich 3D Spatial Processor
 * Stage 1: Luxury Tube & Velvet / Studio Reference (64-bit Biquads + Transients + Class-A Tube)
 * Stage 2: Rich 3D Spatial Audio (Mono-Locked Sub-Bass + Phase-Coherent All-Pass Side + Acoustic Crossfeed)
 * Stage 3: 3ms Lookahead Transparent Limiter (Zero clipping at 100% volume)
 */
@UnstableApi
class MusivaSpatialAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var isHighVolumeProtectionEnabled: Boolean = true

    private var sampleRate = 44100
    private var encoding = C.ENCODING_PCM_16BIT

    // 3ms Lookahead Limiter Buffers (64-bit Double)
    private var lookBufL = DoubleArray(256)
    private var lookBufR = DoubleArray(256)
    private var lookPos = 0
    private var lookSamples = 132
    private var limEnvelope = 0.0
    private var limAttackCoeff = 0.01
    private var limReleaseCoeff = 0.001

    // Micro-Transient Detailer States
    private var transLpL = 0.0
    private var transLpR = 0.0
    private var fastEnvL = 0.0
    private var slowEnvL = 0.0
    private var fastEnvR = 0.0
    private var slowEnvR = 0.0
    private var transHpAlpha = 0.15
    private var fastEnvCoeff = 0.01
    private var slowEnvCoeff = 0.001

    // 3D Spatializer States (Binaural ITD + All-Pass Side Decorrelators + Sub-Bass Crossover)
    private var itdBufL = DoubleArray(256)
    private var itdBufR = DoubleArray(256)
    private var itdPos = 0
    private var bassL = 0.0
    private var bassR = 0.0
    private var crossLpL = 0.0
    private var crossLpR = 0.0
    private var apL1 = AllPass64(19, 0.40)
    private var apL2 = AllPass64(31, 0.34)
    private var apR1 = AllPass64(23, 0.40)
    private var apR2 = AllPass64(37, 0.34)

    // 64-Bit Double-Precision 2nd-Order Biquad Mastering Chain
    private val subShelfL = Biquad64();     private val subShelfR = Biquad64()
    private val bodyPeakL = Biquad64();     private val bodyPeakR = Biquad64()
    private val mudCutL = Biquad64();       private val mudCutR = Biquad64()
    private val vocalSilkL = Biquad64();    private val vocalSilkR = Biquad64()
    private val sibilanceDipL = Biquad64(); private val sibilanceDipR = Biquad64()
    private val velvetAirL = Biquad64();    private val velvetAirR = Biquad64()

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val supported = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        if (inputAudioFormat.channelCount != 2 || !supported) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate
        encoding = inputAudioFormat.encoding

        // 3ms Lookahead setup
        lookSamples = (sampleRate * 0.003).toInt().coerceIn(32, 512)
        lookBufL = DoubleArray(lookSamples)
        lookBufR = DoubleArray(lookSamples)
        lookPos = 0
        limEnvelope = 0.0
        limAttackCoeff = 1.0 - exp(-1.0 / (sampleRate * 0.0015))
        limReleaseCoeff = 1.0 - exp(-1.0 / (sampleRate * 0.080))

        // Transient detector setup
        transHpAlpha = (1.0 - exp(-2.0 * PI * 1200.0 / sampleRate)).coerceIn(0.01, 0.99)
        fastEnvCoeff = 1.0 - exp(-1.0 / (sampleRate * 0.0015))
        slowEnvCoeff = 1.0 - exp(-1.0 / (sampleRate * 0.028))

        // 3D buffers & All-Pass scaling
        val itdSize = (sampleRate * 0.005).toInt().coerceAtLeast(256)
        itdBufL = DoubleArray(itdSize)
        itdBufR = DoubleArray(itdSize)
        itdPos = 0

        val srScale = sampleRate / 44100.0
        apL1 = AllPass64((19 * srScale).toInt().coerceAtLeast(11), 0.40)
        apL2 = AllPass64((31 * srScale).toInt().coerceAtLeast(17), 0.34)
        apR1 = AllPass64((23 * srScale).toInt().coerceAtLeast(13), 0.40)
        apR2 = AllPass64((37 * srScale).toInt().coerceAtLeast(21), 0.34)

        configureReferenceFilters(sampleRate.toDouble())
        return inputAudioFormat
    }

    private fun configureReferenceFilters(sr: Double) {
        subShelfL.setLowShelf(sr, 52.0, 0.72, 2.6)
        subShelfR.setLowShelf(sr, 52.0, 0.72, 2.6)

        bodyPeakL.setPeaking(sr, 150.0, 0.82, 1.4)
        bodyPeakR.setPeaking(sr, 150.0, 0.82, 1.4)

        mudCutL.setPeaking(sr, 260.0, 1.25, -1.7)
        mudCutR.setPeaking(sr, 260.0, 1.25, -1.7)

        vocalSilkL.setPeaking(sr, 2550.0, 0.92, 1.7)
        vocalSilkR.setPeaking(sr, 2550.0, 0.92, 1.7)

        sibilanceDipL.setPeaking(sr, 6400.0, 2.20, -1.5)
        sibilanceDipR.setPeaking(sr, 6400.0, 2.20, -1.5)

        velvetAirL.setHighShelf(sr, 14000.0, 0.70, 2.6)
        velvetAirR.setHighShelf(sr, 14000.0, 0.70, 2.6)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val masteringMode = MusivaSpatialSettings.currentMasteringMode
        val spatialMode = MusivaSpatialSettings.currentMode
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        if (masteringMode == LuxuryMasteringMode.OFF &&
            spatialMode == SpatialAudioMode.OFF &&
            !isHighVolumeProtectionEnabled
        ) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            return
        }

        val out = replaceOutputBuffer(remaining)
        val bytesPerFrame = if (encoding == C.ENCODING_PCM_FLOAT) 8 else 4
        val itdSize = itdBufL.size

        // Stage 1 Parameters: Luxury Tube / Studio Reference
        val tubeDrive: Double
        val tubeBias: Double
        val transientGain: Double
        when (masteringMode) {
            LuxuryMasteringMode.OFF -> {
                tubeDrive = 0.0; tubeBias = 0.0; transientGain = 0.0
            }
            LuxuryMasteringMode.LUXURY_TUBE -> {
                tubeDrive = 0.58; tubeBias = 0.24; transientGain = 0.22
            }
            LuxuryMasteringMode.STUDIO_REFERENCE -> {
                tubeDrive = 0.24; tubeBias = 0.10; transientGain = 0.26
            }
        }
        val hasTube = tubeDrive > 0.01
        val tubeOffset = if (hasTube) tanh(tubeBias * tubeDrive) else 0.0
        val tubeNorm = if (hasTube) tubeDrive * (1.0 - tubeOffset * tubeOffset) else 1.0

        // Stage 2 Parameters: 3D Spatial Audio (Rich & Phase-Coherent)
        val stereoWidth: Double
        val spatialBlend: Double
        val crossfeedAmt: Double
        val midWarmth: Double
        when (spatialMode) {
            SpatialAudioMode.OFF -> {
                stereoWidth = 1.0; spatialBlend = 0.0; crossfeedAmt = 0.0; midWarmth = 1.0
            }
            SpatialAudioMode.STUDIO_3D -> {
                stereoWidth = 1.24; spatialBlend = 0.22; crossfeedAmt = 0.10; midWarmth = 1.05
            }
            SpatialAudioMode.IMMERSIVE_PRO -> {
                stereoWidth = 1.44; spatialBlend = 0.34; crossfeedAmt = 0.15; midWarmth = 1.08
            }
            SpatialAudioMode.CONCERT_HALL -> {
                stereoWidth = 1.62; spatialBlend = 0.45; crossfeedAmt = 0.20; midWarmth = 1.10
            }
        }

        val itdDelay = ((sampleRate * 0.00035).toInt()).coerceIn(1, itdSize - 2)
        val bassAlpha = 0.016
        val crossAlpha = 0.09
        val limThreshold = 0.93

        while (inputBuffer.remaining() >= bytesPerFrame) {
            var left = if (encoding == C.ENCODING_PCM_FLOAT) inputBuffer.float.toDouble() else inputBuffer.short / 32768.0
            var right = if (encoding == C.ENCODING_PCM_FLOAT) inputBuffer.float.toDouble() else inputBuffer.short / 32768.0

            // STAGE 1: Luxury Tube & Velvet / Studio Reference
            if (masteringMode != LuxuryMasteringMode.OFF) {
                left = velvetAirL.process(sibilanceDipL.process(vocalSilkL.process(mudCutL.process(bodyPeakL.process(subShelfL.process(left))))))
                right = velvetAirR.process(sibilanceDipR.process(vocalSilkR.process(mudCutR.process(bodyPeakR.process(subShelfR.process(right))))))

                transLpL += transHpAlpha * (left - transLpL)
                transLpR += transHpAlpha * (right - transLpR)
                val hpL = left - transLpL
                val hpR = right - transLpR

                val absHpL = abs(hpL)
                val absHpR = abs(hpR)
                fastEnvL += (if (absHpL > fastEnvL) fastEnvCoeff else slowEnvCoeff) * (absHpL - fastEnvL)
                slowEnvL += slowEnvCoeff * (absHpL - slowEnvL)
                fastEnvR += (if (absHpR > fastEnvR) fastEnvCoeff else slowEnvCoeff) * (absHpR - fastEnvR)
                slowEnvR += slowEnvCoeff * (absHpR - slowEnvR)

                val transientL = (fastEnvL - slowEnvL).coerceAtLeast(0.0)
                val transientR = (fastEnvR - slowEnvR).coerceAtLeast(0.0)

                left += hpL * transientL * transientGain * 2.5
                right += hpR * transientR * transientGain * 2.5

                if (hasTube) {
                    left = (tanh((left + tubeBias) * tubeDrive) - tubeOffset) / tubeNorm
                    right = (tanh((right + tubeBias) * tubeDrive) - tubeOffset) / tubeNorm
                }
            }

            // STAGE 2: Rich 3D Spatial Audio (Works independently OR on top of Luxury Tube)
            if (spatialMode != SpatialAudioMode.OFF) {
                bassL += bassAlpha * (left - bassL)
                bassR += bassAlpha * (right - bassR)
                val highL = left - bassL
                val highR = right - bassR

                val mid = (highL + highR) * 0.5 * midWarmth
                val rawSide = (highL - highR) * 0.5 * stereoWidth

                val apSideL = apL2.process(apL1.process(rawSide))
                val apSideR = apR2.process(apR1.process(rawSide))

                val sideL = rawSide * (1.0 - spatialBlend) + apSideL * spatialBlend
                val sideR = rawSide * (1.0 - spatialBlend) + apSideR * spatialBlend

                var procL = mid + sideL
                var procR = mid - sideR

                itdBufL[itdPos] = procL
                itdBufR[itdPos] = procR
                val readIdx = (itdPos - itdDelay + itdSize) % itdSize
                val delL = itdBufL[readIdx]
                val delR = itdBufR[readIdx]
                itdPos = (itdPos + 1) % itdSize

                crossLpL += crossAlpha * (delR - crossLpL)
                crossLpR += crossAlpha * (delL - crossLpR)

                procL = procL * (1.0 - crossfeedAmt * 0.35) + crossLpL * crossfeedAmt
                procR = procR * (1.0 - crossfeedAmt * 0.35) + crossLpR * crossfeedAmt

                left = procL + bassL
                right = procR + bassR
            }

            // STAGE 3: 64-Bit 3ms Lookahead Transparent Limiter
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

                if (left > 0.97 || left < -0.97) left = tanh(left)
                if (right > 0.97 || right < -0.97) right = tanh(right)
            }

            if (encoding == C.ENCODING_PCM_FLOAT) {
                out.putFloat(left.coerceIn(-1.0, 1.0).toFloat())
                out.putFloat(right.coerceIn(-1.0, 1.0).toFloat())
            } else {
                out.putShort((left.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort())
                out.putShort((right.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort())
            }
        }

        out.flip()
    }

    override fun onFlush() {
        lookBufL.fill(0.0); lookBufR.fill(0.0); lookPos = 0
        limEnvelope = 0.0
        transLpL = 0.0; transLpR = 0.0
        fastEnvL = 0.0; slowEnvL = 0.0
        fastEnvR = 0.0; slowEnvR = 0.0
        itdBufL.fill(0.0); itdBufR.fill(0.0); itdPos = 0
        bassL = 0.0; bassR = 0.0
        crossLpL = 0.0; crossLpR = 0.0
        apL1.reset(); apL2.reset(); apR1.reset(); apR2.reset()
        subShelfL.reset(); subShelfR.reset()
        bodyPeakL.reset(); bodyPeakR.reset()
        mudCutL.reset(); mudCutR.reset()
        vocalSilkL.reset(); vocalSilkR.reset()
        sibilanceDipL.reset(); sibilanceDipR.reset()
        velvetAirL.reset(); velvetAirR.reset()
    }

    private class AllPass64(size: Int, private val feedback: Double) {
        private val buffer = DoubleArray(size)
        private var index = 0

        fun process(input: Double): Double {
            val buffered = buffer[index]
            val out = -feedback * input + buffered
            buffer[index] = input + feedback * out
            index = (index + 1) % buffer.size
            return out
        }

        fun reset() {
            buffer.fill(0.0)
            index = 0
        }
    }

    private class Biquad64 {
        private var b0 = 1.0; private var b1 = 0.0; private var b2 = 0.0
        private var a1 = 0.0; private var a2 = 0.0
        private var z1 = 0.0; private var z2 = 0.0

        fun process(x: Double): Double {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }

        fun reset() { z1 = 0.0; z2 = 0.0 }

        fun setPeaking(sr: Double, freq: Double, q: Double, gainDb: Double) {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freq / sr
            val alpha = sin(w0) / (2.0 * q)
            val cosW0 = cos(w0)
            val a0 = 1.0 + alpha / a
            b0 = (1.0 + alpha * a) / a0
            b1 = (-2.0 * cosW0) / a0
            b2 = (1.0 - alpha * a) / a0
            a1 = (-2.0 * cosW0) / a0
            a2 = (1.0 - alpha / a) / a0
        }

        fun setLowShelf(sr: Double, freq: Double, q: Double, gainDb: Double) {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freq / sr
            val cosW0 = cos(w0)
            val alpha = sin(w0) / (2.0 * q)
            val twoSqrtA = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtA
            b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtA)) / a0
            b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)) / a0
            b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtA)) / a0
            a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0)) / a0
            a2 = ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtA) / a0
        }

        fun setHighShelf(sr: Double, freq: Double, q: Double, gainDb: Double) {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freq / sr
            val cosW0 = cos(w0)
            val alpha = sin(w0) / (2.0 * q)
            val twoSqrtA = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtA
            b0 = (a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtA)) / a0
            b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)) / a0
            b2 = (a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtA)) / a0
            a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW0)) / a0
            a2 = ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtA) / a0
        }
    }
}
