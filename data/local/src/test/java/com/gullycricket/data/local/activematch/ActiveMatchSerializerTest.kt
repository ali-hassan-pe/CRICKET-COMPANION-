package com.gullycricket.data.local.activematch

import androidx.datastore.core.CorruptionException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ActiveMatchSerializerTest {

    private val stored = StoredActiveMatch(
        match = StoredMatch(
            id = "match-1",
            teamOneName = "Gully Boys",
            teamTwoName = "Royal Challengers",
            oversPerInnings = 5,
            playersPerSide = 6,
            battingFirst = StoredTeamSide.TEAM_TWO
        )
    )

    @Test
    fun `a written match is read back unchanged`() = runTest {
        val output = ByteArrayOutputStream()

        ActiveMatchSerializer.writeTo(stored, output)

        assertEquals(stored, read(output.toString(Charsets.UTF_8.name())))
    }

    @Test
    fun `fields this version does not know are ignored`() = runTest {
        val json = """
            {"match":{"id":"match-1","teamOneName":"Gully Boys","teamTwoName":"Royal Challengers",
            "oversPerInnings":5,"playersPerSide":6,"battingFirst":"team_two","events":[]}}
        """.trimIndent()

        assertEquals(stored, read(json))
    }

    @Test
    fun `an empty file means no unfinished match`() = runTest {
        assertEquals(StoredActiveMatch(), read(""))
    }

    @Test(expected = CorruptionException::class)
    fun `unreadable content is reported as corruption`() = runTest {
        read("{not json")
    }

    private suspend fun read(text: String): StoredActiveMatch =
        ActiveMatchSerializer.readFrom(ByteArrayInputStream(text.encodeToByteArray()))
}
