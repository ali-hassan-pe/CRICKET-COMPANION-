package com.gullycricket.core.navigation

import kotlinx.serialization.Serializable

// Type-safe navigation destinations (guidelines §6). History is added with its screen.

@Serializable
data object SetupRoute

@Serializable
data class ScorepadRoute(val matchId: String)

@Serializable
data class SummaryRoute(val matchId: String)
