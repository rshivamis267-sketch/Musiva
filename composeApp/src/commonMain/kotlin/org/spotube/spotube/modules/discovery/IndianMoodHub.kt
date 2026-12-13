package org.spotube.spotube.modules.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MoodCardBg = Color(0xFF1C1C1E)
private val MoodItemBg = Color(0xFF2C2C2E)
private val MoodSelectedBg = Color(0xFF1A2C42)
private val MoodBorder = Color(0xFF38383A)
private val MoodBlue = Color(0xFF0A84FF)
private val MoodGreen = Color(0xFF30D158)
private val MoodWhite = Color(0xFFFFFFFF)
private val MoodGray = Color(0xFF8E8E93)

enum class MoodCategory(val title: String) {
    ALL("Top Indian"),
    GHAZAL("Ghazal & Mehfil"),
    FOLK("Lokgeet & Folk"),
    RAGA("Classical & Raga"),
    SOULFUL("Old & Soulful"),
    HIDDEN_GEMS("Hidden Gems")
}

data class IndianCuratedSong(
    val id: String,
    val title: String,
    val artist: String,
    val tag: String,
    val ragaOrMood: String,
    val category: MoodCategory,
    val isHiddenGem: Boolean = false,
)

val indianTopAndHiddenGems: List<IndianCuratedSong> = listOf(
    IndianCuratedSong(
        id = "gem_1",
        title = "Bhor Bhaye Panthi",
        artist = "Ustad Rashid Khan",
        tag = "Hidden Gem",
        ragaOrMood = "Raga Bhairavi • Morning Peace",
        category = MoodCategory.HIDDEN_GEMS,
        isHiddenGem = true
    ),
    IndianCuratedSong(
        id = "gem_2",
        title = "Kajri / Bundeli Monsoon Geet",
        artist = "Malini Awasthi",
        tag = "Folk Gem",
        ragaOrMood = "Bundeli Lokgeet • Rain",
        category = MoodCategory.FOLK,
        isHiddenGem = true
    ),
    IndianCuratedSong(
        id = "cls_1",
        title = "Ranjish Hi Sahi",
        artist = "Mehdi Hassan",
        tag = "Ghazal Classic",
        ragaOrMood = "Raga Yaman • Evening",
        category = MoodCategory.GHAZAL,
        isHiddenGem = false
    ),
    IndianCuratedSong(
        id = "gem_3",
        title = "Aaj Jaane Ki Zid Na Karo",
        artist = "Farida Khanum",
        tag = "Ghazal Gem",
        ragaOrMood = "Raga Yaman • Mehfil",
        category = MoodCategory.GHAZAL,
        isHiddenGem = true
    ),
    IndianCuratedSong(
        id = "cls_2",
        title = "Chhap Tilak Sab Chheeni",
        artist = "Abida Parveen & Rahat Fateh Ali",
        tag = "Sufi Classic",
        ragaOrMood = "Raga Yaman • Devotional",
        category = MoodCategory.RAGA,
        isHiddenGem = false
    ),
    IndianCuratedSong(
        id = "cls_3",
        title = "Yaad Na Jaye Beete Dinon Ki",
        artist = "Mohammed Rafi",
        tag = "Golden Classic",
        ragaOrMood = "Nostalgic • Evergreen",
        category = MoodCategory.SOULFUL,
        isHiddenGem = false
    )
)

fun getMoodPriorityList(
    mood: MoodCategory,
    songs: List<IndianCuratedSong> = indianTopAndHiddenGems,
): List<IndianCuratedSong> {
    val filtered = when (mood) {
        MoodCategory.ALL -> songs
        MoodCategory.HIDDEN_GEMS -> songs.filter { it.isHiddenGem || it.category == MoodCategory.HIDDEN_GEMS }
        else -> songs.filter { it.category == mood }
    }
    return filtered.sortedByDescending { it.isHiddenGem }
}

@Composable
fun IndianMoodHub(
    modifier: Modifier = Modifier,
    songs: List<IndianCuratedSong> = indianTopAndHiddenGems,
    statusMessage: String? = null,
    onSelectSong: (IndianCuratedSong) -> Unit = {},
) {
    var currentMood by remember { mutableStateOf(MoodCategory.ALL) }
    val moodList = remember(currentMood, songs) {
        getMoodPriorityList(currentMood, songs)
    }
    var selectedSongId by remember(moodList) {
        mutableStateOf(moodList.firstOrNull()?.id)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MoodCardBg)
            .border(0.5.dp, MoodBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BasicText(
            text = "INDIAN CLASSICS & HIDDEN GEMS",
            style = TextStyle(
                color = MoodGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            )
        )

        if (!statusMessage.isNullOrBlank()) {
            BasicText(
                text = statusMessage,
                style = TextStyle(
                    color = MoodGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MoodCategory.entries.forEach { mood ->
                val active = mood == currentMood
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) MoodBlue else MoodItemBg)
                        .clickable {
                            currentMood = mood
                            val top = getMoodPriorityList(mood, songs).firstOrNull()
                            if (top != null) {
                                selectedSongId = top.id
                                onSelectSong(top)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    BasicText(
                        text = mood.title,
                        style = TextStyle(
                            color = MoodWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            moodList.forEachIndexed { idx, song ->
                val isSelected = song.id == selectedSongId
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) MoodSelectedBg else MoodItemBg)
                        .border(
                            width = if (idx == 0) 1.dp else 0.5.dp,
                            color = if (isSelected) MoodBlue else MoodBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            selectedSongId = song.id
                            onSelectSong(song)
                        }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = "${if (idx == 0) "★ TOP • " else ""}${song.title}",
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                color = MoodWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        BasicText(
                            text = song.tag,
                            maxLines = 1,
                            style = TextStyle(
                                color = if (song.isHiddenGem) MoodGreen else MoodBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    BasicText(
                        text = "${song.artist} • ${song.ragaOrMood}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = MoodGray,
                            fontSize = 12.sp
                        )
                    )
                }
            }
        }
    }
}
