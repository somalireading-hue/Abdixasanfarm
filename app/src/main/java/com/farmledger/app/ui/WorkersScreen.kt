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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.farmledger.app.domain.SalaryCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    var payPresetMonth by remember { mutableStateOf<String?>(null) }
    var payPresetAmount by remember { mutableStateOf<Long?>(null) }
    var editingPayment by remember { mutableStateOf<SalaryPaymentEntity?>(null) }
    var deleteWorkerTarget by remember { mutableStateOf<WorkerEntity?>(null) }
    var deletePayment by remember { mutableStateOf<SalaryPaymentEntity?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(openFormRequest) {
        if (openFormRequest) {
            editingPayment = null
            showWorkerForm = false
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
    val todayDay = Dates.todayEpochDay()
    val currentMonth = Dates.monthKey(todayDay)
    val payroll = activeWorkers.sumOf { it.monthlySalaryMinor }
    val paidThisMonthList = data.salaryPayments.filter { it.monthKey == currentMonth }
    val paidWorkerIds = paidThisMonthList.map { it.workerId }.toSet()
    val paidCount = activeWorkers.count { it.id in paidWorkerIds }
    val paidTotalThisMonth = paidThisMonthList.sumOf { it.amountMinor }

    fun statementFor(w: WorkerEntity): List<SalaryCalculator.MonthOwed> =
        SalaryCalculator.statement(
            startEpochDay = w.startEpochDay,
            leftEpochDay = w.leftEpochDay,
            fallbackMonthlyMinor = w.monthlySalaryMinor,
            rates = data.salaryRates.filter { it.workerId == w.id }
                .map { SalaryCalculator.RatePoint(it.effectiveEpochDay, it.amountMinor) },
            payments = data.salaryPayments.filter { it.workerId == w.id }.map { it.monthKey to it.amountMinor },
            todayEpochDay = todayDay
        )

    val statements: Map<Long, List<SalaryCalculator.MonthOwed>> = workers.associate { it.id to statementFor(it) }
    val totalOwedAll = statements.values.sumOf { SalaryCalculator.totalOwed(it) }
    val unpaidMonthsCount = statements.values.sumOf { rows -> rows.count { it.owedMinor > 0L } }

    /** Oldest unpaid month + amount still owed for it (or the next due month). */
    fun presetFor(w: WorkerEntity): Pair<String, Long> {
        val rows = statements[w.id].orEmpty()
        val oldest = SalaryCalculator.oldestUnpaid(rows)
        if (oldest != null) return oldest.monthKey to oldest.owedMinor
        val cur = SalaryCalculator.monthKeyOf(todayDay)
        val month = if (rows.lastOrNull()?.monthKey == cur) {
            YearMonth.parse(cur, DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)).plusMonths(1)
                .format(DateTimeFormatter.ofPattern("yyyy-MM", Locale.US))
        } else cur
        val rates = data.salaryRates.filter { it.workerId == w.id }
            .map { SalaryCalculator.RatePoint(it.effectiveEpochDay, it.amountMinor) }
        return month to SalaryCalculator.rateForMonth(month, rates, w.monthlySalaryMinor)
    }

    fun openPayFor(w: WorkerEntity?) {
        editingPayment = null
        showWorkerForm = false
        payWorkerId = w?.id ?: 0L
        if (w != null) {
            val (m, amt) = presetFor(w)
            payPresetMonth = m; payPresetAmount = amt
        } else {
            payPresetMonth = null; payPresetAmount = null
        }
        showPayForm = true
    }

    fun initials(name: String): String =
        name.trim().split(Regex("\\s+")).take(2).joinToString("") { it.firstOrNull()?.uppercase() ?: "" }.ifBlank { "?" }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings("workers"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Button(onClick = {
                    editingWorker = null; showPayForm = false; showWorkerForm = true
                }) {
                    Icon(Icons.Filled.Add, contentDescription = null); Text(strings("add_worker"))
                }
            }
            ErrorBanner(error)
            Spacer(Modifier.height(10.dp))
            // Total salary owed across all workers (due months minus payments).
            // This is informational only: it is not a transaction and has not
            // reduced cash — cash only moves when a payment is recorded.
            StatCard(
                strings("total_owed"),
                moneyText(totalOwedAll, profile),
                Modifier.fillMaxWidth(),
                accent = if (totalOwedAll > 0L) Color(0xFFC62828) else Color(0xFF1F6B3A),
                sub = "${strings("unpaid_months")}: $unpaidMonthsCount"
            )
            Spacer(Modifier.height(12.dp))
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
            OutlinedButton(onClick = { openPayFor(activeWorkers.firstOrNull { SalaryCalculator.totalOwed(statements[it.id].orEmpty()) > 0L } ?: activeWorkers.firstOrNull()) }, modifier = Modifier.fillMaxWidth()) {
                Text(strings("record_salary"))
            }
            Spacer(Modifier.height(6.dp))
        }
        item {
            ExportButtonsRow(
                strings, strings("workers"), profile.name, "FarmLedger_Workers",
                headers = listOf(strings("worker_name"), strings("role"), strings("phone"), strings("monthly_salary"), strings("start_date"), strings("leaving_date"), strings("status"), strings("total_paid"), strings("salary_owed")),
                rows = workers.map { w ->
                    val st = statements[w.id].orEmpty()
                    val paidTotal = data.salaryPayments.filter { it.workerId == w.id }.sumOf { it.amountMinor }
                    listOf(
                        w.name, w.role, w.phone, Money.minorToPlain(w.monthlySalaryMinor),
                        Dates.format(w.startEpochDay), if (w.leftEpochDay > 0L) Dates.format(w.leftEpochDay) else "—",
                        if (w.status == "ACTIVE") strings("active") else strings("left_s"),
                        Money.minorToPlain(paidTotal), Money.minorToPlain(SalaryCalculator.totalOwed(st))
                    )
                },
                totalLabel = strings("salary_owed"),
                totalText = moneyText(totalOwedAll, profile)
            )
        }
        item { SectionTitle("${strings("workers")} (${workers.size})") }
        if (workers.isEmpty()) item { EmptyState(strings("no_records")) }
        items(workers) { w ->
            val rows = statements[w.id].orEmpty()
            val owed = SalaryCalculator.totalOwed(rows)
            var menuOpen by remember(w.id) { mutableStateOf(false) }
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(CircleShape).background(Color(0xFFDCE9DC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(initials(w.name), fontWeight = FontWeight.ExtraBold, color = Color(0xFF1F6B3A))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(
                                listOf(w.role, w.phone).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (w.status != "ACTIVE") {
                            Text(
                                strings("left_s"),
                                color = Color(0xFFEF6C00),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = strings("edit"))
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(strings("edit")) },
                                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        editingWorker = w; showPayForm = false; showWorkerForm = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings("delete"), color = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        menuOpen = false
                                        deleteWorkerTarget = w
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${strings("monthly_salary")}: ${moneyText(w.monthlySalaryMinor, profile)}", style = MaterialTheme.typography.bodyMedium)
                        if (w.startEpochDay > 0L) {
                            Text(
                                "${strings("start_date")}: ${Dates.format(w.startEpochDay)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (w.leftEpochDay > 0L) {
                        Text(
                            "${strings("leaving_date")}: ${Dates.format(w.leftEpochDay)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    // Amount owed (full width) + the unpaid due months.
                    if (owed > 0L) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(strings("salary_owed"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                moneyText(owed, profile),
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFC62828)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        rows.filter { it.owedMinor > 0L }.forEach { m ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(m.monthKey, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${strings("due_monthly_salary")} ${moneyText(m.rateMinor, profile)}" +
                                        if (m.hasPayment) " · ${strings("paid_amt")} ${moneyText(m.paidMinor, profile)}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "-${moneyText(m.owedMinor, profile)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC62828)
                                )
                            }
                        }
                    } else if (rows.isNotEmpty()) {
                        Text(
                            strings("all_paid_due"),
                            color = Color(0xFF1F6B3A),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text(
                            strings("no_salary_owed"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (w.status == "ACTIVE" || owed > 0L) {
                            Button(onClick = { openPayFor(w) }) { Text(strings("pay_salary")) }
                        }
                        Text(
                            "${strings("salary_history")}: ${data.salaryPayments.count { it.workerId == w.id }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                    IconButton(onClick = {
                        editingPayment = pay; payWorkerId = pay.workerId
                        payPresetMonth = pay.monthKey; payPresetAmount = pay.amountMinor
                        showWorkerForm = false; showPayForm = true
                    }) {
                        Icon(Icons.Filled.Edit, contentDescription = strings("edit"))
                    }
                    IconButton(onClick = { deletePayment = pay }) {
                        Icon(Icons.Filled.Delete, contentDescription = strings("delete"))
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    // Forms open in a bottom sheet, one at a time.
    if (showWorkerForm) {
        FormBottomSheet(onDismiss = { showWorkerForm = false; editingWorker = null }) {
            WorkerForm(repo, strings, editingWorker,
                onCancel = { showWorkerForm = false; editingWorker = null },
                onSaved = { showWorkerForm = false; editingWorker = null; error = null; onChanged() },
                onError = { error = it })
        }
    }
    if (showPayForm) {
        FormBottomSheet(onDismiss = { showPayForm = false; editingPayment = null; payWorkerId = 0L }) {
            SalaryPaymentForm(
                repo = repo, strings = strings,
                workers = activeWorkers.ifEmpty { workers },
                presetWorkerId = payWorkerId,
                presetMonthKey = payPresetMonth,
                presetAmountMinor = payPresetAmount,
                editing = editingPayment,
                onCancel = { showPayForm = false; editingPayment = null; payWorkerId = 0L },
                onSaved = { showPayForm = false; editingPayment = null; payWorkerId = 0L; error = null; onChanged() },
                onError = { error = it }
            )
        }
    }

    deleteWorkerTarget?.let { target ->
        ConfirmDeleteDialog(strings,
            onConfirm = {
                scope.launch {
                    try { withContext(Dispatchers.IO) { repo.deleteWorker(target.id) }; deleteWorkerTarget = null; onChanged() }
                    catch (e: Exception) { error = e.message; deleteWorkerTarget = null }
                }
            },
            onDismiss = { deleteWorkerTarget = null })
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
    var leftDate by remember(editing?.id) {
        mutableStateOf(editing?.leftEpochDay?.takeIf { it > 0L }?.let { Dates.format(it) } ?: "")
    }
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
            if (editing != null) {
                Text(strings("salary_rate_note"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DateField(startDate, { startDate = it }, strings("start_date"))
            Text(strings("status"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(
                listOf(strings("active"), strings("left_s")),
                if (status == "ACTIVE") strings("active") else strings("left_s"),
                { status = if (it == strings("active")) "ACTIVE" else "LEFT" }
            )
            LabeledField(leftDate, { leftDate = it }, strings("leaving_date"))
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val minor = Money.parseToMinor(salary)
                val day = Dates.parse(startDate)
                val leftBlank = leftDate.isBlank()
                val leftDay = if (leftBlank) 0L else Dates.parse(leftDate)
                if (name.isBlank() || minor == null || day == null || leftDay == null) {
                    onError(strings("amount_required") + " " + strings("date_required")); return@FormActions
                }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            val w = WorkerEntity(
                                id = editing?.id ?: 0L, name = name.trim(), role = role.trim(), phone = phone.trim(),
                                monthlySalaryMinor = minor, startEpochDay = day, status = status, notes = notes.trim(),
                                createdAt = editing?.createdAt ?: System.currentTimeMillis(), leftEpochDay = leftDay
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
    presetMonthKey: String?,
    presetAmountMinor: Long?,
    editing: SalaryPaymentEntity?,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var workerId by remember(editing?.id, presetWorkerId) {
        mutableStateOf(editing?.workerId ?: presetWorkerId.takeIf { it != 0L } ?: (workers.firstOrNull()?.id ?: 0L))
    }
    val selectedWorker = workers.firstOrNull { it.id == workerId }
    var monthKey by remember(editing?.id, presetWorkerId, presetMonthKey) {
        mutableStateOf(editing?.monthKey ?: presetMonthKey ?: Dates.monthKey(Dates.todayEpochDay()))
    }
    var amount by remember(editing?.id, presetWorkerId, presetMonthKey, presetAmountMinor) {
        mutableStateOf(
            editing?.let { Money.minorToPlain(it.amountMinor) }
                ?: presetAmountMinor?.takeIf { it > 0L }?.let { Money.minorToPlain(it) }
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
                    // Default the amount to the selected worker's salary, keeping
                    // an explicit preset amount when the same worker was chosen.
                    if (presetAmountMinor == null || presetWorkerId != w.id) {
                        amount = if (w.monthlySalaryMinor > 0) Money.minorToPlain(w.monthlySalaryMinor) else ""
                    }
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
