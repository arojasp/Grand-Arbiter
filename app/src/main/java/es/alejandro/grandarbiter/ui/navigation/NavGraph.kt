package es.alejandro.grandarbiter.ui.navigation

import android.net.Uri

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import org.koin.compose.koinInject
import es.alejandro.grandarbiter.ui.settings.DraftTimerSettingsScreen
import es.alejandro.grandarbiter.ui.settings.OpenSourceLicensesScreen
import es.alejandro.grandarbiter.ui.tools.drafttimer.DraftTimerNews
import es.alejandro.grandarbiter.ui.cardsearch.AdvancedSearchScreen
import es.alejandro.grandarbiter.ui.cardsearch.AdvancedSearchViewModel
import es.alejandro.grandarbiter.ui.cardsearch.CardDetailScreen
import es.alejandro.grandarbiter.ui.cardsearch.CardSearchScreen
import es.alejandro.grandarbiter.ui.home.HomeScreen
import es.alejandro.grandarbiter.ui.reader.ARG_ANCHOR
import es.alejandro.grandarbiter.ui.reader.ReaderContentsScreen
import es.alejandro.grandarbiter.ui.reader.ReaderPageScreen
import es.alejandro.grandarbiter.ui.reader.ReaderRoutes
import es.alejandro.grandarbiter.ui.settings.SettingsScreen
import es.alejandro.grandarbiter.ui.tools.banned.BannedListsScreen
import es.alejandro.grandarbiter.ui.tools.banned.CustomListEditScreen
import es.alejandro.grandarbiter.ui.tools.banned.CustomListRoutes
import es.alejandro.grandarbiter.ui.tools.deckcounter.DeckCounterScreen
import es.alejandro.grandarbiter.domain.draft.DraftFormat
import es.alejandro.grandarbiter.ui.tools.drafttimer.DraftFormatScreen
import es.alejandro.grandarbiter.ui.tools.drafttimer.DraftRunScreen
import es.alejandro.grandarbiter.ui.tools.drafttimer.DraftSetupScreen
import es.alejandro.grandarbiter.ui.tools.drafttimer.DraftSetupViewModel
import es.alejandro.grandarbiter.ui.tools.drafttimer.DraftTimesScreen
import es.alejandro.grandarbiter.ui.tools.drafttimer.DraftTimesViewModel
import es.alejandro.grandarbiter.ui.tools.announcement.HeadJudgeAnnouncementScreen
import es.alejandro.grandarbiter.ui.tools.quickrefs.QuickReferenceDetailScreen
import es.alejandro.grandarbiter.ui.tools.quickrefs.QuickReferenceEditScreen
import es.alejandro.grandarbiter.ui.tools.quickrefs.QuickReferenceRoutes
import es.alejandro.grandarbiter.ui.tools.quickrefs.QuickReferencesScreen
import es.alejandro.grandarbiter.ui.tools.quickrefs.ARG_REFERENCE
import es.alejandro.grandarbiter.ui.tools.quickrefs.ARG_REFERENCE_DOCUMENT
import es.alejandro.grandarbiter.ui.tools.ToolsScreen
import es.alejandro.grandarbiter.ui.reader.ARG_TERM
import es.alejandro.grandarbiter.ui.reader.GlossaryRoutes
import es.alejandro.grandarbiter.ui.reader.GlossaryScreen
import es.alejandro.grandarbiter.ui.tools.releasenotes.ReleaseNotesScreen
import es.alejandro.grandarbiter.ui.tools.releasenotes.ReleaseNoteViewerScreen
import es.alejandro.grandarbiter.ui.tools.releasenotes.ReleaseNoteSetScreen
import es.alejandro.grandarbiter.ui.tools.releasenotes.ReleaseNoteCardScreen
import es.alejandro.grandarbiter.ui.tools.releasenotes.ARG_SECTION
import es.alejandro.grandarbiter.ui.tools.releasenotes.ARG_CARD_INDEX
import es.alejandro.grandarbiter.ui.tools.releasenotes.ARG_SET_CODE
import es.alejandro.grandarbiter.ui.home.RELEASE_NOTES_ID
import es.alejandro.grandarbiter.ui.theme.Motion

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object DocumentReader : Screen("document_reader/{documentId}") {
        fun createRoute(documentId: String) = "document_reader/$documentId"
    }
    object CardSearch : Screen("card_search")
    object AdvancedSearch : Screen("card_search/advanced?${AdvancedSearchViewModel.ARG_QUERY}={${AdvancedSearchViewModel.ARG_QUERY}}") {
        fun createRoute(query: String) = "card_search/advanced?${AdvancedSearchViewModel.ARG_QUERY}=${Uri.encode(query)}"
    }
    object CardDetail : Screen("card_detail/{cardId}") {
        fun createRoute(cardId: String) = "card_detail/$cardId"
    }
    object Tools : Screen("tools")
    object DeckCounter : Screen("deck_counter")
    object DraftTimer : Screen("draft_timer")
    object DraftSetup : Screen("draft_timer/{${DraftSetupViewModel.ARG_FORMAT}}/setup") {
        fun createRoute(format: DraftFormat) = "draft_timer/${format.name}/setup"
    }
    object DraftTimes : Screen("draft_timer/{${DraftTimesViewModel.ARG_FORMAT}}/times?${DraftTimesViewModel.ARG_SIZES}={${DraftTimesViewModel.ARG_SIZES}}") {
        /** [sizes]: each pack's size in the setup ("15,14,14"): the lists the screen shows. */
        fun createRoute(format: DraftFormat, sizes: List<Int>) = "draft_timer/${format.name}/times?${DraftTimesViewModel.ARG_SIZES}=${sizes.joinToString(",")}"
    }
    object DraftRun : Screen("draft_timer/run")
    object DraftTimerSettings : Screen("settings/draft_timer")
    object Licenses : Screen("settings/licenses")
    object HeadJudgeAnnouncement : Screen("head_judge_announcement")
    object BannedLists : Screen("banned_lists")
    object ReleaseNotes : Screen("release_notes")
    object ReleaseNoteSet : Screen("release_notes/{$ARG_SET_CODE}") {
        fun createRoute(code: String) = "release_notes/${Uri.encode(code)}"
    }
    object ReleaseNoteCard : Screen("release_notes/{$ARG_SET_CODE}/card/{$ARG_SECTION}/{$ARG_CARD_INDEX}") {
        fun createRoute(code: String, section: Int, index: Int) = "release_notes/${Uri.encode(code)}/card/$section/$index"
    }
    object ReleaseNoteViewer : Screen("release_notes/{$ARG_SET_CODE}/original") {
        fun createRoute(code: String) = "release_notes/${Uri.encode(code)}/original"
    }
    object QuickReferences : Screen(QuickReferenceRoutes.LIST)
    object Settings : Screen("settings")
}

