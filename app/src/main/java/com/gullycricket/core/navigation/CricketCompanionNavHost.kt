package com.gullycricket.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.gullycricket.feature.scorepad.ScorepadRoute as ScorepadScreenRoute
import com.gullycricket.feature.setup.SetupRoute
import com.gullycricket.feature.summary.SummaryRoute as SummaryScreenRoute

@Composable
fun CricketCompanionNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = SetupRoute,
        modifier = modifier
    ) {
        composable<SetupRoute> {
            SetupRoute(
                onNavigateToScorepad = { matchId ->
                    navController.navigate(ScorepadRoute(matchId)) { launchSingleTop = true }
                },
                onNavigateToSummary = { matchId ->
                    navController.navigate(SummaryRoute(matchId)) { launchSingleTop = true }
                }
            )
        }
        composable<ScorepadRoute> {
            ScorepadScreenRoute(
                // The finished scorepad leaves the back stack: back from the Summary is Setup.
                onNavigateToSummary = { matchId ->
                    navController.navigate(SummaryRoute(matchId)) {
                        popUpTo<SetupRoute>()
                        launchSingleTop = true
                    }
                },
                onNavigateToSetup = { navController.backToSetup() }
            )
        }
        composable<SummaryRoute> {
            SummaryScreenRoute(
                // SUM-08: back, "New match" and "Back to setup" all return to Setup.
                onNavigateToSetup = { navController.backToSetup() },
                // Undo from the final result reopens the match; the Summary leaves the stack.
                onNavigateToScorepad = { matchId ->
                    navController.navigate(ScorepadRoute(matchId)) {
                        popUpTo<SetupRoute>()
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}

/** Back to the setup screen, which is always at the bottom of the back stack. */
private fun NavHostController.backToSetup() {
    if (!popBackStack<SetupRoute>(inclusive = false)) {
        navigate(SetupRoute)
    }
}
