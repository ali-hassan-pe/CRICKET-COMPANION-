package com.gullycricket.core.navigation

import kotlinx.serialization.Serializable

// Type-safe navigation destinations (guidelines §6).

@Serializable
data object SetupRoute

@Serializable
data class ScorepadRoute(val matchId: String)

@Serializable
data class SummaryRoute(val matchId: String)

@Serializable
data object HistoryRoute
