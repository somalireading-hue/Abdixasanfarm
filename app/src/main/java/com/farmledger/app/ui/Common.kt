package com.farmledger.app.ui

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.farmledger.app.LegacyPickerBridge
import com.farmledger.app.data.AllData
import com.farmledger.app.data.FarmProfileEntity
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.Money
import com.farmledger.app.domain.MonthBucket
import com.farmledger.app.export.Exporters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

@Composable
fun rememberAllData(repo: FarmRepository, refreshKey: Int): AllData? {
    val state = produceState<AllData?>(initialValue = null, repo, refreshKey) {
        value = withContext(Dispatchers.IO) { runCatching { repo.loadAll() }.getOrNull() }
    }
    return state.value
}

fun moneyText(minor: Long, profile: FarmProfileEntity): String =
    Money.formatCompact(minor, profile.currencySymbol, profile.currencyCode)

val FarmGreenColor = androidx.compose.ui.graphics.Color(0xFF1F6B3A)
val FarmPillBg = androidx.compose.ui.graphics.Color(0xFFE6EDE4)

/** Pill-shaped button matching the redesigned UI (filled green or soft grey). */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    filled: Boolean = false,
    compact: Boolean = false
) {
    val bg = if (selected || filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (selected || filled) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface
    androidx.compose.material3.Surface(
        shape = androidx.compose.foundation.shape.CircleShape,
        color = bg,
        modifier = modifier.clickable { onClick() }
    ) {
        Text(
            text,
            color = fg,
            fontWeight = if (selected || filled) FontWeight.Bold else FontWeight.SemiBold,
            style = if (compact) MaterialTheme.typography.labelLarge
                else MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 18.dp,
                vertical = if (compact) 9.dp else 11.dp
            )
        )
    }
}

@Composable
fun LabeledField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    isError: Boolean = false,
    supporting: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = singleLine,
        isError = isError,
        supportingText = supporting?.let { { Text(it) } }
    )
}

@Composable
fun MoneyField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    LabeledField(
        value = value, onChange = onChange, label = label, modifier = modifier,
        keyboardType = KeyboardType.Decimal, isError = isError
    )
}

@Composable
fun DateField(
    epochDayText: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    val context = LocalContext.current
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = epochDayText,
            onValueChange = onChange,
            label = { Text("$label (YYYY-MM-DD)") },
            modifier = Modifier.weight(1f),
            singleLine = true,
            isError = isError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
        )
        Spacer(Modifier.width(6.dp))
        IconButton(onClick = {
            val parsed = Dates.parse(epochDayText) ?: Dates.todayEpochDay()
            val date = LocalDate.ofEpochDay(parsed)
            DatePickerDialog(
                context,
                { _, y, m, d ->
                    onChange(String.format("%04d-%02d-%02d", y, m + 1, d))
                },
                date.year, date.monthValue - 1, date.dayOfMonth
            ).show()
        }) {
            Icon(Icons.Filled.DateRange, contentDescription = label)
        }
    }
}

@Composable
fun rememberDateText(initialDay: Long = Dates.todayEpochDay()): MutableState<String> =
    remember(initialDay) { mutableStateOf(Dates.format(initialDay)) }

@Composable
fun ChoiceRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { opt ->
            FilterChip(
                selected = opt == selected,
                onClick = { onSelect(opt) },
                label = { Text(opt) }
            )
        }
    }
}

@Composable
fun DropdownField(
    label: String,
    selectedText: String,
    options: List<Pair<String, String>>, // value -> display
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (selectedText.isBlank()) label else "$label: $selectedText")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, display) ->
                DropdownMenuItem(text = { Text(display) }, onClick = {
                    onSelect(value)
                    expanded = false
                })
            }
        }
    }
}

/** Logcat tag for every picker launch/result (filter: FarmLedgerPicker). */
const val PICKER_TAG: String = "FarmLedgerPicker"

