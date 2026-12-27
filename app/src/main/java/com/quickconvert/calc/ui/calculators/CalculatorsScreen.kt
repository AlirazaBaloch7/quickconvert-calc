package com.quickconvert.calc.ui.calculators

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quickconvert.calc.R
import com.quickconvert.calc.ads.NativeAdState
import com.quickconvert.calc.ads.ui.NativeAdSlot
import com.quickconvert.calc.ui.components.NumberField
import com.quickconvert.calc.ui.components.ResultRow
import com.quickconvert.calc.ui.components.ScreenHeader

@Composable
fun CalculatorsRoute(
    showMessage: (String) -> Unit,
    onActionCompleted: () -> Unit,
    viewModel: CalculatorsViewModel = viewModel(factory = CalculatorsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val adState by viewModel.nativeAdState.collectAsStateWithLifecycle()
    val savedMsg = stringResource(R.string.saved_to_history)
    val onSaved: (Boolean) -> Unit = { ok ->
        if (ok) {
            showMessage(savedMsg)
            onActionCompleted()
        }
    }
    CalculatorsScreen(
        state = state,
        nativeAdState = adState,
        onDiscountChanged = viewModel::onDiscountChanged,
        onTipChanged = viewModel::onTipChanged,
        onPercentChanged = viewModel::onPercentChanged,
        onSaveDiscount = { onSaved(viewModel.saveDiscount()) },
        onSaveTip = { onSaved(viewModel.saveTip()) },
        onSavePercentOf = { onSaved(viewModel.savePercentOf()) },
        onSavePercentChange = { onSaved(viewModel.savePercentChange()) },
    )
}

@Composable
fun CalculatorsScreen(
    state: CalculatorsUiState,
    nativeAdState: NativeAdState,
    onDiscountChanged: (DiscountField, String) -> Unit,
    onTipChanged: (TipField, String) -> Unit,
    onPercentChanged: (PercentField, String) -> Unit,
    onSaveDiscount: () -> Unit,
    onSaveTip: () -> Unit,
    onSavePercentOf: () -> Unit,
    onSavePercentChange: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header", contentType = "header") {
            ScreenHeader(stringResource(R.string.nav_calculators))
        }
        item(key = "discount", contentType = "calculator") {
            DiscountCard(state.discount, onDiscountChanged, onSaveDiscount)
        }
        item(key = "tip", contentType = "calculator") {
            TipCard(state.tip, onTipChanged, onSaveTip)
        }
        if (nativeAdState !is NativeAdState.Disabled && nativeAdState !is NativeAdState.Failed) {
            item(key = "native_calc", contentType = "native_ad") {
                NativeAdSlot(nativeAdState, slotIndex = 0, modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
        item(key = "percent", contentType = "calculator") {
            PercentCard(state.percent, onPercentChanged, onSavePercentOf, onSavePercentChange)
        }
    }
}

@Composable
private fun CalcCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun SaveButton(enabled: Boolean, onClick: () -> Unit, label: String = "Save to history") {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        FilledTonalButton(onClick = onClick, enabled = enabled) { Text(label) }
    }
}

@Composable
private fun DiscountCard(s: DiscountState, onChange: (DiscountField, String) -> Unit, onSave: () -> Unit) {
    CalcCard("Discount Calculator") {
        NumberField("Original price", s.price, { onChange(DiscountField.PRICE, it) })
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField("Discount", s.percentOff, { onChange(DiscountField.OFF, it) }, Modifier.weight(1f), suffix = "%")
            NumberField("Tax", s.tax, { onChange(DiscountField.TAX, it) }, Modifier.weight(1f), suffix = "%", imeAction = ImeAction.Done)
        }
        HorizontalDivider()
        ResultRow("You save", s.savings)
        ResultRow("Tax", s.taxAmount)
        ResultRow("Final price", s.finalPrice, emphasized = true)
        SaveButton(s.valid, onSave)
    }
}

@Composable
private fun TipCard(s: TipState, onChange: (TipField, String) -> Unit, onSave: () -> Unit) {
    CalcCard("Tip & Bill Splitter") {
        NumberField("Bill amount", s.bill, { onChange(TipField.BILL, it) })
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField("Tip", s.tipPercent, { onChange(TipField.TIP, it) }, Modifier.weight(1f), suffix = "%")
            NumberField("People", s.people, { onChange(TipField.PEOPLE, it) }, Modifier.weight(1f), integerOnly = true, imeAction = ImeAction.Done)
        }
        HorizontalDivider()
        ResultRow("Tip", s.tipAmount)
        ResultRow("Total", s.total)
        ResultRow("Per person", s.perPerson, emphasized = true)
        SaveButton(s.valid, onSave)
    }
}

@Composable
private fun PercentCard(
    s: PercentState,
    onChange: (PercentField, String) -> Unit,
    onSaveOf: () -> Unit,
    onSaveChange: () -> Unit,
) {
    CalcCard("Percentage Calculator") {
        Text("X% of Y", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField("X", s.percent, { onChange(PercentField.PERCENT, it) }, Modifier.weight(1f), suffix = "%")
            NumberField("Y", s.of, { onChange(PercentField.OF, it) }, Modifier.weight(1f))
        }
        ResultRow("Result", s.percentOfResult, emphasized = true)
        SaveButton(s.percentOfValid, onSaveOf)

        HorizontalDivider()

        Text("% change", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField("From", s.oldValue, { onChange(PercentField.OLD, it) }, Modifier.weight(1f))
            NumberField("To", s.newValue, { onChange(PercentField.NEW, it) }, Modifier.weight(1f), imeAction = ImeAction.Done)
        }
        ResultRow("Change", s.changeResult, emphasized = true)
        SaveButton(s.changeValid, onSaveChange)
    }
}
