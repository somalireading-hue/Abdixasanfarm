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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.data.CustomerEntity
import com.farmledger.app.data.IncomeEntity
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The single income filter used by BOTH the on-screen list (and its
 * totals) and the PDF/Excel export, so an export always contains exactly
 * the records shown with the same date range. Search also matches the
 * permanent invoice ID (e.g. AHT-2027-0001).
 */
fun filterIncomes(incomes: List<IncomeEntity>, from: Long?, to: Long?, search: String): List<IncomeEntity> {
    val query = search.trim()
    return incomes.filter { inc ->
        (from == null || inc.epochDay >= from) && (to == null || inc.epochDay <= to) &&
            (query.isBlank() || inc.product.contains(query, true) || inc.customer.contains(query, true) ||
                inc.categoryName.contains(query, true) || inc.invoiceId.contains(query, true))
    }
}

@Composable
fun IncomeScreen(
    repo: FarmRepository,
    strings: UiStrings,
    refreshKey: Int,
    onChanged: () -> Unit,
    openFormRequest: Boolean,
    onFormConsumed: () -> Unit,
    onOpenCustomers: () -> Unit = {}
) {
    val data = rememberAllData(repo, refreshKey)
    val scope = rememberCoroutineScope()
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<IncomeEntity?>(null) }
    var payTarget by remember { mutableStateOf<IncomeEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<IncomeEntity?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var preset by remember { mutableStateOf("all") }
    var customFrom by remember { mutableStateOf(Dates.format(Dates.todayEpochDay() - 30)) }
    var customTo by rememberDateText()

    LaunchedEffect(openFormRequest) {
        if (openFormRequest) { editing = null; showForm = true; onFormConsumed() }
    }

    if (data == null) {
        Text(strings("no_activity"), modifier = Modifier.padding(16.dp)); return
    }
    val profile = data.profile
    val range: Pair<Long?, Long?> = if (preset == "custom") {
        (Dates.parse(customFrom) ?: Dates.todayEpochDay()) to (Dates.parse(customTo) ?: Dates.todayEpochDay())
    } else Dates.presetRange(preset)
    fun inRange(day: Long) = (range.first == null || day >= range.first!!) && (range.second == null || day <= range.second!!)
    val periodIncomes = filterIncomes(data.incomes, range.first, range.second, "")
    val filtered = filterIncomes(data.incomes, range.first, range.second, search)
    val totalSales = periodIncomes.sumOf { it.totalMinor }
    val totalReceived = periodIncomes.sumOf { it.amountReceivedMinor }
    val outstandingAll = data.incomes.sumOf { it.outstandingMinor }
    val byCategory = periodIncomes.groupBy { it.categoryName.ifBlank { "…" } }.mapValues { (_, l) -> l.sumOf { it.totalMinor } }
    val incCategories = data.categories.filter { it.kind == "INCOME" }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings("income"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button(onClick = { editing = null; showForm = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null); Text(strings("record_income"))
                }
            }
            ErrorBanner(error)
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = onOpenCustomers, modifier = Modifier.fillMaxWidth()) { Text(strings("customers")) }
            Spacer(Modifier.height(8.dp))
            PeriodSelector(strings, preset, { preset = it }, customFrom, { customFrom = it }, customTo, { customTo = it })
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(strings("total_income"), moneyText(totalSales, profile), Modifier.weight(1f), Color(0xFF2E7D32),
                    sub = "${strings("cash_received_t")}: ${moneyText(totalReceived, profile)}")
                StatCard(strings("outstanding_receivables"), moneyText(outstandingAll, profile), Modifier.weight(1f), Color(0xFFEF6C00))
            }
            Spacer(Modifier.height(8.dp))
            LabeledField(search, { search = it }, strings("search"))
            SectionTitle(strings("breakdown"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) { BreakdownBars(byCategory, profile) }
            }
        }
        item {
            ExportButtonsRow(
                strings, strings("income"), profile.name, "FarmLedger_Income",
                headers = listOf(strings("invoice_id"), strings("date"), strings("product_sold"), strings("category"), strings("customer"), strings("quantity"), strings("total"), strings("received_amt"), strings("still_outstanding"), strings("payment_method")),
                rows = filtered.map { listOf(it.invoiceId, Dates.format(it.epochDay), it.product, it.categoryName, it.customer, "${if (it.quantity == it.quantity.toLong().toDouble()) it.quantity.toLong().toString() else it.quantity.toString()} ${it.unit}", Money.minorToPlain(it.totalMinor), Money.minorToPlain(it.amountReceivedMinor), Money.minorToPlain(it.outstandingMinor), it.paymentMethod) },
                totalLabel = strings("total"),
                totalText = moneyText(filtered.sumOf { it.totalMinor }, profile)
            )
        }
        item { SectionTitle(strings("income") + " (${filtered.size})") }
        if (filtered.isEmpty()) item { EmptyState(strings("no_records")) }
        items(filtered) { inc ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inc.product.ifBlank { inc.categoryName }, fontWeight = FontWeight.Bold)
                            if (inc.invoiceId.isNotBlank()) {
                                Text("${strings("invoice_id")}: ${inc.invoiceId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${inc.categoryName} · ${Dates.format(inc.epochDay)}" + if (inc.customer.isNotBlank()) " · ${inc.customer}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${strings("received_amt")}: ${moneyText(inc.amountReceivedMinor, profile)}", style = MaterialTheme.typography.bodySmall)
                            if (inc.outstandingMinor > 0) {
                                Text("${strings("still_outstanding")}: ${moneyText(inc.outstandingMinor, profile)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFEF6C00), fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text(moneyText(inc.totalMinor, profile), fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (inc.outstandingMinor > 0) {
                            OutlinedButton(onClick = { payTarget = inc }) { Text(strings("record_payment")) }
                        }
                        IconButton(onClick = { editing = inc; showForm = true }) { Icon(Icons.Filled.Edit, contentDescription = strings("edit")) }
                        IconButton(onClick = { deleteTarget = inc }) { Icon(Icons.Filled.Delete, contentDescription = strings("delete")) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showForm) {
        FormBottomSheet(onDismiss = { showForm = false; editing = null }) {
            IncomeForm(
                repo = repo, strings = strings,
                customers = data.customers,
                categories = incCategories.map { it.id to it.name },
                groups = data.groups.map { it.id to "${it.name} (${it.species})" },
                cycles = data.cycles.map { it.id to it.cropName },
                editing = editing,
                onCancel = { showForm = false; editing = null },
                onSaved = { showForm = false; editing = null; error = null; onChanged() },
                onError = { error = it }
            )
        }
    }

    payTarget?.let { target ->
        CustomerPaymentDialog(
            strings = strings, profile = profile, income = target,
            onDismiss = { payTarget = null },
            onSave = { amountText, dateText, method ->
                val minor = Money.parseToMinor(amountText)
                val day = Dates.parse(dateText)
                if (minor == null || minor <= 0 || day == null) { error = strings("amount_required"); return@CustomerPaymentDialog }
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) { repo.addCustomerPayment(target.id, minor, day, method, "") }
                        payTarget = null; onChanged()
                    } catch (e: Exception) { error = e.message; payTarget = null }
                }
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(strings,
            onConfirm = {
                scope.launch {
                    try { withContext(Dispatchers.IO) { repo.deleteIncome(target.id) }; deleteTarget = null; onChanged() }
                    catch (e: Exception) { error = e.message; deleteTarget = null }
                }
            },
            onDismiss = { deleteTarget = null })
    }
}

