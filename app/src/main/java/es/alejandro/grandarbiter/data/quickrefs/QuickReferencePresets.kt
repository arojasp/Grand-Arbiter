package es.alejandro.grandarbiter.data.quickrefs

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The built-in quick references. Each item is a rule shown with its subrules (613.1 -> 613.1a…g).
 * Inserted when the tables are created (fresh install or MIGRATION_7_8) and by "Restore defaults".
 * Every section id must exist in the bundled CR (QuickReferencePresetsTest). A change to a preset
 * only reaches existing installs through a migration (AppDatabase.MIGRATION_9_10).
 */
object QuickReferencePresets {

    data class Preset(val key: String, val title: String, val documentId: String, val sectionIds: List<String>)

    /**
     * Each reference covers its whole procedure: every step, and what decides the order or the
     * result when it's unclear. Long rules stay in: a judge can remove what they don't need.
     */
    val ALL = listOf(
        // The layers and sublayers, then how to order effects inside a layer (CDAs, timestamp,
        // dependency) and why an effect keeps applying after its source loses the ability.
        Preset("layers", "Layers", "cr", listOf(
            "cr/613.1", "cr/613.2", "cr/613.3", "cr/613.4", "cr/613.6", "cr/613.7", "cr/613.8",
        )),
        // Whether it can be cast at all, the steps, and what happens when the casting is illegal.
        Preset("cast", "Steps to Cast a Spell", "cr", listOf("cr/601.2", "cr/601.3", "cr/601.6")),
        // What a copy gets, entering as a copy, choices that aren't copied, double-faced and
        // face-down originals, and copy effects with exceptions.
        Preset("copiable", "Copiable Values", "cr", listOf(
            "cr/707.2", "cr/707.3", "cr/707.5", "cr/707.6", "cr/707.8", "cr/707.9", "cr/708.10",
        )),
    )

    /** Raw insert for migrations / onCreate, where no DAO exists yet. [keys] = which presets. */
    fun insert(db: SupportSQLiteDatabase, keys: Set<String> = ALL.map { it.key }.toSet()) {
        var position = db.query("SELECT COALESCE(MAX(position), -1) + 1 FROM quick_reference").use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
        for (preset in ALL.filter { it.key in keys }) {
            val refId = db.insert("quick_reference", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("title", preset.title)
                put("documentId", preset.documentId)
                put("position", position++)
                put("presetKey", preset.key)
            })
            preset.sectionIds.forEachIndexed { i, sectionId ->
                db.insert("quick_reference_item", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                    put("referenceId", refId)
                    put("sectionId", sectionId)
                    put("position", i)
                    putNull("note")
                })
            }
        }
    }
}