/** Unwraps ContextWrapper chains (e.g. locale/theme wrappers) to the host Activity. */
fun findActivity(context: Context): Activity? {
    var current: Context = context
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

/**
 * Sample size (power of two) so decoding a huge camera photo (e.g. 48 MP)
 * fits [maxDim] on the long side without running out of memory. Pure
 * function so it is unit-testable.
 */
fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
    var sample = 1
    var longer = maxOf(width, height)
    while (longer > 1 && longer / 2 >= maxDim) {
        longer /= 2
        sample *= 2
    }
    return sample
}

private fun rotateBitmapIfNeeded(context: Context, uri: Uri, bmp: Bitmap): Bitmap {
    val rotation = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    }.getOrDefault(0f)
    if (rotation == 0f) return bmp
    val matrix = Matrix().apply { postRotate(rotation) }
    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
    if (rotated != bmp) bmp.recycle()
    return rotated
}

private fun scaleBitmapToMax(bmp: Bitmap, maxDim: Int): Bitmap {
    val longer = maxOf(bmp.width, bmp.height)
    if (longer <= maxDim || longer == 0) return bmp
    val scale = maxDim.toFloat() / longer
    return Bitmap.createScaledBitmap(
        bmp,
        (bmp.width * scale).toInt().coerceAtLeast(1),
        (bmp.height * scale).toInt().coerceAtLeast(1),
        true
    )
}

/**
 * Copies the picked photo into app storage as a resized JPEG (long side
 * max 1600px) so backups stay small and previews never decode the
 * full-resolution camera image. Falls back to a raw copy only when the
 * image cannot be decoded at all. Must run off the main thread.
 */
fun copyResizedPhoto(context: Context, uri: Uri): File {
    val dir = File(context.filesDir, "photos").apply { mkdirs() }
    val dest = File(dir, "photo_${System.currentTimeMillis()}.jpg")
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { input -> BitmapFactory.decodeStream(input, null, bounds) }
    }
    val width = bounds.outWidth
    val height = bounds.outHeight
    if (width > 0 && height > 0) {
        val opts = BitmapFactory.Options().apply { inSampleSize = computeSampleSize(width, height, 1600) }
        val decoded = context.contentResolver.openInputStream(uri)?.use { input -> BitmapFactory.decodeStream(input, null, opts) }
        if (decoded != null) {
            val rotated = rotateBitmapIfNeeded(context, uri, decoded)
            val scaled = scaleBitmapToMax(rotated, 1600)
            dest.outputStream().use { out -> scaled.compress(Bitmap.CompressFormat.JPEG, 85, out) }
            if (scaled != rotated) scaled.recycle()
            if (rotated != decoded) rotated.recycle()
            decoded.recycle()
            return dest
        }
    }
    // Undecodable format: keep a raw copy so the photo is at least attached.
    context.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { out -> input.copyTo(out) }
    } ?: throw IllegalArgumentException("Could not read photo")
    return dest
}

/** Decodes a down-sampled preview (never the full camera resolution). */
fun decodeSampledPreview(path: String, maxDim: Int = 720): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
    }
    return BitmapFactory.decodeFile(path, opts)
}

/**
 * Receipt/animal photo picker used by every form. The picked image is
 * immediately copied (resized) into app storage on a background thread;
 * any failure (lost URI permission, unsupported format, low memory) shows
 * an inline error and leaves the rest of the form untouched — the app
 * never crashes here, and the preview is always down-sampled.
 */
