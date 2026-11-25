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
            "oversPerInnings":5,"playersPerSide":6,"battingFirst":"team_two","venue":"Karachi"}}
        """.trimIndent()

        assertEquals(stored, read(json))
    }

    @Test
    fun `a match saved before squads and events existed still reads, with none of either`() =
        runTest {
            val json = """
                {"match":{"id":"match-1","teamOneName":"Gully Boys",
                "teamTwoName":"Royal Challengers","oversPerInnings":5,"playersPerSide":6,
                "battingFirst":"team_two"}}
            """.trimIndent()

            val match = read(json).match

            assertEquals(emptyList<String>(), match?.teamOnePlayers)
            assertEquals(emptyList<StoredEvent>(), match?.events)
        }

    @Test
    fun `every kind of event is written and read back unchanged, in order`() = runTest {
        val events = listOf(
            StoredEvent.Openers(striker = 0, nonStriker = 1),
            StoredEvent.Bowler(bowler = 3),
            StoredEvent.Runs(runs = 4),
            StoredEvent.Byes(runs = 2),
            StoredEvent.Wide,
            StoredEvent.NoBall,
            StoredEvent.Wicket(StoredDismissal.CAUGHT),
            StoredEvent.NewBatter(batter = 2),
            StoredEvent.Wicket(StoredDismissal.RUN_OUT, StoredBatterEnd.NON_STRIKER),
            StoredEvent.SwapStrike,
            StoredEvent.EndInnings,
            StoredEvent.StartSecondInnings
        )
        val withEvents = StoredActiveMatch(
            stored.match?.copy(
                teamOnePlayers = listOf("Sameer", "", "گلی"),
                teamTwoPlayers = listOf("Rohan 🏏"),
                events = events
            )
        )
        val output = ByteArrayOutputStream()

        ActiveMatchSerializer.writeTo(withEvents, output)

        assertEquals(withEvents, read(output.toString(Charsets.UTF_8.name())))
    }

    @Test
    fun `events are written in a small, readable form`() = runTest {
        val output = ByteArrayOutputStream()
        val withEvents = StoredActiveMatch(stored.match?.copy(events = listOf(StoredEvent.Runs(4))))

        ActiveMatchSerializer.writeTo(withEvents, output)

        val text = output.toString(Charsets.UTF_8.name())
        assertEquals(true, text.contains(""""events":[{"type":"runs","runs":4}]"""))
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
