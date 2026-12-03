package es.alejandro.grandarbiter.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The 9 -> 10 migration on a real device DB: the v9 database is written with v9's SQL and the
 * built-in references as v9 installed them, or as a judge changed them.
 */
@RunWith(AndroidJUnit4::class)
class PresetsMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "presets-migration-test.db"
    private var db: AppDatabase? = null

    @Before fun clean() { context.deleteDatabase(name) }
    @After fun close() { db?.close(); context.deleteDatabase(name) }

    private fun open(): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, name)
        .addMigrations(AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9, AppDatabase.MIGRATION_9_10)
        .addCallback(AppDatabase.SEED_PRESETS)
        .build().also { db = it }

    /** A v9 database with one reference per preset key, holding its rules (section id to note) in that order. */
    private fun writeV9(references: Map<String, List<Pair<String, String?>>>) {
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).apply { parentFile?.mkdirs() }, null).use { v9 ->
            v9.execSQL(
                "CREATE TABLE IF NOT EXISTS `card_cache` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `oracleText` TEXT NOT NULL, " +
                    "`typeLine` TEXT NOT NULL, `manaCost` TEXT NOT NULL, `legalities` TEXT NOT NULL, `rulings` TEXT NOT NULL, " +
                    "`cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            v9.execSQL(
                "CREATE TABLE IF NOT EXISTS `quick_reference` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, `documentId` TEXT NOT NULL, `position` INTEGER NOT NULL, `presetKey` TEXT)"
            )
            v9.execSQL(
                "CREATE TABLE IF NOT EXISTS `quick_reference_item` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`referenceId` INTEGER NOT NULL, `sectionId` TEXT NOT NULL, `position` INTEGER NOT NULL, `note` TEXT, " +
                    "FOREIGN KEY(`referenceId`) REFERENCES `quick_reference`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            v9.execSQL("CREATE INDEX IF NOT EXISTS `index_quick_reference_item_referenceId` ON `quick_reference_item` (`referenceId`)")
            v9.execSQL(
                "CREATE TABLE IF NOT EXISTS `custom_list` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, `note` TEXT NOT NULL, `position` INTEGER NOT NULL)"
            )
            v9.execSQL(
                "CREATE TABLE IF NOT EXISTS `custom_list_entry` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`listId` INTEGER NOT NULL, `oracleId` TEXT NOT NULL, `name` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                    "`points` INTEGER, " +
                    "FOREIGN KEY(`listId`) REFERENCES `custom_list`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            v9.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_custom_list_entry_listId_oracleId` ON `custom_list_entry` (`listId`, `oracleId`)")
            references.entries.forEachIndexed { r, (key, items) ->
                val refId = r + 1
                v9.execSQL(
                    "INSERT INTO quick_reference (id, title, documentId, position, presetKey) VALUES (?, ?, 'cr', ?, ?)",
                    arrayOf<Any>(refId, key, r, key),
                )
                items.forEachIndexed { i, (section, note) ->
                    v9.execSQL(
                        "INSERT INTO quick_reference_item (referenceId, sectionId, position, note) VALUES (?, ?, ?, ?)",
                        arrayOf<Any?>(refId, section, i, note),
                    )
                }
            }
            v9.version = 9
        }
    }

    /** Preset key to its rules (section id to note), after opening runs + validates the migration. */
    private suspend fun references(): Map<String, List<Pair<String, String?>>> {
        val dao = open().quickReferenceDao()
        return dao.observeAll().first().associate { ref -> ref.presetKey!! to dao.items(ref.id).map { it.sectionId to it.note } }
    }

    @Test fun asInstalled_getTheV10Rules_keepingNotes() = runBlocking {
        // A note on a rule that moves (613.4 goes from position 1 to 3).
        val note = { section: String -> if (section == "cr/613.4") "Check dependency" else null }
        writeV9(AppDatabase.PRESETS_V9.mapValues { (_, sections) -> sections.map { it to note(it) } })
        val expected = AppDatabase.PRESETS_V10.mapValues { (_, sections) -> sections.map { it to note(it) } }
        assertEquals(expected, references())
    }

    @Test fun changedByTheJudge_staysAsItWas() = runBlocking {
        val mine = mapOf(
            "layers" to listOf("cr/613.4" to null, "cr/613.1" to "Mine"),                  // reordered
            "cast" to listOf("cr/601.2" to null, "cr/602.2" to null),                       // a rule added
            "copiable" to listOf("cr/707.2" to null, "cr/707.9" to null),                   // a rule removed
        )
        writeV9(mine)
        assertEquals(mine, references())
    }
}
