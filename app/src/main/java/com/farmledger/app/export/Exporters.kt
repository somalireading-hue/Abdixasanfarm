package com.farmledger.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object Exporters {

    fun writeTextFile(context: Context, fileName: String, content: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    fun writePdfFile(
        context: Context,
        fileName: String,
        title: String,
        subtitle: String,
        lines: List<String>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        val pdf = PdfDocument()
        val pageWidth = 595 // A4 points
        val pageHeight = 842
        val margin = 36f
        val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true; color = Color.BLACK }
        val subPaint = Paint().apply { textSize = 11f; color = Color.DKGRAY }
        val bodyPaint = Paint().apply { textSize = 11f; color = Color.BLACK }
        val lineHeight = 16f
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin + 18f
        canvas.drawText(title, margin, y, titlePaint)
        y += 18f
        if (subtitle.isNotBlank()) {
            canvas.drawText(subtitle, margin, y, subPaint)
            y += 20f
        }
        // Wrap long lines to page width.
        val wrapped = mutableListOf<String>()
        for (line in lines) {
            if (line.isBlank()) { wrapped.add(""); continue }
            var rest = line
            while (rest.isNotEmpty()) {
                val take = minOf(rest.length, 92)
                wrapped.add(rest.substring(0, take))
                rest = if (take < rest.length) rest.substring(take) else ""
            }
        }
        for (line in wrapped) {
            if (y > pageHeight - margin) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin + 18f
            }
            canvas.drawText(line, margin, y, bodyPaint)
            y += lineHeight
        }
        pdf.finishPage(page)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String = "Share") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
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
