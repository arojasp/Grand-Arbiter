package es.alejandro.grandarbiter.ui.settings

/** A library the app ships, as the build lists it: its name and the keys of its licenses. */
internal data class ShippedLibrary(val id: String, val name: String, val licenses: List<String>)

/** A license as the build lists it. [text] is null when only a link is known (Google's SDK terms). */
internal data class ShippedLicense(val key: String, val name: String, val url: String?, val text: String?)

/** One row of the licenses screen: a license and every library under it. */
internal data class LicenseGroup(val license: ShippedLicense, val libraries: List<String>)

/**
 * One group per license, the one with most libraries first. Library names are sorted and each is
 * listed once (some libraries come in several artifacts with the same name). A BOM only pins
 * versions and ships no code, so it is left out.
 */
internal fun groupByLicense(libraries: List<ShippedLibrary>, licenses: Map<String, ShippedLicense>): List<LicenseGroup> {
    val byKey = linkedMapOf<String, MutableSet<String>>()
    libraries.filterNot { it.id.endsWith("-bom") }.forEach { library ->
        library.licenses.filter { it in licenses }.forEach { key -> byKey.getOrPut(key) { sortedSetOf(String.CASE_INSENSITIVE_ORDER) }.add(library.name) }
    }
    return byKey.map { (key, names) -> LicenseGroup(licenses.getValue(key), names.toList()) }
        .sortedWith(compareByDescending<LicenseGroup> { it.libraries.size }.thenBy { it.license.name })
}

private val SPDX_VARIABLE = Regex("""<<var;[^>]*?original=(.*?);match=[^>]*>>""")
private val SPDX_OPTIONAL = Regex("""<<(begin|end)Optional>>""")

/**
 * License texts come from SPDX templates, which mark the parts a project fills in
 * (`<<var;name=copyright;original= <year> <owner>;match=.+>>`): each mark becomes its default text.
 */
internal fun plainLicenseText(template: String): String =
    template.replace(SPDX_VARIABLE) { it.groupValues[1].trim() }.replace(SPDX_OPTIONAL, "").trim()
