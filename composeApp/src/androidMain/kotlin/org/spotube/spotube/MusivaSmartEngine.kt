package org.spotube.spotube

data class MusivaTrack(
    val id: String,
    val title: String,
    val artist: String,
    val sourcePlugin: String,
    val bitrateKbps: Int,
    val isOfficial: Boolean = true
)

object MusivaSmartEngine {

    // POINT 10: Search mein sabse High-Quality aur sateek gaana sabse upar
    fun rankByQualityAndMatch(tracks: List<MusivaTrack>, query: String): List<MusivaTrack> {
        val q = query.lowercase().trim()
        return tracks.sortedByDescending { track ->
            var score = track.bitrateKbps + if (track.isOfficial) 200 else 0
            if (track.title.lowercase() == q) score += 500
            if (track.title.lowercase().contains(q)) score += 150
            score
        }
    }

    // POINT 11: Lyrics (Bol), Raag, Ghazal ya Lokgeet smart search query
    fun buildSmartIndianQuery(userInput: String, filterType: String?): String {
        return when (filterType) {
            "lyrics" -> "$userInput full song lyrics official audio"
            "raag" -> "Raag $userInput classical hindi song ghazal"
            "ghazal" -> "$userInput classic ghazal high quality"
            "folk" -> "$userInput indian lokgeet folk song"
            else -> userInput
        }
    }

    // POINT 12: Bharat ke Top Indian Classics aur Underrated Hidden Gems Moods
    val indianMoodCurations: Map<String, List<String>> = mapOf(
        "सुकून और ग़ज़ल (Sukoon)" to listOf(
            "Hoshwalon Ko Khabar Kya Jagjit Singh",
            "Aaj Jaane Ki Zid Na Karo Farida Khanum",
            "Chingari Koi Bhadke Kishore Kumar",
            "Lag Ja Gale Lata Mangeshkar",
            "Tum Itna Jo Muskura Rahe Ho Jagjit Singh"
        ),
        "हिडन जेम्स (Underrated Gems)" to listOf(
            "Aahista Pankaj Udhas",
            "Naina Barse Rimjhim Lata Mangeshkar",
            "Kahin Door Jab Din Dhal Jaye Mukesh",
            "Tere Bina Zindagi Se Lata Kishore",
            "Ranjish Hi Sahi Mehdi Hassan"
        ),
        "दर्द और इमोशनल (Dard)" to listOf(
            "Agar Tum Saath Ho Arijit Singh",
            "Channa Mereya Unplugged",
            "Zindagi Ke Safar Mein Kishore Kumar",
            "Yeh Duniya Agar Mil Bhi Jaye Mohammed Rafi"
        ),
        "सूफ़ी और रूहानी (Sufi)" to listOf(
            "Kun Faya Kun Rockstar",
            "Chaap Tilak Sab Cheeni Nusrat Fateh Ali Khan",
            "Tere Bina Guru A R Rahman",
            "Arziyan Delhi 6"
        )
    )

    // POINT 13: "All" Unified Plugin Mode — sabhi logged-in plugins ka nichod
    fun mergeAllLoggedInPlugins(pluginFeeds: Map<String, List<MusivaTrack>>): List<MusivaTrack> {
        val seen = HashSet<String>()
        val unified = mutableListOf<MusivaTrack>()
        val maxLen = pluginFeeds.values.maxOfOrNull { it.size } ?: 0

        for (i in 0 until maxLen) {
            for (list in pluginFeeds.values) {
                if (i < list.size) {
                    val track = list[i]
                    val key = "${track.title.lowercase()}_${track.artist.lowercase()}"
                    if (seen.add(key)) {
                        unified.add(track)
                    }
                }
            }
        }
        return unified
    }
}
