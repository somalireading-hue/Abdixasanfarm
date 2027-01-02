package com.farmledger.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farmledger.app.R
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.ui.BiometricUnlock
import com.farmledger.app.ui.CropsScreen
import com.farmledger.app.ui.CustomersScreen
import com.farmledger.app.ui.DashboardScreen
import com.farmledger.app.ui.ExpensesScreen
import com.farmledger.app.ui.IncomeScreen
import com.farmledger.app.ui.InvestmentsScreen
import com.farmledger.app.ui.InventoryScreen
import com.farmledger.app.ui.LivestockScreen
import com.farmledger.app.ui.PillButton
import com.farmledger.app.ui.PinStore
import com.farmledger.app.ui.ReportsScreen
import com.farmledger.app.ui.SettingsScreen
import com.farmledger.app.ui.UiStrings
import com.farmledger.app.ui.WorkersScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** FarmLedger theme (2026): vibrant green light scheme + dark scheme, Inter. */
private val FarmGreen = Color(0xFF1F6B3A)
private val FarmBackground = Color(0xFFF2F5F1)
private val FarmAmber = Color(0xFFEF6C00)

private val FarmScheme = lightColorScheme(
    primary = Color(0xFF178A50),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF3DC),
    onPrimaryContainer = Color(0xFF0B4D2B),
    secondary = Color(0xFF0E7C86),
    onSecondary = Color.White,
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color(0xFF3A2503),
    background = Color(0xFFF3F9F1),
    onBackground = Color(0xFF0F2417),
    surface = Color.White,
    onSurface = Color(0xFF0F2417),
    surfaceVariant = Color(0xFFDFEFDF),
    onSurfaceVariant = Color(0xFF43604B),
    outline = Color(0xFFA9C7B2),
    error = Color(0xFFD32F2F),
    onError = Color.White
)

private val FarmDarkScheme = darkColorScheme(
    primary = Color(0xFF57D992),
    onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFBBF7D0),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF04211D),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF382503),
    background = Color(0xFF0A1610),
    onBackground = Color(0xFFE7F5EA),
    surface = Color(0xFF14241A),
    onSurface = Color(0xFFE7F5EA),
    surfaceVariant = Color(0xFF1E3327),
    onSurfaceVariant = Color(0xFFA7C4B0),
    outline = Color(0xFF33503D),
    error = Color(0xFFF87171),
    onError = Color(0xFF2A0606)
)

private val FarmShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
    Font(R.font.inter, FontWeight.ExtraBold)
)

private fun interStyle(weight: FontWeight, size: Int, lineHeight: Int): TextStyle =
    TextStyle(fontFamily = InterFamily, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp)

private val FarmTypography = Typography(
    headlineLarge = interStyle(FontWeight.ExtraBold, 28, 34),
    headlineMedium = interStyle(FontWeight.ExtraBold, 24, 30),
    headlineSmall = interStyle(FontWeight.ExtraBold, 22, 28),
    titleLarge = interStyle(FontWeight.Bold, 20, 26),
    titleMedium = interStyle(FontWeight.SemiBold, 16, 22),
    titleSmall = interStyle(FontWeight.SemiBold, 14, 20),
    bodyLarge = interStyle(FontWeight.Normal, 16, 22),
    bodyMedium = interStyle(FontWeight.Normal, 14, 20),
    bodySmall = interStyle(FontWeight.Normal, 12, 17),
    labelLarge = interStyle(FontWeight.Medium, 14, 20),
    labelMedium = interStyle(FontWeight.Medium, 12, 17),
    labelSmall = interStyle(FontWeight.Medium, 11, 15)
)


/**
 * Manual activity-result bridge for the system pickers (backup export /
 * restore / receipt photo).
 *
 * These used to go through AndroidX `rememberLauncherForActivityResult`
 * (StartActivityForResult). On the user's phone every such launch silently
 * did nothing — indistinguishable from a picker that opened and instantly
 * cancelled — while direct `context.startActivity` (Share) worked. The
 * registry allocates request codes dynamically (a class of failure that
 * includes the framework's "Can only use lower 16 bits for requestCode"
 * crash), so the pickers now use classic `startActivityForResult` with
 * small fixed request codes, delivered here. One handler at a time is
 * enough: only one picker can be open at once.
 */
object LegacyPickerBridge {
    const val REQUEST_BACKUP_CREATE = 9101
    const val REQUEST_BACKUP_OPEN = 9102
    const val REQUEST_PHOTO = 9201

    @Volatile
    private var handler: ((requestCode: Int, resultCode: Int, data: Intent?) -> Unit)? = null

    fun register(h: (requestCode: Int, resultCode: Int, data: Intent?) -> Unit) {
        handler = h
    }

