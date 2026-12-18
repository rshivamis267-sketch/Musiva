package com.musiva.music

import android.content.Context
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

    fun initEngine() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,        // Stereo
                true, 10, // 10-Band Pre-EQ
                true, 4,  // 4-Band Multi-Band Compressor
                true, 10, // Post-EQ
                true      // Soft-Knee Auto-Limiter
            ).build()

            dynamics = DynamicsProcessing(0, audioSessionId, config).apply {
                enabled = true
            }
            // Start hote hi Premium Earbuds mastering + 4-Band MBC apply kar do
            applyPremiumEarbudsMode()
        }

        // Legacy effects default OFF rahenge (kyunki ab humara PCM MusivaSpatialAudioProcessor chalega)
        virtualizer = Virtualizer(0, audioSessionId).apply { enabled = false }
        reverb = PresetReverb(0, audioSessionId).apply { enabled = false }

        // Bluetooth Device Memory
        registerBluetoothProfileMemory()
    }

    // PREMIUM EARBUDS MODE: Harman EQ + 4-Band MBC + True-Peak Limiter (Tez awaaz me zero distortion)
    fun applyPremiumEarbudsMode() {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val dp = dynamics ?: return

        // 1. Harman-Inspired Earbud EQ (32Hz to 16kHz)
        val harmanGains = floatArrayOf(3.8f, 3.2f, 0.8f, -1.8f, -0.5f, 0.8f, 2.2f, -1.2f, 1.5f, 3.0f)
        val preEq = dp.getPreEqByChannelIndex(0)
        for (i in harmanGains.indices) {
            preEq.getBand(i).gain = harmanGains[i]
        }
        dp.setPreEqAllChannelsTo(preEq)

        // 2. 4-Band Multi-Band Compressor (Tez awaaz par bhi crystal clear & punchy)
        val mbc = dp.getMbcByChannelIndex(0)
        // Band 0: Sub/Bass (0 - 150Hz) -> Deep & tight
        mbc.getBand(0).apply {
            isEnabled = true
            cutoffFrequency = 150f
            attackTime = 8f
            releaseTime = 80f
            ratio = 2.8f
            threshold = -14f
            kneeWidth = 6f
            postGain = 1.5f
        }
        // Band 1: Low-Mids (150Hz - 800Hz) -> Muddy sound hatata hai
        mbc.getBand(1).apply {
            isEnabled = true
            cutoffFrequency = 800f
            attackTime = 12f
            releaseTime = 100f
            ratio = 2.0f
            threshold = -16f
            kneeWidth = 6f
            postGain = 0.0f
        }
        // Band 2: Vocals/Presence (800Hz - 4.5kHz) -> Crystal clear vocals
        mbc.getBand(2).apply {
            isEnabled = true
            cutoffFrequency = 4500f
            attackTime = 10f
            releaseTime = 90f
            ratio = 2.2f
            threshold = -15f
            kneeWidth = 6f
            postGain = 1.2f
        }
        // Band 3: Treble/Air (4.5kHz+) -> High volume par kaan me chubhan rokta hai
        mbc.getBand(3).apply {
            isEnabled = true
            cutoffFrequency = 20000f
            attackTime = 3f
            releaseTime = 50f
            ratio = 3.2f
            threshold = -13f
            kneeWidth = 4f
            postGain = 0.8f
        }
        dp.setMbcAllChannelsTo(mbc)

        // 3. True-Peak Soft-Knee Limiter
        val proLimiter = DynamicsProcessing.Limiter(
            true, true, 0,
            0.5f,   // attackTime ms
            55.0f,  // releaseTime ms
            12.0f,  // ratio
            -0.8f,  // threshold dB
            1.0f    // gentle loudness boost
        )
        dp.setLimiterAllChannelsTo(proLimiter)
    }

    // Smart Presets
    fun applySmartPreset(presetName: String) {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return

        if (presetName == "PREMIUM_EARBUDS") {
            applyPremiumEarbudsMode()
            return
        }

        // 10-Band Gains (32Hz, 64Hz, 125Hz, 250Hz, 500Hz, 1kHz, 2kHz, 4kHz, 8kHz, 16kHz)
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

    fun applyAutoEqGains(tenBandGains: FloatArray) {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val eq = dynamics?.getPreEqByChannelIndex(0) ?: return
        for (i in tenBandGains.indices.take(10)) {
            eq.getBand(i).gain = tenBandGains[i]
        }
        dynamics?.setPreEqAllChannelsTo(eq)
    }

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

    fun setVocalMusicBalance(vocalLevel: Float, musicLevel: Float) {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val postEq = dynamics?.getPostEqByChannelIndex(0) ?: return
        val vocalGainDb = (vocalLevel - 1.0f) * 14.0f
        val musicGainDb = (musicLevel - 1.0f) * 14.0f

        for (b in listOf(4, 5, 6, 7)) postEq.getBand(b).gain = vocalGainDb
        for (b in listOf(0, 1, 2, 8, 9)) postEq.getBand(b).gain = musicGainDb
        dynamics?.setPostEqAllChannelsTo(postEq)
    }

    // Legacy 3D fallback (sirf tab use hoga jab PCM spatial processor off ho)
    fun setSpatialAudio(enabled: Boolean, mode: String) {
        if (isBitPerfectEnabled) return
        virtualizer?.enabled = enabled
        reverb?.enabled = enabled
        if (!enabled) return

        val strength: Short = when (mode) {
            "LIGHT" -> 350
            "MEDIUM" -> 650
            "HALL" -> 950
            else -> 500
        }
        virtualizer?.setStrength(strength)
        reverb?.preset = when (mode) {
            "HALL" -> PresetReverb.PRESET_LARGEHALL
            "MEDIUM" -> PresetReverb.PRESET_MEDIUMROOM
            else -> PresetReverb.PRESET_SMALLROOM
        }
    }

    fun setBitPerfectMode(enabled: Boolean): Boolean {
        isBitPerfectEnabled = enabled
        if (enabled) {
            dynamics?.enabled = false
            virtualizer?.enabled = false
            reverb?.enabled = false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val usbDevice = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                    .firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE }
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
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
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
                // Default ab PREMIUM_EARBUDS rakha hai
                val savedPreset = prefs.getString("bt_${btDevice.productName}", "PREMIUM_EARBUDS")
                applySmartPreset(savedPreset ?: "PREMIUM_EARBUDS")
            }
        }, null)
    }

    fun release() {
        dynamics?.release()
        virtualizer?.release()
        reverb?.release()
    }
}
