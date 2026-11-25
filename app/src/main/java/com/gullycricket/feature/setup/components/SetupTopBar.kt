package com.gullycricket.feature.setup.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.AppTopBar
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.feature.setup.SetupTestTags

/** The bar at the top: app mark, brand, "Offline" pill, screen title and profile button. */
@Composable
fun SetupTopBar(onProfileClick: () -> Unit, modifier: Modifier = Modifier) {
    AppTopBar(
        title = stringResource(R.string.setup_title),
        onProfileClick = onProfileClick,
        profileButtonTag = SetupTestTags.PROFILE_BUTTON,
        modifier = modifier
    )
}

@ThemePreviews
@Composable
private fun SetupTopBarPreview() {
    CricketCompanionTheme {
        SetupTopBar(onProfileClick = {})
    }
}
