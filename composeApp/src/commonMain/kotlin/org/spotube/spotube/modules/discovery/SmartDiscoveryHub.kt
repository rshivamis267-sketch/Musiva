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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HubCardBg = Color(0xFF1C1C1E)
private val HubSurfaceBg = Color(0xFF2C2C2E)
private val HubActiveBg = Color(0xFF1A2C42)
private val HubBorder = Color(0xFF38383A)
private val HubAccentBlue = Color(0xFF0A84FF)
private val HubAccentGreen = Color(0xFF30D158)
private val HubTextPrimary = Color(0xFFFFFFFF)
private val HubTextSecondary = Color(0xFF8E8E93)

enum class IndianMood(val label: String, val tagHint: String) {
    ALL("All Moods", "All"),
    GHAZAL_SHAM("Ghazal & Mehfil", "Ghazal"),
    INDIAN_FOLK("Lokgeet & Folk", "Folk"),
    CLASSICAL_RAGA("Classical & Raga", "Raga"),
    RAIN_ROMANTIC("Monsoon & Soul", "Soulful"),
    HIDDEN_GEMS("Hidden Gems", "Underrated")
}

data class DiscoveryTrack(
    val id: String,
    val title: String,
    val artist: String,
    val category: String, // Classic, Ghazal, Folk, Hidden Gem
    val raga: String,
    val lyricsSnippet: String,
    val mood: IndianMood,
    val sourceName: String,
    val bitrateKbps: Int,
    val format: String,
    val isHiddenGem: Boolean = false,
)

fun List<DiscoveryTrack>.rankByHighestQuality(
    query: String = "",
    selectedMood: IndianMood = IndianMood.ALL,
): List<DiscoveryTrack> {
    val cleanQuery = query.trim().lowercase()

    return this
        .filter { track ->
            val moodMatch = when (selectedMood) {
                IndianMood.ALL -> true
                IndianMood.HIDDEN_GEMS -> track.isHiddenGem || track.mood == IndianMood.HIDDEN_GEMS
                else -> track.mood == selectedMood
            }
            if (!moodMatch) return@filter false

            if (cleanQuery.isEmpty()) return@filter true

            track.title.lowercase().contains(cleanQuery) ||
                track.artist.lowercase().contains(cleanQuery) ||
                track.raga.lowercase().contains(cleanQuery) ||
                track.lyricsSnippet.lowercase().contains(cleanQuery) ||
                track.category.lowercase().contains(cleanQuery) ||
                track.mood.label.lowercase().contains(cleanQuery)
        }
        .sortedWith(
            compareByDescending<DiscoveryTrack> { track ->
                if (cleanQuery.isEmpty()) 0 else computeRelevanceScore(track, cleanQuery)
            }
                .thenByDescending { it.bitrateKbps }
                .thenByDescending { formatPriority(it.format) }
        )
}

private fun computeRelevanceScore(track: DiscoveryTrack, query: String): Int {
    var score = 0
    if (track.title.lowercase().contains(query)) score += 40
    if (track.lyricsSnippet.lowercase().contains(query)) score += 35
    if (track.raga.lowercase().contains(query)) score += 30
    if (track.artist.lowercase().contains(query)) score += 20
    if (track.category.lowercase().contains(query)) score += 15
    return score
}

private fun formatPriority(format: String): Int = when (format.uppercase()) {
    "FLAC", "ALAC" -> 4
    "AAC", "M4A" -> 3
    "OPUS", "WEBM" -> 2
    else -> 1
}

val sampleIndianDiscoveryCatalog: List<DiscoveryTrack> = listOf(
    DiscoveryTrack(
        id = "in_1",
        title = "Yaad Na Jaye Beete Dinon Ki",
        artist = "Mohammed Rafi",
        category = "Classic",
        raga = "Raga Jogiya / Mix",
        lyricsSnippet = "yaad na jaye beete dinon ki",
        mood = IndianMood.RAIN_ROMANTIC,
        sourceName = "YouTube Music",
        bitrateKbps = 256,
        format = "AAC",
        isHiddenGem = false
    ),
    DiscoveryTrack(
        id = "in_2",
        title = "Ranjish Hi Sahi",
        artist = "Mehdi Hassan",
        category = "Ghazal",
        raga = "Raga Yaman Kalyan",
        lyricsSnippet = "ranjish hi sahi dil hi dukhane ke liye aa",
        mood = IndianMood.GHAZAL_SHAM,
        sourceName = "Deezer",
        bitrateKbps = 320,
        format = "FLAC",
        isHiddenGem = false
    ),
    DiscoveryTrack(
        id = "in_3",
        title = "Chhap Tilak Sab Chheeni",
        artist = "Abida Parveen & Rahat Fateh Ali",
        category = "Sufi Classic",
        raga = "Raga Yaman",
        lyricsSnippet = "chhap tilak sab chheeni re mose naina milai ke",
        mood = IndianMood.CLASSICAL_RAGA,
        sourceName = "Tidal",
        bitrateKbps = 1411,
        format = "FLAC",
        isHiddenGem = false
    ),
    DiscoveryTrack(
        id = "in_4",
        title = "Kajri / Bundeli Monsoon Geet",
        artist = "Malini Awasthi",
        category = "Folk",
        raga = "Raga Desh / Kajri",
        lyricsSnippet = "sawani ghata ghir aayi badra barse",
        mood = IndianMood.INDIAN_FOLK,
        sourceName = "YouTube Music",
        bitrateKbps = 256,
        format = "AAC",
        isHiddenGem = true
    ),
    DiscoveryTrack(
        id = "in_5",
        title = "Bhor Bhaye Panthi",
        artist = "Ustad Rashid Khan",
        category = "Hidden Gem",
        raga = "Raga Bhairavi",
        lyricsSnippet = "bhor bhaye panthi re aawan ko",
        mood = IndianMood.HIDDEN_GEMS,
        sourceName = "Tidal",
        bitrateKbps = 1411,
        format = "FLAC",
        isHiddenGem = true
    ),
    DiscoveryTrack(
        id = "in_6",
        title = "Aaj Jaane Ki Zid Na Karo",
        artist = "Farida Khanum",
        category = "Ghazal",
        raga = "Raga Yaman",
        lyricsSnippet = "aaj jaane ki zid na karo yunhi pehlu mein baithe raho",
        mood = IndianMood.GHAZAL_SHAM,
        sourceName = "Deezer",
        bitrateKbps = 320,
        format = "FLAC",
        isHiddenGem = true
    )
)

