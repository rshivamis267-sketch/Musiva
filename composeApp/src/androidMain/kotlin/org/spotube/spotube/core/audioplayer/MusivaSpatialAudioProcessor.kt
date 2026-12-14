package org.spotube.spotube.core.audioplayer

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.tanh

@UnstableApi
class MusivaSpatialAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var isHighVolumeProtectionEnabled: Boolean = true

    private var sampleRate = 44100
    private var encoding = C.ENCODING_PCM_16BIT

    // 40ms ring buffer for real 3D Early Reflections + Binaural Crossfeed
    private var ringL = FloatArray(2048)
    private var ringR = FloatArray(2048)
    private var writePos = 0

    // Filter states
    private var bassL = 0f
    private var bassR = 0f
    private var lpRefL = 0f
    private var lpRefR = 0f
    private var airPrevL = 0f
    private var airPrevR = 0f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val isSupportedEncoding = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        if (inputAudioFormat.channelCount != 2 || !isSupportedEncoding) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate
        encoding = inputAudioFormat.encoding

        val bufferSize = ((sampleRate * 0.050f).toInt()).coerceAtLeast(2048)
        ringL = FloatArray(bufferSize)
        ringR = FloatArray(bufferSize)
        writePos = 0
        return inputAudioFormat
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
        val bufSize = ringL.size

        // Mode parameters (Strong, unmistakable 3D spatial tuning)
        val stereoWidth: Float
        val reflectionMix: Float
        val subBassDrive: Float
        val airBoost: Float
        val d1Ms: Float
        val d2Ms: Float

        when (mode) {
            SpatialAudioMode.OFF -> {
                stereoWidth = 1.0f; reflectionMix = 0.0f; subBassDrive = 0.0f; airBoost = 0.0f; d1Ms = 1f; d2Ms = 1f
            }
            SpatialAudioMode.STUDIO_3D -> {
                stereoWidth = 1.65f; reflectionMix = 0.16f; subBassDrive = 0.18f; airBoost = 0.20f; d1Ms = 9.5f; d2Ms = 15.2f
            }
            SpatialAudioMode.IMMERSIVE_PRO -> {
                stereoWidth = 2.25f; reflectionMix = 0.26f; subBassDrive = 0.24f; airBoost = 0.28f; d1Ms = 13.0f; d2Ms = 21.5f
            }
            SpatialAudioMode.CONCERT_HALL -> {
                stereoWidth = 2.60f; reflectionMix = 0.36f; subBassDrive = 0.20f; airBoost = 0.24f; d1Ms = 18.5f; d2Ms = 29.0f
            }
        }

        val delay1 = ((sampleRate * d1Ms) / 1000f).toInt().coerceIn(1, bufSize - 2)
        val delay2 = ((sampleRate * d2Ms) / 1000f).toInt().coerceIn(1, bufSize - 2)
        val haasDelay = ((sampleRate * 0.00045f).toInt()).coerceIn(1, bufSize - 2) // 0.45ms ITD

        val bassAlpha = 0.022f // ~110Hz
        val refDamp = 0.25f    // Warm room reflections (no metallic echo)

        val bytesPerFrame = if (encoding == C.ENCODING_PCM_FLOAT) 8 else 4

        while (inputBuffer.remaining() >= bytesPerFrame) {
            var left = if (encoding == C.ENCODING_PCM_FLOAT) inputBuffer.float else inputBuffer.short / 32768.0f
            var right = if (encoding == C.ENCODING_PCM_FLOAT) inputBuffer.float else inputBuffer.short / 32768.0f

            if (mode != SpatialAudioMode.OFF) {
                // 1. Sub-Bass separation (Bass center me punchy rahega, phatega nahi)
                bassL += bassAlpha * (left - bassL)
                bassR += bassAlpha * (right - bassR)
                val highL = left - bassL
                val highR = right - bassR

                // 2. Mid-Side 3D Widening sirf Mids/Highs par (Vocals clear, instruments 360° wide)
                val mid = (highL + highR) * 0.5f
                val side = (highL - highR) * 0.5f * stereoWidth
                var procL = mid + side
                var procR = mid - side

                // 3. Write to 3D Ring Buffer
                ringL[writePos] = procL
                ringR[writePos] = procR

                // 4. 3D Early Reflections + Cross-Channel Binaural Depth
                val idx1 = (writePos - delay1 + bufSize) % bufSize
                val idx2 = (writePos - delay2 + bufSize) % bufSize
                val idxHaas = (writePos - haasDelay + bufSize) % bufSize

                // Cross-reflections create out-of-head 3D space
                val rawRefL = ringR[idx1] * 0.65f - ringL[idx2] * 0.35f
                val rawRefR = ringL[idx1] * 0.65f - ringR[idx2] * 0.35f

                lpRefL += refDamp * (rawRefL - lpRefL)
                lpRefR += refDamp * (rawRefR - lpRefR)

                // Subtle Haas on right channel side component for 3D depth
                procL = procL + (lpRefL * reflectionMix)
                procR = (procR * 0.85f + ringR[idxHaas] * 0.15f) + (lpRefR * reflectionMix)

                // 5. Recombine with Punchy Mono-Locked Sub-Bass
                val monoBass = (bassL + bassR) * 0.5f
                val punchyBass = monoBass + tanh((monoBass * 2.2f).toDouble()).toFloat() * subBassDrive

                left = procL + punchyBass
                right = procR + punchyBass

                // 6. Crystal Air Exciter
                val airL = left - airPrevL
                val airR = right - airPrevR
                airPrevL = left
                airPrevR = right
                left += airL * airBoost * 0.30f
                right += airR * airBoost * 0.30f
            }

            // 7. Analog Soft-Clipper (Tez awaaz me zero distortion)
            if (isHighVolumeProtectionEnabled) {
                left = softLimit(left)
                right = softLimit(right)
            }

            if (encoding == C.ENCODING_PCM_FLOAT) {
                out.putFloat(left.coerceIn(-1.0f, 1.0f))
                out.putFloat(right.coerceIn(-1.0f, 1.0f))
            } else {
                out.putShort((left.coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort())
                out.putShort((right.coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort())
            }

            writePos = (writePos + 1) % bufSize
        }

        out.flip()
    }

    private fun softLimit(x: Float): Float {
        return if (x > 0.72f || x < -0.72f) {
            tanh((x * 1.2f).toDouble()).toFloat() * 0.95f
        } else {
            x
        }
    }

    override fun onFlush() {
        ringL.fill(0f)
        ringR.fill(0f)
        writePos = 0
        bassL = 0f; bassR = 0f
        lpRefL = 0f; lpRefR = 0f
        airPrevL = 0f; airPrevR = 0f
    }
}
