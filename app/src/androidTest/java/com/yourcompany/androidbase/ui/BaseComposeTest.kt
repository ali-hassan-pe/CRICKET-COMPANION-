package com.yourcompany.androidbase.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith

/**
 * Base class for Compose UI tests.
 * Provides [composeTestRule] for setting content and asserting on the composable tree.
 */
@RunWith(AndroidJUnit4::class)
abstract class BaseComposeTest {

    @get:Rule
    val composeTestRule = createComposeRule()
}
