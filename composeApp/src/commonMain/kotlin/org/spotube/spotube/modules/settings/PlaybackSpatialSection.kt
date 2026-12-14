package org.spotube.spotube.modules.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PlaybackCardBg = Color(0xFF1C1C1E)
private val PlaybackItemBg = Color(0xFF2C2C2E)
private val PlaybackSelectedBg = Color(0xFF1A2C42)
private val PlaybackBorder = Color(0xFF38383A)
private val PlaybackBlue = Color(0xFF0A84FF)
private val PlaybackGreen = Color(0xFF30D158)
private val PlaybackWhite = Color(0xFFFFFFFF)
private val PlaybackGray = Color(0xFF8E8E93)

enum class PlaybackSpatialMode(
    val label: String,
    val apiCode: String,
    val crossfeedPercent: Int,
    val hrtfDepthPercent: Int,
    val stageSummary: String
) {
    LIGHT(
        label = "Light",
        apiCode = "LIGHT",
        crossfeedPercent = 18,
        hrtfDepthPercent = 25,
        stageSummary = "Subtle stereo crossfeed & natural earbud widening"
    ),
    MEDIUM(
        label = "Medium",
        apiCode = "MEDIUM",
        crossfeedPercent = 32,
        hrtfDepthPercent = 50,
        stageSummary = "Balanced 3D stage & crossfeed for everyday earbuds"
    ),
    HALL(
        label = "Hall",
        apiCode = "HALL",
        crossfeedPercent = 45,
        hrtfDepthPercent = 80,
        stageSummary = "Wide hall surround feel & spacious depth"
    )
}

@Composable
fun PlaybackSpatialSection(
    modifier: Modifier = Modifier,
    initialEnabled: Boolean = false,
    initialMode: PlaybackSpatialMode = PlaybackSpatialMode.MEDIUM,
    onSpatialChanged: (enabled: Boolean, modeCode: String) -> Unit = { _, _ -> }
) {
    var isEnabled by remember(initialEnabled) { mutableStateOf(initialEnabled) }
    var selectedMode by remember(initialMode) { mutableStateOf(initialMode) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(PlaybackCardBg)
            .border(0.5.dp, PlaybackBorder, RoundedCornerShape(18.dp))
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
                    text = "3D SPATIAL AUDIO",
                    style = TextStyle(
                        color = PlaybackGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                )
                BasicText(
                    text = "HRTF + Stereo Crossfeed",
                    style = TextStyle(
                        color = PlaybackWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isEnabled) PlaybackSelectedBg else PlaybackItemBg)
                    .border(
                        0.5.dp,
                        if (isEnabled) PlaybackGreen else PlaybackBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable {
                        val nextEnabled = !isEnabled
                        isEnabled = nextEnabled
                        onSpatialChanged(nextEnabled, selectedMode.apiCode)
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                BasicText(
                    text = if (isEnabled) "ON" else "OFF",
                    style = TextStyle(
                        color = if (isEnabled) PlaybackGreen else PlaybackGray,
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
            PlaybackSpatialMode.entries.forEach { mode ->
                val active = isEnabled && selectedMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) PlaybackBlue else PlaybackItemBg)
                        .border(
                            0.5.dp,
                            if (active) PlaybackBlue else PlaybackBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable(enabled = isEnabled) {
                            selectedMode = mode
                            onSpatialChanged(true, mode.apiCode)
                        }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = mode.label,
                        style = TextStyle(
                            color = if (isEnabled) PlaybackWhite else PlaybackGray,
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
                .background(PlaybackItemBg)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BasicText(
                text = if (isEnabled) {
                    "Mode: ${selectedMode.label} • Crossfeed ${selectedMode.crossfeedPercent}% • HRTF ${selectedMode.hrtfDepthPercent}%"
                } else {
                    "3D Spatial Audio is OFF — Standard stereo playback"
                },
                style = TextStyle(
                    color = if (isEnabled) PlaybackWhite else PlaybackGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            BasicText(
                text = if (isEnabled) {
                    selectedMode.stageSummary
                } else {
                    "Turn ON to switch between Light, Medium, or Hall surround feel."
                },
                style = TextStyle(
                    color = PlaybackGray,
                    fontSize = 11.sp
                )
            )
        }
    }
}
