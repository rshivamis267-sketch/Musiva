package org.spotube.spotube.core.audioplayer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SpatialAudioMode(val label: String) {
    OFF("Off"),
    STUDIO_3D("Studio 3D"),
    IMMERSIVE_PRO("Immersive 3D Pro"),
    CONCERT_HALL("360° Concert Hall")
}

object MusivaSpatialSettings {
    private val _mode = MutableStateFlow(SpatialAudioMode.IMMERSIVE_PRO)
    val mode: StateFlow<SpatialAudioMode> = _mode.asStateFlow()

    @Volatile
    var currentMode: SpatialAudioMode = SpatialAudioMode.IMMERSIVE_PRO
        private set

    fun setMode(newMode: SpatialAudioMode) {
        currentMode = newMode
        _mode.value = newMode
    }
}
