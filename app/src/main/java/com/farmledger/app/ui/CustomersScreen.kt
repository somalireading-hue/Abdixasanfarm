package com.farmledger.app.ui

import android.widget.Toast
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.farmledger.app.data.CustomerEntity
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.data.IncomeEntity
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.Money
import com.farmledger.app.export.Exporters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Exact-name key: trimmed, single-spaced, case-folded. Similar names stay different customers. */
fun customerNameKey(name: String): String =
    name.trim().replace(Regex("\\s+"), " ").lowercase()

/**
 * All invoices belonging to [customer]: linked by customerId, plus (for
 * not-yet-linked historical rows) incomes whose typed customer name exactly
 * matches this customer's name. Sorted oldest first.
 */
fun incomesForCustomer(incomes: List<IncomeEntity>, customer: CustomerEntity): List<IncomeEntity> {
    val key = customerNameKey(customer.name)
    return incomes
        .filter { it.customerId == customer.id || (it.customerId == 0L && customerNameKey(it.customer) == key) }
        .sortedWith(compareBy({ it.epochDay }, { it.id }))
}

private fun quantityText(income: IncomeEntity): String {
    if (income.quantity == 0.0) return ""
    val qty = if (income.quantity == income.quantity.toLong().toDouble()) income.quantity.toLong().toString() else income.quantity.toString()
    return "$qty ${income.unit}".trim()
}

