package com.gullycricket.domain.match

import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.match
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiscardActiveMatchUseCaseTest {

    @Test
    fun `discarding removes the unfinished match`() = runTest {
        val repository = FakeActiveMatchRepository(initialMatch = match())
        val discard = DiscardActiveMatchUseCase(repository)

        val result = discard()

        assertEquals(DataResult.Success(Unit), result)
        assertNull(repository.currentMatch)
    }

    @Test
    fun `discarding with no unfinished match still succeeds`() = runTest {
        val repository = FakeActiveMatchRepository()
        val discard = DiscardActiveMatchUseCase(repository)

        assertEquals(DataResult.Success(Unit), discard())
    }

    @Test
    fun `a storage failure is returned and the match is kept`() = runTest {
        val unfinished = match()
        val repository = FakeActiveMatchRepository(initialMatch = unfinished).apply {
            clearError = AppError.Storage
        }
        val discard = DiscardActiveMatchUseCase(repository)

        val result = discard()

        assertEquals(DataResult.Error(AppError.Storage), result)
        assertEquals(unfinished, repository.currentMatch)
    }
}
