package es.alejandro.grandarbiter.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import es.alejandro.grandarbiter.data.local.dao.CardDao
import es.alejandro.grandarbiter.data.local.dao.CustomListDao
import es.alejandro.grandarbiter.data.local.dao.QuickReferenceDao
import es.alejandro.grandarbiter.data.local.entities.CardCacheEntity
import es.alejandro.grandarbiter.data.local.entities.CustomListEntity
import es.alejandro.grandarbiter.data.local.entities.CustomListEntryEntity
import es.alejandro.grandarbiter.data.local.entities.QuickReferenceEntity
import es.alejandro.grandarbiter.data.local.entities.QuickReferenceItemEntity
import es.alejandro.grandarbiter.data.quickrefs.QuickReferencePresets

/**
 * App/user data. Rules content lives in its own database (data.rules.local.RulesDatabase).
 * Real migrations only and NO destructive fallback: this holds the judge's own data (quick
 * references since v8, custom lists since v9). Schemas are exported to app/schemas/ from v8 on.
 */
@Database(
    entities = [
        CardCacheEntity::class,
        QuickReferenceEntity::class,
        QuickReferenceItemEntity::class,
        CustomListEntity::class,
        CustomListEntryEntity::class,
    ],
    version = 10,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao
    abstract fun quickReferenceDao(): QuickReferenceDao
    abstract fun customListDao(): CustomListDao

    companion object {
        /** v7: the old CR tables moved to rules.db; drop them, keep everything else. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS comprehensive_rules")
                db.execSQL("DROP TABLE IF EXISTS glossary")
                db.execSQL("DROP TABLE IF EXISTS table_of_contents")
            }
        }

        /**
         * v8: quick references. The SQL is what Room generates for the entities (Room validates it
         * after migrating; QuickReferenceMigrationTest runs it). Then the built-in references.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                createQuickReferenceTables(db)
                QuickReferencePresets.insert(db)
            }
        }

        fun createQuickReferenceTables(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `quick_reference` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, `documentId` TEXT NOT NULL, `position` INTEGER NOT NULL, `presetKey` TEXT)"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `quick_reference_item` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`referenceId` INTEGER NOT NULL, `sectionId` TEXT NOT NULL, `position` INTEGER NOT NULL, `note` TEXT, " +
                    "FOREIGN KEY(`referenceId`) REFERENCES `quick_reference`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_quick_reference_item_referenceId` ON `quick_reference_item` (`referenceId`)"
            )
        }

        /** v9: custom lists (Banned lists). The SQL is what Room generates for the entities (see 9.json). */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_list` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `note` TEXT NOT NULL, `position` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_list_entry` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`listId` INTEGER NOT NULL, `oracleId` TEXT NOT NULL, `name` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                        "`points` INTEGER, " +
                        "FOREIGN KEY(`listId`) REFERENCES `custom_list`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_custom_list_entry_listId_oracleId` ON `custom_list_entry` (`listId`, `oracleId`)"
                )
            }
        }

        /** The built-in references' rules as v9 installed them, and as v10 has them (MIGRATION_9_10). */
        internal val PRESETS_V9 = mapOf(
            "layers" to listOf("cr/613.1", "cr/613.4"),
            "cast" to listOf("cr/601.2"),
            "copiable" to listOf("cr/707.2", "cr/707.3", "cr/707.9"),
        )
        internal val PRESETS_V10 = mapOf(
            "layers" to listOf("cr/613.1", "cr/613.2", "cr/613.3", "cr/613.4", "cr/613.6", "cr/613.7", "cr/613.8"),
            "cast" to listOf("cr/601.2", "cr/601.3", "cr/601.6"),
            "copiable" to listOf("cr/707.2", "cr/707.3", "cr/707.5", "cr/707.6", "cr/707.8", "cr/707.9", "cr/708.10"),
        )

        /**
         * v10: the built-in references cover their whole procedure (QuickReferencePresets). A
         * reference that still holds exactly the rules it was installed with gets the new list,
         * keeping its notes; one the judge changed is theirs and stays as is. No schema change.
         * Both lists are written out ([PRESETS_V9], [PRESETS_V10]), so a later change to the presets
         * can't alter this step.
         */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                for ((key, before) in PRESETS_V9) {
                    val after = PRESETS_V10.getValue(key)
                    val ids = db.query("SELECT id FROM quick_reference WHERE presetKey = ?", arrayOf(key)).use { c ->
                        buildList { while (c.moveToNext()) add(c.getLong(0)) }
                    }
                    for (id in ids) {
                        val sections = db.query(
                            "SELECT sectionId FROM quick_reference_item WHERE referenceId = ? ORDER BY position", arrayOf(id),
                        ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
                        if (sections != before) continue
                        // The new lists only add rules: existing rows move (keeping their notes), new ones are inserted.
                        after.forEachIndexed { position, section ->
                            if (section in before) {
                                db.execSQL(
                                    "UPDATE quick_reference_item SET position = ? WHERE referenceId = ? AND sectionId = ?",
                                    arrayOf<Any>(position, id, section),
                                )
                            } else {
                                db.execSQL(
                                    "INSERT INTO quick_reference_item (referenceId, sectionId, position, note) VALUES (?, ?, ?, NULL)",
                                    arrayOf<Any>(id, section, position),
                                )
                            }
                        }
                    }
                }
            }
        }

        /** Fresh installs: Room creates the tables itself; this only adds the built-in references. */
        val SEED_PRESETS = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                QuickReferencePresets.insert(db)
            }
        }
    }
}