@Composable
fun CustomersScreen(
    repo: FarmRepository,
    strings: UiStrings,
    refreshKey: Int,
    onChanged: () -> Unit
) {
    val data = rememberAllData(repo, refreshKey)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CustomerEntity?>(null) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var payTarget by remember { mutableStateOf<IncomeEntity?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    if (data == null) {
        Text(strings("no_activity"), modifier = Modifier.padding(16.dp)); return
    }
    val profile = data.profile
    val customers = data.customers.filter {
        search.isBlank() || it.name.contains(search, true) || it.phone.contains(search, true)
    }
    val selected = selectedId?.let { id -> data.customers.firstOrNull { it.id == id } }
    val selectedIncomes = selected?.let { incomesForCustomer(data.incomes, it) } ?: emptyList()
    val selectedPayments = data.payments.filter { p -> selectedIncomes.any { it.id == p.incomeId } }
        .sortedByDescending { it.epochDay }
    val selectedOwed = selectedIncomes.sumOf { it.outstandingMinor }

    fun statementFile(): java.io.File {
        val cust = selected ?: error("No customer selected")
        val rows = selectedIncomes.map { inc ->
            val item = inc.product.ifBlank { inc.categoryName }
            val qty = quantityText(inc)
            listOf(
                inc.invoiceId, Dates.format(inc.epochDay),
                if (qty.isBlank()) item else "$item ($qty)",
                Money.minorToPlain(inc.totalMinor), Money.minorToPlain(inc.amountReceivedMinor),
                Money.minorToPlain(inc.outstandingMinor)
            )
        }.toMutableList()
        if (selectedPayments.isNotEmpty()) {
            rows.add(listOf("", "", strings("payment_history"), "", "", ""))
            selectedPayments.asReversed().forEach { p ->
                val inv = selectedIncomes.firstOrNull { it.id == p.incomeId }
                rows.add(
                    listOf(
                        inv?.invoiceId ?: "", Dates.format(p.epochDay),
                        p.paymentMethod, "", Money.minorToPlain(p.amountMinor), ""
                    )
                )
            }
        }
        return Exporters.writePdfFile(
            context, "CustomerStatement_${cust.id}.pdf", strings("customer_statement"), cust.name,
            listOf(strings("invoice_id"), strings("date"), strings("description"), strings("total"), strings("received_amt"), strings("still_outstanding")),
            rows, strings("cust_total_owed"), moneyText(selectedOwed, profile)
        )
    }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings("customers"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button(onClick = { editing = null; showForm = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null); Text(strings("add_customer"))
                }
            }
            ErrorBanner(error)
            Spacer(Modifier.height(8.dp))
            if (selected == null) {
                LabeledField(search, { search = it }, strings("search"))
            }
        }

        if (selected == null) {
            if (customers.isEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    EmptyState(strings("no_customers"))
                }
            }
            items(customers) { cust ->
                val custIncomes = incomesForCustomer(data.incomes, cust)
                val owed = custIncomes.sumOf { it.outstandingMinor }
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { selectedId = cust.id }) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cust.name, fontWeight = FontWeight.Bold)
                                if (cust.phone.isNotBlank()) {
                                    Text("${strings("phone")}: ${cust.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (cust.notes.isNotBlank()) {
                                    Text(cust.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "${strings("invoices")}: ${custIncomes.size} · ${strings("cust_total_owed")}: ${moneyText(owed, profile)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (owed > 0) Color(0xFFEF6C00) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (owed > 0) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                            IconButton(onClick = { editing = cust; showForm = true }) {
                                Icon(Icons.Filled.Edit, contentDescription = strings("edit_customer"))
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        } else {
            item {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { selectedId = null }) { Text("← " + strings("back")) }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selected.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        if (selected.phone.isNotBlank()) {
                            Text("${strings("phone")}: ${selected.phone}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (selected.notes.isNotBlank()) {
                            Text(selected.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { editing = selected; showForm = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = strings("edit_customer"))
                    }
                }
                Spacer(Modifier.height(8.dp))
                StatCard(
                    strings("cust_total_owed"), moneyText(selectedOwed, profile), Modifier.fillMaxWidth(),
                    accent = if (selectedOwed > 0) Color(0xFFEF6C00) else Color(0xFF2E7D32),
                    sub = "${strings("invoices")}: ${selectedIncomes.size}"
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) { statementFile() }
                                    Exporters.openPdf(context, file, strings("no_pdf_app"))
                                } catch (e: Exception) {
                                    Toast.makeText(context, strings("export_failed"), Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(strings("export_pdf_short")) }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) { statementFile() }
                                    Exporters.shareFile(context, file, "application/pdf", strings("share_t"))
                                } catch (e: Exception) {
                                    Toast.makeText(context, strings("export_failed"), Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(strings("share_t")) }
                }
                SectionTitle(strings("invoices"))
            }
            if (selectedIncomes.isEmpty()) {
                item { EmptyState(strings("no_records")) }
            }
            items(selectedIncomes) { inc ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inc.product.ifBlank { inc.categoryName }, fontWeight = FontWeight.Bold)
                                if (inc.invoiceId.isNotBlank()) {
                                    Text("${strings("invoice_id")}: ${inc.invoiceId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                val qty = quantityText(inc)
                                Text(
                                    "${inc.categoryName} · ${Dates.format(inc.epochDay)}" + if (qty.isNotBlank()) " · $qty" else "",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("${strings("received_amt")}: ${moneyText(inc.amountReceivedMinor, profile)}", style = MaterialTheme.typography.bodySmall)
                                if (inc.outstandingMinor > 0) {
                                    Text("${strings("still_outstanding")}: ${moneyText(inc.outstandingMinor, profile)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFEF6C00), fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Text(moneyText(inc.totalMinor, profile), fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                        }
                        if (inc.outstandingMinor > 0) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(onClick = { payTarget = inc }) { Text(strings("record_payment")) }
                        }
                    }
                }
            }
            item { SectionTitle(strings("payment_history")) }
            if (selectedPayments.isEmpty()) {
                item { EmptyState(strings("no_records")) }
            }
            items(selectedPayments) { p ->
                val inv = selectedIncomes.firstOrNull { it.id == p.incomeId }
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${Dates.format(p.epochDay)} · ${p.paymentMethod}", style = MaterialTheme.typography.bodyMedium)
                            if (inv != null && inv.invoiceId.isNotBlank()) {
                                Text("${strings("invoice_id")}: ${inv.invoiceId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (p.notes.isNotBlank()) {
                                Text(p.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(moneyText(p.amountMinor, profile), fontWeight = FontWeight.Bold)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showForm) {
        FormBottomSheet(onDismiss = { showForm = false; editing = null }) {
            CustomerForm(
                repo = repo, strings = strings, editing = editing,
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
}

@Composable
private fun CustomerForm(
    repo: FarmRepository,
    strings: UiStrings,
    editing: CustomerEntity?,
    onCancel: () -> Unit,
    onSaved: () -> Unit,
    onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var phone by rememberSaveable(editing?.id) { mutableStateOf(editing?.phone ?: "") }
    var notes by rememberSaveable(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var saving by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (editing == null) strings("add_customer") else strings("edit_customer"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LabeledField(name, { name = it }, strings("name"))
            LabeledField(phone, { phone = it }, strings("phone"), keyboardType = KeyboardType.Phone)
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                if (name.isBlank()) {
                    onError(strings("name_required")); return@FormActions
                }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            if (editing == null) repo.addCustomer(name, phone, notes)
                            else repo.updateCustomer(editing.copy(name = name, phone = phone, notes = notes))
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}
