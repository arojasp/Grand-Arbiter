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
 * The 9 -> 10 migration on a real device DB: the v9 database is written with v9's SQL and a
 * Layers reference as v9 installed it (613.1, 613.4), or as a judge rearranged it.
 */
@RunWith(AndroidJUnit4::class)
class LayersMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "layers-migration-test.db"
    private var db: AppDatabase? = null

    @Before fun clean() { context.deleteDatabase(name) }
    @After fun close() { db?.close(); context.deleteDatabase(name) }

    private fun open(): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, name)
        .addMigrations(AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9, AppDatabase.MIGRATION_9_10)
        .addCallback(AppDatabase.SEED_PRESETS)
        .build().also { db = it }

    /** A v9 database whose Layers reference holds [items] (section id to note), in that order. */
    private fun writeV9(items: List<Pair<String, String?>>) {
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
            v9.execSQL("INSERT INTO quick_reference (id, title, documentId, position, presetKey) VALUES (1, 'Layers', 'cr', 0, 'layers')")
            items.forEachIndexed { i, (section, note) ->
                v9.execSQL(
                    "INSERT INTO quick_reference_item (referenceId, sectionId, position, note) VALUES (1, ?, ?, ?)",
                    arrayOf<Any?>(section, i, note),
                )
            }
            v9.version = 9
        }
    }

    private suspend fun layersItems(): List<Pair<String, String?>> {
        val dao = open().quickReferenceDao()
        val layers = dao.observeAll().first().first { it.presetKey == "layers" }    // opening runs + validates the migration
        return dao.items(layers.id).map { it.sectionId to it.note }
    }

    @Test fun asInstalled_gains613_2_keepingNotes() = runBlocking {
        writeV9(listOf("cr/613.1" to null, "cr/613.4" to "Check dependency"))
        assertEquals(
            listOf("cr/613.1" to null, "cr/613.2" to null, "cr/613.4" to "Check dependency"),
            layersItems(),
        )
    }

    @Test fun rearranged_staysAsTheJudgeLeftIt() = runBlocking {
        val mine = listOf("cr/613.4" to null, "cr/613.1" to "Mine", "cr/613.7" to null)
        writeV9(mine)
        assertEquals(mine, layersItems())
    }
}
