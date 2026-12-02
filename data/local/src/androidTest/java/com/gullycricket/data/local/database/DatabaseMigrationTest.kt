package com.gullycricket.data.local.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Users' saved matches must survive every app update. Each database version's schema is exported
 * to data/local/schemas; these tests open a database built from an old schema and check that the
 * current app accepts it.
 *
 * When the schema changes: raise the version, add a Migration to the database builder, and add a
 * test here that fills a database at the old version, runs the migration and reads the rows back.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        CricketCompanionDatabase::class.java
    )

    @Test
    fun aDatabaseFromTheFirstVersion_opensAsTheCurrentOne() {
        helper.createDatabase(TEST_DATABASE, FIRST_VERSION).close()

        // Throws if the file doesn't match what this version of the app expects.
        helper.runMigrationsAndValidate(TEST_DATABASE, CURRENT_VERSION, true).close()
    }

    private companion object {
        const val TEST_DATABASE = "migration-test"
        const val FIRST_VERSION = 1
        const val CURRENT_VERSION = 1
    }
}
