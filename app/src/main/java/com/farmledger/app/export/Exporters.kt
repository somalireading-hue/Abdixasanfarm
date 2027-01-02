package com.farmledger.app.export

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.farmledger.app.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object Exporters {

    fun writeTextFile(context: Context, fileName: String, content: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    /**
     * Writes a branded PDF report in the AHT FARM invoice style: logo and
     * green title box at the top, green-bordered table, optional total,
     * payment-information box and a green footer band on every page.
     * Long tables continue on extra pages with the header row repeated.
     */
    fun writePdfFile(
        context: Context,
        fileName: String,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        totalLabel: String? = null,
        totalText: String? = null
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        val pdf = PdfDocument()
        val pageWidth = 595 // A4 points
        val pageHeight = 842
        val margin = 40f
        val right = pageWidth - margin
        val contentW = pageWidth - 2 * margin
        val bottomLimit = pageHeight - 62f

        val greenBox = Color.parseColor("#79AC8E")
        val greenDark = Color.parseColor("#14532D")
        val borderColor = Color.parseColor("#2E7D5B")
        val lightRow = Color.parseColor("#EAF3EE")
        val ink = Color.parseColor("#1F2937")
        val muted = Color.parseColor("#4B6B57")

        fun textPaint(size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT): Paint =
            Paint().apply {
                textSize = size
                this.color = color
                isAntiAlias = true
                textAlign = align
                if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

        val headerPaint = textPaint(10.5f, Color.WHITE, bold = true, align = Paint.Align.CENTER)
        val cellPaint = textPaint(10f, ink)
        val cellPaintR = textPaint(10f, ink, align = Paint.Align.RIGHT)
        val borderPaint = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 0.7f; color = borderColor }
        val fillPaint = Paint().apply { style = Paint.Style.FILL }

        val logoBmp: Bitmap? = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.aht_logo)
        }.getOrNull()

        fun scaledLogo(widthPt: Float): Bitmap? {
            val bmp = logoBmp ?: return null
            val h = (widthPt * bmp.height / bmp.width).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(bmp, widthPt.toInt().coerceAtLeast(1), h, true)
        }

        fun fit(text: String, paint: Paint, maxW: Float): String {
            if (paint.measureText(text) <= maxW) return text
            var t = text
            while (t.isNotEmpty() && paint.measureText(t + "\u2026") > maxW) t = t.dropLast(1)
            return if (t.isEmpty()) "\u2026" else t + "\u2026"
        }

        /**
         * Word-wraps [text] to lines that fit [maxW] (long words are broken
         * by character). With [maxLines] the result is capped and the last
         * kept line ends with an ellipsis, so nothing is silently cut off
         * mid-heading like "Categ...".
         */
        fun wrapText(text: String, paint: Paint, maxW: Float, maxLines: Int = Int.MAX_VALUE): List<String> {
            if (text.isEmpty()) return listOf("")
            val limit = maxW.coerceAtLeast(8f)
            val lines = mutableListOf<String>()
            var line = ""
            fun flush() {
                if (line.isNotEmpty()) { lines.add(line); line = "" }
            }
            for (word0 in text.split(" ")) {
                var word = word0
                while (word.isNotEmpty() && paint.measureText(word) > limit) {
                    var cut = word.length
                    while (cut > 1 && paint.measureText(word.substring(0, cut)) > limit) cut--
                    if (line.isNotEmpty()) flush()
                    lines.add(word.substring(0, cut))
                    word = word.substring(cut)
                    if (lines.size >= maxLines) break
                }
                if (lines.size >= maxLines) break
                if (word.isEmpty()) continue
                if (line.isEmpty()) line = word
                else if (paint.measureText("$line $word") <= limit) line = "$line $word"
                else { flush(); line = word }
            }
            if (line.isNotEmpty() || lines.isEmpty()) lines.add(line)
            if (lines.size > maxLines) {
                val kept = lines.take(maxLines).toMutableList()
                var last = kept[maxLines - 1].trimEnd() + "\u2026"
                while (last.length > 1 && paint.measureText(last) > limit) last = last.dropLast(2) + "\u2026"
                kept[maxLines - 1] = last
                return kept
            }
            return lines
        }

        val todayStr = SimpleDateFormat("dd.MM.yyyy", Locale.US).format(Date())
        val numRegex = Regex("-?\\d+(\\.\\d+)?")

        // Column widths proportional to the longest content, min 34pt each.
        val colCount = headers.size.coerceAtLeast(1)
        val weights = FloatArray(colCount) { i ->
            var m = headers.getOrElse(i) { "" }.length.coerceAtLeast(6)
            for (r in rows) m = maxOf(m, r.getOrElse(i) { "" }.length)
            m.coerceAtMost(40).toFloat()
        }
        val colWidths = FloatArray(colCount)
        run {
            val sumW = weights.sum().coerceAtLeast(1f)
            var fixed = 0f
            var flexSum = 0f
            for (i in 0 until colCount) {
                val w = weights[i] / sumW * contentW
                if (w < 34f) { colWidths[i] = 34f; fixed += 34f } else { colWidths[i] = w; flexSum += w }
            }
            val rest = (contentW - fixed).coerceAtLeast(0f)
            if (flexSum > 0f) {
                for (i in 0 until colCount) if (colWidths[i] > 34f) colWidths[i] = colWidths[i] / flexSum * rest
            }
            // Widen columns whose heading needs more room (e.g. "Category",
            // "Customer"), then renormalise so the table stays contentW wide.
            val boostCap = contentW / colCount * 1.7f
            for (i in 0 until colCount) {
                val need = (headerPaint.measureText(headers.getOrElse(i) { "" }) + 14f).coerceAtMost(boostCap)
                if (colWidths[i] < need) colWidths[i] = need
            }
            val totalW = colWidths.sum().coerceAtLeast(1f)
            for (i in 0 until colCount) colWidths[i] = colWidths[i] / totalW * contentW
        }
        val colX = FloatArray(colCount)
        run {
            var x = margin
            for (i in 0 until colCount) { colX[i] = x; x += colWidths[i] }
        }

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas

        fun drawFooter(cv: Canvas) {
            fillPaint.color = greenBox
            val top = pageHeight - 52f
            cv.drawRect(margin, top, right, pageHeight - 20f, fillPaint)
            val p = textPaint(10.5f, greenDark, bold = true, align = Paint.Align.CENTER)
            val label = "Borama - Somaliland        FARM AHT        +252634247194"
            cv.drawText(fit(label, p, contentW - 16f), pageWidth / 2f, top + 21f, p)
        }

        fun drawTableHeaderRow(cv: Canvas, y: Float): Float {
            // Headings wrap onto up to 3 lines instead of being cut off.
            val wrapped = (0 until colCount).map { i ->
                wrapText(headers.getOrElse(i) { "" }, headerPaint, colWidths[i] - 10f, maxLines = 3)
            }
            val lines = wrapped.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
            val lineH = 12.5f
            val h = lines * lineH + 10f
            fillPaint.color = greenBox
            cv.drawRect(margin, y, right, y + h, fillPaint)
            for (i in 0 until colCount) {
                val cellLines = wrapped[i]
                var baseline = y + (h - cellLines.size * lineH) / 2f + lineH * 0.78f
                for (txt in cellLines) {
                    cv.drawText(txt, colX[i] + colWidths[i] / 2f, baseline, headerPaint)
                    baseline += lineH
                }
                cv.drawRect(colX[i], y, colX[i] + colWidths[i], y + h, borderPaint)
            }
            return y + h
        }

        fun newPage(withTableHeader: Boolean): Float {
            drawFooter(canvas)
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            // Slim continuation header: small logo + title + rule.
            val logo = scaledLogo(62f)
            var y = 34f
            if (logo != null) {
                canvas.drawBitmap(logo, margin, y, null)
                y += logo.height + 8f
            }
            canvas.drawText(fit(title.uppercase(Locale.US), textPaint(13f, greenDark, bold = true), contentW), margin, y + 16f, textPaint(13f, greenDark, bold = true))
            y += 26f
            fillPaint.color = greenBox
            canvas.drawRect(margin, y, right, y + 1.4f, fillPaint)
            y += 12f
            return if (withTableHeader) drawTableHeaderRow(canvas, y) else y
        }

        // ---- First-page header: logo left, green title box right (invoice style) ----
        var y: Float
        run {
            val top = 36f
            val logoW = 205f
            val logo = scaledLogo(logoW)
            val boxH = maxOf(logo?.height?.toFloat() ?: 100f, 96f)
            if (logo != null) {
                canvas.drawBitmap(logo, margin, top, null)
            } else {
                val p = textPaint(22f, greenDark, bold = true)
                canvas.drawText("AHT FARM", margin, top + 40f, p)
            }
            val boxX = margin + logoW + 18f
            val boxW = right - boxX
            fillPaint.color = greenBox
            canvas.drawRect(boxX, top, right, top + boxH, fillPaint)
            val titleUp = title.uppercase(Locale.US)
            var ts = 26f
            var tp = textPaint(ts, greenDark, bold = true, align = Paint.Align.CENTER)
            while (ts > 12f && tp.measureText(titleUp) > boxW - 24f) {
                ts -= 2f
                tp = textPaint(ts, greenDark, bold = true, align = Paint.Align.CENTER)
            }
            canvas.drawText(fit(titleUp, tp, boxW - 24f), boxX + boxW / 2f, top + boxH / 2f + ts * 0.36f, tp)

            var my = top + boxH + 24f
            canvas.drawText("AHT FARM", margin, my, textPaint(12.5f, greenDark, bold = true))
            canvas.drawText("Generated: $todayStr", margin, my + 15f, textPaint(10f, muted))
            if (subtitle.isNotBlank()) {
                val rp = textPaint(11f, greenDark, bold = true, align = Paint.Align.RIGHT)
                canvas.drawText(fit(subtitle, rp, contentW * 0.55f), right, my, rp)
            }
            canvas.drawText("Borama \u2014 Somaliland", right, my + 15f, textPaint(10f, muted, align = Paint.Align.RIGHT))
            my += 26f
            fillPaint.color = greenBox
            canvas.drawRect(margin, my, right, my + 1.4f, fillPaint)
            y = my + 12f
        }

        // ---- Table ----
        y = drawTableHeaderRow(canvas, y)
        val dataRows: List<List<String>> = if (rows.isEmpty()) listOf(listOf("No records")) else rows
        var rowIndex = 0
        for (row in dataRows) {
            // Cells wrap (up to 3 lines) with a taller row instead of truncation.
            val wrappedCells = (0 until colCount).map { i ->
                val raw = row.getOrElse(i) { "" }
                val paint = if (numRegex.matches(raw.trim())) cellPaintR else cellPaint
                paint to wrapText(raw, paint, colWidths[i] - 12f, maxLines = 3)
            }
            val lines = wrappedCells.maxOfOrNull { it.second.size }?.coerceAtLeast(1) ?: 1
            val lineH = 13f
            val h = maxOf(20f, lines * lineH + 8f)
            if (y + h > bottomLimit) y = newPage(withTableHeader = true)
            if (rowIndex % 2 == 1) {
                fillPaint.color = lightRow
                canvas.drawRect(margin, y, right, y + h, fillPaint)
            }
            for (i in 0 until colCount) {
                val (paint, cellLines) = wrappedCells[i]
                val isNum = paint == cellPaintR
                var baseline = y + (h - cellLines.size * lineH) / 2f + lineH * 0.78f
                for (txt in cellLines) {
                    val tx = if (isNum) colX[i] + colWidths[i] - 6f - paint.measureText(txt) else colX[i] + 6f
                    canvas.drawText(txt, tx, baseline, paint)
                    baseline += lineH
                }
                canvas.drawRect(colX[i], y, colX[i] + colWidths[i], y + h, borderPaint)
            }
            y += h
            rowIndex++
        }

        // ---- Total block (invoice style, right aligned) ----
        if (!totalLabel.isNullOrBlank() && !totalText.isNullOrBlank()) {
            if (y + 44f > bottomLimit) y = newPage(withTableHeader = false)
            val blockW = 230f
            val bx = right - blockW
            y += 12f
            fillPaint.color = borderColor
            canvas.drawRect(bx, y, right, y + 1f, fillPaint)
            val lp = textPaint(11.5f, greenDark, bold = true)
            val vp = textPaint(11.5f, greenDark, bold = true, align = Paint.Align.RIGHT)
            canvas.drawText(fit(totalLabel, lp, blockW * 0.6f), bx, y + 18f, lp)
            canvas.drawText(fit(totalText, vp, blockW * 0.45f), right, y + 18f, vp)
            y += 30f
        }

        // ---- Payment information (as on the farm invoice) ----
        val payLines: List<Pair<String, Boolean>> = listOf(
            "DARASAALAM BANK" to true,
            "Account Name: FARM ABDI HASSAN" to false,
            "Account No.: 64794109" to false,
            "DAHABSHIIL" to true,
            "Account Name: FARM ABDI HASSAN" to false,
            "Account: BORD8292" to false
        )
        val payHeight = 24f + payLines.size * 20f + 10f
        // Payment Information always sits at the bottom of the LAST page,
        // just above the footer. If the table/total already reaches that
        // area, move to a fresh last page so nothing overlaps the table.
        val footerTop = pageHeight - 52f
        var payTop = footerTop - payHeight - 14f
        if (y + 10f > payTop) {
            y = newPage(withTableHeader = false)
            payTop = footerTop - payHeight - 14f
            if (payTop < y) payTop = y
        }
        var py = payTop
        canvas.drawText("PAYMENT INFORMATION", margin, py + 14f, textPaint(12f, greenDark, bold = true))
        py += 24f
        for ((text, bold) in payLines) {
            fillPaint.color = lightRow
            canvas.drawRect(margin, py, right, py + 20f, fillPaint)
            canvas.drawRect(margin, py, right, py + 20f, borderPaint)
            val p = textPaint(10.5f, if (bold) greenDark else ink, bold = bold)
            canvas.drawText(fit(text, p, contentW - 16f), margin + 8f, py + 14f, p)
            py += 20f
        }

        drawFooter(canvas)
        pdf.finishPage(page)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }

    /**
     * Writes a real .xlsx workbook (Office Open XML) with one sheet:
     * header row (bold) + data rows. Numeric-looking cells are written as
     * numbers so Excel can sum/sort them; everything else as inline text.
     */
    fun writeXlsxFile(
        context: Context,
        fileName: String,
        sheetName: String,
        headers: List<String>,
        rows: List<List<String>>,
        totalLabel: String? = null,
        totalText: String? = null
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = if (fileName.endsWith(".xlsx", ignoreCase = true)) fileName else "$fileName.xlsx"
        val file = File(dir, safeName)
        val sheet = sheetName.map { if (it in "\\/?*:[]") '_' else it }.joinToString("").take(31).ifBlank { "Sheet1" }

        fun colLetter(index: Int): String {
            var n = index + 1
            val sb = StringBuilder()
            while (n > 0) {
                val r = (n - 1) % 26
                sb.insert(0, ('A' + r).toString())
                n = (n - 1) / 26
            }
            return sb.toString()
        }

        fun cellXml(rowIndex: Int, colIndex: Int, value: String, styleIndex: Int): String {
            val ref = colLetter(colIndex) + rowIndex
            val style = if (styleIndex > 0) " s=\"$styleIndex\"" else ""
            val num = value.trim().toDoubleOrNull()
            val isPlainNumber = num != null && value.trim().matches(Regex("-?\\d+(\\.\\d+)?"))
            return if (isPlainNumber) {
                "<c r=\"$ref\"$style><v>${value.trim()}</v></c>"
            } else {
                "<c r=\"$ref\"$style t=\"inlineStr\"><is><t xml:space=\"preserve\">${xmlEscape(value)}</t></is></c>"
            }
        }

        val sheetRows = StringBuilder()
        fun rowXml(rowIndex: Int, values: List<String>, styleIndex: Int) {
            sheetRows.append("<row r=\"$rowIndex\">")
            values.forEachIndexed { ci, v -> sheetRows.append(cellXml(rowIndex, ci + 1, v, styleIndex)) }
            sheetRows.append("</row>")
        }
        rowXml(1, headers, styleIndex = 1)
        rows.forEachIndexed { i, row -> rowXml(i + 2, row, styleIndex = 0) }
        if (!totalLabel.isNullOrBlank() && !totalText.isNullOrBlank()) {
            val totalRow = MutableList(headers.size.coerceAtLeast(1)) { "" }
            if (totalRow.size == 1) {
                totalRow[0] = "$totalLabel: $totalText"
            } else {
                totalRow[0] = totalLabel
                totalRow[totalRow.lastIndex] = totalText
            }
            rowXml(rows.size + 2, totalRow, styleIndex = 2)
        }

        // Column widths from the longest content in each column.
        val colsXml = StringBuilder()
        for (ci in 0 until headers.size) {
            var maxLen = headers[ci].length
            for (r in rows) maxLen = maxOf(maxLen, r.getOrElse(ci) { "" }.length)
            val w = (maxLen + 3).coerceIn(12, 55)
            colsXml.append("<col min=\"${ci + 1}\" max=\"${ci + 1}\" width=\"$w\" customWidth=\"1\"/>")
        }
        val sheetXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols>${colsXml}</cols><sheetData>${sheetRows}</sheetData></worksheet>"""
        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="${xmlEscape(sheet)}" sheetId="1" r:id="rId1"/></sheets></workbook>"""
        val workbookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>"""
        val rootRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""
        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>"""
        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="3"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts><fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF79AC8E"/><bgColor indexed="64"/></patternFill></fill></fills><borders count="1"><border/></borders><cellXfs count="3"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/><xf numFmtId="0" fontId="1" fillId="2" borderId="0" applyFont="1" applyFill="1"/><xf numFmtId="0" fontId="2" fillId="0" borderId="0" applyFont="1"/></cellXfs></styleSheet>"""

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun entry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            entry("[Content_Types].xml", contentTypes)
            entry("_rels/.rels", rootRels)
            entry("xl/workbook.xml", workbookXml)
            entry("xl/_rels/workbook.xml.rels", workbookRels)
            entry("xl/worksheets/sheet1.xml", sheetXml)
            entry("xl/styles.xml", stylesXml)
        }
        return file
    }

    private fun xmlEscape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    /**
     * Opens [file] directly in the user's PDF viewer (ACTION_VIEW with a
     * FileProvider content URI + read permission). When no PDF app can
     * handle it, shows [noViewerMessage] instead of crashing.
     */
    fun openPdf(context: Context, file: File, noViewerMessage: String = "No PDF viewer app found. Install a PDF reader or use Share to send the file.") {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, noViewerMessage, Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(context, noViewerMessage, Toast.LENGTH_LONG).show()
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String = "Share") {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        } catch (e: Exception) {
            // Never crash the app because a share target is unavailable.
            Toast.makeText(context, e.message ?: "Could not share file", Toast.LENGTH_LONG).show()
        }
    }

    fun shareText(context: Context, text: String, subject: String = "") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
        }
        context.startActivity(Intent.createChooser(intent, "Share"))
    }
}
