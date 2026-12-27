package com.quickconvert.calc.ui.converter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quickconvert.calc.R
import com.quickconvert.calc.domain.converter.UnitCategory
import com.quickconvert.calc.domain.converter.UnitDef
import com.quickconvert.calc.ui.components.NumberField
import com.quickconvert.calc.ui.components.Picker
import com.quickconvert.calc.ui.components.ScreenHeader

@Composable
fun ConverterRoute(
    showMessage: (String) -> Unit,
    onActionCompleted: () -> Unit,
    viewModel: ConverterViewModel = viewModel(factory = ConverterViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val copiedMsg = stringResource(R.string.copied)
    val savedMsg = stringResource(R.string.saved_to_history)

    ConverterScreen(
        state = state,
        onCategorySelected = viewModel::onCategorySelected,
        onInputChanged = viewModel::onInputChanged,
        onFromSelected = viewModel::onFromSelected,
        onToSelected = viewModel::onToSelected,
        onSwap = viewModel::onSwap,
        onCopy = {
            if (state.hasResult) {
                clipboard.setText(AnnotatedString(viewModel.resultText()))
                showMessage(copiedMsg)
            }
        },
        onSave = {
            if (viewModel.saveToHistory()) {
                showMessage(savedMsg)
                onActionCompleted()
            }
        }
    )
}

@Composable
fun ConverterScreen(
    state: ConverterUiState,
    onCategorySelected: (UnitCategory) -> Unit,
    onInputChanged: (String) -> Unit,
    onFromSelected: (UnitDef) -> Unit,
    onToSelected: (UnitDef) -> Unit,
    onSwap: () -> Unit,
    onCopy: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(stringResource(R.string.nav_converter))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = state.categories,
                key = { it.id },
                contentType = { "category" }
            ) { category ->
                FilterChip(
                    selected = category == state.category,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category.name) }
                )
            }
        }

        Spacer(Modifier.size(12.dp))

        Card(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(
                    label = "Value",
                    value = state.input,
                    onValueChange = onInputChanged,
                    suffix = state.fromUnit.symbol
                )
                Picker(
                    label = "From",
                    options = state.category.units,
                    selected = state.fromUnit,
                    optionLabel = { "${it.name} (${it.symbol})" },
                    onSelected = onFromSelected,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
            FilledTonalIconButton(onClick = onSwap) {
                Icon(Icons.Filled.SwapVert, contentDescription = "Swap units")
            }
        }

        Card(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Result", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = if (state.result.isEmpty()) "—" else "${state.result} ${state.toUnit.symbol}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Picker(
                    label = "To",
                    options = state.category.units,
                    selected = state.toUnit,
                    optionLabel = { "${it.name} (${it.symbol})" },
                    onSelected = onToSelected,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Row(
            Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onCopy, enabled = state.hasResult, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copy")
            }
            Button(onClick = onSave, enabled = state.hasResult, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save")
            }
        }
    }
}
