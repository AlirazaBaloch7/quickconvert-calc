package com.quickconvert.calc.ui.calculators

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quickconvert.calc.QuickConvertApp
import com.quickconvert.calc.ads.AdConfigRepository
import com.quickconvert.calc.ads.NativeAdProvider
import com.quickconvert.calc.ads.NativeAdState
import com.quickconvert.calc.data.history.HistoryEntry
import com.quickconvert.calc.data.history.HistoryKind
import com.quickconvert.calc.data.history.HistoryReloadBus
import com.quickconvert.calc.data.history.HistoryRepository
import com.quickconvert.calc.domain.calculators.Calculators
import com.quickconvert.calc.util.NumberFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiscountState(
    val price: String = "",
    val percentOff: String = "",
    val tax: String = "",
    val finalPrice: String = "—",
    val savings: String = "—",
    val taxAmount: String = "—",
    val valid: Boolean = false,
)

data class TipState(
    val bill: String = "",
    val tipPercent: String = "15",
    val people: String = "2",
    val tipAmount: String = "—",
    val total: String = "—",
    val perPerson: String = "—",
    val valid: Boolean = false,
)

data class PercentState(
    val percent: String = "",
    val of: String = "",
    val percentOfResult: String = "—",
    val percentOfValid: Boolean = false,
    val oldValue: String = "",
    val newValue: String = "",
    val changeResult: String = "—",
    val changeValid: Boolean = false,
)

data class CalculatorsUiState(
    val discount: DiscountState = DiscountState(),
    val tip: TipState = TipState(),
    val percent: PercentState = PercentState(),
)

enum class DiscountField { PRICE, OFF, TAX }
enum class TipField { BILL, TIP, PEOPLE }
enum class PercentField { PERCENT, OF, OLD, NEW }