@Composable
fun PhotoField(
    path: String,
    onPath: (String) -> Unit,
    strings: UiStrings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    val currentOnPath by rememberUpdatedState(onPath)
    val currentStrings by rememberUpdatedState(strings)

    // Manual startActivityForResult via LegacyPickerBridge (see MainActivity):
    // bypasses the AndroidX result registry entirely, with fixed request code.
    DisposableEffect(Unit) {
        val handler: (Int, Int, Intent?) -> Unit = { code, resultCode, data ->
            if (code == LegacyPickerBridge.REQUEST_PHOTO) {
                val uri = data?.data
                Log.i(PICKER_TAG, "Photo picker result: resultCode=$resultCode uri=$uri")
                if (resultCode == Activity.RESULT_OK && uri != null) {
                    scope.launch {
                        try {
                            val file = withContext(Dispatchers.IO) { copyResizedPhoto(context, uri) }
                            error = null
                            currentOnPath(file.absolutePath)
                        } catch (e: OutOfMemoryError) {
                            Log.e(PICKER_TAG, "Photo copy ran out of memory", e)
                            error = currentStrings("photo_error")
                        } catch (e: Throwable) {
                            Log.e(PICKER_TAG, "Photo copy failed", e)
                            error = currentStrings("photo_error")
                        }
                    }
                }
            }
        }
        LegacyPickerBridge.register(handler)
        onDispose { LegacyPickerBridge.unregister(handler) }
    }

    fun launchPhotoPicker() {
        try {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }
            val activity = findActivity(context)
                ?: throw IllegalStateException("No Activity found for photo picker")
            Log.i(PICKER_TAG, "Tap: Choose photo -> startActivityForResult(ACTION_GET_CONTENT, image/*, ${LegacyPickerBridge.REQUEST_PHOTO}) on ${activity.javaClass.simpleName}")
            activity.startActivityForResult(intent, LegacyPickerBridge.REQUEST_PHOTO)
            Log.i(PICKER_TAG, "Photo picker launched")
        } catch (t: Throwable) {
            Log.e(PICKER_TAG, "Photo picker launch FAILED", t)
            error = strings("photo_error")
            Toast.makeText(context, strings("photo_error"), Toast.LENGTH_LONG).show()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text("${strings("receipt_photo")} (${strings("optional")})", style = MaterialTheme.typography.labelLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { launchPhotoPicker() }) { Text(strings("choose_photo")) }
            if (path.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { onPath("") }) { Text(strings("delete")) }
            }
        }
        if (error != null) {
            Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        if (path.isNotBlank() && File(path).exists()) {
            val bitmap = remember(path) {
                runCatching { decodeSampledPreview(path) }.getOrNull()
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = strings("photo"),
                    modifier = Modifier.fillMaxWidth().height(160.dp).padding(top = 6.dp),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    strings: UiStrings,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings("confirm_delete")) },
        text = { Text(strings("confirm_delete_body")) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Icon(Icons.Filled.Delete, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(strings("delete"))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings("cancel")) } }
    )
}

