package com.farmledger.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.farmledger.app.data.CropCycleEntity
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.data.FieldEntity
import com.farmledger.app.data.HarvestEntity
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.FinanceCalculator
import com.farmledger.app.domain.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CropsScreen(
    repo: FarmRepository,
    strings: UiStrings,
    refreshKey: Int,
    onChanged: () -> Unit,
    onOpenWorkers: () -> Unit = {},
    onOpenInventory: () -> Unit = {}
) {
    val data = rememberAllData(repo, refreshKey)
    val scope = rememberCoroutineScope()
    var showFieldForm by remember { mutableStateOf(false) }
    var showCycleForm by remember { mutableStateOf(false) }
    var editingField by remember { mutableStateOf<FieldEntity?>(null) }
    var editingCycle by remember { mutableStateOf<CropCycleEntity?>(null) }
    var selectedCycleId by remember { mutableStateOf(0L) }
    var showHarvestForm by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var deleteField by remember { mutableStateOf<FieldEntity?>(null) }
    var deleteCycle by remember { mutableStateOf<CropCycleEntity?>(null) }
    var deleteHarvestId by remember { mutableStateOf(0L) }

    if (data == null) {
        Text(strings("no_activity"), modifier = Modifier.padding(16.dp)); return
    }
    val profile = data.profile
    val selectedCycle = data.cycles.firstOrNull { it.id == selectedCycleId }
    val cycleExpenses = if (selectedCycle != null) data.expenses.filter { it.cropCycleId == selectedCycle.id }.sumOf { it.amountMinor } else 0L
    val cycleIncome = if (selectedCycle != null) data.incomes.filter { it.cropCycleId == selectedCycle.id }.sumOf { it.totalMinor } else 0L
    val cycleHarvests = if (selectedCycle != null) data.harvests.filter { it.cycleId == selectedCycle.id } else emptyList()
    val harvestByUnit = cycleHarvests.groupBy { it.unit }.mapValues { (_, l) -> l.sumOf { it.quantity } }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Text(strings("farm_crops"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            ErrorBanner(error)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { editingField = null; showFieldForm = true; showCycleForm = false; showHarvestForm = false }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Add, contentDescription = null); Text(strings("add_field"))
                }
                Button(onClick = { editingCycle = null; showCycleForm = true; showFieldForm = false; showHarvestForm = false }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Add, contentDescription = null); Text(strings("crop_cycles"))
                }
            }
            OutlinedButton(onClick = { onOpenWorkers() }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Text(strings("workers") + " — " + strings("monthly_salary"))
            }
            OutlinedButton(onClick = { onOpenInventory() }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Text(strings("inventory") + " — " + strings("inv_qty_on_hand"))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Seeds, fertilizer, labour & irrigation: record them in Expenses and link the crop cycle. Crop sales: record in Income and link the cycle.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
        item {
            val fieldNameById = data.fields.associate { it.id to it.name }
            ExportButtonsRow(
                strings, strings("crop_cycles"), profile.name, "FarmLedger_Crops",
                headers = listOf(strings("field_name"), strings("crop_name"), strings("planting_date"), strings("status"), strings("cycle_expenses"), strings("cycle_sales"), strings("crop_profit")),
                rows = data.cycles.map { c ->
                    val cExp = data.expenses.filter { it.cropCycleId == c.id }.sumOf { it.amountMinor }
                    val cInc = data.incomes.filter { it.cropCycleId == c.id }.sumOf { it.totalMinor }
                    val statusLabel = when (c.status) {
                        "GROWING" -> strings("status_growing")
                        "HARVESTED" -> strings("status_harvested")
                        else -> strings("status_closed")
                    }
                    listOf(fieldNameById[c.fieldId] ?: "", c.cropName, Dates.format(c.plantingEpochDay), statusLabel, Money.minorToPlain(cExp), Money.minorToPlain(cInc), Money.minorToPlain(cInc - cExp))
                },
                totalLabel = strings("crop_profit"),
                totalText = moneyText(data.cycles.sumOf { c -> data.incomes.filter { it.cropCycleId == c.id }.sumOf { it.totalMinor } - data.expenses.filter { it.cropCycleId == c.id }.sumOf { it.amountMinor } }, profile)
            )
        }
        item { SectionTitle("${strings("fields")} (${data.fields.size})") }
        if (data.fields.isEmpty()) item { EmptyState(strings("no_records")) }
        items(data.fields) { f ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { editingField = f; showFieldForm = true; showCycleForm = false; showHarvestForm = false }) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("F", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(f.name, fontWeight = FontWeight.Bold)
                        Text("${f.sizeValue} ${f.sizeUnit}" + if (f.location.isNotBlank()) " · ${f.location}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { editingField = f; showFieldForm = true; showCycleForm = false; showHarvestForm = false }) { Icon(Icons.Filled.Edit, contentDescription = strings("edit")) }
                    IconButton(onClick = { deleteField = f }) { Icon(Icons.Filled.Delete, contentDescription = strings("delete")) }
                }
            }
        }
        item { SectionTitle("${strings("crop_cycles")} (${data.cycles.size})") }
        if (data.cycles.isEmpty()) item { EmptyState(strings("no_records")) }
        items(data.cycles) { c ->
            val fieldName = data.fields.firstOrNull { it.id == c.fieldId }?.name ?: ""
            val exp = data.expenses.filter { it.cropCycleId == c.id }.sumOf { it.amountMinor }
            val inc = data.incomes.filter { it.cropCycleId == c.id }.sumOf { it.totalMinor }
            val profit = FinanceCalculator.cropProfit(exp, inc)
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                selectedCycleId = if (selectedCycleId == c.id) 0L else c.id
            }) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${c.cropName} — $fieldName", fontWeight = FontWeight.Bold)
                        Text("${strings("planting_date")}: ${Dates.format(c.plantingEpochDay)} · ${c.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${strings("cycle_expenses")}: ${moneyText(exp, profile)} · ${strings("cycle_sales")}: ${moneyText(inc, profile)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(moneyText(profit, profile), fontWeight = FontWeight.Bold, color = if (profit >= 0) Color(0xFF2E7D32) else Color(0xFFC62828))
                    IconButton(onClick = { editingCycle = c; showCycleForm = true; showFieldForm = false; showHarvestForm = false }) { Icon(Icons.Filled.Edit, contentDescription = strings("edit")) }
                    IconButton(onClick = { deleteCycle = c }) { Icon(Icons.Filled.Delete, contentDescription = strings("delete")) }
                }
            }
        }
        if (selectedCycle != null) {
            item {
                SectionTitle("${selectedCycle.cropName} — ${strings("crop_profit")}")
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard(strings("cycle_expenses"), moneyText(cycleExpenses, profile), Modifier.weight(1f))
                            StatCard(strings("cycle_sales"), moneyText(cycleIncome, profile), Modifier.weight(1f))
                        }
                        StatCard(strings("crop_profit"), moneyText(cycleIncome - cycleExpenses, profile), Modifier.fillMaxWidth(),
                            accent = if (cycleIncome >= cycleExpenses) Color(0xFF2E7D32) else Color(0xFFC62828))
                        if (harvestByUnit.isNotEmpty()) {
                            Text("${strings("harvests")}: " + harvestByUnit.entries.joinToString(" · ") { "${it.value} ${it.key}" },
                                style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showHarvestForm = !showHarvestForm }) { Text(strings("add_harvest")) }
                            listOf("GROWING", "HARVESTED", "CLOSED").forEach { st ->
                                val stLabel = when (st) {
                                    "GROWING" -> strings("status_growing")
                                    "HARVESTED" -> strings("status_harvested")
                                    else -> strings("status_closed")
                                }
                                androidx.compose.material3.FilterChip(
                                    selected = selectedCycle.status == st,
                                    onClick = {
                                        scope.launch {
                                            runCatching { withContext(Dispatchers.IO) { repo.updateCropCycle(selectedCycle.copy(status = st)) } }
                                            onChanged()
                                        }
                                    },
                                    label = { Text(stLabel) }
                                )
                            }
                        }
                    }
                }
            }
            item { SectionTitle(strings("harvests")) }
            if (cycleHarvests.isEmpty()) item { EmptyState(strings("no_records")) }
            items(cycleHarvests) { h ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${h.quantity} ${h.unit} · ${Dates.format(h.epochDay)}", modifier = Modifier.weight(1f))
                        IconButton(onClick = { deleteHarvestId = h.id }) { Icon(Icons.Filled.Delete, contentDescription = strings("delete")) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showFieldForm) {
        FormBottomSheet(onDismiss = { showFieldForm = false; editingField = null }) {
            FieldForm(repo, strings, editingField,
                onCancel = { showFieldForm = false; editingField = null },
                onSaved = { showFieldForm = false; editingField = null; onChanged() },
                onError = { error = it })
        }
    }
    if (showCycleForm) {
        FormBottomSheet(onDismiss = { showCycleForm = false; editingCycle = null }) {
            CycleForm(repo, strings, editingCycle, data.fields,
                onCancel = { showCycleForm = false; editingCycle = null },
                onSaved = { showCycleForm = false; editingCycle = null; onChanged() },
                onError = { error = it })
        }
    }
    if (showHarvestForm && selectedCycle != null) {
        FormBottomSheet(onDismiss = { showHarvestForm = false }) {
            HarvestForm(repo, strings, selectedCycle.id,
                onCancel = { showHarvestForm = false },
                onSaved = { showHarvestForm = false; onChanged() },
                onError = { error = it })
        }
    }

    deleteField?.let { target ->
        ConfirmDeleteDialog(strings,
            onConfirm = { scope.launch { runCatching { withContext(Dispatchers.IO) { repo.deleteField(target.id) } }; deleteField = null; onChanged() } },
            onDismiss = { deleteField = null })
    }
    deleteCycle?.let { target ->
        ConfirmDeleteDialog(strings,
            onConfirm = { scope.launch { runCatching { withContext(Dispatchers.IO) { repo.deleteCropCycle(target.id) } }; deleteCycle = null; selectedCycleId = 0L; onChanged() } },
            onDismiss = { deleteCycle = null })
    }
    if (deleteHarvestId != 0L) {
        ConfirmDeleteDialog(strings,
            onConfirm = { scope.launch { runCatching { withContext(Dispatchers.IO) { repo.deleteHarvest(deleteHarvestId) } }; deleteHarvestId = 0L; onChanged() } },
            onDismiss = { deleteHarvestId = 0L })
    }
}

