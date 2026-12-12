import 'package:flutter/material.dart';
import 'package:url_launcher/url_launcher.dart';
import '../../config/musiva_config.dart';

class MusivaSupportPage extends StatelessWidget {
  const MusivaSupportPage({super.key});

  Future<void> _launchUpiApps(BuildContext context) async {
    final uri = Uri.parse(
      "upi://pay?pa=${MusivaConfig.upiId}"
      "&pn=${Uri.encodeComponent(MusivaConfig.payeeName)}"
      "&tn=${Uri.encodeComponent('Support Musiva App')}"
      "&cu=INR",
    );
    if (await canLaunchUrl(uri)) {
      await launchUrl(uri, mode: LaunchMode.externalApplication);
    } else {
      if (context.mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text("कोई UPI ऐप नहीं मिला। कृपया QR स्कैन करें।")),
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text("Support Musiva")),
      body: Center(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              // 1. ऊपर QR Code
              Container(
                padding: const EdgeInsets.all(14),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(20),
                  boxShadow: const [BoxShadow(blurRadius: 12, color: Colors.black26)],
                ),
                child: Image.asset(
                  MusivaConfig.qrAssetPath,
                  width: 230,
                  height: 230,
                  fit: BoxFit.contain,
                ),
              ),
              const SizedBox(height: 28),

              // 2. बीच में हिंदी + इंग्लिश मैसेज
              const Text(
                "कृपया सपोर्ट करने के लिए मेरी मदद कीजिए ताकि यह ऐप फ्री चलता रहे।",
                textAlign: TextAlign.center,
                style: TextStyle(fontSize: 17, fontWeight: FontWeight.w600),
              ),
              const SizedBox(height: 10),
              const Text(
                "Please help support me so that this app keeps running for free.",
                textAlign: TextAlign.center,
                style: TextStyle(fontSize: 14, color: Colors.grey),
              ),
              const SizedBox(height: 30),

              // 3. नीचे Pay Now बटन (सभी UPI Apps खोलने के लिए)
              SizedBox(
                width: double.infinity,
                height: 54,
                child: FilledButton.icon(
                  onPressed: () => _launchUpiApps(context),
                  icon: const Icon(Icons.currency_rupee_rounded),
                  label: const Text(
                    "Pay Now",
                    style: TextStyle(fontSize: 17, fontWeight: FontWeight.bold),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
