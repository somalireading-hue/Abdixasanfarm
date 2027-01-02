package com.farmledger.app.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.OpenableColumns
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.farmledger.app.LegacyPickerBridge
import com.farmledger.app.data.FarmProfileEntity
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.Money
import com.farmledger.app.domain.TxType
import com.farmledger.app.export.Exporters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

private val CURRENCIES = listOf(
    "USD" to "$", "SLSH" to "SlSh", "SOS" to "SSh", "EUR" to "€", "GBP" to "£",
    "KES" to "KSh", "ETB" to "Br", "AED" to "AED", "SAR" to "SAR", "NGN" to "₦",
    "INR" to "₹", "PKR" to "Rs"
)

@Composable
fun SettingsScreen(
    repo: FarmRepository,
    strings: UiStrings,
    lang: String,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (String) -> Unit = {},
    refreshKey: Int,
    onChanged: () -> Unit
) {
    val data = rememberAllData(repo, refreshKey)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }

    if (data == null) {
        Text(strings("no_activity"), modifier = Modifier.padding(16.dp)); return
    }
    val profile = data.profile

    var farmName by remember(profile.name) { mutableStateOf(profile.name) }
    var owner by remember(profile.ownerName) { mutableStateOf(profile.ownerName) }
    var location by remember(profile.location) { mutableStateOf(profile.location) }
    var currencyCode by remember(profile.currencyCode) { mutableStateOf(profile.currencyCode) }
    var currencySymbol by remember(profile.currencySymbol) { mutableStateOf(profile.currencySymbol) }
    var openingCash by remember(profile.openingCashMinor) { mutableStateOf(Money.minorToPlain(profile.openingCashMinor)) }

    var customUnits by remember(data.settings["customUnits"]) {
        mutableStateOf(data.settings["customUnits"] ?: "kg, g, litres, bags, sacks, acres, hectares, animals")
    }
    var defaultUnit by remember(data.settings["defaultUnit"]) {
        mutableStateOf(data.settings["defaultUnit"] ?: "kg")
    }

    var newPin by remember { mutableStateOf("") }
    var themePrefLocal by remember { mutableStateOf<String?>(null) }
    val themePref = themePrefLocal ?: data?.settings?.get("theme") ?: "system"
    var bioEnabled by remember(refreshKey) { mutableStateOf(PinStore.isBiometricEnabled(context)) }
    var hasPin by remember(refreshKey) { mutableStateOf(PinStore.hasPin(context)) }

    var showCapitalForm by remember { mutableStateOf(false) }
    var showWithdrawalForm by remember { mutableStateOf(false) }
    var showLoanForm by remember { mutableStateOf(false) }
    var editingTxId by remember { mutableStateOf(0L) }
    var deleteTxId by remember { mutableStateOf(0L) }
    var deleteLoanId by remember { mutableStateOf(0L) }
    var repayLoanId by remember { mutableStateOf(0L) }
    var confirmErase by remember { mutableStateOf(false) }
    var restoreBusy by remember { mutableStateOf(false) }

    // ---- Backup export (Save-As) and restore (Open-Document) ----
    // Manual startActivityForResult via LegacyPickerBridge (see MainActivity):
    // bypasses the AndroidX result registry, which on the user's phone
    // silently did nothing for these launches. Every tap/launch/result is
    // logged (logcat tag FarmLedgerPicker) and failures are shown on screen
    // (Toast + banner here in the card, not only at the top of the list).
    // Success is only reported AFTER bytes are actually written/restored.
    var pendingRestoreDb by remember { mutableStateOf<ByteArray?>(null) }
    var pendingRestoreText by remember { mutableStateOf<String?>(null) }
    var pendingRestoreName by remember { mutableStateOf("") }
    var confirmRestore by remember { mutableStateOf(false) }
    var backupInfo by remember { mutableStateOf<String?>(null) }
    var pickerLaunchStartedAt by remember { mutableStateOf(0L) }
    var pickerLaunchAttempt by remember { mutableStateOf(0) }

    fun backupFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return "FarmLedger_Backup_$stamp.farmledger-backup.json"
    }

    fun displayNameOf(uri: android.net.Uri): String {
        val fromCursor = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        return fromCursor?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment ?: "backup"
    }

    fun launchPicker(intent: Intent, code: Int, label: String, attempt: Int) {
        pickerLaunchStartedAt = System.currentTimeMillis()
        pickerLaunchAttempt = attempt
        try {
            Log.i(PICKER_TAG, "Tap: $label (attempt=$attempt) -> startActivityForResult(action=${intent.action}, type=${intent.type}, code=$code)")
            val activity = findActivity(context) ?: throw IllegalStateException("Activity not found")
            Log.i(PICKER_TAG, "Launching $label on ${activity.javaClass.simpleName}")
            activity.startActivityForResult(intent, code)
            Log.i(PICKER_TAG, "Launched $label")
        } catch (t: Throwable) {
            Log.e(PICKER_TAG, "FAILED to launch $label", t)
            val detail = t.message?.takeIf { it.isNotBlank() } ?: t.javaClass.simpleName
            error = "$detail — ${strings("picker_failed")}"
            Toast.makeText(context, strings("picker_failed"), Toast.LENGTH_LONG).show()
        }
    }

    fun launchCreateDocument(attempt: Int = 0) {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = if (attempt == 0) "application/json" else "*/*"
            putExtra(Intent.EXTRA_TITLE, backupFileName())
        }
        launchPicker(intent, LegacyPickerBridge.REQUEST_BACKUP_CREATE, "Export backup file", attempt)
    }

    fun launchOpenDocument(attempt: Int = 0) {
        val intent = if (attempt == 0) {
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
        } else {
            Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
        }
        launchPicker(intent, LegacyPickerBridge.REQUEST_BACKUP_OPEN, "Restore from backup", attempt)
    }

    fun handlePickerCancelled(label: String, retry: () -> Unit) {
        val tookMs = System.currentTimeMillis() - pickerLaunchStartedAt
        Log.w(PICKER_TAG, "$label picker returned RESULT_CANCELED after ${tookMs}ms (attempt=$pickerLaunchAttempt)")
        if (tookMs < 1200L) {
            if (pickerLaunchAttempt == 0) {
                Log.w(PICKER_TAG, "$label picker failed instantly; retrying once with fallback intent")
                retry()
            } else {
                Log.e(PICKER_TAG, "$label picker failed instantly twice")
                error = strings("picker_failed")
                Toast.makeText(context, strings("picker_failed"), Toast.LENGTH_LONG).show()
            }
        }
    }

    DisposableEffect(Unit) {
        val handler: (Int, Int, Intent?) -> Unit = { code, resultCode, data ->
            val uri = data?.data
            when (code) {
                LegacyPickerBridge.REQUEST_BACKUP_CREATE -> {
                    Log.i(PICKER_TAG, "Export picker result: resultCode=$resultCode uri=$uri")
                    if (resultCode == Activity.RESULT_OK && uri != null) {
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    context.contentResolver.openOutputStream(uri)?.use { out ->
                                        repo.exportBackupTo(out)
                                    } ?: throw IllegalStateException(strings("export_failed"))
                                }
                                Log.i(PICKER_TAG, "Backup written to $uri")
                                error = null
                                backupInfo = strings("backup_saved")
                            } catch (t: Throwable) {
                                Log.e(PICKER_TAG, "Writing backup FAILED", t)
                                error = t.message?.takeIf { it.isNotBlank() } ?: strings("export_failed")
                            }
                        }
                    } else {
                        handlePickerCancelled("Export") { launchCreateDocument(attempt = 1) }
                    }
                }
                LegacyPickerBridge.REQUEST_BACKUP_OPEN -> {
                    Log.i(PICKER_TAG, "Restore picker result: resultCode=$resultCode uri=$uri")
                    if (resultCode == Activity.RESULT_OK && uri != null) {
                        scope.launch {
                            try {
                                val bytes = withContext(Dispatchers.IO) {
                                    context.contentResolver.openInputStream(uri)?.readBytes()
                                        ?: throw IllegalStateException(strings("restore_invalid"))
                                }
                                val asText = runCatching { String(bytes, Charsets.UTF_8) }.getOrDefault("")
                                val isEnvelope = asText.trim().startsWith("{")
                                val dbBytes = if (isEnvelope) repo.decodeBackupBytes(asText) else bytes
                                require(dbBytes.isNotEmpty()) { strings("restore_invalid") }
                                val header = String(dbBytes.copyOf(minOf(16, dbBytes.size)), Charsets.US_ASCII)
                                require(header.startsWith("SQLite format 3")) { strings("restore_invalid") }
                                Log.i(PICKER_TAG, "Restore file validated: ${dbBytes.size} bytes, awaiting confirmation")
                                pendingRestoreDb = dbBytes
                                pendingRestoreText = if (isEnvelope) asText else null
                                pendingRestoreName = displayNameOf(uri)
                                confirmRestore = true
                            } catch (t: Throwable) {
                                Log.e(PICKER_TAG, "Restore file validation FAILED", t)
                                error = t.message?.takeIf { it.isNotBlank() } ?: strings("restore_invalid")
                            }
                        }
                    } else {
                        handlePickerCancelled("Restore") { launchOpenDocument(attempt = 1) }
                    }
                }
            }
        }
        LegacyPickerBridge.register(handler)
        onDispose { LegacyPickerBridge.unregister(handler) }
    }

    if (confirmRestore) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmRestore = false; pendingRestoreDb = null; pendingRestoreText = null },
            title = { Text(strings("restore_backup")) },
            text = { Text(strings("restore_confirm_body").replace("%s", pendingRestoreName.ifBlank { "backup" })) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    confirmRestore = false
                    val dbBytes = pendingRestoreDb
                    val text = pendingRestoreText
                    pendingRestoreDb = null
                    pendingRestoreText = null
                    if (dbBytes == null) return@TextButton
                    restoreBusy = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                if (text != null) runCatching { repo.restoreBackupPhotos(text) }
                                repo.closeDatabaseForRestore()
                                repo.writeRestoredDatabase(dbBytes)
                            }
                            Log.i(PICKER_TAG, "Backup restored, restarting")
                            info = strings("restore_done")
                            val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            }
                            if (intent != null) context.startActivity(intent)
                            exitProcess(0)
                        } catch (t: Throwable) {
                            Log.e(PICKER_TAG, "Restore FAILED", t)
                            restoreBusy = false
                            error = t.message?.takeIf { it.isNotBlank() } ?: strings("restore_invalid")
                        }
                    }
                }) { Text(strings("restore_backup")) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = { confirmRestore = false; pendingRestoreDb = null; pendingRestoreText = null }
                ) { Text(strings("cancel")) }
            }
        )
    }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Text(strings("settings"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            ErrorBanner(error)
            if (info != null) {
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(info!!, modifier = Modifier.padding(12.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        item {
            SectionTitle(strings("farm_name"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabeledField(farmName, { farmName = it }, strings("farm_name"))
                    LabeledField(owner, { owner = it }, strings("owner_name"))
                    LabeledField(location, { location = it }, strings("farm_location"))
                    Text(strings("currency_t"), style = MaterialTheme.typography.labelLarge)
                    DropdownField(
                        strings("currency_code"), currencyCode, CURRENCIES.map { it.first to "${it.first} (${it.second})" }
                    ) { code ->
                        currencyCode = code
                        currencySymbol = CURRENCIES.firstOrNull { it.first == code }?.second ?: currencySymbol
                    }
                    LabeledField(currencySymbol, { currencySymbol = it }, strings("currency_symbol"))
                    LabeledField(openingCash, { openingCash = it }, strings("opening_balance"), keyboardType = KeyboardType.Decimal, supporting = strings("opening_balance_hint"))
                    Button(onClick = {
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    repo.saveProfile(
                                        profile.copy(
                                            name = farmName.trim().ifBlank { "My Farm" }, ownerName = owner.trim(),
                                            location = location.trim(), currencyCode = currencyCode.trim().uppercase(Locale.US).ifBlank { "USD" },
                                            currencySymbol = currencySymbol.trim(),
                                            openingCashMinor = Money.parseSignedToMinor(openingCash) ?: 0L
                                        )
                                    )
                                }
                                info = strings("saved_ok"); onChanged()
                            } catch (e: Exception) { error = e.message }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(strings("save")) }
                }
            }
        }
        item {
            SectionTitle(strings("theme"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    ChoiceRow(
                        listOf(strings("theme_system"), strings("theme_light"), strings("theme_dark")),
                        when (themePref) {
                            "light" -> strings("theme_light")
                            "dark" -> strings("theme_dark")
                            else -> strings("theme_system")
                        },
                        { chosen ->
                            themePrefLocal = when (chosen) {
                                strings("theme_light") -> "light"
                                strings("theme_dark") -> "dark"
                                else -> "system"
                            }
                            onThemeChange(themePrefLocal ?: themePref)
                        }
                    )
                }
            }
        }
        item {
            SectionTitle(strings("language_t"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    ChoiceRow(listOf("en", "so"), lang, { onLanguageChange(it) })
                    Text(if (lang == "so") strings("somali") else strings("english"), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            SectionTitle(strings("pin_lock"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabeledField(newPin, { newPin = it.filter { c -> c.isDigit() } }, if (hasPin) strings("change_pin") else strings("set_pin") + " — " + strings("new_pin"), keyboardType = KeyboardType.NumberPassword)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (newPin.length >= 4) {
                                PinStore.setPin(context, newPin); newPin = ""; hasPin = true; info = strings("saved_ok")
                            } else error = strings("new_pin")
                        }) { Text(strings("set_pin")) }
                        if (hasPin) {
                            OutlinedButton(onClick = { PinStore.clear(context); hasPin = false; bioEnabled = false; info = strings("pin_lock") }) {
                                Text(strings("remove_pin"))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings("biometric_unlock"), style = MaterialTheme.typography.titleSmall)
                            Text(strings("use_fingerprint"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = bioEnabled,
                            onCheckedChange = { on ->
                                if (on && !hasPin) {
                                    error = strings("biometric_requires_pin")
                                } else if (on && !BiometricUnlock.isAvailable(context)) {
                                    error = strings("biometric_not_available")
                                } else {
                                    bioEnabled = on
                                    PinStore.setBiometricEnabled(context, on)
                                    info = strings("saved_ok")
                                }
                            }
                        )
                    }
                }
            }
        }
        item {
            SectionTitle(strings("custom_units"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabeledField(customUnits, { customUnits = it }, strings("custom_units"), singleLine = false)
                    LabeledField(defaultUnit, { defaultUnit = it }, strings("default_unit"))
                    Button(onClick = {
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    repo.setSetting("customUnits", customUnits)
                                    repo.setSetting("defaultUnit", defaultUnit.trim().ifBlank { "kg" })
                                }
                            }
                            info = strings("saved_ok"); onChanged()
                        }
                    }) { Text(strings("save")) }
                }
            }
        }
        item {
            SectionTitle(strings("loans_are_not_income"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${strings("capital_contribution")}: ${moneyText(data.transactions.filter { it.txType == "CAPITAL_IN" }.sumOf { it.amountMinor }, profile)}", fontWeight = FontWeight.SemiBold)
                    Text("${strings("outstanding_loans")}: ${moneyText(data.loans.sumOf { l -> l.principalMinor - data.loanPayments.filter { it.loanId == l.id }.sumOf { it.amountMinor } }, profile)}")
                    Text("${strings("outstanding_receivables")}: ${moneyText(data.incomes.sumOf { it.outstandingMinor }, profile)}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { editingTxId = 0L; showCapitalForm = true }) { Text(strings("add_capital")) }
                        OutlinedButton(onClick = { editingTxId = 0L; showWithdrawalForm = true }) { Text(strings("add_withdrawal")) }
                        OutlinedButton(onClick = { showLoanForm = true }) { Text(strings("add_loan")) }
                    }
                }
            }
        }
        if (showCapitalForm) {
            item {
                StandaloneTxForm(repo, strings, TxType.CAPITAL_IN,
                    editing = data.transactions.firstOrNull { it.id == editingTxId },
                    onCancel = { showCapitalForm = false; editingTxId = 0L },
                    onSaved = { showCapitalForm = false; editingTxId = 0L; onChanged() },
                    onError = { error = it })
            }
        }
        if (showWithdrawalForm) {
            item {
                StandaloneTxForm(repo, strings, TxType.OWNER_WITHDRAWAL,
                    editing = data.transactions.firstOrNull { it.id == editingTxId },
                    onCancel = { showWithdrawalForm = false; editingTxId = 0L },
                    onSaved = { showWithdrawalForm = false; editingTxId = 0L; onChanged() },
                    onError = { error = it })
            }
        }
        if (showLoanForm) {
            item {
                LoanForm(repo, strings,
                    onCancel = { showLoanForm = false },
                    onSaved = { showLoanForm = false; onChanged() },
                    onError = { error = it })
            }
        }
        item {
            val standalone = data.transactions.filter { it.txType == "CAPITAL_IN" || it.txType == "OWNER_WITHDRAWAL" }
            SectionTitle("${strings("capital_contribution")} & ${strings("owner_withdrawal_t")} (${standalone.size})")
        }
        val standaloneTxs = data.transactions.filter { it.txType == "CAPITAL_IN" || it.txType == "OWNER_WITHDRAWAL" }
        if (standaloneTxs.isEmpty()) {
            item { EmptyState(strings("no_records")) }
        }
        items(standaloneTxs) { tx ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (tx.txType == "CAPITAL_IN") strings("capital_contribution") else strings("owner_withdrawal_t"), fontWeight = FontWeight.Bold)
                        Text("${tx.description} · ${Dates.format(tx.epochDay)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(moneyText(tx.amountMinor, profile), fontWeight = FontWeight.Bold)
                    IconButton(onClick = {
                        editingTxId = tx.id
                        if (tx.txType == "CAPITAL_IN") showCapitalForm = true else showWithdrawalForm = true
                    }) { Icon(Icons.Filled.Edit, contentDescription = strings("edit")) }
                    IconButton(onClick = { deleteTxId = tx.id }) { Icon(Icons.Filled.Delete, contentDescription = strings("delete")) }
                }
            }
        }
        item { SectionTitle(strings("loans") + " (${data.loans.size})") }
        if (data.loans.isEmpty()) item { EmptyState(strings("no_records")) }
        items(data.loans) { loan ->
            val repaid = data.loanPayments.filter { it.loanId == loan.id }.sumOf { it.amountMinor }
            val outstanding = (loan.principalMinor - repaid).coerceAtLeast(0L)
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(loan.lender, fontWeight = FontWeight.Bold)
                            Text("${strings("principal")}: ${moneyText(loan.principalMinor, profile)} · ${strings("add_repayment")}: ${moneyText(repaid, profile)}", style = MaterialTheme.typography.bodySmall)
                            Text("${strings("outstanding_loans")}: ${moneyText(outstanding, profile)} · ${Dates.format(loan.epochDay)}" + (loan.dueEpochDay?.let { " · " + strings("due_date") + ": " + Dates.format(it) } ?: ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { deleteLoanId = loan.id }) { Icon(Icons.Filled.Delete, contentDescription = strings("delete")) }
                    }
                    if (outstanding > 0) {
                        OutlinedButton(onClick = { repayLoanId = loan.id }) { Text(strings("add_repayment")) }
                    }
                }
            }
        }
        if (repayLoanId != 0L) {
            item {
                LoanRepayForm(repo, strings, repayLoanId,
                    onCancel = { repayLoanId = 0L },
                    onSaved = { repayLoanId = 0L; onChanged() },
                    onError = { error = it })
            }
        }
        item {
            SectionTitle(strings("backup_t"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings("backup_hint"), style = MaterialTheme.typography.bodySmall)
                    ErrorBanner(error)
                    if (backupInfo != null) {
                        Text(backupInfo!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    Button(onClick = { backupInfo = null; launchCreateDocument() }, modifier = Modifier.fillMaxWidth()) {
                        Text(strings("export_backup"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = {
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) {
                                        val f = File(File(context.cacheDir, "exports").apply { mkdirs() }, backupFileName())
                                        f.outputStream().use { out -> repo.exportBackupTo(out) }
                                        f
                                    }
                                    Exporters.shareFile(context, file, "application/json", strings("share_t"))
                                } catch (e: Exception) {
                                    error = e.message?.takeIf { it.isNotBlank() } ?: strings("export_failed")
                                }
                            }
                        }, modifier = Modifier.weight(1f)) { Text(strings("share_backup")) }
                        OutlinedButton(onClick = { backupInfo = null; launchOpenDocument() }, modifier = Modifier.weight(1f), enabled = !restoreBusy) {
                            Text(strings("restore_backup"))
                        }
                    }
                }
            }
        }
        item {
            SectionTitle(strings("expense_cat") + " / " + strings("income_cat"))
            CategoryManager(repo, strings, data.categories, onChanged = { onChanged() }, onError = { error = it })
        }
        item { SectionTitle(strings("history")) }
        if (data.audit.isEmpty()) item { EmptyState(strings("no_records")) }
        items(data.audit.take(40)) { log ->
            val whenText = remember(log.createdAt) {
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(log.createdAt))
            }
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${log.action} · ${log.entityType} #$${log.entityId}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(whenText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (log.afterJson.isNotBlank()) Text(log.afterJson.take(140), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { confirmErase = true }, modifier = Modifier.fillMaxWidth()) {
                Text(strings("erase_data"))
            }
            Spacer(Modifier.height(8.dp))
            Text("FarmLedger v1.0.0 · Works fully offline · SQLite local database", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
        }
    }

    if (deleteTxId != 0L) {
        ConfirmDeleteDialog(strings,
            onConfirm = {
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { repo.deleteStandaloneTx(deleteTxId) } }
                    deleteTxId = 0L; onChanged()
                }
            },
            onDismiss = { deleteTxId = 0L })
    }
    if (deleteLoanId != 0L) {
        ConfirmDeleteDialog(strings,
            onConfirm = {
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { repo.deleteLoan(deleteLoanId) } }
                    deleteLoanId = 0L; onChanged()
                }
            },
            onDismiss = { deleteLoanId = 0L })
    }
    if (confirmErase) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmErase = false },
            title = { Text(strings("erase_data")) },
            text = { Text(strings("erase_confirm")) },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                repo.closeDatabaseForRestore()
                                listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
                                    File(context.getDatabasePath("farmledger.db").path + suffix).delete()
                                }
                            }
                            val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            }
                            if (intent != null) context.startActivity(intent)
                            exitProcess(0)
                        } catch (e: Exception) { error = e.message; confirmErase = false }
                    }
                }) { Text(strings("delete")) }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmErase = false }) { Text(strings("cancel")) } }
        )
    }
}

