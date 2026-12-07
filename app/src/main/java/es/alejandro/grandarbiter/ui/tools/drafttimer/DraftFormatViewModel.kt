package es.alejandro.grandarbiter.ui.tools.drafttimer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.alejandro.grandarbiter.data.draft.DraftTicker
import es.alejandro.grandarbiter.domain.draft.DraftRunState
import es.alejandro.grandarbiter.domain.draft.DraftSessionStore
import es.alejandro.grandarbiter.domain.draft.DraftSnapshot
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * The format picker. If a draft is still in progress when the judge comes back, the screen asks
 * first: resume it or discard it (instead of jumping straight to it, which looked like a bug).
 */
class DraftFormatViewModel(
    ticker: DraftTicker,
    private val store: DraftSessionStore,
) : ViewModel() {

    /**
     * The draft in progress, ticking like the draft screen (the dialog's "Pack 2 · Pick 5 · 0:12 left"
     * counts down, and moves on when a step ends); null if none.
     */
    val activeDraft: StateFlow<DraftSnapshot?> = ticker.state
        .map { (it as? DraftRunState.Active)?.snapshot }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun discard() = store.save(null)
}
