package org.spotube.spotube

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.init
import org.spotube.spotube.core.deeplink.ExternalUriHandler
import org.spotube.spotube.core.newpipe.NewPipeDownloader
import org.spotube.spotube.core.paths.Paths
import org.spotube.spotube.media.PlaybackService

class MainActivity : ComponentActivity() {

    private var audioEngine: MusivaAudioEngine? = null
    private var isFloatingLyricsOn = false
    private var isNightBoostOn = false
    private var isSpatialOn = false
    private var isBitPerfectOn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        FileKit.init(this)
        NewPipeDownloader.init(Paths())

        startService(Intent(this, PlaybackService::class.java))

        // Musiva Audio Engine (Global Output Mix par safe start)
        try {
            audioEngine = MusivaAudioEngine(this, 0).apply { initEngine() }
        } catch (_: Exception) {
        }

        // GitHub Auto-Update Pop-up check
        MusivaHelper.checkForUpdates(this)

        intent?.dataString?.let(ExternalUriHandler::onNewUri)

        setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                App()

                // Screen par chhota Musiva Control Hub ("M") button
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 92.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xDD1DB954))
                        .clickable { showMusivaHubDialog() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "M",
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }

    private fun showMusivaHubDialog() {
        val options = arrayOf(
            "🎛️ Pro EQ, Vocals/Karaoke & 3D Spatial",
            "🎵 Indian Moods & Hidden Gems",
            "💬 Floating Mini-Lyrics (${if (isFloatingLyricsOn) "ON" else "OFF"})",
            "📲 Share Musiva App (Viral Link)",
            "❤️ Support Musiva (QR + UPI Pay Now)"
        )

        AlertDialog.Builder(this)
            .setTitle("🎧 ${MusivaConfig.APP_NAME} Control Hub")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showAudioEngineDialog()
                    1 -> showMoodsDialog()
                    2 -> toggleFloatingLyrics()
                    3 -> MusivaHelper.shareSong(this, "Musiva Hi-Res Music", "Free Ad-Free Streaming")
                    4 -> MusivaHelper.showSupportDialog(this)
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showAudioEngineDialog() {
        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 32)
        }

        // 4 Smart Presets
        val presetTitle = TextView(this).apply { text = "Smart Presets (Tap to Apply):" }
        layout.addView(presetTitle)

        val presets = listOf(
            "Old Classics / Vocal Clear" to "OLD_CLASSICS",
            "Desi Hip-Hop / Rap" to "DESI_HIPHOP",
            "Budget Earbuds Fix" to "BUDGET_EARBUDS",
            "Bluetooth Speaker Mode (Special)" to "BLUETOOTH_SPEAKER"
        )
        for ((label, key) in presets) {
            val btn = android.widget.Button(this).apply {
                text = label
                setOnClickListener {
                    audioEngine?.applySmartPreset(key)
                    Toast.makeText(this@MainActivity, "$label Applied!", Toast.LENGTH_SHORT).show()
                }
            }
            layout.addView(btn)
        }

        // Vocals & Music (Karaoke) Sliders
        var vocalVal = 1.0f
        var musicVal = 1.0f

        layout.addView(TextView(this).apply { text = "\n🎤 Vocals Level (Aawaz)" })
        layout.addView(SeekBar(this).apply {
            max = 100
            progress = 100
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    vocalVal = p / 100f
                    audioEngine?.setVocalMusicBalance(vocalVal, musicVal)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        layout.addView(TextView(this).apply { text = "🎸 Music / Karaoke Level (Dhun)" })
        layout.addView(SeekBar(this).apply {
            max = 100
            progress = 100
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    musicVal = p / 100f
                    audioEngine?.setVocalMusicBalance(vocalVal, musicVal)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        // Toggles: Night Boost, 3D Spatial, Bit-Perfect
        layout.addView(CheckBox(this).apply {
            text = "🌙 Night / Low Volume Boost"
            isChecked = isNightBoostOn
            setOnCheckedChangeListener { _, checked ->
                isNightBoostOn = checked
                audioEngine?.setNightLoudnessBoost(checked)
            }
        })

        layout.add