@Composable
private fun StandaloneTxForm(
    repo: FarmRepository, strings: UiStrings, type: TxType,
    editing: com.farmledger.app.data.FinancialTransactionEntity?,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var amount by remember(editing?.id, type) { mutableStateOf(editing?.let { Money.minorToPlain(it.amountMinor) } ?: "") }
    var dateText by remember(editing?.id, type) { mutableStateOf(Dates.format(editing?.epochDay ?: Dates.todayEpochDay())) }
    var description by remember(editing?.id, type) { mutableStateOf(editing?.description ?: "") }
    var party by remember(editing?.id, type) { mutableStateOf(editing?.partyName ?: "") }
    var method by remember(editing?.id, type) { mutableStateOf(editing?.paymentMethod ?: "Cash") }
    var notes by remember(editing?.id, type) { mutableStateOf(editing?.notes ?: "") }
    var saving by remember { mutableStateOf(false) }
    val title = if (type == TxType.CAPITAL_IN) strings("add_capital") else strings("add_withdrawal")

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            MoneyField(amount, { amount = it }, strings("amount"))
            DateField(dateText, { dateText = it }, strings("date"))
            LabeledField(description, { description = it }, strings("description"))
            if (type == TxType.CAPITAL_IN) LabeledField(party, { party = it }, strings("name"))
            Text(strings("payment_method"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(listOf("Cash", "Mobile money", "Bank transfer", "Credit", "Other"), method, { method = it })
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val minor = Money.parseToMinor(amount)
                val day = Dates.parse(dateText)
                if (minor == null || minor <= 0 || day == null) { onError(strings("amount_required") + " " + strings("date_required")); return@FormActions }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            if (editing == null) repo.addStandaloneTx(type, minor, day, description.trim(), party.trim(), method, notes.trim())
                            else repo.updateStandaloneTx(editing.id, minor, day, description.trim(), party.trim(), method, notes.trim())
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}

@Composable
private fun LoanForm(
    repo: FarmRepository, strings: UiStrings,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var lender by remember { mutableStateOf("") }
    var principal by remember { mutableStateOf("") }
    var dateText by rememberDateText()
    var dueText by remember { mutableStateOf("") }
    var interest by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(strings("add_loan"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(strings("loans_are_not_income"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LabeledField(lender, { lender = it }, strings("lender"))
            MoneyField(principal, { principal = it }, strings("principal"))
            DateField(dateText, { dateText = it }, strings("date"))
            DateField(dueText, { dueText = it }, strings("due_date") + " (${strings("optional")})")
            MoneyField(interest, { interest = it }, strings("cost") + " — " + strings("optional"))
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val minor = Money.parseToMinor(principal)
                val day = Dates.parse(dateText)
                if (minor == null || minor <= 0 || day == null) { onError(strings("amount_required") + " " + strings("date_required")); return@FormActions }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            repo.addLoan(lender.trim(), minor, day, Dates.parse(dueText), Money.parseToMinor(interest) ?: 0L, notes.trim())
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}

@Composable
private fun LoanRepayForm(
    repo: FarmRepository, strings: UiStrings, loanId: Long,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var amount by remember(loanId) { mutableStateOf("") }
    var dateText by rememberDateText()
    var method by remember(loanId) { mutableStateOf("Cash") }
    var saving by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(strings("add_repayment"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            MoneyField(amount, { amount = it }, strings("amount"))
            DateField(dateText, { dateText = it }, strings("date"))
            Text(strings("payment_method"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(listOf("Cash", "Mobile money", "Bank transfer", "Credit", "Other"), method, { method = it })
            FormActions(strings, saving, onCancel, {
                val minor = Money.parseToMinor(amount)
                val day = Dates.parse(dateText)
                if (minor == null || minor <= 0 || day == null) { onError(strings("amount_required") + " " + strings("date_required")); return@FormActions }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) { repo.addLoanPayment(loanId, minor, day, method, "") }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}

@Composable
private fun CategoryManager(
    repo: FarmRepository, strings: UiStrings,
    categories: List<com.farmledger.app.data.CategoryEntity>,
    onChanged: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf("EXPENSE") }
    var newName by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceRow(listOf("EXPENSE", "INCOME", "INVESTMENT"), kind, { kind = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LabeledField(newName, { newName = it }, strings("custom_category"), modifier = Modifier.weight(1f))
            Button(onClick = {
                if (newName.isNotBlank()) {
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { repo.addCategory(newName.trim(), kind) }
                            newName = ""; onChanged()
                        } catch (e: Exception) { onError(e.message ?: "Error") }
                    }
                }
            }) { Text(strings("add_category_btn")) }
        }
        categories.filter { it.kind == kind }.forEach { cat ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(cat.name + if (cat.isCustom) " *" else "", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                if (cat.isCustom) {
                    IconButton(onClick = {
                        scope.launch {
                            runCatching { withContext(Dispatchers.IO) { repo.deactivateCategory(cat.id) } }
                            onChanged()
                        }
                    }) { Icon(Icons.Filled.Delete, contentDescription = strings("delete")) }
                }
            }
        }
        Text("* = custom category", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