    fun unregister(h: (requestCode: Int, resultCode: Int, data: Intent?) -> Unit) {
        if (handler === h) handler = null
    }

    fun dispatch(requestCode: Int, resultCode: Int, data: Intent?): Boolean {
        val current = handler ?: return false
        current(requestCode, resultCode, data)
        return true
    }

    fun isOurRequestCode(requestCode: Int): Boolean =
        requestCode == REQUEST_BACKUP_CREATE || requestCode == REQUEST_BACKUP_OPEN || requestCode == REQUEST_PHOTO
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FarmLedgerApp()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (LegacyPickerBridge.isOurRequestCode(requestCode)) {
            android.util.Log.i(
                "FarmLedgerPicker",
                "onActivityResult code=$requestCode resultCode=$resultCode hasUri=${data?.data != null}"
            )
            LegacyPickerBridge.dispatch(requestCode, resultCode, data)
        }
    }
}

/** Line icons for the bottom navigation, drawn to match the design mock. */
@Composable
private fun NavGlyph(kind: String, selected: Boolean) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier = Modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            "home" -> {
                val path = Path().apply {
                    moveTo(w * 0.14f, h * 0.52f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.52f)
                    moveTo(w * 0.24f, h * 0.44f)
                    lineTo(w * 0.24f, h * 0.86f)
                    lineTo(w * 0.76f, h * 0.86f)
                    lineTo(w * 0.76f, h * 0.44f)
                    moveTo(w * 0.44f, h * 0.86f)
                    lineTo(w * 0.44f, h * 0.64f)
                    lineTo(w * 0.58f, h * 0.64f)
                    lineTo(w * 0.58f, h * 0.86f)
                }
                drawPath(path, color, style = stroke)
            }
            "money" -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.06f, h * 0.26f),
                    size = Size(w * 0.88f, h * 0.50f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = stroke
                )
                drawCircle(color, radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.51f), style = stroke)
                drawLine(color, Offset(w * 0.16f, h * 0.51f), Offset(w * 0.24f, h * 0.51f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.76f, h * 0.51f), Offset(w * 0.84f, h * 0.51f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
            "herd" -> {
                // Goat/sheep head: oval face, ears, horns, nose dots.
                drawOval(
                    color = color,
                    topLeft = Offset(w * 0.30f, h * 0.30f),
                    size = Size(w * 0.40f, h * 0.56f),
                    style = stroke
                )
                val leftEar = Path().apply {
                    moveTo(w * 0.30f, h * 0.38f); lineTo(w * 0.13f, h * 0.30f); lineTo(w * 0.18f, h * 0.50f)
                }
                val rightEar = Path().apply {
                    moveTo(w * 0.70f, h * 0.38f); lineTo(w * 0.87f, h * 0.30f); lineTo(w * 0.82f, h * 0.50f)
                }
                drawPath(leftEar, color, style = stroke)
                drawPath(rightEar, color, style = stroke)
                drawArc(color, startAngle = -160f, sweepAngle = 110f, useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.06f), size = Size(w * 0.26f, h * 0.30f), style = stroke)
                drawArc(color, startAngle = -20f, sweepAngle = 110f, useCenter = false,
                    topLeft = Offset(w * 0.56f, h * 0.06f), size = Size(w * 0.26f, h * 0.30f), style = stroke)
                drawCircle(color, radius = w * 0.035f, center = Offset(w * 0.42f, h * 0.72f))
                drawCircle(color, radius = w * 0.035f, center = Offset(w * 0.58f, h * 0.72f))
            }
            "farm" -> {
                drawLine(color, Offset(w * 0.50f, h * 0.92f), Offset(w * 0.50f, h * 0.42f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                val leftLeaf = Path().apply {
                    moveTo(w * 0.50f, h * 0.48f)
                    quadraticBezierTo(w * 0.22f, h * 0.46f, w * 0.18f, h * 0.18f)
                    quadraticBezierTo(w * 0.44f, h * 0.22f, w * 0.50f, h * 0.48f)
                }
                val rightLeaf = Path().apply {
                    moveTo(w * 0.50f, h * 0.40f)
                    quadraticBezierTo(w * 0.78f, h * 0.38f, w * 0.82f, h * 0.10f)
                    quadraticBezierTo(w * 0.56f, h * 0.14f, w * 0.50f, h * 0.40f)
                }
                drawPath(leftLeaf, color, style = stroke)
                drawPath(rightLeaf, color, style = stroke)
                drawLine(color, Offset(w * 0.22f, h * 0.92f), Offset(w * 0.78f, h * 0.92f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
            else -> { // more (hamburger)
                drawLine(color, Offset(w * 0.16f, h * 0.30f), Offset(w * 0.84f, h * 0.30f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.16f, h * 0.70f), Offset(w * 0.84f, h * 0.70f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun BottomNavBar(current: String, strings: UiStrings, onSelect: (String) -> Unit) {
    val items = listOf(
        "home" to strings("nav_home"),
        "money" to strings("nav_money"),
        "herd" to strings("nav_herd"),
        "farm" to strings("nav_farm"),
        "more" to strings("nav_more")
    )
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), thickness = 1.dp)
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                items.forEach { (key, label) ->
                    val selected = current == key
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { onSelect(key) }.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .padding(horizontal = 16.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            NavGlyph(key, selected)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FarmLedgerApp() {
    val context = LocalContext.current
    val repo = remember { FarmRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()

    var lang by remember { mutableStateOf("en") }
    var themePref by remember { mutableStateOf("system") }
    LaunchedEffect(Unit) {
        lang = withContext(Dispatchers.IO) { runCatching { repo.getSetting("language", "en") }.getOrDefault("en") }
        themePref = withContext(Dispatchers.IO) { runCatching { repo.getSetting("theme", "system") }.getOrDefault("system") }
    }
    val strings = UiStrings.of(lang)
    val dark = when (themePref) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) FarmDarkScheme else FarmScheme,
        shapes = FarmShapes,
        typography = FarmTypography
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            FarmLedgerBody(
                repo = repo, strings = strings, lang = lang,
                onLanguageChange = { newLang ->
                    lang = newLang
                    scope.launch { withContext(Dispatchers.IO) { runCatching { repo.setSetting("language", newLang) } } }
                },
                onThemeChange = { newTheme ->
                    themePref = newTheme
                    scope.launch { withContext(Dispatchers.IO) { runCatching { repo.setSetting("theme", newTheme) } } }
                }
            )
        }
    }
}

@Composable
private fun FarmLedgerBody(
    repo: FarmRepository,
    strings: UiStrings,
    lang: String,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var unlocked by remember { mutableStateOf(false) }
    val needsPin = remember { PinStore.hasPin(context) }
    if (needsPin && !unlocked) {
        PinGate(strings, onUnlock = { unlocked = true })
        return
    }

    var tab by remember { mutableStateOf("home") }
    var moneySub by remember { mutableStateOf("investments") }
    var moreSub by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableStateOf(0) }
    var pendingAction by remember { mutableStateOf<String?>(null) }

    // One-time initial farm records (solar investment, tractor maintenance,
    // workers) seeded on first use of an empty database; see Repository.
    // Batch 2 (December 2026 receipts) is likewise seeded exactly once.
    LaunchedEffect(Unit) {
        val seeded = withContext(Dispatchers.IO) {
            val first = runCatching { repo.seedInitialFarmDataIfNeeded() }.getOrDefault(false)
            val second = runCatching { repo.seedDecember2026Batch2IfNeeded() }.getOrDefault(false)
            first || second
        }
        if (seeded) refreshKey++
    }

    fun bump() { refreshKey++ }
    fun quick(action: String) {
        when (action) {
            "investment" -> { tab = "money"; moneySub = "investments"; pendingAction = "investment" }
            "expense" -> { tab = "money"; moneySub = "expenses"; pendingAction = "expense" }
            "income" -> { tab = "money"; moneySub = "income"; pendingAction = "income" }
            "livestock" -> { tab = "herd"; pendingAction = "livestock" }
            "livesale" -> { tab = "herd"; pendingAction = "livesale" }
            "workers" -> { tab = "money"; moneySub = "workers"; pendingAction = "workers" }
            else -> tab = "home"
        }
    }
    fun openWorkers() {
        tab = "money"; moneySub = "workers"; pendingAction = null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BottomNavBar(current = tab, strings = strings) { key ->
                tab = key
                pendingAction = null
                if (key == "more") moreSub = null
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).statusBarsPadding()
        ) {
            when (tab) {
                "home" -> DashboardScreen(repo, strings, refreshKey, onQuick = { quick(it) })
                "money" -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                            Spacer(Modifier.height(14.dp))
                            Text(strings("nav_money"), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PillButton(strings("investments"), { moneySub = "investments"; pendingAction = null }, modifier = Modifier.weight(1f), selected = moneySub == "investments", compact = true)
                                PillButton(strings("expenses"), { moneySub = "expenses"; pendingAction = null }, modifier = Modifier.weight(1f), selected = moneySub == "expenses", compact = true)
                                PillButton(strings("income"), { moneySub = "income"; pendingAction = null }, modifier = Modifier.weight(1f), selected = moneySub == "income", compact = true)
                                PillButton(strings("workers"), { moneySub = "workers"; pendingAction = null }, modifier = Modifier.weight(1f), selected = moneySub == "workers", compact = true)
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            when (moneySub) {
                                "investments" -> InvestmentsScreen(
                                    repo, strings, refreshKey, onChanged = { bump() },
                                    openFormRequest = pendingAction == "investment",
                                    onFormConsumed = { pendingAction = null }
                                )
                                "expenses" -> ExpensesScreen(
                                    repo, strings, refreshKey, onChanged = { bump() },
                                    openFormRequest = pendingAction == "expense",
                                    onFormConsumed = { pendingAction = null }
                                )
                                "income" -> IncomeScreen(
                                    repo, strings, refreshKey, onChanged = { bump() },
                                    openFormRequest = pendingAction == "income",
                                    onFormConsumed = { pendingAction = null },
                                    onOpenCustomers = { tab = "more"; moreSub = "customers" }
                                )
                                else -> WorkersScreen(
                                    repo, strings, refreshKey, onChanged = { bump() },
                                    openFormRequest = pendingAction == "workers",
                                    onFormConsumed = { pendingAction = null }
                                )
                            }
                        }
                    }
                }
                "herd" -> LivestockScreen(
                    repo, strings, refreshKey, onChanged = { bump() },
                    openFormRequest = pendingAction == "livestock",
                    saleRequest = pendingAction == "livesale",
                    onConsumed = { pendingAction = null }
                )
                "farm" -> CropsScreen(
                    repo, strings, refreshKey, onChanged = { bump() },
                    onOpenWorkers = { openWorkers() },
                    onOpenInventory = { tab = "more"; moreSub = "inventory" }
                )
                else -> {
                    // More hub: Reports / Settings (and a Workers shortcut)
                    if (moreSub == null) {
                        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                            Spacer(Modifier.height(14.dp))
                            Text(strings("nav_more"), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                            Text(strings("more_subtitle"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(16.dp))
                            MoreCard(Icons.Filled.List, strings("reports"), strings("reports_subtitle")) { moreSub = "reports" }
                            Spacer(Modifier.height(12.dp))
                            MoreCard(Icons.Filled.Person, strings("workers"), strings("monthly_salary") + " · " + strings("paid_this_month")) { openWorkers() }
                            Spacer(Modifier.height(12.dp))
                            MoreCard(Icons.Filled.Person, strings("customers"), strings("customers_subtitle")) { moreSub = "customers" }
                            Spacer(Modifier.height(12.dp))
                            Spacer(Modifier.height(12.dp))
                            MoreCard(Icons.Filled.ShoppingCart, strings("inventory"), strings("inventory_subtitle")) { moreSub = "inventory" }
                            Spacer(Modifier.height(12.dp))
                            MoreCard(Icons.Filled.Settings, strings("settings"), strings("settings_subtitle")) { moreSub = "settings" }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                                PillButton("← " + strings("back"), { moreSub = null })
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                if (moreSub == "reports") {
                                    ReportsScreen(repo, strings, refreshKey)
                                } else if (moreSub == "inventory") {
                                    InventoryScreen(repo, strings, refreshKey, onChanged = { bump() })
                                } else if (moreSub == "customers") {
                                    CustomersScreen(repo, strings, refreshKey, onChanged = { bump() })
                                } else {
                                    SettingsScreen(
                                        repo, strings, lang,
                                        onLanguageChange = onLanguageChange,
                                        onThemeChange = onThemeChange,
                                        refreshKey = refreshKey,
                                        onChanged = { bump() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PinGate(strings: UiStrings, onUnlock: () -> Unit) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val activity = context as? FragmentActivity
    val bioEnabled = remember { PinStore.isBiometricEnabled(context) }
    val bioAvailable = remember { BiometricUnlock.isAvailable(context) }
    fun promptBiometric() {
        val act = activity ?: return
        BiometricUnlock.authenticate(
            act,
            strings("fingerprint_prompt_title"),
            strings("fingerprint_prompt_subtitle"),
            strings("enter_pin"),
            onSuccess = { onUnlock() },
            onError = { code ->
                if (code != BiometricPrompt.ERROR_NEGATIVE_BUTTON && code != BiometricPrompt.ERROR_USER_CANCELED) {
                    error = strings("biometric_not_available")
                }
            }
        )
    }
    LaunchedEffect(Unit) {
        if (bioEnabled && bioAvailable) promptBiometric()
    }
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            shape = RoundedCornerShape(26.dp),
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.aht_logo),
                    contentDescription = strings("app_name"),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth(0.78f).height(118.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(strings("app_name"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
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
                if (bioEnabled && bioAvailable) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { promptBiometric() }, modifier = Modifier.fillMaxWidth()) {
                        Text(strings("use_fingerprint"))
                    }
                }
            }
        }
    }
}
