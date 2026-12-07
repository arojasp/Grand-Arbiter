package es.alejandro.grandarbiter.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class LicenseGroupsTest {

    private val apache = ShippedLicense("apache", "Apache License 2.0", "https://spdx.org/licenses/Apache-2.0.html", "Apache text")
    private val bsd = ShippedLicense("bsd", "BSD 3-Clause", null, "BSD text")
    private val play = ShippedLicense("play", "Play Core SDK Terms", "https://developer.android.com/guide/playcore/license", null)
    private val licenses = listOf(apache, bsd, play).associateBy { it.key }

    @Test fun groupsByLicense_mostLibrariesFirst() {
        val groups = groupByLicense(listOf(
            ShippedLibrary("a:okhttp", "okhttp", listOf("apache")),
            ShippedLibrary("a:review", "review", listOf("play")),
            ShippedLibrary("a:coil", "coil", listOf("apache")),
        ), licenses)
        assertEquals(listOf("Apache License 2.0", "Play Core SDK Terms"), groups.map { it.license.name })
        assertEquals(listOf("coil", "okhttp"), groups.first().libraries)
    }

    @Test fun sameNameInSeveralArtifacts_listedOnce_sortedIgnoringCase() {
        val groups = groupByLicense(listOf(
            ShippedLibrary("a:koin-core", "Koin", listOf("apache")),
            ShippedLibrary("a:koin-android", "Koin", listOf("apache")),
            ShippedLibrary("a:atomicfu", "atomicfu", listOf("apache")),
        ), licenses)
        assertEquals(listOf("atomicfu", "Koin"), groups.single().libraries)
    }

    @Test fun bomsAndUnknownLicenses_leftOut() {
        val groups = groupByLicense(listOf(
            ShippedLibrary("androidx.compose:compose-bom", "Jetpack Compose Libraries BOM", listOf("apache")),
            ShippedLibrary("x:proto", "Preferences External Protobuf", listOf("bsd", "unknown")),
        ), licenses)
        assertEquals(listOf("BSD 3-Clause"), groups.map { it.license.name })
    }

    @Test fun aLibraryWithTwoLicenses_isInBoth() {
        val groups = groupByLicense(listOf(ShippedLibrary("x:dual", "dual", listOf("apache", "bsd"))), licenses)
        assertEquals(2, groups.size)
        groups.forEach { assertEquals(listOf("dual"), it.libraries) }
    }

    @Test fun spdxTemplateMarks_becomeTheirDefaultText() {
        val template = "Copyright (c) <<var;name=copyright;original= <year> <owner>;match=.+>>. All rights reserved.\n" +
            "<<beginOptional>>Neither the name of <<var;name=organizationClause3;original=the copyright holder;match=.+>> nor<<endOptional>>"
        assertEquals("Copyright (c) <year> <owner>. All rights reserved.\nNeither the name of the copyright holder nor", plainLicenseText(template))
    }

    @Test fun textWithoutMarks_isUnchanged() = assertEquals("Apache License\nVersion 2.0", plainLicenseText("  Apache License\nVersion 2.0\n"))
}
