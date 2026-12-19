package com.subrat.odiasahityayuga.utils

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.subrat.odiasahityayuga.data.local.ReaderFontFamily
import com.subrat.odiasahityayuga.domain.models.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AcademicUtils {

    private val odiaDigits = charArrayOf('୦', '୧', '୨', '୩', '୪', '୫', '୬', '୭', '୮', '୯')

    fun toOdiaDigits(number: Int): String {
        return number.toString().map { ch ->
            if (ch in '0'..'9') odiaDigits[ch - '0'] else ch
        }.joinToString("")
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun normalizeSearchQuery(raw: String): String {
        return Normalizer.normalize(raw.trim(), Normalizer.Form.NFC)
            .replace("\u200C", "")
            .replace("\u200D", "")
    }

    fun resolveTypeface(context: Context, fontFamily: ReaderFontFamily): Typeface? {
        val resId = when (fontFamily) {
            ReaderFontFamily.NOTO_SANS_ORIYA -> R.font.noto_sans_oriya
            ReaderFontFamily.NOTO_SERIF_ORIYA -> R.font.noto_serif_oriya
            ReaderFontFamily.INTER -> R.font.inter
        }
        return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull()
    }

    fun parseArticleSections(json: String): List<ArticleSectionBlock> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                val subArr = obj.optJSONArray("subPoints")
                val subs = if (subArr != null) {
                    List(subArr.length()) { subArr.optString(it) }.filter { it.isNotBlank() }
                } else emptyList()
                ArticleSectionBlock(
                    number = obj.optInt("number", idx + 1),
                    heading = obj.optString("heading"),
                    body = obj.optString("body"),
                    quotation = obj.optString("quotation"),
                    subPoints = subs
                )
            }
        }.getOrDefault(emptyList())
    }

    fun parseBiographyTable(json: String): List<BiographyRow> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                BiographyRow(
                    label = obj.optString("label"),
                    value = obj.optString("value").ifBlank { "ପ୍ରାମାଣିକ ତଥ୍ୟ ଉପଲବ୍ଧ ନାହିଁ" }
                )
            }
        }.getOrDefault(emptyList())
    }

    fun parseBibliography(json: String): List<BibliographyItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                BibliographyItem(
                    category = obj.optString("category"),
                    title = obj.optString("title"),
                    year = obj.optString("year"),
                    publisher = obj.optString("publisher"),
                    theme = obj.optString("theme"),
                    importance = obj.optString("importance"),
                    linkedWorkId = obj.optString("linkedWorkId")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun parseCharacteristics(json: String): List<CharacteristicItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                CharacteristicItem(
                    title = obj.optString("title"),
                    explanation = obj.optString("explanation"),
                    exampleQuote = obj.optString("exampleQuote")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun parseWordMeanings(json: String): List<WordMeaningEntry> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                WordMeaningEntry(
                    word = obj.optString("word"),
                    meaning = obj.optString("meaning"),
                    context = obj.optString("context")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun parseGrammarExercises(json: String): List<GrammarExercise> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                GrammarExercise(
                    question = obj.optString("question"),
                    answer = obj.optString("answer"),
                    explanation = obj.optString("explanation")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title\n\n$text\n\n— ଓଡ଼ିଆ ସାହିତ୍ୟ ଯୁଗ (Odia Sahitya Yuga)")
        }
        context.startActivity(Intent.createChooser(intent, "ସେୟାର କରନ୍ତୁ (Share)"))
    }

    /**
     * Generates a clean multi-page PDF into app-private external/files directory (zero storage permission needed).
     */
    fun exportArticleToPdf(
        context: Context,
        fileNamePrefix: String,
        title: String,
        body: String
    ): File {
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 44
        val usableWidth = pageWidth - margin * 2

        val typeface = resolveTypeface(context, ReaderFontFamily.NOTO_SANS_ORIYA) ?: Typeface.DEFAULT
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#13294B")
            textSize = 18f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D1B16")
            textSize = 12f
            this.typeface = typeface
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.GRAY
            textSize = 9f
            this.typeface = typeface
        }

        val fullText = "$title\n\n$body"
        val layout = StaticLayout.Builder.obtain(fullText, 0, fullText.length, bodyPaint, usableWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.3f)
            .build()

        val maxContentHeight = pageHeight - margin * 2 - 28
        var currentLine = 0
        var pageNum = 1
        while (currentLine < layout.lineCount) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            canvas.drawColor(Color.WHITE)
            canvas.save()
            canvas.translate(margin.toFloat(), margin.toFloat())

            var y = 0f
            if (pageNum == 1) {
                val titleLayout = StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, usableWidth).build()
                titleLayout.draw(canvas)
                y += titleLayout.height + 16f
            }

            while (currentLine < layout.lineCount) {
                val lineHeight = layout.getLineBottom(currentLine) - layout.getLineTop(currentLine)
                if (y + lineHeight > maxContentHeight) break
                val start = layout.getLineStart(currentLine)
                val end = layout.getLineEnd(currentLine)
                val lineText = fullText.substring(start, end).trimEnd('\n')
                canvas.drawText(lineText, 0f, y - layout.getLineAscent(currentLine), bodyPaint)
                y += lineHeight
                currentLine++
            }
            canvas.restore()

            canvas.drawText(
                "ଓଡ଼ିଆ ସାହିତ୍ୟ ଯୁଗ (Odia Sahitya Yuga) • ପୃଷ୍ଠା ${toOdiaDigits(pageNum)}",
                margin.toFloat(),
                (pageHeight - 22).toFloat(),
                footerPaint
            )
            pdfDocument.finishPage(page)
            pageNum++
        }

        val exportDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "exports")
        if (!exportDir.exists()) exportDir.mkdirs()
        val safeName = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_]"), "_").take(32)
        val outFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return outFile
    }

    fun printAcademicContent(context: Context, jobName: String, title: String, body: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            private var pdfFile: File? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                pdfFile = runCatching { exportArticleToPdf(context, "print_$jobName", title, body) }.getOrNull()
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val src = pdfFile
                if (src == null || !src.exists()) {
                    callback.onWriteFailed("PDF creation failed")
                    return
                }
                runCatching {
                    src.inputStream().use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure {
                    callback.onWriteFailed(it.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    fun buildNotesExportJson(notes: List<com.subrat.odiasahityayuga.data.entities.PersonalNoteEntity>): String {
        val root = JSONObject()
        root.put("app", "Odia Sahitya Yuga")
        root.put("exportedAt", System.currentTimeMillis())
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(JSONObject().apply {
                put("title", n.title)
                put("linkedItemTitle", n.linkedItemTitle)
                put("tags", n.tags)
                put("content", n.content)
                put("updatedAt", n.updatedAt)
            })
        }
        root.put("notes", arr)
        return root.toString(2)
    }

    data class ExamAnalyticsPayload(
        val subjectBreakdownJson: String,
        val wrongReviewJson: String
    )

    fun buildExamAnalytics(
        questions: List<com.subrat.odiasahityayuga.data.entities.QuestionEntity>,
        selectedAnswers: Map<Int, Int>
    ): ExamAnalyticsPayload {
        val optionLabels = listOf("କ", "ଖ", "ଗ", "ଘ")
        data class MutableSubjectStats(var total: Int = 0, var correct: Int = 0, var wrong: Int = 0, var skipped: Int = 0)

        val subjectMap = linkedMapOf<String, MutableSubjectStats>()
        val wrongArray = JSONArray()

        questions.forEachIndexed { idx, q ->
            val subj = q.subjectTagOdia.ifBlank { "ସାଧାରଣ ଓଡ଼ିଆ ସାହିତ୍ୟ" }
            val stats = subjectMap.getOrPut(subj) { MutableSubjectStats() }
            stats.total++
            val chosen = selectedAnswers[idx]
            if (chosen == null) {
                stats.skipped++
            } else if (chosen == q.correctOptionIndex) {
                stats.correct++
            } else {
                stats.wrong++
                val opts = listOf(q.optionA, q.optionB, q.optionC, q.optionD)
                val chosenLabel = optionLabels.getOrElse(chosen) { "?" }
                val correctLabel = optionLabels.getOrElse(q.correctOptionIndex) { "?" }
                val chosenText = "($chosenLabel) ${opts.getOrElse(chosen) { "" }}"
                val correctText = "($correctLabel) ${opts.getOrElse(q.correctOptionIndex) { "" }}"
                wrongArray.put(JSONObject().apply {
                    put("questionId", q.id)
                    put("subject", subj)
                    put("questionText", q.questionText)
                    put("chosenText", chosenText)
                    put("correctText", correctText)
                    put("explanation", q.explanation)
                })
            }
        }

        val breakdownArray = JSONArray()
        subjectMap.forEach { (subject, s) ->
            breakdownArray.put(JSONObject().apply {
                put("subject", subject)
                put("total", s.total)
                put("correct", s.correct)
                put("wrong", s.wrong)
                put("skipped", s.skipped)
            })
        }

        return ExamAnalyticsPayload(
            subjectBreakdownJson = breakdownArray.toString(),
            wrongReviewJson = wrongArray.toString()
        )
    }
}