class CalculatorsViewModel(
    private val historyRepository: HistoryRepository,
    private val reloadBus: HistoryReloadBus,
    adConfigRepository: AdConfigRepository,
    private val nativeAdProvider: NativeAdProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorsUiState())
    val uiState: StateFlow<CalculatorsUiState> = _uiState.asStateFlow()

    /** Native ad state for the slot between calculator sections (preloaded outside composition). */
    val nativeAdState: StateFlow<NativeAdState> = combine(
        adConfigRepository.flags, nativeAdProvider.state
    ) { flags, state -> if (flags.nativeActive) state else NativeAdState.Disabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NativeAdState.Disabled)

    init {
        nativeAdProvider.preload()
        viewModelScope.launch {
            reloadBus.pending.collect {
                reloadBus.consume(CALC_KINDS)?.let(::applyHistory)
            }
        }
    }

    fun onDiscountChanged(field: DiscountField, raw: String) {
        val clean = NumberFormatter.sanitizeDecimal(raw)
        _uiState.update { s ->
            val d = when (field) {
                DiscountField.PRICE -> s.discount.copy(price = clean)
                DiscountField.OFF -> s.discount.copy(percentOff = clean)
                DiscountField.TAX -> s.discount.copy(tax = clean)
            }
            s.copy(discount = computeDiscount(d))
        }
    }

    fun onTipChanged(field: TipField, raw: String) {
        _uiState.update { s ->
            val t = when (field) {
                TipField.BILL -> s.tip.copy(bill = NumberFormatter.sanitizeDecimal(raw))
                TipField.TIP -> s.tip.copy(tipPercent = NumberFormatter.sanitizeDecimal(raw))
                TipField.PEOPLE -> s.tip.copy(people = NumberFormatter.sanitizeInteger(raw, maxLength = 3))
            }
            s.copy(tip = computeTip(t))
        }
    }

    fun onPercentChanged(field: PercentField, raw: String) {
        val clean = NumberFormatter.sanitizeDecimal(raw, allowNegative = true)
        _uiState.update { s ->
            val p = when (field) {
                PercentField.PERCENT -> s.percent.copy(percent = clean)
                PercentField.OF -> s.percent.copy(of = clean)
                PercentField.OLD -> s.percent.copy(oldValue = clean)
                PercentField.NEW -> s.percent.copy(newValue = clean)
            }
            s.copy(percent = computePercent(p))
        }
    }

    fun saveDiscount(): Boolean {
        val d = _uiState.value.discount
        if (!d.valid) return false
        save(
            HistoryKind.DISCOUNT, "Discount",
            "${d.price} − ${d.percentOff}% + ${d.tax.ifEmpty { "0" }}% tax = ${d.finalPrice} (save ${d.savings})",
            mapOf("price" to d.price, "off" to d.percentOff, "tax" to d.tax)
        )
        return true
    }

    fun saveTip(): Boolean {
        val t = _uiState.value.tip
        if (!t.valid) return false
        save(
            HistoryKind.TIP, "Tip & Split",
            "${t.bill} + ${t.tipPercent}% tip ÷ ${t.people} = ${t.perPerson} each",
            mapOf("bill" to t.bill, "tip" to t.tipPercent, "people" to t.people)
        )
        return true
    }

    fun savePercentOf(): Boolean {
        val p = _uiState.value.percent
        if (!p.percentOfValid) return false
        save(
            HistoryKind.PERCENT_OF, "Percentage",
            "${p.percent}% of ${p.of} = ${p.percentOfResult}",
            mapOf("percent" to p.percent, "of" to p.of)
        )
        return true
    }

    fun savePercentChange(): Boolean {
        val p = _uiState.value.percent
        if (!p.changeValid) return false
        save(
            HistoryKind.PERCENT_CHANGE, "% Change",
            "${p.oldValue} → ${p.newValue} = ${p.changeResult}",
            mapOf("old" to p.oldValue, "new" to p.newValue)
        )
        return true
    }

    private fun save(kind: HistoryKind, title: String, summary: String, inputs: Map<String, String>) {
        val entry = HistoryEntry(
            id = historyRepository.newId(),
            timestamp = System.currentTimeMillis(),
            kind = kind,
            title = title,
            summary = summary,
            inputs = inputs
        )
        viewModelScope.launch { historyRepository.add(entry) }
    }

    private fun applyHistory(entry: HistoryEntry) {
        val i = entry.inputs
        _uiState.update { s ->
            when (entry.kind) {
                HistoryKind.DISCOUNT -> s.copy(
                    discount = computeDiscount(
                        DiscountState(price = i["price"].orEmpty(), percentOff = i["off"].orEmpty(), tax = i["tax"].orEmpty())
                    )
                )
                HistoryKind.TIP -> s.copy(
                    tip = computeTip(
                        TipState(bill = i["bill"].orEmpty(), tipPercent = i["tip"].orEmpty(), people = i["people"].orEmpty())
                    )
                )
                HistoryKind.PERCENT_OF -> s.copy(
                    percent = computePercent(s.percent.copy(percent = i["percent"].orEmpty(), of = i["of"].orEmpty()))
                )
                HistoryKind.PERCENT_CHANGE -> s.copy(
                    percent = computePercent(s.percent.copy(oldValue = i["old"].orEmpty(), newValue = i["new"].orEmpty()))
                )
                HistoryKind.CONVERSION -> s
            }
        }
    }

    private fun computeDiscount(d: DiscountState): DiscountState {
        val price = NumberFormatter.parse(d.price)
        val off = NumberFormatter.parse(d.percentOff)
        if (price == null || off == null) {
            return d.copy(finalPrice = "—", savings = "—", taxAmount = "—", valid = false)
        }
        val tax = NumberFormatter.parse(d.tax) ?: 0.0
        val r = Calculators.discount(price, off, tax)
        return d.copy(
            finalPrice = NumberFormatter.money(r.finalPrice),
            savings = NumberFormatter.money(r.savings),
            taxAmount = NumberFormatter.money(r.taxAmount),
            valid = true
        )
    }

    private fun computeTip(t: TipState): TipState {
        val bill = NumberFormatter.parse(t.bill)
        val tip = NumberFormatter.parse(t.tipPercent)
        val people = t.people.toIntOrNull()
        if (bill == null || tip == null || people == null || people < 1) {
            return t.copy(tipAmount = "—", total = "—", perPerson = "—", valid = false)
        }
        val r = Calculators.tip(bill, tip, people)
        return t.copy(
            tipAmount = NumberFormatter.money(r.tipAmount),
            total = NumberFormatter.money(r.total),
            perPerson = NumberFormatter.money(r.perPerson),
            valid = true
        )
    }

    private fun computePercent(p: PercentState): PercentState {
        val x = NumberFormatter.parse(p.percent)
        val y = NumberFormatter.parse(p.of)
        val ofValid = x != null && y != null
        val ofResult = if (ofValid) NumberFormatter.format(Calculators.percentOf(x!!, y!!)) else "—"

        val old = NumberFormatter.parse(p.oldValue)
        val new = NumberFormatter.parse(p.newValue)
        val change = if (old != null && new != null) Calculators.percentChange(old, new) else null
        val changeText = when {
            change == null -> "—"
            change > 0 -> "+" + NumberFormatter.percent(change)
            else -> NumberFormatter.percent(change)
        }
        return p.copy(
            percentOfResult = ofResult,
            percentOfValid = ofValid,
            changeResult = changeText,
            changeValid = change != null
        )
    }

    companion object {
        private val CALC_KINDS = setOf(
            HistoryKind.DISCOUNT, HistoryKind.TIP, HistoryKind.PERCENT_OF, HistoryKind.PERCENT_CHANGE
        )

        val Factory = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as QuickConvertApp).container
                CalculatorsViewModel(c.historyRepository, c.reloadBus, c.adConfigRepository, c.nativeAdProvider)
            }
        }
    }
}
