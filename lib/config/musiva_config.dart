class MusivaConfig {
  static const String appName = "Musiva";
  static const String packageId = "com.musiva.music";
  static const String currentVersion = "1.0.0";

  // अपनी आने वाली वेबसाइट का लिंक (Netlify / GitHub Pages बनने के बाद यहाँ डालें)
  static const String websiteUrl = "https://musiva-app.netlify.app";
  static const String downloadPageUrl = "$websiteUrl/#download";

  // GitHub ऑटो-अपडेट के लिए (अपना GitHub Username और Repo नाम डालें)
  static const String githubOwner = "YOUR_GITHUB_USERNAME";
  static const String githubRepo = "Musiva";
  static const String latestReleaseApi =
      "https://api.github.com/repos/$githubOwner/$githubRepo/releases/latest";

  // Support Page (Point 3) के लिए अपनी UPI ID और नाम डालें
  static const String upiId = "rshivamis267-2@oksbi";
  static const String payeeName = "Shiva Mishra";
  static const String qrAssetPath = "assets/images/musiva_qr.png";
}
