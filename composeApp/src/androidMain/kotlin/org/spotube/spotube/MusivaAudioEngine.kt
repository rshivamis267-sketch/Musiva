package org.spotube.spotube

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.os.Build

class MusivaAudioEngine(private val context: Context, private val audioSessionId: Int) {

    private var dynamics: DynamicsProcessing? = null
    private var virtualizer: Virtualizer? = null
    private var reverb: PresetReverb? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val prefs = context.getSharedPreferences("musiva_audio_profiles", Context.MODE_PRIVATE)

    var isBitPerfectEnabled: Boolean = false
        private set

    var isSpatialAudioEnabled: Boolean = false
        private set

    var currentSpatialMode: String = "MEDIUM"
        private set

    fun initEngine() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                true, 10,
                true, 4,
                true, 10,
                true
            ).build()

            dynamics = DynamicsProcessing(0, audioSessionId, config).apply {
                enabled = true
                // Soft-Knee Auto-Limiter: full volume/bass par speaker fatne se bachata hai
                val limiter = DynamicsProcessing.Limiter(
                    true, true, 0,
                    1.0f, 60.0f, 10.0f, -1.2f, 0.0f
                )
                setLimiterAllChannelsTo(limiter)
            }
        }

        // Virtual 3D Spatial Audio
        virtualizer = Virtualizer(0, audioSessionId).apply { enabled = false }
        reverb = PresetReverb(0, audioSessionId).apply { enabled = false }

        // Bluetooth Device Memory
        registerBluetoothProfileMemory()
    }

    // 4 Smart Presets (Bluetooth Special Tuning ke saath)
    fun applySmartPreset(presetName: String) {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return

        val gains: FloatArray = when (presetName) {
            "OLD_CLASSICS" -> floatArrayOf(0f, 0.5f, 0f, -2.5f, -1.5f, 1.0f, 3.0f, 3.2f, 1.5f, 1.0f)
            "DESI_HIPHOP" -> floatArrayOf(4.5f, 4.0f, 1.5f, 0f, -2.0f, 0.5f, 1.0f, 1.5f, 2.5f, 3.5f)
            "BUDGET_EARBUDS" -> floatArrayOf(1.5f, 3.0f, -3.0f, -1.0f, 0.5f, 1.0f, 1.5f, -1.5f, -3.5f, 1.0f)
            "BLUETOOTH_SPEAKER" -> floatArrayOf(-2.0f, 1.5f, 3.0f, -1.0f, 0.5f, 2.0f, 3.0f, 2.5f, 2.0f, 1.5f)
            else -> FloatArray(10) { 0f }
        }

        val eq = dynamics?.getPreEqByChannelIndex(0) ?: return
        for (i in gains.indices) {
            eq.getBand(i).gain = gains[i]
        }
        dynamics?.setPreEqAllChannelsTo(eq)

        if (presetName == "BLUETOOTH_SPEAKER") {
            val strictLimiter = DynamicsProcessing.Limiter(true, true, 0, 0.5f, 45f, 14f, -2.0f, 1.5f)
            dynamics?.setLimiterAllChannelsTo(strictLimiter)
        }
    }

    // AutoEQ 10-band gains apply karna
    fun applyAutoEqGains(tenBandGains: FloatArray) {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val eq = dynamics?.getPreEqByChannelIndex(0) ?: return
        for (i in tenBandGains.indices.take(10)) {
            eq.getBand(i).gain = tenBandGains[i]
        }
        dynamics?.setPreEqAllChannelsTo(eq)
    }

    // Night / Low Volume Boost (Dynamic Loudness)
    fun setNightLoudnessBoost(enabled: Boolean) {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val postEq = dynamics?.getPostEqByChannelIndex(0) ?: return
        val boost = if (enabled) 2.8f else 0.0f
        postEq.getBand(0).gain = boost
        postEq.getBand(1).gain = boost * 0.8f
        postEq.getBand(6).gain = boost * 0.5f
        postEq.getBand(8).gain = boost * 0.6f
        dynamics?.setPostEqAllChannelsTo(postEq)
    }

    // Live Vocals & Music (Karaoke) Sliders (0.0f se 1.0f)
    fun setVocalMusicBalance(vocalLevel: Float, musicLevel: Float) {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val postEq = dynamics?.getPostEqByChannelIndex(0) ?: return
        val vocalGainDb = (vocalLevel - 1.0f) * 14.0f
        val musicGainDb = (musicLevel - 1.0f) * 14.0f

        for (b in listOf(4, 5, 6, 7)) postEq.getBand(b).gain = vocalGainDb
        for (b in listOf(0, 1, 2, 8, 9)) postEq.getBand(b).gain = musicGainDb
        dynamics?.setPostEqAllChannelsTo(postEq)
    }

    // Virtual 3D Spatial Audio (LIGHT / MEDIUM / HALL) + Earbud Crossfeed Balance
    fun setSpatialAudio(enabled: Boolean, mode: String) {
        val normalizedMode = mode.uppercase()
        currentSpatialMode = normalizedMode

        if (isBitPerfectEnabled) {
            isSpatialAudioEnabled = false
            virtualizer?.enabled = false
            reverb?.enabled = false
            return
        }

        isSpatialAudioEnabled = enabled
        virtualizer?.enabled = enabled
        reverb?.enabled = enabled

        if (!enabled) {
            resetSpatialPostEq()
            return
        }

        val strength: Short = when (normalizedMode) {
            "LIGHT" -> 380
            "MEDIUM" -> 680
            "HALL" -> 920
            else -> 600
        }
        runCatching { virtualizer?.setStrength(strength) }

        reverb?.preset = when (normalizedMode) {
            "HALL" -> PresetReverb.PRESET_LARGEHALL
            "MEDIUM" -> PresetReverb.PRESET_MEDIUMROOM
            else -> PresetReverb.PRESET_SMALLROOM
        }

        applySpatialCrossfeedPostEq(normalizedMode)
    }

    private fun applySpatialCrossfeedPostEq(mode: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val postEq = dynamics?.getPostEqByChannelIndex(0) ?: return
        when (mode) {
            "LIGHT" -> {
                postEq.getBand(0).gain = 0.6f
                postEq.getBand(7).gain = 0.8f
                postEq.getBand(8).gain = 1.0f
            }
            "MEDIUM" -> {
                postEq.getBand(0).gain = 1.0f
                postEq.getBand(7).gain = 1.2f
                postEq.getBand(8).gain = 1.6f
            }
            "HALL" -> {
                postEq.getBand(0).gain = 1.2f
                postEq.getBand(3).gain = -1.0f
                postEq.getBand(7).gain = 1.5f
                postEq.getBand(8).gain = 2.0f
            }
            else -> resetSpatialPostEq()
        }
        dynamics?.setPostEqAllChannelsTo(postEq)
    }

    private fun resetSpatialPostEq() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val postEq = dynamics?.getPostEqByChannelIndex(0) ?: return
        for (i in 0 until postEq.bandCount) {
            postEq.getBand(i).gain = 0.0f
        }
        dynamics?.setPostEqAllChannelsTo(postEq)
    }

    // Bit-Perfect 24-bit/192kHz USB DAC Bypass (Android 14+)
    fun setBitPerfectMode(enabled: Boolean): Boolean {
        isBitPerfectEnabled = enabled
        if (enabled) {
            isSpatialAudioEnabled = false
            dynamics?.enabled = false
            virtualizer?.enabled = false
            reverb?.enabled = false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val usbDevice = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                    .firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_USB_DEVICE
                    }
                if (usbDevice != null) {
                    val format = AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_24BIT_PACKED)
                        .setSampleRate(192000)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                    val attrs = AudioMixerAttributes.Builder(format)
                        .setMixerBehavior(AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT)
                        .build()
                    return audioManager.setPreferredMixerAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                        usbDevice,
                        attrs
                    )
                }
            }
        } else {
            dynamics?.enabled = true
        }
        return true
    }

    private fun registerBluetoothProfileMemory() {
        audioManager.registerAudioDeviceCallback(object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                val btDevice = addedDevices?.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                } ?: return
                val savedPreset = prefs.getString("bt_${btDevice.productName}", "BLUETOOTH_SPEAKER")
                applySmartPreset(savedPreset ?: "BLUETOOTH_SPEAKER")
            }
        }, null)
    }

    fun release() {
        dynamics?.release()
        virtualizer?.release()
        reverb?.release()
    }
}
