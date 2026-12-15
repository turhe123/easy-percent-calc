package io.github.turhe123.easypercentcalc

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun AppContent(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember(context) { Store(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var mode by rememberSaveable { mutableStateOf(Mode.PercentOf) }
    var first by rememberSaveable { mutableStateOf("") }
    var second by rememberSaveable { mutableStateOf("") }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var history by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var loaded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!loaded) {
            mode = store.loadMode()
            history = store.loadHistory()
            loaded = true
        }
    }
    BackHandler(enabled = showHistory) { showHistory = false }

    Column(
        modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showHistory) {
            HistoryScreen(
                history = history,
                onBack = { showHistory = false },
                onClear = {
                    history = emptyList()
                    scope.launch { store.saveHistory(history) }
                },
            )
        } else {
            CalculatorScreen(
                mode = mode,
                first = first,
                second = second,
                onMode = {
                    mode = it
                    first = ""
                    second = ""
                    scope.launch { store.saveMode(it) }
                },
                onFirst = { first = Logic.filterInput(it) },
                onSecond = { second = Logic.filterInput(it) },
                onSave = { entry ->
                    history = Logic.addToHistory(history, entry)
                    scope.launch { store.saveHistory(history) }
                    Toast.makeText(context, "Saved to history", Toast.LENGTH_SHORT).show()
                },
                onCopy = { text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Result", text))
                    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                },
                onHistory = { showHistory = true },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalculatorScreen(
    mode: Mode,
    first: String,
    second: String,
    onMode: (Mode) -> Unit,
    onFirst: (String) -> Unit,
    onSecond: (String) -> Unit,
    onSave: (String) -> Unit,
    onCopy: (String) -> Unit,
    onHistory: () -> Unit,
) {
    val result = Logic.calculate(mode, first, second)
    Text(
        "Pick a question, type two numbers and the answer appears as you type.",
        style = MaterialTheme.typography.bodyMedium,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Mode.entries.forEach { m ->
            FilterChip(
                selected = m == mode,
                onClick = { onMode(m) },
                label = { Text(m.chip) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        NumberField(mode.firstLabel, first, onFirst, Modifier.weight(1f))
        NumberField(mode.secondLabel, second, onSecond, Modifier.weight(1f))
    }
    val line = when (result) {
        CalcResult.Empty -> Logic.PLACEHOLDER
        is CalcResult.Error -> result.message
        is CalcResult.Value -> result.text
    }
    Text(
        line,
        style = MaterialTheme.typography.headlineMedium,
        color = if (result is CalcResult.Error) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    )
    val value = (result as? CalcResult.Value)?.text
    Button(
        onClick = { value?.let(onSave) },
        enabled = value != null,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) { Text("Save to history") }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = { value?.let(onCopy) },
            enabled = value != null,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) { Text("Copy result") }
        OutlinedButton(
            onClick = onHistory,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) { Text("History") }
    }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun HistoryScreen(history: List<String>, onBack: () -> Unit, onClear: () -> Unit) {
    Text("History", style = MaterialTheme.typography.titleLarge)
    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
        Text("Back to calculator")
    }
    if (history.isEmpty()) {
        Text("No saved calculations yet", style = MaterialTheme.typography.bodyLarge)
    } else {
        history.forEach {
            Text(it, style = MaterialTheme.typography.titleMedium)
            HorizontalDivider()
        }
        OutlinedButton(onClick = onClear, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Clear history")
        }
    }
}
