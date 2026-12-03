package es.alejandro.grandarbiter.data.quickrefs

import es.alejandro.grandarbiter.data.local.AppDatabase
import es.alejandro.grandarbiter.data.rules.bundle.RulesBundle
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * The built-in quick references against the rules the APK ships: a rule renumbered or removed in a
 * new document would otherwise leave a reference short without anyone noticing.
 */
class QuickReferencePresetsTest {

    private val file = File("src/main/assets/rules/bundle.json")   // Gradle runs unit tests from app/

    @Test
    fun everyRule_existsInTheBundledDocument() {
        assumeTrue("no bundled rules yet (${file.absolutePath})", file.exists())
        val bundle = Json { ignoreUnknownKeys = true }.decodeFromString<RulesBundle>(file.readText())
        val ids = bundle.documents.associate { it.id.key to it.sections.map { s -> s.id }.toSet() }
        val missing = QuickReferencePresets.ALL.flatMap { preset ->
            preset.sectionIds.filter { it !in ids[preset.documentId].orEmpty() }.map { "${preset.key}: $it" }
        }
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun eachRule_appearsOncePerReference() {
        for (preset in QuickReferencePresets.ALL) {
            assertEquals(preset.key, preset.sectionIds.size, preset.sectionIds.toSet().size)
        }
    }

    /** The v10 migration upgrades installs to the presets as they are now, and only adds rules. */
    @Test
    fun migrationLists_matchThePresets() {
        assertEquals(QuickReferencePresets.ALL.associate { it.key to it.sectionIds }, AppDatabase.PRESETS_V10)
        for ((key, before) in AppDatabase.PRESETS_V9) {
            val after = AppDatabase.PRESETS_V10.getValue(key)
            assertTrue("$key loses a rule", after.containsAll(before))
            assertEquals("$key changes the order of its rules", before, after.filter { it in before })
        }
    }
}
