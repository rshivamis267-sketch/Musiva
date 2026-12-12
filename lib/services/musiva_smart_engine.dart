class MusivaTrack {
  final String id;
  final String title;
  final String artist;
  final String sourcePlugin;
  final int bitrateKbps; // 1411 (FLAC), 320, 256, 128
  final bool isOfficial;

  MusivaTrack({
    required this.id,
    required this.title,
    required this.artist,
    required this.sourcePlugin,
    required this.bitrateKbps,
    this.isOfficial = true,
  });
}

class MusivaSmartEngine {
  // POINT 10: सर्च में सबसे हाई-क्वालिटी और सटीक गाना सबसे ऊपर
  static List<MusivaTrack> rankByQualityAndMatch(
    List<MusivaTrack> tracks,
    String query,
  ) {
    final q = query.toLowerCase().trim();
    tracks.sort((a, b) {
      int scoreA = a.bitrateKbps + (a.isOfficial ? 200 : 0);
      int scoreB = b.bitrateKbps + (b.isOfficial ? 200 : 0);

      if (a.title.toLowerCase() == q) scoreA += 500;
      if (b.title.toLowerCase() == q) scoreB += 500;
      if (a.title.toLowerCase().contains(q)) scoreA += 150;
      if (b.title.toLowerCase().contains(q)) scoreB += 150;

      return scoreB.compareTo(scoreA);
    });
    return tracks;
  }

  // POINT 11: बोल (Lyrics), राग या मूड से स्मार्ट सर्च क्वेरी तैयार करना
  static String buildSmartIndianQuery(String userInput, {String? filterType}) {
    switch (filterType) {
      case "lyrics":
        return "$userInput full song lyrics official audio";
      case "raag":
        return "Raag $userInput classical hindi song ghazal";
      case "ghazal":
        return "$userInput classic ghazal high quality";
      case "folk":
        return "$userInput indian lokgeet folk song";
      default:
        return userInput;
    }
  }

  // POINT 12: भारत के पुराने-नए टॉप और अनसुने (Hidden Gems) मूड कार्ड्स
  static const Map<String, List<String>> indianMoodCurations = {
    "सुकून और ग़ज़ल (Sukoon)": [
      "Hoshwalon Ko Khabar Kya Jagjit Singh",
      "Aaj Jaane Ki Zid Na Karo Farida Khanum",
      "Chingari Koi Bhadke Kishore Kumar",
      "Lag Ja Gale Lata Mangeshkar",
      "Tum Itna Jo Muskura Rahe Ho Jagjit Singh",
    ],
    "हिडन जेम्स (Underrated Gems)": [
      "Aahista Pankaj Udhas",
      "Naina Barse Rimjhim Lata Mangeshkar",
      "Kahin Door Jab Din Dhal Jaye Mukesh",
      "Tere Bina Zindagi Se Lata Kishore",
      "Ranjish Hi Sahi Mehdi Hassan",
    ],
    "दर्द और इमोशनल (Dard)": [
      "Agar Tum Saath Ho Arijit Singh",
      "Channa Mereya Unplugged",
      "Zindagi Ke Safar Mein Kishore Kumar",
      "Yeh Duniya Agar Mil Bhi Jaye Mohammed Rafi",
    ],
    "सूफ़ी और रूहानी (Sufi)": [
      "Kun Faya Kun Rockstar",
      "Chaap Tilak Sab Cheeni Nusrat Fateh Ali Khan",
      "Tere Bina Guru A R Rahman",
      "Arziyan Delhi 6",
    ],
  };

  // POINT 13: "All" यूनिफ़ाइड मोड — सभी लॉगिन प्लगइन्स का निचोड़ + लगातार ऑटो-क्यू
  static List<MusivaTrack> mergeAllLoggedInPlugins(
    Map<String, List<MusivaTrack>> pluginFeeds,
  ) {
    final seenKeys = <String>{};
    final unified = <MusivaTrack>[];

    // Round-robin तरीके से हर प्लगइन (Spotify, YT, JioSaavn, Gaana, Apple) के गाने मिलाना
    int maxLen = 0;
    for (final list in pluginFeeds.values) {
      if (list.length > maxLen) maxLen = list.length;
    }

    for (int i = 0; i < maxLen; i++) {
      for (final list in pluginFeeds.values) {
        if (i < list.length) {
          final track = list[i];
          final key = "${track.title.toLowerCase()}_${track.artist.toLowerCase()}";
          if (seenKeys.add(key)) {
            unified.add(track);
          }
        }
      }
    }
    return unified;
  }
}
