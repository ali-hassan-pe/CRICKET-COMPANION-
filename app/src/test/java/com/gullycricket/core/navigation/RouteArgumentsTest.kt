package com.gullycricket.core.navigation

import com.gullycricket.feature.scorepad.ScorepadViewModel
import com.gullycricket.feature.summary.SummaryViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The Scorepad and Summary ViewModels read the match id from the route's saved arguments by name.
 * Renaming a route's field would still compile and pass their tests, but every match would then
 * open as "not found": this test catches it.
 */
class RouteArgumentsTest {

    @Test
    fun `the scorepad route carries the match id under the name its ViewModel reads`() {
        assertEquals(
            ScorepadViewModel.MATCH_ID_KEY,
            ScorepadRoute.serializer().descriptor.getElementName(0)
        )
    }

    @Test
    fun `the summary route carries the match id under the name its ViewModel reads`() {
        assertEquals(
            SummaryViewModel.MATCH_ID_KEY,
            SummaryRoute.serializer().descriptor.getElementName(0)
        )
    }
}