@Composable
private fun FieldForm(
    repo: FarmRepository, strings: UiStrings, editing: FieldEntity?,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var size by remember(editing?.id) { mutableStateOf(editing?.let { if (it.sizeValue == 0.0) "" else it.sizeValue.toString() } ?: "") }
    var unit by remember(editing?.id) { mutableStateOf(editing?.sizeUnit ?: "acres") }
    var location by remember(editing?.id) { mutableStateOf(editing?.location ?: "") }
    var notes by remember(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var saving by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (editing == null) strings("add_field") else strings("edit"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LabeledField(name, { name = it }, strings("field_name"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField(size, { size = it }, strings("field_size"), modifier = Modifier.weight(1f), keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                LabeledField(unit, { unit = it }, strings("unit"), modifier = Modifier.weight(1f))
            }
            LabeledField(location, { location = it }, strings("location"))
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            val f = FieldEntity(id = editing?.id ?: 0L, name = name.trim(), sizeValue = size.toDoubleOrNull() ?: 0.0, sizeUnit = unit.trim().ifBlank { "acres" }, location = location.trim(), notes = notes.trim())
                            if (editing == null) repo.addField(f) else repo.updateField(f)
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}

@Composable
private fun CycleForm(
    repo: FarmRepository, strings: UiStrings, editing: CropCycleEntity?,
    fields: List<FieldEntity>,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var fieldId by remember(editing?.id) { mutableStateOf(editing?.fieldId ?: (fields.firstOrNull()?.id ?: 0L)) }
    var crop by remember(editing?.id) { mutableStateOf(editing?.cropName ?: "") }
    var planting by remember(editing?.id) { mutableStateOf(Dates.format(editing?.plantingEpochDay ?: Dates.todayEpochDay())) }
    var status by remember(editing?.id) { mutableStateOf(editing?.status ?: "GROWING") }
    var notes by remember(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var saving by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (editing == null) strings("crop_cycles") else strings("edit"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            DropdownField(strings("fields"), fields.firstOrNull { it.id == fieldId }?.name ?: strings("no_link"),
                fields.map { it.id.toString() to it.name }) { fieldId = it.toLongOrNull() ?: 0L }
            LabeledField(crop, { crop = it }, strings("crop_name"))
            DateField(planting, { planting = it }, strings("planting_date"))
            Text(strings("status"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(listOf("GROWING", "HARVESTED", "CLOSED"), status, { status = it })
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val day = Dates.parse(planting)
                if (day == null || crop.isBlank()) { onError(strings("date_required")); return@FormActions }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            val c = CropCycleEntity(id = editing?.id ?: 0L, fieldId = fieldId, cropName = crop.trim(), plantingEpochDay = day, harvestEpochDay = editing?.harvestEpochDay, status = status, notes = notes.trim())
                            if (editing == null) repo.addCropCycle(c) else repo.updateCropCycle(c)
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}

@Composable
private fun HarvestForm(
    repo: FarmRepository, strings: UiStrings, cycleId: Long,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var qty by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kg") }
    var dateText by rememberDateText()
    var notes by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(strings("add_harvest"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField(qty, { qty = it }, strings("quantity"), modifier = Modifier.weight(1f), keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                LabeledField(unit, { unit = it }, strings("unit"), modifier = Modifier.weight(1f))
            }
            DateField(dateText, { dateText = it }, strings("harvest_date"))
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val day = Dates.parse(dateText)
                if (day == null) { onError(strings("date_required")); return@FormActions }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            repo.addHarvest(HarvestEntity(cycleId = cycleId, epochDay = day, quantity = qty.toDoubleOrNull() ?: 0.0, unit = unit.trim().ifBlank { "kg" }, notes = notes.trim()))
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}
