package es.alejandro.grandarbiter.ui.settings

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.Libs
import es.alejandro.grandarbiter.R
import es.alejandro.grandarbiter.ui.components.ExpandChevron
import es.alejandro.grandarbiter.ui.components.ExpandableContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SOURCE_CODE_URL = "https://github.com/arojasp/Grand-Arbiter"

/** Settings › About › Open source licenses: the app's own license, then every library it ships, grouped by license. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenSourceLicensesScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val groups by produceState<List<LicenseGroup>?>(null) { value = withContext(Dispatchers.IO) { readLicenseGroups(context) } }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.reader_back), tint = colors.primary)
                    }
                },
                title = { Text(stringResource(R.string.settings_licenses), style = MaterialTheme.typography.titleLarge, color = colors.primary) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                SettingsSection(stringResource(R.string.app_name)) {
                    SettingsPanel {
                        Text(
                            stringResource(R.string.licenses_app_text),
                            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                        PanelDivider()
                        OpensElsewhereRow(stringResource(R.string.licenses_source_code)) { uriHandler.openUri(SOURCE_CODE_URL) }
                    }
                }
            }
            groups?.let { list ->
                item {
                    SettingsSection(stringResource(R.string.licenses_libraries)) {
                        SettingsPanel {
                            list.forEachIndexed { index, group ->
                                if (index > 0) PanelDivider()
                                LicenseRow(group) { url -> uriHandler.openUri(url) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A license: its name and how many libraries use it; opens to list them, then the license text (or a link to it). */
@Composable
private fun LicenseRow(group: LicenseGroup, onOpenUrl: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var open by rememberSaveable(group.license.key) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TitleAndSubtitle(
            group.license.name,
            pluralStringResource(R.plurals.licenses_count, group.libraries.size, group.libraries.size),
            Modifier.weight(1f),
        )
        ExpandChevron(open)
    }
    ExpandableContent(open) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(group.libraries.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            val text = group.license.text
            if (text != null) {
                Text(text, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
        val url = group.license.url
        if (group.license.text == null && url != null) {
            PanelDivider()
            OpensElsewhereRow(stringResource(R.string.licenses_read_terms)) { onOpenUrl(url) }
        }
    }
}

/** The list the AboutLibraries plugin writes at build time (res/raw/aboutlibraries.json). */
private fun readLicenseGroups(context: Context): List<LicenseGroup> {
    val json = context.resources.openRawResource(R.raw.aboutlibraries).bufferedReader().use { it.readText() }
    val libs = Libs.Builder().withJson(json).build()
    val licenses = libs.licenses.associate { it.hash to ShippedLicense(it.hash, it.name, it.url, it.licenseContent?.takeIf(String::isNotBlank)?.let(::plainLicenseText)) }
    val libraries = libs.libraries.map { library -> ShippedLibrary(library.uniqueId, library.name, library.licenses.map { it.hash }) }
    return groupByLicense(libraries, licenses)
}
