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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.data.InvestmentEntity
import com.farmledger.app.data.InventoryItemEntity
import com.farmledger.app.data.InventoryMovementEntity
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.Money
import com.farmledger.app.domain.TxType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InvestmentsScreen(
    repo: FarmRepository,
    strings: UiStrings,
    refreshKey: Int,
    onChanged: () -> Unit,
    openFormRequest: Boolean,
    onFormConsumed: () -> Unit
) {
    val data = rememberAllData(repo, refreshKey)
    val scope = rememberCoroutineScope()
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<InvestmentEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<InvestmentEntity?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(openFormRequest) {
        if (openFormRequest) {
            editing = null
            showForm = true
            onFormConsumed()
        }
    }

    if (data == null) {
        Text(strings("no_activity"), modifier = Modifier.padding(16.dp))
        return
    }
    val profile = data.profile
    val invCategories = data.categories.filter { it.kind == "INVESTMENT" }
    val filtered = data.investments.filter {
        search.isBlank() || it.name.contains(search, true) || it.categoryName.contains(search, true)
    }
    val totalInvested = data.investments.sumOf { it.amountMinor }
    val byCategory = data.investments.groupBy { it.categoryName.ifBlank { "…" } }
        .mapValues { (_, l) -> l.sumOf { it.amountMinor } }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings("investments"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button(onClick = { editing = null; showForm = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(strings("add_investment"))
                }
            }
            ErrorBanner(error)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(strings("total_invested"), moneyText(totalInvested, profile), Modifier.weight(1f))
                StatCard(strings("total_asset_purchases"), moneyText(data.assets.sumOf { it.purchaseCostMinor }, profile), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            LabeledField(search, { search = it }, strings("search"))
            Spacer(Modifier.height(6.dp))
            SectionTitle(strings("breakdown"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) { BreakdownBars(byCategory, profile) }
            }
        }
        item {
            ExportButtonsRow(
                strings, strings("investments"), profile.name, "FarmLedger_Investments",
                headers = listOf(strings("date"), strings("investment_name"), strings("category"), strings("supplier"), strings("amount"), strings("payment_method"), strings("notes")),
                rows = filtered.map { listOf(Dates.format(it.epochDay), it.name, it.categoryName, it.supplier, Money.minorToPlain(it.amountMinor), it.paymentMethod, it.notes) },
                totalLabel = strings("total"),
                totalText = moneyText(filtered.sumOf { it.amountMinor }, profile)
            )
        }
        item { SectionTitle(strings("investments") + " (${filtered.size})") }
        if (filtered.isEmpty()) {
            item { EmptyState(strings("no_records")) }
        }
        items(filtered) { inv ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { editing = inv; showForm = true }) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(inv.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                        Text("${inv.categoryName} · ${Dates.format(inv.epochDay)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (inv.supplier.isNotBlank()) Text(inv.supplier, style = MaterialTheme.typography.bodySmall)
                        if (inv.description.isNotBlank()) Text(inv.description, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(moneyText(inv.amountMinor, profile), fontWeight = FontWeight.Bold)
                    IconButton(onClick = { editing = inv; showForm = true }) { Icon(Icons.Filled.Edit, contentDescription = strings("edit")) }
                    IconButton(onClick = { deleteTarget = inv }) { Icon(Icons.Filled.Delete, contentDescription = strings("delete")) }
                }
            }
        }
        item {
            ExportButtonsRow(
                strings, strings("assets"), profile.name, "FarmLedger_Assets",
                headers = listOf(strings("date"), strings("asset_name"), strings("category"), strings("status"), strings("purchase_price"), strings("current_value")),
                rows = data.assets.map { listOf(Dates.format(it.purchaseEpochDay), it.name, it.category, it.status, Money.minorToPlain(it.purchaseCostMinor), Money.minorToPlain(it.currentValueMinor)) },
                totalLabel = strings("total") + " (" + strings("purchase_price") + ")",
                totalText = moneyText(data.assets.sumOf { it.purchaseCostMinor }, profile)
            )
        }
        item {
            SectionTitle("${strings("assets")} (${data.assets.size})")
            Text(strings("money_note"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
        }
        if (data.assets.isEmpty()) {
            item { EmptyState(strings("no_records")) }
        }
        items(data.assets) { asset ->
            var editValue by remember(asset.id) { mutableStateOf(Money.minorToPlain(asset.currentValueMinor)) }
            var expanded by remember(asset.id) { mutableStateOf(false) }
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(asset.name, fontWeight = FontWeight.Bold)
                            Text("${asset.category} · ${asset.status} · ${Dates.format(asset.purchaseEpochDay)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${strings("purchase_price")}: ${moneyText(asset.purchaseCostMinor, profile)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(moneyText(asset.currentValueMinor, profile), fontWeight = FontWeight.Bold)
                        IconButton(onClick = { expanded = !expanded }) { Icon(Icons.Filled.Edit, contentDescription = strings("edit")) }
                    }
                    if (expanded) {
                        Spacer(Modifier.height(6.dp))
                        MoneyField(editValue, { editValue = it }, strings("current_value"))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            Button(onClick = {
                                val minor = Money.parseToMinor(editValue)
                                if (minor == null) { error = strings("amount_required") } else {
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) { repo.updateAsset(asset.copy(currentValueMinor = minor)) }
                                            onChanged()
                                        } catch (e: Exception) { error = e.message }
                                    }
                                }
                            }) { Text(strings("save")) }
                            listOf("ACTIVE", "SOLD", "DISPOSED").forEach { st ->
                                androidx.compose.material3.FilterChip(
                                    selected = asset.status == st,
                                    onClick = {
                                        scope.launch {
                                            runCatching { withContext(Dispatchers.IO) { repo.updateAsset(asset.copy(status = st)) } }
                                            onChanged()
                                        }
                                    },
                                    label = { Text(st) }
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showForm) {
        FormBottomSheet(onDismiss = { showForm = false; editing = null }) {
            InvestmentForm(
                repo = repo, strings = strings, profile = profile,
                categories = invCategories.map { it.id to it.name },
                assets = data.assets,
                inventory = data.inventoryItems,
                editing = editing,
                onCancel = { showForm = false; editing = null },
                onSaved = {
                    showForm = false; editing = null; error = null
                    onChanged()
                },
                onError = { error = it }
            )
        }
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            strings = strings,
            onConfirm = {
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) { repo.deleteInvestment(target.id) }
                        deleteTarget = null
                        onChanged()
                    } catch (e: Exception) { error = e.message; deleteTarget = null }
                }
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun InvestmentForm(
    repo: FarmRepository,
    strings: UiStrings,
    profile: com.farmledger.app.data.FarmProfileEntity,
    categories: List<Pair<Long, String>>,
    assets: List<com.farmledger.app.data.FarmAssetEntity>,
    inventory: List<InventoryItemEntity>,
    editing: InvestmentEntity?,
    onCancel: () -> Unit,
    onSaved: () -> Unit,
    onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var categoryId by rememberSaveable(editing?.id) { mutableStateOf(editing?.categoryId ?: (categories.firstOrNull()?.first ?: 0L)) }
    var amount by rememberSaveable(editing?.id) { mutableStateOf(editing?.let { Money.minorToPlain(it.amountMinor) } ?: "") }
    var dateText by rememberSaveable(editing?.id) { mutableStateOf(Dates.format(editing?.epochDay ?: Dates.todayEpochDay())) }
    var description by rememberSaveable(editing?.id) { mutableStateOf(editing?.description ?: "") }
    var supplier by rememberSaveable(editing?.id) { mutableStateOf(editing?.supplier ?: "") }
    var method by rememberSaveable(editing?.id) { mutableStateOf(editing?.paymentMethod ?: "Cash") }
    var photo by rememberSaveable(editing?.id) { mutableStateOf(editing?.receiptPath ?: "") }
    var notes by rememberSaveable(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var invRows by remember(editing?.id) { mutableStateOf<List<ExpenseInvRow>>(emptyList()) }
    var addToInv by rememberSaveable(editing?.id) { mutableStateOf(false) }
    var step by rememberSaveable(editing?.id) { mutableStateOf(1) }
    var createsAsset by rememberSaveable(editing?.id) { mutableStateOf(editing?.createsAsset ?: false) }
    val linkedAsset = editing?.takeIf { it.assetId != 0L }?.let { e -> assets.firstOrNull { it.id == e.assetId } }
    var assetName by rememberSaveable(editing?.id) { mutableStateOf(linkedAsset?.name ?: editing?.name ?: "") }
    var assetCategory by rememberSaveable(editing?.id) { mutableStateOf(linkedAsset?.category ?: "") }
    var newCategory by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }
    var dateError by remember { mutableStateOf(false) }
    val selectedCatName = categories.firstOrNull { it.first == categoryId }?.second ?: ""

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (step == 1) {
            Text(if (editing == null) strings("add_investment") else strings("edit"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LabeledField(name, { name = it }, strings("investment_name"), isError = name.isBlank() && saving)
            DropdownField(
                label = strings("category"),
                selectedText = selectedCatName,
                options = categories.map { it.first.toString() to it.second }
            ) { categoryId = it.toLongOrNull() ?: 0L }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = {
                    if (newCategory.isNotBlank()) {
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) { repo.addCategory(newCategory.trim(), "INVESTMENT") }
                                newCategory = ""
                                onSaved() // refresh list; form closes — user reopens if needed (kept simple)
                            } catch (e: Exception) { onError(e.message ?: "Error") }
                        }
                    }
                }) { Text(strings("add_category_btn")) }
            }
            LabeledField(newCategory, { newCategory = it }, strings("custom_category"))
            MoneyField(amount, { amount = it }, strings("amount"), isError = amountError)
            DateField(dateText, { dateText = it }, strings("date"), isError = dateError)
            LabeledField(description, { description = it }, strings("description"))
            LabeledField(supplier, { supplier = it }, strings("supplier"))
            Text(strings("payment_method"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(listOf("Cash", "Mobile money", "Bank transfer", "Credit", "Other"), method, { method = it })
            PhotoField(photo, { photo = it }, strings)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = createsAsset, onCheckedChange = { createsAsset = it })
                Text(strings("create_asset_too"))
            }
            if (createsAsset) {
                LabeledField(assetName, { assetName = it }, strings("asset_name"))
                LabeledField(assetCategory, { assetCategory = it }, strings("asset_category_f"))
            }
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            }
            fun doSave() {
                val minor = Money.parseToMinor(amount)
                val day = Dates.parse(dateText)
                amountError = minor == null || minor <= 0
                dateError = day == null
                if (amountError || dateError || name.isBlank()) {
                    onError(strings("amount_required") + " " + strings("date_required"))
                    return
                }
                // Validate inventory rows before saving anything.
                val parsedRows = mutableListOf<Triple<ExpenseInvRow, Double, Long>>()
                if (editing == null) {
                    for (row in invRows) {
                        val qText = row.qty.replace(",", ".").trim()
                        if (qText.isBlank()) continue
                        val q = qText.toDoubleOrNull()
                        if (q == null || q <= 0.0) { onError(strings("quantity")); return }
                        if (row.itemId == 0L && row.name.isBlank()) { onError(strings("inv_name")); return }
                        val c = if (row.unitCost.isBlank()) 0L else Money.parseToMinor(row.unitCost)
                        if (c == null) { onError(strings("inv_unit_cost")); return }
                        parsedRows.add(Triple(row, q, c))
                    }
                }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            if (editing == null) {
                                repo.addInvestment(
                                    name = name.trim(), categoryId = categoryId, categoryName = selectedCatName,
                                    amountMinor = minor!!, epochDay = day!!, description = description.trim(),
                                    supplier = supplier.trim(), paymentMethod = method, receiptPath = photo,
                                    notes = notes.trim(), createsAsset = createsAsset,
                                    assetName = assetName, assetCategory = assetCategory.ifBlank { selectedCatName }
                                )
                                for ((row, q, c) in parsedRows) {
                                    if (row.itemId > 0L) {
                                        repo.addInventoryMovement(
                                            InventoryMovementEntity(itemId = row.itemId, type = "IN", quantity = q, unitCostMinor = c, epochDay = day!!)
                                        )
                                    } else {
                                        repo.addInventoryItem(
                                            InventoryItemEntity(
                                                name = row.name.trim(), kind = row.kind,
                                                unit = row.unit.trim().ifBlank { "piece" }, unitCostMinor = c
                                            ),
                                            openingQuantity = q, epochDay = day!!
                                        )
                                    }
                                }
                            } else {
                                repo.updateInvestment(
                                    editing.copy(
                                        name = name.trim(), categoryId = categoryId, categoryName = selectedCatName,
                                        amountMinor = minor!!, epochDay = day!!, description = description.trim(),
                                        supplier = supplier.trim(), paymentMethod = method, receiptPath = photo,
                                        notes = notes.trim()
                                    ),
                                    createsAsset = createsAsset,
                                    assetName = assetName,
                                    assetCategory = assetCategory.ifBlank { selectedCatName }
                                )
                            }
                        }
                        saving = false
                        onSaved()
                    } catch (e: Exception) {
                        saving = false
                        onError(e.message ?: "Error")
                    }
                }
            }
            if (step == 1) {
                if (editing == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = addToInv, onCheckedChange = { addToInv = it })
                        Text(strings("exp_inv_title"))
                    }
                }
                FormActions(strings, saving, onCancel, onSave = {
                    if (editing == null && addToInv) step = 2 else doSave()
                }, saveLabel = if (editing == null && addToInv) strings("exp_inv_continue") else null)
            } else {
                Text(strings("exp_inv_title"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(strings("pur_inv_hint"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                invRows.forEach { row ->
                    ExpenseInvRowEditor(
                        strings, row, inventory,
                        onChange = { updated ->
                            invRows = invRows.map { if (it.key == row.key) updated else it }
                        },
                        onRemove = { invRows = invRows.filter { it.key != row.key } }
                    )
                }
                OutlinedButton(onClick = { invRows = invRows + ExpenseInvRow() }, modifier = Modifier.fillMaxWidth()) {
                    Text(strings("inv_add_row"))
                }
                Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { step = 1 }, modifier = Modifier.weight(1f), enabled = !saving) {
                        Text(strings("back"))
                    }
                    Button(onClick = { doSave() }, modifier = Modifier.weight(1f), enabled = !saving) {
                        Text(strings("save"))
                    }
                }
            }
            // Reference to TxType keeps the ledger type visible in this file's domain context.
            @Suppress("UNUSED_VARIABLE") val t = TxType.ADDITIONAL_INVESTMENT
        }
    }
}
