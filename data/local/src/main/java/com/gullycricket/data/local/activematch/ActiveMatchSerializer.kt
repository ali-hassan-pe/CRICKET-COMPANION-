package com.gullycricket.data.local.activematch

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

/** Reads and writes [StoredActiveMatch] as JSON for DataStore. */
object ActiveMatchSerializer : Serializer<StoredActiveMatch> {

    // Every field is written, defaults included, so changing a default later can't change what
    // an old file means. Fields this version doesn't know (from a newer one) are skipped.
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val defaultValue: StoredActiveMatch = StoredActiveMatch()

    override suspend fun readFrom(input: InputStream): StoredActiveMatch {
        val text = input.readBytes().decodeToString()
        if (text.isBlank()) return defaultValue
        return try {
            json.decodeFromString(StoredActiveMatch.serializer(), text)
        } catch (exception: IllegalArgumentException) {
            // kotlinx.serialization reports unreadable JSON as an IllegalArgumentException.
            throw CorruptionException("The saved match could not be read.", exception)
        }
    }

    override suspend fun writeTo(t: StoredActiveMatch, output: OutputStream) {
        output.write(json.encodeToString(StoredActiveMatch.serializer(), t).encodeToByteArray())
    }
}
