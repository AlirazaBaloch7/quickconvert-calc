package com.quickconvert.calc.ui.converter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quickconvert.calc.QuickConvertApp
import com.quickconvert.calc.data.history.HistoryEntry
import com.quickconvert.calc.data.history.HistoryKind
import com.quickconvert.calc.data.history.HistoryReloadBus
import com.quickconvert.calc.data.history.HistoryRepository
import com.quickconvert.calc.domain.converter.ConverterEngine
import com.quickconvert.calc.domain.converter.UnitCatalog
import com.quickconvert.calc.domain.converter.UnitCategory
import com.quickconvert.calc.domain.converter.UnitDef
import com.quickconvert.calc.util.NumberFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConverterUiState(
    val categories: List<UnitCategory> = UnitCatalog.categories,
    val category: UnitCategory = UnitCatalog.length,
    val fromUnit: UnitDef = UnitCatalog.length.units[UnitCatalog.length.defaultFrom],
    val toUnit: UnitDef = UnitCatalog.length.units[UnitCatalog.length.defaultTo],
    val input: String = "1",
    val result: String = "",
) {
    val hasResult: Boolean get() = result.isNotEmpty() && result != "—"
}

class ConverterViewModel(
    private val historyRepository: HistoryRepository,
    private val reloadBus: HistoryReloadBus,
) : ViewModel() {

    private val _uiState = MutableStateFlow(recompute(ConverterUiState()))
    val uiState: StateFlow<ConverterUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            reloadBus.pending.collect {
                reloadBus.consume(setOf(HistoryKind.CONVERSION))?.let(::applyHistory)
            }
        }
    }

    fun onCategorySelected(category: UnitCategory) {
        if (category == _uiState.value.category) return
        _uiState.update {
            recompute(
                it.copy(
                    category = category,
                    fromUnit = category.units[category.defaultFrom],
                    toUnit = category.units[category.defaultTo],
                    input = if (!category.allowsNegative) it.input.removePrefix("-") else it.input
                )
            )
        }
    }

    fun onInputChanged(raw: String) {
        val clean = NumberFormatter.sanitizeDecimal(raw, allowNegative = _uiState.value.category.allowsNegative)
        _uiState.update { recompute(it.copy(input = clean)) }
    }

    fun onFromSelected(unit: UnitDef) = _uiState.update { recompute(it.copy(fromUnit = unit)) }

    fun onToSelected(unit: UnitDef) = _uiState.update { recompute(it.copy(toUnit = unit)) }

    fun onSwap() = _uiState.update {
        val swappedInput = if (it.hasResult) it.result.replace(",", "") else it.input
        recompute(it.copy(fromUnit = it.toUnit, toUnit = it.fromUnit, input = swappedInput))
    }

    /** Returns false when there is nothing valid to save. */
    fun saveToHistory(): Boolean {
        val s = _uiState.value
        if (!s.hasResult) return false
        val entry = HistoryEntry(
            id = historyRepository.newId(),
            timestamp = System.currentTimeMillis(),
            kind = HistoryKind.CONVERSION,
            title = s.category.name,
            summary = "${s.input} ${s.fromUnit.symbol} = ${s.result} ${s.toUnit.symbol}",
            inputs = mapOf(
                KEY_CATEGORY to s.category.id,
                KEY_FROM to s.fromUnit.id,
                KEY_TO to s.toUnit.id,
                KEY_INPUT to s.input,
            )
        )
        viewModelScope.launch { historyRepository.add(entry) }
        return true
    }

    fun resultText(): String = _uiState.value.let { "${it.result} ${it.toUnit.symbol}" }

    private fun applyHistory(entry: HistoryEntry) {
        val category = entry.inputs[KEY_CATEGORY]?.let(UnitCatalog::category) ?: return
        val from = entry.inputs[KEY_FROM]?.let(category::unit) ?: return
        val to = entry.inputs[KEY_TO]?.let(category::unit) ?: return
        val input = entry.inputs[KEY_INPUT].orEmpty()
        _uiState.update { recompute(it.copy(category = category, fromUnit = from, toUnit = to, input = input)) }
    }

    private fun recompute(state: ConverterUiState): ConverterUiState {
        val value = NumberFormatter.parse(state.input)
            ?: return state.copy(result = "")
        val converted = ConverterEngine.convert(value, state.fromUnit, state.toUnit)
        return state.copy(result = NumberFormatter.format(converted))
    }

    companion object {
        private const val KEY_CATEGORY = "category"
        private const val KEY_FROM = "from"
        private const val KEY_TO = "to"
        private const val KEY_INPUT = "input"

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as QuickConvertApp
                ConverterViewModel(app.container.historyRepository, app.container.reloadBus)
            }
        }
    }
}
