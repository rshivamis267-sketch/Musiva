package org.spotube.spotube.modules.discovery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry

fun IndianCuratedSong.toMoodQueueEntry(
    fallbackUrl: String = "musiva://mood/${this.category.name.lowercase()}/${this.id}",
): QueueEntry.LocalTrack {
    return QueueEntry.LocalTrack(
        url = fallbackUrl,
        name = this.title,
        artists = listOf(this.artist),
        album = this.ragaOrMood,
        duration = 0L,
        artworkModel = null,
    )
}

@Composable
fun ConnectedIndianMoodHub(
    audioPlayerQueue: AudioPlayerQueue,
    modifier: Modifier = Modifier,
    songs: List<IndianCuratedSong> = indianTopAndHiddenGems,
) {
    val scope = rememberCoroutineScope()

    IndianMoodHub(
        modifier = modifier,
        songs = songs,
        onSelectSong = { selectedSong ->
            scope.launch {
                val currentMoodList = getMoodPriorityList(
                    mood = selectedSong.category,
                    songs = songs,
                )
                val targetList = if (currentMoodList.any { it.id == selectedSong.id }) {
                    currentMoodList
                } else {
                    listOf(selectedSong) + currentMoodList
                }

                val startIdx = targetList.indexOfFirst { it.id == selectedSong.id }.coerceAtLeast(0)
                val queueEntries: List<QueueEntry> = targetList.map { it.toMoodQueueEntry() }

                audioPlayerQueue.load(
                    entries = queueEntries,
                    autoPlay = true,
                    startPosition = startIdx,
                )
            }
        }
    )
}
