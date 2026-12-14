package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.StudyNote
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfNoteExporter {

    fun exportAndShareNote(context: Context, note: StudyNote): Result<Unit> {
        return try {
            val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = note.title
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(40)
                .ifBlank { "study_note" }
            val outFile = File(pdfDir, "${safeName}_${System.currentTimeMillis()}.pdf")

            val document = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 44f
            val contentWidth = pageWidth - margin * 2

            val headerBgPaint = Paint().apply { color = Color.rgb(13, 92, 70) }
            val headerTitlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val headerSubPaint = Paint().apply {
                color = Color.rgb(197, 240, 223)
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val titlePaint = Paint().apply {
                color = Color.rgb(23, 29, 26)
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val metaPaint = Paint().apply {
                color = Color.rgb(180, 83, 9)
                textSize = 11f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(38, 46, 42)
                textSize = 12.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val footerPaint = Paint().apply {
                color = Color.GRAY
                textSize = 9.5f
            }

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas

            // Draw branded top header on page 1
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 72f, headerBgPaint)
            canvas.drawText("CU ROUTINE • STUDY NOTES", margin, 34f, headerTitlePaint)
            val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
            canvas.drawText("University of Chittagong • Exported $dateStr", margin, 54f, headerSubPaint)

            var y = 108f
            val tagText = note.courseTag.ifBlank { "GENERAL" }.uppercase(Locale.getDefault())
            canvas.drawText("COURSE: $tagText", margin, y, metaPaint)
            y += 24f

            val wrappedTitle = wrapText(note.title, titlePaint, contentWidth)
            for (line in wrappedTitle) {
                canvas.drawText(line, margin, y, titlePaint)
                y += 26f
            }
            y += 10f

            val dividerPaint = Paint().apply {
                color = Color.rgb(196, 206, 200)
                strokeWidth = 1f
            }
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 22f

            val paragraphs = note.content.split("\n")
            val lineHeight = 19f
            for (paragraph in paragraphs) {
                val lines = if (paragraph.isBlank()) listOf("") else wrapText(paragraph, bodyPaint, contentWidth)
                for (line in lines) {
                    if (y > pageHeight - 54f) {
                        canvas.drawText("Page $pageNumber • CU Routine", margin, pageHeight - 24f, footerPaint)
                        document.finishPage(page)
                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                        page = document.startPage(pageInfo)
                        canvas = page.canvas
                        y = 54f
                    }
                    canvas.drawText(line, margin, y, bodyPaint)
                    y += lineHeight
                }
            }

            canvas.drawText("Page $pageNumber • CU Routine", margin, pageHeight - 24f, footerPaint)
            document.finishPage(page)

            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
            document.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${note.title} (${note.courseTag})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Export or Share Study Note PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        val words = text.split(Regex("\\s+"))
        var currentLine = StringBuilder()
        for (word in words) {
            val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (paint.measureText(candidate) <= maxWidth) {
                currentLine = StringBuilder(candidate)
            } else {
                if (currentLine.isNotEmpty()) {
                    result.add(currentLine.toString())
                }
                currentLine = StringBuilder(word)
            }
        }
        if (currentLine.isNotEmpty()) {
            result.add(currentLine.toString())
        }
        return result
    }
}
