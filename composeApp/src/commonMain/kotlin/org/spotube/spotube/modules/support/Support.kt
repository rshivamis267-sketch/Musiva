package org.spotube.spotube.modules.support

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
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
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxGlobe
import org.spotube.spotube.resources.iconsax.IconsaxHeart
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.app_name
import spotube.composeapp.generated.resources.musiva_qr

// Jab aapki UPI ID aur Website final ho jaye, bas in 3 lines ko badal dena:
private const val MUSIVA_UPI_ID = "yourupi@upi"
private const val MUSIVA_WEBSITE_URL = "https://musiva.app"
private const val MUSIVA_REVIEW_URL = "https://musiva.app"

const val SupportReminderIntervalMillis: Long = 30L * 24L * 60L * 60L * 1000L

// Apple-style clean color palette
private val AppleCardBg = Color(0xFF1C1C1E)
private val AppleSecondaryBg = Color(0xFF2C2C2E)
private val AppleDivider = Color(0xFF38383A)
private val AppleAccentBlue = Color(0xFF0A84FF)
private val AppleTextPrimary = Color(0xFFFFFFFF)
private val AppleTextSecondary = Color(0xFF8E8E93)

// DonationPage.kt ke id aur StringResource title error ko fix karne ke liye
data class DonationOption(
    val id: String,
    val title: StringResource,
    val url: String,
    val icon: ImageVector,
    val color: Color = AppleAccentBlue,
)

val donationOptions = listOf(
    DonationOption(
        id = "upi",
        title = Res.string.app_name,
        url = "upi://pay?pa=$MUSIVA_UPI_ID&pn=Musiva&cu=INR",
        icon = Iconsax.IconsaxHeart,
        color = AppleAccentBlue
    ),
    DonationOption(
        id = "website",
        title = Res.string.app_name,
        url = MUSIVA_WEBSITE_URL,
        icon = Iconsax.IconsaxGlobe,
        color = AppleAccentBlue
    )
)

// App.kt:223, HomeScreen.kt:196 aur AppSidebar.kt:201 ke sabhi calls ko handle karne ke liye
class SupportPromptState(
    val openSupport: () -> Unit = {},
) {
    var isOpen by mutableStateOf(false)
        private set

    operator fun invoke() {
        isOpen = true
        openSupport()
    }

    fun show() {
        isOpen = true
        openSupport()
    }

    fun closeSupport() {
        isOpen = false
    }
}

val LocalSupportPrompt = staticCompositionLocalOf { SupportPromptState() }

// App.kt:301 ke visible, isReminder aur onDismissRequest parameters ke saath match karta hua
@Composable
fun SupportDialog(
    visible: Boolean = true,
    isReminder: Boolean = false,
    onDismissRequest: () -> Unit = {},
) {
    val state = LocalSupportPrompt.current
    if (!visible && !state.isOpen) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.80f))
            .clickable {
                state.closeSupport()
                onDismissRequest()
            }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF121212))
                .border(0.5.dp, AppleDivider, RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(8.dp)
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
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Minimal Header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BasicText(
                text = "Musiva",
                style = TextStyle(
                    color = AppleTextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.5).sp,
                    textAlign = TextAlign.Center
                )
            )

            BasicText(
                text = "Simple, ad-free music built independently.\nScan the QR code to support or share your review online.",
                style = TextStyle(
                    color = AppleTextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
            )
        }

        // Clean Apple-style QR Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(AppleCardBg)
                .border(0.5.dp, AppleDivider, RoundedCornerShape(18.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(10.dp),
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
                text = MUSIVA_UPI_ID,
                style = TextStyle(
                    color = AppleTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Copy UPI Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppleSecondaryBg)
                        .clickable {
                            clipboardManager.setText(AnnotatedString(MUSIVA_UPI_ID))
                            copied = true
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = if (copied) "Copied" else "Copy UPI",
                        style = TextStyle(
                            color = AppleTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }

                // Pay via UPI Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppleAccentBlue)
                        .clickable {
                            runCatching {
                                uriHandler.openUri(
                                    "upi://pay?pa=$MUSIVA_UPI_ID&pn=Musiva&cu=INR"
                                )
                            }
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Pay via UPI",
                        style = TextStyle(
                            color = AppleTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        // Grouped Action Buttons (Review + Official Website)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AppleCardBg)
                .border(0.5.dp, AppleDivider, RoundedCornerShape(16.dp))
        ) {
            // 1. Write a Review Button (Opens Official Website)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        runCatching { uriHandler.openUri(MUSIVA_REVIEW_URL) }
                    }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BasicText(
                    text = "Write a Review",
                    style = TextStyle(
                        color = AppleAccentBlue,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                BasicText(
                    text = "›",
                    style = TextStyle(
                        color = AppleTextSecondary,
                        fontSize = 18.sp
                    )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp)
                    .height(0.5.dp)
                    .background(AppleDivider)
            )

            // 2. Official Website & Support Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        runCatching { uriHandler.openUri(MUSIVA_WEBSITE_URL) }
                    }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BasicText(
                    text = "Official Website & Support",
                    style = TextStyle(
                        color = AppleAccentBlue,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                BasicText(
                    text = "›",
                    style = TextStyle(
                        color = AppleTextSecondary,
                        fontSize = 18.sp
                    )
                )
            }
        }
    }
}
