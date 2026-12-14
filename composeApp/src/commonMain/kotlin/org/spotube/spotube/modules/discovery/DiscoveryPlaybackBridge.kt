package org.spotube.spotube.modules.discovery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier

@Immutable
data class RawTrackInput(
    val id: String,
    val title: String,
    val artist: String,
    val streamUrl: String = "",
    val bitrateKbps: Int = 128,
    val format: String = "AAC",
    val sourceName: String = "YouTube Music",
    val raga: String = "General",
    val lyricsSnippet: String = "",
    val category: String = "Track",
    val mood: IndianMood = IndianMood.ALL,
    val isHiddenGem: Boolean = false,
)

data class ResolvedPlaybackPlan(
    val topTrack: DiscoveryTrack?,
    val orderedQueue: List<DiscoveryTrack>,
    val totalMatched: Int,
)

object DiscoveryPlaybackEngine {

    fun toDiscoveryTrack(raw: RawTrackInput): DiscoveryTrack {
        return DiscoveryTrack(
            id = raw.id,
            title = raw.title,
            artist = raw.artist,
            category = raw.category,
            raga = raw.raga,
            lyricsSnippet = raw.lyricsSnippet.ifBlank { raw.title.lowercase() },
            mood = raw.mood,
            sourceName = raw.sourceName,
            bitrateKbps = raw.bitrateKbps.coerceAtLeast(64),
            format = raw.format.uppercase(),
            isHiddenGem = raw.isHiddenGem
        )
    }

    fun buildBestQualityPlan(
        tracks: List<DiscoveryTrack>,
        query: String = "",
        mood: IndianMood = IndianMood.ALL,
    ): ResolvedPlaybackPlan {
        val ranked = tracks.rankByHighestQuality(query = query, selectedMood = mood)
        return ResolvedPlaybackPlan(
            topTrack = ranked.firstOrNull(),
            orderedQueue = ranked,
            totalMatched = ranked.size
        )
    }
}

@Composable
fun ConnectedSmartDiscoverySection(
    modifier: Modifier = Modifier,
    liveTracks: List<DiscoveryTrack> = sampleIndianDiscoveryCatalog,
    onStartPlayback: (topTrack: DiscoveryTrack, queue: List<DiscoveryTrack>) -> Unit = { _, _ -> },
) {
    SmartDiscoveryHub(
        modifier = modifier,
        catalog = liveTracks,
        onPlayTopTrack = { selected ->
            val plan = DiscoveryPlaybackEngine.buildBestQualityPlan(
                tracks = liveTracks,
                query = "",
                mood = IndianMood.ALL
            )
            val ordered = if (plan.orderedQueue.isNotEmpty()) {
                listOf(selected) + plan.orderedQueue.filterNot { it.id == selected.id }
            } else {
                listOf(selected)
            }
            onStartPlayback(selected, ordered)
        }
    )
}
