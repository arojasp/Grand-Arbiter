package es.alejandro.grandarbiter.ui.settings

import androidx.core.net.toUri
import android.content.Intent
import android.content.Context
import android.content.ActivityNotFoundException
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ModalBottomSheet
import es.alejandro.grandarbiter.domain.model.cards.FormatLegality
import es.alejandro.grandarbiter.domain.model.ThemeMode
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import es.alejandro.grandarbiter.R
import es.alejandro.grandarbiter.ui.tools.drafttimer.NotificationAccess
import es.alejandro.grandarbiter.ui.tools.drafttimer.rememberNotificationAccess
import es.alejandro.grandarbiter.domain.model.DisplaySettings
import es.alejandro.grandarbiter.domain.model.TextScale
import es.alejandro.grandarbiter.domain.model.cards.CardDataInfo
import es.alejandro.grandarbiter.domain.model.cards.CardUpdateState
import es.alejandro.grandarbiter.domain.model.rules.RulesDocumentInfo
import es.alejandro.grandarbiter.domain.model.rules.RulesUpdateState
import es.alejandro.grandarbiter.ui.cardsearch.CardText
import es.alejandro.grandarbiter.ui.cardsearch.OracleText
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import es.alejandro.grandarbiter.domain.draft.BeepVolume
import es.alejandro.grandarbiter.domain.draft.VibrationStrength
import es.alejandro.grandarbiter.ui.components.StepSlider
import es.alejandro.grandarbiter.ui.components.Label
import es.alejandro.grandarbiter.ui.reader.rememberCopyText
import es.alejandro.grandarbiter.ui.components.ListDivider
import es.alejandro.grandarbiter.ui.components.Panel
import es.alejandro.grandarbiter.ui.theme.softened
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

/*
 * Figma: "Settings" (node 22:1888). Differences on purpose:
 *  - "Check for updates" updates CARD data, so it sits in its own Card database section (the rules
 *    documents ship inside the app and can't be updated from here yet).
 *  - Documents: all four (JAR included), real effective dates; tap opens the official PDF in the browser.
 *  - About: real name and version; footer = the notice Wizards' Fan Content Policy requires.
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDraftTimer: () -> Unit,
    onOpenLicenses: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val display by viewModel.display.collectAsState()
    val documents by viewModel.documents.collectAsState()
    val cardData by viewModel.cardData.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val rulesUpdateState by viewModel.rulesUpdateState.collectAsState()
    val autoOnline by viewModel.autoOnlineSearch.collectAsState()
    val hiddenFormats by viewModel.hiddenCommunityFormats.collectAsState()
    val vibrate by viewModel.vibrate.collectAsState()
    val vibrationStrength by viewModel.vibrationStrength.collectAsState()
    val beep by viewModel.beep.collectAsState()
    val beepVolume by viewModel.beepVolume.collectAsState()
    val asked by viewModel.notificationPermissionAsked.collectAsState()
    val notifications = rememberNotificationAccess(asked, viewModel::setNotificationPermissionAsked)
    val textSample by viewModel.textSample.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.reader_back), tint = MaterialTheme.colorScheme.primary)
                    }
                },
                title = {
                    Text(stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            // Most used first: settings that change how the app looks and behaves, then data and information.
            item { AccessibilitySection(display, textSample, viewModel::setTextScale, viewModel::setThemeMode, viewModel::setHighContrast, viewModel::setKeepScreenOn) }
            item { DraftTimerSection(vibrate, vibrationStrength, beep, beepVolume, notifications.access, onOpenDraftTimer) }
            item {
                SettingsSection(stringResource(R.string.settings_card_search)) {
                    SettingsPanel {
                        SwitchRow(stringResource(R.string.settings_auto_online), stringResource(R.string.settings_auto_online_hint),
                            autoOnline, viewModel::setAutoOnlineSearch)
                        PanelDivider()
                        CommunityFormatsRow(hiddenFormats, viewModel::setCommunityFormatShown)
                    }
                }
            }
            item { DocumentsSection(documents) }
            // After Documents: its "Check for updates" checks documents and cards, and shows both results.
            item { CardDatabaseSection(cardData, updateState, rulesUpdateState, viewModel::checkForUpdates) }
            item { AboutSection(onOpenLicenses) }
        }
    }
}

// ---------------------------------------------------------------- accessibility

@Composable
private fun AccessibilitySection(
    display: DisplaySettings,
    sample: TextSample?,
    onTextScale: (TextScale) -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onHighContrast: (Boolean) -> Unit,
    onKeepScreenOn: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    SettingsSection(stringResource(R.string.settings_accessibility)) {
        SettingsPanel {
            PanelRow {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.settings_text_size), style = MaterialTheme.typography.titleMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
                        Text(stringResource(display.textScale.label()), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    }
                    Segmented(
                        options = TextScale.entries,
                        selected = display.textScale,
                        label = { stringResource(it.label()) },
                        onSelect = onTextScale,
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceContainerLow)
                            .border(1.dp, colors.outlineVariant.softened(0.2f), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        // Reading text at the chosen size: a card's Oracle text, a different one each time Settings opens.
                        if (sample != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic)
                                if (sample.text != null) OracleText("“${sample.text}”", style, colors.onSurfaceVariant)
                                else Text(stringResource(R.string.settings_text_preview), style = style, color = colors.onSurfaceVariant)
                                sample.name?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
                            }
                        }
                    }
                }
            }
            PanelDivider()
            // Dark, light, or follow the system setting (ThemeMode, stored in SettingsDataStore).
            PanelRow {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Segmented(
                        options = THEME_OPTIONS,
                        selected = display.themeMode,
                        label = { stringResource(it.label()) },
                        onSelect = onThemeMode,
                    )
                }
            }
            PanelDivider()
            SwitchRow(stringResource(R.string.settings_high_contrast), stringResource(R.string.settings_high_contrast_hint),
                display.highContrast, onHighContrast)
            PanelDivider()
            SwitchRow(stringResource(R.string.settings_keep_screen_on), stringResource(R.string.settings_keep_screen_on_hint),
                display.keepScreenOn, onKeepScreenOn)
        }
    }
}

/** Order shown: Dark (the default), Light, System. */
private val THEME_OPTIONS = listOf(ThemeMode.DARK, ThemeMode.LIGHT, ThemeMode.SYSTEM)

