package com.gullycricket.core.designsystem.theme

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

/**
 * Previews with the phone in light and in dark mode (guidelines §3). Both show the same neon
 * screen: the app ignores the system setting, and these previews prove it.
 */
@Preview(name = "Phone in light mode", showBackground = true)
@Preview(
    name = "Phone in dark mode",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
annotation class ThemePreviews
