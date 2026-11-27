package com.gullycricket.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.gullycricket.feature.history.HistoryRoute as HistoryScreenRoute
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
                },
                onNavigateToHistory = { navController.navigateToHistory() }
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
                onNavigateToSetup = { navController.backToSetup() },
                onNavigateToHistory = { navController.navigateToHistory() }
            )
        }
        composable<SummaryRoute> {
            SummaryScreenRoute(
                // SUM-08: back, "New match" and "Back to setup" all return to Setup. A Summary
                // opened from History goes back to History instead (HIS-04).
                onNavigateToSetup = { navController.backToSetup() },
                // Undo from the final result reopens the match; the Summary leaves the stack.
                onNavigateToScorepad = { matchId ->
                    navController.navigate(ScorepadRoute(matchId)) {
                        popUpTo<SetupRoute>()
                        launchSingleTop = true
                    }
                },
                onNavigateToHistory = { navController.navigateToHistory() }
            )
        }
        composable<HistoryRoute> {
            HistoryScreenRoute(
                // HIS-04: the Summary opens on top of History, so back returns to the list.
                onNavigateToSummary = { matchId ->
                    navController.navigate(SummaryRoute(matchId)) { launchSingleTop = true }
                },
                onNavigateToSetup = { navController.backToSetup() },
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

/**
 * History is a top-level tab: it always sits straight above Setup, whatever was open before, so
 * back from it is Setup and a Summary opened from it never stacks up.
 */
private fun NavHostController.navigateToHistory() {
    navigate(HistoryRoute) {
        popUpTo<SetupRoute>()
        launchSingleTop = true
    }
}