private fun ThemeMode.label(): Int = when (this) {
    ThemeMode.DARK -> R.string.settings_theme_dark
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.SYSTEM -> R.string.settings_theme_system
}

private fun TextScale.label(): Int = when (this) {
    TextScale.SMALL -> R.string.settings_text_small
    TextScale.DEFAULT -> R.string.settings_text_default
    TextScale.LARGE -> R.string.settings_text_large
    TextScale.EXTRA_LARGE -> R.string.settings_text_extra_large
}

/** Segmented control: track surfaceContainerHighest, selected segment in primary; 40 dp segments in a 48 dp track. */
@Composable
private fun <T> Segmented(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceContainerHighest)
            .padding(4.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) colors.primary else colors.surfaceContainerHighest)
                    .clickable(role = Role.RadioButton) { onSelect(option) }
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label(option), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant)
            }
        }
    }
}

/**
 * Card details: which community formats to show. One row with the count; the choice is in a sheet,
 * so Settings stays as short as before. Official formats are always shown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommunityFormatsRow(hidden: Set<String>, onShown: (String, Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var open by rememberSaveable { mutableStateOf(false) }
    val all = FormatLegality.COMMUNITY_FORMATS
    val title = stringResource(R.string.settings_community_formats)
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { open = true }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TitleAndSubtitle(title, stringResource(R.string.settings_community_formats_count, all.count { it !in hidden }, all.size),
            Modifier.weight(1f))
        Icon(painterResource(R.drawable.ic_chevron_right), null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
    if (open) {
        ModalBottomSheet(onDismissRequest = { open = false }, containerColor = colors.surfaceContainerHigh) {
            Column(Modifier.padding(bottom = 24.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
                Text(stringResource(R.string.settings_community_formats_hint), style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 8.dp))
                all.forEach { format ->
                    val shown = format !in hidden
                    Row(
                        Modifier.fillMaxWidth().toggleable(shown, role = Role.Checkbox) { onShown(format, it) }
                            .heightIn(min = 56.dp).padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(CardText.formatName(format), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Checkbox(checked = shown, onCheckedChange = null)
                    }
                }
            }
        }
    }
}
@Composable
internal fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Switch) { onChange(!checked) }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TitleAndSubtitle(title, subtitle, Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.outline,
                uncheckedTrackColor = colors.surfaceContainerHighest,
                uncheckedBorderColor = colors.surfaceContainerHighest,
            ),
        )
    }
}

// ---------------------------------------------------------------- draft timer

/** One row: what the alerts do now; the switches, levels and notifications have their own screen. */
@Composable
private fun DraftTimerSection(vibrate: Boolean, strength: VibrationStrength, beep: Boolean, volume: BeepVolume,
                              notifications: NotificationAccess, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val off = stringResource(R.string.settings_level_off)
    val summary = stringResource(R.string.settings_draft_alerts_summary,
        if (vibrate) stringResource(strength.label()) else off,
        if (beep) stringResource(volume.label()) else off,
        stringResource(if (notifications == NotificationAccess.ON) R.string.draft_notif_on else R.string.draft_notif_off))
    SettingsSection(stringResource(R.string.settings_draft_timer)) {
        SettingsPanel {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TitleAndSubtitle(stringResource(R.string.settings_draft_alerts), summary, Modifier.weight(1f))
                Icon(painterResource(R.drawable.ic_chevron_right), null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Title with the chosen level on the right; below, the levels slider and a play button that tries it. */
@Composable
internal fun <T> LevelRow(
    title: String,
    levels: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    testLabel: String,
    onTest: () -> Unit,
    notice: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
            Text(label(selected), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StepSlider(levels, selected, label, onSelect,
                Modifier.weight(1f).semantics { contentDescription = title })
            OutlinedIconButton(onClick = onTest, border = BorderStroke(1.dp, colors.outline)) {
                Icon(Icons.Filled.PlayArrow, contentDescription = testLabel, tint = colors.primary)
            }
        }
        // Read out when it appears: it can come from turning the alarm volume down with Settings open.
        if (notice != null) {
            Text(notice, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                modifier = Modifier.padding(end = 4.dp).semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

internal fun VibrationStrength.label(): Int = when (this) {
    VibrationStrength.LIGHT -> R.string.settings_level_light
    VibrationStrength.MEDIUM -> R.string.settings_level_medium
    VibrationStrength.STRONG -> R.string.settings_level_strong
}

internal fun BeepVolume.label(): Int = when (this) {
    BeepVolume.LOW -> R.string.settings_level_low
    BeepVolume.MEDIUM -> R.string.settings_level_medium
    BeepVolume.HIGH -> R.string.settings_level_high
}

// ---------------------------------------------------------------- documents

@Composable
private fun DocumentsSection(documents: List<RulesDocumentInfo>) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    SettingsSection(stringResource(R.string.settings_documents)) {
        SettingsPanel {
            if (documents.isEmpty()) {
                PanelRow { Text(stringResource(R.string.reader_not_installed), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant) }
            }
            documents.forEachIndexed { i, doc ->
                if (i > 0) PanelDivider()
                Row(
                    // The official PDF in the browser (the in-app reader is reached from Home).
                    Modifier.fillMaxWidth().clickable(role = Role.Button) {
                        runCatching { uriHandler.openUri(doc.pdfUrl) }   // no browser installed: do nothing
                    }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TitleAndSubtitle(
                        doc.title,
                        stringResource(R.string.reader_effective, doc.effectiveDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))),
                        Modifier.weight(1f),
                    )
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, stringResource(R.string.settings_open_pdf),
                        tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- card database

@Composable
private fun CardDatabaseSection(info: CardDataInfo?, state: CardUpdateState, rulesState: RulesUpdateState, onCheck: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val busy = state is CardUpdateState.Checking || state is CardUpdateState.Downloading || state is CardUpdateState.Importing ||
        rulesState is RulesUpdateState.Checking || rulesState is RulesUpdateState.Downloading || rulesState is RulesUpdateState.Importing
    SettingsSection(stringResource(R.string.settings_card_data)) {
        SettingsPanel {
            if (info == null) {
                PanelRow { Text(stringResource(R.string.cards_preparing), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant) }
            } else {
                InfoRow(stringResource(R.string.settings_cards), NumberFormat.getIntegerInstance().format(info.cardCount))
                PanelDivider()
                InfoRow(stringResource(R.string.settings_scryfall_date), formatDate(info.oracleUpdatedAt))
                PanelDivider()
                InfoRow(
                    stringResource(R.string.settings_source),
                    stringResource(if (info.source == "scryfall") R.string.settings_source_scryfall else R.string.settings_source_seed),
                )
                PanelDivider()
                InfoRow(stringResource(R.string.settings_installed), formatInstant(info.importedAt))
            }
        }
        // Full-width update button: primary, 48 dp, 12 dp corners, sync icon.
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (busy) colors.primary.copy(alpha = 0.5f) else colors.primary)
                .clickable(enabled = !busy, role = Role.Button, onClick = onCheck)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Sync, null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.settings_check_updates),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onPrimary)
        }
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state is CardUpdateState.Idle && rulesState is RulesUpdateState.Idle) {
                Text(stringResource(R.string.settings_update_hint), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            } else {
                RulesUpdateStatus(rulesState)
                UpdateStatus(state)
            }
        }
    }
}

/** "Documents: …" line of the update status. */
@Composable
private fun RulesUpdateStatus(state: RulesUpdateState) {
    val colors = MaterialTheme.colorScheme
    val small = MaterialTheme.typography.bodySmall
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (state) {
            RulesUpdateState.Idle -> Unit
            RulesUpdateState.Checking, RulesUpdateState.Downloading, RulesUpdateState.Importing -> {
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = colors.primary)
                Text(stringResource(R.string.settings_rules_checking), style = small, color = colors.onSurfaceVariant)
            }
            RulesUpdateState.UpToDate ->
                Text(stringResource(R.string.settings_rules_up_to_date), style = small, color = colors.primary)
            is RulesUpdateState.Updated -> {
                val changed = state.changed.joinToString(", ") {
                    "${it.title} (${it.effectiveDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))})"
                }
                Text(
                    if (changed.isEmpty()) stringResource(R.string.settings_rules_updated_fixes)
                    else stringResource(R.string.settings_rules_updated, changed),
                    style = small, color = colors.primary,
                )
            }
            RulesUpdateState.NeedsAppUpdate ->
                Text(stringResource(R.string.settings_rules_needs_app_update), style = small, color = colors.error)
            is RulesUpdateState.Failed -> {
                Text(stringResource(R.string.settings_rules_failed), style = small, color = colors.error)
                Text(state.reason, style = small, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun UpdateStatus(state: CardUpdateState, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val small = MaterialTheme.typography.bodySmall
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (state) {
            CardUpdateState.Idle -> Unit
            CardUpdateState.Checking -> {
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = colors.primary)
                Text(stringResource(R.string.settings_checking), style = small, color = colors.onSurfaceVariant)
            }
            is CardUpdateState.Downloading -> {
                val total = state.totalBytes
                if (total != null && total > 0) {
                    LinearProgressIndicator(progress = { (state.bytes.toFloat() / total).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(), color = colors.primary)
                } else {
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = colors.primary)
                }
                val amount = if (total != null) "${mb(state.bytes)} / ${mb(total)} MB" else "${mb(state.bytes)} MB"
                val label = if (state.part == CardUpdateState.Downloading.Part.CARDS) R.string.settings_downloading_cards
                else R.string.settings_downloading_rulings
                Text(stringResource(label, amount), style = small, color = colors.onSurfaceVariant)
            }
            CardUpdateState.Importing -> {
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = colors.primary)
                Text(stringResource(R.string.settings_importing), style = small, color = colors.onSurfaceVariant)
            }
            is CardUpdateState.UpToDate ->
                Text(stringResource(R.string.settings_up_to_date), style = small, color = colors.primary)
            is CardUpdateState.Updated ->
                Text(stringResource(R.string.settings_updated, NumberFormat.getIntegerInstance().format(state.cards),
                    formatDate(state.oracleUpdatedAt)), style = small, color = colors.primary)
            is CardUpdateState.Failed -> {
                Text(stringResource(R.string.settings_failed), style = small, color = colors.error)
                Text(state.reason, style = small, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

// ---------------------------------------------------------------- about

@Composable
private fun AboutSection(onOpenLicenses: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    var noEmailApp by rememberSaveable { mutableStateOf(false) }
    SettingsSection(stringResource(R.string.settings_about)) {
        SettingsPanel {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.primary.copy(alpha = 0.1f))
                        .border(1.dp, colors.primary.softened(0.2f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_launcher_foreground), null, tint = colors.primary, modifier = Modifier.size(56.dp))
                }
                Spacer(Modifier.width(16.dp))
                TitleAndSubtitle(stringResource(R.string.app_name), stringResource(R.string.settings_version, version))
            }
            PanelDivider()
            PanelRow {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.settings_credits), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text(stringResource(R.string.settings_credits_text), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    Text(stringResource(R.string.settings_scryfall_credit), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            PanelDivider()
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenLicenses).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.settings_licenses), style = MaterialTheme.typography.titleMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
                Icon(painterResource(R.drawable.ic_chevron_right), null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            PanelDivider()
            OpensElsewhereRow(stringResource(R.string.settings_feedback)) {
                if (!sendFeedback(context)) noEmailApp = true
            }
            PanelDivider()
            // Always the Play page: the in-app review card can't sit behind a button (Play may
            // not show it, and the button would look broken).
            OpensElsewhereRow(stringResource(R.string.settings_rate)) {
                openPlayListing(context)
            }
        }
        if (noEmailApp) NoEmailAppDialog(onDismiss = { noEmailApp = false })
        // Wording required by the Wizards of the Coast Fan Content Policy. Kept legible on purpose:
        // no alpha (the Figma's #4D4637 on the old navy was ~2:1, and a 0.7 alpha undid the fix).
        Text(
            stringResource(R.string.settings_fan_content),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 8.dp, end = 8.dp),
        )
    }
}

// ---------------------------------------------------------------- building blocks

/** A section: its Label (like every group label in the app), then its content 16 dp apart. */
@Composable
internal fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label(title, Modifier.padding(start = 4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { content() }
    }
}

/** The settings panels are the app's Panel, on surfaceContainer. */
@Composable
internal fun SettingsPanel(content: @Composable () -> Unit) {
    Panel(color = MaterialTheme.colorScheme.surfaceContainer) { content() }
}

@Composable
private fun PanelRow(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(16.dp)) { content() }
}

@Composable
internal fun PanelDivider() = ListDivider()

@Composable
internal fun TitleAndSubtitle(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------------------------------------------------------- formatting

private fun formatDate(scryfallTimestamp: String): String =
    CardText.date(scryfallTimestamp)?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)) ?: scryfallTimestamp

private fun formatInstant(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))

private fun mb(bytes: Long): String = String.format(Locale.getDefault(), "%.1f", bytes / 1_000_000.0)

/** The app's page in the Play Store app, or on the web if there's no Play Store. */
/** A row that leaves the app: its title and the ↗ sign, which already says where the tap goes. */
@Composable
internal fun OpensElsewhereRow(title: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
    }
}

/** No email app on the phone: the address, to write from somewhere else. */
@Composable
private fun NoEmailAppDialog(onDismiss: () -> Unit) {
    val copy = rememberCopyText()
    val label = stringResource(R.string.settings_feedback_address)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_feedback_no_app)) },
        text = { Text(stringResource(R.string.settings_feedback_no_app_text, FEEDBACK_EMAIL)) },
        confirmButton = {
            TextButton(onClick = { copy(label, FEEDBACK_EMAIL); onDismiss() }) { Text(stringResource(R.string.settings_feedback_copy)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_feedback_close)) } },
    )
}

private fun openPlayListing(context: Context) {
    val id = context.packageName
    val market = Intent(Intent.ACTION_VIEW, "market://details?id=$id".toUri())
    val web = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$id".toUri())
    try { context.startActivity(market) } catch (_: ActivityNotFoundException) { runCatching { context.startActivity(web) } }
}