/**
 * Screens where the judge looks something up: a card, a rule page, the glossary, a Quick Reference,
 * a release-note card. Opening one counts for the review prompt; coming back from one is when
 * it may be asked (ui/main/review).
 */
val LOOKUP_ROUTES = setOf(
    Screen.CardDetail.route, ReaderRoutes.PAGE, GlossaryRoutes.GLOSSARY,
    QuickReferenceRoutes.DETAIL, Screen.ReleaseNoteCard.route,
)

/** Key under which the Advanced search form hands its query back to Card Search. */
private const val ADVANCED_RESULT = "advanced_search_query"

@Composable
fun AppNavGraph(
    navController: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        // A short cross-fade: Navigation's default (700 ms) made the app feel slow.
        enterTransition = { fadeIn(tween(Motion.FADE_MS)) },
        exitTransition = { fadeOut(tween(Motion.FADE_MS)) },
        popEnterTransition = { fadeIn(tween(Motion.FADE_MS)) },
        popExitTransition = { fadeOut(tween(Motion.FADE_MS)) },
    ) {

        composable(Screen.Home.route) { 
            HomeScreen(
                onNavigateToDocument = { documentId ->
                    navController.navigate(
                        if (documentId == RELEASE_NOTES_ID) Screen.ReleaseNotes.route
                        else Screen.DocumentReader.createRoute(documentId)
                    )
                },
                onOpenSettings = { navController.navigate(Screen.Settings.route) },
            ) 
        }
        composable(Screen.DocumentReader.route) {
            ReaderContentsScreen(
                onBack = { navController.popBackStack() },
                onOpenPage = { ref -> navController.navigate(ReaderRoutes.page(ref)) },
                onOpenGlossary = { term -> navController.navigate(GlossaryRoutes.glossary(term)) },
            )
        }
        composable(
            GlossaryRoutes.GLOSSARY,
            arguments = listOf(navArgument(ARG_TERM) { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) {
            GlossaryScreen(
                onBack = { navController.popBackStack() },
                onOpenPage = { ref -> navController.navigate(ReaderRoutes.page(ref)) },
            )
        }
        composable(
            route = ReaderRoutes.PAGE,
            arguments = listOf(navArgument(ARG_ANCHOR) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }),
        ) {
            ReaderPageScreen(
                onBack = { navController.popBackStack() },
                onOpenPage = { ref -> navController.navigate(ReaderRoutes.page(ref)) },
            )
        }
        composable(Screen.CardSearch.route) { entry ->
            // The query the Advanced search form hands back (null when there's none waiting).
            val fromForm by entry.savedStateHandle.getStateFlow<String?>(ADVANCED_RESULT, null).collectAsState()
            CardSearchScreen(
                onOpenCard = { oracleId -> navController.navigate(Screen.CardDetail.createRoute(oracleId)) },
                onOpenSettings = { navController.navigate(Screen.Settings.route) },
                onOpenAdvanced = { query -> navController.navigate(Screen.AdvancedSearch.createRoute(query)) },
                queryFromForm = fromForm,
                onQueryFromFormUsed = { entry.savedStateHandle[ADVANCED_RESULT] = null },
            )
        }
        composable(
            Screen.AdvancedSearch.route,
            arguments = listOf(navArgument(AdvancedSearchViewModel.ARG_QUERY) { type = NavType.StringType; defaultValue = "" }),
        ) {
            AdvancedSearchScreen(
                onBack = { navController.popBackStack() },
                onSearch = { query ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(ADVANCED_RESULT, query)
                    navController.popBackStack()
                },
            )
        }
        composable(Screen.CardDetail.route) {
            CardDetailScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Tools.route) {
            val news = koinInject<DraftTimerNews>()
            val draftTimerUpdated by news.show.collectAsState(initial = false)
            ToolsScreen(
                onOpen = { route -> navController.navigate(route) },
                onOpenSettings = { navController.navigate(Screen.Settings.route) },
                draftTimerUpdated = draftTimerUpdated,
            )
        }
        composable(Screen.DeckCounter.route) { DeckCounterScreen(onBack = { navController.popBackStack() }) }
        composable(Screen.DraftTimer.route) {
            val news = koinInject<DraftTimerNews>()
            LaunchedEffect(Unit) { news.markSeen() }
            // A draft in progress: the picker asks first (resume or discard).
            DraftFormatScreen(
                onBack = { navController.popBackStack() },
                onOpenFormat = { format -> navController.navigate(Screen.DraftSetup.createRoute(format)) },
                onResume = {
                    navController.navigate(Screen.DraftRun.route) { popUpTo(Screen.DraftTimer.route) { inclusive = true } }
                },
            )
        }
        composable(Screen.DraftSetup.route) {
            DraftSetupScreen(
                onBack = { navController.popBackStack() },
                onOpenTimes = { format, sizes -> navController.navigate(Screen.DraftTimes.createRoute(format, sizes)) },
                onOpenAlertsSettings = { navController.navigate(Screen.DraftTimerSettings.route) },
                onStarted = {
                    navController.navigate(Screen.DraftRun.route) { popUpTo(Screen.DraftTimer.route) { inclusive = true } }
                },
            )
        }
        composable(
            Screen.DraftTimes.route,
            arguments = listOf(navArgument(DraftTimesViewModel.ARG_SIZES) { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) {
            DraftTimesScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.DraftRun.route) {
            DraftRunScreen(
                onBack = { navController.popBackStack() },
                onNoDraft = {
                    navController.navigate(Screen.DraftTimer.route) { popUpTo(Screen.DraftRun.route) { inclusive = true } }
                },
            )
        }
        composable(Screen.HeadJudgeAnnouncement.route) {
            HeadJudgeAnnouncementScreen(
                onBack = { navController.popBackStack() },
                onOpenRules = { ref -> navController.navigate(ReaderRoutes.page(ref)) },
            )
        }
        composable(Screen.ReleaseNotes.route) {
            ReleaseNotesScreen(
                onBack = { navController.popBackStack() },
                onOpenSet = { set -> navController.navigate(Screen.ReleaseNoteSet.createRoute(set.code)) },
            )
        }
        composable(Screen.ReleaseNoteSet.route) {
            ReleaseNoteSetScreen(
                onBack = { navController.popBackStack() },
                onViewOriginal = { code -> navController.navigate(Screen.ReleaseNoteViewer.createRoute(code)) },
                onOpenCard = { code, section, index -> navController.navigate(Screen.ReleaseNoteCard.createRoute(code, section, index)) },
            )
        }
        composable(Screen.ReleaseNoteCard.route) { ReleaseNoteCardScreen(onBack = { navController.popBackStack() }) }
        composable(Screen.ReleaseNoteViewer.route) { ReleaseNoteViewerScreen(onBack = { navController.popBackStack() }) }
        composable(Screen.BannedLists.route) {
            BannedListsScreen(
                onBack = { navController.popBackStack() },
                onOpenCard = { oracleId -> navController.navigate(Screen.CardDetail.createRoute(oracleId)) },
                onNewList = { navController.navigate(CustomListRoutes.CREATE) },
                onEditList = { id -> navController.navigate(CustomListRoutes.edit(id)) },
            )
        }
        composable(
            CustomListRoutes.EDIT,
            arguments = listOf(navArgument(CustomListRoutes.ARG_ID) { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) {
            CustomListEditScreen(onClose = { navController.popBackStack() })
        }
        composable(Screen.QuickReferences.route) {
            QuickReferencesScreen(
                onBack = { navController.popBackStack() },
                onOpen = { id -> navController.navigate(QuickReferenceRoutes.detail(id)) },
                onCreate = { document -> navController.navigate(QuickReferenceRoutes.create(document)) },
            )
        }
        composable(
            QuickReferenceRoutes.DETAIL,
            arguments = listOf(navArgument(ARG_REFERENCE) { type = NavType.StringType }),
        ) {
            QuickReferenceDetailScreen(
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate(QuickReferenceRoutes.edit(id)) },
                onOpenPage = { ref -> navController.navigate(ReaderRoutes.page(ref)) },
            )
        }
        composable(
            QuickReferenceRoutes.EDIT,
            arguments = listOf(
                navArgument(ARG_REFERENCE) { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument(ARG_REFERENCE_DOCUMENT) { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) {
            QuickReferenceEditScreen(
                onClose = { navController.popBackStack() },
                onSaved = { id, created ->
                    if (created) {
                        // New reference: show it, and Back from there returns to the list.
                        navController.navigate(QuickReferenceRoutes.detail(id)) {
                            popUpTo(QuickReferenceRoutes.EDIT) { inclusive = true }
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
                // The detail behind the editor is gone too: back to the list.
                onDeleted = { navController.popBackStack(QuickReferenceRoutes.LIST, inclusive = false) },
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenDraftTimer = { navController.navigate(Screen.DraftTimerSettings.route) },
                onOpenLicenses = { navController.navigate(Screen.Licenses.route) },
            )
        }
        composable(Screen.Licenses.route) {
            OpenSourceLicensesScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.DraftTimerSettings.route) {
            DraftTimerSettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
