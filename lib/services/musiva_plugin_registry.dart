enum AudioSourceType { tidalFlac, deezerFlac, jiosaavn320, ytMusic256, gaana, newpipe }

class MusivaPluginRegistry {
  // Audio Bitrate के हिसाब से डिफ़ॉल्ट प्रायोरिटी (Point 9 & 10)
  static const List<AudioSourceType> audioPriority = [
    AudioSourceType.tidalFlac,    // 1411 kbps FLAC (Token होने पर)
    AudioSourceType.deezerFlac,   // 1411 kbps FLAC (ARL होने पर)
    AudioSourceType.jiosaavn320,  // 320 kbps AAC (फ्री — हिंदी गानों के लिए बेस्ट)
    AudioSourceType.ytMusic256,   // 256 kbps Opus/AAC (फ्री)
    AudioSourceType.gaana,        // 128-320 kbps
    AudioSourceType.newpipe,      // Fallback
  ];

  // Apple Music सिर्फ़ Metadata (चार्ट्स/प्लेलिस्ट) के लिए रहेगा;
  // प्ले होते समय ऊपर की audioPriority से सबसे हाई-क्वालिटी ऑडियो अपने आप चलेगा।
  static const Map<String, String> defaultPlugins = {
    "jiosaavn": "https://raw.githubusercontent.com/YOUR_GITHUB_USERNAME/Musiva-Plugins/main/jiosaavn.smplug",
    "gaana": "https://raw.githubusercontent.com/YOUR_GITHUB_USERNAME/Musiva-Plugins/main/gaana.smplug",
    "apple_music_meta": "https://raw.githubusercontent.com/YOUR_GITHUB_USERNAME/Musiva-Plugins/main/apple_music_meta.smplug",
    "yt_music": "https://raw.githubusercontent.com/YOUR_GITHUB_USERNAME/Musiva-Plugins/main/ytmusic.smplug",
    "deezer": "https://raw.githubusercontent.com/YOUR_GITHUB_USERNAME/Musiva-Plugins/main/deezer.smplug",
    "tidal": "https://raw.githubusercontent.com/YOUR_GITHUB_USERNAME/Musiva-Plugins/main/tidal.smplug",
  };
}
