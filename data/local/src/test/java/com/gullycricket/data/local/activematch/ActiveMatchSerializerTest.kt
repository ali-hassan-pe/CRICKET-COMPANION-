package com.gullycricket.data.local.activematch

import androidx.datastore.core.CorruptionException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    /**
     * A file as the first version of the app wrote it, with every kind of event and every stored
     * name. Never edit it: if the format changes, old files must still read the same, so add a new
     * fixture for the new format instead.
     */
    @Test
    fun `a file saved by the first version still reads the same`() = runTest {
        val version1 = """{"match":{"id":"match-1","teamOneName":"Gully Kings",""" +
            """"teamTwoName":"Street Tigers","oversPerInnings":2,"playersPerSide":4,""" +
            """"battingFirst":"team_two","teamOnePlayers":["Ali","","Bilal",""],""" +
            """"events":[{"type":"openers","striker":0,"nonStriker":1},""" +
            """{"type":"bowler","bowler":0},{"type":"runs","runs":4},""" +
            """{"type":"byes","runs":2},{"type":"wide"},{"type":"no_ball"},""" +
            """{"type":"wicket","dismissal":"bowled"},{"type":"new_batter","batter":2},""" +
            """{"type":"wicket","dismissal":"caught","batterOut":"striker"},""" +
            """{"type":"wicket","dismissal":"lbw"},{"type":"wicket","dismissal":"stumped"},""" +
            """{"type":"wicket","dismissal":"hit_wicket"},""" +
            """{"type":"wicket","dismissal":"run_out","batterOut":"non_striker"},""" +
            """{"type":"swap_strike"},{"type":"end_innings"},""" +
            """{"type":"start_second_innings"}]}}"""

        val expected = StoredActiveMatch(
            StoredMatch(
                id = "match-1",
                teamOneName = "Gully Kings",
                teamTwoName = "Street Tigers",
                oversPerInnings = 2,
                playersPerSide = 4,
                battingFirst = StoredTeamSide.TEAM_TWO,
                teamOnePlayers = listOf("Ali", "", "Bilal", ""),
                teamTwoPlayers = emptyList(),
                events = listOf(
                    StoredEvent.Openers(striker = 0, nonStriker = 1),
                    StoredEvent.Bowler(bowler = 0),
                    StoredEvent.Runs(4),
                    StoredEvent.Byes(2),
                    StoredEvent.Wide,
                    StoredEvent.NoBall,
                    StoredEvent.Wicket(StoredDismissal.BOWLED),
                    StoredEvent.NewBatter(batter = 2),
                    StoredEvent.Wicket(StoredDismissal.CAUGHT, StoredBatterEnd.STRIKER),
                    StoredEvent.Wicket(StoredDismissal.LBW),
                    StoredEvent.Wicket(StoredDismissal.STUMPED),
                    StoredEvent.Wicket(StoredDismissal.HIT_WICKET),
                    StoredEvent.Wicket(StoredDismissal.RUN_OUT, StoredBatterEnd.NON_STRIKER),
                    StoredEvent.SwapStrike,
                    StoredEvent.EndInnings,
                    StoredEvent.StartSecondInnings
                )
            )
        )
        assertEquals(expected, read(version1))
    }

    @Test
    fun `every field is written, defaults included`() = runTest {
        val output = ByteArrayOutputStream()
        val wicket = StoredEvent.Wicket(StoredDismissal.BOWLED)

        ActiveMatchSerializer.writeTo(
            StoredActiveMatch(stored.match?.copy(events = listOf(wicket))),
            output
        )

        val text = output.toString(Charsets.UTF_8.name())
        assertTrue(text, text.contains(""""batterOut":"striker""""))
        assertTrue(text, text.contains(""""teamOnePlayers":[]"""))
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
