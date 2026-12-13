package org.spotube.spotube.modules.discovery

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry

fun MetadataTrack.toCuratedMoodSong(index: Int): IndianCuratedSong {
    val artistNames = artists.joinToString(", ") { it.name }.ifBlank { "Indian Artist" }
    val combined = "${title.lowercase()} ${artistNames.lowercase()} ${(album?.title ?: "").lowercase()}"
    val mood = when {
        combined.contains("ghazal") || combined.contains("mehfil") -> MoodCategory.GHAZAL
        combined.contains("folk") || combined.contains("kajri") || combined.contains("lokgeet") -> MoodCategory.FOLK
        combined.contains("raga") || combined.contains("classical") || combined.contains("sufi") -> MoodCategory.RAGA
        else -> MoodCategory.SOULFUL
    }
    return IndianCuratedSong(
        id = id.ifBlank { "home_track_$index" },
        title = title,
        artist = artistNames,
        tag = if (index == 0) "Top Feed" else "Live Feed",
        ragaOrMood = album?.title?.takeIf { it.isNotBlank() } ?: mood.title,
        lyricsHint = title.lowercase(),
        category = mood,
        isHiddenGem = index % 3 == 0
    )
}

@Composable
fun ConnectedIndianMoodHub(
    audioPlayerQueue: AudioPlayerQueue,
    modifier: Modifier = Modifier,
    liveMetadataTracks: List<MetadataTrack> = emptyList(),
) {
    val scope = rememberCoroutineScope()
    val existingQueue by audioPlayerQueue.queueFlow.collectAsState()
    var statusText by remember { mutableStateOf<String?>(null) }

    val activeSongs = remember(liveMetadataTracks) {
        if (liveMetadataTracks.isNotEmpty()) {
            liveMetadataTracks
                .distinctBy { it.id }
                .mapIndexed { idx, track -> track.toCuratedMoodSong(idx) }
        } else {
            indianTopAndHiddenGems
        }
    }

    IndianMoodHub(
        modifier = modifier,
        songs = activeSongs,
        statusMessage = statusText,
        onSelectSong = { selectedSong ->
            val currentMoodList = getMoodPriorityList(
                mood = selectedSong.category,
                songs = activeSongs,
            )
            val orderedSongs = if (currentMoodList.any { it.id == selectedSong.id }) {
                currentMoodList
            } else {
                listOf(selectedSong) + currentMoodList
            }

            // 1. Pehle Home feed ke live MetadataTracks me se matching gaane dhoondho
            val matchedLiveEntries: List<QueueEntry> = orderedSongs.mapNotNull { candidate ->
                liveMetadataTracks.firstOrNull { track ->
                    track.id == candidate.id || track.title.equals(candidate.title, ignoreCase = true)
                }?.let { QueueEntry.StreamingTrack(track = it, url = "") }
            }.distinctBy { (it as QueueEntry.StreamingTrack).track.id }

            if (matchedLiveEntries.isNotEmpty()) {
                val chosenEntry = matchedLiveEntries.first() as QueueEntry.StreamingTrack
                statusText = "Playing: ${chosenEntry.track.title}"
                scope.launch {
                    audioPlayerQueue.load(
                        entries = matchedLiveEntries,
                        autoPlay = true,
                        startPosition = 0,
                        collectionEntry = null
                    )
                }
                return@IndianMoodHub
            }

            // 2. Agar live feed me na mile to existing player queue me check karo
            val streamingEntries = existingQueue.filterIsInstance<QueueEntry.StreamingTrack>()
            val matchedQueueEntries: List<QueueEntry> = orderedSongs.mapNotNull { candidate ->
                val needle = candidate.title.lowercase()
                streamingEntries.firstOrNull { entry ->
                    entry.track.title.lowercase().contains(needle) ||
                        needle.contains(entry.track.title.lowercase())
                }
            }.distinctBy { (it as QueueEntry.StreamingTrack).track.id }

            if (matchedQueueEntries.isNotEmpty()) {
                val chosenEntry = matchedQueueEntries.first() as QueueEntry.StreamingTrack
                statusText = "Playing from queue: ${chosenEntry.track.title}"
                scope.launch {
                    audioPlayerQueue.load(
                        entries = matchedQueueEntries,
                        autoPlay = true,
                        startPosition = 0,
                        collectionEntry = null
                    )
                }
            } else {
                statusText = "Selected: ${selectedSong.title} (${selectedSong.tag})"
            }
        }
    )
}
