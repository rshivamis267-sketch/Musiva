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
    val lyricsHint: String = "",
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
        lyricsHint = "bhor bhaye panthi re aawan ko",
        category = MoodCategory.HIDDEN_GEMS,
        isHiddenGem = true
    ),
    IndianCuratedSong(
        id = "gem_2",
        title = "Kajri / Bundeli Monsoon Geet",
        artist = "Malini Awasthi",
        tag = "Folk Gem",
        ragaOrMood = "Bundeli Lokgeet • Rain",
        lyricsHint = "sawani ghata ghir aayi",
        category = MoodCategory.FOLK,
        isHiddenGem = true
    ),
    IndianCuratedSong(
        id = "cls_1",
        title = "Ranjish Hi Sahi",
        artist = "Mehdi Hassan",
        tag = "Ghazal Classic",
        ragaOrMood = "Raga Yaman • Evening",
        lyricsHint = "ranjish hi sahi dil hi dukhane ke liye",
        category = MoodCategory.GHAZAL,
        isHiddenGem = false
    ),
    IndianCuratedSong(
        id = "gem_3",
        title = "Aaj Jaane Ki Zid Na Karo",
        artist = "Farida Khanum",
        tag = "Ghazal Gem",
        ragaOrMood = "Raga Yaman • Mehfil",
        lyricsHint = "aaj jaane ki zid na karo",
        category = MoodCategory.GHAZAL,
        isHiddenGem = true
    ),
    IndianCuratedSong(
        id = "cls_2",
        title = "Chhap Tilak Sab Chheeni",
        artist = "Abida Parveen & Rahat Fateh Ali",
        tag = "Sufi Classic",
        ragaOrMood = "Raga Yaman • Devotional",
        lyricsHint = "chhap tilak sab chheeni re mose naina milai ke",
        category = MoodCategory.RAGA,
        isHiddenGem = false
    ),
    IndianCuratedSong(
        id = "cls_3",
        title = "Yaad Na Jaye Beete Dinon Ki",
        artist = "Mohammed Rafi",
        tag = "Golden Classic",
        ragaOrMood = "Nostalgic • Evergreen",
        lyricsHint = "yaad na jaye beete dinon ki",
        category = MoodCategory.SOULFUL,
        isHiddenGem = false
    )
)

fun getMoodPriorityList(
    mood: MoodCategory,
    songs: List<IndianCuratedSong> = indianTopAndHiddenGems,
    query: String = "",
): List<IndianCuratedSong> {
    val cleanQuery = query.trim().lowercase()

    val filtered = songs.filter { song ->
        val moodMatch = when (mood) {
            MoodCategory.ALL -> true
            MoodCategory.HIDDEN_GEMS -> song.isHiddenGem || song.category == MoodCategory.HIDDEN_GEMS
            else -> song.category == mood
        }
        if (!moodMatch) return@filter false

        if (cleanQuery.isEmpty()) return@filter true

        song.title.lowercase().contains(cleanQuery) ||
            song.artist.lowercase().contains(cleanQuery) ||
            song.ragaOrMood.lowercase().contains(cleanQuery) ||
            song.lyricsHint.lowercase().contains(cleanQuery) ||
            song.tag.lowercase().contains(cleanQuery)
    }

    return filtered.sortedWith(
        compareByDescending<IndianCuratedSong> { song ->
            if (cleanQuery.isEmpty()) 0 else searchMatchScore(song, cleanQuery)
        }.thenByDescending { it.isHiddenGem }
    )
}

private fun searchMatchScore(song: IndianCuratedSong, query: String): Int {
    var score = 0
    if (song.title.lowercase().contains(query)) score += 40
    if (song.lyricsHint.lowercase().contains(query)) score += 35
    if (song.ragaOrMood.lowercase().contains(query)) score += 30
    if (song.artist.lowercase().contains(query)) score += 20
    if (song.tag.lowercase().contains(query)) score += 15
    return score
}

@Composable
fun IndianMoodHub(
    modifier: Modifier = Modifier,
    songs: List<IndianCuratedSong> = indianTopAndHiddenGems,
    externalQuery: String = "",
    statusMessage: String? = null,
    onSelectSong: (IndianCuratedSong) -> Unit = {},
) {
    var currentMood by remember { mutableStateOf(MoodCategory.ALL) }
    var activeQuery by remember(externalQuery) { mutableStateOf(externalQuery) }

    val moodList = remember(currentMood, songs, activeQuery) {
        getMoodPriorityList(
            mood = currentMood,
            songs = songs,
            query = activeQuery
        )
    }
    var selectedSongId by remember(moodList) {
        mutableStateOf(moodList.firstOrNull()?.id)
    }

    val quickFilters = listOf(
        "" to "All",
        "yaad" to "Lyrics: Yaad",
        "yaman" to "Raga Yaman",
        "bhairavi" to "Bhairavi",
        "bundeli" to "Bundeli",
        "ghazal" to "Ghazal"
    )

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

        // Search / Lyrics / Raga quick filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickFilters.forEach { (q, label) ->
                val isSelected = activeQuery.equals(q, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) MoodSelectedBg else MoodItemBg)
                        .border(
                            0.5.dp,
                            if (isSelected) MoodBlue else MoodBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            activeQuery = q
                            val top = getMoodPriorityList(
                                mood = currentMood,
                                songs = songs,
                                query = q
                            ).firstOrNull()
                            if (top != null) {
                                selectedSongId = top.id
                                onSelectSong(top)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    BasicText(
                        text = label,
                        style = TextStyle(
                            color = if (isSelected) MoodBlue else MoodGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        // Mood buttons row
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
                            val top = getMoodPriorityList(
                                mood = mood,
                                songs = songs,
                                query = activeQuery
                            ).firstOrNull()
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

        // Updated list based on search + mood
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
