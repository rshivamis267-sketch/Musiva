package org.spotube.spotube.core.audioplayer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LuxuryMasteringMode(val label: String) {
    OFF("Off (Pure Direct)"),
    LUXURY_TUBE("Luxury Tube & Velvet"),
    STUDIO_REFERENCE("Studio Reference Master")
}

enum class SpatialAudioMode(val label: String) {
    OFF("Off"),
    STUDIO_3D("Studio 3D"),
    IMMERSIVE_PRO("Immersive 3D Pro"),
    CONCERT_HALL("360° Concert Hall")
}

object MusivaSpatialSettings {
    private val _masteringMode = MutableStateFlow(LuxuryMasteringMode.LUXURY_TUBE)
    val masteringMode: StateFlow<LuxuryMasteringMode> = _masteringMode.asStateFlow()

    @Volatile
    var currentMasteringMode: LuxuryMasteringMode = LuxuryMasteringMode.LUXURY_TUBE
        private set

    fun setMasteringMode(newMode: LuxuryMasteringMode) {
        currentMasteringMode = newMode
        _masteringMode.value = newMode
    }

    private val _mode = MutableStateFlow(SpatialAudioMode.OFF)
    val mode: StateFlow<SpatialAudioMode> = _mode.asStateFlow()

    @Volatile
    var currentMode: SpatialAudioMode = SpatialAudioMode.OFF
        private set

    fun setMode(newMode: SpatialAudioMode) {
        currentMode = newMode
        _mode.value = newMode
    }
}
