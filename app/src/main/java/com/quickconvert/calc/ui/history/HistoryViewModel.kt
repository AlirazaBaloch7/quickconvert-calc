package com.quickconvert.calc.ui.history

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quickconvert.calc.QuickConvertApp
import com.quickconvert.calc.ads.AdConfig
import com.quickconvert.calc.ads.AdConfigRepository
import com.quickconvert.calc.ads.NativeAdProvider
import com.quickconvert.calc.ads.NativeAdState
import com.quickconvert.calc.data.history.HistoryEntry
import com.quickconvert.calc.data.history.HistoryKind
import com.quickconvert.calc.data.history.HistoryReloadBus
import com.quickconvert.calc.data.history.HistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** List rows are built in the ViewModel so composition does no list work while scrolling. */
@Immutable
sealed interface HistoryListItem {
    val key: String
    val contentType: String

    data class Row(val entry: HistoryEntry, val timeLabel: String) : HistoryListItem {
        override val key: String get() = "h_${entry.id}"
        override val contentType: String get() = "history_row"
    }

    data class NativeAd(val slotIndex: Int) : HistoryListItem {
        override val key: String get() = "native_ad_$slotIndex"
        override val contentType: String get() = "native_ad"
    }
}

data class HistoryUiState(
    val items: List<HistoryListItem> = emptyList(),
    val nativeAdState: NativeAdState = NativeAdState.Disabled,
    val isEmpty: Boolean = true,
)

class HistoryViewModel(
    private val historyRepository: HistoryRepository,
    private val reloadBus: HistoryReloadBus,
    adConfigRepository: AdConfigRepository,
    nativeAdProvider: NativeAdProvider,
) : ViewModel() {

    private val dateFormat: DateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)

    val uiState: StateFlow<HistoryUiState> = combine(
        historyRepository.entries,
        adConfigRepository.flags,
        nativeAdProvider.state,
    ) { entries, flags, adState ->
        val showAds = flags.nativeActive && adState !is NativeAdState.Failed && adState !is NativeAdState.Disabled
        val items = ArrayList<HistoryListItem>(entries.size + 4)
        var slot = 0
        entries.forEachIndexed { index, entry ->
            items += HistoryListItem.Row(entry, dateFormat.format(Date(entry.timestamp)))
            if (showAds && (index + 1) % AdConfig.NATIVE_HISTORY_INTERVAL == 0 && index != entries.lastIndex) {
                items += HistoryListItem.NativeAd(slot++)
            }
        }
        HistoryUiState(items = items, nativeAdState = if (showAds) adState else NativeAdState.Disabled, isEmpty = entries.isEmpty())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    init {
        nativeAdProvider.preload()
    }

    fun delete(id: Long) {
        viewModelScope.launch { historyRepository.delete(id) }
    }

    fun clearAll() {
        viewModelScope.launch { historyRepository.clear() }
    }

    /** Hands the entry to the right screen; returns which tab should open. */
    fun reload(entry: HistoryEntry): HistoryKind {
        reloadBus.request(entry)
        return entry.kind
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as QuickConvertApp).container
                HistoryViewModel(c.historyRepository, c.reloadBus, c.adConfigRepository, c.nativeAdProvider)
            }
        }
    }
}
