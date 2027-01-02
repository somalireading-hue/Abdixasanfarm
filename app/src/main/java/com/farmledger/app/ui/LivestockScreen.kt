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
import com.farmledger.app.data.HealthRecordEntity
import com.farmledger.app.data.LivestockAnimalEntity
import com.farmledger.app.data.LivestockGroupEntity
import com.farmledger.app.data.LivestockMovementEntity
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.FinanceCalculator
import com.farmledger.app.domain.LivestockCounter
import com.farmledger.app.domain.Money
import com.farmledger.app.domain.MovementType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class LiveForm { NONE, CHOOSER, GROUP, ANIMAL, SALE, MOVEMENT, HEALTH, FEED }

private fun movementLabel(strings: UiStrings, type: String): String = when (type) {
    "PURCHASE" -> strings("purchase")
    "BIRTH" -> strings("birth")
    "DEATH" -> strings("death")
    "SALE" -> strings("sale")
    "RECEIVED" -> strings("received_m")
    "GIVEN_AWAY" -> strings("given_away")
    "TRANSFER_IN" -> strings("transfer_in")
    "TRANSFER_OUT" -> strings("transfer_out")
    else -> type
}

/** Short species badge (first letter) shown instead of an emoji. */
private fun speciesBadge(species: String): String =
    species.trim().firstOrNull()?.uppercase() ?: "?"

