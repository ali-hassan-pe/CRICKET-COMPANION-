package com.gullycricket

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.navigation.CricketCompanionNavHost
import com.gullycricket.core.ui.withEnglishText
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** English text rules for the whole UI: plural forms and digits (see [withEnglishText]). */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withEnglishText())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Hands the system splash over to the app's own theme once the first frame is ready.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // The app is always dark, so the status and navigation bar icons are always light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            CricketCompanionTheme {
                // Each screen handles the system bars and keyboard itself (edge to edge).
                // Test tags double as resource ids, so UI Automator and the performance script
                // can find controls.
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { testTagsAsResourceId = true },
                    color = MaterialTheme.colorScheme.background
                ) {
                    CricketCompanionNavHost(navController = rememberNavController())
                }
            }
        }
    }
}
