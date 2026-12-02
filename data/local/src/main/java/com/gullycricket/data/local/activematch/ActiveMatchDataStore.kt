package com.gullycricket.data.local.activematch

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope

/** Where a file this version of the app can't read is set aside, next to the match's file. */
internal const val UNREADABLE_COPY = "active_match.unreadable.json"

/**
 * The unfinished match's store, in [file]. A file this version can't read (damaged, or written by
 * a newer version) is copied to [UNREADABLE_COPY] before starting again with no unfinished match,
 * so it is never lost for good.
 */
internal fun activeMatchDataStore(file: File, scope: CoroutineScope): DataStore<StoredActiveMatch> =
    DataStoreFactory.create(
        serializer = ActiveMatchSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler {
            keepUnreadableCopy(file)
            ActiveMatchSerializer.defaultValue
        },
        scope = scope,
        produceFile = { file }
    )

private fun keepUnreadableCopy(file: File) {
    try {
        file.copyTo(file.resolveSibling(UNREADABLE_COPY), overwrite = true)
    } catch (_: IOException) {
        // Best effort: being able to start a new match matters more than the copy.
    }
}
