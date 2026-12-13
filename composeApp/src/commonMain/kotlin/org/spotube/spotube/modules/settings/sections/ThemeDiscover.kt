package org.spotube.spotube.modules.settings.sections

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.spotube.spotube.modules.settings.ThemeStoreViewModel

// Discover on GitHub section ko hataya gaya hai — ab sirf Millennium aur Modern themes hi dikhengi
@Composable
fun ThemeDiscoverSection(
    modifier: Modifier = Modifier,
    viewModel: ThemeStoreViewModel? = null,
    onDismiss: () -> Unit = {},
) {
    // Intentionally empty
}

@Composable
fun ThemeDiscoverButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    // Intentionally empty
}

@Composable
fun ThemeDiscoverSheet(
    visible: Boolean = false,
    onDismiss: () -> Unit = {},
    viewModel: ThemeStoreViewModel? = null,
) {
    // Intentionally empty
}