@Composable
fun CustomerPaymentDialog(
    strings: UiStrings,
    profile: com.farmledger.app.data.FarmProfileEntity,
    income: IncomeEntity,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var amount by remember(income.id) { mutableStateOf(Money.minorToPlain(income.outstandingMinor)) }
    var dateText by remember(income.id) { mutableStateOf(Dates.format(Dates.todayEpochDay())) }
    var method by remember(income.id) { mutableStateOf(income.paymentMethod.ifBlank { "Cash" }) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings("record_payment")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${income.product}: ${moneyText(income.totalMinor, profile)} · ${strings("still_outstanding")}: ${moneyText(income.outstandingMinor, profile)}")
                MoneyField(amount, { amount = it }, strings("amount"))
                DateField(dateText, { dateText = it }, strings("date"))
                Text(strings("payment_method"), style = MaterialTheme.typography.labelLarge)
                ChoiceRow(listOf("Cash", "Mobile money", "Bank transfer", "Credit", "Other"), method, { method = it })
            }
        },
        confirmButton = { Button(onClick = { onSave(amount, dateText, method) }) { Text(strings("save")) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(strings("cancel")) } }
    )
}

@Composable
private fun IncomeForm(
    repo: FarmRepository,
    strings: UiStrings,
    customers: List<CustomerEntity> = emptyList(),
    categories: List<Pair<Long, String>>,
    groups: List<Pair<Long, String>>,
    cycles: List<Pair<Long, String>>,
    editing: IncomeEntity?,
    onCancel: () -> Unit,
    onSaved: () -> Unit,
    onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var categoryId by rememberSaveable(editing?.id) { mutableStateOf(editing?.categoryId ?: (categories.firstOrNull()?.first ?: 0L)) }
    var product by rememberSaveable(editing?.id) { mutableStateOf(editing?.product ?: "") }
    var quantity by rememberSaveable(editing?.id) { mutableStateOf(editing?.let { if (it.quantity == 0.0) "" else it.quantity.toString() } ?: "") }
    var unit by rememberSaveable(editing?.id) { mutableStateOf(editing?.unit ?: "kg") }
    var unitPrice by rememberSaveable(editing?.id) { mutableStateOf(editing?.let { if (it.unitPriceMinor == 0L) "" else Money.minorToPlain(it.unitPriceMinor) } ?: "") }
    var total by rememberSaveable(editing?.id) { mutableStateOf(editing?.let { Money.minorToPlain(it.totalMinor) } ?: "") }
    var received by rememberSaveable(editing?.id) { mutableStateOf(editing?.let { Money.minorToPlain(it.amountReceivedMinor) } ?: "") }
    var dateText by rememberSaveable(editing?.id) { mutableStateOf(Dates.format(editing?.epochDay ?: Dates.todayEpochDay())) }
    var customer by rememberSaveable(editing?.id) { mutableStateOf(editing?.customer ?: "") }
    var customerId by rememberSaveable(editing?.id) { mutableStateOf(editing?.customerId ?: 0L) }
    var method by rememberSaveable(editing?.id) { mutableStateOf(editing?.paymentMethod ?: "Cash") }
    var groupId by rememberSaveable(editing?.id) { mutableStateOf(editing?.livestockGroupId ?: 0L) }
    var cycleId by rememberSaveable(editing?.id) { mutableStateOf(editing?.cropCycleId ?: 0L) }
    var photo by rememberSaveable(editing?.id) { mutableStateOf(editing?.receiptPath ?: "") }
    var notes by rememberSaveable(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var newCategory by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val selectedCat = categories.firstOrNull { it.first == categoryId }?.second ?: ""
    val selectedGroup = groups.firstOrNull { it.first == groupId }?.second ?: strings("no_link")
    val selectedCycle = cycles.firstOrNull { it.first == cycleId }?.second ?: strings("no_link")

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (editing == null) strings("record_income") else strings("edit"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LabeledField(product, { product = it }, strings("product_sold"))
            DropdownField(strings("income_cat"), selectedCat, categories.map { it.first.toString() to it.second }) { categoryId = it.toLongOrNull() ?: 0L }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                LabeledField(newCategory, { newCategory = it }, strings("custom_category"), modifier = Modifier.weight(1f))
                OutlinedButton(onClick = {
                    if (newCategory.isNotBlank()) {
                        scope.launch {
                            try { withContext(Dispatchers.IO) { repo.addCategory(newCategory.trim(), "INCOME") }; newCategory = ""; onSaved() }
                            catch (e: Exception) { onError(e.message ?: "Error") }
                        }
                    }
                }) { Text(strings("add_category_btn")) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField(quantity, { quantity = it }, strings("quantity"), modifier = Modifier.weight(1f), keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                LabeledField(unit, { unit = it }, strings("unit"), modifier = Modifier.weight(1f))
            }
            MoneyField(unitPrice, { unitPrice = it }, strings("unit_price") + " (${strings("optional")})")
            MoneyField(total, { total = it }, strings("total"))
            MoneyField(received, { received = it }, strings("received_amt") + " — " + strings("optional"))
            Text(strings("still_outstanding") + " = " + strings("total") + " − " + strings("received_amt") + ". " + strings("optional") + ": " + strings("received_amt"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            DateField(dateText, { dateText = it }, strings("date"))
            // Pick a saved customer, or type a name for a new one (saved on Save).
            val pickedCustomer = customers.firstOrNull { it.id == customerId }
            DropdownField(
                strings("customer"),
                pickedCustomer?.name ?: customer.ifBlank { "\u2014" },
                listOf("0" to strings("select_customer"), "-1" to strings("new_customer")) +
                    customers.map { it.id.toString() to it.name }
            ) { value ->
                val id = value.toLongOrNull() ?: 0L
                if (id > 0L) {
                    customerId = id
                    customer = customers.firstOrNull { it.id == id }?.name ?: customer
                } else {
                    customerId = 0L
                    if (id == 0L) customer = ""
                }
            }
            if (pickedCustomer != null && pickedCustomer.phone.isNotBlank()) {
                Text("${strings("phone")}: ${pickedCustomer.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LabeledField(customer, { text ->
                customer = text
                customerId = customers.firstOrNull { it.name.equals(text.trim(), ignoreCase = true) }?.id ?: 0L
            }, strings("customer"))
            Text(strings("payment_method"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(listOf("Cash", "Mobile money", "Bank transfer", "Credit", "Other"), method, { method = it })
            DropdownField(strings("linked_group"), selectedGroup, listOf("0" to strings("no_group")) + groups.map { it.first.toString() to it.second }) { groupId = it.toLongOrNull() ?: 0L }
            DropdownField(strings("linked_cycle"), selectedCycle, listOf("0" to strings("no_link")) + cycles.map { it.first.toString() to it.second }) { cycleId = it.toLongOrNull() ?: 0L }
            PhotoField(photo, { photo = it }, strings)
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val totalMinor = Money.parseToMinor(total)
                val receivedMinor = if (received.isBlank()) 0L else Money.parseToMinor(received)
                val day = Dates.parse(dateText)
                if (totalMinor == null || totalMinor <= 0 || receivedMinor == null || day == null) {
                    onError(strings("amount_required") + " " + strings("date_required")); return@FormActions
                }
                if (receivedMinor > totalMinor) { onError(strings("received_amt") + " ≤ " + strings("total")); return@FormActions }
                val qty = quantity.toDoubleOrNull() ?: 0.0
                val up = Money.parseToMinor(unitPrice) ?: 0L
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            if (editing == null) {
                                repo.addIncome(
                                    categoryId = categoryId, product = product.trim(), quantity = qty, unit = unit.trim(),
                                    unitPriceMinor = up, totalMinor = totalMinor, amountReceivedMinor = receivedMinor,
                                    epochDay = day, customer = customer.trim(), paymentMethod = method,
                                    receiptPath = photo, notes = notes.trim(), cropCycleId = cycleId, livestockGroupId = groupId,
                                    customerId = customerId
                                )
                            } else {
                                repo.updateIncome(
                                    editing.copy(
                                        categoryId = categoryId, product = product.trim(), quantity = qty, unit = unit.trim(),
                                        unitPriceMinor = up, totalMinor = totalMinor, amountReceivedMinor = receivedMinor,
                                        epochDay = day, customer = customer.trim(), paymentMethod = method,
                                        receiptPath = photo, notes = notes.trim(), cropCycleId = cycleId, livestockGroupId = groupId,
                                        customerId = customerId
                                    )
                                )
                            }
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}
