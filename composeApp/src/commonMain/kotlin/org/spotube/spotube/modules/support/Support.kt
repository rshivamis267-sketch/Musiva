package org.spotube.spotube.modules.support

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicText
import org.jetbrains.compose.resources.painterResource
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxGlobe
import org.spotube.spotube.resources.iconsax.IconsaxHeart
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.musiva_qr

// Jab ready ho tab yahan apni asli UPI ID aur Website link daal dena
private const val MUSIVA_UPI_ID = "yourupi@upi"
private const val MUSIVA_WEBSITE_URL = "https://musiva.app"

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

// AppSidebar.kt ke error ko khatam karne ke liye SupportPromptState aur LocalSupportPrompt
class SupportPromptState {
    var isOpen by mutableStateOf(false)
        private set

    fun openSupport() {
        isOpen = true
    }

    fun closeSupport() {
        isOpen = false
    }
}

val LocalSupportPrompt = staticCompositionLocalOf { SupportPromptState() }

@Composable
fun SupportPromptDialog(
    state: SupportPromptState = LocalSupportPrompt.current,
) {
    if (!state.isOpen) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .clickable { state.closeSupport() }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF18181B))
                .clickable(enabled = false) {}
                .padding(16.dp)
        ) {
            SupportScreen(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun SupportScreen(
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BasicText(
            text = "Support Musiva",
            style = TextStyle(
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        )

        BasicText(
            text = "Musiva ko support karne ke liye neeche diye gaye UPI QR code ko scan karein ya hamari official website par visit karein.",
            style = TextStyle(
                color = Color(0xFFA1A1AA),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF27272A))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(210.dp)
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

            BasicText(
                text = "UPI ID: $MUSIVA_UPI_ID",
                style = TextStyle(
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFF52525B), RoundedCornerShape(10.dp))
                        .clickable {
                            clipboardManager.setText(AnnotatedString(MUSIVA_UPI_ID))
                            copied = true
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = if (copied) "Copied!" else "Copy UPI ID",
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1DB954))
                        .clickable {
                            runCatching {
                                uriHandler.openUri(
                                    "upi://pay?pa=$MUSIVA_UPI_ID&pn=Musiva&cu=INR"
                                )
                            }
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Pay via UPI",
                        style = TextStyle(
                            color = Color.Black,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF3F3F46))
                .clickable {
                    runCatching { uriHandler.openUri(MUSIVA_WEBSITE_URL) }
                }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "Visit Official Website",
                style = TextStyle(
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}
