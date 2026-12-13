package org.spotube.spotube.modules.support

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxGlobe
import org.spotube.spotube.resources.iconsax.IconsaxHeart
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.musiva_qr

private const val MUSIVA_UPI_ID = "yourupi@upi"
private const val MUSIVA_WEBSITE_URL = "https://musiva.app"

// Welcome स्क्रीन के एरर को रोकने के लिए आवश्यक मॉडल
data class DonationOption(
    val title: String,
    val url: String,
    val icon: ImageVector,
    val color: Color = Color(0xFF6C63FF),
)

val donationOptions = listOf(
    DonationOption(
        title = "Support Musiva via UPI",
        url = "upi://pay?pa=$MUSIVA_UPI_ID&pn=Musiva&cu=INR",
        icon = Iconsax.IconsaxHeart,
        color = Color(0xFFE91E63)
    ),
    DonationOption(
        title = "Official Website",
        url = MUSIVA_WEBSITE_URL,
        icon = Iconsax.IconsaxGlobe,
        color = Color(0xFF2196F3)
    )
)

@Composable
fun SupportScreen(
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Support Musiva",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Musiva ko support karne ke liye neeche diye gaye UPI QR code ko scan karein ya hamari official website par visit karein.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.musiva_qr),
                        contentDescription = "Musiva UPI QR Code",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                Text(
                    text = "UPI ID: $MUSIVA_UPI_ID",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(MUSIVA_UPI_ID))
                            copied = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (copied) "Copied!" else "Copy UPI ID")
                    }

                    Button(
                        onClick = {
                            runCatching {
                                uriHandler.openUri(
                                    "upi://pay?pa=$MUSIVA_UPI_ID&pn=Musiva&cu=INR"
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Pay via UPI")
                    }
                }
            }
        }

        Button(
            onClick = {
                runCatching { uriHandler.openUri(MUSIVA_WEBSITE_URL) }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Visit Official Website",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
