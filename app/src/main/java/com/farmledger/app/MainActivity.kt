package com.farmledger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.ui.CropsScreen
import com.farmledger.app.ui.DashboardScreen
import com.farmledger.app.ui.ExpensesScreen
import com.farmledger.app.ui.IncomeScreen
import com.farmledger.app.ui.InvestmentsScreen
import com.farmledger.app.ui.LivestockScreen
import com.farmledger.app.ui.PinStore
import com.farmledger.app.ui.ReportsScreen
import com.farmledger.app.ui.SettingsScreen
import com.farmledger.app.ui.UiStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val FarmGreen = Color(0xFF2E7D32)
private val FarmGreenDark = Color(0xFF1B5E20)
private val FarmBackground = Color(0xFFF4F7F0)
private val FarmAmber = Color(0xFFEF6C00)

private val FarmScheme = lightColorScheme(
    primary = FarmGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8E6C9),
    secondary = FarmGreenDark,
    tertiary = FarmAmber,
    background = FarmBackground,
    surface = Color.White,
    surfaceVariant = Color(0xFFE8EFE3),
    error = Color(0xFFC62828)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = FarmScheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    FarmLedgerApp()
                }
            }
        }
    }
}

private data class NavItem(val key: String, val icon: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FarmLedgerApp() {
    val context = LocalContext.current
    val repo = remember { FarmRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()

    var lang by remember { mutableStateOf("en") }
    var langLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        lang = withContext(Dispatchers.IO) { runCatching { repo.getSetting("language", "en") }.getOrDefault("en") }
        langLoaded = true
    }
    val strings = UiStrings.of(lang)

    var unlocked by remember { mutableStateOf(false) }
    val needsPin = remember { PinStore.hasPin(context) }
    if (needsPin && !unlocked) {
        PinGate(strings, onUnlock = { unlocked = true })
        return
    }

    var screen by remember { mutableStateOf("dashboard") }
    var refreshKey by remember { mutableStateOf(0) }
    var pendingAction by remember { mutableStateOf<String?>(null) }

    fun bump() { refreshKey++ }
    fun quick(action: String) {
        when (action) {
            "investment" -> { screen = "investments"; pendingAction = "investment" }
            "expense" -> { screen = "expenses"; pendingAction = "expense" }
            "income" -> { screen = "income"; pendingAction = "income" }
            "livestock" -> { screen = "livestock"; pendingAction = "livestock" }
            "livesale" -> { screen = "livestock"; pendingAction = "livesale" }
            else -> screen = "dashboard"
        }
    }

    val navItems = listOf(
        NavItem("dashboard", "🏠"),
        NavItem("investments", "💰"),
        NavItem("livestock", "🐐"),
        NavItem("crops", "🌾"),
        NavItem("expenses", "🧾"),
        NavItem("income", "💵"),
        NavItem("reports", "📊"),
        NavItem("settings", "⚙️")
    )
    fun navLabel(key: String): String = when (key) {
        "dashboard" -> strings("dashboard")
        "investments" -> strings("investments")
        "livestock" -> strings("livestock")
        "crops" -> strings("farm_crops")
        "expenses" -> strings("expenses")
        "income" -> strings("income")
        "reports" -> strings("reports")
        else -> strings("settings")
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("🌱 " + strings("app_name"), fontWeight = FontWeight.Bold)
                            Text(strings("tagline"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    navItems.forEach { item ->
                        FilterChip(
                            selected = screen == item.key,
                            onClick = { screen = item.key; pendingAction = null },
                            label = { Text("${item.icon} ${navLabel(item.key)}") }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (screen) {
                "dashboard" -> DashboardScreen(repo, strings, refreshKey, onQuick = { quick(it) })
                "investments" -> InvestmentsScreen(
                    repo, strings, refreshKey, onChanged = { bump() },
                    openFormRequest = pendingAction == "investment",
                    onFormConsumed = { pendingAction = null }
                )
                "livestock" -> LivestockScreen(
                    repo, strings, refreshKey, onChanged = { bump() },
                    openFormRequest = pendingAction == "livestock",
                    saleRequest = pendingAction == "livesale",
                    onConsumed = { pendingAction = null }
                )
                "crops" -> CropsScreen(repo, strings, refreshKey, onChanged = { bump() })
                "expenses" -> ExpensesScreen(
                    repo, strings, refreshKey, onChanged = { bump() },
                    openFormRequest = pendingAction == "expense",
                    onFormConsumed = { pendingAction = null }
                )
                "income" -> IncomeScreen(
                    repo, strings, refreshKey, onChanged = { bump() },
                    openFormRequest = pendingAction == "income",
                    onFormConsumed = { pendingAction = null }
                )
                "reports" -> ReportsScreen(repo, strings, refreshKey)
                else -> SettingsScreen(
                    repo, strings, lang,
                    onLanguageChange = { newLang ->
                        lang = newLang
                        scope.launch { withContext(Dispatchers.IO) { runCatching { repo.setSetting("language", newLang) } } }
                    },
                    refreshKey = refreshKey,
                    onChanged = { bump() }
                )
            }
        }
    }
    @Suppress("UNUSED_VARIABLE") val loadedFlag = langLoaded
}

@Composable
private fun PinGate(strings: UiStrings, onUnlock: () -> Unit) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🌱", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(12.dp))
        Text(strings("app_name"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it.filter { c -> c.isDigit() } },
            label = { Text(strings("enter_pin")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error!!, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = {
            if (PinStore.verify(context, pin)) onUnlock() else error = strings("wrong_pin")
        }, modifier = Modifier.fillMaxWidth()) {
            Text(strings("unlock"))
        }
        Spacer(Modifier.width(8.dp))
    }
}
