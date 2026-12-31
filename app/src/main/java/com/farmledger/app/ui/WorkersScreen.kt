package com.farmledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.data.SalaryPaymentEntity
import com.farmledger.app.data.WorkerEntity
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WorkersScreen(
    repo: FarmRepository,
    strings: UiStrings,
    refreshKey: Int,
    onChanged: () -> Unit,
    openFormRequest: Boolean,
    onFormConsumed: () -> Unit
) {
    val data = rememberAllData(repo, refreshKey)
    val scope = rememberCoroutineScope()
    var showWorkerForm by remember { mutableStateOf(false) }
    var editingWorker by remember { mutableStateOf<WorkerEntity?>(null) }
    var showPayForm by remember { mutableStateOf(false) }
    var payWorkerId by remember { mutableStateOf(0L) }
    var editingPayment by remember { mutableStateOf<SalaryPaymentEntity?>(null) }
    var expandedWorkerId by remember { mutableStateOf(0L) }
    var deleteWorker by remember { mutableStateOf<WorkerEntity?>(null) }
    var deletePayment by remember { mutableStateOf<SalaryPaymentEntity?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(openFormRequest) {
        if (openFormRequest) {
            editingPayment = null
            showPayForm = true
            onFormConsumed()
        }
    }

    if (data == null) {
        Text(strings("no_activity"), modifier = Modifier.padding(16.dp)); return
    }
    val profile = data.profile
    val workers = data.workers
    val activeWorkers = workers.filter { it.status == "ACTIVE" }
    val currentMonth = Dates.monthKey(Dates.todayEpochDay())
    val payroll = activeWorkers.sumOf { it.monthlySalaryMinor }
    val paidThisMonth = data.salaryPayments.filter { it.monthKey == currentMonth }
    val paidWorkerIds = paidThisMonth.map { it.workerId }.toSet()
    val paidCount = activeWorkers.count { it.id in paidWorkerIds }
    val paidTotalThisMonth = paidThisMonth.sumOf { it.amountMinor }

    fun initials(name: String): String =
        name.trim().split(Regex("\\s+")).take(2).joinToString("") { it.firstOrNull()?.uppercase() ?: "" }.ifBlank { "?" }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings("workers"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Button(onClick = { editingWorker = null; showWorkerForm = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null); Text(strings("add_worker"))
                }
            }
            ErrorBanner(error)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("monthly_payroll"), moneyText(payroll, profile), Modifier.weight(1f))
                StatCard(
                    strings("paid_this_month"), "$paidCount / ${activeWorkers.size}",
                    Modifier.weight(1f),
                    accent = if (activeWorkers.isNotEmpty() && paidCount == activeWorkers.size) Color(0xFF1F6B3A) else Color(0xFFEF6C00),
                    sub = moneyText(paidTotalThisMonth, profile)
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { editingPayment = null; payWorkerId = 0L; showPayForm = true }, modifier = Modifier.fillMaxWidth()) {
                Text("💵 ${strings("record_salary")}")
            }
            Spacer(Modifier.height(6.dp))
        }
        if (showWorkerForm) {
            item {
                WorkerForm(repo, strings, editingWorker,
                    onCancel = { showWorkerForm = false; editingWorker = null },
                    onSaved = { showWorkerForm = false; editingWorker = null; error = null; onChanged() },
                    onError = { error = it })
            }
        }
        if (showPayForm) {
            item {
                SalaryPaymentForm(
                    repo = repo, strings = strings,
                    workers = activeWorkers.ifEmpty { workers },
                    presetWorkerId = payWorkerId,
                    editing = editingPayment,
                    onCancel = { showPayForm = false; editingPayment = null; payWorkerId = 0L },
                    onSaved = { showPayForm = false; editingPayment = null; payWorkerId = 0L; error = null; onChanged() },
                    onError = { error = it }
                )
            }
        }
        item { SectionTitle("${strings("workers")} (${workers.size})") }
        if (workers.isEmpty()) item { EmptyState(strings("no_records")) }
        items(workers) { w ->
            val isPaid = w.id in paidWorkerIds
            val wPayments = data.salaryPayments.filter { it.workerId == w.id }
            val wTotal = wPayments.sumOf { it.amountMinor }
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable {
                    expandedWorkerId = if (expandedWorkerId == w.id) 0L else w.id
                }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape)
                                .background(Color(0xFFDCE9DC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(initials(w.name), fontWeight = FontWeight.ExtraBold, color = Color(0xFF1F6B3A))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                listOf(w.role, w.phone).filter { it.isNotBlank() }.joinToString(" · ") +
                                    if (w.status != "ACTIVE") " · ${strings("left_s")}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${strings("monthly_salary")}: ${moneyText(w.monthlySalaryMinor, profile)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (w.status == "ACTIVE") {
                            Text(
                                if (isPaid) "✓ ${strings("paid_this_month")}" else strings("not_paid_yet"),
                                color = if (isPaid) Color(0xFF1F6B3A) else Color(0xFFEF6C00),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = { editingWorker = w; showWorkerForm = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = strings("edit"))
                        }
                        IconButton(onClick = { deleteWorker = w }) {
                            Icon(Icons.Filled.Delete, contentDescription = strings("delete"))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (w.status == "ACTIVE" && !isPaid) {
                            Button(onClick = {
                                editingPayment = null; payWorkerId = w.id; showPayForm = true
                            }) { Text("💵 ${strings("pay_salary")}") }
                        }
                        Text(
                            "${strings("salary_history")}: ${wPayments.size} · ${moneyText(wTotal, profile)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (expandedWorkerId == w.id) {
                        Spacer(Modifier.height(10.dp))
                        if (wPayments.isEmpty()) {
                            Text(strings("no_records"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            wPayments.forEach { pay ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pay.monthKey, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Text("${Dates.format(pay.epochDay)} · ${pay.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(moneyText(pay.amountMinor, profile), fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { editingPayment = pay; payWorkerId = w.id; showPayForm = true }) {
                                        Icon(Icons.Filled.Edit, contentDescription = strings("edit"))
                                    }
                                    IconButton(onClick = { deletePayment = pay }) {
                                        Icon(Icons.Filled.Delete, contentDescription = strings("delete"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { SectionTitle(strings("salary_history")) }
        if (data.salaryPayments.isEmpty()) item { EmptyState(strings("no_records")) }
        items(data.salaryPayments.take(15)) { pay ->
            val wname = workers.firstOrNull { it.id == pay.workerId }?.name ?: "#${pay.workerId}"
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$wname · ${pay.monthKey}", fontWeight = FontWeight.SemiBold)
                        Text("${Dates.format(pay.epochDay)} · ${pay.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("-" + moneyText(pay.amountMinor, profile), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    deleteWorker?.let { target ->
        ConfirmDeleteDialog(strings,
            onConfirm = {
                scope.launch {
                    try { withContext(Dispatchers.IO) { repo.deleteWorker(target.id) }; deleteWorker = null; onChanged() }
                    catch (e: Exception) { error = e.message; deleteWorker = null }
                }
            },
            onDismiss = { deleteWorker = null })
    }
    deletePayment?.let { target ->
        ConfirmDeleteDialog(strings,
            onConfirm = {
                scope.launch {
                    try { withContext(Dispatchers.IO) { repo.deleteSalaryPayment(target.id) }; deletePayment = null; onChanged() }
                    catch (e: Exception) { error = e.message; deletePayment = null }
                }
            },
            onDismiss = { deletePayment = null })
    }
}

@Composable
private fun WorkerForm(
    repo: FarmRepository, strings: UiStrings, editing: WorkerEntity?,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var role by remember(editing?.id) { mutableStateOf(editing?.role ?: "") }
    var phone by remember(editing?.id) { mutableStateOf(editing?.phone ?: "") }
    var salary by remember(editing?.id) { mutableStateOf(editing?.let { Money.minorToPlain(it.monthlySalaryMinor) } ?: "") }
    var startDate by remember(editing?.id) { mutableStateOf(Dates.format(editing?.startEpochDay ?: Dates.todayEpochDay())) }
    var status by remember(editing?.id) { mutableStateOf(editing?.status ?: "ACTIVE") }
    var notes by remember(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var saving by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (editing == null) strings("add_worker") else strings("edit"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LabeledField(name, { name = it }, strings("worker_name"))
            LabeledField(role, { role = it }, strings("role"))
            LabeledField(phone, { phone = it }, strings("phone"), keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone)
            MoneyField(salary, { salary = it }, strings("monthly_salary"))
            DateField(startDate, { startDate = it }, strings("start_date"))
            Text(strings("status"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(
                listOf("ACTIVE", "LEFT"),
                status,
                { status = it }
            )
            Text(
                if (status == "ACTIVE") strings("active") else strings("mark_left"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val minor = Money.parseToMinor(salary)
                val day = Dates.parse(startDate)
                if (name.isBlank() || minor == null || day == null) {
                    onError(strings("amount_required") + " " + strings("date_required")); return@FormActions
                }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            val w = WorkerEntity(
                                id = editing?.id ?: 0L, name = name.trim(), role = role.trim(), phone = phone.trim(),
                                monthlySalaryMinor = minor, startEpochDay = day, status = status, notes = notes.trim()
                            )
                            if (editing == null) repo.addWorker(w) else repo.updateWorker(w)
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}

@Composable
private fun SalaryPaymentForm(
    repo: FarmRepository, strings: UiStrings,
    workers: List<WorkerEntity>,
    presetWorkerId: Long,
    editing: SalaryPaymentEntity?,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var workerId by remember(editing?.id, presetWorkerId) {
        mutableStateOf(editing?.workerId ?: presetWorkerId.takeIf { it != 0L } ?: (workers.firstOrNull()?.id ?: 0L))
    }
    val selectedWorker = workers.firstOrNull { it.id == workerId }
    var monthKey by remember(editing?.id, presetWorkerId) {
        mutableStateOf(editing?.monthKey ?: Dates.monthKey(Dates.todayEpochDay()))
    }
    var amount by remember(editing?.id, presetWorkerId) {
        mutableStateOf(
            editing?.let { Money.minorToPlain(it.amountMinor) }
                ?: selectedWorker?.let { if (it.monthlySalaryMinor > 0) Money.minorToPlain(it.monthlySalaryMinor) else "" }
                ?: ""
        )
    }
    var dateText by remember(editing?.id) { mutableStateOf(Dates.format(editing?.epochDay ?: Dates.todayEpochDay())) }
    var method by remember(editing?.id) { mutableStateOf(editing?.paymentMethod ?: "Cash") }
    var notes by remember(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var saving by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(strings("record_salary"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            DropdownField(
                strings("workers"),
                selectedWorker?.name ?: "",
                workers.map { it.id.toString() to it.name }
            ) { chosen ->
                workerId = chosen.toLongOrNull() ?: 0L
                val w = workers.firstOrNull { it.id == workerId }
                if (w != null && editing == null) {
                    amount = Money.minorToPlain(w.monthlySalaryMinor)
                }
            }
            LabeledField(monthKey, { monthKey = it }, strings("payment_month"), supporting = "YYYY-MM")
            MoneyField(amount, { amount = it }, strings("amount"))
            DateField(dateText, { dateText = it }, strings("date"))
            Text(strings("payment_method"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(listOf("Cash", "Mobile money", "Bank transfer", "Credit", "Other"), method, { method = it })
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val minor = Money.parseToMinor(amount)
                val day = Dates.parse(dateText)
                if (minor == null || minor <= 0 || day == null || workerId == 0L) {
                    onError(strings("amount_required") + " " + strings("date_required")); return@FormActions
                }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            if (editing == null) {
                                repo.recordSalaryPayment(workerId, minor, day, monthKey.trim(), method, notes.trim())
                            } else {
                                repo.updateSalaryPayment(
                                    editing.copy(
                                        amountMinor = minor, epochDay = day, monthKey = monthKey.trim(),
                                        paymentMethod = method, notes = notes.trim()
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
