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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.data.InventoryItemEntity
import com.farmledger.app.data.InventoryMovementEntity
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToLong

private fun fmtQty(q: Double): String =
    if (q == q.toLong().toDouble()) q.toLong().toString()
    else String.format(Locale.US, "%.2f", q).trimEnd('0').trimEnd('.')

private fun parseQty(text: String): Double? = text.replace(",", ".").trim().toDoubleOrNull()

@Composable
fun InventoryScreen(
    repo: FarmRepository,
    strings: UiStrings,
    refreshKey: Int,
    onChanged: () -> Unit
) {
    val data = rememberAllData(repo, refreshKey)
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf("ALL") }
    var showItemForm by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<InventoryItemEntity?>(null) }
    var detailItemId by remember { mutableStateOf<Long?>(null) }
    var moveKind by remember { mutableStateOf<String?>(null) }
    var confirmDeleteItem by remember { mutableStateOf<InventoryItemEntity?>(null) }

    if (data == null) {
        Text(strings("no_activity"), modifier = Modifier.padding(16.dp)); return
    }
    val profile = data.profile
    val items = data.inventoryItems

    fun stockValueMinor(it: InventoryItemEntity): Long = (it.quantity * it.unitCostMinor).roundToLong()
    fun isLow(it: InventoryItemEntity): Boolean = it.lowStockThreshold > 0.0 && it.quantity <= it.lowStockThreshold
    fun kindLabel(kind: String): String =
        if (kind == "DURABLE") strings("inv_durable") else strings("inv_consumable")

    val filtered = items.filter {
        when (filter) {
            "CONSUMABLE" -> it.kind == "CONSUMABLE"
            "DURABLE" -> it.kind == "DURABLE"
            "LOW" -> isLow(it)
            else -> true
        }
    }
    val totalValueAll = items.sumOf { stockValueMinor(it) }
    val lowCount = items.count { isLow(it) }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings("inventory"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button(onClick = { editingItem = null; showItemForm = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null); Text(strings("inv_add_item"))
                }
            }
            ErrorBanner(error)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    strings("inv_items"), items.size.toString(), Modifier.weight(1f),
                    sub = "${items.count { it.kind == "CONSUMABLE" }} ${strings("inv_consumable")} · " +
                        "${items.count { it.kind == "DURABLE" }} ${strings("inv_durable")}"
                )
                StatCard(
                    strings("inv_low_stock"), lowCount.toString(), Modifier.weight(1f),
                    accent = if (lowCount > 0) MaterialTheme.colorScheme.error else null
                )
            }
            Spacer(Modifier.height(10.dp))
            StatCard(strings("inv_stock_value"), moneyText(totalValueAll, profile), Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            ChoiceRow(
                listOf(strings("inv_filter_all"), strings("inv_consumable"), strings("inv_durable"), strings("inv_low_stock")),
                when (filter) {
                    "CONSUMABLE" -> strings("inv_consumable")
                    "DURABLE" -> strings("inv_durable")
                    "LOW" -> strings("inv_low_stock")
                    else -> strings("inv_filter_all")
                },
                { chosen ->
                    filter = when (chosen) {
                        strings("inv_consumable") -> "CONSUMABLE"
                        strings("inv_durable") -> "DURABLE"
                        strings("inv_low_stock") -> "LOW"
                        else -> "ALL"
                    }
                }
            )
            Spacer(Modifier.height(4.dp))
            ExportButtonsRow(
                strings, strings("inventory"), profile.name, "FarmLedger_Inventory",
                headers = listOf(
                    strings("inv_name"), strings("inv_kind"), strings("inv_unit"),
                    strings("inv_qty_on_hand"), strings("inv_unit_cost"),
                    strings("inv_stock_value"), strings("inv_threshold"), strings("inv_low_stock")
                ),
                rows = filtered.map { it ->
                    listOf(
                        it.name, kindLabel(it.kind), it.unit, fmtQty(it.quantity),
                        Money.minorToPlain(it.unitCostMinor), Money.minorToPlain(stockValueMinor(it)),
                        fmtQty(it.lowStockThreshold), if (isLow(it)) strings("inv_low_stock") else "—"
                    )
                },
                totalLabel = strings("inv_stock_value"),
                totalText = moneyText(filtered.sumOf { stockValueMinor(it) }, profile)
            )
        }
        if (filtered.isEmpty()) item { EmptyState(strings("no_records")) }
        items(filtered, key = { it.id }) { item ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { detailItemId = item.id }) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            item.name, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                        )
                        Text(
                            kindLabel(item.kind), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${fmtQty(item.quantity)} ${item.unit}",
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold
                        )
                        if (isLow(item)) {
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text(
                                strings("inv_low_stock"), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    val subParts = mutableListOf<String>()
                    if (item.unitCostMinor > 0L) subParts.add("${strings("inv_unit_cost")}: ${moneyText(item.unitCostMinor, profile)}")
                    subParts.add("${strings("inv_stock_value")}: ${moneyText(stockValueMinor(item), profile)}")
                    if (item.location.isNotBlank()) subParts.add("${strings("inv_location")}: ${item.location}")
                    Text(
                        subParts.joinToString("  ·  "), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showItemForm) {
        InventoryItemFormSheet(
            repo, strings, profile, editingItem,
            onDismiss = { showItemForm = false },
            onSaved = { showItemForm = false; onChanged() },
            onError = { error = it }
        )
    }

    val detailItem = detailItemId?.let { id -> items.firstOrNull { it.id == id } }
    if (detailItem != null && moveKind == null) {
        InventoryDetailSheet(
            repo, strings, profile, detailItem,
            movements = data.inventoryMovements.filter { it.itemId == detailItem.id },
            isLow = isLow(detailItem),
            onDismiss = { detailItemId = null },
            onMove = { kind -> moveKind = kind },
            onEdit = { editingItem = detailItem; showItemForm = true },
            onDelete = { confirmDeleteItem = detailItem },
            onChanged = onChanged
        )
    }
    if (detailItem != null && moveKind != null) {
        InventoryMovementFormSheet(
            repo, strings, detailItem, moveKind!!,
            onDismiss = { moveKind = null },
            onSaved = { moveKind = null; onChanged() }
        )
    }

    confirmDeleteItem?.let { item ->
        ConfirmDeleteDialog(
            strings,
            onConfirm = {
                confirmDeleteItem = null
                scope.launch {
                    withContext(Dispatchers.IO) { runCatching { repo.deleteInventoryItem(item.id) } }
                    detailItemId = null
                    onChanged()
                }
            },
            onDismiss = { confirmDeleteItem = null }
        )
    }
}

@Composable
private fun InventoryItemFormSheet(
    repo: FarmRepository,
    strings: UiStrings,
    profile: com.farmledger.app.data.FarmProfileEntity,
    editing: InventoryItemEntity?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var kind by remember(editing?.id) { mutableStateOf(editing?.kind ?: "CONSUMABLE") }
    var unit by remember(editing?.id) { mutableStateOf(editing?.unit ?: "piece") }
    var qty by remember(editing?.id) { mutableStateOf(editing?.let { fmtQty(it.quantity) } ?: "") }
    var unitCost by remember(editing?.id) { mutableStateOf(editing?.takeIf { it.unitCostMinor > 0L }?.let { Money.minorToPlain(it.unitCostMinor) } ?: "") }
    var threshold by remember(editing?.id) {
        mutableStateOf(editing?.takeIf { it.lowStockThreshold > 0.0 }?.let { fmtQty(it.lowStockThreshold) } ?: "")
    }
    var location by remember(editing?.id) { mutableStateOf(editing?.location ?: "") }
    var notes by remember(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    FormBottomSheet(onDismiss) {
        Text(
            if (editing == null) strings("inv_add_item") else strings("inv_edit_item"),
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        ErrorBanner(error)
        LabeledField(name, { name = it }, strings("inv_name"), supporting = strings("inv_examples"))
        Spacer(Modifier.height(8.dp))
        Text(strings("inv_kind"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        ChoiceRow(
            listOf(strings("inv_consumable"), strings("inv_durable")),
            if (kind == "DURABLE") strings("inv_durable") else strings("inv_consumable"),
            { kind = if (it == strings("inv_durable")) "DURABLE" else "CONSUMABLE" }
        )
        Spacer(Modifier.height(8.dp))
        LabeledField(unit, { unit = it }, strings("inv_unit"))
        Spacer(Modifier.height(8.dp))
        LabeledField(
            qty, { qty = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
            if (editing == null) strings("inv_opening_qty") else strings("inv_new_qty"),
            keyboardType = KeyboardType.Decimal
        )
        Spacer(Modifier.height(8.dp))
        MoneyField(unitCost, { unitCost = it }, strings("inv_unit_cost"))
        Spacer(Modifier.height(8.dp))
        LabeledField(
            threshold, { threshold = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
            strings("inv_threshold"), keyboardType = KeyboardType.Decimal
        )
        Spacer(Modifier.height(8.dp))
        LabeledField(location, { location = it }, strings("inv_location"))
        Spacer(Modifier.height(8.dp))
        LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
        FormActions(strings, saving, onCancel = onDismiss, onSave = {
            val qtyVal = if (qty.isBlank()) 0.0 else parseQty(qty)
            val thrVal = if (threshold.isBlank()) 0.0 else parseQty(threshold)
            val costVal = if (unitCost.isBlank()) 0L else Money.parseToMinor(unitCost)
            if (name.isBlank()) {
                error = strings("inv_name"); return@FormActions
            }
            if (qtyVal == null || thrVal == null || costVal == null) {
                error = strings("amount"); return@FormActions
            }
            saving = true
            scope.launch {
                val item = InventoryItemEntity(
                    id = editing?.id ?: 0L,
                    name = name.trim(),
                    kind = kind,
                    unit = unit.trim().ifBlank { "piece" },
                    quantity = qtyVal,
                    unitCostMinor = costVal,
                    lowStockThreshold = thrVal,
                    location = location.trim(),
                    notes = notes.trim(),
                    createdAt = editing?.createdAt ?: System.currentTimeMillis()
                )
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        if (editing == null) {
                            repo.addInventoryItem(item, qtyVal, Dates.todayEpochDay())
                        } else {
                            repo.updateInventoryItem(item, qtyVal, Dates.todayEpochDay())
                        }
                    }
                }
                saving = false
                result.onSuccess { onSaved() }
                    .onFailure { error = it.message ?: strings("no_activity"); onError(error!!) }
            }
        })
    }
}

@Composable
private fun InventoryDetailSheet(
    repo: FarmRepository,
    strings: UiStrings,
    profile: com.farmledger.app.data.FarmProfileEntity,
    item: InventoryItemEntity,
    movements: List<InventoryMovementEntity>,
    isLow: Boolean,
    onDismiss: () -> Unit,
    onMove: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onChanged: () -> Unit
) {
    FormBottomSheet(onDismiss) {
        Text(item.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            if (item.kind == "DURABLE") strings("inv_durable") else strings("inv_consumable"),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${fmtQty(item.quantity)} ${item.unit}",
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold
            )
            if (isLow) {
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(
                    strings("inv_low_stock"), color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        val valueMinor = (item.quantity * item.unitCostMinor).roundToLong()
        val detailParts = mutableListOf<String>()
        if (item.unitCostMinor > 0L) detailParts.add("${strings("inv_unit_cost")}: ${moneyText(item.unitCostMinor, profile)} / ${item.unit}")
        detailParts.add("${strings("inv_stock_value")}: ${moneyText(valueMinor, profile)}")
        if (item.location.isNotBlank()) detailParts.add("${strings("inv_location")}: ${item.location}")
        if (item.notes.isNotBlank()) detailParts.add(item.notes)
        Text(
            detailParts.joinToString("  ·  "), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onMove("IN") }, modifier = Modifier.weight(1f)) { Text(strings("inv_add_stock")) }
            OutlinedButton(onClick = { onMove("OUT") }, modifier = Modifier.weight(1f)) { Text(strings("inv_use_stock")) }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onMove("ADJUST") }, modifier = Modifier.weight(1f)) { Text(strings("inv_adjust_stock")) }
            OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text(strings("edit")) }
            OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                Text(strings("delete"), color = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(strings("inv_movements"))
        if (movements.isEmpty()) {
            Text(strings("inv_no_movements"), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            movements.forEach { m ->
                val (sign, label) = when (m.type) {
                    "IN" -> "+" to strings("inv_in")
                    "OUT" -> "-" to strings("inv_out")
                    else -> (if (m.quantity >= 0) "+" else "") to strings("inv_adjust")
                }
                val qtyText = if (m.type == "ADJUST") {
                    "${if (m.quantity > 0) "+" else ""}${fmtQty(m.quantity)} ${item.unit}"
                } else {
                    "$sign${fmtQty(kotlin.math.abs(m.quantity))} ${item.unit}"
                }
                val costText = if (m.type == "IN" && m.unitCostMinor > 0L) {
                    "  ·  ${moneyText(m.unitCostMinor, profile)} / ${item.unit}"
                } else ""
                Column(modifier = Modifier.padding(vertical = 5.dp)) {
                    Row {
                        Text("$label  $qtyText$costText", style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(Dates.format(m.epochDay), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (m.notes.isNotBlank()) {
                        Text(m.notes, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryMovementFormSheet(
    repo: FarmRepository,
    strings: UiStrings,
    item: InventoryItemEntity,
    kind: String,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var qty by remember { mutableStateOf("") }
    var unitCost by remember { mutableStateOf("") }
    var dateText by rememberDateText()
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val title = when (kind) {
        "IN" -> strings("inv_add_stock")
        "OUT" -> strings("inv_use_stock")
        else -> strings("inv_adjust_stock")
    }
    val qtyLabel = if (kind == "ADJUST") strings("inv_new_qty") else strings("quantity")

    FormBottomSheet(onDismiss) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "${item.name} — ${fmtQty(item.quantity)} ${item.unit}",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        ErrorBanner(error)
        LabeledField(
            qty, { qty = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
            "$qtyLabel (${item.unit})", keyboardType = KeyboardType.Decimal
        )
        if (kind == "IN") {
            Spacer(Modifier.height(8.dp))
            MoneyField(unitCost, { unitCost = it }, strings("inv_unit_cost"))
        }
        Spacer(Modifier.height(8.dp))
        DateField(dateText, { dateText = it }, strings("date"))
        Spacer(Modifier.height(8.dp))
        LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
        FormActions(strings, saving, onCancel = onDismiss, onSave = {
            val day = Dates.parse(dateText)
            val qtyVal = parseQty(qty)
            val costVal = if (kind == "IN" && unitCost.isNotBlank()) Money.parseToMinor(unitCost) else 0L
            if (qtyVal == null || qtyVal < 0.0 || day == null || costVal == null) {
                error = strings("amount"); return@FormActions
            }
            if (kind == "OUT" && qtyVal == 0.0) {
                error = strings("amount"); return@FormActions
            }
            if (kind == "IN" && qtyVal == 0.0) {
                error = strings("amount"); return@FormActions
            }
            if (kind == "OUT" && qtyVal > item.quantity) {
                error = strings("inv_not_enough"); return@FormActions
            }
            val movementQty = if (kind == "ADJUST") qtyVal - item.quantity else qtyVal
            saving = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        repo.addInventoryMovement(
                            InventoryMovementEntity(
                                itemId = item.id, type = kind, quantity = movementQty,
                                unitCostMinor = costVal ?: 0L, epochDay = day,
                                notes = notes.trim()
                            )
                        )
                    }
                }
                saving = false
                result.onSuccess { onSaved() }
                    .onFailure { error = it.message ?: strings("no_activity") }
            }
        })
    }
}