@Composable
fun LivestockScreen(
    repo: FarmRepository,
    strings: UiStrings,
    refreshKey: Int,
    onChanged: () -> Unit,
    openFormRequest: Boolean,
    saleRequest: Boolean,
    onConsumed: () -> Unit
) {
    val data = rememberAllData(repo, refreshKey)
    val scope = rememberCoroutineScope()
    var form by remember { mutableStateOf(LiveForm.NONE) }
    var editingGroup by remember { mutableStateOf<LivestockGroupEntity?>(null) }
    var editingAnimal by remember { mutableStateOf<LivestockAnimalEntity?>(null) }
    var selectedGroupId by remember { mutableStateOf(0L) }
    var error by remember { mutableStateOf<String?>(null) }
    var deleteMovement by remember { mutableStateOf<LivestockMovementEntity?>(null) }
    var deleteHealth by remember { mutableStateOf<HealthRecordEntity?>(null) }
    var deleteFeedId by remember { mutableStateOf(0L) }
    var search by remember { mutableStateOf("") }
    var showAllMovements by remember { mutableStateOf(false) }

    LaunchedEffect(openFormRequest, saleRequest) {
        if (saleRequest) { form = LiveForm.SALE; onConsumed() }
        else if (openFormRequest) { form = LiveForm.CHOOSER; onConsumed() }
    }

    if (data == null) {
        Text(strings("no_activity"), modifier = Modifier.padding(16.dp)); return
    }
    val profile = data.profile
    val ledger = repo.toLedger(data)
    val summary = FinanceCalculator.summarize(ledger)
    val groupCounts = LivestockCounter.countByGroup(ledger.movements)
    val speciesList = listOf("Cattle", "Camel", "Goat", "Sheep", "Chicken", "Other")
    val groups = data.groups
    val animalsFiltered = data.animals.filter {
        search.isBlank() || it.tag.contains(search, true) || it.species.contains(search, true) || it.breed.contains(search, true)
    }
    val movementsShown = if (showAllMovements) data.movements else data.movements.take(15)
    val selectedGroup = groups.firstOrNull { it.id == selectedGroupId }

    fun done() { form = LiveForm.NONE; editingGroup = null; editingAnimal = null; error = null; onChanged() }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Text(strings("livestock"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            ErrorBanner(error)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(strings("current_livestock"), "${summary.livestockCount}", Modifier.weight(1f),
                    sub = summary.livestockBySpecies.entries.joinToString(" · ") { "${it.key}: ${it.value}" }.ifBlank { "—" })
                StatCard(strings("est_livestock_value"), moneyText(summary.estimatedLivestockValueMinor, profile), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { editingGroup = null; editingAnimal = null; form = LiveForm.GROUP }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Add, contentDescription = null); Text("${strings("group_label")}")
                }
                Button(onClick = { editingAnimal = null; form = LiveForm.ANIMAL }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Add, contentDescription = null); Text(strings("individual"))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { form = LiveForm.SALE }, modifier = Modifier.weight(1f)) { Text(strings("record_sale")) }
                OutlinedButton(onClick = { form = LiveForm.MOVEMENT }, modifier = Modifier.weight(1f)) { Text(strings("add_movement")) }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { form = LiveForm.HEALTH }, modifier = Modifier.weight(1f)) { Text(strings("add_health")) }
                OutlinedButton(onClick = { form = LiveForm.FEED }, modifier = Modifier.weight(1f)) { Text(strings("add_feed")) }
            }
            LabeledField(search, { search = it }, strings("search"))
        }


        item {
            val groupNameById = groups.associate { it.id to it.name }
            ExportButtonsRow(
                strings, strings("livestock"), profile.name, "FarmLedger_Livestock",
                headers = listOf(strings("group_label"), strings("tag"), strings("species"), strings("breed"), strings("sex"), strings("status"), strings("purchase_price"), strings("current_value")),
                rows = groups.map { g ->
                    listOf(strings("group_label"), g.name, g.species, g.breed, "", "", Money.minorToPlain(g.estimatedValuePerHeadMinor), "")
                } + data.animals.map { a ->
                    listOf(strings("individual"), a.tag, a.species, a.breed, a.sex, a.status, Money.minorToPlain(a.purchasePriceMinor), Money.minorToPlain(a.currentValueMinor))
                }
            )
        }
        item { SectionTitle("${strings("groups")} (${groups.size})") }
        if (groups.isEmpty()) item { EmptyState(strings("no_records")) }
        items(groups) { g ->
            val count = groupCounts[g.id] ?: 0
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                selectedGroupId = if (selectedGroupId == g.id) 0L else g.id
            }) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(speciesBadge(g.species), style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${g.name} · ${g.species}", fontWeight = FontWeight.Bold)
                        Text("${strings("current_livestock")}: $count" + if (g.location.isNotBlank()) " · ${g.location}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${strings("per_head_value")}: ${moneyText(g.estimatedValuePerHeadMinor, profile)}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { editingGroup = g; form = LiveForm.GROUP }) { Icon(Icons.Filled.Edit, contentDescription = strings("edit")) }
                }
            }
        }

        if (selectedGroup != null) {
            val gid = selectedGroup.id
            val gAnimals = data.animals.filter { it.groupId == gid }
            val gFeedCost = data.feeds.filter { it.groupId == gid }.sumOf { it.costMinor }
            val gHealth = data.health.filter { it.groupId == gid || gAnimals.any { a -> a.id == it.animalId } }
            item {
                SectionTitle("${selectedGroup.name} — ${strings("feeding_costs")}: ${moneyText(gFeedCost, profile)}")
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${strings("animals")}: ${gAnimals.size} · ${strings("current_livestock")}: ${groupCounts[gid] ?: 0}")
                        if (gHealth.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(strings("health_records"), fontWeight = FontWeight.SemiBold)
                            gHealth.take(5).forEach { h ->
                                Text("• ${h.type} · ${Dates.format(h.epochDay)} · ${h.description}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        item { SectionTitle("${strings("animals")} (${animalsFiltered.size})") }
        if (animalsFiltered.isEmpty()) item { EmptyState(strings("no_records")) }
        items(animalsFiltered) { a ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { editingAnimal = a; form = LiveForm.ANIMAL }) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(speciesBadge(a.species), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${a.species} ${a.tag.ifBlank { "—" }} · ${a.sex}", fontWeight = FontWeight.Bold)
                        val statusLabel = when (a.status) {
                            "SOLD" -> strings("sold_s"); "DEAD" -> strings("dead_s"); "GIVEN_AWAY" -> strings("given_s"); else -> a.healthStatus
                        }
                        Text("$statusLabel · ${a.breed.ifBlank { "—" }}" + if (a.location.isNotBlank()) " · ${a.location}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${strings("purchase_price")}: ${moneyText(a.purchasePriceMinor, profile)} · ${strings("current_value")}: ${moneyText(a.currentValueMinor, profile)}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { editingAnimal = a; form = LiveForm.ANIMAL }) { Icon(Icons.Filled.Edit, contentDescription = strings("edit")) }
                }
            }
        }

        item {
            SectionTitle(strings("movements"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showAllMovements = !showAllMovements }) {
                    Text(if (showAllMovements) strings("view_all") + "…" else strings("view_all"))
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        if (movementsShown.isEmpty()) item { EmptyState(strings("no_records")) }
        items(movementsShown) { m ->
            val groupName = groups.firstOrNull { it.id == m.groupId }?.name
                ?: data.animals.firstOrNull { it.id == m.animalId }?.let { "${it.species} ${it.tag}" } ?: ""
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    val plus = MovementType.isAddition(MovementType.fromName(m.type))
                    Text(if (plus) "⬆" else "⬇", color = if (plus) Color(0xFF2E7D32) else Color(0xFFC62828))
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${movementLabel(strings, m.type)} ×${m.quantity} · ${m.species}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("$groupName · ${Dates.format(m.epochDay)}" + if (m.partyName.isNotBlank()) " · ${m.partyName}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (m.totalMinor > 0) Text(moneyText(m.totalMinor, profile), style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { deleteMovement = m }) { Icon(Icons.Filled.Delete, contentDescription = strings("delete")) }
                }
            }
        }

        item { SectionTitle(strings("health_records")) }
        if (data.health.isEmpty()) item { EmptyState(strings("no_records")) }
        items(data.health.take(12)) { h ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${h.type.replace("_", " ")} · ${Dates.format(h.epochDay)}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text(h.description + if (h.nextDueEpochDay != null) " · ${strings("next_due")}: ${Dates.format(h.nextDueEpochDay!!)}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (h.costMinor > 0) Text(moneyText(h.costMinor, profile), style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { deleteHealth = h }) { Icon(Icons.Filled.Delete, contentDescription = strings("delete")) }
                }
            }
        }

        item { SectionTitle(strings("feed_records") + " — " + strings("feeding_costs") + ": " + moneyText(data.feeds.sumOf { it.costMinor }, profile)) }
        if (data.feeds.isEmpty()) item { EmptyState(strings("no_records")) }
        items(data.feeds.take(12)) { f ->
            val gname = groups.firstOrNull { it.id == f.groupId }?.name ?: strings("no_group")
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${f.feedType} · ${f.quantity} ${f.unit}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("$gname · ${Dates.format(f.epochDay)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(moneyText(f.costMinor, profile), style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { deleteFeedId = f.id }) { Icon(Icons.Filled.Delete, contentDescription = strings("delete")) }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (form != LiveForm.NONE) {
        FormBottomSheet(onDismiss = { form = LiveForm.NONE }) {
            when (form) {
                LiveForm.CHOOSER -> Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings("add_livestock"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Button(onClick = { editingAnimal = null; form = LiveForm.ANIMAL }, modifier = Modifier.fillMaxWidth()) { Text(strings("individual")) }
                        Button(onClick = { editingGroup = null; form = LiveForm.GROUP }, modifier = Modifier.fillMaxWidth()) { Text(strings("group_label")) }
                        OutlinedButton(onClick = { form = LiveForm.NONE }, modifier = Modifier.fillMaxWidth()) { Text(strings("cancel")) }
                    }
                }
                LiveForm.GROUP -> GroupForm(repo, strings, editingGroup, speciesList,
                    onCancel = { done() }, onSaved = { done() }, onError = { error = it })
                LiveForm.ANIMAL -> AnimalForm(repo, strings, editingAnimal, groups.map { it.id to "${it.name} (${it.species})" }, speciesList,
                    onCancel = { done() }, onSaved = { done() }, onError = { error = it })
                LiveForm.SALE -> SaleForm(repo, strings, data.groups, data.animals, groupCounts,
                    onCancel = { form = LiveForm.NONE }, onSaved = { done() }, onError = { error = it })
                LiveForm.MOVEMENT -> MovementForm(repo, strings, data.groups, data.animals, groupCounts,
                    onCancel = { form = LiveForm.NONE }, onSaved = { done() }, onError = { error = it })
                LiveForm.HEALTH -> HealthForm(repo, strings, data.groups, data.animals,
                    onCancel = { form = LiveForm.NONE }, onSaved = { done() }, onError = { error = it })
                LiveForm.FEED -> FeedForm(repo, strings, data.groups,
                    onCancel = { form = LiveForm.NONE }, onSaved = { done() }, onError = { error = it })
                LiveForm.NONE -> {}
            }
        }
    }

    deleteMovement?.let { target ->
        ConfirmDeleteDialog(strings,
            onConfirm = {
                scope.launch {
                    try { withContext(Dispatchers.IO) { repo.deleteMovement(target.id) }; deleteMovement = null; onChanged() }
                    catch (e: Exception) { error = e.message; deleteMovement = null }
                }
            },
            onDismiss = { deleteMovement = null })
    }
    deleteHealth?.let { target ->
        ConfirmDeleteDialog(strings,
            onConfirm = {
                scope.launch {
                    try { withContext(Dispatchers.IO) { repo.deleteHealth(target.id) }; deleteHealth = null; onChanged() }
                    catch (e: Exception) { error = e.message; deleteHealth = null }
                }
            },
            onDismiss = { deleteHealth = null })
    }
    if (deleteFeedId != 0L) {
        ConfirmDeleteDialog(strings,
            onConfirm = {
                scope.launch {
                    try { withContext(Dispatchers.IO) { repo.deleteFeed(deleteFeedId) }; deleteFeedId = 0L; onChanged() }
                    catch (e: Exception) { error = e.message; deleteFeedId = 0L }
                }
            },
            onDismiss = { deleteFeedId = 0L })
    }
}

@Composable
private fun GroupForm(
    repo: FarmRepository, strings: UiStrings, editing: LivestockGroupEntity?,
    speciesList: List<String>, onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var species by rememberSaveable(editing?.id) { mutableStateOf(editing?.species ?: "Goat") }
    var customSpecies by rememberSaveable(editing?.id) { mutableStateOf("") }
    var breed by rememberSaveable(editing?.id) { mutableStateOf(editing?.breed ?: "") }
    var location by rememberSaveable(editing?.id) { mutableStateOf(editing?.location ?: "") }
    var qty by rememberSaveable(editing?.id) { mutableStateOf("") }
    var purchaseTotal by rememberSaveable(editing?.id) { mutableStateOf("") }
    var dateText by rememberSaveable(editing?.id) { mutableStateOf(Dates.format(editing?.createdAt?.let { Dates.todayEpochDay() } ?: Dates.todayEpochDay())) }
    var supplier by remember { mutableStateOf("") }
    var perHead by rememberSaveable(editing?.id) { mutableStateOf(editing?.let { if (it.estimatedValuePerHeadMinor == 0L) "" else Money.minorToPlain(it.estimatedValuePerHeadMinor) } ?: "") }
    var notes by rememberSaveable(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var saving by remember { mutableStateOf(false) }
    val finalSpecies = if (species == "Other" && customSpecies.isNotBlank()) customSpecies.trim() else species

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (editing == null) strings("group_label") else strings("edit"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LabeledField(name, { name = it }, strings("group_name"))
            Text(strings("species"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(speciesList, species, { species = it })
            if (species == "Other") LabeledField(customSpecies, { customSpecies = it }, strings("custom_species"))
            LabeledField(breed, { breed = it }, strings("breed"))
            LabeledField(location, { location = it }, strings("location"))
            if (editing == null) {
                LabeledField(qty, { qty = it }, strings("number_of_animals"), keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                MoneyField(purchaseTotal, { purchaseTotal = it }, strings("total") + " — " + strings("purchase_price"))
                val q = qty.toIntOrNull() ?: 0
                val tot = Money.parseToMinor(purchaseTotal) ?: 0L
                if (q > 0 && tot > 0) Text("${strings("avg_cost")}: ${Money.minorToPlain(tot / q)}", style = MaterialTheme.typography.bodySmall)
                DateField(dateText, { dateText = it }, strings("purchase_date"))
                LabeledField(supplier, { supplier = it }, strings("supplier"))
            }
            MoneyField(perHead, { perHead = it }, strings("per_head_value"))
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val day = Dates.parse(dateText) ?: Dates.todayEpochDay()
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            if (editing == null) {
                                repo.createGroup(
                                    name.trim().ifBlank { finalSpecies }, finalSpecies, breed.trim(), location.trim(),
                                    qty.toIntOrNull() ?: 0, Money.parseToMinor(purchaseTotal) ?: 0L, day,
                                    supplier.trim(), Money.parseToMinor(perHead) ?: 0L, notes.trim()
                                )
                                repo.rememberSupplier(supplier)
                            } else {
                                repo.updateGroup(editing.copy(name = name.trim(), species = finalSpecies, breed = breed.trim(), location = location.trim(), estimatedValuePerHeadMinor = Money.parseToMinor(perHead) ?: 0L, notes = notes.trim()))
                            }
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}

@Composable
private fun AnimalForm(
    repo: FarmRepository, strings: UiStrings, editing: LivestockAnimalEntity?,
    groups: List<Pair<Long, String>>, speciesList: List<String>,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var tag by rememberSaveable(editing?.id) { mutableStateOf(editing?.tag ?: "") }
    var species by rememberSaveable(editing?.id) { mutableStateOf(editing?.species ?: "Goat") }
    var customSpecies by remember { mutableStateOf("") }
    var breed by rememberSaveable(editing?.id) { mutableStateOf(editing?.breed ?: "") }
    var sex by rememberSaveable(editing?.id) { mutableStateOf(editing?.sex ?: strings("unknown")) }
    var birthText by rememberSaveable(editing?.id) { mutableStateOf(editing?.birthEpochDay?.let { Dates.format(it) } ?: "") }
    var estAge by rememberSaveable(editing?.id) { mutableStateOf(editing?.estimatedAge ?: "") }
    var purchaseDate by rememberSaveable(editing?.id) { mutableStateOf(Dates.format(editing?.purchaseEpochDay ?: Dates.todayEpochDay())) }
    var purchasePrice by rememberSaveable(editing?.id) { mutableStateOf(editing?.let { Money.minorToPlain(it.purchasePriceMinor) } ?: "") }
    var currentValue by rememberSaveable(editing?.id) { mutableStateOf(editing?.let { Money.minorToPlain(it.currentValueMinor) } ?: "") }
    var weight by rememberSaveable(editing?.id) { mutableStateOf(editing?.let { if (it.weightValue == 0.0) "" else it.weightValue.toString() } ?: "") }
    var weightUnit by rememberSaveable(editing?.id) { mutableStateOf(editing?.weightUnit ?: "kg") }
    var groupId by rememberSaveable(editing?.id) { mutableStateOf(editing?.groupId ?: 0L) }
    var location by rememberSaveable(editing?.id) { mutableStateOf(editing?.location ?: "") }
    var health by rememberSaveable(editing?.id) { mutableStateOf(editing?.healthStatus ?: strings("healthy")) }
    var status by rememberSaveable(editing?.id) { mutableStateOf(editing?.status ?: "ACTIVE") }
    var photo by rememberSaveable(editing?.id) { mutableStateOf(editing?.photoPath ?: "") }
    var notes by rememberSaveable(editing?.id) { mutableStateOf(editing?.notes ?: "") }
    var saving by remember { mutableStateOf(false) }
    val finalSpecies = if (species == "Other" && customSpecies.isNotBlank()) customSpecies.trim() else species
    val sexOptions = listOf(strings("male"), strings("female"), strings("unknown"))

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (editing == null) strings("individual") else strings("edit"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LabeledField(tag, { tag = it }, strings("animal_tag"))
            Text(strings("species"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(listOf("Cattle", "Camel", "Goat", "Sheep", "Chicken", "Other"), species, { species = it })
            if (species == "Other") LabeledField(customSpecies, { customSpecies = it }, strings("custom_species"))
            LabeledField(breed, { breed = it }, strings("breed"))
            Text(strings("sex"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(sexOptions, sex, { sex = it })
            DateField(birthText, { birthText = it }, strings("birth_date") + " (${strings("optional")})")
            LabeledField(estAge, { estAge = it }, strings("est_age"))
            DateField(purchaseDate, { purchaseDate = it }, strings("purchase_date"))
            MoneyField(purchasePrice, { purchasePrice = it }, strings("purchase_price"))
            MoneyField(currentValue, { currentValue = it }, strings("current_value"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField(weight, { weight = it }, strings("weight"), modifier = Modifier.weight(1f), keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                LabeledField(weightUnit, { weightUnit = it }, strings("unit"), modifier = Modifier.weight(1f))
            }
            DropdownField(strings("group_label"), groups.firstOrNull { it.first == groupId }?.second ?: strings("no_group"),
                listOf("0" to strings("no_group")) + groups.map { it.first.toString() to it.second }) { groupId = it.toLongOrNull() ?: 0L }
            LabeledField(location, { location = it }, strings("location"))
            Text(strings("health_status"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(listOf(strings("healthy"), "Sick", "Under treatment", "Quarantine"), health, { health = it })
            if (editing != null) {
                Text(strings("status"), style = MaterialTheme.typography.labelLarge)
                ChoiceRow(listOf("ACTIVE", "SOLD", "DEAD", "GIVEN_AWAY"), status, { status = it })
                Text(strings("movements") + ": " + strings("sale") + "/" + strings("death") + " — " + strings("add_movement"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            PhotoField(photo, { photo = it }, strings)
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val price = Money.parseToMinor(purchasePrice) ?: 0L
                val cur = Money.parseToMinor(currentValue) ?: price
                val day = Dates.parse(purchaseDate) ?: Dates.todayEpochDay()
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            val animal = LivestockAnimalEntity(
                                id = editing?.id ?: 0L, tag = tag.trim(), species = finalSpecies, breed = breed.trim(),
                                sex = sex, birthEpochDay = Dates.parse(birthText), estimatedAge = estAge.trim(),
                                purchaseEpochDay = day, purchasePriceMinor = price, currentValueMinor = cur,
                                weightValue = weight.toDoubleOrNull() ?: 0.0, weightUnit = weightUnit.trim().ifBlank { "kg" },
                                groupId = groupId, location = location.trim(), healthStatus = health,
                                status = status, photoPath = photo, notes = notes.trim()
                            )
                            if (editing == null) repo.addAnimal(animal)
                            else repo.updateAnimalFinancial(animal)
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}

@Composable
private fun SaleForm(
    repo: FarmRepository, strings: UiStrings,
    groups: List<LivestockGroupEntity>, animals: List<LivestockAnimalEntity>,
    groupCounts: Map<Long, Int>,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf("") } // "g:<id>" or "a:<id>"
    var qty by remember { mutableStateOf("1") }
    var dateText by rememberDateText()
    var unitPrice by remember { mutableStateOf("") }
    var total by remember { mutableStateOf("") }
    var received by remember { mutableStateOf("") }
    var customer by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("Cash") }
    var notes by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val sourceOptions = mutableListOf<Pair<String, String>>()
    groups.forEach { g -> sourceOptions.add("g:${g.id}" to "${g.name} (${g.species}) — ${groupCounts[g.id] ?: 0} ${strings("qty_available_note")}") }
    animals.filter { it.status == "ACTIVE" }.forEach { a ->
        sourceOptions.add("a:${a.id}" to "${a.species} ${a.tag} — ${strings("individual")}")
    }
    val isIndividual = source.startsWith("a:")
    val availText = when {
        isIndividual -> "1"
        source.startsWith("g:") -> "${groupCounts[source.removePrefix("g:").toLongOrNull() ?: 0L] ?: 0}"
        else -> "?"
    }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(strings("record_sale"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (sourceOptions.isEmpty()) Text(strings("no_records"))
            DropdownField(strings("linked_group") + " / " + strings("individual"),
                sourceOptions.firstOrNull { it.first == source }?.second ?: "",
                sourceOptions) { source = it; if (it.startsWith("a:")) qty = "1" }
            Text("${strings("qty_available_note")}: $availText", style = MaterialTheme.typography.bodySmall)
            if (!isIndividual) {
                LabeledField(qty, { qty = it }, strings("quantity"), keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            }
            DateField(dateText, { dateText = it }, strings("date"))
            MoneyField(unitPrice, { unitPrice = it }, strings("unit_price"))
            OutlinedButton(onClick = {
                val q = qty.toIntOrNull() ?: 1
                val up = Money.parseToMinor(unitPrice)
                if (up != null) total = Money.minorToPlain(up * q)
            }) { Text("= " + strings("total") + " (qty × unit price)") }
            MoneyField(total, { total = it }, strings("total"))
            MoneyField(received, { received = it }, strings("received_amt") + " (${strings("optional")})")
            LabeledField(customer, { customer = it }, strings("customer"))
            Text(strings("payment_method"), style = MaterialTheme.typography.labelLarge)
            ChoiceRow(listOf("Cash", "Mobile money", "Bank transfer", "Credit", "Other"), method, { method = it })
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val day = Dates.parse(dateText)
                val tot = Money.parseToMinor(total)
                val rec = if (received.isBlank()) (tot ?: 0L) else Money.parseToMinor(received)
                if (source.isBlank() || day == null || tot == null || tot <= 0 || rec == null) {
                    onError(strings("amount_required") + " " + strings("date_required")); return@FormActions
                }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            val q = if (isIndividual) 1 else (qty.toIntOrNull() ?: 0)
                            val gid = if (source.startsWith("g:")) source.removePrefix("g:").toLong() else 0L
                            val aid = if (source.startsWith("a:")) source.removePrefix("a:").toLong() else 0L
                            val up = Money.parseToMinor(unitPrice) ?: if (q > 0) tot / q else 0L
                            val speciesName = if (aid != 0L) animals.firstOrNull { it.id == aid }?.species ?: ""
                                else groups.firstOrNull { it.id == gid }?.species ?: ""
                            repo.sellLivestock(
                                groupId = gid, animalId = aid, quantity = q, epochDay = day,
                                unitPriceMinor = up, totalMinor = tot, amountReceivedMinor = rec,
                                customer = customer.trim(), paymentMethod = method, notes = notes.trim(),
                                productLabel = if (speciesName.isBlank()) "" else "$speciesName sale"
                            )
                            repo.rememberCustomer(customer)
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}

@Composable
private fun MovementForm(
    repo: FarmRepository, strings: UiStrings,
    groups: List<LivestockGroupEntity>, animals: List<LivestockAnimalEntity>,
    groupCounts: Map<Long, Int>,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf("BIRTH") }
    var groupId by remember { mutableStateOf(groups.firstOrNull()?.id ?: 0L) }
    var animalId by remember { mutableStateOf(0L) }
    var toGroupId by remember { mutableStateOf(groups.getOrNull(1)?.id ?: 0L) }
    var qty by remember { mutableStateOf("1") }
    var dateText by rememberDateText()
    var unitPrice by remember { mutableStateOf("") }
    var party by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val isTransfer = type == "TRANSFER"
    val isIndividual = animalId != 0L
    val typeOptions = listOf(
        "BIRTH" to strings("birth"),
        "DEATH" to strings("death"),
        "RECEIVED" to strings("received_m"),
        "GIVEN_AWAY" to strings("given_away"),
        "PURCHASE" to strings("purchase"),
        "TRANSFER" to strings("transfer")
    )
    val typeLabel = typeOptions.firstOrNull { it.first == type }?.second ?: type
    val avail = if (isIndividual) 1 else (groupCounts[groupId] ?: 0)

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(strings("add_movement"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            DropdownField(strings("status"), typeLabel, typeOptions) { type = it }
            Text(strings("group_label"), style = MaterialTheme.typography.labelLarge)
            DropdownField(strings("group_label"),
                groups.firstOrNull { it.id == groupId }?.let { "${it.name} (${it.species})" } ?: strings("no_group"),
                listOf("0" to strings("no_group")) + groups.map { it.id.toString() to "${it.name} (${it.species})" }) { groupId = it.toLongOrNull() ?: 0L }
            if (!isTransfer) {
                DropdownField(strings("individual"),
                    animals.firstOrNull { it.id == animalId }?.let { "${it.species} ${it.tag}" } ?: strings("no_link"),
                    listOf("0" to strings("no_link")) + animals.filter { it.status == "ACTIVE" }.map { it.id.toString() to "${it.species} ${it.tag}" }) { animalId = it.toLongOrNull() ?: 0L }
                Text("${strings("qty_available_note")}: $avail", style = MaterialTheme.typography.bodySmall)
            } else {
                DropdownField(strings("transfer") + " → " + strings("group_label"),
                    groups.firstOrNull { it.id == toGroupId }?.let { "${it.name} (${it.species})" } ?: strings("no_group"),
                    groups.map { it.id.toString() to "${it.name} (${it.species})" }) { toGroupId = it.toLongOrNull() ?: 0L }
                Text("${strings("qty_available_note")}: ${groupCounts[groupId] ?: 0}", style = MaterialTheme.typography.bodySmall)
            }
            if (!isIndividual || isTransfer) {
                LabeledField(qty, { qty = it }, strings("quantity"), keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            }
            DateField(dateText, { dateText = it }, strings("date"))
            if (type == "PURCHASE") MoneyField(unitPrice, { unitPrice = it }, strings("unit_price"))
            LabeledField(party, { party = it }, if (type == "PURCHASE") strings("supplier") else strings("customer"))
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val day = Dates.parse(dateText)
                if (day == null) { onError(strings("date_required")); return@FormActions }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            val q = qty.toIntOrNull() ?: 0
                            when (type) {
                                "TRANSFER" -> repo.recordTransfer(groupId, toGroupId, 0L, q, day, notes.trim())
                                "PURCHASE" -> repo.recordMovement(groupId, animalId, MovementType.PURCHASE, if (isIndividual) 1 else q, day, Money.parseToMinor(unitPrice) ?: 0L, party.trim(), notes.trim())
                                "BIRTH" -> repo.recordMovement(groupId, animalId, MovementType.BIRTH, if (isIndividual) 1 else q, day, 0L, party.trim(), notes.trim())
                                "RECEIVED" -> repo.recordMovement(groupId, animalId, MovementType.RECEIVED, if (isIndividual) 1 else q, day, 0L, party.trim(), notes.trim())
                                "DEATH" -> repo.recordMovement(groupId, animalId, MovementType.DEATH, if (isIndividual) 1 else q, day, 0L, party.trim(), notes.trim())
                                "GIVEN_AWAY" -> repo.recordMovement(groupId, animalId, MovementType.GIVEN_AWAY, if (isIndividual) 1 else q, day, 0L, party.trim(), notes.trim())
                                else -> repo.recordMovement(groupId, animalId, MovementType.BIRTH, q, day, 0L, party.trim(), notes.trim())
                            }
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}

@Composable
private fun HealthForm(
    repo: FarmRepository, strings: UiStrings,
    groups: List<LivestockGroupEntity>, animals: List<LivestockAnimalEntity>,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var target by remember { mutableStateOf("") } // g:id / a:id / none
    var type by remember { mutableStateOf("VACCINATION") }
    var dateText by rememberDateText()
    var nextDue by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var vet by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val typeOptions = listOf(
        "VET_VISIT" to strings("vet_visit"),
        "MEDICINE" to strings("medicine_t"),
        "VACCINATION" to strings("vaccination"),
        "TREATMENT" to strings("treatment_t"),
        "DISEASE" to strings("disease_t")
    )
    val targetOptions = mutableListOf<Pair<String, String>>()
    groups.forEach { targetOptions.add("g:${it.id}" to "${it.name} (${it.species})") }
    animals.filter { it.status == "ACTIVE" }.forEach { targetOptions.add("a:${it.id}" to "${it.species} ${it.tag}") }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(strings("add_health"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            DropdownField(strings("group_label") + " / " + strings("individual"),
                targetOptions.firstOrNull { it.first == target }?.second ?: strings("no_link"),
                targetOptions) { target = it }
            DropdownField(strings("category"), typeOptions.firstOrNull { it.first == type }?.second ?: type, typeOptions) { type = it }
            DateField(dateText, { dateText = it }, strings("date"))
            DateField(nextDue, { nextDue = it }, strings("next_due") + " (${strings("optional")})")
            LabeledField(description, { description = it }, strings("description"))
            MoneyField(cost, { cost = it }, strings("cost") + " (${strings("optional")})")
            LabeledField(vet, { vet = it }, strings("vet_name"))
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val day = Dates.parse(dateText)
                if (day == null) { onError(strings("date_required")); return@FormActions }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            val gid = if (target.startsWith("g:")) target.removePrefix("g:").toLong() else 0L
                            val aid = if (target.startsWith("a:")) target.removePrefix("a:").toLong() else 0L
                            repo.addHealth(
                                HealthRecordEntity(
                                    animalId = aid, groupId = gid, type = type, epochDay = day,
                                    nextDueEpochDay = Dates.parse(nextDue), description = description.trim(),
                                    costMinor = Money.parseToMinor(cost) ?: 0L, vetName = vet.trim(), notes = notes.trim()
                                ),
                                createExpense = true
                            )
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}

@Composable
private fun FeedForm(
    repo: FarmRepository, strings: UiStrings,
    groups: List<LivestockGroupEntity>,
    onCancel: () -> Unit, onSaved: () -> Unit, onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var groupId by remember { mutableStateOf(groups.firstOrNull()?.id ?: 0L) }
    var feedType by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kg") }
    var cost by remember { mutableStateOf("") }
    var dateText by rememberDateText()
    var notes by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(strings("feed_for_group"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            DropdownField(strings("group_label"),
                groups.firstOrNull { it.id == groupId }?.let { "${it.name} (${it.species})" } ?: strings("no_group"),
                listOf("0" to strings("no_group")) + groups.map { it.id.toString() to "${it.name} (${it.species})" }) { groupId = it.toLongOrNull() ?: 0L }
            LabeledField(feedType, { feedType = it }, strings("feed_type"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField(quantity, { quantity = it }, strings("quantity"), modifier = Modifier.weight(1f), keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                LabeledField(unit, { unit = it }, strings("unit"), modifier = Modifier.weight(1f))
            }
            MoneyField(cost, { cost = it }, strings("cost"))
            DateField(dateText, { dateText = it }, strings("date"))
            LabeledField(notes, { notes = it }, strings("notes"), singleLine = false)
            FormActions(strings, saving, onCancel, {
                val day = Dates.parse(dateText)
                val c = Money.parseToMinor(cost)
                if (day == null || c == null || c <= 0) { onError(strings("amount_required") + " " + strings("date_required")); return@FormActions }
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            repo.addFeed(
                                com.farmledger.app.data.FeedRecordEntity(
                                    groupId = groupId, feedType = feedType.trim(), quantity = quantity.toDoubleOrNull() ?: 0.0,
                                    unit = unit.trim().ifBlank { "kg" }, costMinor = c, epochDay = day, notes = notes.trim()
                                )
                            )
                        }
                        saving = false; onSaved()
                    } catch (e: Exception) { saving = false; onError(e.message ?: "Error") }
                }
            })
        }
    }
}
