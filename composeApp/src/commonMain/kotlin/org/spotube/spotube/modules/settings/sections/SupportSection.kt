package org.spotube.spotube.modules.settings.sections

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.spotube.spotube.modules.support.SupportScreen

fun LazyListScope.supportSection(
    settings: Any? = null,
    settingsViewModel: Any? = null,
    includeHeader: Boolean = true,
    onOpenSupport: (() -> Unit)? = null,
) {
    item(key = "support_section") {
        SupportSection(includeHeader = includeHeader)
    }
}

@Composable
fun SupportSection(
    modifier: Modifier = Modifier,
    includeHeader: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        if (includeHeader) {
            BasicText(
                text = "SUPPORT & REVIEWS",
                style = TextStyle(
                    color = Color(0xFF8E8E93),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp
                ),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF121212))
                .border(0.5.dp, Color(0xFF38383A), RoundedCornerShape(18.dp))
        ) {
            SupportScreen(modifier = Modifier.fillMaxWidth())
        }
    }
}
