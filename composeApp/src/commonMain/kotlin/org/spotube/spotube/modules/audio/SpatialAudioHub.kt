package org.spotube.spotube.modules.audio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SpatialCardBg = Color(0xFF1C1C1E)
private val SpatialItemBg = Color(0xFF2C2C2E)
private val SpatialSelectedBg = Color(0xFF1A2C42)
private val SpatialBorder = Color(0xFF38383A)
private val SpatialBlue = Color(0xFF0A84FF)
private val SpatialGreen = Color(0xFF30D158)
private val SpatialGray = Color(0xFF8E8E93)
private val SpatialWhite = Color(0xFFFFFFFF)

enum class SpatialMode(
    val label: String,
    val crossfeedPercent: Int,
    val hrtfDepthPercent: Int,
    val hallDecayLabel: String,
    val summary: String,
) {
    LIGHT(
        label = "Light",
        crossfeedPercent = 18,
        hrtfDepthPercent = 25,
        hallDecayLabel = "Tight Room (0.2s)",
        summary = "Natural stereo crossfeed with subtle earbud widening"
    ),
    MEDIUM(
        label = "Medium",
        crossfeedPercent = 32,
        hrtfDepthPercent = 50,
        hallDecayLabel = "Studio Stage (0.6s)",
        summary = "Balanced crossfeed + 3D stage depth for everyday earbuds"
    ),
    HALL(
        label = "Hall",
        crossfeedPercent = 45,
        hrtfDepthPercent = 80,
        hallDecayLabel = "Concert Hall (1.4s)",
        summary = "Wide spatial imaging & spacious hall reverb tail"
    )
}

data class SpatialAudioConfig(
    val isEnabled: Boolean = false,
    val mode: SpatialMode = SpatialMode.MEDIUM,
)

@Composable
fun SpatialAudioHub(
    modifier: Modifier = Modifier,
    initialConfig: SpatialAudioConfig = SpatialAudioConfig(),
    onConfigChanged: (SpatialAudioConfig) -> Unit = {},
) {
    var config by remember(initialConfig) { mutableStateOf(initialConfig) }

    fun updateConfig(next: SpatialAudioConfig) {
        config = next
        onConfigChanged(next)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SpatialCardBg)
            .border(0.5.dp, SpatialBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    text = "VIRTUAL 3D SPATIAL AUDIO",
                    style = TextStyle(
                        color = SpatialGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                )
                BasicText(
                    text = "HRTF + Stereo Crossfeed",
                    style = TextStyle(
                        color = SpatialWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (config.isEnabled) SpatialSelectedBg else SpatialItemBg)
                    .border(
                        0.5.dp,
                        if (config.isEnabled) SpatialGreen else SpatialBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable {
                        updateConfig(config.copy(isEnabled = !config.isEnabled))
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                BasicText(
                    text = if (config.isEnabled) "ON" else "OFF",
                    style = TextStyle(
                        color = if (config.isEnabled) SpatialGreen else SpatialGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SpatialMode.entries.forEach { mode ->
                val selected = config.mode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                !config.isEnabled -> SpatialItemBg
                                selected -> SpatialBlue
                                else -> SpatialItemBg
                            }
                        )
                        .border(
                            0.5.dp,
                            if (selected && config.isEnabled) SpatialBlue else SpatialBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable(enabled = config.isEnabled) {
                            updateConfig(config.copy(mode = mode))
                        }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = mode.label,
                        style = TextStyle(
                            color = if (config.isEnabled) SpatialWhite else SpatialGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SpatialItemBg)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BasicText(
                text = if (config.isEnabled) {
                    "Mode: ${config.mode.label} • Crossfeed ${config.mode.crossfeedPercent}% • HRTF ${config.mode.hrtfDepthPercent}%"
                } else {
                    "Spatial processing is OFF — Standard stereo playback"
                },
                style = TextStyle(
                    color = if (config.isEnabled) SpatialWhite else SpatialGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            BasicText(
                text = if (config.isEnabled) {
                    "${config.mode.hallDecayLabel} — ${config.mode.summary}"
                } else {
                    "Toggle ON to enable Light, Medium, or Hall surround feel on standard earbuds."
                },
                style = TextStyle(
                    color = SpatialGray,
                    fontSize = 11.sp
                )
            )
        }
    }
}
