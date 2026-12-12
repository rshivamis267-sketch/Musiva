package org.spotube.spotube

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object MusivaHelper {

    // 1. POINT 3: Support Dialog (Upar QR + Beech mein Hindi/English Message + Neeche Pay Now UPI Button)
    fun showSupportDialog(context: Context) {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 48, 48, 36)
        }

        // QR Code Image (composeApp/src/androidMain/res/drawable/musiva_qr.png se load hoga)
        val qrResId = context.resources.getIdentifier("musiva_qr", "drawable", context.packageName)
        if (qrResId != 0) {
            val qrImage = ImageView(context).apply {
                setImageResource(qrResId)
                layoutParams = LinearLayout.LayoutParams(520, 520).apply {
                    bottomMargin = 36
                }
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            layout.addView(qrImage)
        }

        val hindiMsg = TextView(context).apply {
            text = "कृपया सपोर्ट करने के लिए मेरी मदद कीजिए ताकि यह ऐप फ्री चलता रहे।"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 16)
        }
        layout.addView(hindiMsg)

        val englishMsg = TextView(context).apply {
            text = "Please help support me so that this app keeps running for free."
            textSize = 14f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 40)
        }
        layout.addView(englishMsg)

        val payBtn = Button(context).apply {
            text = "₹ Pay Now (UPI)"
            textSize = 16f
            setOnClickListener { launchUpiApps(context) }
        }
        layout.addView(payBtn)

        AlertDialog.Builder(context)
            .setTitle("Support ${MusivaConfig.APP_NAME}")
            .setView(layout)
            .setNegativeButton("Close", null)
            .show()
    }

    private fun launchUpiApps(context: Context) {
        val uri = Uri.parse(
            "upi://pay?pa=${MusivaConfig.UPI_ID}" +
                "&pn=${Uri.encode(MusivaConfig.PAYEE_NAME)}" +
                "&tn=${Uri.encode("Support Musiva App")}" +
                "&cu=INR"
        )
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(Intent.createChooser(intent, "Pay with UPI App"))
        } catch (e: Exception) {
            Toast.makeText(context, "कोई UPI ऐप नहीं मिला। कृपया QR स्कैन करें।", Toast.LENGTH_LONG).show()
        }
    }

    // 2. POINT 19: Attractive Viral Song Share + Website Download Link
    fun shareSong(context: Context, title: String, artist: String) {
        val shareText = """
🎧 *अभी सुन रहा हूँ:* *$title* — _$artist_ 🎶

✨ बिना किसी ऐड के *3D Spatial साउंड* और *Hi-Res ऑडियो* का असली मज़ा — बिल्कुल फ्री! 🔥
🎙️ Live Vocals/Karaoke + Floating Lyrics के साथ

📲 अभी डाउनलोड करें *${MusivaConfig.APP_NAME}* ऐप 👇
🔗 ${MusivaConfig.DOWNLOAD_PAGE_URL}
        """.trimIndent()

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$title — Listen Free on ${MusivaConfig.APP_NAME}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share via"))
    }

    // 3. POINT 4: GitHub Automatic In-App Update Pop-up
    fun checkForUpdates(activity: Activity) {
        Thread {
            try {
                val conn = URL(MusivaConfig.LATEST_RELEASE_API).openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                if (conn.responseCode != 200) return@Thread

                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)
                val latestTag = json.optString("tag_name", "").replace("v", "")
                if (latestTag.isEmpty() || latestTag == MusivaConfig.CURRENT_VERSION) return@Thread

                var downloadUrl = MusivaConfig.DOWNLOAD_PAGE_URL
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        if (asset.optString("name").endsWith(".apk")) {
                            downloadUrl = asset.optString("browser_download_url", downloadUrl)
                            break
                        }
                    }
                }
                val notes = json.optString("body", "बेहतर साउंड क्वालिटी और नए फ़ीचर्स के लिए ऐप अपडेट करें।")

                activity.runOnUiThread {
                    if (activity.isFinishing) return@runOnUiThread
                    AlertDialog.Builder(activity)
                        .setTitle("🚀 ${MusivaConfig.APP_NAME} नया अपडेट (v$latestTag)")
                        .setMessage(notes)
                        .setCancelable(false)
                        .setNegativeButton("बाद में", null)
                        .setPositiveButton("अभी अपडेट करें") { _, _ ->
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl))
                            activity.startActivity(intent)
                        }
                        .show()
                }
            } catch (_: Exception) {
            }
        }.start()
    }
}
