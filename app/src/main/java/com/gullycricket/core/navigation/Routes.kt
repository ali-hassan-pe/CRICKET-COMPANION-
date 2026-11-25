package com.gullycricket.core.navigation

import kotlinx.serialization.Serializable

// Type-safe navigation destinations (guidelines §6). Summary and History are added with their
// screens.

@Serializable
data object SetupRoute

@Serializable
data class ScorepadRoute(val matchId: String)
