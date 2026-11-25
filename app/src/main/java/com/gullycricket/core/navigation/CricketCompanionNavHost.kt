package com.gullycricket.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.gullycricket.feature.scorepad.ScorepadPlaceholderScreen
import com.gullycricket.feature.setup.SetupRoute

@Composable
fun CricketCompanionNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = SetupRoute,
        modifier = modifier
    ) {
        composable<SetupRoute> {
            SetupRoute(
                onNavigateToScorepad = { matchId -> navController.navigate(ScorepadRoute(matchId)) }
            )
        }
        composable<ScorepadRoute> {
            ScorepadPlaceholderScreen()
        }
    }
}
