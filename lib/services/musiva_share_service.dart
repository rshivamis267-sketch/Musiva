import 'package:share_plus/share_plus.dart';
import '../config/musiva_config.dart';

class MusivaShareService {
  static Future<void> shareSong({
    required String title,
    required String artist,
  }) async {
    final shareText = """
🎧 *अभी सुन रहा हूँ:* *$title* — _$artist_ 🎶

✨ बिना किसी ऐड के *3D Spatial साउंड* और *Hi-Res ऑडियो* का असली मज़ा — बिल्कुल फ्री! 🔥
🎙️ Live Vocals/Karaoke + Floating Lyrics के साथ

📲 अभी डाउनलोड करें *${MusivaConfig.appName}* ऐप 👇
🔗 ${MusivaConfig.downloadPageUrl}
""";
    await Share.share(shareText, subject: "$title — Listen Free on Musiva");
  }
}