@Composable
fun SmartDiscoveryHub(
    modifier: Modifier = Modifier,
    catalog: List<DiscoveryTrack> = sampleIndianDiscoveryCatalog,
    onPlayTopTrack: (DiscoveryTrack) -> Unit = {},
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf(IndianMood.ALL) }
    var autoPlayBestQuality by remember { mutableStateOf(true) }

    val rankedTracks = remember(searchQuery, selectedMood, catalog) {
        catalog.rankByHighestQuality(query = searchQuery, selectedMood = selectedMood)
    }

    val topTrack = rankedTracks.firstOrNull()
    var activePlayingId by remember(topTrack?.id) { mutableStateOf(topTrack?.id) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(HubCardBg)
            .border(0.5.dp, HubBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Highest Quality Auto-Play Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    text = "SMART SEARCH & INDIAN MOODS",
                    style = TextStyle(
                        color = HubTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                )
                BasicText(
                    text = "Lyrics • Raga • Classics & Hidden Gems",
                    style = TextStyle(
                        color = HubTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (autoPlayBestQuality) HubActiveBg else HubSurfaceBg)
                    .border(
                        0.5.dp,
                        if (autoPlayBestQuality) HubAccentGreen else HubBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { autoPlayBestQuality = !autoPlayBestQuality }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                BasicText(
                    text = if (autoPlayBestQuality) "Best Bitrate: ON" else "Best Bitrate: OFF",
                    style = TextStyle(
                        color = if (autoPlayBestQuality) HubAccentGreen else HubTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        // Quick Search Filter Chips (Lyrics / Raga / Mood / Classic)
        val quickQueries = listOf(
            "" to "All Top",
            "yaad" to "Lyrics: Yaad",
            "yaman" to "Raga Yaman",
            "bhairavi" to "Raga Bhairavi",
            "ghazal" to "Ghazal",
            "folk" to "Lokgeet"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickQueries.forEach { (q, label) ->
                val isSelected = searchQuery.equals(q, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) HubAccentBlue else HubSurfaceBg)
                        .clickable {
                            searchQuery = q
                            val firstMatch = catalog
                                .rankByHighestQuality(query = q, selectedMood = selectedMood)
                                .firstOrNull()
                            if (firstMatch != null) {
                                activePlayingId = firstMatch.id
                                if (autoPlayBestQuality) onPlayTopTrack(firstMatch)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    BasicText(
                        text = label,
                        style = TextStyle(
                            color = HubTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }

        // Mood Selector Row (Indian Classics & Hidden Gems)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IndianMood.entries.forEach { mood ->
                val isSelected = selectedMood == mood
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) HubActiveBg else HubSurfaceBg)
                        .border(
                            0.5.dp,
                            if (isSelected) HubAccentBlue else HubBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            selectedMood = mood
                            val firstMatch = catalog
                                .rankByHighestQuality(query = searchQuery, selectedMood = mood)
                                .firstOrNull()
                            if (firstMatch != null) {
                                activePlayingId = firstMatch.id
                                if (autoPlayBestQuality) onPlayTopTrack(firstMatch)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    BasicText(
                        text = mood.label,
                        style = TextStyle(
                            color = if (isSelected) HubAccentBlue else HubTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        // Ranked Tracks List (Highest Bitrate & Best Match Always First)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rankedTracks.forEachIndexed { index, track ->
                val isTopPick = index == 0
                val isPlaying = activePlayingId == track.id

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isPlaying) HubActiveBg else HubSurfaceBg)
                        .border(
                            width = if (isTopPick) 1.dp else 0.5.dp,
                            color = if (isTopPick) HubAccentBlue else HubBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            activePlayingId = track.id
                            onPlayTopTrack(track)
                        }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = "${if (isTopPick) "★ #1 TOP QUALITY • " else ""}${track.title}",
                            style = TextStyle(
                                color = HubTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        BasicText(
                            text = "${track.bitrateKbps} kbps • ${track.format}",
                            style = TextStyle(
                                color = if (track.bitrateKbps >= 320) HubAccentGreen else HubAccentBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    BasicText(
                        text = "${track.artist} • ${track.raga} • ${track.category}",
                        style = TextStyle(
                            color = HubTextSecondary,
                            fontSize = 12.sp
                        )
                    )

                    BasicText(
                        text = "Lyrics: \"${track.lyricsSnippet}\" • Source: ${track.sourceName}",
                        style = TextStyle(
                            color = HubTextSecondary,
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }
    }
}
