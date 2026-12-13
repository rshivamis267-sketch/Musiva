package org.spotube.spotube.core.audioplayer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SpatialAudioBridge {
    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _mode = MutableStateFlow("MEDIUM")
    val mode: StateFlow<String> = _mode.asStateFlow()

    fun update(enabled: Boolean, mode: String) {
        _enabled.value = enabled
        _mode.value = mode.uppercase()
    }
}
