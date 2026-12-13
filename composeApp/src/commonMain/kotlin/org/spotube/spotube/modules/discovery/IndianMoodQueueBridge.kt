package org.spotube.spotube.modules.discovery

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry

@Composable
fun ConnectedIndianMoodHub(
    audioPlayerQueue: AudioPlayerQueue,
    modifier: Modifier = Modifier,
    songs: List<IndianCuratedSong> = indianTopAndHiddenGems,
) {
    val scope = rememberCoroutineScope()
    val existingQueue by audioPlayerQueue.queueFlow.collectAsState()
    var statusText by remember { mutableStateOf<String?>(null) }

    IndianMoodHub(
        modifier = modifier,
        songs = songs,
        statusMessage = statusText,
        onSelectSong = { selectedSong ->
            val currentMoodList = getMoodPriorityList(
                mood = selectedSong.category,
                songs = songs,
            )
            val orderedSongs = if (currentMoodList.any { it.id == selectedSong.id }) {
                currentMoodList
            } else {
                listOf(selectedSong) + currentMoodList
            }

            val streamingEntries: List<QueueEntry.StreamingTrack> = existingQueue
                .filterIsInstance<QueueEntry.StreamingTrack>()

            val matchedEntries: List<QueueEntry> = orderedSongs.mapNotNull { candidate ->
                val needle = candidate.title.lowercase()
                streamingEntries.firstOrNull { entry ->
                    entry.track.title.lowercase().contains(needle) ||
                        needle.contains(entry.track.title.lowercase())
                }
            }.distinctBy { (it as QueueEntry.StreamingTrack).track.id }

            if (matchedEntries.isNotEmpty()) {
                val chosenEntry = matchedEntries.first() as QueueEntry.StreamingTrack
                statusText = "Playing from queue: ${chosenEntry.track.title}"
                scope.launch {
                    audioPlayerQueue.load(
                        entries = matchedEntries,
                        autoPlay = true,
                        startPosition = 0,
                    )
                }
            } else {
                statusText = "Selected: ${selectedSong.title} (${selectedSong.tag}) — Connect a live track source to stream."
            }
        }
    )
}