@Composable
fun EmptyState(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Text(text, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color? = null,
    sub: String? = null
) {
    Card(modifier = modifier, elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(5.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent ?: MaterialTheme.colorScheme.onSurface
            )
            if (!sub.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun ErrorBanner(message: String?) {
    if (!message.isNullOrBlank()) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        ) {
            Text(message, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

@Composable
fun FormActions(
    strings: UiStrings,
    saving: Boolean,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    saveLabel: String? = null
) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f), enabled = !saving) {
            Text(strings("cancel"))
        }
        Button(onClick = onSave, modifier = Modifier.weight(1f), enabled = !saving) {
            Text(saveLabel ?: strings("save"))
        }
    }
}

/** Short month label for chart axes: "Aug" (or "Aug 26" when few months are shown). */
fun monthShortLabel(label: String, withYear: Boolean): String {
    val parts = label.split("-")
    if (parts.size < 2) return label
    val month = parts[1].toIntOrNull() ?: return label
    val names = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val base = names.getOrElse(month - 1) { label }
    return if (withYear && parts[0].length >= 4) base + " " + parts[0].takeLast(2) else base
}

@Composable
fun ChartLegend(strings: UiStrings) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ChartLegendItem(Color(0xFF1F6B3A), strings("total_income"))
        ChartLegendItem(Color(0xFFC62828), strings("total_opex"))
        ChartLegendItem(Color(0xFF1565C0), strings("total_additional_inv"))
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(11.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp)).background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Simple bar chart for monthly income / expenses / investments (no chart library needed).
 *  Month labels are drawn under each group inside the canvas so they stay aligned. */
@Composable
fun MonthlyBarChart(months: List<MonthBucket>, profile: FarmProfileEntity) {
    if (months.isEmpty()) return
    val maxVal = months.maxOf { m -> maxOf(m.incomeMinor, m.expenseMinor, m.investmentMinor) }.coerceAtLeast(1L)
    val shown = months.takeLast(12)
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(185.dp).padding(top = 8.dp)) {
            val w = size.width
            val h = size.height
            val labelH = 20.dp.toPx()
            val baseline = h - labelH
            val groupW = w / shown.size.coerceAtLeast(1)
            val barW = (groupW * 0.22f).coerceAtLeast(2f)
            // baseline
            drawRect(
                color = Color(0xFFC9D4C5),
                topLeft = Offset(0f, baseline),
                size = Size(w, 1.5f)
            )
            shown.forEachIndexed { i, m ->
                val x0 = i * groupW + groupW * 0.12f
                fun bar(value: Long, offset: Float, color: Color) {
                    if (value <= 0) return
                    val bh = ((value.toFloat() / maxVal.toFloat()) * (baseline - 6f)).coerceAtLeast(2f)
                    drawRect(
                        color = color,
                        topLeft = Offset(x0 + offset, baseline - bh),
                        size = Size(barW, bh)
                    )
                }
                bar(m.incomeMinor, 0f, Color(0xFF1F6B3A))
                bar(m.expenseMinor, barW + 2f, Color(0xFFC62828))
                bar(m.investmentMinor, (barW + 2f) * 2, Color(0xFF1565C0))
                val text = monthShortLabel(m.label, shown.size <= 6)
                val measured = measurer.measure(
                    text,
                    style = androidx.compose.ui.text.TextStyle(color = labelColor, fontSize = 10.sp)
                )
                drawText(
                    measurer, text,
                    topLeft = Offset(x0 + groupW * 0.36f - measured.size.width / 2f, baseline + 5.dp.toPx()),
                    style = androidx.compose.ui.text.TextStyle(color = labelColor, fontSize = 10.sp)
                )
            }
        }
        val last = shown.last()
        Text(
            "${monthShortLabel(last.label, true)}: ${moneyText(last.incomeMinor, profile)} / ${moneyText(last.expenseMinor, profile)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun BreakdownBars(values: Map<String, Long>, profile: FarmProfileEntity) {
    if (values.isEmpty()) {
        Text("—", style = MaterialTheme.typography.bodyMedium)
        return
    }
    val maxVal = values.values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
        values.entries.sortedByDescending { it.value }.forEach { (label, amount) ->
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(moneyText(amount, profile), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    Modifier.fillMaxWidth().height(10.dp).padding(top = 2.dp)
                ) {
                    Box(
                        Modifier.size(width = 320.dp, height = 10.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                            drawRect(
                                color = trackColor,
                                size = Size(size.width, size.height)
                            )
                            val frac = (amount.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                            drawRect(
                                color = Color(0xFF2E7D32),
                                size = Size(size.width * frac, size.height)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Shared period selector styled as pills: All time | Month | Week | Today | Year | Custom. */
@Composable
fun PeriodSelector(
    strings: UiStrings,
    preset: String,
    onPreset: (String) -> Unit,
    customFrom: String,
    onCustomFrom: (String) -> Unit,
    customTo: String,
    onCustomTo: (String) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("all", "month", "week", "today", "year", "custom").forEach { key ->
                PillButton(
                    text = presetLabel(strings, key),
                    onClick = { onPreset(key) },
                    selected = preset == key
                )
            }
        }
        if (preset == "custom") {
            Spacer(Modifier.height(8.dp))
            DateField(customFrom, onCustomFrom, strings("from"))
            Spacer(Modifier.height(8.dp))
            DateField(customTo, onCustomTo, strings("to"))
        }
    }
}

fun presetLabel(strings: UiStrings, preset: String): String = when (preset) {
    "today" -> strings("today")
    "week" -> strings("this_week")
    "month" -> strings("this_month")
    "year" -> strings("this_year")
    "custom" -> strings("custom")
    else -> strings("all_time")
}

/** Opens a form in a modal bottom sheet (one sheet at a time). Content scrolls
 *  inside the sheet so long forms stay reachable above the keyboard. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormBottomSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            content()
        }
    }
}

/** Readable EN/SO name for a ledger transaction type code. */
fun txTypeLabel(strings: UiStrings, txType: String): String = when (txType) {
    "CAPITAL_IN" -> strings("tx_capital_in")
    "ADDITIONAL_INVESTMENT" -> strings("tx_additional_investment")
    "LIVESTOCK_PURCHASE" -> strings("tx_livestock_purchase")
    "OPERATING_EXPENSE" -> strings("tx_operating_expense")
    "INCOME_CASH" -> strings("tx_income_cash")
    "LOAN_RECEIVED" -> strings("tx_loan_received")
    "LOAN_REPAYMENT" -> strings("tx_loan_repayment")
    "OWNER_WITHDRAWAL" -> strings("tx_owner_withdrawal")
    else -> txType
}

/**
 * Export buttons for a list screen. PDF creates the file and opens it
 * directly in a PDF viewer (separate Share button sends the same PDF);
 * Excel creates and shares the workbook. The click handlers always use
 * the latest composed [rows]/[headers]/totals (rememberUpdatedState), so
 * the file always matches what is on screen with the same date filter.
 */
@Composable
fun ExportButtonsRow(
    strings: UiStrings,
    title: String,
    subtitle: String,
    fileBase: String,
    headers: List<String>,
    rows: List<List<String>>,
    totalLabel: String? = null,
    totalText: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val xlsxMime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    val currentTitle by rememberUpdatedState(title)
    val currentSubtitle by rememberUpdatedState(subtitle)
    val currentHeaders by rememberUpdatedState(headers)
    val currentRows by rememberUpdatedState(rows)
    val currentTotalLabel by rememberUpdatedState(totalLabel)
    val currentTotalText by rememberUpdatedState(totalText)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = {
                scope.launch {
                    try {
                        val file = withContext(Dispatchers.IO) {
                            Exporters.writePdfFile(context, "$fileBase.pdf", currentTitle, currentSubtitle, currentHeaders, currentRows, currentTotalLabel, currentTotalText)
                        }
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
                        val file = withContext(Dispatchers.IO) {
                            Exporters.writePdfFile(context, "$fileBase.pdf", currentTitle, currentSubtitle, currentHeaders, currentRows, currentTotalLabel, currentTotalText)
                        }
                        Exporters.shareFile(context, file, "application/pdf", strings("share_t"))
                    } catch (e: Exception) {
                        Toast.makeText(context, strings("export_failed"), Toast.LENGTH_LONG).show()
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) { Text(strings("share_t")) }
        OutlinedButton(
            onClick = {
                scope.launch {
                    try {
                        val file = withContext(Dispatchers.IO) {
                            Exporters.writeXlsxFile(context, fileBase, currentTitle, currentHeaders, currentRows, currentTotalLabel, currentTotalText)
                        }
                        Exporters.shareFile(context, file, xlsxMime, strings("share_t"))
                    } catch (e: Exception) {
                        Toast.makeText(context, strings("export_failed"), Toast.LENGTH_LONG).show()
                    }
                }
            },
            modifier = Modifier.weight(1f)
        ) { Text(strings("export_excel_short")) }
    }
}
