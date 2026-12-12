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
                2,       // Stereo
                true, 10, // 10-Band Pre-EQ
                true, 4,  // Multi-Band Compressor
                true, 10, // Post-EQ
                true      // Soft-Knee Auto-Limiter (Point 15.1)
            ).build()

            dynamics = DynamicsProcessing(0, audioSessionId, config).apply {
                enabled = true
                // Auto-Limiter: फुल वॉल्यूम/बेस पर स्पीकर फटने (clipping) से बचाता है
                val limiter = DynamicsProcessing.Limiter(
                    true, true, 0,
                    1.0f,   // attackTime ms
                    60.0f,  // releaseTime ms
                    10.0f,  // ratio (Soft-Knee compression)
                    -1.2f,  // threshold dB (0dB से पहले ही सेफ़ लिमिट)
                    0.0f    // postGain
                )
                setLimiterAllChannelsTo(limiter)
            }
        }

        // Virtual 3D Spatial Audio (Point 18)
        virtualizer = Virtualizer(0, audioSessionId).apply { enabled = false }
        reverb = PresetReverb(0, audioSessionId).apply { enabled = false }

        // Bluetooth Device Memory (Point 15.3)
        registerBluetoothProfileMemory()
    }

    // POINT 15.4: 4 Smart Presets (Bluetooth Special Tuning के साथ)
    fun applySmartPreset(presetName: String) {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return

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

        // Bluetooth Speaker पर Limiter और ज़्यादा सख्त ताकि स्पीकर वाइब्रेट होकर फटे नहीं
        if (presetName == "BLUETOOTH_SPEAKER") {
            val strictLimiter = DynamicsProcessing.Limiter(true, true, 0, 0.5f, 45f, 14f, -2.0f, 1.5f)
            dynamics?.setLimiterAllChannelsTo(strictLimiter)
        }
    }

    // POINT 15.2: AutoEQ Parametric/Graphic Values Apply करना
    fun applyAutoEqGains(tenBandGains: FloatArray) {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val eq = dynamics?.getPreEqByChannelIndex(0) ?: return
        for (i in tenBandGains.indices.take(10)) {
            eq.getBand(i).gain = tenBandGains[i]
        }
        dynamics?.setPreEqAllChannelsTo(eq)
    }

    // POINT 15.4: Dynamic Loudness (Night / Low Volume Fletcher-Munson Boost)
    fun setNightLoudnessBoost(enabled: Boolean) {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val postEq = dynamics?.getPostEqByChannelIndex(0) ?: return
        val boost = if (enabled) 2.8f else 0.0f
        postEq.getBand(0).gain = boost       // 32Hz
        postEq.getBand(1).gain = boost * 0.8f // 64Hz
        postEq.getBand(6).gain = boost * 0.5f // 2kHz Vocals
        postEq.getBand(8).gain = boost * 0.6f // 8kHz Treble
        dynamics?.setPostEqAllChannelsTo(postEq)
    }

    // POINT 14: Live Vocals & Music (Karaoke) Sliders (0.0f to 1.0f)
    fun setVocalMusicBalance(vocalLevel: Float, musicLevel: Float) {
        if (isBitPerfectEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val postEq = dynamics?.getPostEqByChannelIndex(0) ?: return
        // Human Vocal range: 500Hz – 4kHz (Bands 4, 5, 6, 7)
        val vocalGainDb = (vocalLevel - 1.0f) * 14.0f
        // Instruments/Bass/Sparkle: Bands 0, 1, 2, 8, 9
        val musicGainDb = (musicLevel - 1.0f) * 14.0f

        for (b in listOf(4, 5, 6, 7)) postEq.getBand(b).gain = vocalGainDb
        for (b in listOf(0, 1, 2, 8, 9)) postEq.getBand(b).gain = musicGainDb
        dynamics?.setPostEqAllChannelsTo(postEq)
    }

    // POINT 18: Virtual 3D Spatial Audio (Light / Medium / Hall)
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

    // POINT 16: Bit-Perfect / Direct 24-bit 192kHz USB DAC Bypass (Android 14+)
    fun setBitPerfectMode(enabled: Boolean): Boolean {
        isBitPerfectEnabled = enabled
        if (enabled) {
            // Bit-Perfect ऑन होने पर सभी EQ/DSP बाईपास ताकि शुद्ध डेटा DAC तक जाए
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

    // POINT 15.3: Bluetooth Device कनेक्ट होते ही उसकी सेव की हुई EQ प्रोफाइल लागू करना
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
