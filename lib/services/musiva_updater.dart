import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;
import 'package:url_launcher/url_launcher.dart';
import '../config/musiva_config.dart';

class MusivaUpdater {
  static Future<void> checkForUpdates(BuildContext context) async {
    try {
      final res = await http.get(Uri.parse(MusivaConfig.latestReleaseApi));
      if (res.statusCode != 200) return;

      final data = jsonDecode(res.body);
      final latestTag = (data["tag_name"] as String? ?? "").replaceAll("v", "");
      if (latestTag.isEmpty || latestTag == MusivaConfig.currentVersion) return;

      String downloadUrl = MusivaConfig.downloadPageUrl;
      final assets = data["assets"] as List? ?? [];
      for (final asset in assets) {
        if ((asset["name"] as String).endsWith(".apk")) {
          downloadUrl = asset["browser_download_url"];
          break;
        }
      }

      if (!context.mounted) return;
      showDialog(
        context: context,
        barrierDismissible: false,
        builder: (ctx) => AlertDialog(
          title: Text("🚀 Musiva नया अपडेट (v$latestTag)"),
          content: Text(
            data["body"] ?? "बेहतर साउंड क्वालिटी और नए फ़ीचर्स के लिए ऐप अपडेट करें।",
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx),
              child: const Text("बाद में"),
            ),
            FilledButton(
              onPressed: () async {
                Navigator.pop(ctx);
                await launchUrl(
                  Uri.parse(downloadUrl),
                  mode: LaunchMode.externalApplication,
                );
              },
              child: const Text("अभी अपडेट करें"),
            ),
          ],
        ),
      );
    } catch (_) {}
  }
}
